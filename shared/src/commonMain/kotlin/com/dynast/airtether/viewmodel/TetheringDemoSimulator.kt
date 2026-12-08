package com.dynast.airtether.viewmodel

import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.TransferStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Handles demo session seeding, simulated FTP photo ingestion, and mock retry flows.
 */
internal class TetheringDemoSimulator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<TetheringUiState>,
    private val emitEvent: suspend (IngestionEvent) -> Unit,
) {
    private var sequenceCounter = 1048

    fun loadDemoSession() {
        val sampleItems = TetheringDemoFixtures.createSampleMockItems()
        uiState.update { state ->
            val existingIds = state.items.asSequence().map { it.id }.toSet()
            val toAdd = sampleItems.filterNot { it.id in existingIds }
            val merged = toAdd + state.items
            state.copy(
                items = merged,
                selectedItemId = toAdd.firstOrNull { it.transferStatus is TransferStatus.Completed }?.id
                    ?: merged.firstOrNull()?.id,
            )
        }
        simulateInitialActiveTransfer()
    }

    fun clearMockItems() {
        uiState.update { state ->
            val realOnly = state.items.filterNot { it.isMockItem }
            state.copy(
                items = realOnly,
                selectedItemId = realOnly.firstOrNull()?.id,
            )
        }
    }

    fun simulateIncomingPhoto() {
        val currentNumber = ++sequenceCounter
        val isRawShot = (currentNumber % 3) != 0
        val extension = when {
            !isRawShot -> "JPG"
            currentNumber % 3 == 1 -> "ARW"
            else -> "CR3"
        }
        val fileName = "_DSC$currentNumber.$extension"
        val itemId = "item_$currentNumber"
        val fileSize = if (isRawShot) 54_525_952L else 14_680_064L
        val presets = TetheringDemoFixtures.SAMPLE_EXIF_PRESETS
        val palette = TetheringDemoFixtures.ACCENT_PALETTE
        val mockExif = presets[currentNumber % presets.size]
        val mockAccent = palette[currentNumber % palette.size]
        val seconds = (currentNumber % 60).toString().padStart(2, '0')

        val incomingItem = TetherMediaItem(
            id = itemId,
            fileName = fileName,
            fileSize = fileSize,
            transferStatus = TransferStatus.Transferring(progress = 0.08f),
            localUri = null,
            exifMetadata = mockExif,
            rating = 0,
            capturedAt = "10:44:$seconds",
            previewAccentHex = mockAccent,
        )

        scope.launch {
            emitEvent(IngestionEvent.TransferStarted(incomingItem))
            val steps = listOf(0.24f, 0.48f, 0.72f, 0.91f, 1.0f)
            for (step in steps) {
                delay(180.milliseconds)
                if (step < 1.0f) {
                    emitEvent(IngestionEvent.TransferProgress(itemId, step))
                } else {
                    emitEvent(
                        IngestionEvent.TransferCompleted(
                            itemId = itemId,
                            localUri = "${TetheringDemoFixtures.MOCK_LOCAL_URI_PREFIX}$fileName",
                            exifMetadata = mockExif,
                        ),
                    )
                }
            }
        }
    }

    fun retryTransfer(itemId: String) {
        val targetItem = uiState.value.items.find { it.id == itemId } ?: return
        if (!targetItem.isMockItem) return

        val fallbackExif = targetItem.exifMetadata ?: TetheringDemoFixtures.SAMPLE_EXIF_PRESETS.first()
        scope.launch {
            val steps = listOf(0.2f, 0.55f, 0.85f, 1.0f)
            for (step in steps) {
                emitEvent(IngestionEvent.TransferProgress(itemId, step))
                delay(160.milliseconds)
            }
            emitEvent(
                IngestionEvent.TransferCompleted(
                    itemId = itemId,
                    localUri = "${TetheringDemoFixtures.MOCK_LOCAL_URI_PREFIX}${targetItem.fileName}",
                    exifMetadata = fallbackExif,
                ),
            )
        }
    }

    fun simulateInitialActiveTransfer() {
        val transferringItem = uiState.value.items.firstOrNull {
            it.transferStatus is TransferStatus.Transferring
        } ?: return

        scope.launch {
            val steps = listOf(0.52f, 0.78f, 0.95f, 1.0f)
            for (step in steps) {
                delay(350.milliseconds)
                if (step < 1.0f) {
                    emitEvent(IngestionEvent.TransferProgress(transferringItem.id, step))
                } else {
                    emitEvent(
                        IngestionEvent.TransferCompleted(
                            itemId = transferringItem.id,
                            localUri = "${TetheringDemoFixtures.MOCK_LOCAL_URI_PREFIX}${transferringItem.fileName}",
                            exifMetadata = transferringItem.exifMetadata
                                ?: TetheringDemoFixtures.SAMPLE_EXIF_PRESETS.first(),
                        ),
                    )
                }
            }
        }
    }
}
