package com.swordfish.lemuroid.app.shared.cheats

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CheatEntry(
    val id: String = UUID.randomUUID().toString(),
    val slotIndex: Int,
    val name: String,
    val code: String,
    val enabled: Boolean = true,
)

object CheatCodeNormalizer {
    private val MULTIPLE_SPACES_REGEX = Regex("[ \\t]+")
    private val PLUS_SEPARATOR_REGEX = Regex("\\s*\\+\\s*")

    fun normalize(rawCode: String): String {
        val lines =
            rawCode
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .split('\n')
                .map { line ->
                    line.trim()
                        .replace(MULTIPLE_SPACES_REGEX, " ")
                        .replace(PLUS_SEPARATOR_REGEX, "+")
                        .trim('+')
                }
                .filter { it.isNotBlank() }

        return lines
            .joinToString("+")
            .replace(Regex("\\++"), "+")
            .trim('+')
    }
}
