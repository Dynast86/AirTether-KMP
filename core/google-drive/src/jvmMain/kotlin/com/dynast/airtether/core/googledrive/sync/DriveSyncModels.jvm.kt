package com.dynast.airtether.core.googledrive.sync

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

private class JvmLocalFileReader(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun read(pathOrUri: String): ByteArray? = withContext(ioDispatcher) {
        runCatching {
            val file = if (pathOrUri.startsWith("file://")) {
                File(URI(pathOrUri))
            } else {
                File(pathOrUri)
            }
            if (file.isFile) file.readBytes() else null
        }.getOrNull()
    }
}

internal actual suspend fun readLocalFileBytes(pathOrUri: String): ByteArray? =
    JvmLocalFileReader().read(pathOrUri)
