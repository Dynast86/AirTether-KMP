package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.menu_appearance_header
import airtether_kmp.shared.generated.resources.settings_badge_coming_soon
import airtether_kmp.shared.generated.resources.settings_exif_hud_subtitle
import airtether_kmp.shared.generated.resources.settings_exif_hud_title
import airtether_kmp.shared.generated.resources.settings_google_manage_button
import airtether_kmp.shared.generated.resources.settings_google_photos_subtitle
import airtether_kmp.shared.generated.resources.settings_google_photos_title
import airtether_kmp.shared.generated.resources.settings_google_signin_button
import airtether_kmp.shared.generated.resources.settings_google_signin_notice
import airtether_kmp.shared.generated.resources.settings_guest_email
import airtether_kmp.shared.generated.resources.settings_guest_name
import airtether_kmp.shared.generated.resources.settings_language_english
import airtether_kmp.shared.generated.resources.settings_language_korean
import airtether_kmp.shared.generated.resources.settings_language_system
import airtether_kmp.shared.generated.resources.settings_language_title
import airtether_kmp.shared.generated.resources.settings_live_follow_subtitle
import airtether_kmp.shared.generated.resources.settings_live_follow_title
import airtether_kmp.shared.generated.resources.settings_local_badge
import airtether_kmp.shared.generated.resources.settings_section_cloud
import airtether_kmp.shared.generated.resources.settings_section_tethering
import airtether_kmp.shared.generated.resources.theme_auto_short
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_android
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_default
import airtether_kmp.shared.generated.resources.theme_color_harmony_title
import airtether_kmp.shared.generated.resources.theme_dark_short
import airtether_kmp.shared.generated.resources.theme_light_short
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size as CoilSize
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.sync.DriveSyncSettings
import com.dynast.airtether.core.googledrive.sync.DriveUploadStatus
import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.expressiveSegmentedItemShape
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.isPlatformDynamicColorSupported
import org.jetbrains.compose.resources.stringResource

/**
 * Circular Google-style profile avatar with a 4-color / theme-accent ring.
 * Renders the user's profile photo when [userProfile.avatarUrl] is present, or a clean monogram fallback.
 */
@Composable
fun ProfileAvatarBadge(
    modifier: Modifier = Modifier,
    userProfile: UserProfile,
    size: Dp,
    showSettingsDot: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val platformContext = LocalPlatformContext.current
    val avatarUrl = userProfile.avatarUrl?.takeIf { it.isNotBlank() }
    var isLoaded by remember(avatarUrl) { mutableStateOf(false) }

    val ringBrush = Brush.sweepGradient(
        colors = listOf(
            Color(0xFF4285F4), // Google Blue
            Color(0xFF34A853), // Google Green
            Color(0xFFFBBC05), // Google Yellow
            Color(0xFFEA4335), // Google Red
            Color(0xFF4285F4),
        )
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(width = 2.dp, brush = ringBrush, shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (!isLoaded) {
                val initial = userProfile.displayName
                    ?.trim()
                    ?.firstOrNull()
                    ?.uppercaseChar()
                    ?.toString()
                    ?: "AT"
                val monogramSize = (size.value * 0.34f).sp
                Text(
                    text = initial,
                    style = TextStyle(
                        fontSize = monogramSize,
                        lineHeight = monogramSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        ),
                    ),
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }

            if (avatarUrl != null) {
                val request = remember(avatarUrl, platformContext) {
                    ImageRequest.Builder(platformContext)
                        .data(avatarUrl)
                        .size(CoilSize(192, 192))
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = userProfile.displayName ?: "Profile",
                    contentScale = ContentScale.Crop,
                    onSuccess = { isLoaded = true },
                    onError = { isLoaded = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showSettingsDot) {
            val gearSize = (size.value * 0.22f).sp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.38f).dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerLowest)
                    .border(1.dp, colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⚙",
                    style = TextStyle(
                        fontSize = gearSize,
                        lineHeight = gearSize,
                        textAlign = TextAlign.Center,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Top-right anchored Google-style Account & Settings Popover (360dp on tablets/desktop,
 * compact card on phones) using Material 3 Expressive segmented white/tonal cards.
 */
@Composable
fun AirTetherSettingsDialog(
    sessionName: String = "Studio_Portrait_S01",
    userProfile: UserProfile,
    themeMode: ThemeMode,
    isDynamicColorEnabled: Boolean,
    appLanguage: AppLanguage,
    isLiveFollowEnabled: Boolean,
    isExifOverlayVisible: Boolean,
    googleAuthState: GoogleAuthState = GoogleAuthState.SignedOut,
    driveSyncSettings: DriveSyncSettings = DriveSyncSettings(),
    driveUploadedCount: Int = 0,
    driveActiveUploadCount: Int = 0,
    driveFailedUploadCount: Int = 0,
    selectedDriveUploadStatus: DriveUploadStatus? = null,
    latestDriveUploadError: String? = null,
    isGoogleOAuthConfigured: Boolean = false,
    hasSelectedCompletedItem: Boolean = false,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: () -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onSignInGoogleDrive: () -> Unit = {},
    onSignOutGoogleDrive: () -> Unit = {},
    onToggleDriveAutoUpload: () -> Unit = {},
    onUpdateDriveFormatFilter: (includeRaw: Boolean, includeJpg: Boolean) -> Unit = { _, _ -> },
    onUploadSelectedToDrive: () -> Unit = {},
    onUploadRatedToDrive: (minRating: Int) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Full-screen scrim box so tapping outside closes the top-right popover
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
                        top = spacing.topBarHeight + 18.dp,
                        end = spacing.windowMargin,
                        bottom = 24.dp
                    )
                    .width(360.dp)
            } else {
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = spacing.topBarHeight + 16.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 24.dp
                    )
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
            }

            val scrollState = rememberScrollState()
            val collapseThresholdPx = with(LocalDensity.current) { 56.dp.roundToPx() }
            val isScrolledPastProfile by remember {
                derivedStateOf { scrollState.value > collapseThresholdPx }
            }
            val stickyHeaderBg by animateColorAsState(
                targetValue = if (isScrolledPastProfile) {
                    colorScheme.surfaceContainerHigh
                } else {
                    colorScheme.surfaceContainer
                },
                animationSpec = tween(durationMillis = 180)
            )

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                modifier = popoverModifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Consume taps inside popover
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Sticky Top Header: pinned ✕ close button + slide-up & fade-in mini profile on scroll
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(stickyHeaderBg)
                            .padding(horizontal = 14.dp)
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isScrolledPastProfile,
                            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                            exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileAvatarBadge(
                                    userProfile = userProfile,
                                    size = 28.dp,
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
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isScrolledPastProfile,
                            enter = fadeIn(tween(160)),
                            exit = fadeOut(tween(120)),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            HorizontalDivider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        }
                    }

                    // Scrollable Body starting right below the sticky header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        // Card 1: Profile Card (Google-style avatar + name + email + badge)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ProfileAvatarBadge(
                                    userProfile = userProfile,
                                    size = 54.dp,
                                    showSettingsDot = false
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = userProfile.displayName
                                            ?: stringResource(Res.string.settings_guest_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userProfile.email
                                            ?: stringResource(Res.string.settings_guest_email),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colorScheme.primaryContainer)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (userProfile.isSignedIn) "Google" else stringResource(
                                                Res.string.settings_local_badge
                                            ),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Card 2: Google Account Sign-In / Sign-Out Pill
                        val isGoogleSignedIn = googleAuthState is GoogleAuthState.SignedIn
                        val isGoogleAuthenticating =
                            googleAuthState is GoogleAuthState.Authenticating
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !isGoogleAuthenticating) {
                                    if (isGoogleSignedIn) {
                                        onSignOutGoogleDrive()
                                    } else {
                                        onSignInGoogleDrive()
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "G",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = when {
                                                isGoogleAuthenticating -> "Google Sign-In..."
                                                isGoogleSignedIn -> "Google Drive Sign Out"
                                                else -> stringResource(Res.string.settings_google_signin_button)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isGoogleSignedIn) colorScheme.error else colorScheme.onSurface
                                        )
                                    }
                                    if (isGoogleSignedIn) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(semantic.successContainer)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "DRIVE",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = semantic.onSuccessContainer
                                            )
                                        }
                                    }
                                }

                                if (googleAuthState is GoogleAuthState.Error) {
                                    Text(
                                        text = googleAuthState.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.error
                                    )
                                } else if (!isGoogleOAuthConfigured && !isGoogleSignedIn) {
                                    Text(
                                        text = "local.properties에 GOOGLE_OAUTH_*_CLIENT_ID를 설정하세요 (docs/GOOGLE_DRIVE_OAUTH_SETUP.md)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.warning
                                    )
                                }
                            }
                        }

                        // Group 1: Appearance & Language (Segmented Cards: Theme Mode + Color Harmony + Language)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionOverline(text = stringResource(Res.string.menu_appearance_header))

                            Surface(
                                shape = expressiveSegmentedItemShape(
                                    index = 0,
                                    totalCount = 3,
                                    isSelected = false,
                                    outerRadius = 18.dp,
                                    innerRadius = 4.dp
                                ),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ThemeModeSegmentPill(
                                        icon = "◐",
                                        label = stringResource(Res.string.theme_auto_short),
                                        selected = themeMode == ThemeMode.SYSTEM,
                                        onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeModeSegmentPill(
                                        icon = "☀",
                                        label = stringResource(Res.string.theme_light_short),
                                        selected = themeMode == ThemeMode.LIGHT,
                                        onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeModeSegmentPill(
                                        icon = "☾",
                                        label = stringResource(Res.string.theme_dark_short),
                                        selected = themeMode == ThemeMode.DARK,
                                        onClick = { onSetThemeMode(ThemeMode.DARK) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Surface(
                                shape = expressiveSegmentedItemShape(
                                    index = 1,
                                    totalCount = 3,
                                    isSelected = false,
                                    outerRadius = 18.dp,
                                    innerRadius = 4.dp
                                ),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SettingsSwitchRow(
                                    title = stringResource(Res.string.theme_color_harmony_title),
                                    subtitle = if (isPlatformDynamicColorSupported) {
                                        stringResource(Res.string.theme_color_harmony_subtitle_android)
                                    } else {
                                        stringResource(Res.string.theme_color_harmony_subtitle_default)
                                    },
                                    checked = isDynamicColorEnabled,
                                    onCheckedChange = { onToggleDynamicColor() },
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 10.dp
                                    )
                                )
                            }

                            Surface(
                                shape = expressiveSegmentedItemShape(
                                    index = 2,
                                    totalCount = 3,
                                    isSelected = false,
                                    outerRadius = 18.dp,
                                    innerRadius = 4.dp
                                ),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🌐  ${stringResource(Res.string.settings_language_title)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = when (appLanguage) {
                                                AppLanguage.SYSTEM -> stringResource(Res.string.settings_language_system)
                                                AppLanguage.KOREAN -> stringResource(Res.string.settings_language_korean)
                                                AppLanguage.ENGLISH -> stringResource(Res.string.settings_language_english)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(colorScheme.surfaceContainerHigh)
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ThemeModeSegmentPill(
                                            icon = "",
                                            label = stringResource(Res.string.settings_language_system),
                                            selected = appLanguage == AppLanguage.SYSTEM,
                                            onClick = { onSetAppLanguage(AppLanguage.SYSTEM) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeModeSegmentPill(
                                            icon = "",
                                            label = stringResource(Res.string.settings_language_korean),
                                            selected = appLanguage == AppLanguage.KOREAN,
                                            onClick = { onSetAppLanguage(AppLanguage.KOREAN) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeModeSegmentPill(
                                            icon = "",
                                            label = stringResource(Res.string.settings_language_english),
                                            selected = appLanguage == AppLanguage.ENGLISH,
                                            onClick = { onSetAppLanguage(AppLanguage.ENGLISH) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Group 2: Tethering & Viewer (Segmented Cards)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionOverline(text = stringResource(Res.string.settings_section_tethering))

                            Surface(
                                shape = expressiveSegmentedItemShape(
                                    index = 0,
                                    totalCount = 2,
                                    isSelected = false,
                                    outerRadius = 18.dp,
                                    innerRadius = 4.dp
                                ),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SettingsSwitchRow(
                                    title = stringResource(Res.string.settings_live_follow_title),
                                    subtitle = stringResource(Res.string.settings_live_follow_subtitle),
                                    checked = isLiveFollowEnabled,
                                    onCheckedChange = { onToggleLiveFollow() },
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 10.dp
                                    )
                                )
                            }

                            Surface(
                                shape = expressiveSegmentedItemShape(
                                    index = 1,
                                    totalCount = 2,
                                    isSelected = false,
                                    outerRadius = 18.dp,
                                    innerRadius = 4.dp
                                ),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SettingsSwitchRow(
                                    title = stringResource(Res.string.settings_exif_hud_title),
                                    subtitle = stringResource(Res.string.settings_exif_hud_subtitle),
                                    checked = isExifOverlayVisible,
                                    onCheckedChange = { onToggleExifOverlay() },
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 10.dp
                                    )
                                )
                            }
                        }

                        // Group 3: Cloud Backup (Google Drive Sync — drive.file)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionOverline(text = stringResource(Res.string.settings_section_cloud))

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Google Drive Backup",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = "My Drive / AirTether / $sessionName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        val badgeText = when {
                                            isGoogleSignedIn && driveActiveUploadCount > 0 -> "↑$driveActiveUploadCount"
                                            isGoogleSignedIn && driveSyncSettings.autoUploadEnabled -> "AUTO"
                                            isGoogleSignedIn -> "READY"
                                            else -> "OFF"
                                        }
                                        val badgeBg =
                                            if (isGoogleSignedIn) semantic.successContainer else colorScheme.surfaceContainerHigh
                                        val badgeFg =
                                            if (isGoogleSignedIn) semantic.onSuccessContainer else colorScheme.onSurfaceVariant
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(badgeBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = badgeText,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeFg
                                            )
                                        }
                                    }

                                    SettingsSwitchRow(
                                        title = "Auto-upload on capture",
                                        subtitle = if (isGoogleSignedIn) {
                                            buildString {
                                                append("Uploaded: $driveUploadedCount • Queue: $driveActiveUploadCount")
                                                if (driveFailedUploadCount > 0) {
                                                    append(" • Failed: $driveFailedUploadCount")
                                                }
                                            }
                                        } else {
                                            "RAW / JPG 자동 백업 (로그인 후 활성화)"
                                        },
                                        checked = driveSyncSettings.autoUploadEnabled,
                                        onCheckedChange = { onToggleDriveAutoUpload() },
                                    )

                                    // Format Filter Pills (RAW / JPG)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(colorScheme.surfaceContainerHigh)
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ThemeModeSegmentPill(
                                            icon = "",
                                            label = if (driveSyncSettings.includeRaw) "RAW: ON" else "RAW: OFF",
                                            selected = driveSyncSettings.includeRaw,
                                            onClick = {
                                                onUpdateDriveFormatFilter(
                                                    !driveSyncSettings.includeRaw,
                                                    driveSyncSettings.includeJpg
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeModeSegmentPill(
                                            icon = "",
                                            label = if (driveSyncSettings.includeJpg) "JPG: ON" else "JPG: OFF",
                                            selected = driveSyncSettings.includeJpg,
                                            onClick = {
                                                onUpdateDriveFormatFilter(
                                                    driveSyncSettings.includeRaw,
                                                    !driveSyncSettings.includeJpg
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (isGoogleSignedIn) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (hasSelectedCompletedItem) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
                                                    )
                                                    .clickable(
                                                        enabled = hasSelectedCompletedItem,
                                                        onClick = onUploadSelectedToDrive
                                                    )
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Upload Selected",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hasSelectedCompletedItem) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(CircleShape)
                                                    .background(semantic.successContainer)
                                                    .clickable { onUploadRatedToDrive(1) }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Upload ★1+",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = semantic.onSuccessContainer
                                                )
                                            }
                                        }

                                        when (val status = selectedDriveUploadStatus) {
                                            is DriveUploadStatus.Queued -> {
                                                Text(
                                                    text = "대기 중 (Queued)...",
                                                    fontSize = 11.sp,
                                                    color = colorScheme.onSurfaceVariant,
                                                )
                                            }

                                            is DriveUploadStatus.Uploading -> {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "업로드 중... ${
                                                            (status.progress * 100f).toInt()
                                                                .coerceIn(0, 100)
                                                        }%",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colorScheme.primary,
                                                    )
                                                    LinearProgressIndicator(
                                                        progress = {
                                                            status.progress.coerceIn(
                                                                0f,
                                                                1f
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(4.dp)
                                                            .clip(CircleShape),
                                                    )
                                                }
                                            }

                                            is DriveUploadStatus.Uploaded -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            semantic.successContainer.copy(
                                                                alpha = 0.7f
                                                            )
                                                        )
                                                        .padding(
                                                            horizontal = 10.dp,
                                                            vertical = 6.dp
                                                        )
                                                ) {
                                                    Text(
                                                        text = "업로드 완료 (Drive ID: ${status.driveFileId})",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = semantic.onSuccessContainer,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }

                                            else -> Unit
                                        }

                                        if (!latestDriveUploadError.isNullOrBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colorScheme.errorContainer)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                SelectionContainer {
                                                    Text(
                                                        text = "업로드 실패: $latestDriveUploadError",
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp,
                                                        color = colorScheme.onErrorContainer,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionOverline(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp, top = 2.dp)
    )
}

@Composable
private fun ThemeModeSegmentPill(
    icon: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        if (selected) colorScheme.primaryContainer else Color.Transparent
    )
    val contentColor by animateColorAsState(
        if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
    )

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon.isNotEmpty()) {
            Text(
                text = icon,
                fontSize = 12.sp,
                color = contentColor
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
