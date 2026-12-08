package com.dynast.airtether.ui.components.settings

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.settings_guest_name
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.ui.components.ProfileAvatarBadge
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import org.jetbrains.compose.resources.stringResource

private const val STICKY_ANIM_IN_MS = 180
private const val STICKY_SLIDE_IN_MS = 200
private const val STICKY_ANIM_OUT_MS = 140
private const val STICKY_SLIDE_OUT_MS = 160
private const val DIVIDER_ANIM_IN_MS = 160
private const val DIVIDER_ANIM_OUT_MS = 120
private val HEADER_COLLAPSE_THRESHOLD = 56.dp
private val MINI_PROFILE_HORIZONTAL_PADDING = 36.dp

/**
 * 우상단 앵커 Google 스타일 계정 및 설정 팝오버 다이얼로그.
 *
 * 태블릿/데스크톱에서는 360dp 우상단 팝오버로, 모바일 컴팩트 화면에서는 상단 중앙 카드로 표시된다.
 *
 * @param state 설정 다이얼로그의 불변 UI 상태
 * @param actions 사용자 설정 변경 및 클라우드 동기화 액션 콜백
 * @param onDismiss 다이얼로그 닫기 콜백
 */
@Composable
fun AirTetherSettingsDialog(
    state: SettingsUiState,
    actions: SettingsActions,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val spacing = LocalExpressiveSpacing.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            val isWide = spacing.breakpoint.isTwoPane
            val popoverModifier = if (isWide) {
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = spacing.topBarHeight + AirTetherDimens.Space18,
                        end = spacing.windowMargin,
                        bottom = AirTetherDimens.Space24
                    )
                    .width(AirTetherComponentSize.SettingsPopoverWidth)
            } else {
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = spacing.topBarHeight + AirTetherDimens.Space16,
                        start = AirTetherDimens.Space16,
                        end = AirTetherDimens.Space16,
                        bottom = AirTetherDimens.Space24
                    )
                    .widthIn(max = AirTetherComponentSize.SettingsPopoverMaxWidth)
                    .fillMaxWidth()
            }

            val scrollState = rememberScrollState()
            val collapseThresholdPx = with(LocalDensity.current) { HEADER_COLLAPSE_THRESHOLD.roundToPx() }
            val isScrolledPastProfile by remember {
                derivedStateOf { scrollState.value > collapseThresholdPx }
            }

            Surface(
                shape = RoundedCornerShape(AirTetherRadius.Dialog),
                color = colorScheme.surfaceContainer,
                border = BorderStroke(AirTetherBorder.Hairline, colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Border)),
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                modifier = popoverModifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsStickyHeader(
                        userProfile = state.userProfile,
                        isScrolledPastProfile = isScrolledPastProfile,
                        onDismiss = onDismiss,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(
                                start = AirTetherDimens.Space14,
                                end = AirTetherDimens.Space14,
                                bottom = AirTetherDimens.Space14
                            ),
                        verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
                    ) {
                        SettingsProfileCard(userProfile = state.userProfile)

                        SettingsGoogleAccountCard(
                            googleAuthState = state.googleAuthState,
                            isGoogleOAuthConfigured = state.isGoogleOAuthConfigured,
                            onSignIn = actions.onSignInGoogleDrive,
                            onSignOut = actions.onSignOutGoogleDrive,
                        )

                        SettingsAppearanceSection(
                            themeMode = state.themeMode,
                            isDynamicColorEnabled = state.isDynamicColorEnabled,
                            appLanguage = state.appLanguage,
                            onSetThemeMode = actions.onSetThemeMode,
                            onToggleDynamicColor = actions.onToggleDynamicColor,
                            onSetAppLanguage = actions.onSetAppLanguage,
                        )

                        SettingsTetheringSection(
                            isLiveFollowEnabled = state.isLiveFollowEnabled,
                            isExifOverlayVisible = state.isExifOverlayVisible,
                            onToggleLiveFollow = actions.onToggleLiveFollow,
                            onToggleExifOverlay = actions.onToggleExifOverlay,
                        )

                        SettingsCloudDriveSection(
                            state = state,
                            actions = actions,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStickyHeader(
    userProfile: UserProfile,
    isScrolledPastProfile: Boolean,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val stickyHeaderBg by animateColorAsState(
        targetValue = if (isScrolledPastProfile) {
            colorScheme.surfaceContainerHigh
        } else {
            colorScheme.surfaceContainer
        },
        animationSpec = tween(durationMillis = STICKY_ANIM_IN_MS)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(AirTetherComponentSize.SettingsHeaderHeight)
            .background(stickyHeaderBg)
            .padding(horizontal = AirTetherDimens.Space14)
    ) {
        AnimatedVisibility(
            visible = isScrolledPastProfile,
            enter = fadeIn(tween(STICKY_ANIM_IN_MS)) + slideInVertically(tween(STICKY_SLIDE_IN_MS)) { it / 2 },
            exit = fadeOut(tween(STICKY_ANIM_OUT_MS)) + slideOutVertically(tween(STICKY_SLIDE_OUT_MS)) { it / 2 },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = MINI_PROFILE_HORIZONTAL_PADDING)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
            ) {
                ProfileAvatarBadge(
                    userProfile = userProfile,
                    size = AirTetherComponentSize.SettingsMiniAvatar,
                    showSettingsDot = false
                )
                Text(
                    text = userProfile.displayName
                        ?: userProfile.email
                        ?: stringResource(Res.string.settings_guest_name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(AirTetherComponentSize.CloseButton)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✕",
                fontSize = AirTetherTextSize.CloseIcon,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = isScrolledPastProfile,
            enter = fadeIn(tween(DIVIDER_ANIM_IN_MS)),
            exit = fadeOut(tween(DIVIDER_ANIM_OUT_MS)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            HorizontalDivider(
                color = colorScheme.outlineVariant.copy(alpha = AirTetherAlpha.Divider)
            )
        }
    }
}
