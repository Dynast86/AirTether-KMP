package com.dynast.airtether.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

actual val isPlatformDynamicColorSupported: Boolean = false

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null

@Composable
actual fun SyncPlatformSystemBars(darkTheme: Boolean) = Unit
