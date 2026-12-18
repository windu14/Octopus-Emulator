package com.swordfish.lemuroid.app.shared.skins

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

sealed class SkinImportResult {
    data class Success(
        val profile: ControllerSkinProfile,
        val config: GamepadSkinConfig,
    ) : SkinImportResult()

    data class Failure(val reason: String) : SkinImportResult()
}

@Serializable
private data class GamepadSkinStore(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val libraries: Map<String, SystemSkinLibrary> = emptyMap(),
    // Retained only so legacy single-slot skin_configs.json migrates automatically without data loss.
    val configs: Map<String, GamepadSkinConfig> = emptyMap(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

class GamepadSkinManager(
    context: Context,
) {
    private val appContext = context.applicationContext

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val skinsDir: File
        get() = File(appContext.filesDir, SKINS_DIR)

    private val configFile: File
        get() = File(skinsDir, CONFIG_FILE_NAME)

    private val _libraries = MutableStateFlow(readStoreFromDisk())
    val libraries: StateFlow<Map<String, SystemSkinLibrary>> = _libraries.asStateFlow()

    fun reload(): Map<String, SystemSkinLibrary> {
        val loaded = readStoreFromDisk()
        _libraries.value = loaded
        return loaded
    }

    fun getLibrary(systemId: String): SystemSkinLibrary {
        val normalizedId = normalizeSystemId(systemId)
        return _libraries.value[normalizedId] ?: SystemSkinLibrary(systemId = normalizedId)
    }

    fun getConfig(systemId: String): GamepadSkinConfig {
        return getLibrary(systemId).toActiveGamepadSkinConfig()
    }

    fun getConfigForProfile(
        systemId: String,
        profileId: String,
    ): GamepadSkinConfig? {
        return getLibrary(systemId).toGamepadSkinConfigForProfile(profileId)
    }

    fun getActiveCustomSkinOrNull(systemId: String): GamepadSkinConfig? {
        val library = getLibrary(systemId)
        val activeProfile = library.activeProfileOrNull() ?: return null
        val file = File(activeProfile.imagePath)
        if (!file.exists() || file.length() <= 0L) return null
        return library.toActiveGamepadSkinConfig()
    }

    fun hasImportedSkin(systemId: String): Boolean {
        val library = getLibrary(systemId)
        return library.profiles.any { profile ->
            val file = File(profile.imagePath)
            file.exists() && file.length() > 0L
        }
    }

    /**
     * Activates a saved profile by [profileId], or switches back to Controller Default when null.
     */
    fun selectActiveSkin(
        systemId: String,
        profileId: String?,
    ): Boolean {
        val normalizedId = normalizeSystemId(systemId)
        if (profileId == null) {
            updateLibrary(normalizedId) { current ->
                current.copy(activeControllerSkinId = null)
            }
            return true
        }

        val currentLibrary = getLibrary(normalizedId)
        val targetProfile = currentLibrary.profiles.firstOrNull { it.id == profileId } ?: return false
        val file = File(targetProfile.imagePath)
        if (!file.exists() || file.length() <= 0L) return false

        updateLibrary(normalizedId) { current ->
            current.copy(activeControllerSkinId = targetProfile.id)
        }
        return true
    }

    /**
     * Backward-compatible control style toggle (DEFAULT -> null, CUSTOM_SKIN -> active or first profile).
     */
    fun setControlStyle(
        systemId: String,
        style: GamepadControlStyle,
        requireSkinForCustom: Boolean = false,
    ): Boolean {
        val normalizedId = normalizeSystemId(systemId)
        if (style == GamepadControlStyle.DEFAULT) {
            return selectActiveSkin(normalizedId, null)
        }
        val library = getLibrary(normalizedId)
        val candidate =
            library.activeProfileOrNull()?.takeIf { File(it.imagePath).exists() }
                ?: library.profiles.firstOrNull { File(it.imagePath).exists() }
        if (candidate == null) {
            return !requireSkinForCustom
        }
        return selectActiveSkin(normalizedId, candidate.id)
    }

    fun setTouchGlowEnabled(
        systemId: String,
        enabled: Boolean,
    ) {
        updateLibrary(normalizeSystemId(systemId)) { current ->
            current.copy(touchGlowEnabled = enabled)
        }
    }

    fun setHighlightOpacity(
        systemId: String,
        opacity: Float,
    ) {
        updateLibrary(normalizeSystemId(systemId)) { current ->
            current.copy(highlightOpacity = opacity.coerceIn(0.05f, 0.70f))
        }
    }

    fun renameProfile(
        systemId: String,
        profileId: String,
        newName: String,
    ) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val normalizedId = normalizeSystemId(systemId)
        updateLibrary(normalizedId) { current ->
            current.copy(
                profiles =
                    current.profiles.map { profile ->
                        if (profile.id == profileId) {
                            profile.copy(name = trimmed)
                        } else {
                            profile
                        }
                    },
            )
        }
    }

    fun updateCalibration(
        systemId: String,
        screenBox: NormalizedRect,
        buttons: List<SkinButtonLayout>,
        screenScaleMode: SkinScreenScaleMode = getConfig(systemId).screenScaleMode,
        profileId: String? = null,
    ) {
        val normalizedId = normalizeSystemId(systemId)
        updateLibrary(normalizedId) { current ->
            val targetId = profileId ?: current.activeControllerSkinId ?: return@updateLibrary current
            val sanitizedCalibration =
                ControllerCalibration(
                    screenBox = screenBox.sanitized(),
                    screenScaleMode = screenScaleMode,
                    buttons = buttons.map { it.sanitized() },
                )
            current.copy(
                profiles =
                    current.profiles.map { profile ->
                        if (profile.id == targetId) {
                            profile.copy(
                                calibration = sanitizedCalibration,
                                isCalibrated = true,
                            )
                        } else {
                            profile
                        }
                    },
            )
        }
    }

    fun resetCalibration(
        systemId: String,
        profileId: String? = null,
    ): GamepadSkinConfig {
        val normalizedId = normalizeSystemId(systemId)
        val updated =
            updateLibrary(normalizedId) { current ->
                val targetId = profileId ?: current.activeControllerSkinId ?: return@updateLibrary current
                val defaultCalibration =
                    ControllerCalibration(
                        screenBox = GamepadSkinPresets.defaultScreenBox(normalizedId),
                        screenScaleMode = SkinScreenScaleMode.FIT,
                        buttons = GamepadSkinPresets.defaultButtons(normalizedId),
                    )
                current.copy(
                    profiles =
                        current.profiles.map { profile ->
                            if (profile.id == targetId) {
                                profile.copy(
                                    calibration = defaultCalibration,
                                    isCalibrated = false,
                                )
                            } else {
                                profile
                            }
                        },
                )
            }
        return updated.toActiveGamepadSkinConfig()
    }

    /**
     * Deletes a single profile and its local PNG file. If it was active, cleanly falls back to
     * Controller Default ([SystemSkinLibrary.activeControllerSkinId] = null).
     */
    fun deleteProfile(
        systemId: String,
        profileId: String,
    ) {
        val normalizedId = normalizeSystemId(systemId)
        val library = getLibrary(normalizedId)
        val target = library.profiles.firstOrNull { it.id == profileId } ?: return
        runCatching { File(target.imagePath).delete() }

        updateLibrary(normalizedId) { current ->
            val remaining = current.profiles.filterNot { it.id == profileId }
            val nextActiveId =
                if (current.activeControllerSkinId == profileId) {
                    null
                } else {
                    current.activeControllerSkinId
                }
            current.copy(
                activeControllerSkinId = nextActiveId,
                profiles = remaining,
            )
        }
    }

    /**
     * Imports a user-selected image via SAF as a NEW [ControllerSkinProfile] (appending to
     * [SystemSkinLibrary.profiles] without ever overwriting existing profiles) and activates it.
     */
    suspend fun importSkinImage(
        systemId: String,
        sourceUri: Uri,
    ): SkinImportResult =
        withContext(Dispatchers.IO) {
            val normalizedId = normalizeSystemId(systemId)
            val tempFile = File(appContext.cacheDir, "skin_import_${System.currentTimeMillis()}.tmp")
            try {
                runCatching {
                    val copiedBytes = copyUriToFile(sourceUri, tempFile)
                    if (copiedBytes <= 0L) {
                        return@withContext SkinImportResult.Failure("Tidak dapat membuka file gambar.")
                    }

                    val metrics = appContext.resources.displayMetrics
                    val maxEdgePx =
                        max(metrics.widthPixels, metrics.heightPixels)
                            .coerceIn(1280, MAX_SKIN_EDGE_PX)

                    val decoded =
                        decodeBitmapSafely(tempFile, maxEdgePx)
                            ?: return@withContext SkinImportResult.Failure("Format gambar tidak didukung atau rusak.")

                    val bitmap =
                        if (decoded.config != Bitmap.Config.ARGB_8888) {
                            val converted = decoded.copy(Bitmap.Config.ARGB_8888, false)
                            decoded.recycle()
                            converted ?: return@withContext SkinImportResult.Failure("Gagal memproses bitmap gambar.")
                        } else {
                            decoded
                        }

                    try {
                        val dir = skinsDir
                        if (!dir.exists()) dir.mkdirs()

                        val profileId = UUID.randomUUID().toString()
                        val analysis = analyzeSkinBitmap(bitmap, normalizedId)
                        val targetFile = File(dir, "controller_${normalizedId}_$profileId.png")
                        FileOutputStream(targetFile).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        }

                        val currentLibrary = getLibrary(normalizedId)
                        val baseName = resolveDisplayName(sourceUri, normalizedId, currentLibrary.profiles.size + 1)
                        val uniqueName = ensureUniqueProfileName(baseName, currentLibrary.profiles)

                        val newProfile =
                            ControllerSkinProfile(
                                id = profileId,
                                name = uniqueName,
                                imagePath = targetFile.absolutePath,
                                imageWidth = bitmap.width,
                                imageHeight = bitmap.height,
                                topFillColorArgb = analysis.topFillColorArgb,
                                bottomFillColorArgb = analysis.bottomFillColorArgb,
                                isTransparentCutout = analysis.isTransparentCutout,
                                calibration =
                                    ControllerCalibration(
                                        screenBox = analysis.suggestedScreenBox.sanitized(),
                                        screenScaleMode = SkinScreenScaleMode.FIT,
                                        buttons = GamepadSkinPresets.defaultButtons(normalizedId),
                                    ),
                                isCalibrated = false,
                            )

                        val updatedLibrary =
                            updateLibrary(normalizedId) { current ->
                                current.copy(
                                    activeControllerSkinId = newProfile.id,
                                    profiles = current.profiles + newProfile,
                                )
                            }
                        SkinImportResult.Success(
                            profile = newProfile,
                            config = updatedLibrary.toActiveGamepadSkinConfig(),
                        )
                    } finally {
                        bitmap.recycle()
                    }
                }.getOrElse { error ->
                    Timber.e(error, "Failed importing gamepad skin image")
                    SkinImportResult.Failure(error.localizedMessage ?: "Gagal mengimpor gambar skin.")
                }
            } finally {
                runCatching {
                    if (tempFile.exists()) tempFile.delete()
                }
            }
        }

    private fun resolveDisplayName(
        sourceUri: Uri,
        systemId: String,
        fallbackIndex: Int,
    ): String {
        val rawName =
            runCatching {
                appContext.contentResolver.query(
                    sourceUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    val colIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (colIndex >= 0 && cursor.moveToFirst()) {
                        cursor.getString(colIndex)
                    } else {
                        null
                    }
                }
            }.getOrNull() ?: sourceUri.lastPathSegment

        val cleaned =
            rawName
                ?.substringAfterLast('/')
                ?.substringAfterLast(':')
                ?.substringBeforeLast('.')
                ?.replace(Regex("[_\\-]+"), " ")
                ?.replace(Regex("\\s+"), " ")
                ?.trim()
                ?.take(36)

        return if (!cleaned.isNullOrBlank()) {
            cleaned
        } else {
            "Skin ${systemId.uppercase()} $fallbackIndex"
        }
    }

    private fun ensureUniqueProfileName(
        candidate: String,
        existing: List<ControllerSkinProfile>,
    ): String {
        val usedNames = existing.map { it.name.lowercase() }.toSet()
        if (candidate.lowercase() !in usedNames) return candidate
        var suffix = 2
        while ("$candidate ($suffix)".lowercase() in usedNames) {
            suffix++
        }
        return "$candidate ($suffix)"
    }

    private fun copyUriToFile(
        sourceUri: Uri,
        destFile: File,
    ): Long {
        val resolver = appContext.contentResolver
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                return input.copyTo(output)
            }
        }
        resolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).use { input ->
                FileOutputStream(destFile).use { output ->
                    return input.copyTo(output)
                }
            }
        }
        return -1L
    }

    private fun decodeBitmapSafely(
        file: File,
        maxEdgePx: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder =
                runCatching {
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val srcW = info.size.width
                        val srcH = info.size.height
                        val longest = max(srcW, srcH)
                        if (longest > maxEdgePx && srcW > 0 && srcH > 0) {
                            val scale = maxEdgePx.toFloat() / longest.toFloat()
                            val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                            val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                            decoder.setTargetSize(targetW, targetH)
                        }
                    }
                }.getOrNull()
            if (fromDecoder != null) {
                return fromDecoder
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
        val decodeOptions =
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    }

    private data class SkinBitmapAnalysis(
        val topFillColorArgb: Long,
        val bottomFillColorArgb: Long,
        val isTransparentCutout: Boolean,
        val suggestedScreenBox: NormalizedRect,
    )

    private fun analyzeSkinBitmap(
        bitmap: Bitmap,
        systemId: String,
    ): SkinBitmapAnalysis {
        val width = bitmap.width
        val height = bitmap.height
        val topFill = sampleEdgeBandColor(bitmap, startY = 0, endY = min(height, max(4, height / 40)))
        val bottomFill =
            sampleEdgeBandColor(
                bitmap,
                startY = max(0, height - max(4, height / 40)),
                endY = height,
            )

        val gridW = 64
        val gridH = 96
        val searchMaxRow = (gridH * 0.62f).toInt().coerceAtLeast(1)

        var transparentCutoutCells = 0
        var totalUpperCenterCells = 0

        val isCutoutCell = Array(searchMaxRow) { BooleanArray(gridW) }
        val isTransparentCell = Array(searchMaxRow) { BooleanArray(gridW) }

        for (gy in 0 until searchMaxRow) {
            val py = ((gy + 0.5f) / gridH * height).toInt().coerceIn(0, height - 1)
            for (gx in 0 until gridW) {
                val px = ((gx + 0.5f) / gridW * width).toInt().coerceIn(0, width - 1)
                val pixel = bitmap.getPixel(px, py)
                val alpha = Color.alpha(pixel)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val transparent = alpha < 48
                val solidBlack = alpha >= 200 && r < 26 && g < 26 && b < 26

                isTransparentCell[gy][gx] = transparent
                isCutoutCell[gy][gx] = transparent || solidBlack

                if (gx in (gridW / 5)..(gridW * 4 / 5) && gy in (gridH / 10)..(gridH * 45 / 100)) {
                    totalUpperCenterCells++
                    if (transparent) transparentCutoutCells++
                }
            }
        }

        val detectedTransparent =
            totalUpperCenterCells > 0 &&
                (transparentCutoutCells.toFloat() / totalUpperCenterCells.toFloat()) > 0.35f

        val detectedRect =
            findLargestCutoutRect(
                grid = if (detectedTransparent) isTransparentCell else isCutoutCell,
                gridW = gridW,
                gridH = gridH,
            )

        val suggestedBox = detectedRect ?: GamepadSkinPresets.defaultScreenBox(systemId)

        return SkinBitmapAnalysis(
            topFillColorArgb = topFill,
            bottomFillColorArgb = bottomFill,
            isTransparentCutout = detectedTransparent,
            suggestedScreenBox = suggestedBox,
        )
    }

    private fun findLargestCutoutRect(
        grid: Array<BooleanArray>,
        gridW: Int,
        gridH: Int,
    ): NormalizedRect? {
        val rows = grid.size
        if (rows == 0) return null
        val heights = IntArray(gridW)
        var bestArea = 0
        var bestLeft = 0
        var bestRight = 0
        var bestTop = 0
        var bestBottom = 0

        for (r in 0 until rows) {
            for (c in 0 until gridW) {
                heights[c] = if (grid[r][c]) heights[c] + 1 else 0
            }
            for (startCol in 0 until gridW) {
                var minH = heights[startCol]
                if (minH == 0) continue
                for (endCol in startCol until gridW) {
                    minH = min(minH, heights[endCol])
                    if (minH == 0) break
                    val area = (endCol - startCol + 1) * minH
                    if (area > bestArea) {
                        bestArea = area
                        bestLeft = startCol
                        bestRight = endCol + 1
                        bestTop = r - minH + 1
                        bestBottom = r + 1
                    }
                }
            }
        }

        val normW = (bestRight - bestLeft).toFloat() / gridW.toFloat()
        val normH = (bestBottom - bestTop).toFloat() / gridH.toFloat()
        val isPlausibleScreen =
            normW in 0.42f..0.96f &&
                normH in 0.16f..0.56f &&
                (bestLeft > 0 || bestRight < gridW || bestTop > 0)

        if (!isPlausibleScreen) return null

        return NormalizedRect(
            x = (bestLeft.toFloat() / gridW.toFloat()).coerceIn(0f, 1f),
            y = (bestTop.toFloat() / gridH.toFloat()).coerceIn(0f, 1f),
            width = normW,
            height = normH,
        )
    }

    private fun sampleEdgeBandColor(
        bitmap: Bitmap,
        startY: Int,
        endY: Int,
    ): Long {
        val width = bitmap.width
        val stepX = max(1, width / 32)
        val stepY = max(1, (endY - startY) / 4)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var samples = 0L

        var y = startY
        while (y < endY) {
            var x = 0
            while (x < width) {
                val px = bitmap.getPixel(x, y)
                if (Color.alpha(px) >= 180) {
                    sumR += Color.red(px)
                    sumG += Color.green(px)
                    sumB += Color.blue(px)
                    samples++
                }
                x += stepX
            }
            y += stepY
        }

        if (samples == 0L) {
            return GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB
        }

        val r = (sumR / samples).toInt().coerceIn(0, 255)
        val g = (sumG / samples).toInt().coerceIn(0, 255)
        val b = (sumB / samples).toInt().coerceIn(0, 255)
        val argb = Color.argb(255, r, g, b)
        return argb.toLong() and 0xFFFFFFFFL
    }

    private fun computeInSampleSize(
        width: Int,
        height: Int,
        maxEdge: Int,
    ): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxEdge) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    private fun normalizeSystemId(systemId: String): String {
        return when (systemId.lowercase()) {
            GamepadSkinConfig.SYSTEM_NDS -> GamepadSkinConfig.SYSTEM_NDS
            else -> GamepadSkinConfig.SYSTEM_GBA
        }
    }

    private fun updateLibrary(
        systemId: String,
        transform: (SystemSkinLibrary) -> SystemSkinLibrary,
    ): SystemSkinLibrary {
        val currentMap = _libraries.value.toMutableMap()
        val current = getLibrary(systemId)
        val updated = transform(current)
        currentMap[systemId] = updated
        _libraries.value = currentMap
        writeStoreToDisk(currentMap)
        return updated
    }

    private fun readStoreFromDisk(): Map<String, SystemSkinLibrary> {
        return try {
            val file = configFile
            if (!file.exists()) return emptyMap()
            val raw = file.readText()
            if (raw.isBlank()) return emptyMap()

            val decoded = json.decodeFromString<GamepadSkinStore>(raw)
            when {
                decoded.libraries.isNotEmpty() -> sanitizeLibraries(decoded.libraries)
                decoded.configs.isNotEmpty() -> {
                    val migrated = migrateLegacyConfigs(decoded.configs)
                    writeStoreToDisk(migrated)
                    migrated
                }
                else -> emptyMap()
            }
        } catch (error: Throwable) {
            Timber.w(error, "Unable to decode gamepad skin store")
            emptyMap()
        }
    }

    private fun sanitizeLibraries(raw: Map<String, SystemSkinLibrary>): Map<String, SystemSkinLibrary> {
        val result = mutableMapOf<String, SystemSkinLibrary>()
        for ((key, lib) in raw) {
            val normalizedId = normalizeSystemId(key)
            val validProfiles =
                lib.profiles.filter { profile ->
                    profile.imagePath.isNotBlank() && File(profile.imagePath).exists()
                }
            val safeActiveId =
                lib.activeControllerSkinId?.takeIf { activeId ->
                    validProfiles.any { it.id == activeId }
                }
            result[normalizedId] =
                lib.copy(
                    systemId = normalizedId,
                    activeControllerSkinId = safeActiveId,
                    profiles = validProfiles,
                )
        }
        return result
    }

    /**
     * Automatically migrates legacy single-slot [GamepadSkinConfig] entries into the new
     * multi-slot [SystemSkinLibrary] without losing any existing image or button/screen calibration.
     */
    private fun migrateLegacyConfigs(legacy: Map<String, GamepadSkinConfig>): Map<String, SystemSkinLibrary> {
        val migrated = mutableMapOf<String, SystemSkinLibrary>()
        for ((key, legacyConfig) in legacy) {
            val normalizedId = normalizeSystemId(key)
            val path = legacyConfig.imagePath
            val fileExists = !path.isNullOrBlank() && File(path).exists() && File(path).length() > 0L
            if (fileExists && path != null) {
                val profileId = "legacy_$normalizedId"
                val migratedProfile =
                    ControllerSkinProfile(
                        id = profileId,
                        name = "Skin ${normalizedId.uppercase()} 1",
                        imagePath = path,
                        imageWidth = legacyConfig.imageWidth.coerceAtLeast(1),
                        imageHeight = legacyConfig.imageHeight.coerceAtLeast(1),
                        topFillColorArgb = legacyConfig.topFillColorArgb,
                        bottomFillColorArgb = legacyConfig.bottomFillColorArgb,
                        isTransparentCutout = legacyConfig.isTransparentCutout,
                        calibration =
                            ControllerCalibration(
                                screenBox = legacyConfig.screenBox.sanitized(),
                                screenScaleMode = legacyConfig.screenScaleMode,
                                buttons = legacyConfig.buttons.map { it.sanitized() },
                            ),
                        isCalibrated = true,
                    )
                val activeId =
                    if (legacyConfig.controlStyle == GamepadControlStyle.CUSTOM_SKIN) {
                        profileId
                    } else {
                        null
                    }
                migrated[normalizedId] =
                    SystemSkinLibrary(
                        systemId = normalizedId,
                        activeControllerSkinId = activeId,
                        profiles = listOf(migratedProfile),
                        touchGlowEnabled = legacyConfig.touchGlowEnabled,
                        highlightOpacity = legacyConfig.highlightOpacity,
                    )
            } else {
                migrated[normalizedId] =
                    SystemSkinLibrary(
                        systemId = normalizedId,
                        activeControllerSkinId = null,
                        profiles = emptyList(),
                        touchGlowEnabled = legacyConfig.touchGlowEnabled,
                        highlightOpacity = legacyConfig.highlightOpacity,
                    )
            }
        }
        return migrated
    }

    private fun writeStoreToDisk(libraries: Map<String, SystemSkinLibrary>) {
        runCatching {
            val dir = skinsDir
            if (!dir.exists()) dir.mkdirs()
            val encoded =
                json.encodeToString(
                    GamepadSkinStore(
                        schemaVersion = GamepadSkinStore.CURRENT_SCHEMA_VERSION,
                        libraries = libraries,
                    ),
                )
            val target = configFile
            val tmp = File(dir, "${target.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(target)) {
                target.writeText(encoded)
                tmp.delete()
            }
        }.onFailure { error ->
            Timber.w(error, "Unable to persist gamepad skin store")
        }
    }

    companion object {
        private const val SKINS_DIR = "skins"
        private const val CONFIG_FILE_NAME = "skin_configs.json"
        private const val MAX_SKIN_EDGE_PX = 2048
    }
}
