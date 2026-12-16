package com.swordfish.lemuroid.lib.library.covers

import android.content.Context
import android.net.Uri
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Automatic online cover artwork resolver exclusively tailored for GBA & NDS.
 *
 * Resolution pipeline:
 * 1. For NDS ROMs with a valid 4-char cartridge Game Code, checks official GameTDB HTTPS boxart.
 * 2. Downloads & disk-caches the official Libretro Named_Boxarts index once per system
 *    (with GitHub libretro-thumbnails mirror fallback) and performs normalized + fuzzy title matching.
 * 3. Always outputs RFC-3986 percent-encoded HTTPS URLs so Coil/OkHttp loads them reliably.
 */
class OctopusCoverResolver(private val appContext: Context) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val indexMutexes =
        mapOf(
            SystemID.GBA to Mutex(),
            SystemID.NDS to Mutex(),
        )

    private val cachedIndexes = ConcurrentHashMap<SystemID, BoxartIndex>()
    private val gameTdbCache = ConcurrentHashMap<String, String>()

    suspend fun resolveCoverUrl(
        system: GameSystem,
        titleCandidates: List<String>,
        serial: String? = null,
        canonicalDbName: String? = null,
    ): String? =
        withContext(Dispatchers.IO) {
            val preferredRegion = detectPreferredRegion(titleCandidates, serial)

            // 1. If we already have a canonical No-Intro DB name, check index or return clean HTTPS URL
            if (!canonicalDbName.isNullOrBlank()) {
                val index = getOrLoadIndex(system.id)
                if (index != null) {
                    val exactInIndex = findBestMatchInIndex(index, listOf(canonicalDbName), preferredRegion)
                    if (exactInIndex != null) {
                        return@withContext index.buildUrl(exactInIndex)
                    }
                }
                // Still check NDS GameTDB if canonical match wasn't in boxart index
                if (system.id == SystemID.NDS && !serial.isNullOrBlank()) {
                    resolveNdsGameTdbCover(serial)?.let { return@withContext it }
                }
                return@withContext buildLibretroBoxartUrl(system, canonicalDbName)
            }

            // 2. For NDS with a 4-character cartridge Game Code, GameTDB provides exact boxart even for renamed ROMs
            if (system.id == SystemID.NDS && !serial.isNullOrBlank()) {
                resolveNdsGameTdbCover(serial)?.let { return@withContext it }
            }

            // 3. Fast-path: if the filename already looks like a No-Intro title with region tag,
            // verify the direct Libretro HTTPS URL in a single HEAD (~100ms) before fetching any directory index
            val cleanedPrimary =
                titleCandidates
                    .map { cleanCandidateName(it) }
                    .firstOrNull { it.isNotBlank() }

            if (cleanedPrimary != null && REGION_TAG_REGEX.containsMatchIn(cleanedPrimary)) {
                val directUrl = buildLibretroBoxartUrl(system, cleanedPrimary)
                if (checkImageExists(directUrl)) {
                    Timber.d("Resolved cover via fast direct HEAD: $directUrl")
                    return@withContext directUrl
                }
            }

            // 4. Match against the disk-cached official Libretro Named_Boxarts catalog for GBA / NDS
            val index = getOrLoadIndex(system.id)
            if (index != null) {
                val matchedFileName = findBestMatchInIndex(index, titleCandidates, preferredRegion)
                if (matchedFileName != null) {
                    return@withContext index.buildUrl(matchedFileName)
                }
            }

            // 5. Offline / no-index fallback: if filename already has a region tag, return clean HTTPS URL
            if (cleanedPrimary != null && REGION_TAG_REGEX.containsMatchIn(cleanedPrimary)) {
                return@withContext buildLibretroBoxartUrl(system, cleanedPrimary)
            }

            null
        }

    private fun resolveNdsGameTdbCover(rawSerial: String): String? {
        val code = extractFourCharGameCode(rawSerial) ?: return null
        gameTdbCache[code]?.let { cached ->
            return cached.ifEmpty { null }
        }

        // Keep checks minimal (max 3 fast HEAD requests) so cover resolution stays snappy
        val languages = gameTdbRegionOrder(code[3]).take(3)
        for (lang in languages) {
            val url = "https://art.gametdb.com/ds/coverM/$lang/$code.jpg"
            if (checkImageExists(url)) {
                gameTdbCache[code] = url
                Timber.d("Resolved NDS cover via GameTDB ($code): $url")
                return url
            }
        }

        gameTdbCache[code] = ""
        return null
    }

    private fun checkImageExists(url: String): Boolean {
        return runCatching {
            val request =
                Request.Builder()
                    .url(url)
                    .head()
                    .header("User-Agent", USER_AGENT)
                    .build()
            httpClient.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty()
                response.isSuccessful && (contentType.isEmpty() || contentType.startsWith("image/"))
            }
        }.getOrDefault(false)
    }

    private suspend fun getOrLoadIndex(systemId: SystemID): BoxartIndex? {
        cachedIndexes[systemId]?.let { return it }

        val mutex = indexMutexes[systemId] ?: return null
        return mutex.withLock {
            cachedIndexes[systemId]?.let { return@withLock it }

            val diskCached = loadIndexFromDisk(systemId)
            if (diskCached != null) {
                cachedIndexes[systemId] = diskCached
                return@withLock diskCached
            }

            val fetched =
                fetchIndexFromLibretroServer(systemId)
                    ?: fetchIndexFromGitHubMirror(systemId)

            if (fetched != null) {
                saveIndexToDisk(systemId, fetched)
                cachedIndexes[systemId] = fetched
            }
            fetched
        }
    }

    private fun getCacheFile(systemId: SystemID): File {
        val dir = File(appContext.cacheDir, "octopus-cover-index").apply { mkdirs() }
        return File(dir, "boxarts_${systemId.dbname}.idx")
    }

    private fun loadIndexFromDisk(systemId: SystemID): BoxartIndex? {
        val file = getCacheFile(systemId)
        if (!file.exists()) return null
        val ageMs = System.currentTimeMillis() - file.lastModified()
        if (ageMs > INDEX_CACHE_TTL_MS) return null

        return runCatching {
            val lines = file.readLines()
            if (lines.size < 2) return null
            val baseUrl = lines.first().trim()
            val names = lines.drop(1).filter { it.isNotBlank() }
            if (names.isEmpty()) return null
            BoxartIndex.create(baseUrl, names)
        }.getOrNull()
    }

    private fun saveIndexToDisk(
        systemId: SystemID,
        index: BoxartIndex,
    ) {
        runCatching {
            val file = getCacheFile(systemId)
            file.bufferedWriter().use { writer ->
                writer.write(index.baseUrl)
                writer.newLine()
                index.entries.forEach { entry ->
                    writer.write(entry.fileName)
                    writer.newLine()
                }
            }
        }.onFailure {
            Timber.w(it, "Failed to persist cover index cache for $systemId")
        }
    }

    private fun fetchIndexFromLibretroServer(systemId: SystemID): BoxartIndex? {
        val system = GameSystem.findByIdOrNull(systemId.dbname) ?: return null
        val encodedSystem = encodePathSegment(system.libretroFullName)
        val baseUrl = "$LIBRETRO_HTTPS_BASE/$encodedSystem/$IMAGE_TYPE/"

        return runCatching {
            val request =
                Request.Builder()
                    .url(baseUrl)
                    .header("User-Agent", USER_AGENT)
                    .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val fileNames =
                    HREF_PNG_REGEX.findAll(body)
                        .mapNotNull { match ->
                            val rawHref = match.groupValues[1]
                            val fileNameOnly = rawHref.substringAfterLast('/')
                            val decoded = Uri.decode(fileNameOnly)
                            decoded.takeIf { it.endsWith(".png", ignoreCase = true) }
                        }
                        .distinct()
                        .toList()

                if (fileNames.isEmpty()) {
                    null
                } else {
                    Timber.i("Loaded ${fileNames.size} boxarts from thumbnails.libretro.com for $systemId")
                    BoxartIndex.create(baseUrl, fileNames)
                }
            }
        }.onFailure {
            Timber.w(it, "Unable to fetch Libretro thumbnail directory for $systemId")
        }.getOrNull()
    }

    private fun fetchIndexFromGitHubMirror(systemId: SystemID): BoxartIndex? {
        val repoName = githubRepoNameFor(systemId) ?: return null
        val apiUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/git/trees/master?recursive=1"
        val rawBaseUrl = "https://raw.githubusercontent.com/libretro-thumbnails/$repoName/master/$IMAGE_TYPE/"

        return runCatching {
            val request =
                Request.Builder()
                    .url(apiUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/vnd.github+json")
                    .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val fileNames =
                    GITHUB_BOXART_PATH_REGEX.findAll(body)
                        .map { match -> unescapeJsonString(match.groupValues[1]) }
                        .filter { it.endsWith(".png", ignoreCase = true) && !it.contains('/') }
                        .distinct()
                        .toList()

                if (fileNames.isEmpty()) {
                    null
                } else {
                    Timber.i("Loaded ${fileNames.size} boxarts from GitHub mirror for $systemId")
                    BoxartIndex.create(rawBaseUrl, fileNames)
                }
            }
        }.onFailure {
            Timber.w(it, "Unable to fetch GitHub boxart tree for $systemId")
        }.getOrNull()
    }

    internal fun findBestMatchInIndex(
        index: BoxartIndex,
        rawCandidates: List<String>,
        preferredRegion: RegionHint,
    ): String? {
        val candidates =
            rawCandidates
                .map { cleanCandidateName(it) }
                .filter { it.isNotBlank() }
                .distinct()

        if (candidates.isEmpty()) return null

        // Stage 1: Exact normalized full name (including region tags)
        for (candidate in candidates) {
            val exactFullKey = normalizeForLookup(candidate, stripParenthetical = false)
            index.byFullNormalized[exactFullKey]?.let { return it.fileName }
        }

        // Stage 2: Exact normalized base title (ignoring region/revision tags)
        for (candidate in candidates) {
            val baseKey = normalizeForLookup(candidate, stripParenthetical = true)
            val matches = index.byBaseNormalized[baseKey]
            if (!matches.isNullOrEmpty()) {
                return selectBestRegionVariant(matches, preferredRegion).fileName
            }
        }

        // Stage 3: Token similarity matching for renamed/shortened ROM filenames (e.g. "Pokemon Emerald")
        var bestEntry: BoxartEntry? = null
        var bestScore = 0.0

        for (candidate in candidates) {
            val queryTokens = tokenizeNormalized(normalizeForLookup(candidate, stripParenthetical = true))
            if (queryTokens.isEmpty()) continue
            val queryNumbers = queryTokens.filter { it.all(Char::isDigit) }.toSet()

            for (entry in index.entries) {
                val score = computeMatchScore(queryTokens, queryNumbers, entry, preferredRegion)
                if (score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                }
            }
        }

        return if (bestEntry != null && bestScore >= MIN_FUZZY_SCORE) {
            bestEntry.fileName
        } else {
            null
        }
    }

    private fun computeMatchScore(
        queryTokens: List<String>,
        queryNumbers: Set<String>,
        entry: BoxartEntry,
        preferredRegion: RegionHint,
    ): Double {
        if (entry.tokens.isEmpty()) return 0.0

        val querySet = queryTokens.toSet()
        val entrySet = entry.tokenSet

        var intersection = 0
        for (token in querySet) {
            if (token in entrySet) {
                intersection++
            }
        }
        if (intersection == 0) return 0.0

        // Penalize mismatched sequel numbers (e.g. "Golden Sun" vs "Golden Sun 2", "Advance 2" vs "Advance 4")
        if (queryNumbers != entry.numberTokens) {
            val onlyInQuery = queryNumbers - entry.numberTokens
            val onlyInEntry = entry.numberTokens - queryNumbers
            if (onlyInQuery.isNotEmpty() || onlyInEntry.isNotEmpty()) {
                // Allow missing trailing version number only if score is still heavily reduced
                return (2.0 * intersection / (querySet.size + entrySet.size)) * 0.55
            }
        }

        val diceScore = (2.0 * intersection) / (querySet.size + entrySet.size)
        val queryCoverage = intersection.toDouble() / querySet.size.toDouble()
        val extraEntryTokens = (entrySet - querySet).count { it !in OPTIONAL_SUBTITLE_TOKENS }

        // If every query token appears in the candidate (e.g. "pokemon emerald" in "pokemon emerald version"),
        // boost strongly while preferring candidates with fewer unrelated extra words
        var combined =
            if (queryCoverage == 1.0 && querySet.size >= 2) {
                val extraPenalty = extraEntryTokens * 0.06
                (0.94 - extraPenalty).coerceAtLeast(diceScore)
            } else if (queryCoverage == 1.0 && querySet.size == 1 && entrySet.size <= 2) {
                0.82 - (extraEntryTokens * 0.08)
            } else {
                diceScore * 0.7 + queryCoverage * 0.3
            }

        // Small tie-breaker for preferred region so USA/Europe wins over obscure variants
        combined += regionPreferenceBonus(entry.regionText, preferredRegion)
        return combined
    }

    private fun selectBestRegionVariant(
        entries: List<BoxartEntry>,
        preferredRegion: RegionHint,
    ): BoxartEntry {
        return entries.maxByOrNull { regionPreferenceBonus(it.regionText, preferredRegion) } ?: entries.first()
    }

    private fun regionPreferenceBonus(
        regionText: String,
        preferred: RegionHint,
    ): Double {
        val lower = regionText.lowercase(Locale.US)
        val preferredBonus =
            when (preferred) {
                RegionHint.USA -> if (lower.contains("usa")) 0.030 else 0.0
                RegionHint.EUROPE -> if (lower.contains("europe")) 0.030 else 0.0
                RegionHint.JAPAN -> if (lower.contains("japan")) 0.030 else 0.0
                RegionHint.KOREA -> if (lower.contains("korea")) 0.030 else 0.0
                RegionHint.UNKNOWN -> 0.0
            }
        val genericBonus =
            when {
                lower.contains("usa, europe") -> 0.024
                lower.contains("usa") -> 0.022
                lower.contains("world") -> 0.020
                lower.contains("europe") -> 0.018
                lower.contains("japan") -> 0.010
                else -> 0.005
            }
        val penalty =
            when {
                lower.contains("beta") || lower.contains("proto") || lower.contains("demo") -> -0.04
                lower.contains("virtual console") -> -0.01
                else -> 0.0
            }
        return preferredBonus + genericBonus + penalty
    }

    private fun detectPreferredRegion(
        candidates: List<String>,
        serial: String?,
    ): RegionHint {
        val joined = candidates.joinToString(" ").lowercase(Locale.US)
        return when {
            joined.contains("(usa") || joined.contains("(u)") -> RegionHint.USA
            joined.contains("(europe") || joined.contains("(e)") -> RegionHint.EUROPE
            joined.contains("(japan") || joined.contains("(j)") -> RegionHint.JAPAN
            joined.contains("(korea") || joined.contains("(k)") -> RegionHint.KOREA
            else -> regionFromSerial(serial)
        }
    }

    private fun regionFromSerial(serial: String?): RegionHint {
        val code = extractFourCharGameCode(serial) ?: return RegionHint.UNKNOWN
        return when (code[3]) {
            'E' -> RegionHint.USA
            'P', 'O', 'V', 'W', 'X', 'Y', 'Z', 'D', 'F', 'I', 'S' -> RegionHint.EUROPE
            'J' -> RegionHint.JAPAN
            'K' -> RegionHint.KOREA
            else -> RegionHint.UNKNOWN
        }
    }

    private fun gameTdbRegionOrder(regionChar: Char): List<String> {
        val primary =
            when (regionChar) {
                'E' -> "US"
                'P', 'O', 'V', 'W', 'X', 'Y', 'Z' -> "EN"
                'J' -> "JA"
                'K' -> "KO"
                'D' -> "DE"
                'F' -> "FR"
                'I' -> "IT"
                'S' -> "ES"
                'H' -> "NL"
                else -> "US"
            }
        return listOf(primary, "US", "EN", "JA").distinct()
    }

    private fun extractFourCharGameCode(rawSerial: String?): String? {
        if (rawSerial.isNullOrBlank()) return null
        val trimmed = rawSerial.trim().uppercase(Locale.US)
        if (trimmed.length == 4 && trimmed.all { it in 'A'..'Z' || it in '0'..'9' }) {
            return trimmed
        }
        val hyphenParts = trimmed.split('-', '_')
        return hyphenParts.firstOrNull { part ->
            part.length == 4 && part.all { it in 'A'..'Z' || it in '0'..'9' }
        }
    }

    internal enum class RegionHint {
        USA,
        EUROPE,
        JAPAN,
        KOREA,
        UNKNOWN,
    }

    internal data class BoxartEntry(
        val fileName: String,
        val baseNormalized: String,
        val fullNormalized: String,
        val regionText: String,
        val tokens: List<String>,
        val tokenSet: Set<String>,
        val numberTokens: Set<String>,
    )

    internal class BoxartIndex(
        val baseUrl: String,
        val entries: List<BoxartEntry>,
        val byFullNormalized: Map<String, BoxartEntry>,
        val byBaseNormalized: Map<String, List<BoxartEntry>>,
    ) {
        fun buildUrl(fileName: String): String {
            return baseUrl + encodePathSegment(fileName)
        }

        companion object {
            fun create(
                baseUrl: String,
                fileNames: List<String>,
            ): BoxartIndex {
                val entries =
                    fileNames.map { fileName ->
                        val withoutExt = fileName.removeSuffix(".png").removeSuffix(".PNG")
                        val fullNorm = normalizeForLookup(withoutExt, stripParenthetical = false)
                        val baseNorm = normalizeForLookup(withoutExt, stripParenthetical = true)
                        val regionText = REGION_TAG_REGEX.findAll(withoutExt).joinToString(" ") { it.value }
                        val tokens = tokenizeNormalized(baseNorm)
                        BoxartEntry(
                            fileName = fileName,
                            baseNormalized = baseNorm,
                            fullNormalized = fullNorm,
                            regionText = regionText,
                            tokens = tokens,
                            tokenSet = tokens.toSet(),
                            numberTokens = tokens.filter { it.all(Char::isDigit) }.toSet(),
                        )
                    }

                val byFull = HashMap<String, BoxartEntry>(entries.size)
                val byBase = HashMap<String, MutableList<BoxartEntry>>(entries.size)
                for (entry in entries) {
                    byFull.putIfAbsent(entry.fullNormalized, entry)
                    byBase.getOrPut(entry.baseNormalized) { mutableListOf() }.add(entry)
                }

                return BoxartIndex(
                    baseUrl = baseUrl,
                    entries = entries,
                    byFullNormalized = byFull,
                    byBaseNormalized = byBase,
                )
            }
        }
    }

    companion object {
        private const val LIBRETRO_HTTPS_BASE = "https://thumbnails.libretro.com"
        private const val IMAGE_TYPE = "Named_Boxarts"
        private const val USER_AGENT = "OctopusEmulator/1.0 (Android)"
        private const val INDEX_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val MIN_FUZZY_SCORE = 0.72

        private val THUMB_REPLACE = Regex("[&*/:`<>?\\\\|\"]")
        private val HREF_PNG_REGEX = Regex("""href\s*=\s*["']([^"']+\.png)["']""", RegexOption.IGNORE_CASE)
        private val GITHUB_BOXART_PATH_REGEX = Regex(""""path"\s*:\s*"Named_Boxarts/([^"]+\.png)"""")
        private val REGION_TAG_REGEX = Regex("""\([^)]*\)""")
        private val BRACKET_TAG_REGEX = Regex("""\[[^\]]*\]""")
        private val LEADING_ROM_NUMBER_REGEX = Regex("""^\s*(?:\d{3,5}\s*[-._\s]+|\[?\d{3,5}\]?\s+)""")
        private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")
        private val DIACRITICS_REGEX = Regex("""\p{InCombiningDiacriticalMarks}+""")

        private val OPTIONAL_SUBTITLE_TOKENS =
            setOf(
                "version",
                "the",
                "a",
                "an",
                "of",
                "and",
                "in",
                "to",
                "edition",
                "advance",
                "ds",
                "gba",
                "nds",
            )

        private val COMPOUND_REPLACEMENTS =
            listOf(
                "firered" to "fire red",
                "leafgreen" to "leaf green",
                "heartgold" to "heart gold",
                "soulsilver" to "soul silver",
                "megaman" to "mega man",
                "dragonball" to "dragon ball",
                "supermario" to "super mario",
                "finalfantasy" to "final fantasy",
                "harvestmoon" to "harvest moon",
                "gta" to "grand theft auto",
                "dbz" to "dragon ball z",
                "ffta" to "final fantasy tactics advance",
                "nsmb" to "new super mario bros",
            )

        fun buildLibretroBoxartUrl(
            system: GameSystem,
            gameName: String,
        ): String {
            val encodedSystem = encodePathSegment(system.libretroFullName)
            val sanitizedName = gameName.trim().replace(THUMB_REPLACE, "_")
            val encodedFileName = encodePathSegment("$sanitizedName.png")
            return "$LIBRETRO_HTTPS_BASE/$encodedSystem/$IMAGE_TYPE/$encodedFileName"
        }

        fun encodePathSegment(segment: String): String {
            return Uri.encode(segment)
        }

        fun githubRepoNameFor(systemId: SystemID): String? {
            return when (systemId) {
                SystemID.GBA -> "Nintendo_-_Game_Boy_Advance"
                SystemID.NDS -> "Nintendo_-_Nintendo_DS"
            }
        }

        internal fun cleanCandidateName(raw: String): String {
            var cleaned = raw.trim()
            cleaned = cleaned.replace(Regex("""\.(gba|nds|zip|7z|rar)$""", RegexOption.IGNORE_CASE), "")
            cleaned = cleaned.replace(LEADING_ROM_NUMBER_REGEX, "")
            return cleaned.trim()
        }

        internal fun normalizeForLookup(
            input: String,
            stripParenthetical: Boolean,
        ): String {
            var text = Normalizer.normalize(input, Normalizer.Form.NFKD)
            text = DIACRITICS_REGEX.replace(text, "")
            text = text.lowercase(Locale.US)
            text = BRACKET_TAG_REGEX.replace(text, " ")
            if (stripParenthetical) {
                text = REGION_TAG_REGEX.replace(text, " ")
            }
            // Normalize ", the" (No-Intro naming) and leading "the "
            text = text.replace(", the", " ")
            text = text.replace("'", "")
            text = text.replace("’", "")
            text = NON_ALNUM_REGEX.replace(text, " ").trim()

            // Expand common abbreviations / compound words
            for ((compound, expanded) in COMPOUND_REPLACEMENTS) {
                text = text.replace(Regex("""\b$compound\b"""), expanded)
            }
            return text.replace(Regex("""\s+"""), " ").trim()
        }

        internal fun tokenizeNormalized(normalized: String): List<String> {
            if (normalized.isBlank()) return emptyList()
            return normalized
                .split(' ')
                .filter { it.isNotBlank() && it != "the" && it != "and" }
        }

        private fun unescapeJsonString(raw: String): String {
            val sb = StringBuilder(raw.length)
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    when (val next = raw[i + 1]) {
                        '"', '\\', '/' -> {
                            sb.append(next)
                            i += 2
                        }
                        'u' -> {
                            if (i + 5 < raw.length) {
                                val hex = raw.substring(i + 2, i + 6)
                                val codePoint = hex.toIntOrNull(16)
                                if (codePoint != null) {
                                    sb.append(codePoint.toChar())
                                    i += 6
                                } else {
                                    sb.append(c)
                                    i++
                                }
                            } else {
                                sb.append(c)
                                i++
                            }
                        }
                        else -> {
                            sb.append(next)
                            i += 2
                        }
                    }
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }
    }
}
