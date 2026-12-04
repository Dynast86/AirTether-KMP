package com.dynast.airtether.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.util.decodeImageBitmap
import com.dynast.airtether.ui.util.loadImageBitmapFromUri
import kotlin.math.roundToInt

@Composable
fun MainViewerPanel(
    selectedItem: TetherMediaItem?,
    isExifOverlayVisible: Boolean,
    isLiveFollowEnabled: Boolean,
    isLiveViewActive: Boolean,
    liveViewFrame: LiveViewFramePacket?,
    onUserGesture: () -> Unit,
    onUpdateRating: (String, Int) -> Unit,
    onRetryTransfer: (String) -> Unit,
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
            EmptyViewerPlaceholder(modifier = Modifier.fillMaxSize())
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

            // Top Viewer Overlay Bar: Pipeline Info + Zoom Indicator + Field Culling Rating
            ViewerTopHudBar(
                item = selectedItem,
                scale = scale,
                isLiveFollowEnabled = isLiveFollowEnabled,
                onResetZoom = {
                    scale = 1f
                    offset = Offset.Zero
                },
                onUpdateRating = { star -> onUpdateRating(selectedItem.id, star) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(spacing.paneInnerPadding)
            )

            // Bottom Floating EXIF Info Bar
            AnimatedVisibility(
                visible = isExifOverlayVisible,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = spacing.paneInnerPadding,
                        start = spacing.paneInnerPadding,
                        end = spacing.paneInnerPadding
                    )
            ) {
                FloatingExifBar(item = selectedItem)
            }
        }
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
    val accentColor = Color(item.previewAccentHex)
    val decodedBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.displayUri) {
        val uri = item.displayUri
        value = if (uri != null) loadImageBitmapFromUri(uri) else null
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 32.dp, vertical = 64.dp)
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
        val bitmap = decodedBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = item.fileName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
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
                            text = "RECEIVING RAW STREAM • ${status.progressPercent}%",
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
                            text = "Extracting embedded JPEG preview from TIFF byte offset...",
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
                            "Embedded Full-Size Preview JPEG • Extracted in 18ms (Zero Bayer Demosaic)"
                        } else {
                            "Direct Full-Resolution JPEG • Decoded in 12ms"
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
                            text = "TRANSFER INTERRUPTED",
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
                                text = "Retry FTP Ingestion",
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
    onUpdateRating: (Int) -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val zoomPercent = (scale * 100).roundToInt()
            val zoomText = if (scale > 1.05f) "ZOOM ${zoomPercent}% (1:1)" else "FIT (100%)"

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (scale > 1.05f) {
                            colorScheme.primaryContainer
                        } else {
                            colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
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
                        text = "• RESET",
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
                        "Double-tap for 1:1 zoom (auto-pauses Live Follow)"
                    } else {
                        "Live Follow Paused • Inspecting ${item.fileName}"
                    },
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Right: Quick Field Culling Star Rating Pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "RATE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
            for (star in 1..5) {
                val filled = star <= item.rating
                Text(
                    text = if (filled) "★" else "☆",
                    fontSize = 16.sp,
                    color = if (filled) semantic.warning else colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onUpdateRating(star) }
                        .padding(horizontal = 3.dp)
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
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        tonalElevation = 3.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ExifMetricColumn(
                label = "CAMERA",
                value = exif?.cameraModel ?: "Unknown Body"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = "FOCAL",
                value = exif?.focalLength ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = "APERTURE",
                value = exif?.aperture ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = "SHUTTER",
                value = exif?.shutterSpeed ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = "ISO",
                value = exif?.iso?.let { "ISO $it" } ?: "--"
            )

            ExifVerticalDivider()

            ExifMetricColumn(
                label = "ASSET",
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
            .height(26.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun EmptyViewerPlaceholder(
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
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
                text = "Waiting for incoming camera transfer on FTP Port 2121...",
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            Text(
                text = "Release the camera shutter or click '+ Simulate FTP' in the top bar.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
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
                    text = "Starting Nikon PTP LiveView stream...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "Waiting for GetLiveViewImage (0x9203) JPEG frames.",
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
                .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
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
                "LIVE VIEW • ${frame.width}×${frame.height}"
            } else {
                "LIVE VIEW"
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
