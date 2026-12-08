package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.viewer_flag_pick
import airtether_kmp.shared.generated.resources.viewer_flag_reject
import airtether_kmp.shared.generated.resources.viewer_hint_double_tap
import airtether_kmp.shared.generated.resources.viewer_hint_paused
import airtether_kmp.shared.generated.resources.viewer_rate_label
import airtether_kmp.shared.generated.resources.viewer_zoom_fit_label
import airtether_kmp.shared.generated.resources.viewer_zoom_percent
import airtether_kmp.shared.generated.resources.viewer_zoom_reset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.ui.components.StarRatingControl
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT_SCALE = 100
private val COLOR_LABEL_PALETTE = listOf(
    ColorLabel.RED,
    ColorLabel.YELLOW,
    ColorLabel.GREEN,
    ColorLabel.BLUE,
    ColorLabel.PURPLE,
)

/**
 * 뷰어 상단 HUD 바: 좌측 줌 배율/제스처 힌트, 우측 빠른 Culling(Pick/Reject, 컬러 라벨, 별점).
 */
@Composable
internal fun ViewerTopHudBar(
    item: TetherMediaItem,
    scale: Float,
    isLiveFollowEnabled: Boolean,
    onResetZoom: () -> Unit,
    onUpdateRating: (Int, Boolean) -> Unit,
    onUpdateFlag: (CullingFlag) -> Unit,
    onUpdateColorLabel: (ColorLabel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZoomStatusPill(scale = scale, onResetZoom = onResetZoom)
            LiveFollowHintPill(
                isLiveFollowEnabled = isLiveFollowEnabled,
                fileName = item.fileName,
            )
        }

        Row(
            modifier = Modifier
                .padding(start = AirTetherDimens.Space8)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
        ) {
            CullingFlagToggleGroup(
                currentFlag = item.flag,
                onUpdateFlag = onUpdateFlag,
            )
            ColorLabelSelector(
                selectedLabel = item.colorLabel,
                onUpdateColorLabel = onUpdateColorLabel,
            )
            RatingHudPill(
                rating = item.rating,
                onUpdateRating = onUpdateRating,
            )
        }
    }
}

@Composable
private fun ZoomStatusPill(
    scale: Float,
    onResetZoom: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isZoomed = scale > AirTetherViewerDefaults.ZoomThreshold
    val zoomPercent = (scale * PERCENT_SCALE).roundToInt()
    val zoomText = if (isZoomed) {
        stringResource(Res.string.viewer_zoom_percent, zoomPercent)
    } else {
        stringResource(Res.string.viewer_zoom_fit_label)
    }
    val bgColor = if (isZoomed) {
        colorScheme.primaryContainer
    } else {
        colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent)
    }
    val fgColor = if (isZoomed) colorScheme.onPrimaryContainer else colorScheme.onSurface

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onResetZoom)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space7),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
    ) {
        Text(
            text = zoomText,
            fontSize = AirTetherTextSize.Label,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = fgColor,
        )
        if (isZoomed) {
            Text(
                text = stringResource(Res.string.viewer_zoom_reset),
                fontSize = AirTetherTextSize.Caption,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onPrimaryContainer.copy(alpha = AirTetherAlpha.SecondaryMuted),
            )
        }
    }
}

@Composable
private fun LiveFollowHintPill(
    isLiveFollowEnabled: Boolean,
    fileName: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.HintSurface))
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space7),
    ) {
        Text(
            text = if (isLiveFollowEnabled) {
                stringResource(Res.string.viewer_hint_double_tap)
            } else {
                stringResource(Res.string.viewer_hint_paused, fileName)
            },
            fontSize = AirTetherTextSize.Label,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CullingFlagToggleGroup(
    currentFlag: CullingFlag,
    onUpdateFlag: (CullingFlag) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent))
            .padding(horizontal = AirTetherDimens.Space6, vertical = AirTetherDimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4),
    ) {
        CullingFlagPillButton(
            label = stringResource(Res.string.viewer_flag_pick),
            selected = currentFlag == CullingFlag.PICK,
            activeBg = semantic.successContainer,
            activeFg = semantic.onSuccessContainer,
            onClick = { onUpdateFlag(CullingFlag.PICK) },
        )
        CullingFlagPillButton(
            label = stringResource(Res.string.viewer_flag_reject),
            selected = currentFlag == CullingFlag.REJECT,
            activeBg = semantic.dangerContainer,
            activeFg = semantic.onDangerContainer,
            onClick = { onUpdateFlag(CullingFlag.REJECT) },
        )
    }
}

@Composable
private fun CullingFlagPillButton(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space3),
    ) {
        Text(
            text = label,
            fontSize = AirTetherTextSize.Caption,
            fontWeight = FontWeight.Bold,
            color = if (selected) activeFg else colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColorLabelSelector(
    selectedLabel: ColorLabel,
    onUpdateColorLabel: (ColorLabel) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent))
            .padding(horizontal = AirTetherDimens.Space10, vertical = AirTetherDimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
    ) {
        COLOR_LABEL_PALETTE.forEach { label ->
            ColorLabelDot(
                label = label,
                selected = selectedLabel == label,
                onClick = { onUpdateColorLabel(label) },
            )
        }
    }
}

@Composable
private fun ColorLabelDot(
    label: ColorLabel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val size = if (selected) AirTetherComponentSize.ColorSwatchSelected else AirTetherComponentSize.ColorSwatch
    val alpha = if (selected) 1f else AirTetherAlpha.DisabledDot
    val borderWidth = if (selected) AirTetherBorder.AvatarRing else AirTetherBorder.Hairline
    val borderColor = if (selected) colorScheme.onSurface else colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(label.colorHex).copy(alpha = alpha))
            .border(width = borderWidth, color = borderColor, shape = CircleShape)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun RatingHudPill(
    rating: Int,
    onUpdateRating: (Int, Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.SurfaceTranslucent))
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space5),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
    ) {
        Text(
            text = stringResource(Res.string.viewer_rate_label),
            fontSize = AirTetherTextSize.Caption,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
        )
        StarRatingControl(
            rating = rating,
            onRatingChange = onUpdateRating,
            starFontSize = AirTetherTextSize.Star,
            compact = false,
            showAlwaysZeroButton = true,
        )
    }
}
