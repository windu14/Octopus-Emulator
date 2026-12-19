package com.swordfish.lemuroid.app.shared.status

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

@Serializable
enum class CheatExecutionState {
    IDLE,
    ACTIVE,
    FAILED,
    UNSUPPORTED,
}

@Serializable
enum class ShaderExecutionState {
    IDLE,
    ACTIVE,
    FALLBACK_DEFAULT,
    FAILED,
}

@Serializable
enum class PatchExecutionState {
    IDLE,
    ACTIVE,
    FAILED,
}

@Serializable
data class CheatRuntimeStatus(
    val gameName: String = "",
    val appliedCount: Int = 0,
    val failedCount: Int = 0,
    val state: CheatExecutionState = CheatExecutionState.IDLE,
    val message: String = "",
    val updatedAtMillis: Long = 0L,
)

@Serializable
data class ShaderRuntimeStatus(
    val gameName: String = "",
    val shaderName: String = "",
    val isCustom: Boolean = false,
    val state: ShaderExecutionState = ShaderExecutionState.IDLE,
    val message: String = "",
    val updatedAtMillis: Long = 0L,
)

@Serializable
data class PatchRuntimeStatus(
    val gameName: String = "",
    val patchName: String = "",
    val format: String = "",
    val crcStatus: String = "",
    val state: PatchExecutionState = PatchExecutionState.IDLE,
    val message: String = "",
    val updatedAtMillis: Long = 0L,
)

@Serializable
data class CoreRuntimeStatus(
    val gameName: String = "",
    val systemId: String = "",
    val coreDisplayName: String = "",
    val coreFileName: String = "",
    val updatedAtMillis: Long = 0L,
)

@Serializable
data class RuntimeStatusSnapshot(
    val core: CoreRuntimeStatus = CoreRuntimeStatus(),
    val cheat: CheatRuntimeStatus = CheatRuntimeStatus(),
    val shader: ShaderRuntimeStatus = ShaderRuntimeStatus(),
    val patch: PatchRuntimeStatus = PatchRuntimeStatus(),
)

/**
 * Cross-process-safe runtime status tracker persisted as atomic JSON inside app filesDir,
 * so GameActivity (:game process) and MainActivity (main process) stay cleanly synchronized.
 */
class RuntimeStatusTracker(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val statusFile = File(appContext.filesDir, STATUS_FILE_NAME)
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            encodeDefaults = true
        }

    private val lock = Any()
    private val _snapshot = MutableStateFlow(readSnapshotFromDisk())
    val snapshot: StateFlow<RuntimeStatusSnapshot> = _snapshot.asStateFlow()

    fun refresh(): RuntimeStatusSnapshot {
        val loaded = readSnapshotFromDisk()
        _snapshot.value = loaded
        return loaded
    }

    fun recordCoreStatus(
        gameName: String,
        systemId: String,
        coreDisplayName: String,
        coreFileName: String,
    ): RuntimeStatusSnapshot {
        val updated =
            synchronized(lock) {
                val current = readSnapshotFromDisk()
                val next =
                    current.copy(
                        core =
                            CoreRuntimeStatus(
                                gameName = gameName,
                                systemId = systemId,
                                coreDisplayName = coreDisplayName,
                                coreFileName = coreFileName,
                                updatedAtMillis = System.currentTimeMillis(),
                            ),
                    )
                writeSnapshotToDisk(next)
                next
            }
        _snapshot.value = updated
        return updated
    }

    fun recordCheatStatus(
        gameName: String,
        appliedCount: Int,
        failedCount: Int,
        state: CheatExecutionState,
        message: String,
    ): RuntimeStatusSnapshot {
        val updated =
            synchronized(lock) {
                val current = readSnapshotFromDisk()
                val next =
                    current.copy(
                        cheat =
                            CheatRuntimeStatus(
                                gameName = gameName,
                                appliedCount = appliedCount,
                                failedCount = failedCount,
                                state = state,
                                message = message,
                                updatedAtMillis = System.currentTimeMillis(),
                            ),
                    )
                writeSnapshotToDisk(next)
                next
            }
        _snapshot.value = updated
        return updated
    }

    fun recordShaderStatus(
        gameName: String,
        shaderName: String,
        isCustom: Boolean,
        state: ShaderExecutionState,
        message: String,
    ): RuntimeStatusSnapshot {
        val updated =
            synchronized(lock) {
                val current = readSnapshotFromDisk()
                val next =
                    current.copy(
                        shader =
                            ShaderRuntimeStatus(
                                gameName = gameName,
                                shaderName = shaderName,
                                isCustom = isCustom,
                                state = state,
                                message = message,
                                updatedAtMillis = System.currentTimeMillis(),
                            ),
                    )
                writeSnapshotToDisk(next)
                next
            }
        _snapshot.value = updated
        return updated
    }

    fun recordPatchStatus(
        gameName: String,
        patchName: String,
        format: String,
        crcStatus: String,
        state: PatchExecutionState,
        message: String,
    ): RuntimeStatusSnapshot {
        val updated =
            synchronized(lock) {
                val current = readSnapshotFromDisk()
                val next =
                    current.copy(
                        patch =
                            PatchRuntimeStatus(
                                gameName = gameName,
                                patchName = patchName,
                                format = format,
                                crcStatus = crcStatus,
                                state = state,
                                message = message,
                                updatedAtMillis = System.currentTimeMillis(),
                            ),
                    )
                writeSnapshotToDisk(next)
                next
            }
        _snapshot.value = updated
        return updated
    }

    fun clearLogs(): RuntimeStatusSnapshot {
        val cleared =
            synchronized(lock) {
                val empty = RuntimeStatusSnapshot()
                writeSnapshotToDisk(empty)
                empty
            }
        _snapshot.value = cleared
        return cleared
    }

    private fun readSnapshotFromDisk(): RuntimeStatusSnapshot {
        if (!statusFile.exists()) return RuntimeStatusSnapshot()
        return runCatching {
            val raw = statusFile.readText()
            if (raw.isBlank()) {
                RuntimeStatusSnapshot()
            } else {
                json.decodeFromString<RuntimeStatusSnapshot>(raw)
            }
        }.onFailure { error ->
            Timber.w(error, "Failed to decode runtime status snapshot")
        }.getOrDefault(RuntimeStatusSnapshot())
    }

    private fun writeSnapshotToDisk(snapshot: RuntimeStatusSnapshot) {
        val tmpFile = File(statusFile.parentFile, "$STATUS_FILE_NAME.tmp")
        runCatching {
            val serialized = json.encodeToString(snapshot)
            tmpFile.writeText(serialized)
            if (!tmpFile.renameTo(statusFile)) {
                statusFile.writeText(serialized)
                tmpFile.delete()
            }
        }.onFailure { error ->
            Timber.e(error, "Failed to persist runtime status snapshot")
            tmpFile.delete()
        }
    }

    companion object {
        private const val STATUS_FILE_NAME = "runtime_status.json"
    }
}
