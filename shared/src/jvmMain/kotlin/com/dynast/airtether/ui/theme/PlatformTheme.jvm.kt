package com.dynast.airtether.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.dynast.airtether.model.AppLanguage
import java.util.Locale

private val initialSystemLocale: Locale by lazy { Locale.getDefault() }

actual val isPlatformDynamicColorSupported: Boolean = false

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null

@Composable
actual fun SyncPlatformSystemBars(darkTheme: Boolean) = Unit

@Composable
actual fun ProvideAppLocale(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val targetLocale = when (language) {
        AppLanguage.SYSTEM -> initialSystemLocale
        AppLanguage.KOREAN -> Locale.KOREAN
        AppLanguage.ENGLISH -> Locale.ENGLISH
    }
    Locale.setDefault(targetLocale)
    key(language) {
        content()
    }
}
