package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.cd_liveview_shutter
import airtether_kmp.shared.generated.resources.cd_nikon_live_view
import airtether_kmp.shared.generated.resources.liveview_badge
import airtether_kmp.shared.generated.resources.liveview_badge_res
import airtether_kmp.shared.generated.resources.liveview_fps
import airtether_kmp.shared.generated.resources.liveview_fullscreen_enter
import airtether_kmp.shared.generated.resources.liveview_fullscreen_exit
import airtether_kmp.shared.generated.resources.liveview_guide_crosshair
import airtether_kmp.shared.generated.resources.liveview_guide_off
import airtether_kmp.shared.generated.resources.liveview_guide_thirds
import airtether_kmp.shared.generated.resources.liveview_starting
import airtether_kmp.shared.generated.resources.liveview_waiting
import airtether_kmp.shared.generated.resources.liveview_zoom_badge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dynast.airtether.domain.port.LiveViewFpsOption
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import com.dynast.airtether.ui.util.decodeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.TimeSource

private const val SHUTTER_FLASH_DURATION_MS = 120L

/**
 * Nikon PTP LiveView JPEG 스트림을 백그라운드 스레드에서 디코딩하여 실시간 렌더링하는 뷰포트.
 *
 * - 백그라운드(`Dispatchers.Default`) JPEG 디코딩으로 UI 스레드 프레임 드롭 방지
 * - 핀치 줌 / 더블탭 포커스 확인(2.5x) / 패닝 지원
 * - 단일 탭으로 몰입형 전체화면(Immersive) 전환
 * - 실시간 FPS·해상도·연결 상태 HUD 및 PTP 오류 배너 표시
 * - 3×3 삼분할 / 중앙 십자선 구도 가이드 오버레이
 * - 한 손 촬영용 플로팅 원형 셔터 버튼 및 셔터 플래시 피드백
 */
@Composable
internal fun LiveViewViewport(
    frame: LiveViewFramePacket?,
    isPtpConnected: Boolean,
    ptpEndpointLabel: String?,
    ptpErrorMessage: String?,
    isImmersive: Boolean,
    selectedFpsOption: LiveViewFpsOption = LiveViewFpsOption.AUTO,
    onSelectFps: (LiveViewFpsOption) -> Unit = {},
    onToggleImmersive: () -> Unit,
    onTriggerShutter: () -> Unit,
    bottomOverlayInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val semantic = AirTetherThemeTokens.semanticColors

    var decodedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var currentFps by remember { mutableFloatStateOf(0f) }
    var guideMode by remember { mutableStateOf(LiveViewGuideMode.NONE) }
    var scale by remember { mutableFloatStateOf(AirTetherViewerDefaults.ZoomFit) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var shutterFlashTick by remember { mutableIntStateOf(0) }
    var isShutterFlashing by remember { mutableStateOf(false) }

    val fpsTracker = remember { LiveViewFpsTracker() }
    val sessionClock = remember { TimeSource.Monotonic.markNow() }

    LaunchedEffect(frame) {
        if (frame == null) {
            fpsTracker.reset()
            currentFps = 0f
            return@LaunchedEffect
        }
        val elapsedMs = sessionClock.elapsedNow().inWholeMilliseconds
        currentFps = fpsTracker.recordFrame(elapsedMs)
        val bitmap = withContext(Dispatchers.Default) {
            decodeImageBitmap(frame.jpegBytes)
        }
        if (bitmap != null) {
            decodedBitmap = bitmap
        }
    }

    LaunchedEffect(shutterFlashTick) {
        if (shutterFlashTick > 0) {
            isShutterFlashing = true
            delay(SHUTTER_FLASH_DURATION_MS)
            isShutterFlashing = false
        }
    }

    val flashAlpha by animateFloatAsState(
        targetValue = if (isShutterFlashing) 0.55f else 0f,
        animationSpec = tween(durationMillis = SHUTTER_FLASH_DURATION_MS.toInt()),
        label = "liveview_shutter_flash",
    )

    val toggleFocusZoom: () -> Unit = {
        if (scale > AirTetherViewerDefaults.ZoomThreshold) {
            scale = AirTetherViewerDefaults.ZoomFit
            offset = Offset.Zero
        } else {
            scale = AirTetherViewerDefaults.ZoomOneToOne
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clipToBounds()
            .pointerInput(Unit) {
                detectLiveViewTapGestures(
                    onTap = { onToggleImmersive() },
                    onDoubleTap = { toggleFocusZoom() },
                )
            }
            .pointerInput(Unit) {
                detectLiveViewTransformGestures { pan, zoom ->
                    if (zoom != AirTetherViewerDefaults.ZoomFit || pan != Offset.Zero) {
                        val nextScale = (scale * zoom).coerceIn(
                            AirTetherViewerDefaults.ZoomFit,
                            AirTetherViewerDefaults.ZoomMax,
                        )
                        scale = nextScale
                        offset = if (nextScale > AirTetherViewerDefaults.ZoomFit) {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(
                                    -AirTetherViewerDefaults.PanMaxX,
                                    AirTetherViewerDefaults.PanMaxX,
                                ),
                                y = (offset.y + pan.y).coerceIn(
                                    -AirTetherViewerDefaults.PanMaxY,
                                    AirTetherViewerDefaults.PanMaxY,
                                ),
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val activeBitmap = decodedBitmap
        if (activeBitmap != null) {
            Image(
                bitmap = activeBitmap,
                contentDescription = stringResource(Res.string.cd_nikon_live_view),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8),
                modifier = Modifier.padding(horizontal = AirTetherDimens.Space24),
            ) {
                Box(
                    modifier = Modifier
                        .size(AirTetherComponentSize.EmptyDot)
                        .clip(CircleShape)
                        .background(semantic.danger),
                )
                Text(
                    text = stringResource(Res.string.liveview_starting),
                    fontSize = AirTetherTextSize.Headline,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
                Text(
                    text = stringResource(Res.string.liveview_waiting),
                    fontSize = AirTetherTextSize.Body,
                    color = Color.White.copy(alpha = AirTetherAlpha.SecondaryMuted),
                )
            }
        }

        if (guideMode != LiveViewGuideMode.NONE) {
            LiveViewGuideOverlay(
                mode = guideMode,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha)),
            )
        }

        // 상단 좌측 텔레메트리 HUD (해상도 + FPS + 엔드포인트 + 줌 배율)
        AnimatedVisibility(
            visible = !isImmersive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(AirTetherDimens.Space14),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
                ) {
                    LiveViewTelemetryPill(
                        frame = frame,
                        fps = currentFps,
                        ptpEndpointLabel = ptpEndpointLabel,
                    )
                    LiveViewFpsSelectorChip(
                        selectedFpsOption = selectedFpsOption,
                        onSelectFps = onSelectFps,
                    )
                }

                if (scale > AirTetherViewerDefaults.ZoomThreshold) {
                    LiveViewHudChip(
                        label = stringResource(
                            Res.string.liveview_zoom_badge,
                            (scale * 100f).roundToInt(),
                        ),
                        isActive = true,
                        onClick = {
                            scale = AirTetherViewerDefaults.ZoomFit
                            offset = Offset.Zero
                        },
                    )
                }

                if (!ptpErrorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(AirTetherRadius.Small),
                        color = semantic.dangerContainer.copy(alpha = AirTetherAlpha.OverlayHigh),
                        border = BorderStroke(
                            AirTetherBorder.Hairline,
                            semantic.danger.copy(alpha = AirTetherAlpha.Border),
                        ),
                    ) {
                        Text(
                            text = ptpErrorMessage,
                            fontSize = AirTetherTextSize.Caption,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.onDangerContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = AirTetherDimens.Space10,
                                vertical = AirTetherDimens.Space6,
                            ),
                        )
                    }
                }
            }
        }

        // 상단 우측 컨트롤 (구도 가이드 전환 + 전체화면 토글)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(AirTetherDimens.Space14),
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isImmersive) {
                val guideLabel = when (guideMode) {
                    LiveViewGuideMode.NONE -> stringResource(Res.string.liveview_guide_off)
                    LiveViewGuideMode.RULE_OF_THIRDS -> stringResource(Res.string.liveview_guide_thirds)
                    LiveViewGuideMode.CROSSHAIR -> stringResource(Res.string.liveview_guide_crosshair)
                }
                LiveViewHudChip(
                    label = guideLabel,
                    isActive = guideMode != LiveViewGuideMode.NONE,
                    onClick = { guideMode = guideMode.next() },
                )
            }

            LiveViewHudChip(
                label = if (isImmersive) {
                    stringResource(Res.string.liveview_fullscreen_exit)
                } else {
                    stringResource(Res.string.liveview_fullscreen_enter)
                },
                isActive = isImmersive,
                onClick = onToggleImmersive,
            )
        }

        // 한 손 촬영용 플로팅 원형 셔터 버튼
        if (isPtpConnected || activeBitmap != null) {
            LiveViewShutterButton(
                onClick = {
                    shutterFlashTick++
                    onTriggerShutter()
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = AirTetherDimens.Space18,
                        bottom = AirTetherDimens.Space24 + bottomOverlayInset +
                            if (isImmersive) 0.dp else 56.dp,
                    ),
            )
        }
    }
}

@Composable
private fun LiveViewTelemetryPill(
    frame: LiveViewFramePacket?,
    fps: Float,
    ptpEndpointLabel: String?,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    val resLabel = if (frame != null && frame.width > 0 && frame.height > 0) {
        stringResource(Res.string.liveview_badge_res, frame.width, frame.height)
    } else {
        stringResource(Res.string.liveview_badge)
    }
    val roundedFps = fps.roundToInt()

    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent),
        border = BorderStroke(
            AirTetherBorder.Hairline,
            colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Border),
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = AirTetherDimens.Space12,
                vertical = AirTetherDimens.Space6,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8),
        ) {
            Box(
                modifier = Modifier
                    .size(AirTetherComponentSize.StatusDotMd)
                    .clip(CircleShape)
                    .background(semantic.danger),
            )
            Text(
                text = resLabel,
                fontSize = AirTetherTextSize.Label,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurface,
            )
            if (roundedFps > 0) {
                Text(
                    text = stringResource(Res.string.liveview_fps, roundedFps),
                    fontSize = AirTetherTextSize.Caption,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = semantic.success,
                )
            }
            if (!ptpEndpointLabel.isNullOrBlank()) {
                Text(
                    text = ptpEndpointLabel,
                    fontSize = AirTetherTextSize.Caption,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LiveViewFpsSelectorChip(
    selectedFpsOption: LiveViewFpsOption,
    onSelectFps: (LiveViewFpsOption) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val label = if (selectedFpsOption == LiveViewFpsOption.AUTO) {
        "FPS: Auto ▾"
    } else {
        "${selectedFpsOption.label} FPS ▾"
    }

    Box {
        LiveViewHudChip(
            label = label,
            isActive = selectedFpsOption != LiveViewFpsOption.AUTO,
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            LiveViewFpsOption.entries.forEach { option ->
                val isSelected = option == selectedFpsOption
                val itemText = if (option == LiveViewFpsOption.AUTO) {
                    "Auto (Sync)"
                } else {
                    "${option.label} FPS"
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isSelected) "✓ $itemText" else itemText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectFps(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun LiveViewHudChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isActive) {
        colorScheme.primaryContainer.copy(alpha = AirTetherAlpha.OverlayHigh)
    } else {
        colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent)
    }
    val contentColor = if (isActive) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurface
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            AirTetherBorder.Hairline,
            colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Border),
        ),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = AirTetherTextSize.Caption,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = contentColor,
            modifier = Modifier.padding(
                horizontal = AirTetherDimens.Space10,
                vertical = AirTetherDimens.Space6,
            ),
        )
    }
}

@Composable
private fun LiveViewGuideOverlay(
    mode: LiveViewGuideMode,
    modifier: Modifier = Modifier,
) {
    val guideColor = Color.White.copy(alpha = AirTetherAlpha.GuideLine)
    Canvas(modifier = modifier) {
        val strokePx = 1.dp.toPx()
        when (mode) {
            LiveViewGuideMode.NONE -> Unit
            LiveViewGuideMode.RULE_OF_THIRDS -> {
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokePx)
                drawLine(guideColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokePx)
                drawLine(guideColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokePx)
                drawLine(guideColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokePx)
            }

            LiveViewGuideMode.CROSSHAIR -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = 24.dp.toPx()
                val gap = 6.dp.toPx()
                val ringRadius = 14.dp.toPx()
                drawLine(guideColor, Offset(cx - arm, cy), Offset(cx - gap, cy), strokePx * 1.5f)
                drawLine(guideColor, Offset(cx + gap, cy), Offset(cx + arm, cy), strokePx * 1.5f)
                drawLine(guideColor, Offset(cx, cy - arm), Offset(cx, cy - gap), strokePx * 1.5f)
                drawLine(guideColor, Offset(cx, cy + gap), Offset(cx, cy + arm), strokePx * 1.5f)
                drawCircle(
                    color = guideColor,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx),
                )
            }
        }
    }
}

@Composable
private fun LiveViewShutterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shutterDescription = stringResource(Res.string.cd_liveview_shutter)
    Box(
        modifier = modifier
            .size(AirTetherComponentSize.ShutterButtonOuter)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = AirTetherAlpha.OverlayScrim))
            .border(
                width = AirTetherBorder.AvatarRing,
                color = Color.White.copy(alpha = AirTetherAlpha.OverlayHigh),
                shape = CircleShape,
            )
            .semantics {
                contentDescription = shutterDescription
                role = Role.Button
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(AirTetherComponentSize.ShutterButtonInner)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = AirTetherAlpha.OverlayHigh)),
        )
    }
}

/**
 * Kotlin 2.5.0 컴포저블 내부 중첩 suspend 람다 이슈 회피를 위해 최상위 함수로 분리된 탭 제스처 핸들러.
 */
private suspend fun PointerInputScope.detectLiveViewTapGestures(
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
) {
    detectTapGestures(
        onTap = { onTap() },
        onDoubleTap = { onDoubleTap() },
    )
}

/**
 * Kotlin 2.5.0 컴포저블 내부 중첩 suspend 람다 이슈 회피를 위해 최상위 함수로 분리된 핀치/패닝 제스처 핸들러.
 */
private suspend fun PointerInputScope.detectLiveViewTransformGestures(
    onTransform: (pan: Offset, zoom: Float) -> Unit,
) {
    detectTransformGestures { _, pan, zoom, _ ->
        onTransform(pan, zoom)
    }
}
