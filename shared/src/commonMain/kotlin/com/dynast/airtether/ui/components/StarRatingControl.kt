package com.dynast.airtether.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Material 3 Expressive interactive 0..5 star rating control supporting:
 * - Click/tap on stars 1..5 (tapping the active star toggles to 0)
 * - Explicit `0` / `✕` button to remove the rating
 * - Horizontal drag/scrub across stars (drag left past star 1 to set 0)
 * - Mouse wheel / trackpad scroll to increment (+1) or decrement (-1) between 0 and 5
 */
@Composable
fun StarRatingControl(
    rating: Int,
    onRatingChange: (rating: Int, toggleIfSame: Boolean) -> Unit,
    starFontSize: TextUnit = 16.sp,
    compact: Boolean = false,
    showAlwaysZeroButton: Boolean = !compact,
    unfilledColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val latestRatingState = rememberUpdatedState(rating.coerceIn(0, 5))
    val latestOnRatingChangeState = rememberUpdatedState(onRatingChange)
    var starsRowWidthPx by remember { mutableIntStateOf(0) }
    val resolvedUnfilledColor = unfilledColor ?: colorScheme.onSurfaceVariant.copy(alpha = if (compact) 0.6f else 0.78f)
    val latestRating = latestRatingState.value

    Row(
        modifier = modifier
            .pointerInput(Unit) {
                detectStarScrollGestures(
                    currentRating = { latestRatingState.value },
                    onRatingStep = { next -> latestOnRatingChangeState.value(next, false) },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
    ) {
        // Explicit 0 / Clear rating pill
        if (showAlwaysZeroButton || latestRating > 0) {
            val hasRating = latestRating > 0
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (hasRating) semantic.dangerContainer else colorScheme.surfaceContainerHighest
                    )
                    .border(
                        width = 1.dp,
                        color = if (hasRating) semantic.danger.copy(alpha = 0.45f) else colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { latestOnRatingChangeState.value(0, false) }
                    .padding(horizontal = if (compact) 5.dp else 6.dp, vertical = if (compact) 1.dp else 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasRating) "✕" else "0",
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = if (hasRating) semantic.onDangerContainer else colorScheme.onSurfaceVariant
                )
            }
        }

        // Stars 1..5 with horizontal scrub/drag support
        Row(
            modifier = Modifier
                .onSizeChanged { starsRowWidthPx = it.width }
                .pointerInput(Unit) {
                    detectStarScrubGestures(
                        widthPx = { starsRowWidthPx },
                        currentRating = { latestRatingState.value },
                        onRatingScrub = { next -> latestOnRatingChangeState.value(next, false) },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
        ) {
            for (star in 1..5) {
                val filled = star <= latestRating
                Text(
                    text = if (filled) "★" else "☆",
                    fontSize = starFontSize,
                    color = if (filled) semantic.warning else resolvedUnfilledColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { latestOnRatingChangeState.value(star, true) }
                        .padding(horizontal = if (compact) 2.dp else 3.dp)
                )
            }
        }
    }
}

private suspend fun PointerInputScope.detectStarScrollGestures(
    currentRating: () -> Int,
    onRatingStep: (Int) -> Unit,
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Scroll) {
                val scrollDelta = event.changes.firstOrNull()?.scrollDelta ?: continue
                val primaryDelta = if (abs(scrollDelta.y) >= abs(scrollDelta.x)) {
                    -scrollDelta.y
                } else {
                    scrollDelta.x
                }
                if (primaryDelta != 0f) {
                    val step = if (primaryDelta > 0f) 1 else -1
                    val current = currentRating()
                    val next = (current + step).coerceIn(0, 5)
                    if (next != current) {
                        onRatingStep(next)
                    }
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }
}

private suspend fun PointerInputScope.detectStarScrubGestures(
    widthPx: () -> Int,
    currentRating: () -> Int,
    onRatingScrub: (Int) -> Unit,
) {
    detectHorizontalDragGestures { change, _ ->
        change.consume()
        val width = widthPx()
        if (width <= 0) return@detectHorizontalDragGestures
        val x = change.position.x
        val nextRating = when {
            x <= width * 0.05f -> 0
            else -> ceil((x / width.toFloat()) * 5f).toInt().coerceIn(1, 5)
        }
        if (nextRating != currentRating()) {
            onRatingScrub(nextRating)
        }
    }
}
