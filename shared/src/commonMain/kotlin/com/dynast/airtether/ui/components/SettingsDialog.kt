package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.menu_appearance_header
import airtether_kmp.shared.generated.resources.settings_badge_coming_soon
import airtether_kmp.shared.generated.resources.settings_close
import airtether_kmp.shared.generated.resources.settings_exif_hud_subtitle
import airtether_kmp.shared.generated.resources.settings_exif_hud_title
import airtether_kmp.shared.generated.resources.settings_google_photos_subtitle
import airtether_kmp.shared.generated.resources.settings_google_photos_title
import airtether_kmp.shared.generated.resources.settings_google_signin_button
import airtether_kmp.shared.generated.resources.settings_google_signin_notice
import airtether_kmp.shared.generated.resources.settings_live_follow_subtitle
import airtether_kmp.shared.generated.resources.settings_live_follow_title
import airtether_kmp.shared.generated.resources.settings_section_cloud
import airtether_kmp.shared.generated.resources.settings_section_tethering
import airtether_kmp.shared.generated.resources.settings_title
import airtether_kmp.shared.generated.resources.theme_auto_short
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_android
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_default
import airtether_kmp.shared.generated.resources.theme_color_harmony_title
import airtether_kmp.shared.generated.resources.theme_dark_short
import airtether_kmp.shared.generated.resources.theme_light_short
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.isPlatformDynamicColorSupported
import org.jetbrains.compose.resources.stringResource

/**
 * Material 3 Expressive Settings modal consolidating Appearance (Light/Dark/Auto + Color Harmony),
 * Tethering & Viewer preferences, and the extensible Cloud Backup (Google Photos) section.
 */
@Composable
fun AirTetherSettingsDialog(
    themeMode: ThemeMode,
    isDynamicColorEnabled: Boolean,
    isLiveFollowEnabled: Boolean,
    isExifOverlayVisible: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: () -> Unit,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    var showGooglePhotosNotice by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "⚙",
                            fontSize = 18.sp,
                            color = colorScheme.primary
                        )
                        Text(
                            text = stringResource(Res.string.settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }

                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_close),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Section 1: Appearance (System / Light / Dark + Color Harmony)
                SettingsSectionCard(
                    title = stringResource(Res.string.menu_appearance_header)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainerHighest)
                            .padding(4.dp),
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

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )

                    SettingsSwitchRow(
                        title = stringResource(Res.string.theme_color_harmony_title),
                        subtitle = if (isPlatformDynamicColorSupported) {
                            stringResource(Res.string.theme_color_harmony_subtitle_android)
                        } else {
                            stringResource(Res.string.theme_color_harmony_subtitle_default)
                        },
                        checked = isDynamicColorEnabled,
                        onCheckedChange = { onToggleDynamicColor() }
                    )
                }

                // Section 2: Tethering & Viewer Preferences
                SettingsSectionCard(
                    title = stringResource(Res.string.settings_section_tethering)
                ) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_live_follow_title),
                        subtitle = stringResource(Res.string.settings_live_follow_subtitle),
                        checked = isLiveFollowEnabled,
                        onCheckedChange = { onToggleLiveFollow() }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )

                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_exif_hud_title),
                        subtitle = stringResource(Res.string.settings_exif_hud_subtitle),
                        checked = isExifOverlayVisible,
                        onCheckedChange = { onToggleExifOverlay() }
                    )
                }

                // Section 3: Cloud Backup (Google Photos via Google Sign-In)
                SettingsSectionCard(
                    title = stringResource(Res.string.settings_section_cloud)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_google_photos_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(semantic.warningContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.settings_badge_coming_soon),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = semantic.onWarningContainer
                            )
                        }
                    }

                    Text(
                        text = stringResource(Res.string.settings_google_photos_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    FilledTonalButton(
                        onClick = { showGooglePhotosNotice = !showGooglePhotosNotice },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_google_signin_button),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (showGooglePhotosNotice) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.surfaceContainerHighest)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.settings_google_signin_notice),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = colorScheme.primary
        )
        content()
    }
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
            .padding(vertical = 9.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            fontSize = 13.sp,
            color = contentColor
        )
        Text(
            text = label,
            fontSize = 12.sp,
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
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
