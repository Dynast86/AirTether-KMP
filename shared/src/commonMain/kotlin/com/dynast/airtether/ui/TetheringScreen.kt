package com.dynast.airtether.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.ui.components.FilmstripPanel
import com.dynast.airtether.ui.components.MainViewerPanel
import com.dynast.airtether.ui.components.TetheringTopBar
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.MaterialBreakpoint
import com.dynast.airtether.ui.layout.expressiveSpacingFor
import com.dynast.airtether.viewmodel.TetheringIntent
import com.dynast.airtether.viewmodel.TetheringViewModel

@Composable
fun TetheringScreen(
    viewModel: TetheringViewModel = viewModel { TetheringViewModel() },
    onOpenVirtualCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TetheringScreenContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        onOpenVirtualCamera = onOpenVirtualCamera,
        modifier = modifier
    )
}

@Composable
fun TetheringScreenContent(
    uiState: TetheringUiState,
    onIntent: (TetheringIntent) -> Unit,
    onOpenVirtualCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surfaceContainerLowest)
            .safeDrawingPadding()
    ) {
        val containerWidth = maxWidth
        val breakpoint = MaterialBreakpoint.fromWidth(containerWidth)
        val spacing = expressiveSpacingFor(breakpoint)
        val paneShape = RoundedCornerShape(spacing.paneCornerRadius)
        val density = LocalDensity.current

        // Persistent resizable pane ratio for Expanded / Large / Extra-Large layouts (default 28% Filmstrip : 72% Viewer)
        var filmstripFraction by remember(breakpoint) {
            mutableFloatStateOf(spacing.defaultFilmstripFraction)
        }
        var isDraggingDivider by remember { mutableStateOf(false) }

        CompositionLocalProvider(LocalExpressiveSpacing provides spacing) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Expressive Top App Bar with 8dp-scale outer padding
                TetheringTopBar(
                    sessionName = uiState.sessionName,
                    serverStatus = uiState.serverStatus,
                    isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                    isExifOverlayVisible = uiState.isExifOverlayVisible,
                    totalCount = uiState.items.size,
                    hasMockItems = uiState.hasMockItems,
                    isPtpConnected = uiState.isPtpConnected,
                    isLiveViewActive = uiState.isLiveViewActive,
                    ptpEndpointLabel = uiState.ptpEndpointLabel,
                    ptpErrorMessage = uiState.ptpErrorMessage,
                    themeMode = uiState.themeMode,
                    isDynamicColorEnabled = uiState.isDynamicColorEnabled,
                    onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
                    onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
                    onSimulateIncomingPhoto = { onIntent(TetheringIntent.SimulateIncomingPhoto) },
                    onToggleServerStatus = { onIntent(TetheringIntent.ToggleServerStatus) },
                    onUpdateSessionName = { name -> onIntent(TetheringIntent.UpdateSessionName(name)) },
                    onClearMockItems = { onIntent(TetheringIntent.ClearMockItems) },
                    onTogglePtpSession = { onIntent(TetheringIntent.TogglePtpSession) },
                    onToggleLiveView = { onIntent(TetheringIntent.ToggleLiveView) },
                    onTriggerShutter = { onIntent(TetheringIntent.TriggerPtpShutter) },
                    onConnectWifiPtp = { host, port -> onIntent(TetheringIntent.ConnectWifiPtp(host, port)) },
                    onSetThemeMode = { mode -> onIntent(TetheringIntent.SetThemeMode(mode)) },
                    onToggleDynamicColor = { onIntent(TetheringIntent.ToggleDynamicColor) },
                    onOpenVirtualCamera = onOpenVirtualCamera,
                    modifier = Modifier.padding(
                        start = spacing.windowMargin,
                        end = spacing.windowMargin,
                        top = 12.dp,
                        bottom = 12.dp
                    )
                )

                if (breakpoint.isTwoPane) {
                    // Material 3 Expressive 2-Pane Adaptive Split Layout
                    val availableWidthPx = with(density) {
                        (containerWidth - spacing.windowMargin * 2 - spacing.paneGap).toPx().coerceAtLeast(1f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = spacing.windowMargin,
                                end = spacing.windowMargin,
                                bottom = spacing.windowMargin
                            )
                    ) {
                        FilmstripPanel(
                            items = uiState.visibleItems,
                            selectedItemId = uiState.selectedItem?.id,
                            completedCount = uiState.completedCount,
                            transferringCount = uiState.transferringCount,
                            minRatingFilter = uiState.minRatingFilter,
                            onSetRatingFilter = { minRating ->
                                onIntent(TetheringIntent.SetRatingFilter(minRating))
                            },
                            onSelectItem = { itemId ->
                                onIntent(TetheringIntent.SelectItem(itemId = itemId, isUserGesture = true))
                            },
                            onUpdateRating = { itemId, rating ->
                                onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating))
                            },
                            onRetryTransfer = { itemId ->
                                onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                            },
                            modifier = Modifier
                                .weight(filmstripFraction)
                                .fillMaxHeight()
                                .clip(paneShape)
                        )

                        // Expressive Pane Spacer with interactive Drag Handle on Expanded+ breakpoints
                        if (breakpoint.supportsResizablePanes) {
                            ExpressivePaneDragHandle(
                                width = spacing.paneGap,
                                isDragging = isDraggingDivider,
                                onDragDelta = { deltaPx ->
                                    val deltaFraction = deltaPx / availableWidthPx
                                    filmstripFraction = (filmstripFraction + deltaFraction)
                                        .coerceIn(0.22f, 0.44f)
                                },
                                onDraggingChanged = { dragging -> isDraggingDivider = dragging },
                                onResetSnap = {
                                    filmstripFraction = if (filmstripFraction > 0.34f) {
                                        spacing.defaultFilmstripFraction
                                    } else if (filmstripFraction < 0.25f) {
                                        spacing.defaultFilmstripFraction
                                    } else {
                                        0.36f
                                    }
                                }
                            )
                        } else {
                            Spacer(modifier = Modifier.width(spacing.paneGap))
                        }

                        MainViewerPanel(
                            selectedItem = uiState.selectedItem,
                            isExifOverlayVisible = uiState.isExifOverlayVisible,
                            isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                            isLiveViewActive = uiState.isLiveViewActive,
                            liveViewFrame = uiState.liveViewFrame,
                            onUserGesture = {
                                onIntent(TetheringIntent.PauseLiveFollowOnGesture)
                            },
                            onUpdateRating = { itemId, rating ->
                                onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating))
                            },
                            onRetryTransfer = { itemId ->
                                onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                            },
                            modifier = Modifier
                                .weight(1f - filmstripFraction)
                                .fillMaxHeight()
                                .clip(paneShape)
                        )
                    }
                } else {
                    // Compact (< 600dp) stacked layout: Main Viewer on top, Filmstrip below
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = spacing.windowMargin,
                                end = spacing.windowMargin,
                                bottom = spacing.windowMargin
                            ),
                        verticalArrangement = Arrangement.spacedBy(spacing.paneGap)
                    ) {
                        MainViewerPanel(
                            selectedItem = uiState.selectedItem,
                            isExifOverlayVisible = uiState.isExifOverlayVisible,
                            isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                            isLiveViewActive = uiState.isLiveViewActive,
                            liveViewFrame = uiState.liveViewFrame,
                            onUserGesture = {
                                onIntent(TetheringIntent.PauseLiveFollowOnGesture)
                            },
                            onUpdateRating = { itemId, rating ->
                                onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating))
                            },
                            onRetryTransfer = { itemId ->
                                onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.56f)
                                .clip(paneShape)
                        )

                        FilmstripPanel(
                            items = uiState.visibleItems,
                            selectedItemId = uiState.selectedItem?.id,
                            completedCount = uiState.completedCount,
                            transferringCount = uiState.transferringCount,
                            minRatingFilter = uiState.minRatingFilter,
                            onSetRatingFilter = { minRating ->
                                onIntent(TetheringIntent.SetRatingFilter(minRating))
                            },
                            onSelectItem = { itemId ->
                                onIntent(TetheringIntent.SelectItem(itemId = itemId, isUserGesture = true))
                            },
                            onUpdateRating = { itemId, rating ->
                                onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating))
                            },
                            onRetryTransfer = { itemId ->
                                onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.44f)
                                .clip(paneShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressivePaneDragHandle(
    width: androidx.compose.ui.unit.Dp,
    isDragging: Boolean,
    onDragDelta: (Float) -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    onResetSnap: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val handleWidth by animateDpAsState(if (isDragging) 6.dp else 4.dp)
    val handleHeight by animateDpAsState(if (isDragging) 64.dp else 48.dp)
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
