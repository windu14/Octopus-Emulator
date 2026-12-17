package com.swordfish.lemuroid.lib.patching

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Manages non-destructive ROM soft-patching profiles, internal patched-ROM cache,
 * and automatic transparent re-patching if Android clears cacheDir.
 *
 * Every patched Game receives a unique `fileName` (`patch_<hash16>.<ext>`) and synthetic
 * `fileUri` (`octopus-patch://<profileId>`), guaranteeing 100% isolation of SRAM saves,
 * save states, and cheats without modifying the original ROM or its saves.
 */
class PatchedRomManager(
    context: Context,
    private val retrogradeDb: RetrogradeDatabase,
) {
    private val appContext = context.applicationContext
    private val profilesRootDir = File(appContext.filesDir, "patch_profiles")
    private val storedPatchesDir = File(profilesRootDir, "files")
    private val profilesJsonFile = File(profilesRootDir, "profiles.json")
    private val patchedCacheDir = File(appContext.cacheDir, "patched_roms")

    private val lock = Any()
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            encodeDefaults = true
        }

    data class CreatePatchResult(
        val game: Game,
        val profile: PatchProfile,
    )

    fun getAllProfiles(): List<PatchProfile> = readStore().profiles

    fun getProfileForGame(game: Game): PatchProfile? {
        val profileId = PatchedRomContract.extractProfileId(game.fileUri) ?: return null
        return readStore().profiles.firstOrNull { it.id == profileId }
    }

    suspend fun getBaseGames(): List<Game> =
        withContext(Dispatchers.IO) {
            retrogradeDb.gameDao().selectBaseGames()
        }

    suspend fun createPatchedGame(
        baseGame: Game,
        patchUri: Uri,
        customDisplayName: String,
        ignoreCrcMismatch: Boolean,
    ): CreatePatchResult =
        withContext(Dispatchers.IO) {
            if (PatchedRomContract.isPatchedGame(baseGame)) {
                throw PatchException("Pilih ROM asli (bukan ROM hasil patch) sebagai sumber.")
            }

            profilesRootDir.mkdirs()
            storedPatchesDir.mkdirs()
            patchedCacheDir.mkdirs()

            val patchDisplayName = queryFileName(patchUri) ?: "patch.bps"
            val tempPatchFile = File(patchedCacheDir, "tmp_patch_${System.nanoTime()}.patch")
            var tempBaseFile: File? = null
            var tempOutputFile: File? = null

            try {
                copyUriToFile(patchUri, tempPatchFile)
                val format = RomPatcherEngine.detectFormat(tempPatchFile, patchDisplayName)
                val targetExt = expectedRomExtension(baseGame.systemId)

                val patchHash = sha256File(tempPatchFile)
                val profileId =
                    sha256String("${baseGame.fileUri}|${baseGame.fileName}|$patchHash")
                        .take(16)

                tempBaseFile = materializeBaseRomToTemp(baseGame.fileUri, baseGame.fileName, targetExt)
                val finalCacheFile = getCachedRomFile(profileId, targetExt)
                tempOutputFile = File(patchedCacheDir, "tmp_out_${profileId}_${System.nanoTime()}.$targetExt")

                val crcStatus =
                    RomPatcherEngine.applyPatch(
                        sourceFile = tempBaseFile,
                        patchFile = tempPatchFile,
                        outputFile = tempOutputFile,
                        format = format,
                        ignoreCrcMismatch = ignoreCrcMismatch,
                    )

                moveFileAtomically(tempOutputFile, finalCacheFile)
                tempOutputFile = null

                val patchExt =
                    patchDisplayName.substringAfterLast('.', format.extensions.first())
                        .lowercase()
                        .ifBlank { format.extensions.first() }
                val storedPatchFile = File(storedPatchesDir, "$profileId.$patchExt")
                moveFileAtomically(tempPatchFile, storedPatchFile)

                val resolvedName =
                    customDisplayName.trim().ifBlank {
                        patchDisplayName.substringBeforeLast('.').ifBlank { "${baseGame.displayName()} (Patch)" }
                    }

                val profile =
                    PatchProfile(
                        id = profileId,
                        displayName = resolvedName,
                        systemId = baseGame.systemId,
                        baseGameId = baseGame.id,
                        baseGameFileUri = baseGame.fileUri,
                        baseGameFileName = baseGame.fileName,
                        baseGameTitle = baseGame.displayName(),
                        baseGameCoverUrl = baseGame.displayCoverUrl(),
                        patchFileName = patchDisplayName,
                        storedPatchPath = storedPatchFile.absolutePath,
                        format = format,
                        crcStatus = crcStatus,
                        outputExtension = targetExt,
                        ignoreCrcMismatch = ignoreCrcMismatch,
                        createdAtMillis = System.currentTimeMillis(),
                    )

                upsertProfile(profile)

                val syntheticUri = PatchedRomContract.buildUri(profileId)
                val syntheticFileName = "patch_$profileId.$targetExt"
                val existingGame = retrogradeDb.gameDao().selectByFileUri(syntheticUri)
                val savedGame =
                    if (existingGame != null) {
                        val updated =
                            existingGame.copy(
                                title = resolvedName,
                                customName = resolvedName,
                                coverFrontUrl = existingGame.coverFrontUrl ?: baseGame.displayCoverUrl(),
                                lastIndexedAt = System.currentTimeMillis(),
                            )
                        retrogradeDb.gameDao().update(updated)
                        updated
                    } else {
                        val inserted =
                            Game(
                                fileName = syntheticFileName,
                                fileUri = syntheticUri,
                                title = resolvedName,
                                systemId = baseGame.systemId,
                                developer = baseGame.developer,
                                coverFrontUrl = baseGame.displayCoverUrl(),
                                lastIndexedAt = System.currentTimeMillis(),
                                customName = resolvedName,
                            )
                        val rowIds = retrogradeDb.gameDao().insert(listOf(inserted))
                        inserted.copy(id = rowIds.firstOrNull()?.toInt() ?: 0)
                    }

                CreatePatchResult(game = savedGame, profile = profile)
            } finally {
                tempPatchFile.delete()
                tempBaseFile?.delete()
                tempOutputFile?.delete()
            }
        }

    /**
     * Resolves the cached patched ROM file for a patched Game.
     * If Android cleared internal cacheDir, transparently re-applies the stored patch
     * against the original base ROM without user intervention.
     */
    fun resolveOrRebuildPatchedRom(game: Game): File {
        val profile =
            getProfileForGame(game)
                ?: throw PatchException("Profil patch untuk '${game.displayName()}' tidak ditemukan.")

        val cachedFile = getCachedRomFile(profile.id, profile.outputExtension)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return cachedFile
        }

        val storedPatch = File(profile.storedPatchPath)
        if (!storedPatch.exists() || storedPatch.length() <= 0L) {
            throw PatchException(
                "Salinan file patch '${profile.patchFileName}' hilang. Terapkan ulang patch untuk memulihkan.",
            )
        }

        patchedCacheDir.mkdirs()
        var tempBaseFile: File? = null
        val tempOutputFile =
            File(patchedCacheDir, "tmp_rebuild_${profile.id}_${System.nanoTime()}.${profile.outputExtension}")
        return try {
            tempBaseFile =
                materializeBaseRomToTemp(
                    baseFileUri = profile.baseGameFileUri,
                    baseFileName = profile.baseGameFileName,
                    targetExtension = profile.outputExtension,
                )
            RomPatcherEngine.applyPatch(
                sourceFile = tempBaseFile,
                patchFile = storedPatch,
                outputFile = tempOutputFile,
                format = profile.format,
                ignoreCrcMismatch = profile.ignoreCrcMismatch,
            )
            moveFileAtomically(tempOutputFile, cachedFile)
            cachedFile
        } finally {
            tempBaseFile?.delete()
            tempOutputFile.delete()
        }
    }

    suspend fun exportPatchedRom(
        game: Game,
        destinationUri: Uri,
    ) = withContext(Dispatchers.IO) {
        val patchedFile = resolveOrRebuildPatchedRom(game)
        val outputStream =
            appContext.contentResolver.openOutputStream(destinationUri)
                ?: throw PatchException("Gagal membuka lokasi tujuan ekspor.")
        outputStream.use { out ->
            FileInputStream(patchedFile).use { input ->
                input.copyTo(out, BUFFER_SIZE)
            }
        }
    }

    suspend fun renamePatchedProfile(
        game: Game,
        newName: String,
    ) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return@withContext
        val profileId = PatchedRomContract.extractProfileId(game.fileUri)
        if (profileId != null) {
            synchronized(lock) {
                val store = readStore()
                val updated =
                    store.profiles.map { profile ->
                        if (profile.id == profileId) profile.copy(displayName = trimmed) else profile
                    }
                writeStore(PatchProfileStore(updated))
            }
        }
        retrogradeDb.gameDao().update(game.copy(title = trimmed, customName = trimmed))
    }

    suspend fun deletePatchedProfile(game: Game) =
        withContext(Dispatchers.IO) {
            val profileId = PatchedRomContract.extractProfileId(game.fileUri)
            val removedProfile =
                if (profileId != null) {
                    synchronized(lock) {
                        val store = readStore()
                        val target = store.profiles.firstOrNull { it.id == profileId }
                        writeStore(PatchProfileStore(store.profiles.filterNot { it.id == profileId }))
                        target
                    }
                } else {
                    null
                }

            removedProfile?.let { profile ->
                runCatching { File(profile.storedPatchPath).delete() }
                runCatching { getCachedRomFile(profile.id, profile.outputExtension).delete() }
            }
            retrogradeDb.gameDao().delete(listOf(game))
        }

    fun getSuggestedExportFileName(game: Game): String {
        val profile = getProfileForGame(game)
        val ext = profile?.outputExtension ?: expectedRomExtension(game.systemId)
        val sanitized =
            game.displayName()
                .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
                .trim()
                .ifBlank { "patched_rom" }
        return if (sanitized.endsWith(".$ext", ignoreCase = true)) sanitized else "$sanitized.$ext"
    }

    fun queryFileName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun getCachedRomFile(
        profileId: String,
        extension: String,
    ): File = File(patchedCacheDir, "$profileId.$extension")

    private fun expectedRomExtension(systemId: String): String {
        return if (systemId.equals(SystemID.NDS.dbname, ignoreCase = true)) "nds" else "gba"
    }

    private fun materializeBaseRomToTemp(
        baseFileUri: String,
        baseFileName: String,
        targetExtension: String,
    ): File {
        val uri = Uri.parse(baseFileUri)
        val inputStream =
            openUriInputStream(uri)
                ?: throw PatchException(
                    "ROM sumber '$baseFileName' tidak dapat diakses lagi. Pastikan file ROM asli masih ada.",
                )

        val tempFile = File(patchedCacheDir, "tmp_base_${System.nanoTime()}.$targetExtension")
        val isZip = baseFileName.endsWith(".zip", ignoreCase = true) || baseFileUri.endsWith(".zip", ignoreCase = true)

        inputStream.use { rawIn ->
            if (isZip) {
                var extracted = false
                ZipInputStream(rawIn).use { zipIn ->
                    while (true) {
                        val entry = zipIn.nextEntry ?: break
                        if (!entry.isDirectory &&
                            (
                                entry.name.endsWith(".$targetExtension", ignoreCase = true) ||
                                    entry.name.endsWith(".gba", ignoreCase = true) ||
                                    entry.name.endsWith(".nds", ignoreCase = true)
                            )
                        ) {
                            FileOutputStream(tempFile).use { out ->
                                zipIn.copyTo(out, BUFFER_SIZE)
                            }
                            extracted = true
                            break
                        }
                    }
                }
                if (!extracted) {
                    tempFile.delete()
                    throw PatchException("Arsip ZIP tidak berisi file ROM .$targetExtension yang valid.")
                }
            } else {
                FileOutputStream(tempFile).use { out ->
                    rawIn.copyTo(out, BUFFER_SIZE)
                }
            }
        }

        if (!tempFile.exists() || tempFile.length() <= 0L) {
            tempFile.delete()
            throw PatchException("ROM sumber '$baseFileName' kosong atau gagal dibaca.")
        }
        return tempFile
    }

    private fun openUriInputStream(uri: Uri): InputStream? {
        return when (uri.scheme) {
            "file", null -> {
                val path = uri.path ?: return null
                val f = File(path)
                if (f.exists()) FileInputStream(f) else null
            }
            else -> runCatching { appContext.contentResolver.openInputStream(uri) }.getOrNull()
        }
    }

    private fun copyUriToFile(
        uri: Uri,
        dest: File,
    ) {
        val input =
            openUriInputStream(uri)
                ?: throw PatchException("File patch tidak dapat dibaca dari penyimpanan.")
        input.use { stream ->
            FileOutputStream(dest).use { out ->
                stream.copyTo(out, BUFFER_SIZE)
            }
        }
    }

    private fun moveFileAtomically(
        src: File,
        dst: File,
    ) {
        dst.parentFile?.mkdirs()
        if (dst.exists()) dst.delete()
        if (!src.renameTo(dst)) {
            FileInputStream(src).use { input ->
                FileOutputStream(dst).use { out ->
                    input.copyTo(out, BUFFER_SIZE)
                }
            }
            src.delete()
        }
    }

    private fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(BUFFER_SIZE)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256String(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun upsertProfile(profile: PatchProfile) {
        synchronized(lock) {
            val store = readStore()
            val filtered = store.profiles.filterNot { it.id == profile.id }
            writeStore(PatchProfileStore(listOf(profile) + filtered))
        }
    }

    private fun readStore(): PatchProfileStore {
        if (!profilesJsonFile.exists()) return PatchProfileStore()
        return runCatching {
            val raw = profilesJsonFile.readText()
            if (raw.isBlank()) PatchProfileStore() else json.decodeFromString<PatchProfileStore>(raw)
        }.onFailure { error ->
            Timber.w(error, "Failed to read patch profiles JSON")
        }.getOrDefault(PatchProfileStore())
    }

    private fun writeStore(store: PatchProfileStore) {
        profilesRootDir.mkdirs()
        val tmp = File(profilesRootDir, "profiles.json.tmp")
        runCatching {
            val serialized = json.encodeToString(store)
            tmp.writeText(serialized)
            if (!tmp.renameTo(profilesJsonFile)) {
                profilesJsonFile.writeText(serialized)
                tmp.delete()
            }
        }.onFailure { error ->
            Timber.e(error, "Failed to write patch profiles JSON")
            tmp.delete()
        }
    }

    companion object {
        private const val BUFFER_SIZE = 64 * 1024
    }
}
