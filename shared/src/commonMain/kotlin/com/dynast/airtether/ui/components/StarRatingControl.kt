package com.dynast.airtether.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val MIN_RATING = 0
private const val MIN_STAR = 1
private const val MAX_RATING = 5
private const val DRAG_THRESHOLD_PX = 6f
private const val VERTICAL_STEP_PX = 24f
private const val ZERO_SCRUB_FRACTION = 0.05f
private const val CLEAR_BORDER_ALPHA = 0.45f

private const val SYMBOL_CLEAR = "✕"
private const val SYMBOL_ZERO = "0"
private const val SYMBOL_STAR_FILLED = "★"
private const val SYMBOL_STAR_EMPTY = "☆"

/**
 * 0~5 별점 입력을 지원하는 Material 3 Expressive 인터랙티브 별점 컨트롤.
 *
 * 지원 제스처:
 * - 별(1..5) 탭/클릭 (이미 선택된 별을 다시 탭하면 `toggleIfSame = true`로 0 토글 전달)
 * - 명시적 `0` / `✕` 초기화 배지 탭으로 별점 제거
 * - 가로 드래그 스크럽(0..5) 및 세로 드래그 증감(0..5)
 * - 마우스 휠 / 트랙패드 스크롤(+1 / -1)
 */
@Composable
fun StarRatingControl(
    rating: Int,
    onRatingChange: (rating: Int, toggleIfSame: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    starFontSize: TextUnit = AirTetherTextSize.Star,
    compact: Boolean = false,
    showAlwaysZeroButton: Boolean = !compact,
    unfilledColor: Color? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val clampedRating = rating.coerceIn(MIN_RATING, MAX_RATING)
    val latestRatingState = rememberUpdatedState(clampedRating)
    val latestOnRatingChangeState = rememberUpdatedState(onRatingChange)

    val defaultUnfilledAlpha = if (compact) AirTetherAlpha.UnfilledStar else AirTetherAlpha.SecondaryMuted
    val resolvedUnfilledColor = unfilledColor ?: colorScheme.onSurfaceVariant.copy(alpha = defaultUnfilledAlpha)
    val rowSpacing = if (compact) AirTetherDimens.Space3 else AirTetherDimens.Space4

    Row(
        modifier = modifier.pointerInput(Unit) {
            detectStarScrollGestures(
                currentRating = { latestRatingState.value },
                onRatingStep = { next -> latestOnRatingChangeState.value(next, false) },
            )
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        if (showAlwaysZeroButton || clampedRating > MIN_RATING) {
            StarClearPill(
                hasRating = clampedRating > MIN_RATING,
                compact = compact,
                onClear = { latestOnRatingChangeState.value(MIN_RATING, false) },
            )
        }

        StarSymbolRow(
            rating = clampedRating,
            starFontSize = starFontSize,
            compact = compact,
            unfilledColor = resolvedUnfilledColor,
            onTapStar = { star -> latestOnRatingChangeState.value(star, true) },
            onDragRating = { next -> latestOnRatingChangeState.value(next, false) },
        )
    }
}

/**
 * 별점 초기화(`✕`) 또는 0점 표시(`0`) 알약 버튼.
 */
@Composable
private fun StarClearPill(
    hasRating: Boolean,
    compact: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val containerColor = if (hasRating) semantic.dangerContainer else colorScheme.surfaceContainerHighest
    val borderColor = if (hasRating) semantic.danger.copy(alpha = CLEAR_BORDER_ALPHA) else colorScheme.outlineVariant
    val contentColor = if (hasRating) semantic.onDangerContainer else colorScheme.onSurfaceVariant
    val horizontalPadding = if (compact) AirTetherDimens.Space5 else AirTetherDimens.Space6
    val verticalPadding = if (compact) AirTetherDimens.Space1 else AirTetherDimens.Space2

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(
                width = AirTetherBorder.Hairline,
                color = borderColor,
                shape = CircleShape,
            )
            .clickable(onClick = onClear)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (hasRating) SYMBOL_CLEAR else SYMBOL_ZERO,
            fontSize = if (compact) AirTetherTextSize.Badge else AirTetherTextSize.Caption,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = contentColor,
        )
    }
}

/**
 * 1~5개의 별 아이콘 행과 통합 탭/드래그 제스처 영역.
 */
@Composable
private fun StarSymbolRow(
    rating: Int,
    starFontSize: TextUnit,
    compact: Boolean,
    unfilledColor: Color,
    onTapStar: (Int) -> Unit,
    onDragRating: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = AirTetherThemeTokens.semanticColors
    val latestRatingState = rememberUpdatedState(rating)
    val latestOnTapStarState = rememberUpdatedState(onTapStar)
    val latestOnDragRatingState = rememberUpdatedState(onDragRating)
    var starsRowWidthPx by remember { mutableIntStateOf(0) }
    val itemSpacing = if (compact) AirTetherDimens.Space2 else AirTetherDimens.Space3

    Row(
        modifier = modifier
            .onSizeChanged { starsRowWidthPx = it.width }
            .pointerInput(Unit) {
                detectStarTapAndDragGestures(
                    widthPx = { starsRowWidthPx },
                    currentRating = { latestRatingState.value },
                    onTapStar = { star -> latestOnTapStarState.value(star) },
                    onDragRating = { next -> latestOnDragRatingState.value(next) },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        for (star in MIN_STAR..MAX_RATING) {
            val filled = star <= rating
            Text(
                text = if (filled) SYMBOL_STAR_FILLED else SYMBOL_STAR_EMPTY,
                fontSize = starFontSize,
                color = if (filled) semantic.warning else unfilledColor,
                modifier = Modifier
                    .clip(CircleShape)
                    .padding(horizontal = itemSpacing),
            )
        }
    }
}

// Kotlin 2.5.0 중첩 suspend 람다 ClassNotFoundException 방지를 위해 별도 최상위 suspend 함수로 유지한다.
private suspend fun PointerInputScope.detectStarScrollGestures(
    currentRating: () -> Int,
    onRatingStep: (Int) -> Unit,
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Scroll) {
                handleStarScrollEvent(event, currentRating, onRatingStep)
            }
        }
    }
}

private fun handleStarScrollEvent(
    event: PointerEvent,
    currentRating: () -> Int,
    onRatingStep: (Int) -> Unit,
) {
    val scrollDelta = event.changes.firstOrNull()?.scrollDelta ?: return
    val primaryDelta = if (abs(scrollDelta.y) >= abs(scrollDelta.x)) -scrollDelta.y else scrollDelta.x
    if (primaryDelta == 0f) return

    computeNextScrollRating(currentRating(), primaryDelta)?.let(onRatingStep)
    event.changes.forEach { it.consume() }
}

private fun computeNextScrollRating(current: Int, primaryDelta: Float): Int? {
    val step = if (primaryDelta > 0f) 1 else -1
    val next = (current + step).coerceIn(MIN_RATING, MAX_RATING)
    return next.takeIf { it != current }
}

// Kotlin 2.5.0 중첩 suspend 람다 ClassNotFoundException 방지를 위해 별도 최상위 suspend 함수로 유지한다.
private suspend fun PointerInputScope.detectStarTapAndDragGestures(
    widthPx: () -> Int,
    currentRating: () -> Int,
    onTapStar: (Int) -> Unit,
    onDragRating: (Int) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        trackStarTapOrDrag(
            pointerId = down.id,
            startPos = down.position,
            startRating = currentRating(),
            widthPx = widthPx,
            currentRating = currentRating,
            onTapStar = onTapStar,
            onDragRating = onDragRating,
        )
    }
}

private suspend fun AwaitPointerEventScope.trackStarTapOrDrag(
    pointerId: PointerId,
    startPos: Offset,
    startRating: Int,
    widthPx: () -> Int,
    currentRating: () -> Int,
    onTapStar: (Int) -> Unit,
    onDragRating: (Int) -> Unit,
) {
    var hasDragged = false
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == pointerId } ?: return
        if (!change.pressed) {
            if (!hasDragged) {
                resolveTapRating(startPos.x, widthPx())?.let(onTapStar)
            }
            return
        }

        hasDragged = hasDragged || hasExceededDragThreshold(change.position, startPos)
        if (!hasDragged) continue

        change.consume()
        val nextRating = resolveDragRating(
            position = change.position,
            startPos = startPos,
            startRating = startRating,
            width = widthPx(),
            fallbackRating = currentRating(),
        )
        if (nextRating != currentRating()) {
            onDragRating(nextRating)
        }
    }
}

private fun hasExceededDragThreshold(position: Offset, startPos: Offset): Boolean =
    abs(position.x - startPos.x) > DRAG_THRESHOLD_PX ||
        abs(position.y - startPos.y) > DRAG_THRESHOLD_PX

private fun resolveTapRating(x: Float, width: Int): Int? {
    if (width <= 0) return null
    return ceil((x / width.toFloat()) * MAX_RATING).toInt().coerceIn(MIN_STAR, MAX_RATING)
}

private fun resolveDragRating(
    position: Offset,
    startPos: Offset,
    startRating: Int,
    width: Int,
    fallbackRating: Int,
): Int {
    val totalDx = position.x - startPos.x
    val totalDy = position.y - startPos.y
    if (abs(totalDx) < abs(totalDy)) {
        val steps = (-totalDy / VERTICAL_STEP_PX).roundToInt()
        return (startRating + steps).coerceIn(MIN_RATING, MAX_RATING)
    }
    if (width <= 0) return fallbackRating
    return if (position.x <= width * ZERO_SCRUB_FRACTION) {
        MIN_RATING
    } else {
        ceil((position.x / width.toFloat()) * MAX_RATING).toInt().coerceIn(MIN_STAR, MAX_RATING)
    }
}
