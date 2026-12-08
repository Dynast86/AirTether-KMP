package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.exif_aperture
import airtether_kmp.shared.generated.resources.exif_asset
import airtether_kmp.shared.generated.resources.exif_camera
import airtether_kmp.shared.generated.resources.exif_focal
import airtether_kmp.shared.generated.resources.exif_iso
import airtether_kmp.shared.generated.resources.exif_shutter
import airtether_kmp.shared.generated.resources.exif_unknown_body
import airtether_kmp.shared.generated.resources.liveview_badge
import airtether_kmp.shared.generated.resources.liveview_badge_res
import airtether_kmp.shared.generated.resources.liveview_starting
import airtether_kmp.shared.generated.resources.liveview_waiting
import airtether_kmp.shared.generated.resources.toolbar_exif
import airtether_kmp.shared.generated.resources.toolbar_follow_on
import airtether_kmp.shared.generated.resources.toolbar_follow_paused
import airtether_kmp.shared.generated.resources.toolbar_live_view_off
import airtether_kmp.shared.generated.resources.toolbar_live_view_on
import airtether_kmp.shared.generated.resources.toolbar_shutter
import airtether_kmp.shared.generated.resources.toolbar_zoom_1to1
import airtether_kmp.shared.generated.resources.toolbar_zoom_fit
import airtether_kmp.shared.generated.resources.viewer_empty_subtitle
import airtether_kmp.shared.generated.resources.viewer_empty_title
import airtether_kmp.shared.generated.resources.viewer_extracting_preview
import airtether_kmp.shared.generated.resources.viewer_hint_double_tap
import airtether_kmp.shared.generated.resources.viewer_hint_paused
import airtether_kmp.shared.generated.resources.viewer_jpg_decoded
import airtether_kmp.shared.generated.resources.viewer_rate_label
import airtether_kmp.shared.generated.resources.viewer_raw_extracted
import airtether_kmp.shared.generated.resources.viewer_receiving_raw
import airtether_kmp.shared.generated.resources.viewer_retry_ftp
import airtether_kmp.shared.generated.resources.viewer_transfer_interrupted
import airtether_kmp.shared.generated.resources.viewer_zoom_fit_label
import airtether_kmp.shared.generated.resources.viewer_zoom_percent
import airtether_kmp.shared.generated.resources.viewer_zoom_reset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size as CoilSize
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.util.decodeImageBitmap
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun MainViewerPanel(
    selectedItem: TetherMediaItem?,
    serverStatus: ServerStatus = ServerStatus.Stopped,
    isExifOverlayVisible: Boolean,
    isLiveFollowEnabled: Boolean,
    isPtpConnected: Boolean,
    isLiveViewActive: Boolean,
    liveViewFrame: LiveViewFramePacket?,
    zoomToggleTrigger: Int = 0,
    onUserGesture: () -> Unit,
    onUpdateRating: (String, Int, Boolean) -> Unit,
    onUpdateFlag: (String, CullingFlag) -> Unit = { _, _ -> },
    onUpdateColorLabel: (String, ColorLabel) -> Unit = { _, _ -> },
    onRetryTransfer: (String) -> Unit,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onToggleLiveView: () -> Unit,
    onTriggerShutter: () -> Unit,
    onLoadDemoSession: () -> Unit = {},
    bottomOverlayInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Reset zoom/pan when selection changes
    LaunchedEffect(selectedItem?.id) {
        scale = 1f
        offset = Offset.Zero
    }

    // Spacebar keyboard shortcut toggles 1:1 zoom (2.5x <-> 1.0x)
    LaunchedEffect(zoomToggleTrigger) {
        if (zoomToggleTrigger > 0 && selectedItem != null && !isLiveViewActive) {
            onUserGesture()
            if (scale > 1.05f) {
                scale = 1f
                offset = Offset.Zero
            } else {
                scale = 2.5f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(semantic.viewerCanvas)
            .clipToBounds()
    ) {
        if (isLiveViewActive) {
            LiveViewViewport(
                frame = liveViewFrame,
                modifier = Modifier.fillMaxSize()
            )
        } else if (selectedItem == null) {
            EmptyViewerPlaceholder(
                serverStatus = serverStatus,
                onLoadDemoSession = onLoadDemoSession,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Interactive Zoomable & Pannable Image Viewport
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedItem.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                onUserGesture()
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    // 1:1 Pixel Zoom simulation (2.5x)
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(selectedItem.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != 1f || pan != Offset.Zero) {
                                onUserGesture()
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = if (nextScale > 1f) {
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                        y = (offset.y + pan.y).coerceIn(-400f, 400f)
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
                    onRetry = { onRetryTransfer(selectedItem.id) }
                )
            }

            // Top Viewer Overlay Bar: Zoom Indicator + Gesture Hint + Quick Field Culling Controls
            ViewerTopHudBar(
                item = selectedItem,
                scale = scale,
                isLiveFollowEnabled = isLiveFollowEnabled,
                onResetZoom = {
                    scale = 1f
                    offset = Offset.Zero
                },
                onUpdateRating = { star, toggle -> onUpdateRating(selectedItem.id, star, toggle) },
                onUpdateFlag = { flag -> onUpdateFlag(selectedItem.id, flag) },
                onUpdateColorLabel = { label -> onUpdateColorLabel(selectedItem.id, label) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(spacing.paneInnerPadding)
            )
        }

        // Bottom Floating Stack: EXIF Pill + Material 3 Expressive Floating Action Toolbar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = spacing.paneInnerPadding,
                    end = spacing.paneInnerPadding,
                    bottom = spacing.paneInnerPadding + bottomOverlayInset
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isLiveViewActive && selectedItem != null) {
                AnimatedVisibility(
                    visible = isExifOverlayVisible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                ) {
                    FloatingExifBar(item = selectedItem)
                }
            }

            ViewerFloatingToolbar(
                isLiveViewActive = isLiveViewActive,
                isPtpConnected = isPtpConnected,
                isLiveFollowEnabled = isLiveFollowEnabled,
                isExifOverlayVisible = isExifOverlayVisible,
                isZoomed = scale > 1.05f,
                canZoom = !isLiveViewActive && selectedItem != null,
                onToggleLiveView = onToggleLiveView,
                onTriggerShutter = onTriggerShutter,
                onToggleLiveFollow = onToggleLiveFollow,
                onToggleExifOverlay = onToggleExifOverlay,
                onToggleZoom = {
                    onUserGesture()
                    if (scale > 1.05f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                    }
                }
            )
        }
    }
}

/**
 * Material 3 Expressive semi-translucent Floating Action Toolbar anchored near the bottom thumb zone.
 */
@Composable
private fun ViewerFloatingToolbar(
    isLiveViewActive: Boolean,
    isPtpConnected: Boolean,
    isLiveFollowEnabled: Boolean,
    isExifOverlayVisible: Boolean,
    isZoomed: Boolean,
    canZoom: Boolean,
    onToggleLiveView: () -> Unit,
    onTriggerShutter: () -> Unit,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onToggleZoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // LiveView Toggle
            FloatingToolbarPill(
                label = if (isLiveViewActive) {
                    stringResource(Res.string.toolbar_live_view_on)
                } else {
                    stringResource(Res.string.toolbar_live_view_off)
                },
                dotColor = if (isLiveViewActive) semantic.danger else colorScheme.onSurfaceVariant,
                containerColor = if (isLiveViewActive) semantic.dangerContainer else Color.Transparent,
                contentColor = if (isLiveViewActive) semantic.onDangerContainer else colorScheme.onSurface,
                onClick = onToggleLiveView
            )

            // PTP Shutter Trigger (visible when PTP connected or LiveView active)
            if (isPtpConnected || isLiveViewActive) {
                FloatingToolbarPill(
                    label = stringResource(Res.string.toolbar_shutter),
                    dotColor = semantic.warning,
                    containerColor = semantic.warningContainer,
                    contentColor = semantic.onWarningContainer,
                    onClick = onTriggerShutter
                )
            }

            // Live Follow Toggle
            FloatingToolbarPill(
                label = if (isLiveFollowEnabled) {
                    stringResource(Res.string.toolbar_follow_on)
                } else {
                    stringResource(Res.string.toolbar_follow_paused)
                },
                dotColor = if (isLiveFollowEnabled) semantic.success else semantic.warning,
                containerColor = if (isLiveFollowEnabled) semantic.successContainer else semantic.warningContainer,
                contentColor = if (isLiveFollowEnabled) semantic.onSuccessContainer else semantic.onWarningContainer,
                onClick = onToggleLiveFollow
            )

            // EXIF HUD Toggle
            FloatingToolbarPill(
                label = stringResource(Res.string.toolbar_exif),
                dotColor = null,
                containerColor = if (isExifOverlayVisible) colorScheme.primaryContainer else Color.Transparent,
                contentColor = if (isExifOverlayVisible) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                onClick = onToggleExifOverlay
            )

            if (canZoom) {
                Box(
                    modifier = Modifier
                        .height(18.dp)
                        .width(1.dp)
                        .background(colorScheme.outlineVariant)
                )

                FloatingToolbarPill(
                    label = if (isZoomed) {
                        stringResource(Res.string.toolbar_zoom_fit)
                    } else {
                        stringResource(Res.string.toolbar_zoom_1to1)
                    },
                    dotColor = null,
                    containerColor = if (isZoomed) colorScheme.primaryContainer else Color.Transparent,
                    contentColor = if (isZoomed) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    onClick = onToggleZoom
                )
            }
        }
    }
}

@Composable
private fun FloatingToolbarPill(
    label: String,
    dotColor: Color?,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
private fun EmbeddedPreviewFrame(
    item: TetherMediaItem,
    scale: Float,
    offset: Offset,
    onRetry: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val platformContext = LocalPlatformContext.current
    val accentColor = Color(item.previewAccentHex)
    val uri = item.displayUri
    var isLoaded by remember(uri) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 68.dp)
            .aspectRatio(3f / 2f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E131B))
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!isLoaded) {
            // Simulated High-Speed Embedded Preview Canvas (3:2 Full-Frame Sensor Aspect Ratio)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.35f),
                            Color(0xFF111827),
                            Color(0xFF070A0F)
                        ),
                        center = Offset(size.width * 0.52f, size.height * 0.44f),
                        radius = size.minDimension * 0.78f
                    )
                )

                // Rule-of-thirds subtle studio composition lines
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                val gridColor = Color.White.copy(alpha = 0.08f)

                for (i in 1..2) {
                    drawLine(
                        color = gridColor,
                        start = Offset(thirdW * i, 0f),
                        end = Offset(thirdW * i, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, thirdH * i),
                        end = Offset(size.width, thirdH * i),
                        strokeWidth = 1f
                    )
                }

                // Simulated subject geometry & rim lighting
                val center = Offset(size.width * 0.5f, size.height * 0.48f)
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = size.minDimension * 0.26f,
                    center = center
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.65f),
                    radius = size.minDimension * 0.26f,
                    center = center,
                    style = Stroke(width = 2f)
                )

                // AF Focus Point Box (Eye-AF simulation)
                val afBoxSize = Size(44f, 44f)
                val afTopLeft = Offset(center.x - 22f, center.y - 36f)
                drawRect(
                    color = semantic.success.copy(alpha = 0.9f),
                    topLeft = afTopLeft,
                    size = afBoxSize,
                    style = Stroke(width = 2f)
                )
            }
        }

        if (uri != null) {
            val request = remember(uri, platformContext) {
                ImageRequest.Builder(platformContext)
                    .data(uri)
                    .size(CoilSize(2048, 2048))
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = item.fileName,
                contentScale = ContentScale.Fit,
                onSuccess = { isLoaded = true },
                onError = { isLoaded = false },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Center Status / File Overlay inside the frame
        when (val status = item.transferStatus) {
            is TransferStatus.Transferring -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.viewer_receiving_raw, status.progressPercent),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { status.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(220.dp)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceContainerHighest
                        )
                        Text(
                            text = stringResource(Res.string.viewer_extracting_preview),
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            TransferStatus.Completed -> {
                // Corner Watermark showing embedded JPEG pipeline status (always over photo canvas)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.fileName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                    Text(
                        text = if (item.isRaw) {
                            stringResource(Res.string.viewer_raw_extracted)
                        } else {
                            stringResource(Res.string.viewer_jpg_decoded)
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF6EE7B7)
                    )
                }
            }

            is TransferStatus.Failed -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.viewer_transfer_interrupted),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = semantic.danger
                        )
                        Text(
                            text = status.reason,
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(semantic.dangerContainer)
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.viewer_retry_ftp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = semantic.onDangerContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerTopHudBar(
    item: TetherMediaItem,
    scale: Float,
    isLiveFollowEnabled: Boolean,
    onResetZoom: () -> Unit,
    onUpdateRating: (Int, Boolean) -> Unit,
    onUpdateFlag: (CullingFlag) -> Unit,
    onUpdateColorLabel: (ColorLabel) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Zoom Scale Pill + Gesture Hint
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val zoomPercent = (scale * 100).roundToInt()
            val zoomText = if (scale > 1.05f) {
                stringResource(Res.string.viewer_zoom_percent, zoomPercent)
            } else {
                stringResource(Res.string.viewer_zoom_fit_label)
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (scale > 1.05f) {
                            colorScheme.primaryContainer
                        } else {
                            colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                        }
                    )
                    .clickable(onClick = onResetZoom)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = zoomText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = if (scale > 1.05f) colorScheme.onPrimaryContainer else colorScheme.onSurface
                )
                if (scale > 1.05f) {
                    Text(
                        text = stringResource(Res.string.viewer_zoom_reset),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.86f))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (isLiveFollowEnabled) {
                        stringResource(Res.string.viewer_hint_double_tap)
                    } else {
                        stringResource(Res.string.viewer_hint_paused, item.fileName)
                    },
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Right: Quick Field Culling Controls (Pick/Reject + Color Labels + 0..5 Scrollable Stars)
        Row(
            modifier = Modifier
                .padding(start = 8.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Pick / Reject Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isPicked = item.flag == CullingFlag.PICK
                val isRejected = item.flag == CullingFlag.REJECT
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isPicked) semantic.successContainer else Color.Transparent)
                        .clickable { onUpdateFlag(CullingFlag.PICK) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "✓ P",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPicked) semantic.onSuccessContainer else colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isRejected) semantic.dangerContainer else Color.Transparent)
                        .clickable { onUpdateFlag(CullingFlag.REJECT) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "✕ X",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRejected) semantic.onDangerContainer else colorScheme.onSurfaceVariant
                    )
                }
            }

            // Color Label Dots Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ColorLabel.RED,
                    ColorLabel.YELLOW,
                    ColorLabel.GREEN,
                    ColorLabel.BLUE,
                    ColorLabel.PURPLE,
                ).forEach { label ->
                    val selected = item.colorLabel == label
                    Box(
                        modifier = Modifier
                            .size(if (selected) 14.dp else 11.dp)
                            .clip(CircleShape)
                            .background(Color(label.colorHex).copy(alpha = if (selected) 1f else 0.45f))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colorScheme.onSurface else colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { onUpdateColorLabel(label) }
                    )
                }
            }

            // Star Rating Pill (0..5 with clear button, drag scrub, and mouse wheel scroll)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(Res.string.viewer_rate_label),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                )
                StarRatingControl(
                    rating = item.rating,
                    onRatingChange = onUpdateRating,
                    starFontSize = 16.sp,
                    compact = false,
                    showAlwaysZeroButton = true,
                )
            }
        }
    }
}

@Composable
private fun FloatingExifBar(
    item: TetherMediaItem,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val exif: ExifMetadata? = item.exifMetadata

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExifMetricColumn(
                label = stringResource(Res.string.exif_camera),
                value = exif?.cameraModel ?: stringResource(Res.string.exif_unknown_body)
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = stringResource(Res.string.exif_focal),
                value = exif?.focalLength ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = stringResource(Res.string.exif_aperture),
                value = exif?.aperture ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = stringResource(Res.string.exif_shutter),
                value = exif?.shutterSpeed ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = stringResource(Res.string.exif_iso),
                value = exif?.iso?.let { "ISO $it" } ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = stringResource(Res.string.exif_asset),
                value = "${item.formatBadge} (${item.formattedFileSize})",
                valueColor = if (item.isRaw) semantic.warning else colorScheme.primary
            )
        }
    }
}

@Composable
private fun ExifMetricColumn(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = valueColor
        )
    }
}

@Composable
private fun ExifVerticalDivider() {
    Box(
        modifier = Modifier
            .height(24.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun EmptyViewerPlaceholder(
    serverStatus: ServerStatus,
    onLoadDemoSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val endpointText = (serverStatus as? ServerStatus.Running)?.endpointLabel
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
            )
            Text(
                text = stringResource(Res.string.viewer_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            if (endpointText != null) {
                Text(
                    text = endpointText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.primary
                )
            }
            Text(
                text = stringResource(Res.string.viewer_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .border(1.dp, colorScheme.outlineVariant, CircleShape)
                    .clickable(onClick = onLoadDemoSession)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Load Sample Session",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LiveViewViewport(
    frame: LiveViewFramePacket?,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val bitmap = remember(frame?.jpegBytes) {
        frame?.jpegBytes?.let { decodeImageBitmap(it) }
    }

    Box(
        modifier = modifier
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Nikon PTP LiveView",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(semantic.danger)
                )
                Text(
                    text = stringResource(Res.string.liveview_starting),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = stringResource(Res.string.liveview_waiting),
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        // Top-left LiveView HUD Badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(semantic.danger)
            )
            val resLabel = if (frame != null && frame.width > 0 && frame.height > 0) {
                stringResource(Res.string.liveview_badge_res, frame.width, frame.height)
            } else {
                stringResource(Res.string.liveview_badge)
            }
            Text(
                text = resLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurface
            )
        }
    }
}
