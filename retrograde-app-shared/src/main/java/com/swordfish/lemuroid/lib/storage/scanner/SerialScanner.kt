package com.swordfish.lemuroid.lib.storage.scanner

import com.swordfish.lemuroid.lib.library.SystemID
import java.io.InputStream

object SerialScanner {
    data class DiskInfo(val serial: String?, val systemID: SystemID?)

    fun extractInfo(
        fileName: String,
        inputStream: InputStream,
    ): DiskInfo {
        return DiskInfo(null, null)
    }
}
