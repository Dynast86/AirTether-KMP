package com.dynast.airtether.core.googledrive.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

internal actual suspend fun readLocalFileBytes(pathOrUri: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val file = if (pathOrUri.startsWith("file://")) {
            File(URI(pathOrUri))
        } else {
            File(pathOrUri)
        }
        if (file.isFile) file.readBytes() else null
    }.getOrNull()
}
