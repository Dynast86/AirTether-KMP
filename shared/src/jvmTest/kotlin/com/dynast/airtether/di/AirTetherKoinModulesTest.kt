package com.dynast.airtether.di

import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager
import com.dynast.airtether.core.nikonptp.session.NikonSessionManager
import com.dynast.airtether.domain.port.CullingRepository
import com.dynast.airtether.domain.port.IngestService
import com.dynast.airtether.domain.port.PhotoStorage
import com.dynast.airtether.domain.port.PtpSessionManager
import com.dynast.airtether.domain.port.RawPreviewExtractor
import com.dynast.airtether.ingest.FtpHostController
import com.dynast.airtether.ingest.FtpIngestService
import com.dynast.airtether.ingest.NikonPtpSessionAdapter
import com.dynast.airtether.ingest.PtpConnectionController
import com.dynast.airtether.viewmodel.TetheringViewModel
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import org.koin.core.context.stopKoin
import org.koin.dsl.koinApplication
import org.koin.mp.KoinPlatformTools

class AirTetherKoinModulesTest {

    @Test
    fun allKoinModulesResolveDependenciesWithoutMissingBindings() {
        val tempHome = Files.createTempDirectory("airtether-koin-test")
        val previousHome = System.getProperty("user.home")
        System.setProperty("user.home", tempHome.toAbsolutePath().toString())
        try {
            val app = koinApplication {
                modules(airTetherKoinModules)
            }
            val koin = app.koin

            val storage = koin.get<PhotoStorage>()
            val culling = koin.get<CullingRepository>()
            val extractor = koin.get<RawPreviewExtractor>()
            val ftpService = koin.get<FtpIngestService>()
            val ingestService = koin.get<IngestService>()
            val hostController = koin.get<FtpHostController>()
            val sessionManager = koin.get<NikonSessionManager>()
            val ptpAdapter = koin.get<NikonPtpSessionAdapter>()
            val ptpSessionManager = koin.get<PtpSessionManager>()
            val ptpController = koin.get<PtpConnectionController>()
            val driveAuth = koin.get<GoogleDriveAuthManager>()
            val driveSync = koin.get<GoogleDriveSyncManager>()
            val viewModel = koin.get<TetheringViewModel>()

            assertNotNull(storage)
            assertNotNull(culling)
            assertNotNull(extractor)
            assertSame(ftpService, ingestService)
            assertNotNull(hostController)
            assertNotNull(sessionManager)
            assertSame(ptpAdapter, ptpSessionManager)
            assertNotNull(ptpController)
            assertNotNull(driveAuth)
            assertNotNull(driveSync)
            assertNotNull(viewModel)
            assertFalse(viewModel.uiState.value.hasMockItems)

            app.close()
        } finally {
            if (previousHome != null) {
                System.setProperty("user.home", previousHome)
            }
            tempHome.toFile().deleteRecursively()
        }
    }

    @Test
    fun initAirTetherKoinIsIdempotentAcrossRepeatedCalls() {
        val tempHome = Files.createTempDirectory("airtether-koin-init-test")
        val previousHome = System.getProperty("user.home")
        System.setProperty("user.home", tempHome.toAbsolutePath().toString())
        stopKoin()
        try {
            initAirTetherKoin()
            val firstInstance = KoinPlatformTools.defaultContext().get()
            initAirTetherKoin()
            val secondInstance = KoinPlatformTools.defaultContext().get()

            assertSame(firstInstance, secondInstance)
            assertNotNull(firstInstance.get<TetheringViewModel>())
        } finally {
            stopKoin()
            if (previousHome != null) {
                System.setProperty("user.home", previousHome)
            }
            tempHome.toFile().deleteRecursively()
        }
    }
}
