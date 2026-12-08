package com.dynast.airtether.core.googledrive.sync

import android.net.Uri
import com.dynast.airtether.core.googledrive.config.AndroidGoogleOAuthContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal actual suspend fun readLocalFileBytes(pathOrUri: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        when {
            pathOrUri.startsWith("content://") -> {
                val resolver = AndroidGoogleOAuthContext.appContext?.contentResolver ?: return@runCatching null
                resolver.openInputStream(Uri.parse(pathOrUri))?.use { it.readBytes() }
            }
            pathOrUri.startsWith("file://") -> {
                val file = File(Uri.parse(pathOrUri).path ?: return@runCatching null)
                if (file.isFile) file.readBytes() else null
            }
            else -> {
                val file = File(pathOrUri)
                if (file.isFile) file.readBytes() else null
            }
        }
    }.getOrNull()
}
