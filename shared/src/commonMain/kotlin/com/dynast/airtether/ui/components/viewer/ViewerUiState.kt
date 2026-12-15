package com.dynast.airtether.ui.components.viewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.dynast.airtether.domain.port.LiveViewFpsOption
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.viewmodel.TetheringIntent

/**
 * 메인 이미지 뷰어 패널([MainViewerPanel]) 렌더링에 필요한 불변 UI 상태 모델.
 */
@Immutable
data class ViewerUiState(
    val selectedItem: TetherMediaItem?,
    val serverStatus: ServerStatus = ServerStatus.Stopped,
    val isExifOverlayVisible: Boolean,
    val isLiveFollowEnabled: Boolean,
    val isPtpConnected: Boolean,
    val isLiveViewActive: Boolean,
    val liveViewFrame: LiveViewFramePacket?,
    val liveViewFpsOption: LiveViewFpsOption = LiveViewFpsOption.AUTO,
    val liveViewMeasuredFps: Int = 0,
    val ptpEndpointLabel: String? = null,
    val ptpErrorMessage: String? = null,
)

/**
 * 메인 뷰어 패널에서 발생하는 제스처, 평가/태깅, 툴바 액션 콜백 묶음.
 */
@Immutable
data class ViewerActions(
    val onUserGesture: () -> Unit = {},
    val onUpdateRating: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    val onUpdateFlag: (String, CullingFlag) -> Unit = { _, _ -> },
    val onUpdateColorLabel: (String, ColorLabel) -> Unit = { _, _ -> },
    val onRetryTransfer: (String) -> Unit = {},
    val onToggleLiveFollow: () -> Unit = {},
    val onToggleExifOverlay: () -> Unit = {},
    val onToggleLiveView: () -> Unit = {},
    val onSelectLiveViewFps: (LiveViewFpsOption) -> Unit = {},
    val onTriggerShutter: () -> Unit = {},
    val onLoadDemoSession: () -> Unit = {},
)

/**
 * 전체 [TetheringUiState]에서 [ViewerUiState] 슬라이스를 추출한다.
 */
fun TetheringUiState.toViewerUiState(): ViewerUiState = ViewerUiState(
    selectedItem = selectedItem,
    serverStatus = serverStatus,
    isExifOverlayVisible = isExifOverlayVisible,
    isLiveFollowEnabled = isLiveFollowEnabled,
    isPtpConnected = isPtpConnected,
    isLiveViewActive = isLiveViewActive,
    liveViewFrame = liveViewFrame,
    liveViewFpsOption = liveViewFpsOption,
    liveViewMeasuredFps = liveViewMeasuredFps,
    ptpEndpointLabel = ptpEndpointLabel,
    ptpErrorMessage = ptpErrorMessage,
)

/**
 * [onIntent] 참조를 기준으로 안정적인 [ViewerActions] 인스턴스를 생성 및 기억한다.
 */
@Composable
fun rememberViewerActions(
    onIntent: (TetheringIntent) -> Unit,
): ViewerActions = remember(onIntent) {
    ViewerActions(
        onUserGesture = { onIntent(TetheringIntent.PauseLiveFollowOnGesture) },
        onUpdateRating = { itemId, rating, toggleIfSame ->
            onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating, toggleIfSame = toggleIfSame))
        },
        onUpdateFlag = { itemId, flag ->
            onIntent(TetheringIntent.UpdateFlag(itemId = itemId, flag = flag))
        },
        onUpdateColorLabel = { itemId, label ->
            onIntent(TetheringIntent.UpdateColorLabel(itemId = itemId, colorLabel = label))
        },
        onRetryTransfer = { itemId -> onIntent(TetheringIntent.RetryTransfer(itemId = itemId)) },
        onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
        onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
        onToggleLiveView = { onIntent(TetheringIntent.ToggleLiveView) },
        onSelectLiveViewFps = { option -> onIntent(TetheringIntent.SetLiveViewFps(option)) },
        onTriggerShutter = { onIntent(TetheringIntent.TriggerPtpShutter) },
        onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
    )
}
