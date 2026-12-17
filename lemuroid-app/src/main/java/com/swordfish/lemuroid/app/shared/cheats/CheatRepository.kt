package com.swordfish.lemuroid.app.shared.cheats

import android.content.Context
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.security.MessageDigest

class CheatRepository(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            encodeDefaults = true
        }

    private fun cheatsDirectory(): File {
        val dir = File(appContext.filesDir, CHEATS_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun cheatFileFor(game: Game): File {
        return File(cheatsDirectory(), "${gameKeyFor(game)}.json")
    }

    suspend fun loadCheats(game: Game): List<CheatEntry> =
        withContext(Dispatchers.IO) {
            loadCheatsSync(game)
        }

    fun loadCheatsSync(game: Game): List<CheatEntry> {
        val file = cheatFileFor(game)
        if (!file.exists()) return emptyList()
        return runCatching {
            val content = file.readText()
            if (content.isBlank()) {
                emptyList()
            } else {
                json.decodeFromString<List<CheatEntry>>(content)
                    .sortedBy { it.slotIndex }
            }
        }.onFailure { error ->
            Timber.e(error, "Failed to read cheats for game=%s", game.fileName)
        }.getOrDefault(emptyList())
    }

    suspend fun saveCheats(
        game: Game,
        cheats: List<CheatEntry>,
    ): List<CheatEntry> =
        withContext(Dispatchers.IO) {
            val sorted = cheats.sortedBy { it.slotIndex }
            val file = cheatFileFor(game)
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            runCatching {
                val serialized = json.encodeToString(sorted)
                tmpFile.writeText(serialized)
                if (!tmpFile.renameTo(file)) {
                    file.writeText(serialized)
                    tmpFile.delete()
                }
            }.onFailure { error ->
                Timber.e(error, "Failed to save cheats for game=%s", game.fileName)
                tmpFile.delete()
            }
            sorted
        }

    suspend fun upsertCheat(
        game: Game,
        entry: CheatEntry,
    ): List<CheatEntry> {
        val normalizedCode = CheatCodeNormalizer.normalize(entry.code)
        val sanitizedEntry =
            entry.copy(
                slotIndex = entry.slotIndex.coerceAtLeast(0),
                name = entry.name.trim(),
                code = normalizedCode,
            )

        val existing = loadCheats(game).filterNot { it.id == sanitizedEntry.id }.toMutableList()
        val conflictingIndex = existing.indexOfFirst { it.slotIndex == sanitizedEntry.slotIndex }
        if (conflictingIndex >= 0) {
            val usedSlots = existing.map { it.slotIndex }.toMutableSet()
            usedSlots.add(sanitizedEntry.slotIndex)
            var nextFree = 0
            while (nextFree in usedSlots) {
                nextFree++
            }
            existing[conflictingIndex] = existing[conflictingIndex].copy(slotIndex = nextFree)
        }
        existing.add(sanitizedEntry)
        return saveCheats(game, existing)
    }

    suspend fun toggleCheat(
        game: Game,
        cheatId: String,
        enabled: Boolean,
    ): List<CheatEntry> {
        val updated =
            loadCheats(game).map { entry ->
                if (entry.id == cheatId) entry.copy(enabled = enabled) else entry
            }
        return saveCheats(game, updated)
    }

    suspend fun deleteCheat(
        game: Game,
        cheatId: String,
    ): List<CheatEntry> {
        val updated = loadCheats(game).filterNot { it.id == cheatId }
        return saveCheats(game, updated)
    }

    suspend fun disableAllCheats(game: Game): List<CheatEntry> {
        val updated = loadCheats(game).map { it.copy(enabled = false) }
        return saveCheats(game, updated)
    }

    fun nextAvailableSlotIndex(cheats: List<CheatEntry>): Int {
        val used = cheats.map { it.slotIndex }.toSet()
        var candidate = 0
        while (candidate in used) {
            candidate++
        }
        return candidate
    }

    companion object {
        private const val CHEATS_DIR_NAME = "cheats"

        fun gameKeyFor(game: Game): String {
            val raw = "${game.systemId.lowercase()}|${game.fileName.lowercase()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }.take(24)
        }

        fun applyActiveCheats(
            retroGameView: GLRetroView,
            cheats: List<CheatEntry>,
        ): CheatApplyResult {
            val enabledCheats =
                cheats
                    .asSequence()
                    .filter { it.enabled }
                    .sortedBy { it.slotIndex }
                    .toList()

            return runCatching {
                retroGameView.resetCheats()
                var appliedCount = 0
                var failedCount = 0
                enabledCheats.forEach { cheat ->
                    val normalized = CheatCodeNormalizer.normalize(cheat.code)
                    if (normalized.isNotBlank()) {
                        runCatching {
                            retroGameView.setCheat(
                                index = cheat.slotIndex,
                                enabled = true,
                                code = normalized,
                            )
                            appliedCount++
                        }.onFailure { error ->
                            failedCount++
                            Timber.e(error, "Failed to apply cheat slot=%d", cheat.slotIndex)
                        }
                    } else {
                        failedCount++
                    }
                }
                val state =
                    when {
                        failedCount > 0 && appliedCount == 0 ->
                            com.swordfish.lemuroid.app.shared.status.CheatExecutionState.FAILED
                        appliedCount > 0 ->
                            com.swordfish.lemuroid.app.shared.status.CheatExecutionState.ACTIVE
                        else ->
                            com.swordfish.lemuroid.app.shared.status.CheatExecutionState.IDLE
                    }
                val message =
                    when {
                        failedCount > 0 && appliedCount == 0 -> "Gagal menerapkan $failedCount slot cheat ke core."
                        failedCount > 0 -> "$appliedCount aktif, $failedCount slot gagal diterapkan."
                        appliedCount > 0 -> "$appliedCount slot cheat aktif di core Libretro."
                        else -> "Semua slot cheat dinonaktifkan."
                    }
                CheatApplyResult(
                    appliedCount = appliedCount,
                    failedCount = failedCount,
                    state = state,
                    message = message,
                )
            }.getOrElse { error ->
                Timber.e(error, "Failed to apply active cheats to GLRetroView")
                CheatApplyResult(
                    appliedCount = 0,
                    failedCount = enabledCheats.size.coerceAtLeast(1),
                    state = com.swordfish.lemuroid.app.shared.status.CheatExecutionState.FAILED,
                    message = error.localizedMessage ?: "Core gagal mereset atau menerapkan cheat JNI.",
                )
            }
        }
    }
}

data class CheatApplyResult(
    val appliedCount: Int,
    val failedCount: Int,
    val state: com.swordfish.lemuroid.app.shared.status.CheatExecutionState,
    val message: String,
)
