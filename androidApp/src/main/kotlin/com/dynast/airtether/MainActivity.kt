package com.dynast.airtether

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.dynast.airtether.core.googledrive.auth.AndroidGoogleOAuthBridge
import com.dynast.airtether.core.googledrive.config.AndroidGoogleOAuthContext
import com.dynast.airtether.domain.port.AndroidStorageContextHolder
import com.dynast.airtether.ingest.AirTetherRuntime
import com.dynast.airtether.ingest.AndroidFtpServiceBridge
import com.dynast.airtether.service.AirTetherFtpService
import com.dynast.airtether.usb.AndroidUsbPtpMonitor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var usbPtpMonitor: AndroidUsbPtpMonitor? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appCtx = applicationContext
        AndroidStorageContextHolder.appContext = appCtx
        AndroidGoogleOAuthContext.appContext = appCtx
        AndroidGoogleOAuthContext.configuredClientId =
            getString(R.string.google_oauth_android_client_id).trim()
        AndroidGoogleOAuthBridge.handleRedirectIntent(intent)

        AndroidFtpServiceBridge.onStartService = { port ->
            AirTetherFtpService.start(appCtx, port)
        }
        AndroidFtpServiceBridge.onStopService = {
            AirTetherFtpService.stop(appCtx)
        }

        usbPtpMonitor = AndroidUsbPtpMonitor(
            context = appCtx,
            onUsbTransportReady = { usbTransport, _ ->
                lifecycleScope.launch {
                    AirTetherRuntime.attachUsbPtpTransport(
                        transport = usbTransport,
                        autoStartLiveView = false,
                    )
                }
            },
            onUsbDeviceDetached = {
                lifecycleScope.launch {
                    AirTetherRuntime.detachUsbPtpTransport()
                }
            },
        ).also { it.startMonitoring() }

        requestNotificationPermissionIfNeeded()

        setContent {
            App(
                onOpenVirtualCamera = {
                    startActivity(
                        Intent(
                            this@MainActivity,
                            com.dynast.airtether.camera.VirtualCameraActivity::class.java,
                        )
                    )
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AndroidGoogleOAuthBridge.handleRedirectIntent(intent)
    }

    override fun onDestroy() {
        usbPtpMonitor?.stopMonitoring()
        usbPtpMonitor = null
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}