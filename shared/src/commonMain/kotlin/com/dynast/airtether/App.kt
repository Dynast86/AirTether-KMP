package com.dynast.airtether

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.dynast.airtether.ingest.AirTetherRuntime
import com.dynast.airtether.ui.TetheringScreenContent
import com.dynast.airtether.ui.theme.AirTetherTheme
import com.dynast.airtether.ui.theme.ProvideAppLocale
import com.dynast.airtether.viewmodel.TetheringViewModel

@Composable
@Preview
fun App(
    onOpenVirtualCamera: (() -> Unit)? = null,
) {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .crossfade(true)
            .build()
    }

    val vm = viewModel {
        TetheringViewModel(
            autoSimulateInitialTransfer = false,
            seedMockItems = false,
            ingestService = AirTetherRuntime.ftpIngestService,
            rawPreviewExtractor = AirTetherRuntime.rawPreviewExtractor,
            photoStorage = AirTetherRuntime.photoStorage,
            cullingRepository = AirTetherRuntime.cullingRepository,
            ftpHostController = AirTetherRuntime.ftpHostController,
            ptpSessionManager = AirTetherRuntime.ptpSessionAdapter,
            ptpIngestionEvents = AirTetherRuntime.ptpSessionAdapter.ingestionEvents,
            onConnectWifiPtp = { host, port ->
                AirTetherRuntime.connectWifiPtp(host = host, port = port, autoStartLiveView = true)
            },
            googleDriveAuthManager = AirTetherRuntime.googleDriveAuthManager,
            googleDriveSyncManager = AirTetherRuntime.googleDriveSyncManager,
        )
    }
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
