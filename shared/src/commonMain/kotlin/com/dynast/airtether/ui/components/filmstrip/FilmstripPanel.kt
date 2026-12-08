package com.dynast.airtether.ui.components.filmstrip

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_show_all
import airtether_kmp.shared.generated.resources.filmstrip_empty_filtered
import airtether_kmp.shared.generated.resources.filmstrip_empty_picked
import airtether_kmp.shared.generated.resources.filmstrip_empty_queue
import airtether_kmp.shared.generated.resources.filmstrip_empty_rejected
import airtether_kmp.shared.generated.resources.filmstrip_header
import airtether_kmp.shared.generated.resources.filmstrip_ingesting_count
import airtether_kmp.shared.generated.resources.filmstrip_ready_count
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.expressiveSegmentedItemShape
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

/**
 * 좌측 필름스트립 패널.
 *
 * 수신 중/완료 카운터 헤더, 별점/플래그 필터 바, 그리고 세그먼트형 썸네일 리스트를 표시한다.
 *
 * @param state 필름스트립 표시용 불변 UI 상태
 * @param actions 필터 변경 및 아이템 선택·평가·재시도 콜백 묶음
 * @param modifier 외부 레이아웃 수정자
 * @param bottomContentPadding 컴팩트 플로팅 독 등을 고려한 리스트 하단 추가 여백
 */
@Composable
fun FilmstripPanel(
    state: FilmstripUiState,
    actions: FilmstripActions,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val colorScheme = MaterialTheme.colorScheme
    val spacing = LocalExpressiveSpacing.current

    Surface(
        color = colorScheme.surfaceContainer,
        modifier = modifier.fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            FilmstripHeader(
                completedCount = state.completedCount,
                transferringCount = state.transferringCount,
                horizontalPadding = spacing.paneInnerPadding,
            )

            RatingFilterBar(
                minRatingFilter = state.minRatingFilter,
                flagFilter = state.flagFilter,
                onSelectFilter = actions.onSetRatingFilter,
                onSelectFlagFilter = actions.onSetFlagFilter,
                modifier = Modifier.padding(horizontal = spacing.paneInnerPadding)
            )

            Spacer(modifier = Modifier.height(AirTetherDimens.Space10))

            if (state.items.isEmpty()) {
                FilmstripEmptyState(
                    minRatingFilter = state.minRatingFilter,
                    flagFilter = state.flagFilter,
                    onResetFilters = {
                        actions.onSetRatingFilter(0)
                        if (state.flagFilter != null) actions.onSetFlagFilter(null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(spacing.paneInnerPadding)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = spacing.paneInnerPadding,
                        end = spacing.paneInnerPadding,
                        bottom = spacing.paneInnerPadding + bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.listItemGap)
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isSelected = item.id == state.selectedItemId
                        val itemShape = expressiveSegmentedItemShape(
                            index = index,
                            totalCount = state.items.size,
                            isSelected = isSelected
                        )
                        FilmstripItemCard(
                            item = item,
                            isSelected = isSelected,
                            isLatest = index == 0,
                            shape = itemShape,
                            onClick = { actions.onSelectItem(item.id) },
                            onRatingChange = { star, toggle -> actions.onUpdateRating(item.id, star, toggle) },
                            onRetry = { actions.onRetryTransfer(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilmstripHeader(
    completedCount: Int,
    transferringCount: Int,
    horizontalPadding: Dp,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = AirTetherDimens.Space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(Res.string.filmstrip_header),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = AirTetherTextSize.LetterSpacingHeader
            ),
            color = colorScheme.onSurface
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (transferringCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space3)
                ) {
                    Text(
                        text = stringResource(Res.string.filmstrip_ingesting_count, transferringCount),
                        fontSize = AirTetherTextSize.Caption,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(semantic.successContainer)
                    .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space3)
            ) {
                Text(
                    text = stringResource(Res.string.filmstrip_ready_count, completedCount),
                    fontSize = AirTetherTextSize.Caption,
                    fontWeight = FontWeight.Bold,
                    color = semantic.onSuccessContainer
                )
            }
        }
    }
}

@Composable
private fun FilmstripEmptyState(
    minRatingFilter: Int,
    flagFilter: CullingFlag?,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasActiveFilter = minRatingFilter > 0 || flagFilter != null

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
        ) {
            Text(
                text = when {
                    minRatingFilter > 0 -> stringResource(Res.string.filmstrip_empty_filtered, minRatingFilter)
                    flagFilter == CullingFlag.PICK -> stringResource(Res.string.filmstrip_empty_picked)
                    flagFilter == CullingFlag.REJECT -> stringResource(Res.string.filmstrip_empty_rejected)
                    else -> stringResource(Res.string.filmstrip_empty_queue)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            if (hasActiveFilter) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer)
                        .clickable(onClick = onResetFilters)
                        .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space7)
                ) {
                    Text(
                        text = stringResource(Res.string.action_show_all),
                        fontSize = AirTetherTextSize.Label,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}
