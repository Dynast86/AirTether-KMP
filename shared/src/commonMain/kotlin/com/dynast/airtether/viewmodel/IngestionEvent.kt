package com.dynast.airtether.viewmodel

import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.TetherMediaItem

/**
 * Internal background service events piped via SharedFlow into the ViewModel.
 */
sealed interface IngestionEvent {
    data class TransferStarted(val item: TetherMediaItem) : IngestionEvent
    data class TransferProgress(val itemId: String, val progress: Float) : IngestionEvent
    data class TransferCompleted(
        val itemId: String,
        val localUri: String,
        val exifMetadata: ExifMetadata? = null,
        val fileSizeBytes: Long? = null,
    ) : IngestionEvent
    data class TransferFailed(val itemId: String, val reason: String) : IngestionEvent
}
