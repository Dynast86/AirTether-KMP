package com.dynast.airtether.core.googledrive.sync

import kotlin.math.roundToInt

/**
 * Per-item Google Drive upload status.
 */
sealed interface DriveUploadStatus {
    data object NotUploaded : DriveUploadStatus
    data object Queued : DriveUploadStatus
    data class Uploading(val progress: Float) : DriveUploadStatus {
        val progressPercent: Int
            get() = (progress.coerceIn(0f, 1f) * 100f).roundToInt()
    }
    data class Uploaded(val driveFileId: String) : DriveUploadStatus
    data class Failed(val reason: String) : DriveUploadStatus
}

/**
 * User-configurable Google Drive sync preferences.
 */
data class DriveSyncSettings(
    val autoUploadEnabled: Boolean = false,
    val includeRaw: Boolean = true,
    val includeJpg: Boolean = true,
)

/**
 * Reads local file bytes from a file path or platform URI (`file://`, `content://`, etc.).
 */
internal expect suspend fun readLocalFileBytes(pathOrUri: String): ByteArray?
