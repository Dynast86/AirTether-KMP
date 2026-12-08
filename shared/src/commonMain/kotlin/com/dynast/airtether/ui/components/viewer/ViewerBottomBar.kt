package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.exif_aperture
import airtether_kmp.shared.generated.resources.exif_asset
import airtether_kmp.shared.generated.resources.exif_camera
import airtether_kmp.shared.generated.resources.exif_focal
import airtether_kmp.shared.generated.resources.exif_iso
import airtether_kmp.shared.generated.resources.exif_iso_value
import airtether_kmp.shared.generated.resources.exif_shutter
import airtether_kmp.shared.generated.resources.exif_unknown_body
import airtether_kmp.shared.generated.resources.toolbar_exif
import airtether_kmp.shared.generated.resources.toolbar_follow_on
import airtether_kmp.shared.generated.resources.toolbar_follow_paused
import airtether_kmp.shared.generated.resources.toolbar_live_view_off
import airtether_kmp.shared.generated.resources.toolbar_live_view_on
import airtether_kmp.shared.generated.resources.toolbar_shutter
import airtether_kmp.shared.generated.resources.toolbar_zoom_1to1
import airtether_kmp.shared.generated.resources.toolbar_zoom_fit
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

private const val EMPTY_EXIF_VALUE = "--"

private data class ToolbarPillStyle(
    val label: String,
    val dotColor: Color?,
    val containerColor: Color,
    val contentColor: Color,
)

/**
 * 뷰어 하단 플로팅 EXIF 노출 정보 바.
 */
@Composable
internal fun FloatingExifBar(
    item: TetherMediaItem,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val exif: ExifMetadata? = item.exifMetadata

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.ExifSurface),
        border = BorderStroke(AirTetherBorder.Hairline, colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Border)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = AirTetherDimens.Space18, vertical = AirTetherDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space14),
        ) {
            ExifMetricColumn(
                label = stringResource(Res.string.exif_camera),
                value = exif?.cameraModel ?: stringResource(Res.string.exif_unknown_body),
            )
            ExifVerticalDivider()
            ExifMetricColumn(
                label = stringResource(Res.string.exif_focal),
                value = exif?.focalLength ?: EMPTY_EXIF_VALUE,
            )
            ExifVerticalDivider()
            ExifMetricColumn(
                label = stringResource(Res.string.exif_aperture),
                value = exif?.aperture ?: EMPTY_EXIF_VALUE,
            )
            ExifVerticalDivider()
            ExifMetricColumn(
                label = stringResource(Res.string.exif_shutter),
                value = exif?.shutterSpeed ?: EMPTY_EXIF_VALUE,
            )
            ExifVerticalDivider()
            ExifMetricColumn(
                label = stringResource(Res.string.exif_iso),
                value = exif?.iso?.let { stringResource(Res.string.exif_iso_value, it) } ?: EMPTY_EXIF_VALUE,
            )
            ExifVerticalDivider()
            ExifMetricColumn(
                label = stringResource(Res.string.exif_asset),
                value = "${item.formatBadge} (${item.formattedFileSize})",
                valueColor = if (item.isRaw) semantic.warning else colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ExifMetricColumn(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2),
    ) {
        Text(
            text = label,
            fontSize = AirTetherTextSize.Badge,
            fontWeight = FontWeight.Bold,
            letterSpacing = AirTetherTextSize.LetterSpacingLabel,
            color = colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontSize = AirTetherTextSize.Body,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = valueColor,
        )
    }
}

@Composable
private fun ExifVerticalDivider() {
    Box(
        modifier = Modifier
            .height(AirTetherComponentSize.ExifDividerHeight)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * 뷰어 하단 썸 존(thumb zone)에 고정되는 반투명 플로팅 액션 툴바.
 */
@Composable
internal fun ViewerFloatingToolbar(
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
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent),
        border = BorderStroke(AirTetherBorder.Hairline, colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Border)),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space6),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
        ) {
            FloatingToolbarPill(
                style = resolveLiveViewStyle(isLiveViewActive),
                onClick = onToggleLiveView,
            )

            if (isPtpConnected || isLiveViewActive) {
                FloatingToolbarPill(
                    style = resolveShutterStyle(),
                    onClick = onTriggerShutter,
                )
            }

            FloatingToolbarPill(
                style = resolveFollowStyle(isLiveFollowEnabled),
                onClick = onToggleLiveFollow,
            )

            FloatingToolbarPill(
                style = resolveExifStyle(isExifOverlayVisible),
                onClick = onToggleExifOverlay,
            )

            if (canZoom) {
                ToolbarVerticalDivider()
                FloatingToolbarPill(
                    style = resolveZoomStyle(isZoomed),
                    onClick = onToggleZoom,
                )
            }
        }
    }
}

@Composable
private fun resolveLiveViewStyle(isLiveViewActive: Boolean): ToolbarPillStyle {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    return if (isLiveViewActive) {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_live_view_on),
            dotColor = semantic.danger,
            containerColor = semantic.dangerContainer,
            contentColor = semantic.onDangerContainer,
        )
    } else {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_live_view_off),
            dotColor = colorScheme.onSurfaceVariant,
            containerColor = Color.Transparent,
            contentColor = colorScheme.onSurface,
        )
    }
}

@Composable
private fun resolveShutterStyle(): ToolbarPillStyle {
    val semantic = AirTetherThemeTokens.semanticColors
    return ToolbarPillStyle(
        label = stringResource(Res.string.toolbar_shutter),
        dotColor = semantic.warning,
        containerColor = semantic.warningContainer,
        contentColor = semantic.onWarningContainer,
    )
}

@Composable
private fun resolveFollowStyle(isLiveFollowEnabled: Boolean): ToolbarPillStyle {
    val semantic = AirTetherThemeTokens.semanticColors
    return if (isLiveFollowEnabled) {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_follow_on),
            dotColor = semantic.success,
            containerColor = semantic.successContainer,
            contentColor = semantic.onSuccessContainer,
        )
    } else {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_follow_paused),
            dotColor = semantic.warning,
            containerColor = semantic.warningContainer,
            contentColor = semantic.onWarningContainer,
        )
    }
}

@Composable
private fun resolveExifStyle(isExifOverlayVisible: Boolean): ToolbarPillStyle {
    val colorScheme = MaterialTheme.colorScheme
    return if (isExifOverlayVisible) {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_exif),
            dotColor = null,
            containerColor = colorScheme.primaryContainer,
            contentColor = colorScheme.onPrimaryContainer,
        )
    } else {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_exif),
            dotColor = null,
            containerColor = Color.Transparent,
            contentColor = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun resolveZoomStyle(isZoomed: Boolean): ToolbarPillStyle {
    val colorScheme = MaterialTheme.colorScheme
    return if (isZoomed) {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_zoom_fit),
            dotColor = null,
            containerColor = colorScheme.primaryContainer,
            contentColor = colorScheme.onPrimaryContainer,
        )
    } else {
        ToolbarPillStyle(
            label = stringResource(Res.string.toolbar_zoom_1to1),
            dotColor = null,
            containerColor = Color.Transparent,
            contentColor = colorScheme.onSurface,
        )
    }
}

@Composable
private fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .height(AirTetherDimens.Space18)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun FloatingToolbarPill(
    style: ToolbarPillStyle,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(style.containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space7),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
    ) {
        style.dotColor?.let { color ->
            Box(
                modifier = Modifier
                    .size(AirTetherComponentSize.StatusDotSm)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = style.label,
            fontSize = AirTetherTextSize.Label,
            fontWeight = FontWeight.Bold,
            color = style.contentColor,
        )
    }
}
