package com.dynast.airtether.ui.util

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.roundToInt

actual suspend fun loadImageBitmapFromUri(uri: String, maxDimensionPx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bytes = if (uri.startsWith("http://") || uri.startsWith("https://")) {
            java.net.URL(uri).openStream().use { it.readBytes() }
        } else {
            val path = uri.removePrefix("file://")
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null
            file.readBytes()
        }
        val decoded = Image.makeFromEncoded(bytes)
        downsampleSkiaImage(decoded, maxDimensionPx).toComposeImageBitmap()
    }.getOrNull()
}

private fun downsampleSkiaImage(source: Image, maxDimensionPx: Int): Image {
    if (maxDimensionPx <= 0) return source
    val longest = maxOf(source.width, source.height)
    if (longest <= maxDimensionPx) return source
    val scale = maxDimensionPx.toFloat() / longest.toFloat()
    val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
    val surface = Surface.makeRasterN32Premul(targetW, targetH)
    return try {
        surface.canvas.drawImageRect(
            image = source,
            src = Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
            dst = Rect.makeWH(targetW.toFloat(), targetH.toFloat()),
            samplingMode = SamplingMode.LINEAR,
            paint = null,
            strict = true,
        )
        surface.makeImageSnapshot()
    } finally {
        surface.close()
        source.close()
    }
}

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    if (bytes.isEmpty()) return null
    return runCatching {
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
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
