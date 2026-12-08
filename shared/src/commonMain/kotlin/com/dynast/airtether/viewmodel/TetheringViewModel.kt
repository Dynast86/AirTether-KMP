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
import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.model.TransferStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * User intents in the MVI / Unidirectional Data Flow architecture.
 */
sealed interface TetheringIntent {
    data class SelectItem(val itemId: String, val isUserGesture: Boolean = true) : TetheringIntent
    data object SelectNextItem : TetheringIntent
    data object SelectPreviousItem : TetheringIntent
    data object ToggleLiveFollow : TetheringIntent
    data object PauseLiveFollowOnGesture : TetheringIntent
    data object ToggleExifOverlay : TetheringIntent
    data class UpdateRating(
        val itemId: String,
        val rating: Int,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class UpdateFlag(
        val itemId: String,
        val flag: CullingFlag,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class UpdateColorLabel(
        val itemId: String,
        val colorLabel: ColorLabel,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class SetRatingFilter(val minRating: Int) : TetheringIntent
    data class SetFlagFilter(val flag: CullingFlag?) : TetheringIntent
    data class UpdateSessionName(val sessionName: String) : TetheringIntent
    data object LoadDemoSession : TetheringIntent
    data object ClearMockItems : TetheringIntent
    data object SimulateIncomingPhoto : TetheringIntent
    data class RetryTransfer(val itemId: String) : TetheringIntent
    data object ToggleServerStatus : TetheringIntent
    data object TogglePtpSession : TetheringIntent
    data object ToggleLiveView : TetheringIntent
    data object TriggerPtpShutter : TetheringIntent
    data class ConnectWifiPtp(val host: String, val port: Int = 15740) : TetheringIntent
    data object SignInGoogleDrive : TetheringIntent
    data object SignOutGoogleDrive : TetheringIntent
    data object ToggleDriveAutoUpload : TetheringIntent
    data class UpdateDriveFormatFilter(val includeRaw: Boolean, val includeJpg: Boolean) : TetheringIntent
    data class UploadItemToDrive(val itemId: String) : TetheringIntent
    data class UploadRatedItemsToDrive(val minRating: Int = 1) : TetheringIntent
    data class SetThemeMode(val mode: ThemeMode) : TetheringIntent
    data object ToggleDynamicColor : TetheringIntent
    data class SetAppLanguage(val language: AppLanguage) : TetheringIntent
}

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
        val fileSizeBytes: Long? = null
    ) : IngestionEvent
    data class TransferFailed(val itemId: String, val reason: String) : IngestionEvent
}

class TetheringViewModel(
    autoSimulateInitialTransfer: Boolean = false,
    seedMockItems: Boolean = false,
    coroutineScope: CoroutineScope? = null,
    private val ingestService: IngestService? = null,
    private val rawPreviewExtractor: RawPreviewExtractor? = null,
    private val photoStorage: PhotoStorage? = null,
    private val cullingRepository: CullingRepository? = null,
    private val ftpHostController: FtpHostController? = null,
    private val ptpSessionManager: PtpSessionManager? = null,
    private val ptpIngestionEvents: Flow<IngestionEvent>? = null,
    private val onConnectWifiPtp: (suspend (host: String, port: Int) -> Result<Unit>)? = null,
    private val googleDriveAuthManager: GoogleDriveAuthManager? = null,
    private val googleDriveSyncManager: GoogleDriveSyncManager? = null,
) : ViewModel() {

    private val scope: CoroutineScope = coroutineScope ?: runCatching {
        viewModelScope
    }.getOrElse {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    private val _uiState = MutableStateFlow(
        if (seedMockItems) createInitialMockState() else createInitialProductionState()
    )
    val uiState: StateFlow<TetheringUiState> = _uiState.asStateFlow()

    // SharedFlow simulating background FTP (Port 2121) / USB PTP ingestion events
    private val ingestionEvents = MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 32)

    private var sequenceCounter = 1048

    init {
        photoStorage?.updateSessionName(_uiState.value.sessionName)
        restorePersistedItems()
        observeIngestionPipeline()
        observeExternalIngestService()
        observePtpSession()
        observeGoogleDrive()
        if (autoSimulateInitialTransfer && seedMockItems) {
            simulateInitialActiveTransfer()
        }
    }

    fun onIntent(intent: TetheringIntent) {
        when (intent) {
            is TetheringIntent.SelectItem -> handleSelectItem(intent.itemId, intent.isUserGesture)
            TetheringIntent.SelectNextItem -> handleStepSelection(delta = 1)
            TetheringIntent.SelectPreviousItem -> handleStepSelection(delta = -1)
            TetheringIntent.ToggleLiveFollow -> handleToggleLiveFollow()
            TetheringIntent.PauseLiveFollowOnGesture -> handlePauseLiveFollowOnGesture()
            TetheringIntent.ToggleExifOverlay -> handleToggleExifOverlay()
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
            is TetheringIntent.UpdateSessionName -> {
                val trimmed = intent.sessionName.trim()
                if (trimmed.isNotEmpty()) {
                    photoStorage?.updateSessionName(trimmed)
                    _uiState.update { it.copy(sessionName = trimmed) }
                }
            }
            TetheringIntent.LoadDemoSession -> handleLoadDemoSession()
            TetheringIntent.ClearMockItems -> _uiState.update { state ->
                val realOnly = state.items.filterNot {
                    it.id.startsWith("mock-") || it.id.startsWith("item_")
                }
                state.copy(
                    items = realOnly,
                    selectedItemId = realOnly.firstOrNull()?.id,
                )
            }
            TetheringIntent.SimulateIncomingPhoto -> simulateIncomingPhoto()
            is TetheringIntent.RetryTransfer -> retryTransfer(intent.itemId)
            TetheringIntent.ToggleServerStatus -> handleToggleServerStatus()
            TetheringIntent.TogglePtpSession -> handleTogglePtpSession()
            TetheringIntent.ToggleLiveView -> handleToggleLiveView()
            TetheringIntent.TriggerPtpShutter -> handleTriggerPtpShutter()
            is TetheringIntent.ConnectWifiPtp -> handleConnectWifiPtp(intent.host, intent.port)
            TetheringIntent.SignInGoogleDrive -> handleSignInGoogleDrive()
            TetheringIntent.SignOutGoogleDrive -> handleSignOutGoogleDrive()
            TetheringIntent.ToggleDriveAutoUpload -> handleToggleDriveAutoUpload()
            is TetheringIntent.UpdateDriveFormatFilter -> {
                googleDriveSyncManager?.updateFormatFilter(
                    includeRaw = intent.includeRaw,
                    includeJpg = intent.includeJpg,
                )
            }
            is TetheringIntent.UploadItemToDrive -> handleUploadItemToDrive(intent.itemId)
            is TetheringIntent.UploadRatedItemsToDrive -> handleUploadRatedItemsToDrive(intent.minRating)
            is TetheringIntent.SetThemeMode -> _uiState.update { it.copy(themeMode = intent.mode) }
            TetheringIntent.ToggleDynamicColor -> _uiState.update {
                it.copy(isDynamicColorEnabled = !it.isDynamicColorEnabled)
            }
            is TetheringIntent.SetAppLanguage -> _uiState.update { it.copy(appLanguage = intent.language) }
        }
    }

    private fun observeGoogleDrive() {
        val auth = googleDriveAuthManager
        if (auth != null) {
            _uiState.update { it.copy(isGoogleOAuthConfigured = auth.isConfigured) }
            scope.launch { auth.restoreSession() }
            scope.launch {
                auth.authState.collect { authState ->
                    _uiState.update { state ->
                        val nextProfile = when (authState) {
                            is com.dynast.airtether.core.googledrive.auth.GoogleAuthState.SignedIn -> {
                                val email = authState.accountEmail
                                com.dynast.airtether.model.UserProfile(
                                    displayName = authState.accountName?.takeIf { it.isNotBlank() }
                                        ?: email?.substringBefore('@')
                                        ?: "Google User",
                                    email = email,
                                    avatarUrl = authState.avatarUrl,
                                )
                            }
                            com.dynast.airtether.core.googledrive.auth.GoogleAuthState.SignedOut -> {
                                com.dynast.airtether.model.UserProfile()
                            }
                            else -> state.userProfile
                        }
                        state.copy(
                            googleAuthState = authState,
                            userProfile = nextProfile,
                        )
                    }
                }
            }
        }
        val sync = googleDriveSyncManager ?: return
        scope.launch {
            sync.settings.collect { settings ->
                _uiState.update { it.copy(driveSyncSettings = settings) }
            }
        }
        scope.launch {
            sync.uploadStatuses.collect { statuses ->
                _uiState.update { it.copy(driveUploadStatuses = statuses) }
            }
        }
    }

    private fun handleSignInGoogleDrive() {
        val auth = googleDriveAuthManager ?: return
        scope.launch {
            auth.signIn()
        }
    }

    private fun handleSignOutGoogleDrive() {
        val auth = googleDriveAuthManager ?: return
        scope.launch {
            auth.signOut()
            googleDriveSyncManager?.clearStatuses()
        }
    }

    private fun handleToggleDriveAutoUpload() {
        val sync = googleDriveSyncManager ?: return
        sync.setAutoUploadEnabled(!sync.settings.value.autoUploadEnabled)
    }

    private fun handleUploadItemToDrive(itemId: String) {
        val sync = googleDriveSyncManager ?: return
        val state = _uiState.value
        val item = state.items.find { it.id == itemId } ?: return
        if (item.transferStatus !is TransferStatus.Completed) return
        sync.enqueueUpload(
            itemId = item.id,
            sessionName = state.sessionName,
            fileName = item.fileName,
            localUri = item.localUri,
        )
    }

    private fun handleUploadRatedItemsToDrive(minRating: Int) {
        val sync = googleDriveSyncManager ?: return
        val state = _uiState.value
        val threshold = minRating.coerceIn(1, 5)
        state.items
            .filter { it.transferStatus is TransferStatus.Completed && it.rating >= threshold }
            .forEach { item ->
                sync.enqueueUpload(
                    itemId = item.id,
                    sessionName = state.sessionName,
                    fileName = item.fileName,
                    localUri = item.localUri,
                )
            }
    }

    private fun handleConnectWifiPtp(host: String, port: Int) {
        val connector = onConnectWifiPtp ?: return
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            _uiState.update { it.copy(ptpErrorMessage = null, ptpEndpointLabel = "$trimmed:$port") }
            val result = connector(trimmed, port)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        ptpErrorMessage = result.exceptionOrNull()?.message ?: "Wi-Fi PTP connection failed",
                    )
                }
            }
        }
    }

    private fun observePtpSession() {
        ptpIngestionEvents?.let { events ->
            scope.launch {
                events.collect { event ->
                    handleIngestionEvent(event)
                }
            }
        }
        val ptp = ptpSessionManager ?: return
        scope.launch {
            ptp.isConnected.collect { connected ->
                _uiState.update { state ->
                    state.copy(
                        isPtpConnected = connected,
                        liveViewFrame = if (connected) state.liveViewFrame else null,
                    )
                }
            }
        }
        scope.launch {
            ptp.isLiveViewActive.collect { active ->
                _uiState.update { state ->
                    state.copy(
                        isLiveViewActive = active,
                        liveViewFrame = if (active) state.liveViewFrame else null,
                    )
                }
            }
        }
        scope.launch {
            ptp.observeLiveViewFrames().collect { frame ->
                _uiState.update { state ->
                    if (state.isLiveViewActive) {
                        state.copy(liveViewFrame = frame)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun handleTogglePtpSession() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (ptp.isConnected.value) {
                ptp.closeSession()
            } else {
                ptp.openSession()
            }
        }
    }

    private fun handleToggleLiveView() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (ptp.isLiveViewActive.value) {
                ptp.stopLiveView()
            } else {
                if (!ptp.isConnected.value) {
                    val opened = ptp.openSession()
                    if (opened.isFailure) return@launch
                }
                ptp.startLiveView()
            }
        }
    }

    private fun handleTriggerPtpShutter() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (!ptp.isConnected.value) {
                val opened = ptp.openSession()
                if (opened.isFailure) return@launch
            }
            ptp.triggerShutter()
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
            is IngestionEvent.TransferStarted -> {
                _uiState.update { state ->
                    val updatedItems = listOf(event.item) + state.items
                    val nextSelectedId = if (state.isLiveFollowEnabled) {
                        event.item.id
                    } else {
                        state.selectedItemId ?: event.item.id
                    }
                    state.copy(
                        items = updatedItems,
                        selectedItemId = nextSelectedId
                    )
                }
            }

                    is IngestionEvent.TransferProgress -> {
                        _uiState.update { state ->
                            state.copy(
                                items = state.items.map { item ->
                                    if (item.id == event.itemId) {
                                        item.copy(transferStatus = TransferStatus.Transferring(event.progress))
                                    } else {
                                        item
                                    }
                                }
                            )
                        }
                    }

                    is IngestionEvent.TransferCompleted -> {
                        var completedItem: TetherMediaItem? = null
                        _uiState.update { state ->
                            val updatedItems = state.items.map { item ->
                                if (item.id == event.itemId) {
                                    item.copy(
                                        transferStatus = TransferStatus.Completed,
                                        localUri = event.localUri,
                                        fileSize = event.fileSizeBytes ?: item.fileSize,
                                        exifMetadata = event.exifMetadata ?: item.exifMetadata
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
                                selectedItemId = nextSelectedId
                            )
                        }
                        completedItem?.let { item ->
                            scope.launch { cullingRepository?.upsertItem(item) }
                            extractPreviewAsync(item, event.localUri)
                            googleDriveSyncManager?.onPhotoIngested(
                                itemId = item.id,
                                sessionName = _uiState.value.sessionName,
                                fileName = item.fileName,
                                localUri = event.localUri,
                                isRaw = item.isRaw,
                            )
                        }
                    }

                    is IngestionEvent.TransferFailed -> {
                        _uiState.update { state ->
                            state.copy(
                                items = state.items.map { item ->
                                    if (item.id == event.itemId) {
                                        item.copy(transferStatus = TransferStatus.Failed(event.reason))
                                    } else {
                                        item
                                    }
                                }
                            )
                        }
                    }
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
                            selectedItemId = saved.firstOrNull()?.id ?: state.selectedItemId
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 초기 저장소 복원 실패 시 빈 세션 상태로 계속 진행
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
                        }
                    )
                }
                updatedItem?.let { cullingRepository?.upsertItem(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 임베디드 프리뷰 추출 실패 시 기본 썸네일/플레이스홀더 유지
            }
        }
    }

    private fun handleSelectItem(itemId: String, isUserGesture: Boolean) {
        _uiState.update { state ->
            val latestItemId = state.items.firstOrNull()?.id
            // Pause Live Follow when user manually selects an older item in the filmstrip
            val shouldKeepLiveFollow = if (isUserGesture && itemId != latestItemId) {
                false
            } else {
                state.isLiveFollowEnabled
            }
            state.copy(
                selectedItemId = itemId,
                isLiveFollowEnabled = shouldKeepLiveFollow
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
                selectedItemId = if (enabling && latestItemId != null) latestItemId else state.selectedItemId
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

    private fun handleToggleExifOverlay() {
        _uiState.update { state ->
            state.copy(isExifOverlayVisible = !state.isExifOverlayVisible)
        }
    }

    private fun handleUpdateRating(itemId: String, rating: Int, toggleIfSame: Boolean) {
        val clampedRating = rating.coerceIn(0, 5)
        var resolvedRating: Int? = null
        var ratedItem: TetherMediaItem? = null
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) {
                        val nextRating = when {
                            clampedRating == 0 -> 0
                            toggleIfSame && item.rating == clampedRating -> 0
                            else -> clampedRating
                        }
                        if (nextRating != item.rating) {
                            resolvedRating = nextRating
                            item.copy(rating = nextRating).also { ratedItem = it }
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                }
            )
        }
        val finalRating = resolvedRating ?: return
        val repo = cullingRepository ?: return
        scope.launch {
            ratedItem?.let { repo.upsertItem(it) }
            repo.updateRating(itemId, finalRating)
        }
    }

    private fun handleUpdateFlag(itemId: String, flag: CullingFlag, toggleIfSame: Boolean) {
        var resolvedFlag: CullingFlag? = null
        var updatedItem: TetherMediaItem? = null
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) {
                        val nextFlag = when {
                            flag == CullingFlag.UNFLAGGED -> CullingFlag.UNFLAGGED
                            toggleIfSame && item.flag == flag -> CullingFlag.UNFLAGGED
                            else -> flag
                        }
                        if (nextFlag != item.flag) {
                            resolvedFlag = nextFlag
                            item.copy(flag = nextFlag).also { updatedItem = it }
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                }
            )
        }
        val finalFlag = resolvedFlag ?: return
        val repo = cullingRepository ?: return
        scope.launch {
            updatedItem?.let { repo.upsertItem(it) }
            repo.updateFlag(itemId, finalFlag)
        }
    }

    private fun handleUpdateColorLabel(itemId: String, colorLabel: ColorLabel, toggleIfSame: Boolean) {
        var resolvedLabel: ColorLabel? = null
        var updatedItem: TetherMediaItem? = null
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) {
                        val nextLabel = when {
                            colorLabel == ColorLabel.NONE -> ColorLabel.NONE
                            toggleIfSame && item.colorLabel == colorLabel -> ColorLabel.NONE
                            else -> colorLabel
                        }
                        if (nextLabel != item.colorLabel) {
                            resolvedLabel = nextLabel
                            item.copy(colorLabel = nextLabel).also { updatedItem = it }
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                }
            )
        }
        val finalLabel = resolvedLabel ?: return
        val repo = cullingRepository ?: return
        scope.launch {
            updatedItem?.let { repo.upsertItem(it) }
            repo.updateColorLabel(itemId, finalLabel)
        }
    }

    private fun handleLoadDemoSession() {
        val sampleItems = createSampleMockItems()
        _uiState.update { state ->
            val existingIds = state.items.map { it.id }.toSet()
            val toAdd = sampleItems.filterNot { it.id in existingIds }
            val merged = toAdd + state.items
            state.copy(
                items = merged,
                selectedItemId = toAdd.firstOrNull { it.transferStatus is TransferStatus.Completed }?.id
                    ?: merged.firstOrNull()?.id
            )
        }
        simulateInitialActiveTransfer()
    }

    private fun handleToggleServerStatus() {
        val controller = ftpHostController
        val service = ingestService
        if (controller != null || service != null) {
            scope.launch {
                when (_uiState.value.serverStatus) {
                    is ServerStatus.Running, ServerStatus.Starting -> {
                        if (controller != null) controller.stop() else service?.stopFtpServer()
                    }
                    else -> {
                        if (controller != null) controller.start(2121) else service?.startFtpServer(2121)
                    }
                }
            }
            return
        }
        _uiState.update { state ->
            val nextStatus = when (state.serverStatus) {
                is ServerStatus.Running -> ServerStatus.Stopped
                else -> ServerStatus.Running(ipAddress = "192.168.43.1", port = 2121)
            }
            state.copy(serverStatus = nextStatus)
        }
    }

    /**
     * Simulates an incoming wireless FTP photo transfer and sub-50ms embedded JPEG preview extraction.
     */
    fun simulateIncomingPhoto() {
        val currentNumber = ++sequenceCounter
        val isRawShot = currentNumber % 3 != 0
        val extension = if (isRawShot) {
            when (currentNumber % 3) {
                1 -> "ARW"
                else -> "CR3"
            }
        } else {
            "JPG"
        }
        val fileName = "_DSC$currentNumber.$extension"
        val itemId = "item_$currentNumber"
        val fileSize = if (isRawShot) 54_525_952L else 14_680_064L
        val mockExif = SAMPLE_EXIF_PRESETS[currentNumber % SAMPLE_EXIF_PRESETS.size]
        val mockAccent = ACCENT_PALETTE[currentNumber % ACCENT_PALETTE.size]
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
            previewAccentHex = mockAccent
        )

        scope.launch {
            ingestionEvents.emit(IngestionEvent.TransferStarted(incomingItem))
            val steps = listOf(0.24f, 0.48f, 0.72f, 0.91f, 1.0f)
            for (step in steps) {
                delay(180L)
                if (step < 1.0f) {
                    ingestionEvents.emit(IngestionEvent.TransferProgress(itemId, step))
                } else {
                    ingestionEvents.emit(
                        IngestionEvent.TransferCompleted(
                            itemId = itemId,
                            localUri = "file:///storage/emulated/0/Pictures/AirTether/$fileName",
                            exifMetadata = mockExif
                        )
                    )
                }
            }
        }
    }

    private fun retryTransfer(itemId: String) {
        val targetItem = _uiState.value.items.find { it.id == itemId } ?: return
        val fallbackExif = targetItem.exifMetadata ?: SAMPLE_EXIF_PRESETS.first()
        scope.launch {
            val steps = listOf(0.2f, 0.55f, 0.85f, 1.0f)
            for (step in steps) {
                ingestionEvents.emit(IngestionEvent.TransferProgress(itemId, step))
                delay(160L)
            }
            ingestionEvents.emit(
                IngestionEvent.TransferCompleted(
                    itemId = itemId,
                    localUri = "file:///storage/emulated/0/Pictures/AirTether/${targetItem.fileName}",
                    exifMetadata = fallbackExif
                )
            )
        }
    }

    private fun simulateInitialActiveTransfer() {
        val transferringItem = _uiState.value.items.firstOrNull {
            it.transferStatus is TransferStatus.Transferring
        } ?: return

        scope.launch {
            val steps = listOf(0.52f, 0.78f, 0.95f, 1.0f)
            for (step in steps) {
                delay(350L)
                if (step < 1.0f) {
                    ingestionEvents.emit(IngestionEvent.TransferProgress(transferringItem.id, step))
                } else {
                    ingestionEvents.emit(
                        IngestionEvent.TransferCompleted(
                            itemId = transferringItem.id,
                            localUri = "file:///storage/emulated/0/Pictures/AirTether/${transferringItem.fileName}",
                            exifMetadata = transferringItem.exifMetadata ?: SAMPLE_EXIF_PRESETS.first()
                        )
                    )
                }
            }
        }
    }

    companion object {
        private val ACCENT_PALETTE = listOf(
            0xFF38BDF8,
            0xFFA855F7,
            0xFF10B981,
            0xFFF59E0B,
            0xFFF43F5E,
            0xFF6366F1
        )

        private val SAMPLE_EXIF_PRESETS = listOf(
            ExifMetadata(
                shutterSpeed = "1/1600s",
                aperture = "f/1.4",
                iso = 100,
                focalLength = "50mm",
                cameraModel = "Sony ILCE-7RM5"
            ),
            ExifMetadata(
                shutterSpeed = "1/800s",
                aperture = "f/2.8",
                iso = 250,
                focalLength = "85mm",
                cameraModel = "Sony ILCE-1"
            ),
            ExifMetadata(
                shutterSpeed = "1/2500s",
                aperture = "f/1.2",
                iso = 160,
                focalLength = "35mm",
                cameraModel = "Canon EOS R5 Mark II"
            ),
            ExifMetadata(
                shutterSpeed = "1/500s",
                aperture = "f/4.0",
                iso = 64,
                focalLength = "70mm",
                cameraModel = "Nikon Z8"
            )
        )

        private fun createInitialProductionState(): TetheringUiState {
            return TetheringUiState(
                serverStatus = ServerStatus.Running(ipAddress = "192.168.43.1", port = 2121),
                isLiveFollowEnabled = true,
                items = emptyList(),
                selectedItemId = null,
                isExifOverlayVisible = true,
                sessionName = "Studio_Portrait_S01"
            )
        }

        private fun createSampleMockItems(): List<TetherMediaItem> {
            return listOf(
                TetherMediaItem(
                    id = "item_1048",
                    fileName = "_DSC1048.ARW",
                    fileSize = 62_914_560L,
                    transferStatus = TransferStatus.Transferring(progress = 0.34f),
                    localUri = null,
                    exifMetadata = ExifMetadata(
                        shutterSpeed = "1/1600s",
                        aperture = "f/1.4",
                        iso = 100,
                        focalLength = "50mm",
                        cameraModel = "Sony ILCE-7RM5"
                    ),
                    rating = 0,
                    capturedAt = "10:42:41",
                    previewAccentHex = 0xFF38BDF8
                ),
                TetherMediaItem(
                    id = "item_1047",
                    fileName = "_DSC1047.ARW",
                    fileSize = 61_341_696L,
                    transferStatus = TransferStatus.Completed,
                    localUri = "file:///storage/emulated/0/Pictures/AirTether/_DSC1047.ARW",
                    exifMetadata = ExifMetadata(
                        shutterSpeed = "1/1250s",
                        aperture = "f/1.4",
                        iso = 100,
                        focalLength = "50mm",
                        cameraModel = "Sony ILCE-7RM5"
                    ),
                    rating = 5,
                    flag = CullingFlag.PICK,
                    colorLabel = ColorLabel.GREEN,
                    capturedAt = "10:42:19",
                    previewAccentHex = 0xFFA855F7
                ),
                TetherMediaItem(
                    id = "item_1046",
                    fileName = "_DSC1046.JPG",
                    fileSize = 15_728_640L,
                    transferStatus = TransferStatus.Completed,
                    localUri = "file:///storage/emulated/0/Pictures/AirTether/_DSC1046.JPG",
                    exifMetadata = ExifMetadata(
                        shutterSpeed = "1/800s",
                        aperture = "f/2.0",
                        iso = 200,
                        focalLength = "85mm",
                        cameraModel = "Sony ILCE-7RM5"
                    ),
                    rating = 4,
                    capturedAt = "10:41:52",
                    previewAccentHex = 0xFF10B981
                ),
                TetherMediaItem(
                    id = "item_1045",
                    fileName = "_DSC1045.CR3",
                    fileSize = 48_234_496L,
                    transferStatus = TransferStatus.Completed,
                    localUri = "file:///storage/emulated/0/Pictures/AirTether/_DSC1045.CR3",
                    exifMetadata = ExifMetadata(
                        shutterSpeed = "1/2000s",
                        aperture = "f/1.2",
                        iso = 160,
                        focalLength = "85mm",
                        cameraModel = "Canon EOS R5 Mark II"
                    ),
                    rating = 3,
                    capturedAt = "10:41:10",
                    previewAccentHex = 0xFFF59E0B
                ),
                TetherMediaItem(
                    id = "item_1044",
                    fileName = "_DSC1044.NEF",
                    fileSize = 51_380_224L,
                    transferStatus = TransferStatus.Failed(reason = "FTP packet timeout"),
                    localUri = null,
                    exifMetadata = ExifMetadata(
                        shutterSpeed = "1/640s",
                        aperture = "f/2.8",
                        iso = 64,
                        focalLength = "70mm",
                        cameraModel = "Nikon Z8"
                    ),
                    rating = 0,
                    capturedAt = "10:40:33",
                    previewAccentHex = 0xFFF43F5E
                )
            )
        }

        private fun createInitialMockState(): TetheringUiState {
            val mockItems = createSampleMockItems()
            return TetheringUiState(
                serverStatus = ServerStatus.Running(ipAddress = "192.168.43.1", port = 2121),
                isLiveFollowEnabled = true,
                items = mockItems,
                selectedItemId = "item_1047",
                isExifOverlayVisible = true,
                sessionName = "Studio_Portrait_S01"
            )
        }
    }
}
