package com.dynast.airtether.ui.components.settings

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.menu_appearance_header
import airtether_kmp.shared.generated.resources.settings_exif_hud_subtitle
import airtether_kmp.shared.generated.resources.settings_exif_hud_title
import airtether_kmp.shared.generated.resources.settings_language_english
import airtether_kmp.shared.generated.resources.settings_language_korean
import airtether_kmp.shared.generated.resources.settings_language_system
import airtether_kmp.shared.generated.resources.settings_language_title
import airtether_kmp.shared.generated.resources.settings_live_follow_subtitle
import airtether_kmp.shared.generated.resources.settings_live_follow_title
import airtether_kmp.shared.generated.resources.settings_section_tethering
import airtether_kmp.shared.generated.resources.theme_auto_short
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_android
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_default
import airtether_kmp.shared.generated.resources.theme_color_harmony_title
import airtether_kmp.shared.generated.resources.theme_dark_short
import airtether_kmp.shared.generated.resources.theme_light_short
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.ui.layout.expressiveSegmentedItemShape
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.isPlatformDynamicColorSupported
import org.jetbrains.compose.resources.stringResource

/**
 * 외관(테마 모드, 컬러 하모니, 언어) 설정 섹션.
 */
@Composable
internal fun SettingsAppearanceSection(
    themeMode: ThemeMode,
    isDynamicColorEnabled: Boolean,
    appLanguage: AppLanguage,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: () -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2)) {
        SectionOverline(text = stringResource(Res.string.menu_appearance_header))

        Surface(
            shape = expressiveSegmentedItemShape(
                index = 0,
                totalCount = 3,
                isSelected = false,
                outerRadius = AirTetherRadius.SegmentOuter,
                innerRadius = AirTetherRadius.SegmentInner
            ),
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AirTetherDimens.Space6),
                horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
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
                outerRadius = AirTetherRadius.SegmentOuter,
                innerRadius = AirTetherRadius.SegmentInner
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
                modifier = Modifier.padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space10)
            )
        }

        Surface(
            shape = expressiveSegmentedItemShape(
                index = 2,
                totalCount = 3,
                isSelected = false,
                outerRadius = AirTetherRadius.SegmentOuter,
                innerRadius = AirTetherRadius.SegmentInner
            ),
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space10),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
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
                        .padding(AirTetherDimens.Space4),
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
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
}

/**
 * 테더링 및 뷰어 동작(Live Follow, EXIF HUD) 설정 섹션.
 */
@Composable
internal fun SettingsTetheringSection(
    isLiveFollowEnabled: Boolean,
    isExifOverlayVisible: Boolean,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2)) {
        SectionOverline(text = stringResource(Res.string.settings_section_tethering))

        Surface(
            shape = expressiveSegmentedItemShape(
                index = 0,
                totalCount = 2,
                isSelected = false,
                outerRadius = AirTetherRadius.SegmentOuter,
                innerRadius = AirTetherRadius.SegmentInner
            ),
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_live_follow_title),
                subtitle = stringResource(Res.string.settings_live_follow_subtitle),
                checked = isLiveFollowEnabled,
                onCheckedChange = { onToggleLiveFollow() },
                modifier = Modifier.padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space10)
            )
        }

        Surface(
            shape = expressiveSegmentedItemShape(
                index = 1,
                totalCount = 2,
                isSelected = false,
                outerRadius = AirTetherRadius.SegmentOuter,
                innerRadius = AirTetherRadius.SegmentInner
            ),
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_exif_hud_title),
                subtitle = stringResource(Res.string.settings_exif_hud_subtitle),
                checked = isExifOverlayVisible,
                onCheckedChange = { onToggleExifOverlay() },
                modifier = Modifier.padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space10)
            )
        }
    }
}
