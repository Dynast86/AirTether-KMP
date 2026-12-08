package com.dynast.airtether.ui.util

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

object IosNetworkIpBridge {
    var resolveLocalIp: (() -> String?)? = null
}

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    if (bytes.isEmpty()) return null
    return runCatching {
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

actual fun resolveLocalIpAddress(): String =
    IosNetworkIpBridge.resolveLocalIp?.invoke()?.takeIf { it.isNotBlank() } ?: "127.0.0.1"
