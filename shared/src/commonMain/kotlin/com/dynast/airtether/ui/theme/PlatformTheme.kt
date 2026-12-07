package com.dynast.airtether.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import com.dynast.airtether.model.AppLanguage

/**
 * Whether the current runtime platform supports wallpaper/system-derived Material You Dynamic Color
 * (e.g. Android 12+ / API 31+).
 */
expect val isPlatformDynamicColorSupported: Boolean

/**
 * Returns the platform's dynamic [ColorScheme] when supported (Android 12+), or null otherwise.
 */
@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

/**
 * Synchronizes platform system bars (status / navigation bar icon contrast) with the active theme.
 */
@Composable
expect fun SyncPlatformSystemBars(darkTheme: Boolean)

/**
 * Applies the selected [AppLanguage] override for Compose Multiplatform Resources at runtime.
 */
@Composable
expect fun ProvideAppLocale(
    language: AppLanguage,
    content: @Composable () -> Unit
)
