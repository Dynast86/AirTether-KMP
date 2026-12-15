package com.dynast.airtether.viewmodel

import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TransferStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TetheringViewModelTest {

    private fun createTestViewModel(): TetheringViewModel {
        return TetheringViewModel(
            autoSimulateInitialTransfer = false,
            seedMockItems = true,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined)
        )
    }

    @Test
    fun initialStateHasMockItemsAndRunningFtpServer() {
        val viewModel = createTestViewModel()
        val state = viewModel.uiState.value

        val runningStatus = assertIs<ServerStatus.Running>(state.serverStatus)
        assertEquals("192.168.43.1", runningStatus.ipAddress)
        assertEquals(2121, runningStatus.port)
        assertTrue(state.isLiveFollowEnabled)
        assertTrue(state.isExifOverlayVisible)
        assertTrue(state.items.isNotEmpty())
        assertNotNull(state.selectedItem)
    }

    @Test
    fun viewerUserGesturePausesLiveFollow() {
        val viewModel = createTestViewModel()
        assertTrue(viewModel.uiState.value.isLiveFollowEnabled)

        // 메인 뷰어에서 핀치 줌 또는 더블탭 제스처 발생 시 Live Follow가 일시 중지되어야 함
        viewModel.onIntent(TetheringIntent.PauseLiveFollowOnGesture)
        assertFalse(viewModel.uiState.value.isLiveFollowEnabled)
    }

    @Test
    fun selectingOlderItemInFilmstripPausesLiveFollowAndToggleRestoresLatest() {
        val viewModel = createTestViewModel()

        // 필름스트립에서 이전(과거) 사진 수동 선택 시 Live Follow 자동 일시 중지
        val olderItem = viewModel.uiState.value.items.last()
        viewModel.onIntent(TetheringIntent.SelectItem(olderItem.id, isUserGesture = true))
        assertEquals(olderItem.id, viewModel.uiState.value.selectedItemId)
        assertFalse(viewModel.uiState.value.isLiveFollowEnabled)

        // 상단 Live Follow 토글 칩 클릭 시 다시 활성화되면서 최신 사진(index 0)으로 즉시 포커스 이동
        viewModel.onIntent(TetheringIntent.ToggleLiveFollow)
        assertTrue(viewModel.uiState.value.isLiveFollowEnabled)
        assertEquals(viewModel.uiState.value.items.first().id, viewModel.uiState.value.selectedItemId)
    }

    @Test
    fun simulateIncomingPhotoAutoSelectsWhenLiveFollowEnabled() {
        val viewModel = createTestViewModel()
        val initialCount = viewModel.uiState.value.items.size

        // Live Follow가 켜진 상태에서 새 사진 수신 시뮬레이션 실행
        viewModel.onIntent(TetheringIntent.SimulateIncomingPhoto)

        val updatedState = viewModel.uiState.value
        assertEquals(initialCount + 1, updatedState.items.size)
        val newestItem = updatedState.items.first()
        assertEquals(newestItem.id, updatedState.selectedItemId)
        assertIs<TransferStatus.Transferring>(newestItem.transferStatus)
    }

    @Test
    fun simulateIncomingPhotoKeepsCurrentSelectionWhenLiveFollowPaused() {
        val viewModel = createTestViewModel()
        val lockedSelectionId = viewModel.uiState.value.items.last().id

        // 이전 사진을 선택하여 Live Follow 일시 중지
        viewModel.onIntent(TetheringIntent.SelectItem(lockedSelectionId, isUserGesture = true))
        assertFalse(viewModel.uiState.value.isLiveFollowEnabled)

        // 새 사진이 들어와도 사용자가 보고 있던 사진 선택(lockedSelectionId)이 유지되어야 함
        viewModel.onIntent(TetheringIntent.SimulateIncomingPhoto)
        assertEquals(lockedSelectionId, viewModel.uiState.value.selectedItemId)
    }

    @Test
    fun updateRatingAndToggleSameRatingResetsToZero() {
        val viewModel = createTestViewModel()
        val targetId = viewModel.uiState.value.items.first().id

        // 별점 4점 부여
        viewModel.onIntent(TetheringIntent.UpdateRating(targetId, 4))
        assertEquals(4, viewModel.uiState.value.items.first { it.id == targetId }.rating)

        // 동일한 별점(4점)을 다시 클릭하면 0점으로 해제
        viewModel.onIntent(TetheringIntent.UpdateRating(targetId, 4))
        assertEquals(0, viewModel.uiState.value.items.first { it.id == targetId }.rating)
    }

    @Test
    fun toggleExifOverlayAndServerStatus() {
        val viewModel = createTestViewModel()
        assertTrue(viewModel.uiState.value.isExifOverlayVisible)

        viewModel.onIntent(TetheringIntent.ToggleExifOverlay)
        assertFalse(viewModel.uiState.value.isExifOverlayVisible)

        viewModel.onIntent(TetheringIntent.ToggleServerStatus)
        assertIs<ServerStatus.Stopped>(viewModel.uiState.value.serverStatus)

        viewModel.onIntent(TetheringIntent.ToggleServerStatus)
        assertIs<ServerStatus.Running>(viewModel.uiState.value.serverStatus)
    }

    @Test
    fun ratingFilterAndSessionNameUpdate() {
        var recordedSessionName: String? = null
        val fakeStorage = object : com.dynast.airtether.domain.port.PhotoStorage {
            override fun updateSessionName(sessionName: String) {
                recordedSessionName = sessionName
            }
            override suspend fun createPendingFile(fileName: String, mimeType: String) = ""
            override suspend fun writeChunk(pendingHandle: String, bytes: ByteArray, offset: Long) {}
            override suspend fun commitPendingFile(pendingHandle: String) = ""
            override suspend fun abortPendingFile(pendingHandle: String) {}
            override suspend fun savePreviewJpeg(photoId: String, jpegBytes: ByteArray) = ""
        }
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            seedMockItems = true,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            photoStorage = fakeStorage,
        )
        assertEquals("Studio_Portrait_S01", recordedSessionName)

        viewModel.onIntent(TetheringIntent.UpdateSessionName("Wedding_Outdoor_02"))
        assertEquals("Wedding_Outdoor_02", viewModel.uiState.value.sessionName)
        assertEquals("Wedding_Outdoor_02", recordedSessionName)

        viewModel.onIntent(TetheringIntent.SetRatingFilter(4))
        assertTrue(viewModel.uiState.value.visibleItems.isNotEmpty())
        assertTrue(viewModel.uiState.value.visibleItems.all { it.rating >= 4 })

        viewModel.onIntent(TetheringIntent.SetRatingFilter(0))
        assertEquals(viewModel.uiState.value.items.size, viewModel.uiState.value.visibleItems.size)
    }

    @Test
    fun clearMockItemsRemovesInitialAndSimulatedMockItems() {
        val viewModel = createTestViewModel()
        assertTrue(viewModel.uiState.value.hasMockItems)

        viewModel.onIntent(TetheringIntent.SimulateIncomingPhoto)
        assertTrue(viewModel.uiState.value.items.isNotEmpty())

        viewModel.onIntent(TetheringIntent.ClearMockItems)
        assertTrue(viewModel.uiState.value.items.isEmpty())
        assertFalse(viewModel.uiState.value.hasMockItems)
    }

    @Test
    fun ptpSessionLiveViewAndShutterIntentsUpdateState() {
        val fakePtp = FakePtpSessionManager()
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            ptpSessionManager = fakePtp,
        )

        assertFalse(viewModel.uiState.value.isPtpConnected)
        assertFalse(viewModel.uiState.value.isLiveViewActive)

        viewModel.onIntent(TetheringIntent.ToggleLiveView)
        assertTrue(viewModel.uiState.value.isPtpConnected)
        assertTrue(viewModel.uiState.value.isLiveViewActive)

        viewModel.onIntent(TetheringIntent.TriggerPtpShutter)
        assertEquals(1, fakePtp.shutterCount)

        viewModel.onIntent(TetheringIntent.ToggleLiveView)
        assertFalse(viewModel.uiState.value.isLiveViewActive)

        viewModel.onIntent(TetheringIntent.TogglePtpSession)
        assertFalse(viewModel.uiState.value.isPtpConnected)
    }

    @Test
    fun defaultProductionViewModelStartsEmptyUntilDemoLoaded() {
        val productionVm = TetheringViewModel(
            coroutineScope = CoroutineScope(Dispatchers.Unconfined)
        )
        assertTrue(productionVm.uiState.value.items.isEmpty())
        assertNull(productionVm.uiState.value.selectedItem)
        assertFalse(productionVm.uiState.value.hasMockItems)

        productionVm.onIntent(TetheringIntent.LoadDemoSession)
        assertTrue(productionVm.uiState.value.items.isNotEmpty())
        assertTrue(productionVm.uiState.value.hasMockItems)
        assertNotNull(productionVm.uiState.value.selectedItem)
    }

    @Test
    fun explicitZeroRatingClearsAndScrollScrubDoesNotToggleOff() {
        val viewModel = createTestViewModel()
        val targetId = viewModel.uiState.value.items.first().id

        // Non-toggling scroll/scrub update sets 3 and keeps 3 on duplicate events
        viewModel.onIntent(TetheringIntent.UpdateRating(targetId, 3, toggleIfSame = false))
        assertEquals(3, viewModel.uiState.value.items.first { it.id == targetId }.rating)
        viewModel.onIntent(TetheringIntent.UpdateRating(targetId, 3, toggleIfSame = false))
        assertEquals(3, viewModel.uiState.value.items.first { it.id == targetId }.rating)

        // Explicit 0 removes the rating
        viewModel.onIntent(TetheringIntent.UpdateRating(targetId, 0, toggleIfSame = false))
        assertEquals(0, viewModel.uiState.value.items.first { it.id == targetId }.rating)
    }

    @Test
    fun flagColorLabelAndKeyboardStepNavigationWork() {
        val viewModel = createTestViewModel()
        val items = viewModel.uiState.value.items
        val firstId = items[0].id
        val secondId = items[1].id

        // Flag Pick / Reject / Unflagged + Flag Filter
        viewModel.onIntent(TetheringIntent.UpdateFlag(firstId, CullingFlag.PICK))
        assertEquals(CullingFlag.PICK, viewModel.uiState.value.items.first { it.id == firstId }.flag)

        viewModel.onIntent(TetheringIntent.SetFlagFilter(CullingFlag.PICK))
        assertTrue(viewModel.uiState.value.visibleItems.all { it.flag == CullingFlag.PICK })

        // Tapping same filter clears it
        viewModel.onIntent(TetheringIntent.SetFlagFilter(CullingFlag.PICK))
        assertNull(viewModel.uiState.value.flagFilter)

        // Color label set and toggle off
        viewModel.onIntent(TetheringIntent.UpdateColorLabel(firstId, ColorLabel.RED))
        assertEquals(ColorLabel.RED, viewModel.uiState.value.items.first { it.id == firstId }.colorLabel)
        viewModel.onIntent(TetheringIntent.UpdateColorLabel(firstId, ColorLabel.RED))
        assertEquals(ColorLabel.NONE, viewModel.uiState.value.items.first { it.id == firstId }.colorLabel)

        // Step navigation
        viewModel.onIntent(TetheringIntent.SelectItem(firstId, isUserGesture = true))
        viewModel.onIntent(TetheringIntent.SelectNextItem)
        assertEquals(secondId, viewModel.uiState.value.selectedItemId)
        viewModel.onIntent(TetheringIntent.SelectPreviousItem)
        assertEquals(firstId, viewModel.uiState.value.selectedItemId)
    }

    @Test
    fun googleDriveSettingsToggleUpdatesUiState() {
        val authManager = com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager(
            configProvider = {
                com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig(
                    clientId = "test-client.apps.googleusercontent.com",
                    redirectUri = com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig.DEFAULT_DESKTOP_REDIRECT_URI,
                )
            },
            browserLauncher = object : com.dynast.airtether.core.googledrive.auth.GoogleAuthBrowserLauncher {
                override suspend fun launchAndAwaitCallback(
                    authUrl: String,
                    redirectUri: String,
                    expectedState: String,
                ) = com.dynast.airtether.core.googledrive.auth.OAuthCallbackResult.Cancelled
            },
            tokenStore = object : com.dynast.airtether.core.googledrive.auth.OAuthTokenStore {
                override suspend fun load() = null
                override suspend fun save(tokens: com.dynast.airtether.core.googledrive.auth.GoogleOAuthTokens) {}
                override suspend fun clear() {}
            },
        )
        val syncManager = com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager(
            authManager = authManager,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            googleDriveAuthManager = authManager,
            googleDriveSyncManager = syncManager,
        )

        assertTrue(viewModel.uiState.value.isGoogleOAuthConfigured)
        assertFalse(viewModel.uiState.value.driveSyncSettings.autoUploadEnabled)

        viewModel.onIntent(TetheringIntent.ToggleDriveAutoUpload)
        assertTrue(viewModel.uiState.value.driveSyncSettings.autoUploadEnabled)

        viewModel.onIntent(TetheringIntent.UpdateDriveFormatFilter(includeRaw = true, includeJpg = false))
        assertTrue(viewModel.uiState.value.driveSyncSettings.includeRaw)
        assertFalse(viewModel.uiState.value.driveSyncSettings.includeJpg)
    }

    @Test
    fun themeModeAndDynamicColorIntentsUpdateState() {
        val viewModel = createTestViewModel()

        assertEquals(com.dynast.airtether.model.ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
        assertTrue(viewModel.uiState.value.isDynamicColorEnabled)

        viewModel.onIntent(TetheringIntent.SetThemeMode(com.dynast.airtether.model.ThemeMode.LIGHT))
        assertEquals(com.dynast.airtether.model.ThemeMode.LIGHT, viewModel.uiState.value.themeMode)

        viewModel.onIntent(TetheringIntent.SetThemeMode(com.dynast.airtether.model.ThemeMode.DARK))
        assertEquals(com.dynast.airtether.model.ThemeMode.DARK, viewModel.uiState.value.themeMode)

        viewModel.onIntent(TetheringIntent.ToggleDynamicColor)
        assertFalse(viewModel.uiState.value.isDynamicColorEnabled)

        viewModel.onIntent(TetheringIntent.ToggleDynamicColor)
        assertTrue(viewModel.uiState.value.isDynamicColorEnabled)

        assertEquals(com.dynast.airtether.model.AppLanguage.SYSTEM, viewModel.uiState.value.appLanguage)
        viewModel.onIntent(TetheringIntent.SetAppLanguage(com.dynast.airtether.model.AppLanguage.ENGLISH))
        assertEquals(com.dynast.airtether.model.AppLanguage.ENGLISH, viewModel.uiState.value.appLanguage)
        viewModel.onIntent(TetheringIntent.SetAppLanguage(com.dynast.airtether.model.AppLanguage.KOREAN))
        assertEquals(com.dynast.airtether.model.AppLanguage.KOREAN, viewModel.uiState.value.appLanguage)
    }

    @Test
    fun connectWifiPtpUpdatesEndpointAndErrorState() {
        var failNext = true
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            onConnectWifiPtp = { _, _ ->
                if (failNext) Result.failure(IllegalStateException("Handshake refused")) else Result.success(Unit)
            },
        )

        viewModel.onIntent(TetheringIntent.ConnectWifiPtp(" 192.168.1.50 ", 15740))
        assertEquals("192.168.1.50:15740", viewModel.uiState.value.ptpEndpointLabel)
        assertEquals("Handshake refused", viewModel.uiState.value.ptpErrorMessage)

        failNext = false
        viewModel.onIntent(TetheringIntent.ConnectWifiPtp("192.168.1.50", 15740))
        assertNull(viewModel.uiState.value.ptpErrorMessage)
    }

    @Test
    fun blankSessionNameIsIgnoredAndPersistedItemsRestoreWithPreviewExtraction() {
        val persistedItem = com.dynast.airtether.model.TetherMediaItem(
            id = "ftp-1",
            fileName = "_DSC0001.ARW",
            fileSize = 50_000_000L,
            transferStatus = TransferStatus.Completed,
            localUri = "/tmp/_DSC0001.ARW",
            exifMetadata = null,
        )
        val failedRealItem = com.dynast.airtether.model.TetherMediaItem(
            id = "ftp-2",
            fileName = "_DSC0002.ARW",
            fileSize = 50_000_000L,
            transferStatus = TransferStatus.Failed("Socket closed"),
            localUri = null,
            exifMetadata = null,
        )
        val upserted = mutableListOf<com.dynast.airtether.model.TetherMediaItem>()
        val fakeRepo = object : com.dynast.airtether.domain.port.CullingRepository {
            override fun observeItems() = kotlinx.coroutines.flow.flowOf(listOf(persistedItem))
            override suspend fun upsertItem(item: com.dynast.airtether.model.TetherMediaItem) {
                upserted.add(item)
            }
            override suspend fun updateRating(itemId: String, rating: Int) {}
            override suspend fun updateFlag(itemId: String, flag: CullingFlag) {}
            override suspend fun updateColorLabel(itemId: String, colorLabel: ColorLabel) {}
            override suspend fun exportXmpSidecar(item: com.dynast.airtether.model.TetherMediaItem) =
                Result.success("")
        }
        val fakeEvents = kotlinx.coroutines.flow.MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 8)
        val fakeExtractor = com.dynast.airtether.domain.port.RawPreviewExtractor { _, _ ->
            com.dynast.airtether.domain.port.ExtractedPreview(
                previewJpegBytes = byteArrayOf(1, 2, 3),
                exif = com.dynast.airtether.model.ExifMetadata("1/1000s", "f/2.0", 100, "50mm", "TestCam"),
            )
        }
        val fakeStorage = object : com.dynast.airtether.domain.port.PhotoStorage {
            override fun updateSessionName(sessionName: String) {}
            override suspend fun createPendingFile(fileName: String, mimeType: String) = ""
            override suspend fun writeChunk(pendingHandle: String, bytes: ByteArray, offset: Long) {}
            override suspend fun commitPendingFile(pendingHandle: String) = ""
            override suspend fun abortPendingFile(pendingHandle: String) {}
            override suspend fun savePreviewJpeg(photoId: String, jpegBytes: ByteArray) = "/cache/$photoId.jpg"
        }

        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            rawPreviewExtractor = fakeExtractor,
            photoStorage = fakeStorage,
            cullingRepository = fakeRepo,
            ptpIngestionEvents = fakeEvents,
        )

        // Restored persisted item
        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals("ftp-1", viewModel.uiState.value.selectedItemId)

        // Blank session name ignored
        val previousSession = viewModel.uiState.value.sessionName
        viewModel.onIntent(TetheringIntent.UpdateSessionName("   "))
        assertEquals(previousSession, viewModel.uiState.value.sessionName)

        // Real transfer completion triggers preview extraction & persistence
        assertTrue(fakeEvents.tryEmit(IngestionEvent.TransferStarted(failedRealItem)))
        // Real failed item does not fake completion on RetryTransfer
        assertTrue(fakeEvents.tryEmit(IngestionEvent.TransferFailed("ftp-2", "Socket closed")))
        viewModel.onIntent(TetheringIntent.RetryTransfer("ftp-2"))
        assertIs<TransferStatus.Failed>(
            viewModel.uiState.value.items.first { it.id == "ftp-2" }.transferStatus,
        )

        assertTrue(fakeEvents.tryEmit(IngestionEvent.TransferCompleted("ftp-2", "/tmp/_DSC0002.ARW")))
        val completed = viewModel.uiState.value.items.first { it.id == "ftp-2" }
        assertEquals("/cache/ftp-2.jpg", completed.previewUri)
        assertEquals("TestCam", completed.exifMetadata?.cameraModel)
        assertTrue(upserted.any { (it.id == "ftp-2") && (it.previewUri == "/cache/ftp-2.jpg") })
    }

    @Test
    fun duplicateTransferStartedReplacesExistingItemWithoutDuplicateKeys() {
        val fakeEvents = kotlinx.coroutines.flow.MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 8)
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            ptpIngestionEvents = fakeEvents,
        )

        val first = com.dynast.airtether.model.TetherMediaItem(
            id = "ptp-4097",
            fileName = "PHONE_0001.JPG",
            fileSize = 100L,
            transferStatus = TransferStatus.Completed,
            localUri = "/tmp/old.jpg",
            exifMetadata = null,
        )
        val second = first.copy(
            fileSize = 2048L,
            transferStatus = TransferStatus.Transferring(0f),
            localUri = null,
        )

        assertTrue(fakeEvents.tryEmit(IngestionEvent.TransferStarted(first)))
        assertTrue(fakeEvents.tryEmit(IngestionEvent.TransferStarted(second)))

        assertEquals(1, viewModel.uiState.value.items.count { it.id == "ptp-4097" })
        assertEquals(2048L, viewModel.uiState.value.items.first().fileSize)
    }

    @Test
    fun setLiveViewFpsUpdatesUiStateAndForwardsToPtpSession() {
        val fakePtp = FakePtpSessionManager()
        val viewModel = TetheringViewModel(
            autoSimulateInitialTransfer = false,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            ptpSessionManager = fakePtp,
        )

        viewModel.onIntent(
            TetheringIntent.SetLiveViewFps(com.dynast.airtether.domain.port.LiveViewFpsOption.FPS_60)
        )

        assertEquals(
            com.dynast.airtether.domain.port.LiveViewFpsOption.FPS_60,
            viewModel.uiState.value.liveViewFpsOption,
        )
        assertEquals(
            com.dynast.airtether.domain.port.LiveViewFpsOption.FPS_60,
            fakePtp.selectedFpsOption,
        )
    }
}

private class FakePtpSessionManager : com.dynast.airtether.domain.port.PtpSessionManager {
    private val _isConnected = kotlinx.coroutines.flow.MutableStateFlow(false)
    override val isConnected = _isConnected

    private val _isLiveViewActive = kotlinx.coroutines.flow.MutableStateFlow(false)
    override val isLiveViewActive = _isLiveViewActive

    private val _liveViewFpsOption = kotlinx.coroutines.flow.MutableStateFlow(
        com.dynast.airtether.domain.port.LiveViewFpsOption.AUTO
    )
    override val liveViewFpsOption = _liveViewFpsOption

    private val frames = kotlinx.coroutines.flow.MutableSharedFlow<com.dynast.airtether.domain.port.LiveViewFramePacket>()
    var shutterCount = 0
    var selectedFpsOption = com.dynast.airtether.domain.port.LiveViewFpsOption.AUTO

    override suspend fun openSession(): Result<Unit> {
        _isConnected.value = true
        return Result.success(Unit)
    }

    override suspend fun closeSession() {
        _isLiveViewActive.value = false
        _isConnected.value = false
    }

    override fun observeLiveViewFrames() = frames

    override suspend fun startLiveView(): Result<Unit> {
        _isLiveViewActive.value = true
        return Result.success(Unit)
    }

    override suspend fun stopLiveView() {
        _isLiveViewActive.value = false
    }

    override fun setLiveViewFpsOption(option: com.dynast.airtether.domain.port.LiveViewFpsOption) {
        selectedFpsOption = option
        _liveViewFpsOption.value = option
    }

    override suspend fun triggerShutter(): Result<Unit> {
        shutterCount++
        return Result.success(Unit)
    }
}
