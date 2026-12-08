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
import com.dynast.airtether.di.initAirTetherKoin
import com.dynast.airtether.ingest.PtpConnectionController
import com.dynast.airtether.usb.AndroidUsbPtpMonitor
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext

class MainActivity : ComponentActivity() {

    private val ptpConnectionController: PtpConnectionController by inject()
    private var usbPtpMonitor: AndroidUsbPtpMonitor? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        initAirTetherKoin {
            androidContext(applicationContext)
        }
        AndroidGoogleOAuthBridge.handleRedirectIntent(intent)

        usbPtpMonitor = AndroidUsbPtpMonitor(
            context = applicationContext,
            onUsbTransportReady = { usbTransport, _ ->
                lifecycleScope.launch {
                    ptpConnectionController.attachUsbPtpTransport(
                        transport = usbTransport,
                        autoStartLiveView = false,
                    )
                }
            },
            onUsbDeviceDetached = {
                lifecycleScope.launch {
                    ptpConnectionController.detachUsbPtpTransport()
                }
            },
        ).also { it.startMonitoring() }

        requestNotificationPermissionIfNeeded()

        setContent {
            App {
                startActivity(
                    Intent(
                        this@MainActivity,
                        com.dynast.airtether.camera.VirtualCameraActivity::class.java,
                    ),
                )
            }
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
    AirTetherPreviewContent()
}
