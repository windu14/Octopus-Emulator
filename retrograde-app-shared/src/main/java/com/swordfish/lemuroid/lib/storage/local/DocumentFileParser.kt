package com.swordfish.lemuroid.lib.storage.local

import android.content.Context
import com.swordfish.lemuroid.common.kotlin.calculateCrc32
import com.swordfish.lemuroid.common.kotlin.toStringCRC32
import com.swordfish.lemuroid.lib.storage.BaseStorageFile
import com.swordfish.lemuroid.lib.storage.StorageFile
import com.swordfish.lemuroid.lib.storage.scanner.SerialScanner
import timber.log.Timber
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

object DocumentFileParser {
    private const val MAX_CHECKED_ENTRIES = 3
    private const val SINGLE_ARCHIVE_THRESHOLD = 0.9
    private const val MAX_SIZE_BIOS_CRC32 = 4L * 1024L * 1024L

    private val SUPPORTED_ROM_EXTENSIONS = setOf("gba", "nds")
    private val BIOS_EXTENSIONS = setOf("bin", "rom")

    fun parseDocumentFile(
        context: Context,
        baseStorageFile: BaseStorageFile,
    ): StorageFile {
        val ext = baseStorageFile.extension.lowercase(Locale.US)
        return when {
            ext == "zip" -> {
                Timber.d("Detected zip file. ${baseStorageFile.name}")
                parseZipFile(context, baseStorageFile)
            }
            ext in SUPPORTED_ROM_EXTENSIONS -> {
                Timber.d("Detected GBA/NDS ROM file. ${baseStorageFile.name}")
                parseRomFileFast(context, baseStorageFile)
            }
            ext in BIOS_EXTENSIONS && baseStorageFile.size <= MAX_SIZE_BIOS_CRC32 -> {
                Timber.d("Detected small BIOS candidate file. ${baseStorageFile.name}")
                parseStandardFile(context, baseStorageFile)
            }
            else -> {
                // Skip opening streams or hashing unrelated files (saves, images, videos, etc.)
                StorageFile(
                    name = baseStorageFile.name,
                    size = baseStorageFile.size,
                    crc = null,
                    serial = null,
                    uri = baseStorageFile.uri,
                    path = baseStorageFile.uri.path,
                    systemID = null,
                )
            }
        }
    }

    /**
     * Reads only the 512-byte cartridge header (under 1ms) instead of hashing tens/hundreds of MB
     * over SAF ContentResolver.
     */
    private fun parseRomFileFast(
        context: Context,
        baseStorageFile: BaseStorageFile,
    ): StorageFile {
        val diskInfo =
            runCatching {
                context.contentResolver.openInputStream(baseStorageFile.uri)
                    ?.use { inputStream -> SerialScanner.extractInfo(baseStorageFile.name, inputStream) }
            }.getOrNull()

        return StorageFile(
            name = baseStorageFile.name,
            size = baseStorageFile.size,
            crc = null,
            serial = diskInfo?.serial,
            uri = baseStorageFile.uri,
            path = baseStorageFile.uri.path,
            systemID = diskInfo?.systemID,
        )
    }

    private fun parseZipFile(
        context: Context,
        baseStorageFile: BaseStorageFile,
    ): StorageFile {
        val inputStream = context.contentResolver.openInputStream(baseStorageFile.uri)
        return ZipInputStream(inputStream).use {
            val gameEntry = findGameEntry(it, baseStorageFile.size)
            if (gameEntry != null) {
                Timber.d("Handing zip file as compressed game: ${baseStorageFile.name}")
                parseCompressedGame(baseStorageFile, gameEntry, it)
            } else {
                Timber.d("Handing zip file as non-game archive: ${baseStorageFile.name}")
                StorageFile(
                    name = baseStorageFile.name,
                    size = baseStorageFile.size,
                    crc = null,
                    serial = null,
                    uri = baseStorageFile.uri,
                    path = baseStorageFile.uri.path,
                    systemID = null,
                )
            }
        }
    }

    private fun parseCompressedGame(
        baseStorageFile: BaseStorageFile,
        entry: ZipEntry,
        zipInputStream: ZipInputStream,
    ): StorageFile {
        Timber.d("Processing zipped entry: ${entry.name}")

        val diskInfo = SerialScanner.extractInfo(entry.name, zipInputStream)

        return StorageFile(
            entry.name,
            entry.size,
            entry.crc.toStringCRC32(),
            diskInfo.serial,
            baseStorageFile.uri,
            baseStorageFile.uri.path,
            diskInfo.systemID,
        )
    }

    private fun parseStandardFile(
        context: Context,
        baseStorageFile: BaseStorageFile,
    ): StorageFile {
        val crc32 =
            if (baseStorageFile.size <= MAX_SIZE_BIOS_CRC32) {
                context.contentResolver.openInputStream(baseStorageFile.uri)?.use { it.calculateCrc32() }
            } else {
                null
            }

        Timber.d("Parsed BIOS candidate file: $baseStorageFile")

        return StorageFile(
            baseStorageFile.name,
            baseStorageFile.size,
            crc32,
            null,
            baseStorageFile.uri,
            baseStorageFile.uri.path,
            null,
        )
    }

    /* Finds a zip entry which we assume is a game. Lemuroid only supports single archive games,
       so we are looking for an entry which occupies a large percentage of the archive space.
       This is very fast heuristic to compute and avoids reading the whole stream in most
       scenarios.*/
    fun findGameEntry(
        openedInputStream: ZipInputStream,
        fileSize: Long = -1,
    ): ZipEntry? {
        for (i in 0..MAX_CHECKED_ENTRIES) {
            val entry = openedInputStream.nextEntry ?: break
            if (!isGameEntry(entry, fileSize)) continue
            return entry
        }
        return null
    }

    private fun isGameEntry(
        entry: ZipEntry,
        fileSize: Long,
    ): Boolean {
        if (fileSize <= 0 || entry.compressedSize <= 0) return false
        return (entry.compressedSize.toFloat() / fileSize.toFloat()) > SINGLE_ARCHIVE_THRESHOLD
    }
}
