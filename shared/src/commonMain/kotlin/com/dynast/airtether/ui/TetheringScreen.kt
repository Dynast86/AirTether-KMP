package com.dynast.airtether.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.ui.components.filmstrip.FilmstripPanel
import com.dynast.airtether.ui.components.filmstrip.rememberFilmstripActions
import com.dynast.airtether.ui.components.filmstrip.toFilmstripUiState
import com.dynast.airtether.ui.components.settings.AirTetherSettingsDialog
import com.dynast.airtether.ui.components.settings.rememberSettingsActions
import com.dynast.airtether.ui.components.settings.toSettingsUiState
import com.dynast.airtether.ui.components.topbar.TetheringTopBar
import com.dynast.airtether.ui.components.topbar.rememberTopBarActions
import com.dynast.airtether.ui.components.topbar.toTopBarUiState
import com.dynast.airtether.ui.components.viewer.MainViewerPanel
import com.dynast.airtether.ui.components.viewer.rememberViewerActions
import com.dynast.airtether.ui.components.viewer.toViewerUiState
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.MaterialBreakpoint
import com.dynast.airtether.ui.layout.expressiveSpacingFor
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.util.KeepScreenOnEffect
import com.dynast.airtether.viewmodel.TetheringIntent
import com.dynast.airtether.viewmodel.TetheringViewModel

private const val MIN_FILMSTRIP_FRACTION = 0.22f
private const val MAX_FILMSTRIP_FRACTION = 0.44f
private const val SNAP_LOW_THRESHOLD = 0.25f
private const val SNAP_HIGH_THRESHOLD = 0.34f
private const val SNAP_EXPANDED_FRACTION = 0.36f

/**
 * AirTether 메인 테더링 화면 엔트리 컴포저블.
 *
 * ViewModel의 단일 [TetheringUiState] 스트림을 구독하고 [TetheringScreenContent]로 위임한다.
 */
@Composable
fun TetheringScreen(
    modifier: Modifier = Modifier,
    viewModel: TetheringViewModel = viewModel { TetheringViewModel() },
    onOpenVirtualCamera: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TetheringScreenContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        onOpenVirtualCamera = onOpenVirtualCamera,
        modifier = modifier
    )
}

/**
 * 반응형 2-Pane / Compact 레이아웃 및 키보드 단축키, 설정 팝오버 호스팅을 담당하는 순수 UI 컨텐츠.
 */
@Composable
fun TetheringScreenContent(
    modifier: Modifier = Modifier,
    uiState: TetheringUiState,
    onIntent: (TetheringIntent) -> Unit,
    onOpenVirtualCamera: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    var zoomToggleTrigger by remember { mutableIntStateOf(0) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isLiveViewImmersive by remember { mutableStateOf(false) }

    KeepScreenOnEffect(enabled = uiState.isLiveViewActive)

    LaunchedEffect(uiState.isLiveViewActive) {
        if (!uiState.isLiveViewActive) {
            isLiveViewImmersive = false
        }
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: IllegalStateException) {
            // 포커스 노드가 아직 연결되지 않은 경우 무시
        }
    }

    val topBarActions = rememberTopBarActions(
        onIntent = onIntent,
        onOpenSettings = { isSettingsOpen = true },
        onOpenVirtualCamera = onOpenVirtualCamera,
    )
    val viewerActions = rememberViewerActions(onIntent = onIntent)
    val settingsActions = rememberSettingsActions(
        selectedItemId = uiState.selectedItem?.id,
        onIntent = onIntent,
    )
    val hideChromeForLiveView = uiState.isLiveViewActive && isLiveViewImmersive

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surfaceContainerLowest)
            .safeDrawingPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                handleTetheringKeyEvent(
                    event = event,
                    selectedItemId = uiState.selectedItem?.id,
                    onIntent = onIntent,
                    onToggleZoom = { zoomToggleTrigger++ },
                )
            }
    ) {
        val containerWidth = maxWidth
        val breakpoint = MaterialBreakpoint.fromWidth(containerWidth)
        val spacing = expressiveSpacingFor(breakpoint)
        val paneShape = RoundedCornerShape(spacing.paneCornerRadius)
        val density = LocalDensity.current

        var filmstripFraction by remember(breakpoint) {
            mutableFloatStateOf(spacing.defaultFilmstripFraction)
        }
        var isDraggingDivider by remember { mutableStateOf(false) }
        var compactPane by remember { mutableStateOf(CompactPane.VIEWER) }

        LaunchedEffect(uiState.isLiveViewActive) {
            if (uiState.isLiveViewActive) {
                compactPane = CompactPane.VIEWER
            }
        }

        val twoPaneFilmstripActions = rememberFilmstripActions(onIntent = onIntent)
        val compactFilmstripActions = rememberFilmstripActions(
            onIntent = onIntent,
            onAfterSelectItem = { compactPane = CompactPane.VIEWER },
        )

        CompositionLocalProvider(LocalExpressiveSpacing provides spacing) {
            if (isSettingsOpen) {
                AirTetherSettingsDialog(
                    state = uiState.toSettingsUiState(),
                    actions = settingsActions,
                    onDismiss = { isSettingsOpen = false },
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = !hideChromeForLiveView,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    TetheringTopBar(
                        state = uiState.toTopBarUiState(),
                        actions = topBarActions,
                        modifier = Modifier.padding(
                            start = spacing.windowMargin,
                            end = spacing.windowMargin,
                            top = AirTetherDimens.Space12,
                            bottom = AirTetherDimens.Space12
                        )
                    )
                }

                if (breakpoint.isTwoPane) {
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
                            state = uiState.toFilmstripUiState(),
                            actions = twoPaneFilmstripActions,
                            modifier = Modifier
                                .weight(filmstripFraction)
                                .fillMaxHeight()
                                .clip(paneShape)
                        )

                        if (breakpoint.supportsResizablePanes) {
                            ExpressivePaneDragHandle(
                                width = spacing.paneGap,
                                isDragging = isDraggingDivider,
                                onDragDelta = { deltaPx ->
                                    val deltaFraction = deltaPx / availableWidthPx
                                    filmstripFraction = (filmstripFraction + deltaFraction)
                                        .coerceIn(MIN_FILMSTRIP_FRACTION, MAX_FILMSTRIP_FRACTION)
                                },
                                onDraggingChanged = { dragging -> isDraggingDivider = dragging },
                                onResetSnap = {
                                    filmstripFraction = if (
                                        filmstripFraction !in SNAP_LOW_THRESHOLD..SNAP_HIGH_THRESHOLD
                                    ) {
                                        spacing.defaultFilmstripFraction
                                    } else {
                                        SNAP_EXPANDED_FRACTION
                                    }
                                }
                            )
                        } else {
                            Spacer(modifier = Modifier.width(spacing.paneGap))
                        }

                        MainViewerPanel(
                            state = uiState.toViewerUiState(),
                            actions = viewerActions,
                            zoomToggleTrigger = zoomToggleTrigger,
                            isLiveViewImmersive = isLiveViewImmersive,
                            onToggleLiveViewImmersive = { isLiveViewImmersive = !isLiveViewImmersive },
                            modifier = Modifier
                                .weight(1f - filmstripFraction)
                                .fillMaxHeight()
                                .clip(paneShape)
                        )
                    }
                } else {
                    val compactMargin = if (hideChromeForLiveView) 0.dp else spacing.windowMargin
                    val compactShape = if (hideChromeForLiveView) RectangleShape else paneShape

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = compactMargin,
                                end = compactMargin,
                                bottom = compactMargin
                            )
                    ) {
                        when (compactPane) {
                            CompactPane.VIEWER -> {
                                MainViewerPanel(
                                    state = uiState.toViewerUiState(),
                                    actions = viewerActions,
                                    zoomToggleTrigger = zoomToggleTrigger,
                                    bottomOverlayInset = if (hideChromeForLiveView) {
                                        0.dp
                                    } else {
                                        AirTetherDimens.CompactViewerBottomInset
                                    },
                                    isLiveViewImmersive = isLiveViewImmersive,
                                    onToggleLiveViewImmersive = { isLiveViewImmersive = !isLiveViewImmersive },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(compactShape)
                                )
                            }

                            CompactPane.FILMSTRIP -> {
                                FilmstripPanel(
                                    state = uiState.toFilmstripUiState(),
                                    actions = compactFilmstripActions,
                                    bottomContentPadding = AirTetherDimens.CompactFilmstripBottomPadding,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(paneShape)
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !hideChromeForLiveView,
                            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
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
                                onSelectFilmstrip = { compactPane = CompactPane.FILMSTRIP },
                                onToggleLiveView = {
                                    compactPane = CompactPane.VIEWER
                                    onIntent(TetheringIntent.ToggleLiveView)
                                },
                                modifier = Modifier.padding(bottom = AirTetherDimens.Space12)
                            )
                        }
                    }
                }
            }
        }
    }
}
