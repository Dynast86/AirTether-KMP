package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.viewer_extracting_preview
import airtether_kmp.shared.generated.resources.viewer_jpg_decoded
import airtether_kmp.shared.generated.resources.viewer_raw_extracted
import airtether_kmp.shared.generated.resources.viewer_receiving_raw
import airtether_kmp.shared.generated.resources.viewer_retry_ftp
import airtether_kmp.shared.generated.resources.viewer_transfer_interrupted
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import org.jetbrains.compose.resources.stringResource
import coil3.size.Size as CoilSize

private const val GRID_DIVISIONS = 3f
private const val AF_BOX_SIZE = 44f
private const val AF_BOX_HALF = 22f
private const val AF_BOX_Y_OFFSET = 36f
private const val CENTER_X_FACTOR = 0.52f
private const val CENTER_Y_FACTOR = 0.44f
private const val RADIAL_FACTOR = 0.78f
private const val SUBJECT_CENTER_Y_FACTOR = 0.48f
private const val SUBJECT_RADIUS_FACTOR = 0.26f

/**
 * 3:2 풀프레임 비율의 인터랙티브 줌/패닝 프리뷰 프레임.
 *
 * 이미지 로딩 전 스튜디오 캔버스 백드롭을 표시하고, Coil 3로 풀사이즈 내장 JPEG를 렌더링하며,
 * 전송 상태(수신 중/완료 워터마크/실패 재시도)를 오버레이한다.
 */
@Composable
internal fun EmbeddedPreviewFrame(
    item: TetherMediaItem,
    scale: Float,
    offset: Offset,
    onRetry: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val platformContext = LocalPlatformContext.current
    val accentColor = Color(item.previewAccentHex)
    val uri = item.displayUri
    var isLoaded by remember(uri) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .padding(
                horizontal = AirTetherDimens.Space24,
                vertical = AirTetherDimens.ViewerFrameVerticalPadding
            )
            .aspectRatio(AirTetherViewerDefaults.PreviewAspectRatio)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
            .clip(RoundedCornerShape(AirTetherRadius.Medium))
            .background(AirTetherViewerDefaults.PreviewFrameBg)
            .border(
                AirTetherBorder.Hairline,
                colorScheme.outlineVariant,
                RoundedCornerShape(AirTetherRadius.Medium)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isLoaded) {
            PreviewCanvasBackdrop(accentColor = accentColor)
        }

        if (uri != null) {
            val request = remember(uri, platformContext) {
                ImageRequest.Builder(platformContext)
                    .data(uri)
                    .size(CoilSize(AirTetherViewerDefaults.PreviewCoilSize, AirTetherViewerDefaults.PreviewCoilSize))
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

        TransferStatusOverlay(
            item = item,
            onRetry = onRetry,
        )
    }
}

@Composable
private fun PreviewCanvasBackdrop(accentColor: Color) {
    val semantic = AirTetherThemeTokens.semanticColors
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = AirTetherAlpha.PreviewGradient),
                    AirTetherViewerDefaults.PreviewRadialMid,
                    AirTetherViewerDefaults.PreviewRadialEdge
                ),
                center = Offset(size.width * CENTER_X_FACTOR, size.height * CENTER_Y_FACTOR),
                radius = size.minDimension * RADIAL_FACTOR
            )
        )

        val thirdW = size.width / GRID_DIVISIONS
        val thirdH = size.height / GRID_DIVISIONS
        val gridColor = Color.White.copy(alpha = AirTetherAlpha.GridLine)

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

        val center = Offset(size.width * 0.5f, size.height * SUBJECT_CENTER_Y_FACTOR)
        drawCircle(
            color = accentColor.copy(alpha = AirTetherAlpha.PreviewAccentSoft),
            radius = size.minDimension * SUBJECT_RADIUS_FACTOR,
            center = center
        )
        drawCircle(
            color = accentColor.copy(alpha = AirTetherAlpha.PreviewStroke),
            radius = size.minDimension * SUBJECT_RADIUS_FACTOR,
            center = center,
            style = Stroke(width = 2f)
        )

        drawRect(
            color = semantic.success.copy(alpha = AirTetherAlpha.SurfaceTranslucent),
            topLeft = Offset(center.x - AF_BOX_HALF, center.y - AF_BOX_Y_OFFSET),
            size = Size(AF_BOX_SIZE, AF_BOX_SIZE),
            style = Stroke(width = 2f)
        )
    }
}

@Composable
private fun BoxScope.TransferStatusOverlay(
    item: TetherMediaItem,
    onRetry: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    when (val status = item.transferStatus) {
        is TransferStatus.Transferring -> {
            Surface(
                shape = RoundedCornerShape(AirTetherRadius.LargeCard),
                color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.NavDockSurface),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = AirTetherDimens.Space24,
                        vertical = AirTetherDimens.Space18
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
                ) {
                    Text(
                        text = stringResource(Res.string.viewer_receiving_raw, status.progressPercent),
                        fontSize = AirTetherTextSize.Body,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { status.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(AirTetherComponentSize.ViewerProgressWidth)
                            .height(AirTetherComponentSize.LinearProgressLg)
                            .clip(CircleShape),
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceContainerHighest
                    )
                    Text(
                        text = stringResource(Res.string.viewer_extracting_preview),
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        TransferStatus.Completed -> {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(AirTetherDimens.Space14)
                    .clip(RoundedCornerShape(AirTetherRadius.Thumb))
                    .background(Color.Black.copy(alpha = AirTetherAlpha.OverlayScrim))
                    .padding(horizontal = AirTetherDimens.Space10, vertical = AirTetherDimens.Space6),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2)
            ) {
                Text(
                    text = item.fileName,
                    fontSize = AirTetherTextSize.Headline,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White.copy(alpha = AirTetherAlpha.OverlayHigh)
                )
                Text(
                    text = stringResource(
                        if (item.isRaw) Res.string.viewer_raw_extracted else Res.string.viewer_jpg_decoded
                    ),
                    fontSize = AirTetherTextSize.Caption,
                    color = AirTetherViewerDefaults.RawExtractedHint
                )
            }
        }

        is TransferStatus.Failed -> {
            Surface(
                shape = RoundedCornerShape(AirTetherRadius.LargeCard),
                color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.OverlayHigh),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = AirTetherDimens.Space24,
                        vertical = AirTetherDimens.Space18
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
                ) {
                    Text(
                        text = stringResource(Res.string.viewer_transfer_interrupted),
                        fontSize = AirTetherTextSize.Body,
                        fontWeight = FontWeight.Bold,
                        color = semantic.danger
                    )
                    Text(
                        text = status.reason,
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(semantic.dangerContainer)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = AirTetherDimens.Space16, vertical = AirTetherDimens.Space8)
                    ) {
                        Text(
                            text = stringResource(Res.string.viewer_retry_ftp),
                            fontSize = AirTetherTextSize.Label,
                            fontWeight = FontWeight.Bold,
                            color = semantic.onDangerContainer
                        )
                    }
                }
            }
        }
    }
}
