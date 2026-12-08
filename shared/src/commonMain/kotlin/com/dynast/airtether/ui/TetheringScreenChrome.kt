package com.dynast.airtether.ui

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.nav_filmstrip_count
import airtether_kmp.shared.generated.resources.nav_live_view
import airtether_kmp.shared.generated.resources.nav_viewer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.viewmodel.TetheringIntent
import org.jetbrains.compose.resources.stringResource

internal enum class CompactPane {
    VIEWER,
    FILMSTRIP
}

/**
 * 데스크톱/하드웨어 키보드 단축키(0~5 별점, 6~9 컬러 라벨, P/X/U 플래그, 방향키, Space 줌, E/F 토글)를 처리한다.
 */
internal fun handleTetheringKeyEvent(
    event: KeyEvent,
    selectedItemId: String?,
    onIntent: (TetheringIntent) -> Unit,
    onToggleZoom: () -> Unit,
): Boolean {
    return event.type == KeyEventType.KeyDown && when (event.key) {
        Key.Zero, Key.NumPad0 -> dispatchRating(selectedItemId, 0, onIntent)
        Key.One, Key.NumPad1 -> dispatchRating(selectedItemId, 1, onIntent)
        Key.Two, Key.NumPad2 -> dispatchRating(selectedItemId, 2, onIntent)
        Key.Three, Key.NumPad3 -> dispatchRating(selectedItemId, 3, onIntent)
        Key.Four, Key.NumPad4 -> dispatchRating(selectedItemId, 4, onIntent)
        Key.Five, Key.NumPad5 -> dispatchRating(selectedItemId, 5, onIntent)
        Key.Six -> dispatchColorLabel(selectedItemId, ColorLabel.RED, onIntent)
        Key.Seven -> dispatchColorLabel(selectedItemId, ColorLabel.YELLOW, onIntent)
        Key.Eight -> dispatchColorLabel(selectedItemId, ColorLabel.GREEN, onIntent)
        Key.Nine -> dispatchColorLabel(selectedItemId, ColorLabel.BLUE, onIntent)
        Key.P -> dispatchFlag(selectedItemId, CullingFlag.PICK, toggleIfSame = true, onIntent)
        Key.X -> dispatchFlag(selectedItemId, CullingFlag.REJECT, toggleIfSame = true, onIntent)
        Key.U -> dispatchFlag(selectedItemId, CullingFlag.UNFLAGGED, toggleIfSame = false, onIntent)
        Key.DirectionLeft, Key.DirectionUp -> {
            onIntent(TetheringIntent.SelectPreviousItem)
            true
        }
        Key.DirectionRight, Key.DirectionDown -> {
            onIntent(TetheringIntent.SelectNextItem)
            true
        }
        Key.Spacebar -> {
            onToggleZoom()
            true
        }
        Key.E -> {
            onIntent(TetheringIntent.ToggleExifOverlay)
            true
        }
        Key.F -> {
            onIntent(TetheringIntent.ToggleLiveFollow)
            true
        }
        else -> false
    }
}

private fun dispatchRating(
    selectedId: String?,
    rating: Int,
    onIntent: (TetheringIntent) -> Unit,
): Boolean {
    if (selectedId == null) return false
    onIntent(TetheringIntent.UpdateRating(selectedId, rating, toggleIfSame = false))
    return true
}

private fun dispatchColorLabel(
    selectedId: String?,
    label: ColorLabel,
    onIntent: (TetheringIntent) -> Unit,
): Boolean {
    if (selectedId == null) return false
    onIntent(TetheringIntent.UpdateColorLabel(selectedId, label))
    return true
}

private fun dispatchFlag(
    selectedId: String?,
    flag: CullingFlag,
    toggleIfSame: Boolean,
    onIntent: (TetheringIntent) -> Unit,
): Boolean {
    if (selectedId == null) return false
    onIntent(TetheringIntent.UpdateFlag(selectedId, flag, toggleIfSame = toggleIfSame))
    return true
}

/**
 * Compact(< 600dp) 화면 하단 플로팅 캡슐 내비게이션 독(뷰어 / 필름스트립 / 라이브뷰 전환).
 */
@Composable
internal fun CompactFloatingNavBar(
    activePane: CompactPane,
    isLiveViewActive: Boolean,
    itemCount: Int,
    onSelectViewer: () -> Unit,
    onSelectFilmstrip: () -> Unit,
    onToggleLiveView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = AirTetherAlpha.NavDockSurface),
        border = BorderStroke(AirTetherBorder.Hairline, colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.PreviewStroke)),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AirTetherDimens.Space6, vertical = AirTetherDimens.Space5),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
        ) {
            val isViewerSelected = activePane == CompactPane.VIEWER && !isLiveViewActive
            val isFilmstripSelected = activePane == CompactPane.FILMSTRIP

            CompactNavPill(
                label = stringResource(Res.string.nav_viewer),
                selected = isViewerSelected,
                activeContainer = colorScheme.primaryContainer,
                activeContent = colorScheme.onPrimaryContainer,
                onClick = onSelectViewer
            )

            CompactNavPill(
                label = stringResource(Res.string.nav_filmstrip_count, itemCount),
                selected = isFilmstripSelected,
                activeContainer = colorScheme.primaryContainer,
                activeContent = colorScheme.onPrimaryContainer,
                onClick = onSelectFilmstrip
            )

            CompactNavPill(
                label = stringResource(Res.string.nav_live_view),
                selected = isLiveViewActive,
                activeContainer = semantic.dangerContainer,
                activeContent = semantic.onDangerContainer,
                dotColor = if (isLiveViewActive) semantic.danger else null,
                onClick = onToggleLiveView
            )
        }
    }
}

@Composable
private fun CompactNavPill(
    label: String,
    selected: Boolean,
    activeContainer: Color,
    activeContent: Color,
    dotColor: Color? = null,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(if (selected) activeContainer else Color.Transparent)
    val textColor by animateColorAsState(if (selected) activeContent else colorScheme.onSurfaceVariant)

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space16, vertical = AirTetherDimens.Space9),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(AirTetherComponentSize.StatusDotSm)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            fontSize = AirTetherTextSize.Body,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

/**
 * Expanded 이상 화면에서 좌우 패널 비율을 조절하는 인터랙티브 드래그 핸들.
 */
@Composable
internal fun ExpressivePaneDragHandle(
    width: Dp,
    isDragging: Boolean,
    onDragDelta: (Float) -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    onResetSnap: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val handleWidth by animateDpAsState(
        if (isDragging) AirTetherComponentSize.DragHandleWidthActive else AirTetherComponentSize.DragHandleWidth
    )
    val handleHeight by animateDpAsState(
        if (isDragging) AirTetherComponentSize.DragHandleHeightActive else AirTetherComponentSize.DragHandleHeight
    )
    val handleColor by animateColorAsState(
        if (isDragging) colorScheme.primary else colorScheme.outlineVariant
    )

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(width)
            .clickable(onClick = onResetSnap)
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState(onDelta = onDragDelta),
                onDragStarted = { onDraggingChanged(true) },
                onDragStopped = { onDraggingChanged(false) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(handleWidth)
                .height(handleHeight)
                .clip(CircleShape)
                .background(handleColor)
        )
    }
}
