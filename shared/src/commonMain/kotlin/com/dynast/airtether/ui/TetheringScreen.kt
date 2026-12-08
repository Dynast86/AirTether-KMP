package com.dynast.airtether.ui

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.nav_filmstrip_count
import airtether_kmp.shared.generated.resources.nav_live_view
import airtether_kmp.shared.generated.resources.nav_viewer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.ui.components.FilmstripPanel
import com.dynast.airtether.ui.components.MainViewerPanel
import com.dynast.airtether.ui.components.TetheringTopBar
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.MaterialBreakpoint
import com.dynast.airtether.ui.layout.expressiveSpacingFor
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.viewmodel.TetheringIntent
import com.dynast.airtether.viewmodel.TetheringViewModel

private enum class CompactPane {
    VIEWER,
    FILMSTRIP
}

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
    val focusRequester = remember { FocusRequester() }
    var zoomToggleTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surfaceContainerLowest)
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

        // Compact (< 600dp) active full-screen pane controlled by the floating capsule dock
        var compactPane by remember { mutableStateOf(CompactPane.VIEWER) }

        CompositionLocalProvider(LocalExpressiveSpacing provides spacing) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Streamlined Expressive Top Bar: AirTether | (scrollable pills) | (Config)
                TetheringTopBar(
                    sessionName = uiState.sessionName,
                    serverStatus = uiState.serverStatus,
                    totalCount = uiState.items.size,
                    hasMockItems = uiState.hasMockItems,
                    isPtpConnected = uiState.isPtpConnected,
                    isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                    isExifOverlayVisible = uiState.isExifOverlayVisible,
                    ptpEndpointLabel = uiState.ptpEndpointLabel,
                    ptpErrorMessage = uiState.ptpErrorMessage,
                    themeMode = uiState.themeMode,
                    isDynamicColorEnabled = uiState.isDynamicColorEnabled,
                    appLanguage = uiState.appLanguage,
                    userProfile = uiState.userProfile,
                    googleAuthState = uiState.googleAuthState,
                    driveSyncSettings = uiState.driveSyncSettings,
                    driveUploadedCount = uiState.driveUploadedCount,
                    driveActiveUploadCount = uiState.driveActiveUploadCount,
                    driveFailedUploadCount = uiState.driveFailedUploadCount,
                    selectedDriveUploadStatus = uiState.selectedDriveUploadStatus,
                    latestDriveUploadError = uiState.latestDriveUploadError,
                    isGoogleOAuthConfigured = uiState.isGoogleOAuthConfigured,
                    hasSelectedCompletedItem = uiState.selectedItem?.transferStatus is com.dynast.airtether.model.TransferStatus.Completed,
                    onSimulateIncomingPhoto = { onIntent(TetheringIntent.SimulateIncomingPhoto) },
                    onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
                    onToggleServerStatus = { onIntent(TetheringIntent.ToggleServerStatus) },
                    onUpdateSessionName = { name -> onIntent(TetheringIntent.UpdateSessionName(name)) },
                    onClearMockItems = { onIntent(TetheringIntent.ClearMockItems) },
                    onTogglePtpSession = { onIntent(TetheringIntent.TogglePtpSession) },
                    onConnectWifiPtp = { host, port -> onIntent(TetheringIntent.ConnectWifiPtp(host, port)) },
                    onSetThemeMode = { mode -> onIntent(TetheringIntent.SetThemeMode(mode)) },
                    onToggleDynamicColor = { onIntent(TetheringIntent.ToggleDynamicColor) },
                    onSetAppLanguage = { lang -> onIntent(TetheringIntent.SetAppLanguage(lang)) },
                    onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
                    onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
                    onSignInGoogleDrive = { onIntent(TetheringIntent.SignInGoogleDrive) },
                    onSignOutGoogleDrive = { onIntent(TetheringIntent.SignOutGoogleDrive) },
                    onToggleDriveAutoUpload = { onIntent(TetheringIntent.ToggleDriveAutoUpload) },
                    onUpdateDriveFormatFilter = { includeRaw, includeJpg ->
                        onIntent(TetheringIntent.UpdateDriveFormatFilter(includeRaw, includeJpg))
                    },
                    onUploadSelectedToDrive = {
                        uiState.selectedItem?.id?.let { itemId ->
                            onIntent(TetheringIntent.UploadItemToDrive(itemId))
                        }
                    },
                    onUploadRatedToDrive = { minRating ->
                        onIntent(TetheringIntent.UploadRatedItemsToDrive(minRating))
                    },
                    onOpenVirtualCamera = onOpenVirtualCamera,
                    modifier = Modifier.padding(
                        start = spacing.windowMargin,
                        end = spacing.windowMargin,
                        top = 12.dp,
                        bottom = 12.dp
                    )
                )

                if (breakpoint.isTwoPane) {
                    // Material 3 Expressive 2-Pane Adaptive Split Layout (Medium / Expanded / Large / XL)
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
                                    filmstripFraction = if (filmstripFraction > 0.34f || filmstripFraction < 0.25f) {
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
                            serverStatus = uiState.serverStatus,
                            isExifOverlayVisible = uiState.isExifOverlayVisible,
                            isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                            isPtpConnected = uiState.isPtpConnected,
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
                            onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
                            onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
                            onToggleLiveView = { onIntent(TetheringIntent.ToggleLiveView) },
                            onTriggerShutter = { onIntent(TetheringIntent.TriggerPtpShutter) },
                            onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
                            modifier = Modifier
                                .weight(1f - filmstripFraction)
                                .fillMaxHeight()
                                .clip(paneShape)
                        )
                    }
                } else {
                    // Compact (< 600dp): Full-Screen Pane + Floating Capsule Navigation Dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = spacing.windowMargin,
                                end = spacing.windowMargin,
                                bottom = spacing.windowMargin
                            )
                    ) {
                        when (compactPane) {
                            CompactPane.VIEWER -> {
                                MainViewerPanel(
                                    selectedItem = uiState.selectedItem,
                                    serverStatus = uiState.serverStatus,
                                    isExifOverlayVisible = uiState.isExifOverlayVisible,
                                    isLiveFollowEnabled = uiState.isLiveFollowEnabled,
                                    isPtpConnected = uiState.isPtpConnected,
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
                                    onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
                                    onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
                                    onToggleLiveView = { onIntent(TetheringIntent.ToggleLiveView) },
                                    onTriggerShutter = { onIntent(TetheringIntent.TriggerPtpShutter) },
                                    onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
                                    bottomOverlayInset = 68.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(paneShape)
                                )
                            }

                            CompactPane.FILMSTRIP -> {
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
                                        compactPane = CompactPane.VIEWER
                                    },
                                    onUpdateRating = { itemId, rating, toggleIfSame ->
                                        onIntent(TetheringIntent.UpdateRating(itemId = itemId, rating = rating, toggleIfSame = toggleIfSame))
                                    },
                                    onRetryTransfer = { itemId ->
                                        onIntent(TetheringIntent.RetryTransfer(itemId = itemId))
                                    },
                                    bottomContentPadding = 76.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(paneShape)
                                )
                            }
                        }

                        // Floating Capsule Navigation Dock (Instagram / M3 Expressive floating bar style)
                        CompactFloatingNavBar(
                            activePane = compactPane,
                            isLiveViewActive = uiState.isLiveViewActive,
                            itemCount = uiState.visibleItems.size,
                            onSelectViewer = {
                                if (uiState.isLiveViewActive) {
                                    onIntent(TetheringIntent.ToggleLiveView)
                                }
                                compactPane = CompactPane.VIEWER
                            },
                            onSelectFilmstrip = {
                                compactPane = CompactPane.FILMSTRIP
                            },
                            onToggleLiveView = {
                                compactPane = CompactPane.VIEWER
                                onIntent(TetheringIntent.ToggleLiveView)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFloatingNavBar(
    activePane: CompactPane,
    isLiveViewActive: Boolean,
    itemCount: Int,
    onSelectViewer: () -> Unit,
    onSelectFilmstrip: () -> Unit,
    onToggleLiveView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(if (selected) activeContainer else Color.Transparent)
    val textColor by animateColorAsState(if (selected) activeContent else colorScheme.onSurfaceVariant)

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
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
