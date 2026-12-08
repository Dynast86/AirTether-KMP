package com.dynast.airtether.di

import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager
import com.dynast.airtether.core.nikonptp.session.NikonSessionManager
import com.dynast.airtether.core.nikonptp.transport.MockPtpTransport
import com.dynast.airtether.culling.createPlatformCullingRepository
import com.dynast.airtether.domain.port.CullingRepository
import com.dynast.airtether.domain.port.IngestService
import com.dynast.airtether.domain.port.PhotoStorage
import com.dynast.airtether.domain.port.PtpSessionManager
import com.dynast.airtether.domain.port.RawPreviewExtractor
import com.dynast.airtether.domain.port.createPlatformPhotoStorage
import com.dynast.airtether.ingest.FtpHostController
import com.dynast.airtether.ingest.FtpIngestService
import com.dynast.airtether.ingest.NikonPtpSessionAdapter
import com.dynast.airtether.ingest.PtpConnectionController
import com.dynast.airtether.ingest.createPlatformFtpHostController
import com.dynast.airtether.raw.FastRawPreviewExtractor
import com.dynast.airtether.ui.util.resolveLocalIpAddress
import com.dynast.airtether.viewmodel.TetheringViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

private val RUNTIME_SCOPE_QUALIFIER = named("AirTetherRuntimeScope")

val storageModule: Module = module {
    single<PhotoStorage> { createPlatformPhotoStorage() }
    single<CullingRepository> { createPlatformCullingRepository() }
    single<RawPreviewExtractor> { FastRawPreviewExtractor() }
}

val ingestModule: Module = module {
    single {
        FtpIngestService(
            photoStorage = get(),
            advertisedHost = resolveLocalIpAddress(),
            hostProvider = ::resolveLocalIpAddress,
        )
    } bind IngestService::class

    single<FtpHostController> { createPlatformFtpHostController(get<FtpIngestService>()) }
}

val ptpModule: Module = module {
    single<CoroutineScope>(RUNTIME_SCOPE_QUALIFIER) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    single {
        NikonSessionManager(
            transport = MockPtpTransport(),
            scope = get(RUNTIME_SCOPE_QUALIFIER),
        )
    }

    single {
        NikonPtpSessionAdapter(
            sessionManager = get(),
            photoStorage = get(),
            scope = get(RUNTIME_SCOPE_QUALIFIER),
        )
    } bind PtpSessionManager::class

    single { PtpConnectionController(sessionManager = get()) }
}

val driveModule: Module = module {
    single { GoogleDriveAuthManager() }
    single {
        GoogleDriveSyncManager(
            authManager = get(),
            scope = get(RUNTIME_SCOPE_QUALIFIER),
        )
    }
}

val viewModelModule: Module = module {
    viewModel {
        val ptpAdapter = get<NikonPtpSessionAdapter>()
        val ptpController = get<PtpConnectionController>()
        TetheringViewModel(
            autoSimulateInitialTransfer = false,
            seedMockItems = false,
            ingestService = get(),
            rawPreviewExtractor = get(),
            photoStorage = get(),
            cullingRepository = get(),
            ftpHostController = get(),
            ptpSessionManager = ptpAdapter,
            ptpIngestionEvents = ptpAdapter.ingestionEvents,
            onConnectWifiPtp = { host, port ->
                ptpController.connectWifiPtp(host = host, port = port, autoStartLiveView = true)
            },
            googleDriveAuthManager = get(),
            googleDriveSyncManager = get(),
        )
    }
}

val airTetherKoinModules: List<Module> = listOf(
    storageModule,
    ingestModule,
    ptpModule,
    driveModule,
    viewModelModule,
)

/**
 * Starts Koin once for the current process/runtime in a multiplatform-safe, idempotent manner.
 */
fun initAirTetherKoin(appDeclaration: KoinAppDeclaration = {}) {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin {
        appDeclaration()
        modules(airTetherKoinModules)
    }
}
