package com.dynast.airtether.ui.components.filmstrip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.viewmodel.TetheringIntent

/**
 * 필름스트립 패널([FilmstripPanel]) 렌더링에 필요한 불변 UI 상태 모델.
 */
@Immutable
data class FilmstripUiState(
    val items: List<TetherMediaItem>,
    val selectedItemId: String?,
    val completedCount: Int,
    val transferringCount: Int,
    val minRatingFilter: Int,
    val flagFilter: CullingFlag? = null,
)

/**
 * 필름스트립 패널에서 발생하는 필터 및 아이템 선택·평가 액션 콜백 묶음.
 */
@Immutable
data class FilmstripActions(
    val onSetRatingFilter: (Int) -> Unit = {},
    val onSetFlagFilter: (CullingFlag?) -> Unit = {},
    val onSelectItem: (String) -> Unit = {},
    val onUpdateRating: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    val onRetryTransfer: (String) -> Unit = {},
)

/**
 * 전체 [TetheringUiState]에서 [FilmstripUiState] 슬라이스를 추출한다.
 */
fun TetheringUiState.toFilmstripUiState(): FilmstripUiState = FilmstripUiState(
    items = visibleItems,
    selectedItemId = selectedItem?.id,
    completedCount = completedCount,
    transferringCount = transferringCount,
    minRatingFilter = minRatingFilter,
    flagFilter = flagFilter,
)

/**
 * [onIntent]와 선택 콜백([onAfterSelectItem])을 안정적인 [FilmstripActions]로 기억한다.
 */
@Composable
fun rememberFilmstripActions(
    onIntent: (TetheringIntent) -> Unit,
    onAfterSelectItem: () -> Unit = {},
): FilmstripActions = remember(onIntent, onAfterSelectItem) {
    FilmstripActions(
        onSetRatingFilter = { minRating -> onIntent(TetheringIntent.SetRatingFilter(minRating)) },
        onSetFlagFilter = { flag -> onIntent(TetheringIntent.SetFlagFilter(flag)) },
        onSelectItem = { itemId ->
            onIntent(TetheringIntent.SelectItem(itemId = itemId, isUserGesture = true))
            onAfterSelectItem()
        },
        onUpdateRating = { itemId, rating, toggleIfSame ->
            onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating, toggleIfSame = toggleIfSame))
        },
        onRetryTransfer = { itemId -> onIntent(TetheringIntent.RetryTransfer(itemId = itemId)) },
    )
}
