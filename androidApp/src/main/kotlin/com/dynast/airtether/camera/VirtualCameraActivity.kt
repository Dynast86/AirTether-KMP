package com.dynast.airtether.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.graphics.YuvImage
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureFailure
import android.hardware.camera2.CaptureRequest
import android.media.Image
import android.media.ImageReader
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Range
import android.util.Size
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

    private val ptpServer = VirtualNikonPtpServer(
        onShutterRequested = { requestStillCapture() },
    )
    private var hasCameraPermission by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Starting Virtual Nikon PTP/IP Server...")
    private var localIp by mutableStateOf("127.0.0.1")

    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var stillImageReader: ImageReader? = null
    private var sensorOrientation: Int = 90
    private var isFrontFacing: Boolean = false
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
                                                configurePreviewTransform(this@apply, width, height)
                                                tryStartCamera()
                                            }

                                            override fun onSurfaceTextureSizeChanged(
                                                surface: SurfaceTexture,
                                                width: Int,
                                                height: Int
                                            ) {
                                                configurePreviewTransform(this@apply, width, height)
                                            }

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
                                if (!requestStillCapture()) {
                                    lifecycleScope.launch {
                                        ptpServer.captureCurrentFrame()
                                    }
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
        val characteristics = cameraManager.getCameraCharacteristics(cameraId)
        sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        isFrontFacing =
            characteristics.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
        val previewFpsRange = selectPreviewFpsRange(characteristics)

        val reader = ImageReader.newInstance(STREAM_WIDTH, STREAM_HEIGHT, ImageFormat.YUV_420_888, 2)
        reader.setOnImageAvailableListener({ ir ->
            val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            image.use { img ->
                val now = System.currentTimeMillis()
                // Allow up to ~60 fps streaming so client-side FramePacer (24~60 FPS) controls cadence
                if (now - lastFrameSentMs.get() >= MIN_LIVE_VIEW_FRAME_INTERVAL_MS) {
                    lastFrameSentMs.set(now)
                    val rotationDegrees = computeStreamRotationDegrees(sensorOrientation, isFrontFacing)
                    val encoded = yuv420ToJpeg(img, rotationDegrees = rotationDegrees)
                    if (encoded != null) {
                        ptpServer.updateLiveViewFrameAsync(encoded.jpegBytes, encoded.width, encoded.height)
                    }
                }
            }
        }, handler)
        imageReader = reader

        val stillSize = selectStillJpegSize(characteristics, MAX_STILL_LONG_EDGE_PX)
        val stillReader = ImageReader.newInstance(
            stillSize.width,
            stillSize.height,
            ImageFormat.JPEG,
            2,
        )
        stillReader.setOnImageAvailableListener({ ir ->
            val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            image.use { img ->
                val buffer = img.planes.firstOrNull()?.buffer ?: return@use
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                if (bytes.size >= 2) {
                    ptpServer.captureCurrentFrameAsync(bytes)
                }
            }
        }, handler)
        stillImageReader = stillReader

        configurePreviewTransform(textureView, textureView.width, textureView.height)

        runCatching {
            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        createCaptureSession(camera, textureView, reader, stillReader, previewFpsRange, handler)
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
        stillReader: ImageReader,
        previewFpsRange: Range<Int>?,
        handler: Handler,
    ) {
        val surfaceTexture = textureView.surfaceTexture ?: return
        surfaceTexture.setDefaultBufferSize(STREAM_WIDTH, STREAM_HEIGHT)
        configurePreviewTransform(textureView, textureView.width, textureView.height)
        val previewSurface = Surface(surfaceTexture)
        val targets = listOf(previewSurface, reader.surface, stillReader.surface)

        try {
            val requestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                addTarget(reader.surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                if (previewFpsRange != null) {
                    set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, previewFpsRange)
                }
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

    private fun requestStillCapture(): Boolean {
        val camera = cameraDevice ?: return false
        val session = captureSession ?: return false
        val stillSurface = stillImageReader?.surface ?: return false
        val handler = cameraHandler ?: return false

        return runCatching {
            val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(stillSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                set(CaptureRequest.JPEG_QUALITY, STILL_JPEG_QUALITY)
                set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation())
            }
            session.capture(
                captureBuilder.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureFailed(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        failure: CaptureFailure,
                    ) {
                        // 스틸 캡처 실패 시 최신 라이브뷰 프레임으로 폴백
                        ptpServer.captureCurrentFrameAsync()
                    }
                },
                handler,
            )
            true
        }.getOrDefault(false)
    }

    private fun selectStillJpegSize(
        characteristics: CameraCharacteristics,
        maxLongEdge: Int,
    ): Size {
        val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val sizes = map?.getOutputSizes(ImageFormat.JPEG).orEmpty()
        if (sizes.isEmpty()) return Size(1920, 1080)

        val capped = sizes.filter { maxOf(it.width, it.height) <= maxLongEdge }
        return if (capped.isNotEmpty()) {
            capped.maxByOrNull { it.width.toLong() * it.height.toLong() } ?: Size(1920, 1080)
        } else {
            sizes.minByOrNull { it.width.toLong() * it.height.toLong() } ?: Size(1920, 1080)
        }
    }

    @Suppress("DEPRECATION")
    private fun computeJpegOrientation(): Int {
        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            windowManager.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
        val deviceDegrees = when (rotation) {
            Surface.ROTATION_0 -> 0
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (isFrontFacing) {
            (sensorOrientation + deviceDegrees) % 360
        } else {
            (sensorOrientation - deviceDegrees + 360) % 360
        }
    }

    private fun stopCamera() {
        try { captureSession?.close() } catch (_: Exception) {}
        captureSession = null
        try { cameraDevice?.close() } catch (_: Exception) {}
        cameraDevice = null
        try { imageReader?.close() } catch (_: Exception) {}
        imageReader = null
        try { stillImageReader?.close() } catch (_: Exception) {}
        stillImageReader = null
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

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            windowManager.defaultDisplay.rotation
        }

    private fun computeStreamRotationDegrees(
        sensorOrientation: Int,
        isFrontFacing: Boolean,
    ): Int {
        val displayDegrees = when (currentDisplayRotation()) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (isFrontFacing) {
            (sensorOrientation + displayDegrees) % 360
        } else {
            (sensorOrientation - displayDegrees + 360) % 360
        }
    }

    private fun configurePreviewTransform(
        textureView: TextureView,
        viewWidth: Int,
        viewHeight: Int,
    ) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val rotation = currentDisplayRotation()
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = RectF(0f, 0f, STREAM_HEIGHT.toFloat(), STREAM_WIDTH.toFloat())
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        when (rotation) {
            Surface.ROTATION_90, Surface.ROTATION_270 -> {
                bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
                matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
                val scale = maxOf(
                    viewHeight.toFloat() / STREAM_HEIGHT,
                    viewWidth.toFloat() / STREAM_WIDTH,
                )
                matrix.postScale(scale, scale, centerX, centerY)
                matrix.postRotate(90f * (rotation - 2), centerX, centerY)
            }

            Surface.ROTATION_180 -> {
                matrix.postRotate(180f, centerX, centerY)
            }

            else -> {
                val scaleX = viewWidth.toFloat() / STREAM_HEIGHT.toFloat()
                val scaleY = viewHeight.toFloat() / STREAM_WIDTH.toFloat()
                val scale = maxOf(scaleX, scaleY)
                matrix.setScale(
                    (STREAM_HEIGHT * scale) / viewWidth,
                    (STREAM_WIDTH * scale) / viewHeight,
                    centerX,
                    centerY,
                )
            }
        }

        textureView.post {
            textureView.setTransform(matrix)
        }
    }

    private data class EncodedFrame(
        val jpegBytes: ByteArray,
        val width: Int,
        val height: Int,
    )

    private fun yuv420ToJpeg(
        image: Image,
        rotationDegrees: Int = 0,
        quality: Int = 75,
    ): EncodedFrame? {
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

            val rotatedNv21: ByteArray
            val outWidth: Int
            val outHeight: Int
            when (rotationDegrees % 360) {
                90 -> {
                    rotatedNv21 = rotateNv21Clockwise90(nv21, width, height)
                    outWidth = height
                    outHeight = width
                }

                180 -> {
                    rotatedNv21 = rotateNv21Clockwise180(nv21, width, height)
                    outWidth = width
                    outHeight = height
                }

                270 -> {
                    rotatedNv21 = rotateNv21Clockwise270(nv21, width, height)
                    outWidth = height
                    outHeight = width
                }

                else -> {
                    rotatedNv21 = nv21
                    outWidth = width
                    outHeight = height
                }
            }

            val yuvImage = YuvImage(rotatedNv21, ImageFormat.NV21, outWidth, outHeight, null)
            val out = ByteArrayOutputStream()
            yuvImage.compressToJpeg(Rect(0, 0, outWidth, outHeight), quality, out)
            EncodedFrame(jpegBytes = out.toByteArray(), width = outWidth, height = outHeight)
        }.getOrNull()
    }

    private fun selectPreviewFpsRange(characteristics: CameraCharacteristics): Range<Int>? {
        val ranges = characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?: return null
        // Prefer ranges with upper bound up to 60fps and highest upper bound, then highest lower bound
        return ranges
            .filter { it.upper <= MAX_PREVIEW_FPS }
            .maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
            ?: ranges.maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
    }

    private fun rotateNv21Clockwise90(src: ByteArray, width: Int, height: Int): ByteArray {
        val dst = ByteArray(src.size)
        val ySize = width * height
        for (y in 0 until height) {
            val dstCol = height - 1 - y
            val srcRowOffset = y * width
            for (x in 0 until width) {
                dst[x * height + dstCol] = src[srcRowOffset + x]
            }
        }
        val cw = width / 2
        val ch = height / 2
        for (cy in 0 until ch) {
            val dstCol = ch - 1 - cy
            val srcRowOffset = ySize + cy * width
            for (cx in 0 until cw) {
                val srcIdx = srcRowOffset + cx * 2
                val dstIdx = ySize + (cx * ch + dstCol) * 2
                dst[dstIdx] = src[srcIdx]
                dst[dstIdx + 1] = src[srcIdx + 1]
            }
        }
        return dst
    }

    private fun rotateNv21Clockwise180(src: ByteArray, width: Int, height: Int): ByteArray {
        val dst = ByteArray(src.size)
        val ySize = width * height
        for (y in 0 until height) {
            val srcRowOffset = y * width
            val dstRowOffset = (height - 1 - y) * width
            for (x in 0 until width) {
                dst[dstRowOffset + (width - 1 - x)] = src[srcRowOffset + x]
            }
        }
        val cw = width / 2
        val ch = height / 2
        for (cy in 0 until ch) {
            val srcRowOffset = ySize + cy * width
            val dstRowOffset = ySize + (ch - 1 - cy) * width
            for (cx in 0 until cw) {
                val srcIdx = srcRowOffset + cx * 2
                val dstIdx = dstRowOffset + (cw - 1 - cx) * 2
                dst[dstIdx] = src[srcIdx]
                dst[dstIdx + 1] = src[srcIdx + 1]
            }
        }
        return dst
    }

    private fun rotateNv21Clockwise270(src: ByteArray, width: Int, height: Int): ByteArray {
        val dst = ByteArray(src.size)
        val ySize = width * height
        for (y in 0 until height) {
            val srcRowOffset = y * width
            for (x in 0 until width) {
                dst[(width - 1 - x) * height + y] = src[srcRowOffset + x]
            }
        }
        val cw = width / 2
        val ch = height / 2
        for (cy in 0 until ch) {
            val srcRowOffset = ySize + cy * width
            for (cx in 0 until cw) {
                val srcIdx = srcRowOffset + cx * 2
                val dstIdx = ySize + ((cw - 1 - cx) * ch + cy) * 2
                dst[dstIdx] = src[srcIdx]
                dst[dstIdx + 1] = src[srcIdx + 1]
            }
        }
        return dst
    }

    companion object {
        private const val STREAM_WIDTH = 960
        private const val STREAM_HEIGHT = 540
        private const val MAX_STILL_LONG_EDGE_PX = 2560
        private const val STILL_JPEG_QUALITY: Byte = 90
        private const val MAX_PREVIEW_FPS = 60
        private const val MIN_LIVE_VIEW_FRAME_INTERVAL_MS = 16L
    }
}
