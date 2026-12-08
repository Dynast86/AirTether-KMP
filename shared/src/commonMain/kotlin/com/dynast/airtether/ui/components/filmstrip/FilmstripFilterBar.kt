package com.dynast.airtether.ui.components.filmstrip

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.filter_all
import airtether_kmp.shared.generated.resources.filter_flag_pick
import airtether_kmp.shared.generated.resources.filter_flag_reject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

private val RATING_OPTIONS = listOf(0, 1, 2, 3, 4, 5)
private const val MAX_STAR_RATING = 5

/**
 * 필름스트립 상단의 별점(0~5) 및 Culling 플래그(ALL/PICK/REJECT) 필터 바.
 */
@Composable
internal fun RatingFilterBar(
    minRatingFilter: Int,
    flagFilter: CullingFlag?,
    onSelectFilter: (Int) -> Unit,
    onSelectFlagFilter: (CullingFlag?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val allLabel = stringResource(Res.string.filter_all)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh)
                .padding(AirTetherDimens.Space4),
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RATING_OPTIONS.forEach { rating ->
                val isSelected = minRatingFilter == rating
                val bgColor = when {
                    isSelected && rating == 0 -> colorScheme.primaryContainer
                    isSelected -> semantic.warningContainer
                    else -> Color.Transparent
                }
                val textColor = when {
                    isSelected && rating == 0 -> colorScheme.onPrimaryContainer
                    isSelected -> semantic.onWarningContainer
                    else -> colorScheme.onSurfaceVariant
                }
                val label = when (rating) {
                    0 -> allLabel
                    MAX_STAR_RATING -> "★$MAX_STAR_RATING"
                    else -> "★$rating+"
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable {
                            val next = if (isSelected && rating != 0) 0 else rating
                            onSelectFilter(next)
                        }
                        .padding(vertical = AirTetherDimens.Space6),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = AirTetherTextSize.Caption,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh)
                .padding(AirTetherDimens.Space3),
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlagFilterPill(
                label = allLabel,
                selected = flagFilter == null,
                selectedBg = colorScheme.primaryContainer,
                selectedText = colorScheme.onPrimaryContainer,
                onClick = { onSelectFlagFilter(null) },
                modifier = Modifier.weight(1f)
            )
            FlagFilterPill(
                label = stringResource(Res.string.filter_flag_pick),
                selected = flagFilter == CullingFlag.PICK,
                selectedBg = semantic.successContainer,
                selectedText = semantic.onSuccessContainer,
                onClick = { onSelectFlagFilter(CullingFlag.PICK) },
                modifier = Modifier.weight(1f)
            )
            FlagFilterPill(
                label = stringResource(Res.string.filter_flag_reject),
                selected = flagFilter == CullingFlag.REJECT,
                selectedBg = semantic.dangerContainer,
                selectedText = semantic.onDangerContainer,
                onClick = { onSelectFlagFilter(CullingFlag.REJECT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FlagFilterPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = AirTetherDimens.Space4),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = AirTetherTextSize.Badge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) selectedText else colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
