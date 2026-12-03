package com.dynast.airtether.raw

import android.net.Uri
import com.dynast.airtether.domain.port.AndroidStorageContextHolder
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer

actual fun readFileSlice(filePath: String, offset: Long, maxBytes: Int): ByteArray? {
    if (offset < 0L || maxBytes <= 0) return null
    val cleanPath = filePath.removePrefix("file://")
    if (cleanPath.startsWith("content://")) {
        return readContentUriSlice(cleanPath, offset, maxBytes)
    }
    val file = File(cleanPath)
    if (!file.exists() || !file.isFile) return null
    return runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val fileLen = raf.length()
            if (offset >= fileLen) return@use null
            val toRead = minOf(maxBytes.toLong(), fileLen - offset).toInt()
            val buf = ByteArray(toRead)
            raf.seek(offset)
            var total = 0
            while (total < toRead) {
                val read = raf.read(buf, total, toRead - total)
                if (read < 0) break
                total += read
            }
            if (total == toRead) buf else buf.copyOf(total)
        }
    }.getOrNull()
}

actual fun fileByteSize(filePath: String): Long {
    val cleanPath = filePath.removePrefix("file://")
    if (cleanPath.startsWith("content://")) {
        return queryContentUriByteSize(cleanPath)
    }
    val file = File(cleanPath)
    return if (file.exists() && file.isFile) file.length() else -1L
}

private fun readContentUriSlice(uriString: String, offset: Long, maxBytes: Int): ByteArray? {
    val resolver = AndroidStorageContextHolder.appContext?.contentResolver ?: return null
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

    val channelResult = runCatching {
        resolver.openFileDescriptor(uri, "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).use { fis ->
                val channel = fis.channel
                val fileLen = channel.size()
                if (fileLen >= 0L && offset >= fileLen) return@use null
                val toRead = if (fileLen > 0L) {
                    minOf(maxBytes.toLong(), fileLen - offset).toInt()
                } else {
                    maxBytes
                }
                val buffer = ByteBuffer.allocate(toRead)
                var pos = offset
                while (buffer.hasRemaining()) {
                    val read = channel.read(buffer, pos)
                    if (read <= 0) break
                    pos += read
                }
                val total = buffer.position()
                if (total <= 0) null else buffer.array().copyOf(total)
            }
        }
    }.getOrNull()

    if (channelResult != null) return channelResult

    // Fallback for non-seekable ContentProvider streams
    return runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            var remainingToSkip = offset
            while (remainingToSkip > 0L) {
                val skipped = stream.skip(remainingToSkip)
                if (skipped <= 0L) {
                    if (stream.read() < 0) return@use null
                    remainingToSkip -= 1L
                } else {
                    remainingToSkip -= skipped
                }
            }
            val buf = ByteArray(maxBytes)
            var total = 0
            while (total < maxBytes) {
                val read = stream.read(buf, total, maxBytes - total)
                if (read < 0) break
                total += read
            }
            if (total <= 0) null else if (total == maxBytes) buf else buf.copyOf(total)
        }
    }.getOrNull()
}

private fun queryContentUriByteSize(uriString: String): Long {
    val resolver = AndroidStorageContextHolder.appContext?.contentResolver ?: return -1L
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return -1L
    return runCatching {
        resolver.openFileDescriptor(uri, "r")?.use { pfd ->
            if (pfd.statSize >= 0L) {
                pfd.statSize
            } else {
                FileInputStream(pfd.fileDescriptor).use { fis -> fis.channel.size() }
            }
        } ?: -1L
    }.getOrDefault(-1L)
}

