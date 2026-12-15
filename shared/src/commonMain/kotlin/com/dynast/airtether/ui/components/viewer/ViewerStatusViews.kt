package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_load_sample_session
import airtether_kmp.shared.generated.resources.cd_nikon_live_view
import airtether_kmp.shared.generated.resources.liveview_badge
import airtether_kmp.shared.generated.resources.liveview_badge_res
import airtether_kmp.shared.generated.resources.liveview_starting
import airtether_kmp.shared.generated.resources.liveview_waiting
import airtether_kmp.shared.generated.resources.viewer_empty_subtitle
import airtether_kmp.shared.generated.resources.viewer_empty_title
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.domain.port.LiveViewFpsOption
import com.dynast.airtether.domain.port.LiveViewFramePacket
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.util.decodeImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * 수신된 사진이 없을 때 표시하는 FTP 대기 안내 및 샘플 세션 진입 플레이스홀더.
 */
@Composable
internal fun EmptyViewerPlaceholder(
    serverStatus: ServerStatus,
    onLoadDemoSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val endpointText = (serverStatus as? ServerStatus.Running)?.endpointLabel
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
        ) {
            Box(
                modifier = Modifier
                    .size(AirTetherComponentSize.EmptyDot)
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
                    fontSize = AirTetherTextSize.Title,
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
                    .padding(top = AirTetherDimens.Space6)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .border(AirTetherBorder.Hairline, colorScheme.outlineVariant, CircleShape)
                    .clickable(onClick = onLoadDemoSession)
                    .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space7)
            ) {
                Text(
                    text = stringResource(Res.string.action_load_sample_session),
                    fontSize = AirTetherTextSize.Label,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Nikon PTP LiveView JPEG 스트림을 실시간으로 렌더링하는 뷰포트.
 */
@Composable
internal fun LiveViewViewport(
    frame: LiveViewFramePacket?,
    selectedFpsOption: LiveViewFpsOption = LiveViewFpsOption.AUTO,
    measuredFps: Int = 0,
    onSelectFps: (LiveViewFpsOption) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    var fpsMenuExpanded by remember { mutableStateOf(false) }
    val bitmap = remember(frame?.jpegBytes) {
        frame?.jpegBytes?.let { decodeImageBitmap(it) }
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(Res.string.cd_nikon_live_view),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
            ) {
                Box(
                    modifier = Modifier
                        .size(AirTetherComponentSize.EmptyDot)
                        .clip(CircleShape)
                        .background(semantic.danger)
                )
                Text(
                    text = stringResource(Res.string.liveview_starting),
                    fontSize = AirTetherTextSize.Headline,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = stringResource(Res.string.liveview_waiting),
                    fontSize = AirTetherTextSize.Body,
                    color = Color.White.copy(alpha = AirTetherAlpha.SecondaryMuted)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(AirTetherDimens.Space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8),
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent))
                    .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space6),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
            ) {
                Box(
                    modifier = Modifier
                        .size(AirTetherComponentSize.StatusDotMd)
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
                    fontSize = AirTetherTextSize.Label,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurface
                )
                if (measuredFps > 0) {
                    Text(
                        text = "$measuredFps FPS",
                        fontSize = AirTetherTextSize.Label,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.primary,
                    )
                }
            }

            Box {
                val targetLabel = if (selectedFpsOption == LiveViewFpsOption.AUTO) {
                    "FPS: Auto ▾"
                } else {
                    "${selectedFpsOption.label} FPS ▾"
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent))
                        .border(AirTetherBorder.Hairline, colorScheme.outlineVariant, CircleShape)
                        .clickable { fpsMenuExpanded = true }
                        .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space6),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = targetLabel,
                        fontSize = AirTetherTextSize.Label,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface,
                    )
                }

                DropdownMenu(
                    expanded = fpsMenuExpanded,
                    onDismissRequest = { fpsMenuExpanded = false },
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
                                fpsMenuExpanded = false
                                onSelectFps(option)
                            },
                        )
                    }
                }
            }
        }
    }
}
