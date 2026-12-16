package com.swordfish.lemuroid.lib.storage.scanner

import com.swordfish.lemuroid.lib.library.SystemID
import java.io.InputStream
import java.util.Locale

object SerialScanner {
    private const val HEADER_READ_SIZE = 512
    private const val GBA_FIXED_VALUE_OFFSET = 0xB2
    private const val GBA_FIXED_VALUE = 0x96
    private const val GBA_GAME_CODE_OFFSET = 0xAC
    private const val NDS_GAME_CODE_OFFSET = 0x0C
    private const val NDS_LOGO_CRC_OFFSET = 0x15C
    private const val GAME_CODE_LENGTH = 4

    data class DiskInfo(val serial: String?, val systemID: SystemID?)

    fun extractInfo(
        fileName: String,
        inputStream: InputStream,
    ): DiskInfo {
        val lowerName = fileName.lowercase(Locale.US)
        return when {
            lowerName.endsWith(".gba") -> extractGbaInfo(inputStream)
            lowerName.endsWith(".nds") -> extractNdsInfo(inputStream)
            else -> DiskInfo(null, null)
        }
    }

    private fun extractGbaInfo(inputStream: InputStream): DiskInfo {
        val header = readHeaderBytes(inputStream, HEADER_READ_SIZE)
        if (header.size <= GBA_FIXED_VALUE_OFFSET) {
            return DiskInfo(null, SystemID.GBA)
        }

        val fixedByte = header[GBA_FIXED_VALUE_OFFSET].toInt() and 0xFF
        val gameCode = extractGameCode(header, GBA_GAME_CODE_OFFSET)
        val validatedCode = if (fixedByte == GBA_FIXED_VALUE) gameCode else null
        return DiskInfo(serial = validatedCode, systemID = SystemID.GBA)
    }

    private fun extractNdsInfo(inputStream: InputStream): DiskInfo {
        val header = readHeaderBytes(inputStream, HEADER_READ_SIZE)
        if (header.size < NDS_GAME_CODE_OFFSET + GAME_CODE_LENGTH) {
            return DiskInfo(null, SystemID.NDS)
        }

        val gameCode = extractGameCode(header, NDS_GAME_CODE_OFFSET)
        val hasValidLogoCrc =
            header.size >= NDS_LOGO_CRC_OFFSET + 2 &&
                (header[NDS_LOGO_CRC_OFFSET].toInt() and 0xFF) == 0x56 &&
                (header[NDS_LOGO_CRC_OFFSET + 1].toInt() and 0xFF) == 0xCF

        val validatedCode =
            when {
                gameCode == null -> null
                hasValidLogoCrc -> gameCode
                // Allow valid 4-char uppercase codes even on trimmed or patched NDS ROMs
                gameCode.all { it in 'A'..'Z' || it in '0'..'9' } -> gameCode
                else -> null
            }
        return DiskInfo(serial = validatedCode, systemID = SystemID.NDS)
    }

    private fun readHeaderBytes(
        inputStream: InputStream,
        maxBytes: Int,
    ): ByteArray {
        val buffer = ByteArray(maxBytes)
        var totalRead = 0
        while (totalRead < maxBytes) {
            val read = inputStream.read(buffer, totalRead, maxBytes - totalRead)
            if (read <= 0) break
            totalRead += read
        }
        return if (totalRead == maxBytes) buffer else buffer.copyOf(totalRead)
    }

    private fun extractGameCode(
        header: ByteArray,
        offset: Int,
    ): String? {
        if (header.size < offset + GAME_CODE_LENGTH) return null
        val chars = CharArray(GAME_CODE_LENGTH)
        for (i in 0 until GAME_CODE_LENGTH) {
            val value = header[offset + i].toInt() and 0xFF
            if (value !in 0x30..0x39 && value !in 0x41..0x5A) {
                return null
            }
            chars[i] = value.toChar()
        }
        return String(chars)
    }
}
