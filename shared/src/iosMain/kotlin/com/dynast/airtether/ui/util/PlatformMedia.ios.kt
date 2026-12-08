package com.dynast.airtether.ui.util

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import kotlin.math.roundToInt

object IosNetworkIpBridge {
    var resolveLocalIp: (() -> String?)? = null
}

actual suspend fun loadImageBitmapFromUri(uri: String, maxDimensionPx: Int): ImageBitmap? {
    return runCatching {
        val path = Path(uri.removePrefix("file://"))
        if (!SystemFileSystem.exists(path)) return@runCatching null
        val bytes = SystemFileSystem.source(path).buffered().use { it.readByteArray() }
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

actual fun resolveLocalIpAddress(): String =
    IosNetworkIpBridge.resolveLocalIp?.invoke()?.takeIf { it.isNotBlank() } ?: "127.0.0.1"
