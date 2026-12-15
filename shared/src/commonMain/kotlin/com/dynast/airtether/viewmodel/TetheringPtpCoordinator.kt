package com.dynast.airtether.viewmodel

import com.dynast.airtether.domain.port.PtpSessionManager
import com.dynast.airtether.model.TetheringUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates PTP session lifecycle, LiveView frame observation, shutter triggers, and Wi-Fi PTP connection.
 */
internal class TetheringPtpCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<TetheringUiState>,
    private val ptpSessionManager: PtpSessionManager?,
    private val ptpIngestionEvents: Flow<IngestionEvent>?,
    private val onConnectWifiPtp: (suspend (host: String, port: Int) -> Result<Unit>)?,
    private val onIngestionEvent: (IngestionEvent) -> Unit,
) {
    fun startObserving() {
        ptpIngestionEvents?.let { events ->
            scope.launch {
                events.collect { event -> onIngestionEvent(event) }
            }
        }
        val ptp = ptpSessionManager ?: return
        scope.launch {
            ptp.isConnected.collect { connected ->
                uiState.update { state ->
                    state.copy(
                        isPtpConnected = connected,
                        liveViewFrame = if (connected) state.liveViewFrame else null,
                    )
                }
            }
        }
        scope.launch {
            ptp.isLiveViewActive.collect { active ->
                uiState.update { state ->
                    state.copy(
                        isLiveViewActive = active,
                        liveViewFrame = if (active) state.liveViewFrame else null,
                    )
                }
            }
        }
        scope.launch {
            ptp.observeLiveViewFrames().collect { frame ->
                uiState.update { state ->
                    if (state.isLiveViewActive) {
                        state.copy(liveViewFrame = frame)
                    } else {
                        state
                    }
                }
            }
        }
        scope.launch {
            ptp.liveViewFpsOption.collect { option ->
                uiState.update { state -> state.copy(liveViewFpsOption = option) }
            }
        }
        scope.launch {
            ptp.measuredLiveViewFps.collect { measured ->
                val rounded = measured.toInt().coerceAtLeast(0)
                uiState.update { state ->
                    if (state.liveViewMeasuredFps == rounded) state else state.copy(liveViewMeasuredFps = rounded)
                }
            }
        }
    }

    fun toggleSession() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (ptp.isConnected.value) {
                ptp.closeSession()
            } else {
                ptp.openSession()
            }
        }
    }

    fun toggleLiveView() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (ptp.isLiveViewActive.value) {
                ptp.stopLiveView()
            } else {
                if (!ptp.isConnected.value && ptp.openSession().isFailure) return@launch
                ptp.startLiveView()
            }
        }
    }

    fun setLiveViewFps(option: com.dynast.airtether.domain.port.LiveViewFpsOption) {
        uiState.update { it.copy(liveViewFpsOption = option) }
        ptpSessionManager?.setLiveViewFpsOption(option)
    }

    fun triggerShutter() {
        val ptp = ptpSessionManager ?: return
        scope.launch {
            if (!ptp.isConnected.value && ptp.openSession().isFailure) return@launch
            ptp.triggerShutter()
        }
    }

    fun connectWifiPtp(host: String, port: Int) {
        val connector = onConnectWifiPtp ?: return
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            uiState.update { it.copy(ptpErrorMessage = null, ptpEndpointLabel = "$trimmed:$port") }
            val result = connector(trimmed, port)
            if (result.isFailure) {
                uiState.update {
                    it.copy(
                        ptpErrorMessage = result.exceptionOrNull()?.message ?: "Wi-Fi PTP connection failed",
                    )
                }
            }
        }
    }
}
