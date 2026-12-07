@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dynast.airtether.core.googledrive.sync

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

internal actual suspend fun readLocalFileBytes(pathOrUri: String): ByteArray? {
    val filePath = if (pathOrUri.startsWith("file://")) {
        NSURL.URLWithString(pathOrUri)?.path ?: return null
    } else {
        pathOrUri
    }
    val data = NSData.dataWithContentsOfFile(filePath) ?: return null
    val length = data.length.toInt()
    if (length == 0) return ByteArray(0)
    val bytes = ByteArray(length)
    val src = data.bytes ?: return null
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), src, data.length)
    }
    return bytes
}
