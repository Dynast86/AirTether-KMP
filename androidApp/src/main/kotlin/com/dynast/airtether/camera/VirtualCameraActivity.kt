package com.dynast.airtether.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.graphics.YuvImage
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.Image
import android.media.ImageReader
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.dynast.airtether.core.nikonptp.protocol.PtpConstants
import com.dynast.airtether.core.nikonptp.transport.VirtualNikonPtpServer
import com.dynast.airtether.ui.theme.AirTetherTheme
import com.dynast.airtether.ui.theme.StudioBackground
import com.dynast.airtether.ui.theme.StudioPrimary
import com.dynast.airtether.ui.theme.StudioSecondary
import com.dynast.airtether.ui.theme.StudioSurface
import com.dynast.airtether.ui.theme.StudioTextPrimary
import com.dynast.airtether.ui.theme.StudioTextSecondary
import com.dynast.airtether.ui.util.resolveLocalIpAddress
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.material3.Surface as MaterialSurface

/**
 * Turns an Android phone into a Virtual Nikon PTP/IP Camera (Port 15740) over Wi-Fi
 * so Desktop (`:desktopApp`) or Tablet (`:androidApp`) can test real-time LiveView and
 * remote shutter photo ingestion without a physical camera body.
 */
class VirtualCameraActivity : ComponentActivity() {

    private val ptpServer = VirtualNikonPtpServer()
    private var hasCameraPermission by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Starting Virtual Nikon PTP/IP Server...")
    private var localIp by mutableStateOf("127.0.0.1")

    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewTextureView: TextureView? = null
    private val lastFrameSentMs = AtomicLong(0L)

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
            if (granted) {
                tryStartCamera()
            } else {
                statusMessage = "Camera permission is required to stream LiveView."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        localIp = resolveLocalIpAddress()
        hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        lifecycleScope.launch {
            val result = ptpServer.start(PtpConstants.PTP_IP_DEFAULT_PORT)
            statusMessage = if (result.isSuccess) {
                "Ready! Connect Desktop/Tablet via Wi-Fi PTP to $localIp:${result.getOrNull()}"
            } else {
                "Failed to start PTP/IP server: ${result.exceptionOrNull()?.message}"
            }
        }

        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        setContent {
            AirTetherTheme {
                val isRunning by ptpServer.isRunning.collectAsState()
                val clients by ptpServer.connectedClients.collectAsState()
                val servedFrames by ptpServer.servedFrames.collectAsState()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(StudioBackground)
                        .safeDrawingPadding()
                ) {
                    if (hasCameraPermission) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    previewTextureView = this
                                    surfaceTextureListener =
                                        object : TextureView.SurfaceTextureListener {
                                            override fun onSurfaceTextureAvailable(
                                                surface: SurfaceTexture,
                                                width: Int,
                                                height: Int
                                            ) {
                                                tryStartCamera()
                                            }

                                            override fun onSurfaceTextureSizeChanged(
                                                surface: SurfaceTexture,
                                                width: Int,
                                                height: Int
                                            ) = Unit

                                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                                stopCamera()
                                                return true
                                            }

                                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) =
                                                Unit
                                        }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Top Status Overlay
                    MaterialSurface(
                        color = StudioSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "VIRTUAL NIKON CAMERA (Wi-Fi PTP/IP)",
                                color = StudioSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "$localIp : ${ptpServer.boundPort ?: PtpConstants.PTP_IP_DEFAULT_PORT}",
                                color = StudioTextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (isRunning) {
                                    "Clients: $clients  •  Frames Served: $servedFrames"
                                } else {
                                    statusMessage
                                },
                                color = StudioTextSecondary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Bottom Controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(
                            12.dp,
                            Alignment.CenterHorizontally
                        )
                    ) {
                        Button(
                            onClick = {
                                lifecycleScope.launch {
                                    ptpServer.captureCurrentFrame()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioPrimary,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Capture & Send Shot", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { finish() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Close", color = StudioTextPrimary)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        stopCamera()
        ptpServer.stopAsync()
        super.onDestroy()
    }

    @SuppressLint("MissingPermission")
    private fun tryStartCamera() {
        if (!hasCameraPermission) return
        val textureView = previewTextureView ?: return
        if (!textureView.isAvailable) return
        if (cameraDevice != null) return

        val thread = HandlerThread("VirtualCamera2").apply { start() }
        val handler = Handler(thread.looper)
        cameraThread = thread
        cameraHandler = handler

        val cameraManager = ContextCompat.getSystemService(this, CameraManager::class.java) ?: return
        val cameraId = selectCameraId(cameraManager) ?: run {
            statusMessage = "No camera found on this device."
            return
        }

        val streamWidth = 960
        val streamHeight = 540
        val reader = ImageReader.newInstance(streamWidth, streamHeight, ImageFormat.YUV_420_888, 2)
        reader.setOnImageAvailableListener({ ir ->
            val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            image.use { image ->
                val now = System.currentTimeMillis()
                // Cap encoding rate to ~25 fps for low-latency Wi-Fi streaming
                if (now - lastFrameSentMs.get() >= 40L) {
                    lastFrameSentMs.set(now)
                    val jpeg = yuv420ToJpeg(image)
                    if (jpeg != null) {
                        val w = image.width
                        val h = image.height
                        ptpServer.updateLiveViewFrameAsync(jpeg, w, h)
                    }
                }
            }
        }, handler)
        imageReader = reader

        runCatching {
            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        createCaptureSession(camera, textureView, reader, handler)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        cameraDevice = null
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        cameraDevice = null
                        statusMessage = "Camera error: $error"
                    }
                },
                handler,
            )
        }.onFailure {
            statusMessage = "Failed to open camera: ${it.message}"
        }
    }

    @Suppress("DEPRECATION")
    private fun createCaptureSession(
        camera: CameraDevice,
        textureView: TextureView,
        reader: ImageReader,
        handler: Handler,
    ) {
        val surfaceTexture = textureView.surfaceTexture ?: return
        surfaceTexture.setDefaultBufferSize(960, 540)
        val previewSurface = Surface(surfaceTexture)
        val targets = listOf(previewSurface, reader.surface)

        try {
            val requestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                addTarget(reader.surface)
            }
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                targets,
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        try {
                            session.setRepeatingRequest(requestBuilder.build(), null, handler)
                        } catch (_: Exception) {
                            // 카메라 세션 종료 중 발생하는 요청 실패 무시
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        statusMessage = "Camera preview configuration failed."
                    }
                },
                handler,
            )
        } catch (_: Exception) {
            statusMessage = "Failed to configure camera preview."
        }
    }

    private fun stopCamera() {
        try { captureSession?.close() } catch (_: Exception) {}
        captureSession = null
        try { cameraDevice?.close() } catch (_: Exception) {}
        cameraDevice = null
        try { imageReader?.close() } catch (_: Exception) {}
        imageReader = null
        cameraThread?.quitSafely()
        cameraThread = null
        cameraHandler = null
    }

    private fun selectCameraId(manager: CameraManager): String? {
        val ids = manager.cameraIdList
        return ids.firstOrNull { id ->
            val facing = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
            facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: ids.firstOrNull()
    }

    private fun yuv420ToJpeg(image: Image, quality: Int = 75): ByteArray? {
        return runCatching {
            val width = image.width
            val height = image.height
            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]

            val nv21 = ByteArray(width * height * 3 / 2)
            val yBuf = yPlane.buffer
            val yRowStride = yPlane.rowStride
            val yPixelStride = yPlane.pixelStride
            var pos = 0
            for (row in 0 until height) {
                val rowOffset = row * yRowStride
                if (yPixelStride == 1) {
                    yBuf.position(rowOffset)
                    yBuf.get(nv21, pos, width)
                    pos += width
                } else {
                    for (col in 0 until width) {
                        nv21[pos++] = yBuf[rowOffset + col * yPixelStride]
                    }
                }
            }

            val vBuf = vPlane.buffer
            val uBuf = uPlane.buffer
            val uvRowStride = vPlane.rowStride
            val uvPixelStride = vPlane.pixelStride
            val chromaHeight = height / 2
            val chromaWidth = width / 2
            for (row in 0 until chromaHeight) {
                val rowOffset = row * uvRowStride
                for (col in 0 until chromaWidth) {
                    val idx = rowOffset + col * uvPixelStride
                    nv21[pos++] = vBuf[idx]
                    nv21[pos++] = uBuf[idx]
                }
            }

            val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
            val out = ByteArrayOutputStream()
            yuvImage.compressToJpeg(Rect(0, 0, width, height), quality, out)
            out.toByteArray()
        }.getOrNull()
    }
}
