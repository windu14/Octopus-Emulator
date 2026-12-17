package com.swordfish.lemuroid.lib.patching

import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.serialization.Serializable

@Serializable
enum class PatchFormat(val displayName: String, val extensions: Set<String>) {
    IPS("IPS", setOf("ips")),
    UPS("UPS", setOf("ups")),
    BPS("BPS", setOf("bps")),
    VCDIFF("xdelta / VCDIFF", setOf("xdelta", "xdelta3", "vcdiff")),
    ;

    companion object {
        fun fromExtension(ext: String?): PatchFormat? {
            val normalized = ext?.lowercase()?.trimStart('.') ?: return null
            return entries.firstOrNull { normalized in it.extensions }
        }
    }
}

@Serializable
enum class PatchCrcStatus(val label: String) {
    VERIFIED("CRC32 terverifikasi"),
    IGNORED_MISMATCH("CRC32 diabaikan"),
    NOT_APPLICABLE("Tanpa cek CRC32"),
}

@Serializable
data class PatchProfile(
    val id: String,
    val displayName: String,
    val systemId: String,
    val baseGameId: Int,
    val baseGameFileUri: String,
    val baseGameFileName: String,
    val baseGameTitle: String,
    val baseGameCoverUrl: String? = null,
    val patchFileName: String,
    val storedPatchPath: String,
    val format: PatchFormat,
    val crcStatus: PatchCrcStatus,
    val outputExtension: String,
    val ignoreCrcMismatch: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class PatchProfileStore(
    val profiles: List<PatchProfile> = emptyList(),
)

class PatchException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

object PatchedRomContract {
    const val URI_PREFIX = "octopus-patch://"

    fun buildUri(profileId: String): String = "$URI_PREFIX$profileId"

    fun isPatchedUri(fileUri: String?): Boolean = fileUri?.startsWith(URI_PREFIX) == true

    fun isPatchedGame(game: Game): Boolean = isPatchedUri(game.fileUri)

    fun extractProfileId(fileUri: String): String? {
        if (!fileUri.startsWith(URI_PREFIX)) return null
        return fileUri.removePrefix(URI_PREFIX).takeIf { it.isNotBlank() }
    }
}
