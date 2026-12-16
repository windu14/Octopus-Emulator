package com.swordfish.lemuroid.metadata.libretrodb

import com.swordfish.lemuroid.common.kotlin.filterNullable
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.covers.OctopusCoverResolver
import com.swordfish.lemuroid.lib.library.metadata.GameMetadata
import com.swordfish.lemuroid.lib.library.metadata.GameMetadataProvider
import com.swordfish.lemuroid.lib.storage.StorageFile
import com.swordfish.lemuroid.metadata.libretrodb.db.LibretroDBManager
import com.swordfish.lemuroid.metadata.libretrodb.db.LibretroDatabase
import com.swordfish.lemuroid.metadata.libretrodb.db.entity.LibretroRom
import timber.log.Timber
import java.util.Locale

class LibretroDBMetadataProvider(
    private val ovgdbManager: LibretroDBManager,
) : GameMetadataProvider {
    private val sortedSystemIds: List<String> by lazy {
        SystemID.values()
            .map { it.dbname }
            .sortedByDescending { it.length }
    }

    /**
     * Strictly local, zero-network metadata extraction so ROM scanning finishes in milliseconds.
     * Online cover artwork is resolved asynchronously after indexing completes.
     */
    override suspend fun retrieveMetadata(storageFile: StorageFile): GameMetadata? {
        val db = ovgdbManager.dbInstance

        Timber.d("Looking metadata for file: $storageFile")

        val dbMetadata =
            if (db != null) {
                runCatching {
                    findByCRC(storageFile, db)
                        ?: findBySerial(storageFile, db)
                        ?: findByFilename(db, storageFile)
                        ?: findByPathAndFilename(db, storageFile)
                }.onFailure {
                    Timber.w(it, "Local LibretroDB lookup failed for ${storageFile.name}; falling back.")
                }.getOrNull()
            } else {
                null
            }

        val metadata =
            dbMetadata
                ?: runCatching {
                    findByUniqueExtension(storageFile)
                        ?: findByKnownSystem(storageFile)
                        ?: findByPathAndSupportedExtension(storageFile)
                }.getOrElse {
                    Timber.e(it, "Error in retrieving $storageFile metadata... Skipping.")
                    null
                }

        metadata?.let { Timber.d("Metadata retrieved for item: $it") }

        return metadata
    }

    private fun convertToGameMetadata(rom: LibretroRom): GameMetadata? {
        val system = extractGameSystem(rom) ?: return null
        val thumbnail =
            rom.name?.takeIf { it.isNotBlank() }?.let { canonicalName ->
                OctopusCoverResolver.buildLibretroBoxartUrl(system, canonicalName)
            }
        return GameMetadata(
            name = rom.name,
            romName = rom.romName,
            thumbnail = thumbnail,
            system = rom.system,
            developer = rom.developer,
        )
    }

    private suspend fun findByFilename(
        db: LibretroDatabase,
        file: StorageFile,
    ): GameMetadata? {
        return db.gameDao().findByFileName(file.name)
            .filterNullable { extractGameSystem(it)?.scanOptions?.scanByFilename == true }
            ?.let { convertToGameMetadata(it) }
    }

    private suspend fun findByPathAndFilename(
        db: LibretroDatabase,
        file: StorageFile,
    ): GameMetadata? {
        return db.gameDao().findByFileName(file.name)
            .filterNullable { extractGameSystem(it)?.scanOptions?.scanByPathAndFilename == true }
            .filterNullable { rom ->
                extractGameSystem(rom)?.let { parentContainsSystem(file.path, it.id.dbname) } == true
            }
            ?.let { convertToGameMetadata(it) }
    }

    private fun findByPathAndSupportedExtension(file: StorageFile): GameMetadata? {
        val system =
            sortedSystemIds
                .filter { parentContainsSystem(file.path, it) }
                .mapNotNull { GameSystem.findByIdOrNull(it) }
                .filter { it.scanOptions.scanByPathAndSupportedExtensions }
                .firstOrNull { it.supportedExtensions.contains(file.extension) }

        return system?.let { buildLocalMetadata(file, it) }
    }

    private fun parentContainsSystem(
        parent: String?,
        dbname: String,
    ): Boolean {
        return parent?.lowercase(Locale.getDefault())?.contains(dbname) == true
    }

    private suspend fun findByCRC(
        file: StorageFile,
        db: LibretroDatabase,
    ): GameMetadata? {
        if (file.crc == null || file.crc == "0") return null
        return file.crc?.let { crc32 -> db.gameDao().findByCRC(crc32) }
            ?.let { convertToGameMetadata(it) }
    }

    private suspend fun findBySerial(
        file: StorageFile,
        db: LibretroDatabase,
    ): GameMetadata? {
        val serial = file.serial ?: return null
        val exactMatch = db.gameDao().findBySerial(serial)
        if (exactMatch != null) {
            return convertToGameMetadata(exactMatch)
        }

        val systemDbName =
            file.systemID?.dbname
                ?: GameSystem.findByUniqueFileExtension(file.extension)?.id?.dbname
                ?: return null

        return db.gameDao().findBySerialLike("%$serial%", systemDbName)
            ?.let { convertToGameMetadata(it) }
    }

    private fun findByKnownSystem(file: StorageFile): GameMetadata? {
        val systemID = file.systemID ?: return null
        val system = GameSystem.findByIdOrNull(systemID.dbname) ?: return null
        return buildLocalMetadata(file, system)
    }

    private fun findByUniqueExtension(file: StorageFile): GameMetadata? {
        val system = GameSystem.findByUniqueFileExtension(file.extension)

        if (system?.scanOptions?.scanByUniqueExtension == false) {
            return null
        }

        return system?.let { buildLocalMetadata(file, it) }
    }

    private fun buildLocalMetadata(
        file: StorageFile,
        system: GameSystem,
    ): GameMetadata {
        return GameMetadata(
            name = file.extensionlessName,
            romName = file.name,
            thumbnail = null,
            system = system.id.dbname,
            developer = null,
        )
    }

    private fun extractGameSystem(rom: LibretroRom): GameSystem? {
        val systemId = rom.system ?: return null
        return GameSystem.findByIdOrNull(systemId)
    }
}
