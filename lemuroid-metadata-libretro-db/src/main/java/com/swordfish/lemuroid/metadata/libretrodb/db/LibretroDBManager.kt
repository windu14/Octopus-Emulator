package com.swordfish.lemuroid.metadata.libretrodb.db

import android.content.Context
import androidx.room.Room
import timber.log.Timber

class LibretroDBManager(private val context: Context) {
    companion object {
        private const val DB_NAME = "libretro-db"
        private const val ASSET_NAME = "libretro-db.sqlite"
    }

    val dbInstance: LibretroDatabase? by lazy {
        if (!hasBundledDatabaseAsset()) {
            Timber.i("Bundled $ASSET_NAME asset not present; using online cover resolver.")
            return@lazy null
        }

        runCatching {
            Room.databaseBuilder(context, LibretroDatabase::class.java, DB_NAME)
                .createFromAsset(ASSET_NAME)
                .fallbackToDestructiveMigration()
                .build()
        }.onFailure {
            Timber.w(it, "Failed to initialize $ASSET_NAME; falling back to online cover resolver.")
        }.getOrNull()
    }

    private fun hasBundledDatabaseAsset(): Boolean {
        return runCatching {
            context.assets.open(ASSET_NAME).use { true }
        }.getOrDefault(false)
    }
}
