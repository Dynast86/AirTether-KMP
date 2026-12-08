package com.dynast.airtether

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.dynast.airtether.di.initAirTetherKoin
import com.dynast.airtether.ui.TetheringScreenContent
import com.dynast.airtether.ui.theme.AirTetherTheme
import com.dynast.airtether.ui.theme.ProvideAppLocale
import com.dynast.airtether.viewmodel.TetheringDemoFixtures
import com.dynast.airtether.viewmodel.TetheringViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(
    onOpenVirtualCamera: (() -> Unit)? = null,
) {
    initAirTetherKoin()

    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .crossfade(enable = true)
            .build()
    }

    val vm: TetheringViewModel = koinViewModel()
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    ProvideAppLocale(language = uiState.appLanguage) {
        AirTetherTheme(
            themeMode = uiState.themeMode,
            dynamicColor = uiState.isDynamicColorEnabled,
        ) {
            TetheringScreenContent(
                uiState = uiState,
                onIntent = vm::onIntent,
                onOpenVirtualCamera = onOpenVirtualCamera,
            )
        }
    }
}

/**
 * Pure UI preview entry point using mock state without starting Koin or platform runtime services.
 */
@Composable
fun AirTetherPreviewContent() {
    val previewState = TetheringDemoFixtures.createInitialMockState()
    ProvideAppLocale(language = previewState.appLanguage) {
        AirTetherTheme(
            themeMode = previewState.themeMode,
            dynamicColor = previewState.isDynamicColorEnabled,
        ) {
            TetheringScreenContent(
                uiState = previewState,
                onIntent = {},
            )
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    AirTetherPreviewContent()
}
