package com.dynast.airtether.core.googledrive.sync

import androidx.core.net.toUri
import com.dynast.airtether.core.googledrive.config.AndroidGoogleOAuthContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private class AndroidLocalFileReader(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun read(pathOrUri: String): ByteArray? = withContext(ioDispatcher) {
        runCatching {
            when {
                pathOrUri.startsWith("content://") -> {
                    val resolver = AndroidGoogleOAuthContext.appContext?.contentResolver ?: return@runCatching null
                    resolver.openInputStream(pathOrUri.toUri())?.use { it.readBytes() }
                }
                pathOrUri.startsWith("file://") -> {
                    val file = File(pathOrUri.toUri().path ?: return@runCatching null)
                    if (file.isFile) file.readBytes() else null
                }
                else -> {
                    val file = File(pathOrUri)
                    if (file.isFile) file.readBytes() else null
                }
            }
        }.getOrNull()
    }
}

internal actual suspend fun readLocalFileBytes(pathOrUri: String): ByteArray? =
    AndroidLocalFileReader().read(pathOrUri)
