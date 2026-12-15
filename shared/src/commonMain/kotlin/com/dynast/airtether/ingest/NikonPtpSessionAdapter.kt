package com.dynast.airtether.ingest

import com.dynast.airtether.core.nikonptp.pacing.FramePacingMode
import com.dynast.airtether.core.nikonptp.protocol.PtpConstants
import com.dynast.airtether.core.nikonptp.protocol.PtpEventPacket
import com.dynast.airtether.core.nikonptp.session.NikonSessionManager
import com.dynast.airtether.core.nikonptp.session.NikonSessionState
import com.dynast.airtether.domain.port.LiveViewFpsOption
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.domain.port.PhotoStorage
import com.dynast.airtether.domain.port.PtpSessionManager
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.viewmodel.IngestionEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * Bridges `:core:nikon-ptp`'s [NikonSessionManager] to the shared [PtpSessionManager] port
 * and pipes newly captured camera objects (`EVT_OBJECT_ADDED` / `EVT_NIKON_OBJECT_ADDED_IN_SDRAM`)
 * into [PhotoStorage] + [IngestionEvent]s.
 */
class NikonPtpSessionAdapter(
    private val sessionManager: NikonSessionManager,
    private val photoStorage: PhotoStorage,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val eventPollingIntervalMs: Long = 350L,
) : PtpSessionManager {

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isLiveViewActive = MutableStateFlow(false)
    override val isLiveViewActive: StateFlow<Boolean> = _isLiveViewActive.asStateFlow()

    private val _liveViewFpsOption = MutableStateFlow(LiveViewFpsOption.AUTO)
    override val liveViewFpsOption: StateFlow<LiveViewFpsOption> = _liveViewFpsOption.asStateFlow()

    private val _measuredLiveViewFps = MutableStateFlow(0f)
    override val measuredLiveViewFps: StateFlow<Float> = _measuredLiveViewFps.asStateFlow()

    private val _ingestionEvents = MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 64)
    val ingestionEvents: SharedFlow<IngestionEvent> = _ingestionEvents.asSharedFlow()

    private val sessionToken: String = Random.nextInt(0x100000, 0xFFFFFF).toString(16)
    private var ingestCounter: Long = 0L

    private var eventJob: Job? = null
    private var eventPollingJob: Job? = null

    init {
        scope.launch {
            sessionManager.sessionState.collect { state ->
                when (state) {
                    is NikonSessionState.Connected -> {
                        _isConnected.value = true
                        _isLiveViewActive.value = state.isLiveViewActive
                        startEventPollingIfNeeded()
                    }

                    NikonSessionState.Disconnected, is NikonSessionState.Error -> {
                        _isConnected.value = false
                        _isLiveViewActive.value = false
                        stopEventPolling()
                    }

                    NikonSessionState.Connecting -> Unit
                }
            }
        }
        scope.launch {
            sessionManager.pacingState.collect { snapshot ->
                _liveViewFpsOption.value = snapshot.pacingMode.toFpsOption()
                _measuredLiveViewFps.value = snapshot.measuredFps
            }
        }
        eventJob = scope.launch {
            sessionManager.cameraEvents.collect { evt ->
                handleCameraEvent(evt)
            }
        }
    }

    private fun startEventPollingIfNeeded() {
        if (eventPollingIntervalMs <= 0L) return
        if (eventPollingJob?.isActive == true) return
        eventPollingJob = scope.launch {
            while (isActive && _isConnected.value) {
                try {
                    sessionManager.pollNikonEvents()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // 일시적 이벤트 폴링 오류 무시 후 다음 주기 재시도
                }
                delay(eventPollingIntervalMs.milliseconds)
            }
        }
    }

    private fun stopEventPolling() {
        eventPollingJob?.cancel()
        eventPollingJob = null
    }

    override suspend fun openSession(): Result<Unit> = runCatching {
        val opened = sessionManager.openSession()
        if (!opened) error("Failed to open Nikon PTP session")
    }

    override suspend fun closeSession() {
        stopEventPolling()
        sessionManager.closeSession()
    }

    override fun observeLiveViewFrames(): Flow<LiveViewFramePacket> {
        return sessionManager.liveViewFrames.map { frame ->
            LiveViewFramePacket(
                jpegBytes = frame.jpegBytes,
                width = frame.header.jpegWidth,
                height = frame.header.jpegHeight,
            )
        }
    }

    override suspend fun startLiveView(): Result<Unit> = runCatching {
        val started = sessionManager.startLiveView()
        if (!started) error("Failed to start Nikon LiveView")
    }

    override suspend fun stopLiveView() {
        sessionManager.stopLiveView()
    }

    override fun setLiveViewFpsOption(option: LiveViewFpsOption) {
        val mode = when (option) {
            LiveViewFpsOption.AUTO -> FramePacingMode.AUTO_SYNC
            LiveViewFpsOption.FPS_24 -> FramePacingMode.MANUAL_24
            LiveViewFpsOption.FPS_25 -> FramePacingMode.MANUAL_25
            LiveViewFpsOption.FPS_29_97 -> FramePacingMode.MANUAL_30P
            LiveViewFpsOption.FPS_30 -> FramePacingMode.MANUAL_30
            LiveViewFpsOption.FPS_59_94 -> FramePacingMode.MANUAL_MAX
            LiveViewFpsOption.FPS_60 -> FramePacingMode.MANUAL_60
        }
        sessionManager.setPacingMode(mode)
        _liveViewFpsOption.value = option
    }

    override suspend fun triggerShutter(): Result<Unit> = runCatching {
        val result = sessionManager.executeWithBusyRetry(PtpConstants.OP_INITIATE_CAPTURE)
        if (!result.isSuccess) {
            error("Shutter trigger failed: 0x${result.response.responseCode.toString(16)}")
        }
        try {
            sessionManager.pollNikonEvents()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 이벤트 폴링 실패가 셔터 트리거 성공 결과를 덮어쓰지 않도록 무시
        }
    }

    suspend fun ingestObjectHandle(objectHandle: UInt) {
        val itemId = "ptp-$sessionToken-${++ingestCounter}-$objectHandle"
        var pendingHandle: String? = null
        try {
            val fileName = fetchObjectFileName(objectHandle)
            val mimeType =
                if (fileName.substringAfterLast('.', "").equals("jpg", ignoreCase = true) ||
                    fileName.substringAfterLast('.', "").equals("jpeg", ignoreCase = true)
                ) "image/jpeg" else "application/octet-stream"

            _ingestionEvents.emit(
                IngestionEvent.TransferStarted(
                    TetherMediaItem(
                        id = itemId,
                        fileName = fileName,
                        fileSize = 0L,
                        transferStatus = TransferStatus.Transferring(0f),
                        localUri = null,
                        exifMetadata = null,
                    )
                )
            )

            val objectResult = sessionManager.executeWithBusyRetry(
                opCode = PtpConstants.OP_GET_OBJECT,
                params = listOf(objectHandle),
            )
            if (!objectResult.isSuccess) {
                error("GetObject failed: 0x${objectResult.response.responseCode.toString(16)}")
            }

            val bytes = objectResult.dataPayload
            pendingHandle = photoStorage.createPendingFile(fileName, mimeType)
            photoStorage.writeChunk(pendingHandle, bytes, 0L)
            val savedPath = photoStorage.commitPendingFile(pendingHandle)
            pendingHandle = null

            _ingestionEvents.emit(
                IngestionEvent.TransferCompleted(
                    itemId = itemId,
                    localUri = savedPath,
                    exifMetadata = null,
                    fileSizeBytes = bytes.size.toLong(),
                )
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            pendingHandle?.let { handle ->
                try {
                    photoStorage.abortPendingFile(handle)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // 중단된 임시 파일 정리 실패 무시
                }
            }
            _ingestionEvents.emit(
                IngestionEvent.TransferFailed(
                    itemId = itemId,
                    reason = t.message ?: "USB PTP object download failed",
                )
            )
        }
    }

    private suspend fun handleCameraEvent(event: PtpEventPacket) {
        when (event.eventCode) {
            PtpConstants.EVT_OBJECT_ADDED,
            PtpConstants.EVT_NIKON_OBJECT_ADDED_IN_SDRAM -> {
                val handle = event.parameter
                if (handle == 0u) return
                ingestObjectHandle(handle)
            }
        }
    }

    private suspend fun fetchObjectFileName(objectHandle: UInt): String {
        val infoResult = sessionManager.executeWithBusyRetry(
            opCode = PtpConstants.OP_GET_OBJECT_INFO,
            params = listOf(objectHandle),
        )
        if (!infoResult.isSuccess || infoResult.dataPayload.size <= 53) {
            return "PTP_${objectHandle}.NEF"
        }
        return parsePtpString(infoResult.dataPayload)
            .takeIf { it.isNotBlank() } ?: "PTP_${objectHandle}.NEF"
    }

    private fun parsePtpString(data: ByteArray, offset: Int = 52): String {
        if (offset >= data.size) return ""
        val charCount = data[offset].toInt() and 0xFF
        if (charCount <= 0) return ""
        val sb = StringBuilder(charCount)
        var pos = offset + 1
        repeat(charCount) {
            if (pos + 1 >= data.size) return sb.toString().trim()
            val lo = data[pos].toInt() and 0xFF
            val hi = data[pos + 1].toInt() and 0xFF
            val code = lo or (hi shl 8)
            pos += 2
            if (code == 0) return sb.toString().trim()
            sb.append(code.toChar())
        }
        return sb.toString().trim()
    }

    private fun FramePacingMode.toFpsOption(): LiveViewFpsOption = when (this) {
        FramePacingMode.AUTO_SYNC -> LiveViewFpsOption.AUTO
        FramePacingMode.MANUAL_24P, FramePacingMode.MANUAL_24 -> LiveViewFpsOption.FPS_24
        FramePacingMode.MANUAL_25 -> LiveViewFpsOption.FPS_25
        FramePacingMode.MANUAL_30P -> LiveViewFpsOption.FPS_29_97
        FramePacingMode.MANUAL_30 -> LiveViewFpsOption.FPS_30
        FramePacingMode.MANUAL_MAX -> LiveViewFpsOption.FPS_59_94
        FramePacingMode.MANUAL_60 -> LiveViewFpsOption.FPS_60
    }
}
