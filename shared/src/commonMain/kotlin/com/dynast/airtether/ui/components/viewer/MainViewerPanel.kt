package com.dynast.airtether.ui.components.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults

/**
 * 우측 메인 인터랙티브 뷰어 패널.
 *
 * 핀치 투 줌·더블탭 1:1 줌·패닝, 라이브뷰 스트림, 상단 Culling HUD,
 * 플로팅 EXIF 오버레이 및 하단 플로팅 액션 툴바를 호스팅한다.
 *
 * @param state 뷰어 렌더링용 불변 UI 상태
 * @param actions 사용자 제스처, 평가/플래그, 라이브뷰/셔터 콜백 묶음
 * @param modifier 외부 레이아웃 수정자
 * @param zoomToggleTrigger 스페이스바 단축키 등 외부 줌 토글 트리거 카운터
 * @param bottomOverlayInset 컴팩트 플로팅 독 등을 피하기 위한 하단 추가 여백
 */
@Composable
fun MainViewerPanel(
    state: ViewerUiState,
    actions: ViewerActions,
    modifier: Modifier = Modifier,
    zoomToggleTrigger: Int = 0,
    bottomOverlayInset: Dp = 0.dp,
    isLiveViewImmersive: Boolean = false,
    onToggleLiveViewImmersive: () -> Unit = {},
) {
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current
    val selectedItem = state.selectedItem

    var scale by remember { mutableFloatStateOf(AirTetherViewerDefaults.ZoomFit) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(selectedItem?.id) {
        scale = AirTetherViewerDefaults.ZoomFit
        offset = Offset.Zero
    }

    LaunchedEffect(zoomToggleTrigger) {
        if (zoomToggleTrigger > 0 && selectedItem != null && !state.isLiveViewActive) {
            actions.onUserGesture()
            if (scale > AirTetherViewerDefaults.ZoomThreshold) {
                scale = AirTetherViewerDefaults.ZoomFit
                offset = Offset.Zero
            } else {
                scale = AirTetherViewerDefaults.ZoomOneToOne
            }
        }
    }

    val toggleZoom = {
        actions.onUserGesture()
        if (scale > AirTetherViewerDefaults.ZoomThreshold) {
            scale = AirTetherViewerDefaults.ZoomFit
            offset = Offset.Zero
        } else {
            scale = AirTetherViewerDefaults.ZoomOneToOne
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(semantic.viewerCanvas)
            .clipToBounds()
    ) {
        if (state.isLiveViewActive) {
            LiveViewViewport(
                frame = state.liveViewFrame,
                isPtpConnected = state.isPtpConnected,
                ptpEndpointLabel = state.ptpEndpointLabel,
                ptpErrorMessage = state.ptpErrorMessage,
                isImmersive = isLiveViewImmersive,
                selectedFpsOption = state.liveViewFpsOption,
                onSelectFps = actions.onSelectLiveViewFps,
                onToggleImmersive = onToggleLiveViewImmersive,
                onTriggerShutter = actions.onTriggerShutter,
                bottomOverlayInset = if (isLiveViewImmersive) 0.dp else bottomOverlayInset,
                modifier = Modifier.fillMaxSize()
            )
        } else if (selectedItem == null) {
            EmptyViewerPlaceholder(
                serverStatus = state.serverStatus,
                onLoadDemoSession = actions.onLoadDemoSession,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedItem.id) {
                        detectTapGestures(onDoubleTap = { toggleZoom() })
                    }
                    .pointerInput(selectedItem.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != AirTetherViewerDefaults.ZoomFit || pan != Offset.Zero) {
                                actions.onUserGesture()
                                val nextScale = (scale * zoom).coerceIn(
                                    AirTetherViewerDefaults.ZoomFit,
                                    AirTetherViewerDefaults.ZoomMax
                                )
                                scale = nextScale
                                offset = if (nextScale > AirTetherViewerDefaults.ZoomFit) {
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(
                                            -AirTetherViewerDefaults.PanMaxX,
                                            AirTetherViewerDefaults.PanMaxX
                                        ),
                                        y = (offset.y + pan.y).coerceIn(
                                            -AirTetherViewerDefaults.PanMaxY,
                                            AirTetherViewerDefaults.PanMaxY
                                        )
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                EmbeddedPreviewFrame(
                    item = selectedItem,
                    scale = scale,
                    offset = offset,
                    onRetry = { actions.onRetryTransfer(selectedItem.id) }
                )
            }

            ViewerTopHudBar(
                item = selectedItem,
                scale = scale,
                isLiveFollowEnabled = state.isLiveFollowEnabled,
                onResetZoom = {
                    scale = AirTetherViewerDefaults.ZoomFit
                    offset = Offset.Zero
                },
                onUpdateRating = { star, toggle -> actions.onUpdateRating(selectedItem.id, star, toggle) },
                onUpdateFlag = { flag -> actions.onUpdateFlag(selectedItem.id, flag) },
                onUpdateColorLabel = { label -> actions.onUpdateColorLabel(selectedItem.id, label) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(spacing.paneInnerPadding)
            )
        }

        AnimatedVisibility(
            visible = !(state.isLiveViewActive && isLiveViewImmersive),
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = spacing.paneInnerPadding,
                    end = spacing.paneInnerPadding,
                    bottom = spacing.paneInnerPadding + bottomOverlayInset
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
            ) {
                if (!state.isLiveViewActive && selectedItem != null) {
                    AnimatedVisibility(
                        visible = state.isExifOverlayVisible,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                    ) {
                        FloatingExifBar(item = selectedItem)
                    }
                }

                ViewerFloatingToolbar(
                    isLiveViewActive = state.isLiveViewActive,
                    isPtpConnected = state.isPtpConnected,
                    isLiveFollowEnabled = state.isLiveFollowEnabled,
                    isExifOverlayVisible = state.isExifOverlayVisible,
                    isZoomed = scale > AirTetherViewerDefaults.ZoomThreshold,
                    canZoom = !state.isLiveViewActive && selectedItem != null,
                    onToggleLiveView = actions.onToggleLiveView,
                    onTriggerShutter = actions.onTriggerShutter,
                    onToggleLiveFollow = actions.onToggleLiveFollow,
                    onToggleExifOverlay = actions.onToggleExifOverlay,
                    onToggleZoom = toggleZoom
                )
            }
        }
    }
}
