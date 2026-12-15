package com.dynast.airtether.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager
import com.dynast.airtether.domain.port.CullingRepository
import com.dynast.airtether.domain.port.IngestService
import com.dynast.airtether.domain.port.PhotoStorage
import com.dynast.airtether.domain.port.PtpSessionManager
import com.dynast.airtether.domain.port.RawPreviewExtractor
import com.dynast.airtether.ingest.FtpHostController
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.TransferStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Unidirectional Data Flow (MVI) ViewModel orchestrating tethering ingestion,
 * culling state, PTP live-view/capture, and Google Drive synchronization.
 */
class TetheringViewModel(
    autoSimulateInitialTransfer: Boolean = false,
    seedMockItems: Boolean = false,
    coroutineScope: CoroutineScope? = null,
    private val ingestService: IngestService? = null,
    private val rawPreviewExtractor: RawPreviewExtractor? = null,
    private val photoStorage: PhotoStorage? = null,
    private val cullingRepository: CullingRepository? = null,
    private val ftpHostController: FtpHostController? = null,
    ptpSessionManager: PtpSessionManager? = null,
    ptpIngestionEvents: Flow<IngestionEvent>? = null,
    onConnectWifiPtp: (suspend (host: String, port: Int) -> Result<Unit>)? = null,
    googleDriveAuthManager: GoogleDriveAuthManager? = null,
    googleDriveSyncManager: GoogleDriveSyncManager? = null,
) : ViewModel() {

    private val fallbackScope: CoroutineScope? = if (coroutineScope == null) {
        if (runCatching { viewModelScope }.isSuccess) {
            null
        } else {
            CoroutineScope(SupervisorJob() + Dispatchers.Default)
        }
    } else {
        null
    }

    private val scope: CoroutineScope = coroutineScope ?: fallbackScope ?: viewModelScope

    private val _uiState = MutableStateFlow(
        if (seedMockItems) {
            TetheringDemoFixtures.createInitialMockState()
        } else {
            TetheringDemoFixtures.createInitialProductionState()
        },
    )
    val uiState: StateFlow<TetheringUiState> = _uiState.asStateFlow()

    private val ingestionEvents = MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 32)

    private val demoSimulator = TetheringDemoSimulator(
        scope = scope,
        uiState = _uiState,
        emitEvent = { event -> ingestionEvents.emit(event) },
    )

    private val ptpCoordinator = TetheringPtpCoordinator(
        scope = scope,
        uiState = _uiState,
        ptpSessionManager = ptpSessionManager,
        ptpIngestionEvents = ptpIngestionEvents,
        onConnectWifiPtp = onConnectWifiPtp,
        onIngestionEvent = ::handleIngestionEvent,
    )

    private val driveCoordinator = TetheringDriveCoordinator(
        scope = scope,
        uiState = _uiState,
        authManager = googleDriveAuthManager,
        syncManager = googleDriveSyncManager,
    )

    init {
        photoStorage?.updateSessionName(_uiState.value.sessionName)
        restorePersistedItems()
        observeIngestionPipeline()
        observeExternalIngestService()
        ptpCoordinator.startObserving()
        driveCoordinator.startObserving()
        if (autoSimulateInitialTransfer && seedMockItems) {
            demoSimulator.simulateInitialActiveTransfer()
        }
    }

    override fun onCleared() {
        fallbackScope?.cancel()
        super.onCleared()
    }

    /**
     * Dispatches a [TetheringIntent] from the UI layer into state updates and side effects.
     */
    fun onIntent(intent: TetheringIntent) {
        when (intent) {
            is TetheringIntent.SelectItem -> handleSelectItem(intent.itemId, intent.isUserGesture)
            TetheringIntent.SelectNextItem -> handleStepSelection(delta = 1)
            TetheringIntent.SelectPreviousItem -> handleStepSelection(delta = -1)
            TetheringIntent.ToggleLiveFollow -> handleToggleLiveFollow()
            TetheringIntent.PauseLiveFollowOnGesture -> handlePauseLiveFollowOnGesture()
            TetheringIntent.ToggleExifOverlay -> _uiState.update {
                it.copy(isExifOverlayVisible = !it.isExifOverlayVisible)
            }
            is TetheringIntent.UpdateRating -> handleUpdateRating(intent.itemId, intent.rating, intent.toggleIfSame)
            is TetheringIntent.UpdateFlag -> handleUpdateFlag(intent.itemId, intent.flag, intent.toggleIfSame)
            is TetheringIntent.UpdateColorLabel -> handleUpdateColorLabel(intent.itemId, intent.colorLabel, intent.toggleIfSame)
            is TetheringIntent.SetRatingFilter -> _uiState.update {
                it.copy(minRatingFilter = intent.minRating.coerceIn(0, 5))
            }
            is TetheringIntent.SetFlagFilter -> _uiState.update { state ->
                val next = if (state.flagFilter == intent.flag) null else intent.flag
                state.copy(flagFilter = next)
            }
            is TetheringIntent.UpdateSessionName -> handleUpdateSessionName(intent.sessionName)
            TetheringIntent.LoadDemoSession -> demoSimulator.loadDemoSession()
            TetheringIntent.ClearMockItems -> demoSimulator.clearMockItems()
            TetheringIntent.SimulateIncomingPhoto -> demoSimulator.simulateIncomingPhoto()
            is TetheringIntent.RetryTransfer -> demoSimulator.retryTransfer(intent.itemId)
            TetheringIntent.ToggleServerStatus -> handleToggleServerStatus()
            TetheringIntent.TogglePtpSession -> ptpCoordinator.toggleSession()
            TetheringIntent.ToggleLiveView -> ptpCoordinator.toggleLiveView()
            is TetheringIntent.SetLiveViewFps -> ptpCoordinator.setLiveViewFps(intent.option)
            TetheringIntent.TriggerPtpShutter -> ptpCoordinator.triggerShutter()
            is TetheringIntent.ConnectWifiPtp -> ptpCoordinator.connectWifiPtp(intent.host, intent.port)
            TetheringIntent.SignInGoogleDrive -> driveCoordinator.signIn()
            TetheringIntent.SignOutGoogleDrive -> driveCoordinator.signOut()
            TetheringIntent.ToggleDriveAutoUpload -> driveCoordinator.toggleAutoUpload()
            is TetheringIntent.UpdateDriveFormatFilter -> {
                driveCoordinator.updateFormatFilter(intent.includeRaw, intent.includeJpg)
            }
            is TetheringIntent.UploadItemToDrive -> driveCoordinator.uploadItem(intent.itemId)
            is TetheringIntent.UploadRatedItemsToDrive -> driveCoordinator.uploadRatedItems(intent.minRating)
            is TetheringIntent.SetThemeMode -> _uiState.update { it.copy(themeMode = intent.mode) }
            TetheringIntent.ToggleDynamicColor -> _uiState.update {
                it.copy(isDynamicColorEnabled = !it.isDynamicColorEnabled)
            }
            is TetheringIntent.SetAppLanguage -> _uiState.update { it.copy(appLanguage = intent.language) }
        }
    }

    private fun observeExternalIngestService() {
        val service = ingestService ?: return
        scope.launch {
            service.serverStatus.collect { status ->
                _uiState.update { it.copy(serverStatus = status) }
            }
        }
        scope.launch {
            service.events.collect { event ->
                handleIngestionEvent(event)
            }
        }
    }

    private fun observeIngestionPipeline() {
        scope.launch {
            ingestionEvents.collect { event ->
                handleIngestionEvent(event)
            }
        }
    }

    private fun handleIngestionEvent(event: IngestionEvent) {
        when (event) {
            is IngestionEvent.TransferStarted -> handleTransferStarted(event)
            is IngestionEvent.TransferProgress -> handleTransferProgress(event)
            is IngestionEvent.TransferCompleted -> handleTransferCompleted(event)
            is IngestionEvent.TransferFailed -> handleTransferFailed(event)
        }
    }

    private fun handleTransferStarted(event: IngestionEvent.TransferStarted) {
        _uiState.update { state ->
            val updatedItems = listOf(event.item) + state.items.filterNot { it.id == event.item.id }
            val nextSelectedId = if (state.isLiveFollowEnabled) {
                event.item.id
            } else {
                state.selectedItemId ?: event.item.id
            }
            state.copy(
                items = updatedItems,
                selectedItemId = nextSelectedId,
            )
        }
    }

    private fun handleTransferProgress(event: IngestionEvent.TransferProgress) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == event.itemId) {
                        item.copy(transferStatus = TransferStatus.Transferring(event.progress))
                    } else {
                        item
                    }
                },
            )
        }
    }

    private fun handleTransferCompleted(event: IngestionEvent.TransferCompleted) {
        var completedItem: TetherMediaItem? = null
        _uiState.update { state ->
            val updatedItems = state.items.map { item ->
                if (item.id == event.itemId) {
                    item.copy(
                        transferStatus = TransferStatus.Completed,
                        localUri = event.localUri,
                        fileSize = event.fileSizeBytes ?: item.fileSize,
                        exifMetadata = event.exifMetadata ?: item.exifMetadata,
                    ).also { completedItem = it }
                } else {
                    item
                }
            }
            val nextSelectedId = if (state.isLiveFollowEnabled) {
                event.itemId
            } else {
                state.selectedItemId
            }
            state.copy(
                items = updatedItems,
                selectedItemId = nextSelectedId,
            )
        }
        completedItem?.let { item ->
            scope.launch { cullingRepository?.upsertItem(item) }
            extractPreviewAsync(item, event.localUri)
            driveCoordinator.onPhotoIngested(
                item = item,
                sessionName = _uiState.value.sessionName,
                localUri = event.localUri,
            )
        }
    }

    private fun handleTransferFailed(event: IngestionEvent.TransferFailed) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == event.itemId) {
                        item.copy(transferStatus = TransferStatus.Failed(event.reason))
                    } else {
                        item
                    }
                },
            )
        }
    }

    private fun restorePersistedItems() {
        val repo = cullingRepository ?: return
        scope.launch {
            try {
                val saved = repo.observeItems().first()
                if (saved.isNotEmpty()) {
                    _uiState.update { state ->
                        val existingIds = saved.map { it.id }.toSet()
                        val remaining = state.items.filterNot { it.id in existingIds }
                        val merged = saved + remaining
                        state.copy(
                            items = merged,
                            selectedItemId = saved.firstOrNull()?.id ?: state.selectedItemId,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 로컬 DB 복원 실패 시 빈 세션 상태로 계속 진행
            }
        }
    }

    private fun extractPreviewAsync(item: TetherMediaItem, localUri: String) {
        val extractor = rawPreviewExtractor ?: return
        scope.launch {
            try {
                val extracted = extractor.extract(filePath = localUri, isRaw = item.isRaw)
                val cachedPreviewUri = extracted.previewJpegBytes?.let { bytes ->
                    photoStorage?.savePreviewJpeg(item.id, bytes)
                }
                var updatedItem: TetherMediaItem? = null
                _uiState.update { state ->
                    state.copy(
                        items = state.items.map { existing ->
                            if (existing.id == item.id) {
                                existing.copy(
                                    previewUri = cachedPreviewUri ?: existing.previewUri,
                                    exifMetadata = extracted.exif ?: existing.exifMetadata,
                                ).also { updatedItem = it }
                            } else {
                                existing
                            }
                        },
                    )
                }
                updatedItem?.let { cullingRepository?.upsertItem(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 비동기 미리보기 추출 실패 시 기본 상태 유지
            }
        }
    }

    private fun handleSelectItem(itemId: String, isUserGesture: Boolean) {
        _uiState.update { state ->
            val latestItemId = state.items.firstOrNull()?.id
            val shouldKeepLiveFollow = state.isLiveFollowEnabled && !(isUserGesture && itemId != latestItemId)
            state.copy(
                selectedItemId = itemId,
                isLiveFollowEnabled = shouldKeepLiveFollow,
            )
        }
    }

    private fun handleStepSelection(delta: Int) {
        val state = _uiState.value
        val visible = state.visibleItems
        if (visible.isEmpty()) return
        val currentId = state.selectedItem?.id
        val currentIndex = visible.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val nextIndex = (currentIndex + delta).coerceIn(0, visible.lastIndex)
        val nextItem = visible[nextIndex]
        if (nextItem.id != currentId) {
            handleSelectItem(nextItem.id, isUserGesture = true)
        }
    }

    private fun handleToggleLiveFollow() {
        _uiState.update { state ->
            val enabling = !state.isLiveFollowEnabled
            val latestItemId = state.items.firstOrNull()?.id
            state.copy(
                isLiveFollowEnabled = enabling,
                selectedItemId = if (enabling && latestItemId != null) latestItemId else state.selectedItemId,
            )
        }
    }

    private fun handlePauseLiveFollowOnGesture() {
        _uiState.update { state ->
            if (state.isLiveFollowEnabled) {
                state.copy(isLiveFollowEnabled = false)
            } else {
                state
            }
        }
    }

    private fun handleUpdateSessionName(sessionName: String) {
        val trimmed = sessionName.trim()
        if (trimmed.isEmpty()) return
        photoStorage?.updateSessionName(trimmed)
        _uiState.update { it.copy(sessionName = trimmed) }
    }

    private fun handleUpdateRating(itemId: String, rating: Int, toggleIfSame: Boolean) {
        val clamped = rating.coerceIn(0, 5)
        updateItemField(
            itemId = itemId,
            resolveNext = { item ->
                val next = when {
                    clamped == 0 -> 0
                    toggleIfSame && item.rating == clamped -> 0
                    else -> clamped
                }
                next.takeIf { it != item.rating }
            },
            applyUpdate = { item, next -> item.copy(rating = next) },
            persist = { repo, next -> repo.updateRating(itemId, next) },
        )
    }

    private fun handleUpdateFlag(itemId: String, flag: CullingFlag, toggleIfSame: Boolean) {
        updateItemField(
            itemId = itemId,
            resolveNext = { item ->
                val next = when {
                    flag == CullingFlag.UNFLAGGED -> CullingFlag.UNFLAGGED
                    toggleIfSame && item.flag == flag -> CullingFlag.UNFLAGGED
                    else -> flag
                }
                next.takeIf { it != item.flag }
            },
            applyUpdate = { item, next -> item.copy(flag = next) },
            persist = { repo, next -> repo.updateFlag(itemId, next) },
        )
    }

    private fun handleUpdateColorLabel(itemId: String, colorLabel: ColorLabel, toggleIfSame: Boolean) {
        updateItemField(
            itemId = itemId,
            resolveNext = { item ->
                val next = when {
                    colorLabel == ColorLabel.NONE -> ColorLabel.NONE
                    toggleIfSame && item.colorLabel == colorLabel -> ColorLabel.NONE
                    else -> colorLabel
                }
                next.takeIf { it != item.colorLabel }
            },
            applyUpdate = { item, next -> item.copy(colorLabel = next) },
            persist = { repo, next -> repo.updateColorLabel(itemId, next) },
        )
    }

    private inline fun <T> updateItemField(
        itemId: String,
        crossinline resolveNext: (TetherMediaItem) -> T?,
        crossinline applyUpdate: (TetherMediaItem, T) -> TetherMediaItem,
        crossinline persist: suspend (CullingRepository, T) -> Unit,
    ) {
        var resolvedValue: T? = null
        var updatedItem: TetherMediaItem? = null
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) {
                        val nextValue = resolveNext(item)
                        if (nextValue != null) {
                            resolvedValue = nextValue
                            applyUpdate(item, nextValue).also { updatedItem = it }
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                },
            )
        }
        val finalValue = resolvedValue ?: return
        val repo = cullingRepository ?: return
        scope.launch {
            updatedItem?.let { repo.upsertItem(it) }
            persist(repo, finalValue)
        }
    }

    private fun handleToggleServerStatus() {
        val controller = ftpHostController
        val service = ingestService
        if (controller == null && service == null) {
            _uiState.update { state ->
                val nextStatus = if (state.serverStatus is ServerStatus.Running) {
                    ServerStatus.Stopped
                } else {
                    ServerStatus.Running()
                }
                state.copy(serverStatus = nextStatus)
            }
            return
        }
        val shouldStop = _uiState.value.serverStatus is ServerStatus.Running ||
            _uiState.value.serverStatus is ServerStatus.Starting
        scope.launch {
            toggleFtpHost(controller = controller, service = service, shouldStop = shouldStop)
        }
    }

    private suspend fun toggleFtpHost(
        controller: FtpHostController?,
        service: IngestService?,
        shouldStop: Boolean,
    ) {
        if (shouldStop) {
            if (controller != null) controller.stop() else service?.stopFtpServer()
        } else {
            val port = TetheringDemoFixtures.DEFAULT_FTP_PORT
            if (controller != null) controller.start(port) else service?.startFtpServer(port)
        }
    }
}
