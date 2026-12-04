package com.dynast.airtether.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.dynast.airtether.model.AppLanguage
import platform.Foundation.NSUserDefaults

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
    val defaults = NSUserDefaults.standardUserDefaults
    when (language) {
        AppLanguage.SYSTEM -> defaults.removeObjectForKey("AppleLanguages")
        AppLanguage.KOREAN -> defaults.setObject(listOf("ko"), forKey = "AppleLanguages")
        AppLanguage.ENGLISH -> defaults.setObject(listOf("en"), forKey = "AppleLanguages")
    }
    key(language) {
        content()
    }
}
