package com.dynast.airtether

import android.app.Application
import com.dynast.airtether.core.googledrive.config.AndroidGoogleOAuthContext
import com.dynast.airtether.di.initAirTetherKoin
import com.dynast.airtether.domain.port.AndroidStorageContextHolder
import com.dynast.airtether.ingest.AndroidFtpServiceBridge
import com.dynast.airtether.service.AirTetherFtpService
import org.koin.android.ext.koin.androidContext

class AirTetherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val appCtx = applicationContext
        AndroidStorageContextHolder.appContext = appCtx
        AndroidGoogleOAuthContext.appContext = appCtx
        AndroidGoogleOAuthContext.configuredClientId =
            getString(R.string.google_oauth_android_client_id).trim()
        AndroidFtpServiceBridge.onStartService = { port ->
            AirTetherFtpService.start(appCtx, port)
        }
        AndroidFtpServiceBridge.onStopService = {
            AirTetherFtpService.stop(appCtx)
        }

        initAirTetherKoin {
            androidContext(this@AirTetherApplication)
        }
    }
}
