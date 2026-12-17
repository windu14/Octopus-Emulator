package com.swordfish.lemuroid.lib.patching

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.zip.Adler32
import java.util.zip.CRC32

/**
 * Pure Kotlin streaming ROM soft-patcher supporting IPS, UPS, BPS, and RFC 3284 VCDIFF (.xdelta).
 * Uses RandomAccessFile and fixed-size streaming buffers so large NDS ROMs (128–512 MB) never
 * require full-file heap allocations.
 */
object RomPatcherEngine {
    private const val BUFFER_SIZE = 64 * 1024

    fun detectFormat(
        patchFile: File,
        fileName: String? = null,
    ): PatchFormat {
        val header = ByteArray(5)
        val readCount =
            FileInputStream(patchFile).use { input ->
                input.read(header)
            }
        if (readCount >= 5 &&
            header[0] == 'P'.code.toByte() &&
            header[1] == 'A'.code.toByte() &&
            header[2] == 'T'.code.toByte() &&
            header[3] == 'C'.code.toByte() &&
            header[4] == 'H'.code.toByte()
        ) {
            return PatchFormat.IPS
        }
        if (readCount >= 4 &&
            header[0] == 'U'.code.toByte() &&
            header[1] == 'P'.code.toByte() &&
            header[2] == 'S'.code.toByte() &&
            header[3] == '1'.code.toByte()
        ) {
            return PatchFormat.UPS
        }
        if (readCount >= 4 &&
            header[0] == 'B'.code.toByte() &&
            header[1] == 'P'.code.toByte() &&
            header[2] == 'S'.code.toByte() &&
            header[3] == '1'.code.toByte()
        ) {
            return PatchFormat.BPS
        }
        if (readCount >= 4 &&
            (header[0].toInt() and 0xFF) == 0xD6 &&
            (header[1].toInt() and 0xFF) == 0xC3 &&
            (header[2].toInt() and 0xFF) == 0xC4 &&
            (header[3].toInt() and 0xFF) == 0x00
        ) {
            return PatchFormat.VCDIFF
        }

        val ext = fileName?.substringAfterLast('.', "") ?: patchFile.extension
        return PatchFormat.fromExtension(ext)
            ?: throw PatchException(
                "Format file patch tidak dikenali. Gunakan file .ips, .ups, .bps, atau .xdelta/.vcdiff yang valid.",
            )
    }

    fun applyPatch(
        sourceFile: File,
        patchFile: File,
        outputFile: File,
        format: PatchFormat,
        ignoreCrcMismatch: Boolean,
    ): PatchCrcStatus {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) {
            throw PatchException("ROM sumber tidak ditemukan atau kosong.")
        }
        if (!patchFile.exists() || patchFile.length() <= 0L) {
            throw PatchException("File patch tidak ditemukan atau kosong.")
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) {
            outputFile.delete()
        }

        return try {
            when (format) {
                PatchFormat.IPS -> IpsPatcher.apply(sourceFile, patchFile, outputFile)
                PatchFormat.UPS -> UpsPatcher.apply(sourceFile, patchFile, outputFile, ignoreCrcMismatch)
                PatchFormat.BPS -> BpsPatcher.apply(sourceFile, patchFile, outputFile, ignoreCrcMismatch)
                PatchFormat.VCDIFF -> VcdiffPatcher.apply(sourceFile, patchFile, outputFile, ignoreCrcMismatch)
            }
        } catch (e: PatchException) {
            outputFile.delete()
            throw e
        } catch (e: OutOfMemoryError) {
            outputFile.delete()
            throw PatchException("Memori perangkat tidak mencukupi saat memproses patch ini.", e)
        } catch (e: Exception) {
            outputFile.delete()
            throw PatchException("Gagal menerapkan patch ${format.displayName}: ${e.message ?: "kesalahan I/O"}.", e)
        }
    }

    internal fun copyFileStreaming(
        source: File,
        destination: File,
        targetSize: Long? = null,
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        FileInputStream(source).use { input ->
            FileOutputStream(destination).use { output ->
                var remaining = targetSize ?: Long.MAX_VALUE
                while (remaining > 0L) {
                    val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                    val read = input.read(buffer, 0, toRead)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    remaining -= read
                }
            }
        }
        if (targetSize != null) {
            RandomAccessFile(destination, "rw").use { raf ->
                raf.setLength(targetSize)
            }
        }
    }

    internal fun computeFileCrc32(
        file: File,
        lengthLimit: Long = file.length(),
    ): Long {
        val crc = CRC32()
        val buffer = ByteArray(BUFFER_SIZE)
        FileInputStream(file).use { input ->
            var remaining = lengthLimit.coerceAtLeast(0L)
            while (remaining > 0L) {
                val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                val read = input.read(buffer, 0, toRead)
                if (read <= 0) break
                crc.update(buffer, 0, read)
                remaining -= read
            }
        }
        return crc.value and 0xFFFFFFFFL
    }

    internal fun readLeUInt32(
        raf: RandomAccessFile,
        offset: Long,
    ): Long {
        raf.seek(offset)
        val b0 = raf.readUnsignedByte().toLong()
        val b1 = raf.readUnsignedByte().toLong()
        val b2 = raf.readUnsignedByte().toLong()
        val b3 = raf.readUnsignedByte().toLong()
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    internal fun formatHexCrc(crc: Long): String = String.format("%08X", crc and 0xFFFFFFFFL)
}

internal object IpsPatcher {
    private const val CHUNK_SIZE = 64 * 1024

    fun apply(
        sourceFile: File,
        patchFile: File,
        outputFile: File,
    ): PatchCrcStatus {
        RomPatcherEngine.copyFileStreaming(sourceFile, outputFile)

        BufferedInputStream(FileInputStream(patchFile), CHUNK_SIZE).use { patchIn ->
            val header = ByteArray(5)
            if (!readFullyOrFalse(patchIn, header) || String(header, Charsets.US_ASCII) != "PATCH") {
                throw PatchException("Header file IPS tidak valid (harus diawali 'PATCH').")
            }

            RandomAccessFile(outputFile, "rw").use { outRaf ->
                val offsetBuf = ByteArray(3)
                val dataBuf = ByteArray(CHUNK_SIZE)

                while (true) {
                    if (!readFullyOrFalse(patchIn, offsetBuf)) {
                        throw PatchException("File patch IPS terpotong sebelum penanda EOF.")
                    }

                    // Check "EOF" marker (0x45, 0x4F, 0x46)
                    if (offsetBuf[0] == 0x45.toByte() &&
                        offsetBuf[1] == 0x4F.toByte() &&
                        offsetBuf[2] == 0x46.toByte()
                    ) {
                        val truncBuf = ByteArray(3)
                        if (readFullyOrFalse(patchIn, truncBuf)) {
                            val truncSize =
                                ((truncBuf[0].toInt() and 0xFF) shl 16) or
                                    ((truncBuf[1].toInt() and 0xFF) shl 8) or
                                    (truncBuf[2].toInt() and 0xFF)
                            outRaf.setLength(truncSize.toLong())
                        }
                        break
                    }

                    val offset =
                        (
                            ((offsetBuf[0].toInt() and 0xFF) shl 16) or
                                ((offsetBuf[1].toInt() and 0xFF) shl 8) or
                                (offsetBuf[2].toInt() and 0xFF)
                        ).toLong()

                    val sizeHi = patchIn.read()
                    val sizeLo = patchIn.read()
                    if (sizeHi < 0 || sizeLo < 0) {
                        throw PatchException("Data ukuran blok pada patch IPS tidak lengkap.")
                    }
                    val size = (sizeHi shl 8) or sizeLo

                    outRaf.seek(offset)
                    if (size == 0) {
                        // RLE record
                        val rleHi = patchIn.read()
                        val rleLo = patchIn.read()
                        val fillValue = patchIn.read()
                        if (rleHi < 0 || rleLo < 0 || fillValue < 0) {
                            throw PatchException("Data RLE pada patch IPS tidak lengkap.")
                        }
                        var remaining = (rleHi shl 8) or rleLo
                        val fillLen = minOf(remaining, dataBuf.size)
                        dataBuf.fill(fillValue.toByte(), 0, fillLen)
                        while (remaining > 0) {
                            val toWrite = minOf(remaining, dataBuf.size)
                            outRaf.write(dataBuf, 0, toWrite)
                            remaining -= toWrite
                        }
                    } else {
                        var remaining = size
                        while (remaining > 0) {
                            val toRead = minOf(remaining, dataBuf.size)
                            val read = patchIn.read(dataBuf, 0, toRead)
                            if (read <= 0) {
                                throw PatchException("Data payload pada patch IPS terpotong.")
                            }
                            outRaf.write(dataBuf, 0, read)
                            remaining -= read
                        }
                    }
                }
            }
        }

        return PatchCrcStatus.NOT_APPLICABLE
    }

    private fun readFullyOrFalse(
        input: InputStream,
        buffer: ByteArray,
    ): Boolean {
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read < 0) return false
            total += read
        }
        return true
    }
}

internal object UpsPatcher {
    private const val CHUNK_SIZE = 64 * 1024

    fun apply(
        sourceFile: File,
        patchFile: File,
        outputFile: File,
        ignoreCrcMismatch: Boolean,
    ): PatchCrcStatus {
        val patchLen = patchFile.length()
        if (patchLen < 16L) {
            throw PatchException("File patch UPS terlalu kecil atau rusak.")
        }

        val expectedSourceCrc: Long
        val expectedTargetCrc: Long
        val expectedPatchCrc: Long
        RandomAccessFile(patchFile, "r").use { patchRaf ->
            val magic = ByteArray(4)
            patchRaf.readFully(magic)
            if (String(magic, Charsets.US_ASCII) != "UPS1") {
                throw PatchException("Header file UPS tidak valid (harus diawali 'UPS1').")
            }
            expectedSourceCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 12L)
            expectedTargetCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 8L)
            expectedPatchCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 4L)
        }

        val actualPatchCrc = RomPatcherEngine.computeFileCrc32(patchFile, patchLen - 4L)
        if (actualPatchCrc != expectedPatchCrc) {
            throw PatchException(
                "File patch UPS rusak (CRC32 patch tidak cocok: " +
                    "${RomPatcherEngine.formatHexCrc(actualPatchCrc)} != " +
                    "${RomPatcherEngine.formatHexCrc(expectedPatchCrc)}).",
            )
        }

        var crcMismatchDetected = false
        val actualSourceCrc = RomPatcherEngine.computeFileCrc32(sourceFile)

        BufferedInputStream(FileInputStream(patchFile), CHUNK_SIZE).use { patchIn ->
            // Skip "UPS1"
            repeat(4) { patchIn.read() }
            val reader = CountingInputStream(patchIn, initialOffset = 4L)

            val sourceSize = readUpsVlv(reader)
            val targetSize = readUpsVlv(reader)

            if (sourceFile.length() != sourceSize || actualSourceCrc != expectedSourceCrc) {
                if (!ignoreCrcMismatch) {
                    throw PatchException(
                        "ROM sumber tidak cocok dengan patch UPS (CRC32 ROM: " +
                            "${RomPatcherEngine.formatHexCrc(actualSourceCrc)}, diharapkan: " +
                            "${RomPatcherEngine.formatHexCrc(expectedSourceCrc)}). " +
                            "Pastikan region/versi ROM benar atau aktifkan opsi abaikan CRC32.",
                    )
                }
                crcMismatchDetected = true
            }

            RomPatcherEngine.copyFileStreaming(sourceFile, outputFile, targetSize = targetSize)

            val payloadEnd = patchLen - 12L
            val sourceLen = sourceFile.length()
            RandomAccessFile(sourceFile, "r").use { srcRaf ->
                RandomAccessFile(outputFile, "rw").use { outRaf ->
                    var currentPos = 0L
                    val xorChunk = ByteArray(4096)
                    val srcChunk = ByteArray(4096)

                    while (reader.position < payloadEnd) {
                        val relOffset = readUpsVlv(reader)
                        currentPos += relOffset

                        var chunkCount = 0
                        while (reader.position < payloadEnd) {
                            val b = reader.readByteOrThrow()
                            if (b == 0) {
                                flushXorChunk(
                                    srcRaf,
                                    outRaf,
                                    sourceLen,
                                    targetSize,
                                    currentPos - chunkCount,
                                    xorChunk,
                                    srcChunk,
                                    chunkCount,
                                )
                                chunkCount = 0
                                currentPos++
                                break
                            }
                            xorChunk[chunkCount++] = b.toByte()
                            currentPos++
                            if (chunkCount == xorChunk.size) {
                                flushXorChunk(
                                    srcRaf,
                                    outRaf,
                                    sourceLen,
                                    targetSize,
                                    currentPos - chunkCount,
                                    xorChunk,
                                    srcChunk,
                                    chunkCount,
                                )
                                chunkCount = 0
                            }
                        }
                        if (chunkCount > 0) {
                            flushXorChunk(
                                srcRaf,
                                outRaf,
                                sourceLen,
                                targetSize,
                                currentPos - chunkCount,
                                xorChunk,
                                srcChunk,
                                chunkCount,
                            )
                        }
                    }
                }
            }
        }

        val actualTargetCrc = RomPatcherEngine.computeFileCrc32(outputFile)
        if (actualTargetCrc != expectedTargetCrc) {
            if (!ignoreCrcMismatch) {
                throw PatchException(
                    "Verifikasi CRC32 hasil patch UPS gagal (" +
                        "${RomPatcherEngine.formatHexCrc(actualTargetCrc)} != " +
                        "${RomPatcherEngine.formatHexCrc(expectedTargetCrc)}).",
                )
            }
            crcMismatchDetected = true
        }

        return if (crcMismatchDetected) PatchCrcStatus.IGNORED_MISMATCH else PatchCrcStatus.VERIFIED
    }

    private fun flushXorChunk(
        srcRaf: RandomAccessFile,
        outRaf: RandomAccessFile,
        sourceLen: Long,
        targetLen: Long,
        startOffset: Long,
        xorChunk: ByteArray,
        srcChunk: ByteArray,
        count: Int,
    ) {
        if (count <= 0 || startOffset >= targetLen) return
        val writable = minOf(count.toLong(), targetLen - startOffset).toInt()
        if (writable <= 0) return

        val readableFromSource =
            if (startOffset < sourceLen) {
                minOf(writable.toLong(), sourceLen - startOffset).toInt()
            } else {
                0
            }

        if (readableFromSource > 0) {
            srcRaf.seek(startOffset)
            srcRaf.readFully(srcChunk, 0, readableFromSource)
        }
        if (readableFromSource < writable) {
            srcChunk.fill(0, readableFromSource, writable)
        }

        for (i in 0 until writable) {
            srcChunk[i] = (srcChunk[i].toInt() xor xorChunk[i].toInt()).toByte()
        }

        outRaf.seek(startOffset)
        outRaf.write(srcChunk, 0, writable)
    }

    private fun readUpsVlv(reader: CountingInputStream): Long {
        var data = 0L
        var shift = 1L
        while (true) {
            val x = reader.readByteOrThrow().toLong()
            data += (x and 0x7FL) * shift
            if ((x and 0x80L) != 0L) break
            shift = shift shl 7
            data += shift
        }
        return data
    }
}

internal object BpsPatcher {
    private const val CHUNK_SIZE = 64 * 1024

    fun apply(
        sourceFile: File,
        patchFile: File,
        outputFile: File,
        ignoreCrcMismatch: Boolean,
    ): PatchCrcStatus {
        val patchLen = patchFile.length()
        if (patchLen < 16L) {
            throw PatchException("File patch BPS terlalu kecil atau rusak.")
        }

        val expectedSourceCrc: Long
        val expectedTargetCrc: Long
        val expectedPatchCrc: Long
        RandomAccessFile(patchFile, "r").use { patchRaf ->
            val magic = ByteArray(4)
            patchRaf.readFully(magic)
            if (String(magic, Charsets.US_ASCII) != "BPS1") {
                throw PatchException("Header file BPS tidak valid (harus diawali 'BPS1').")
            }
            expectedSourceCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 12L)
            expectedTargetCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 8L)
            expectedPatchCrc = RomPatcherEngine.readLeUInt32(patchRaf, patchLen - 4L)
        }

        val actualPatchCrc = RomPatcherEngine.computeFileCrc32(patchFile, patchLen - 4L)
        if (actualPatchCrc != expectedPatchCrc) {
            throw PatchException(
                "File patch BPS rusak (CRC32 patch tidak cocok: " +
                    "${RomPatcherEngine.formatHexCrc(actualPatchCrc)} != " +
                    "${RomPatcherEngine.formatHexCrc(expectedPatchCrc)}).",
            )
        }

        var crcMismatchDetected = false
        val actualSourceCrc = RomPatcherEngine.computeFileCrc32(sourceFile)

        BufferedInputStream(FileInputStream(patchFile), CHUNK_SIZE).use { patchIn ->
            repeat(4) { patchIn.read() }
            val reader = CountingInputStream(patchIn, initialOffset = 4L)

            val sourceSize = readBpsVlv(reader)
            val targetSize = readBpsVlv(reader)
            val metadataSize = readBpsVlv(reader)
            reader.skipExact(metadataSize)

            if (sourceFile.length() != sourceSize || actualSourceCrc != expectedSourceCrc) {
                if (!ignoreCrcMismatch) {
                    throw PatchException(
                        "ROM sumber tidak cocok dengan patch BPS (CRC32 ROM: " +
                            "${RomPatcherEngine.formatHexCrc(actualSourceCrc)}, diharapkan: " +
                            "${RomPatcherEngine.formatHexCrc(expectedSourceCrc)}). " +
                            "Pastikan versi ROM cocok atau aktifkan opsi abaikan CRC32.",
                    )
                }
                crcMismatchDetected = true
            }

            val payloadEnd = patchLen - 12L
            val sourceLen = sourceFile.length()
            val buffer = ByteArray(CHUNK_SIZE)

            RandomAccessFile(sourceFile, "r").use { srcRaf ->
                RandomAccessFile(outputFile, "rw").use { outRaf ->
                    outRaf.setLength(targetSize)

                    var outputOffset = 0L
                    var sourceRelativeOffset = 0L
                    var targetRelativeOffset = 0L

                    while (reader.position < payloadEnd) {
                        val commandData = readBpsVlv(reader)
                        val command = (commandData and 3L).toInt()
                        val length = (commandData ushr 2) + 1L

                        when (command) {
                            0 -> {
                                // SourceRead
                                copyFromRaf(
                                    srcRaf = srcRaf,
                                    srcLen = sourceLen,
                                    srcOffset = outputOffset,
                                    dstRaf = outRaf,
                                    dstOffset = outputOffset,
                                    length = length,
                                    buffer = buffer,
                                )
                                outputOffset += length
                            }

                            1 -> {
                                // TargetRead
                                outRaf.seek(outputOffset)
                                var remaining = length
                                while (remaining > 0L) {
                                    val chunk = minOf(remaining, buffer.size.toLong()).toInt()
                                    reader.readFully(buffer, 0, chunk)
                                    outRaf.write(buffer, 0, chunk)
                                    remaining -= chunk
                                }
                                outputOffset += length
                            }

                            2 -> {
                                // SourceCopy
                                val rawDelta = readBpsVlv(reader)
                                val delta = if ((rawDelta and 1L) != 0L) -(rawDelta ushr 1) else (rawDelta ushr 1)
                                sourceRelativeOffset += delta
                                if (sourceRelativeOffset < 0L) {
                                    throw PatchException("Offset SourceCopy pada patch BPS di luar batas.")
                                }
                                copyFromRaf(
                                    srcRaf = srcRaf,
                                    srcLen = sourceLen,
                                    srcOffset = sourceRelativeOffset,
                                    dstRaf = outRaf,
                                    dstOffset = outputOffset,
                                    length = length,
                                    buffer = buffer,
                                )
                                sourceRelativeOffset += length
                                outputOffset += length
                            }

                            3 -> {
                                // TargetCopy (supports overlapping self-referential copies)
                                val rawDelta = readBpsVlv(reader)
                                val delta = if ((rawDelta and 1L) != 0L) -(rawDelta ushr 1) else (rawDelta ushr 1)
                                targetRelativeOffset += delta
                                if (targetRelativeOffset < 0L || targetRelativeOffset >= outputOffset) {
                                    throw PatchException("Offset TargetCopy pada patch BPS tidak valid.")
                                }
                                copyTargetOverlapSafe(
                                    outRaf = outRaf,
                                    srcOffset = targetRelativeOffset,
                                    dstOffset = outputOffset,
                                    length = length,
                                    buffer = buffer,
                                )
                                targetRelativeOffset += length
                                outputOffset += length
                            }
                        }
                    }
                }
            }
        }

        val actualTargetCrc = RomPatcherEngine.computeFileCrc32(outputFile)
        if (actualTargetCrc != expectedTargetCrc) {
            if (!ignoreCrcMismatch) {
                throw PatchException(
                    "Verifikasi CRC32 hasil patch BPS gagal (" +
                        "${RomPatcherEngine.formatHexCrc(actualTargetCrc)} != " +
                        "${RomPatcherEngine.formatHexCrc(expectedTargetCrc)}).",
                )
            }
            crcMismatchDetected = true
        }

        return if (crcMismatchDetected) PatchCrcStatus.IGNORED_MISMATCH else PatchCrcStatus.VERIFIED
    }

    private fun copyFromRaf(
        srcRaf: RandomAccessFile,
        srcLen: Long,
        srcOffset: Long,
        dstRaf: RandomAccessFile,
        dstOffset: Long,
        length: Long,
        buffer: ByteArray,
    ) {
        var remaining = length
        var readPos = srcOffset
        var writePos = dstOffset
        while (remaining > 0L) {
            val chunk = minOf(remaining, buffer.size.toLong()).toInt()
            val avail =
                if (readPos in 0 until srcLen) {
                    minOf(chunk.toLong(), srcLen - readPos).toInt()
                } else {
                    0
                }
            if (avail > 0) {
                srcRaf.seek(readPos)
                srcRaf.readFully(buffer, 0, avail)
            }
            if (avail < chunk) {
                buffer.fill(0, avail, chunk)
            }
            dstRaf.seek(writePos)
            dstRaf.write(buffer, 0, chunk)
            readPos += chunk
            writePos += chunk
            remaining -= chunk
        }
    }

    private fun copyTargetOverlapSafe(
        outRaf: RandomAccessFile,
        srcOffset: Long,
        dstOffset: Long,
        length: Long,
        buffer: ByteArray,
    ) {
        var remaining = length
        var readPos = srcOffset
        var writePos = dstOffset
        while (remaining > 0L) {
            val distance = (writePos - readPos).coerceAtLeast(1L)
            val chunk = minOf(remaining, distance, buffer.size.toLong()).toInt()
            outRaf.seek(readPos)
            outRaf.readFully(buffer, 0, chunk)
            outRaf.seek(writePos)
            outRaf.write(buffer, 0, chunk)
            readPos += chunk
            writePos += chunk
            remaining -= chunk
        }
    }

    private fun readBpsVlv(reader: CountingInputStream): Long {
        var data = 0L
        var shift = 1L
        while (true) {
            val x = reader.readByteOrThrow().toLong()
            data += (x and 0x7FL) * shift
            if ((x and 0x80L) != 0L) break
            shift = shift shl 7
            data += shift
        }
        return data
    }
}

/**
 * Pure Kotlin RFC 3284 VCDIFF (.xdelta / .vcdiff) streaming decoder.
 * Supports standard VCDIFF windows (VCD_SOURCE, VCD_TARGET, VCD_ADLER32, VCD_APPHEADER)
 * with the default 256-entry instruction table and Near/Same address cache.
 * Gracefully rejects non-standard secondary compression (DJW/FGK/LZMA) or custom code tables
 * with an actionable Indonesian error message.
 */
internal object VcdiffPatcher {
    private const val VCD_DECOMPRESS = 0x01
    private const val VCD_CODETABLE = 0x02
    private const val VCD_APPHEADER = 0x04

    private const val VCD_SOURCE = 0x01
    private const val VCD_TARGET = 0x02
    private const val VCD_ADLER32 = 0x04

    private const val VCD_DATACOMP = 0x01
    private const val VCD_INSTCOMP = 0x02
    private const val VCD_ADDRCOMP = 0x04

    private const val OP_NOOP = 0
    private const val OP_ADD = 1
    private const val OP_RUN = 2
    private const val OP_COPY = 3

    private const val MAX_WINDOW_BUFFER_BYTES = 16 * 1024 * 1024
    private const val STREAM_CHUNK_SIZE = 64 * 1024

    private data class InstEntry(
        val type1: Int,
        val size1: Int,
        val mode1: Int,
        val type2: Int = OP_NOOP,
        val size2: Int = 0,
        val mode2: Int = 0,
    )

    private val defaultCodeTable: Array<InstEntry> by lazy { buildDefaultCodeTable() }

    private class AddressCache {
        private val near = IntArray(4)
        private val same = IntArray(3 * 256)
        private var nextSlot = 0

        fun reset() {
            near.fill(0)
            same.fill(0)
            nextSlot = 0
        }

        fun decode(
            here: Int,
            mode: Int,
            addrStream: ByteArrayInputStream,
        ): Int {
            val addr =
                when {
                    mode == 0 -> readVarInt(addrStream).toInt()
                    mode == 1 -> here - readVarInt(addrStream).toInt()
                    mode in 2..5 -> near[mode - 2] + readVarInt(addrStream).toInt()
                    mode in 6..8 -> {
                        val b = addrStream.read()
                        if (b < 0) throw PatchException("Bagian alamat VCDIFF terpotong.")
                        same[(mode - 6) * 256 + b]
                    }
                    else -> throw PatchException("Mode alamat VCDIFF tidak dikenali ($mode).")
                }
            update(addr)
            return addr
        }

        private fun update(addr: Int) {
            near[nextSlot] = addr
            nextSlot = (nextSlot + 1) % near.size
            if (addr >= 0) {
                same[addr % same.size] = addr
            }
        }
    }

    fun apply(
        sourceFile: File,
        patchFile: File,
        outputFile: File,
        ignoreCrcMismatch: Boolean,
    ): PatchCrcStatus {
        var verifiedAnyChecksum = false
        var ignoredAnyChecksum = false

        BufferedInputStream(FileInputStream(patchFile), STREAM_CHUNK_SIZE).use { rawIn ->
            val b0 = rawIn.read()
            val b1 = rawIn.read()
            val b2 = rawIn.read()
            val b3 = rawIn.read()
            if (b0 != 0xD6 || b1 != 0xC3 || b2 != 0xC4 || b3 != 0x00) {
                throw PatchException("Header xdelta/VCDIFF tidak valid (magic RFC 3284 tidak cocok).")
            }

            val hdrIndicator = rawIn.read()
            if (hdrIndicator < 0) {
                throw PatchException("Header xdelta/VCDIFF tidak lengkap.")
            }
            if ((hdrIndicator and VCD_DECOMPRESS) != 0) {
                throw PatchException(
                    "Patch xdelta ini memakai kompresi sekunder non-standar (DJW/FGK/LZMA) " +
                        "yang tidak didukung decoder VCDIFF bawaan. Gunakan patch .bps/.ups atau buat ulang " +
                        "patch xdelta tanpa kompresi sekunder (-S none).",
                )
            }
            if ((hdrIndicator and VCD_CODETABLE) != 0) {
                throw PatchException(
                    "Patch xdelta ini memakai custom code table yang tidak didukung decoder VCDIFF standar.",
                )
            }
            if ((hdrIndicator and VCD_APPHEADER) != 0) {
                val appHeaderLen = readVarInt(rawIn)
                skipExact(rawIn, appHeaderLen)
            }

            val cache = AddressCache()
            val copyChunk = ByteArray(STREAM_CHUNK_SIZE)

            RandomAccessFile(sourceFile, "r").use { srcRaf ->
                RandomAccessFile(outputFile, "rw").use { outRaf ->
                    outRaf.setLength(0L)
                    var targetFileOffset = 0L

                    while (true) {
                        val winIndicator = rawIn.read()
                        if (winIndicator < 0) break

                        val usesSource = (winIndicator and VCD_SOURCE) != 0
                        val usesTarget = (winIndicator and VCD_TARGET) != 0
                        val hasAdler32 = (winIndicator and VCD_ADLER32) != 0

                        if (usesSource && usesTarget) {
                            throw PatchException(
                                "Window VCDIFF tidak valid (VCD_SOURCE dan VCD_TARGET aktif bersamaan).",
                            )
                        }

                        var sourceSegLen = 0L
                        var sourceSegPos = 0L
                        if (usesSource || usesTarget) {
                            sourceSegLen = readVarInt(rawIn)
                            sourceSegPos = readVarInt(rawIn)
                        }

                        // Total delta encoding length (informational)
                        readVarInt(rawIn)
                        val targetWindowLenLong = readVarInt(rawIn)
                        if (targetWindowLenLong < 0L || targetWindowLenLong > Int.MAX_VALUE) {
                            throw PatchException("Ukuran target window VCDIFF tidak valid.")
                        }
                        val targetWindowLen = targetWindowLenLong.toInt()

                        val deltaIndicator = rawIn.read()
                        if (deltaIndicator < 0) {
                            throw PatchException("Delta indicator VCDIFF terpotong.")
                        }
                        if ((deltaIndicator and (VCD_DATACOMP or VCD_INSTCOMP or VCD_ADDRCOMP)) != 0) {
                            throw PatchException(
                                "Bagian delta pada patch xdelta ini terkompresi sekunder " +
                                    "(tidak didukung decoder VCDIFF standar). Buat ulang patch dengan opsi -S none.",
                            )
                        }

                        val dataLen = readVarInt(rawIn).toInt()
                        val instLen = readVarInt(rawIn).toInt()
                        val addrLen = readVarInt(rawIn).toInt()

                        if (dataLen < 0 || instLen < 0 || addrLen < 0 ||
                            dataLen > MAX_WINDOW_BUFFER_BYTES ||
                            instLen > MAX_WINDOW_BUFFER_BYTES ||
                            addrLen > MAX_WINDOW_BUFFER_BYTES
                        ) {
                            throw PatchException("Ukuran seksi window VCDIFF terlalu besar untuk diproses aman.")
                        }

                        var expectedAdler32 = 0L
                        if (hasAdler32) {
                            val a0 = readByteOrThrow(rawIn).toLong()
                            val a1 = readByteOrThrow(rawIn).toLong()
                            val a2 = readByteOrThrow(rawIn).toLong()
                            val a3 = readByteOrThrow(rawIn).toLong()
                            expectedAdler32 = (a0 shl 24) or (a1 shl 16) or (a2 shl 8) or a3
                        }

                        val dataBytes = ByteArray(dataLen)
                        val instBytes = ByteArray(instLen)
                        val addrBytes = ByteArray(addrLen)
                        readFully(rawIn, dataBytes)
                        readFully(rawIn, instBytes)
                        readFully(rawIn, addrBytes)

                        val dataStream = ByteArrayInputStream(dataBytes)
                        val instStream = ByteArrayInputStream(instBytes)
                        val addrStream = ByteArrayInputStream(addrBytes)

                        cache.reset()
                        val adler = if (hasAdler32) Adler32() else null
                        val sourceRaf = if (usesTarget) outRaf else srcRaf
                        var targetPos = 0

                        while (instStream.available() > 0) {
                            val opcode = instStream.read()
                            if (opcode < 0) break
                            val entry = defaultCodeTable[opcode]

                            targetPos =
                                executeInstruction(
                                    opType = entry.type1,
                                    encodedSize = entry.size1,
                                    mode = entry.mode1,
                                    instStream = instStream,
                                    dataStream = dataStream,
                                    addrStream = addrStream,
                                    cache = cache,
                                    sourceRaf = sourceRaf,
                                    sourceSegPos = sourceSegPos,
                                    sourceSegLen = sourceSegLen.toInt(),
                                    outRaf = outRaf,
                                    targetWindowBase = targetFileOffset,
                                    targetPos = targetPos,
                                    targetWindowLen = targetWindowLen,
                                    adler = adler,
                                    copyChunk = copyChunk,
                                )

                            if (entry.type2 != OP_NOOP) {
                                targetPos =
                                    executeInstruction(
                                        opType = entry.type2,
                                        encodedSize = entry.size2,
                                        mode = entry.mode2,
                                        instStream = instStream,
                                        dataStream = dataStream,
                                        addrStream = addrStream,
                                        cache = cache,
                                        sourceRaf = sourceRaf,
                                        sourceSegPos = sourceSegPos,
                                        sourceSegLen = sourceSegLen.toInt(),
                                        outRaf = outRaf,
                                        targetWindowBase = targetFileOffset,
                                        targetPos = targetPos,
                                        targetWindowLen = targetWindowLen,
                                        adler = adler,
                                        copyChunk = copyChunk,
                                    )
                            }
                        }

                        if (targetPos != targetWindowLen) {
                            throw PatchException(
                                "Output window VCDIFF tidak cocok ($targetPos != $targetWindowLen byte).",
                            )
                        }

                        if (hasAdler32 && adler != null) {
                            val actualAdler = adler.value and 0xFFFFFFFFL
                            if (actualAdler != expectedAdler32) {
                                if (!ignoreCrcMismatch) {
                                    throw PatchException(
                                        "Checksum Adler-32 patch xdelta tidak cocok (" +
                                            "${RomPatcherEngine.formatHexCrc(actualAdler)} != " +
                                            "${RomPatcherEngine.formatHexCrc(expectedAdler32)}). " +
                                            "Pastikan ROM sumber sesuai atau aktifkan opsi abaikan CRC32.",
                                    )
                                }
                                ignoredAnyChecksum = true
                            } else {
                                verifiedAnyChecksum = true
                            }
                        }

                        targetFileOffset += targetWindowLen.toLong()
                    }
                }
            }
        }

        return when {
            ignoredAnyChecksum -> PatchCrcStatus.IGNORED_MISMATCH
            verifiedAnyChecksum -> PatchCrcStatus.VERIFIED
            else -> PatchCrcStatus.NOT_APPLICABLE
        }
    }

    private fun executeInstruction(
        opType: Int,
        encodedSize: Int,
        mode: Int,
        instStream: ByteArrayInputStream,
        dataStream: ByteArrayInputStream,
        addrStream: ByteArrayInputStream,
        cache: AddressCache,
        sourceRaf: RandomAccessFile,
        sourceSegPos: Long,
        sourceSegLen: Int,
        outRaf: RandomAccessFile,
        targetWindowBase: Long,
        targetPos: Int,
        targetWindowLen: Int,
        adler: Adler32?,
        copyChunk: ByteArray,
    ): Int {
        val size = if (encodedSize == 0) readVarInt(instStream).toInt() else encodedSize
        if (size < 0 || targetPos + size > targetWindowLen) {
            throw PatchException("Instruksi VCDIFF melampaui batas ukuran target window.")
        }

        when (opType) {
            OP_ADD -> {
                var remaining = size
                var writePos = targetWindowBase + targetPos
                while (remaining > 0) {
                    val chunk = minOf(remaining, copyChunk.size)
                    val read = dataStream.read(copyChunk, 0, chunk)
                    if (read != chunk) {
                        throw PatchException("Data ADD pada window VCDIFF terpotong.")
                    }
                    outRaf.seek(writePos)
                    outRaf.write(copyChunk, 0, chunk)
                    adler?.update(copyChunk, 0, chunk)
                    writePos += chunk
                    remaining -= chunk
                }
            }

            OP_RUN -> {
                val fillByte = dataStream.read()
                if (fillByte < 0) {
                    throw PatchException("Byte RUN pada window VCDIFF terpotong.")
                }
                val fillLen = minOf(size, copyChunk.size)
                copyChunk.fill(fillByte.toByte(), 0, fillLen)
                var remaining = size
                var writePos = targetWindowBase + targetPos
                while (remaining > 0) {
                    val chunk = minOf(remaining, copyChunk.size)
                    outRaf.seek(writePos)
                    outRaf.write(copyChunk, 0, chunk)
                    adler?.update(copyChunk, 0, chunk)
                    writePos += chunk
                    remaining -= chunk
                }
            }

            OP_COPY -> {
                val here = sourceSegLen + targetPos
                var addr = cache.decode(here, mode, addrStream)
                if (addr < 0) {
                    throw PatchException("Alamat COPY negatif pada patch VCDIFF.")
                }

                var remaining = size
                var curTargetPos = targetPos
                while (remaining > 0) {
                    if (addr < sourceSegLen) {
                        val availInSource = minOf(remaining, sourceSegLen - addr)
                        val chunk = minOf(availInSource, copyChunk.size)
                        sourceRaf.seek(sourceSegPos + addr.toLong())
                        sourceRaf.readFully(copyChunk, 0, chunk)
                        outRaf.seek(targetWindowBase + curTargetPos.toLong())
                        outRaf.write(copyChunk, 0, chunk)
                        adler?.update(copyChunk, 0, chunk)
                        addr += chunk
                        curTargetPos += chunk
                        remaining -= chunk
                    } else {
                        val srcInTarget = addr - sourceSegLen
                        val distance = (curTargetPos - srcInTarget).coerceAtLeast(1)
                        val chunk = minOf(remaining, distance, copyChunk.size)
                        outRaf.seek(targetWindowBase + srcInTarget.toLong())
                        outRaf.readFully(copyChunk, 0, chunk)
                        outRaf.seek(targetWindowBase + curTargetPos.toLong())
                        outRaf.write(copyChunk, 0, chunk)
                        adler?.update(copyChunk, 0, chunk)
                        addr += chunk
                        curTargetPos += chunk
                        remaining -= chunk
                    }
                }
            }
        }

        return targetPos + size
    }

    private fun buildDefaultCodeTable(): Array<InstEntry> {
        val table = Array(256) { InstEntry(OP_NOOP, 0, 0) }
        var index = 0

        // 0: RUN size 0
        table[index++] = InstEntry(OP_RUN, 0, 0)

        // 1..18: ADD size 0..17
        for (size in 0..17) {
            table[index++] = InstEntry(OP_ADD, size, 0)
        }

        // 19..162: COPY mode 0..8, size 0 and 4..18
        for (mode in 0..8) {
            table[index++] = InstEntry(OP_COPY, 0, mode)
            for (size in 4..18) {
                table[index++] = InstEntry(OP_COPY, size, mode)
            }
        }

        // 163..234: ADD(1..4) + COPY(4..6, mode 0..5)
        for (mode in 0..5) {
            for (addSize in 1..4) {
                for (copySize in 4..6) {
                    table[index++] = InstEntry(OP_ADD, addSize, 0, OP_COPY, copySize, mode)
                }
            }
        }

        // 235..246: ADD(1..4) + COPY(4, mode 6..8)
        for (mode in 6..8) {
            for (addSize in 1..4) {
                table[index++] = InstEntry(OP_ADD, addSize, 0, OP_COPY, 4, mode)
            }
        }

        // 247..255: COPY(4, mode 0..8) + ADD(1)
        for (mode in 0..8) {
            table[index++] = InstEntry(OP_COPY, 4, mode, OP_ADD, 1, 0)
        }

        return table
    }

    private fun readVarInt(input: InputStream): Long {
        var value = 0L
        while (true) {
            val b = input.read()
            if (b < 0) throw PatchException("Integer 7-bit VCDIFF terpotong.")
            value = (value shl 7) or (b and 0x7F).toLong()
            if ((b and 0x80) == 0) break
        }
        return value
    }

    private fun readByteOrThrow(input: InputStream): Int {
        val b = input.read()
        if (b < 0) throw PatchException("Data VCDIFF terpotong secara tidak terduga.")
        return b
    }

    private fun readFully(
        input: InputStream,
        dest: ByteArray,
    ) {
        var offset = 0
        while (offset < dest.size) {
            val read = input.read(dest, offset, dest.size - offset)
            if (read < 0) throw PatchException("Data window VCDIFF tidak lengkap.")
            offset += read
        }
    }

    private fun skipExact(
        input: InputStream,
        bytes: Long,
    ) {
        var remaining = bytes
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped <= 0L) {
                if (input.read() < 0) throw PatchException("Header aplikasi VCDIFF terpotong.")
                remaining--
            } else {
                remaining -= skipped
            }
        }
    }
}

private class CountingInputStream(
    private val delegate: InputStream,
    initialOffset: Long = 0L,
) {
    var position: Long = initialOffset
        private set

    fun readByteOrThrow(): Int {
        val b = delegate.read()
        if (b < 0) throw EOFException("Akhir file patch tercapai terlalu awal.")
        position++
        return b
    }

    fun readFully(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ) {
        var readTotal = 0
        while (readTotal < length) {
            val read = delegate.read(buffer, offset + readTotal, length - readTotal)
            if (read < 0) throw EOFException("Payload file patch terpotong.")
            readTotal += read
            position += read
        }
    }

    fun skipExact(bytes: Long) {
        var remaining = bytes
        while (remaining > 0L) {
            val skipped = delegate.skip(remaining)
            if (skipped <= 0L) {
                readByteOrThrow()
                remaining--
            } else {
                position += skipped
                remaining -= skipped
            }
        }
    }
}
