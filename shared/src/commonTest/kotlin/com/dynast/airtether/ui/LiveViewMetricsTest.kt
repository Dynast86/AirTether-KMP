package com.dynast.airtether.ui

import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.ui.components.viewer.LiveViewFpsTracker
import com.dynast.airtether.ui.components.viewer.LiveViewGuideMode
import com.dynast.airtether.ui.components.viewer.toViewerUiState
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

class LiveViewMetricsTest {

    @Test
    fun fpsTrackerComputesRollingFrameRate() {
        val tracker = LiveViewFpsTracker(windowMs = 1_000L)

        // 첫 프레임은 간격 계산 불가 → 0 FPS
        assertEquals(0f, tracker.recordFrame(0L))

        // 30fps 간격 (약 33.33ms, 1000ms 동안 30간격)
        var lastFps = 0f
        for (i in 1..30) {
            lastFps = tracker.recordFrame(i * 33L)
        }
        assertEquals(30, lastFps.roundToInt())
    }

    @Test
    fun fpsTrackerEvictsStaleFramesAndHandlesReset() {
        val tracker = LiveViewFpsTracker(windowMs = 500L)
        tracker.recordFrame(0L)
        tracker.recordFrame(100L)
        // 1000ms 이후 프레임은 500ms 윈도우 밖이므로 이전 프레임 제거
        val afterGap = tracker.recordFrame(1_000L)
        assertEquals(0f, afterGap)

        val steady = tracker.recordFrame(1_100L)
        assertEquals(10, steady.roundToInt())

        tracker.reset()
        assertEquals(0f, tracker.recordFrame(1_200L))
    }

    @Test
    fun guideModeCyclesThroughAllModes() {
        assertEquals(LiveViewGuideMode.RULE_OF_THIRDS, LiveViewGuideMode.NONE.next())
        assertEquals(LiveViewGuideMode.CROSSHAIR, LiveViewGuideMode.RULE_OF_THIRDS.next())
        assertEquals(LiveViewGuideMode.NONE, LiveViewGuideMode.CROSSHAIR.next())
    }

    @Test
    fun toViewerUiStateMapsPtpEndpointAndErrorMessage() {
        val state = TetheringUiState(
            isPtpConnected = true,
            isLiveViewActive = true,
            ptpEndpointLabel = "192.168.0.15:15740",
            ptpErrorMessage = "Connection timed out",
        )

        val viewerState = state.toViewerUiState()
        assertEquals("192.168.0.15:15740", viewerState.ptpEndpointLabel)
        assertEquals("Connection timed out", viewerState.ptpErrorMessage)
    }
}
