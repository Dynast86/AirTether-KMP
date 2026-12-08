package com.dynast.airtether.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.ui.components.FilmstripPanel
import com.dynast.airtether.ui.components.MainViewerPanel
import com.dynast.airtether.ui.components.TetheringTopBar
import com.dynast.airtether.ui.theme.StudioBackground
import com.dynast.airtether.ui.theme.StudioBorder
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
    val focusRequester = remember { FocusRequester() }
    var zoomToggleTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .safeDrawingPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val selectedId = uiState.selectedItem?.id
                when (event.key) {
                    Key.Zero, Key.NumPad0 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 0, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.One, Key.NumPad1 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 1, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.Two, Key.NumPad2 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 2, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.Three, Key.NumPad3 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 3, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.Four, Key.NumPad4 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 4, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.Five, Key.NumPad5 -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateRating(selectedId, 5, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.Six -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateColorLabel(selectedId, ColorLabel.RED))
                            true
                        } else false
                    }
                    Key.Seven -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateColorLabel(selectedId, ColorLabel.YELLOW))
                            true
                        } else false
                    }
                    Key.Eight -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateColorLabel(selectedId, ColorLabel.GREEN))
                            true
                        } else false
                    }
                    Key.Nine -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateColorLabel(selectedId, ColorLabel.BLUE))
                            true
                        } else false
                    }
                    Key.P -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateFlag(selectedId, CullingFlag.PICK))
                            true
                        } else false
                    }
                    Key.X -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateFlag(selectedId, CullingFlag.REJECT))
                            true
                        } else false
                    }
                    Key.U -> {
                        if (selectedId != null) {
                            onIntent(TetheringIntent.UpdateFlag(selectedId, CullingFlag.UNFLAGGED, toggleIfSame = false))
                            true
                        } else false
                    }
                    Key.DirectionLeft, Key.DirectionUp -> {
                        onIntent(TetheringIntent.SelectPreviousItem)
                        true
                    }
                    Key.DirectionRight, Key.DirectionDown -> {
                        onIntent(TetheringIntent.SelectNextItem)
                        true
                    }
                    Key.Spacebar -> {
                        zoomToggleTrigger++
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
    ) {
        // Top Bar: FTP IP/Port status badge + guide, Live Follow toggle chip, Session name, Demo menu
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
            onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
            onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
            onSimulateIncomingPhoto = { onIntent(TetheringIntent.SimulateIncomingPhoto) },
            onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
            onToggleServerStatus = { onIntent(TetheringIntent.ToggleServerStatus) },
            onUpdateSessionName = { name -> onIntent(TetheringIntent.UpdateSessionName(name)) },
            onClearMockItems = { onIntent(TetheringIntent.ClearMockItems) },
            onTogglePtpSession = { onIntent(TetheringIntent.TogglePtpSession) },
            onToggleLiveView = { onIntent(TetheringIntent.ToggleLiveView) },
            onTriggerShutter = { onIntent(TetheringIntent.TriggerPtpShutter) },
            onConnectWifiPtp = { host, port -> onIntent(TetheringIntent.ConnectWifiPtp(host, port)) },
            onOpenVirtualCamera = onOpenVirtualCamera
        )

        // 2-Panel Landscape Split Layout (Left 28% Filmstrip : Right 72% Main Viewer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            FilmstripPanel(
                items = uiState.visibleItems,
                selectedItemId = uiState.selectedItem?.id,
                completedCount = uiState.completedCount,
                transferringCount = uiState.transferringCount,
                minRatingFilter = uiState.minRatingFilter,
                flagFilter = uiState.flagFilter,
                onSetRatingFilter = { minRating ->
                    onIntent(TetheringIntent.SetRatingFilter(minRating))
                },
                onSetFlagFilter = { flag ->
                    onIntent(TetheringIntent.SetFlagFilter(flag))
                },
                onSelectItem = { itemId ->
                    onIntent(TetheringIntent.SelectItem(itemId = itemId, isUserGesture = true))
                },
                onUpdateRating = { itemId, rating, toggleIfSame ->
                    onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating, toggleIfSame = toggleIfSame))
                },
                onRetryTransfer = { itemId ->
                    onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                },
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(StudioBorder)
            )

            MainViewerPanel(
                selectedItem = uiState.selectedItem,
                serverStatus = uiState.serverStatus,
                isExifOverlayVisible = uiState.isExifOverlayVisible,
                isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                isLiveViewActive = uiState.isLiveViewActive,
                liveViewFrame = uiState.liveViewFrame,
                zoomToggleTrigger = zoomToggleTrigger,
                onUserGesture = {
                    onIntent(TetheringIntent.PauseLiveFollowOnGesture)
                },
                onUpdateRating = { itemId, rating, toggleIfSame ->
                    onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating, toggleIfSame = toggleIfSame))
                },
                onUpdateFlag = { itemId, flag ->
                    onIntent(TetheringIntent.UpdateFlag(itemId = itemId, flag = flag))
                },
                onUpdateColorLabel = { itemId, label ->
                    onIntent(TetheringIntent.UpdateColorLabel(itemId = itemId, colorLabel = label))
                },
                onRetryTransfer = { itemId ->
                    onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                },
                onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
                modifier = Modifier
                    .weight(0.72f)
                    .fillMaxHeight()
            )
        }
    }
}
