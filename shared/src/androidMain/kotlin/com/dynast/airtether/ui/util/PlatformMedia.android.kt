package com.dynast.airtether.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.dynast.airtether.domain.port.AndroidStorageContextHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

actual suspend fun loadImageBitmapFromUri(uri: String, maxDimensionPx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = when {
            uri.startsWith("http://") || uri.startsWith("https://") -> {
                java.net.URL(uri).openStream().use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
            uri.startsWith("content://") -> {
                val resolver = AndroidStorageContextHolder.appContext?.contentResolver ?: return@runCatching null
                val parsedUri = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(parsedUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val decodeOptions = buildDecodeOptions(bounds.outWidth, bounds.outHeight, maxDimensionPx)
                resolver.openInputStream(parsedUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
            }
            else -> {
                val path = uri.removePrefix("file://")
                val file = File(path)
                if (!file.exists() || !file.isFile) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val decodeOptions = buildDecodeOptions(bounds.outWidth, bounds.outHeight, maxDimensionPx)
                BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
            }
        }
        bitmap?.asImageBitmap()
    }.getOrNull()
}

private fun buildDecodeOptions(outWidth: Int, outHeight: Int, maxDimensionPx: Int): BitmapFactory.Options {
    var sampleSize = 1
    if (maxDimensionPx > 0 && outWidth > 0 && outHeight > 0) {
        val longestEdge = maxOf(outWidth, outHeight)
        while ((longestEdge / (sampleSize * 2)) >= maxDimensionPx) {
            sampleSize *= 2
        }
    }
    return BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = if (maxDimensionPx in 1..512) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    }
}

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    if (bytes.isEmpty()) return null
    return runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

actual fun resolveLocalIpAddress(): String {
    return runCatching {
        NetworkInterface.getNetworkInterfaces()?.toList()
            ?.filter { it.isUp && !it.isLoopback }
            ?.flatMap { it.inetAddresses.toList() }
            ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull() ?: "127.0.0.1"
}
