package com.dynast.airtether.core.nikonptp.transport

import com.dynast.airtether.core.nikonptp.parser.LiveViewHeaderParser
import com.dynast.airtether.core.nikonptp.protocol.PtpCommandPacket
import com.dynast.airtether.core.nikonptp.protocol.PtpConstants
import com.dynast.airtether.core.nikonptp.protocol.PtpDataPacket
import com.dynast.airtether.core.nikonptp.protocol.PtpEventPacket
import com.dynast.airtether.core.nikonptp.protocol.PtpPacketSerializer
import com.dynast.airtether.core.nikonptp.protocol.PtpResponsePacket
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.InetSocketAddress
import io.ktor.network.sockets.ServerSocket
import io.ktor.network.sockets.Socket
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.readFully
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lightweight KMP Virtual Nikon PTP/IP Server (default Port 15740) for testing LiveView and
 * remote shutter ingestion without a physical Nikon camera body (e.g., Phone -> Desktop/Tablet).
 *
 * Speaks the exact Little-Endian PTP container framing expected by [TcpIpPtpTransport] and
 * [com.dynast.airtether.core.nikonptp.session.NikonSessionManager].
 */
class VirtualNikonPtpServer(
    private val bindHost: String = "0.0.0.0",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onShutterRequested: (() -> Boolean)? = null,
) {
    private data class LiveFrameSnapshot(
        val jpegBytes: ByteArray,
        val width: Int,
        val height: Int,
    )

    private data class CapturedObject(
        val fileName: String,
        val jpegBytes: ByteArray,
    )

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val stateMutex = Mutex()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _connectedClients = MutableStateFlow(0)
    val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _servedFrames = MutableStateFlow(0L)
    val servedFrames: StateFlow<Long> = _servedFrames.asStateFlow()

    var boundPort: Int? = null
        private set

    private var selectorManager: SelectorManager? = null
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private var latestFrame: LiveFrameSnapshot? = null
    private var nextObjectHandle: UInt = 0x1000u
    private val pendingEvents = ArrayDeque<PtpEventPacket>()
    private val capturedObjects = LinkedHashMap<UInt, CapturedObject>()

    suspend fun start(port: Int = PtpConstants.PTP_IP_DEFAULT_PORT): Result<Int> = runCatching {
        if (_isRunning.value) {
            return@runCatching boundPort ?: port
        }
        val selector = SelectorManager(ioDispatcher)
        val server = aSocket(selector).tcp().bind(InetSocketAddress(bindHost, port))
        val actualPort = (server.localAddress as? InetSocketAddress)?.port ?: port

        selectorManager = selector
        serverSocket = server
        boundPort = actualPort
        _isRunning.value = true

        acceptJob = scope.launch {
            while (isActive) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
        actualPort
    }.onFailure {
        stop()
    }

    suspend fun stop() {
        withContext(ioDispatcher) {
            _isRunning.value = false
            try { serverSocket?.close() } catch (_: Exception) {}
            try { selectorManager?.close() } catch (_: Exception) {}
            acceptJob?.cancelAndJoin()
            acceptJob = null
            serverSocket = null
            selectorManager = null
            boundPort = null
            _connectedClients.value = 0
        }
    }

    /**
     * Asynchronously stops the server on its internal [ioDispatcher] scope so lifecycle
     * callbacks (e.g., Activity `onDestroy`) do not cancel shutdown prematurely.
     */
    fun stopAsync() {
        scope.launch {
            stop()
        }
    }

    /**
     * Updates the latest JPEG frame produced by a camera preview (e.g., Android Camera2).
     */
    suspend fun updateLiveViewFrame(jpegBytes: ByteArray, width: Int, height: Int) {
        if (jpegBytes.size < 2) return
        stateMutex.withLock {
            latestFrame = LiveFrameSnapshot(jpegBytes = jpegBytes, width = width, height = height)
        }
    }

    /**
     * Dispatches a LiveView frame update on the server's internal [ioDispatcher] scope.
     */
    fun updateLiveViewFrameAsync(jpegBytes: ByteArray, width: Int, height: Int) {
        if (jpegBytes.size < 2) return
        scope.launch {
            updateLiveViewFrame(jpegBytes, width, height)
        }
    }

    /**
     * Captures the current preview frame (or explicit JPEG) and enqueues an ObjectAdded event
     * so connected clients pull it into the filmstrip.
     */
    suspend fun captureCurrentFrame(overrideJpegBytes: ByteArray? = null): UInt? {
        return stateMutex.withLock {
            val bytes = overrideJpegBytes ?: latestFrame?.jpegBytes ?: return@withLock null
            val handle = ++nextObjectHandle
            val seq = (handle - 0x1000u).toString().padStart(4, '0')
            capturedObjects[handle] = CapturedObject(
                fileName = "PHONE_$seq.JPG",
                jpegBytes = bytes,
            )
            // Keep bounded memory for long test sessions
            if (capturedObjects.size > 20) {
                val oldestKey = capturedObjects.keys.firstOrNull()
                if (oldestKey != null) capturedObjects.remove(oldestKey)
            }
            pendingEvents.addLast(
                PtpEventPacket(
                    eventCode = PtpConstants.EVT_NIKON_OBJECT_ADDED_IN_SDRAM,
                    parameter = handle,
                )
            )
            handle
        }
    }

    /**
     * Dispatches a capture publication on the server's internal [ioDispatcher] scope
     * (e.g., from an Android Camera2 `ImageReader` callback thread).
     */
    fun captureCurrentFrameAsync(overrideJpegBytes: ByteArray? = null) {
        if (overrideJpegBytes != null && overrideJpegBytes.size < 2) return
        scope.launch {
            captureCurrentFrame(overrideJpegBytes)
        }
    }

    private suspend fun handleClient(socket: Socket) {
        _connectedClients.update { it + 1 }
        try {
            val readChannel = socket.openReadChannel()
            val writeChannel = socket.openWriteChannel(autoFlush = true)
            while (scope.isActive && _isRunning.value) {
                val container = runCatching { readNextContainer(readChannel) }.getOrNull() ?: break
                val command = runCatching { PtpPacketSerializer.decodeCommand(container) }.getOrNull() ?: continue
                handleCommand(command, writeChannel)
            }
        } catch (_: Throwable) {
            // Client disconnected
        } finally {
            try { socket.close() } catch (_: Exception) {}
            _connectedClients.update { (it - 1).coerceAtLeast(0) }
        }
    }

    private suspend fun handleCommand(command: PtpCommandPacket, writeChannel: ByteWriteChannel) {
        when (command.opCode) {
            PtpConstants.OP_GET_DEVICE_INFO -> {
                sendDataAndOk(writeChannel, command.opCode, command.transactionId, ByteArray(16))
            }

            PtpConstants.OP_GET_DEVICE_PROP_VALUE -> {
                sendDataAndOk(writeChannel, command.opCode, command.transactionId, byteArrayOf(0x02))
            }

            PtpConstants.OP_OPEN_SESSION,
            PtpConstants.OP_CLOSE_SESSION,
            PtpConstants.OP_NIKON_START_LIVE_VIEW,
            PtpConstants.OP_NIKON_END_LIVE_VIEW,
            PtpConstants.OP_NIKON_DEVICE_READY,
            PtpConstants.OP_NIKON_SET_TOUCH_AF_AREA,
            PtpConstants.OP_NIKON_MF_DRIVE -> {
                sendResponse(writeChannel, PtpConstants.RES_OK, command.transactionId)
            }

            PtpConstants.OP_NIKON_GET_LIVE_VIEW_IMAGE -> {
                val snapshot = stateMutex.withLock { latestFrame }
                if (snapshot == null) {
                    sendResponse(writeChannel, PtpConstants.RES_DEVICE_BUSY, command.transactionId)
                } else {
                    val payload = LiveViewHeaderParser.buildLiveViewPayload(
                        jpegBytes = snapshot.jpegBytes,
                        width = snapshot.width,
                        height = snapshot.height,
                    )
                    sendDataAndOk(writeChannel, command.opCode, command.transactionId, payload)
                    _servedFrames.update { it + 1L }
                }
            }

            PtpConstants.OP_NIKON_INITIATE_CAPTURE_REC_IN_SDRAM,
            PtpConstants.OP_INITIATE_CAPTURE,
            PtpConstants.OP_NIKON_INITIATE_CAPTURE_REC_IN_MEDIA -> {
                val handledAsync = runCatching { onShutterRequested?.invoke() == true }.getOrDefault(false)
                if (!handledAsync) {
                    captureCurrentFrame()
                }
                sendResponse(writeChannel, PtpConstants.RES_OK, command.transactionId)
            }

            PtpConstants.OP_NIKON_GET_EVENT -> {
                val drained = stateMutex.withLock {
                    val list = pendingEvents.toList()
                    pendingEvents.clear()
                    list
                }
                val payload = PtpPacketSerializer.encodeNikonGetEventPayload(drained)
                sendDataAndOk(writeChannel, command.opCode, command.transactionId, payload)
            }

            PtpConstants.OP_GET_OBJECT_INFO -> {
                val handle = command.params.firstOrNull() ?: 0u
                val obj = stateMutex.withLock { capturedObjects[handle] }
                if (obj == null) {
                    sendResponse(writeChannel, PtpConstants.RES_GENERAL_ERROR, command.transactionId)
                } else {
                    val infoBytes = encodeMinimalObjectInfo(obj.fileName, obj.jpegBytes.size)
                    sendDataAndOk(writeChannel, command.opCode, command.transactionId, infoBytes)
                }
            }

            PtpConstants.OP_GET_OBJECT -> {
                val handle = command.params.firstOrNull() ?: 0u
                val obj = stateMutex.withLock { capturedObjects[handle] }
                if (obj == null) {
                    sendResponse(writeChannel, PtpConstants.RES_GENERAL_ERROR, command.transactionId)
                } else {
                    sendDataAndOk(writeChannel, command.opCode, command.transactionId, obj.jpegBytes)
                }
            }

            else -> {
                sendResponse(writeChannel, PtpConstants.RES_OPERATION_NOT_SUPPORTED, command.transactionId)
            }
        }
    }

    private suspend fun sendDataAndOk(
        writeChannel: ByteWriteChannel,
        opCode: UShort,
        transactionId: UInt,
        payload: ByteArray,
    ) {
        val dataBytes = PtpDataPacket(
            opCode = opCode,
            transactionId = transactionId,
            payload = payload,
        ).toLittleEndianBytes()
        writeChannel.writeFully(dataBytes, 0, dataBytes.size)
        sendResponse(writeChannel, PtpConstants.RES_OK, transactionId)
    }

    private suspend fun sendResponse(
        writeChannel: ByteWriteChannel,
        responseCode: UShort,
        transactionId: UInt,
    ) {
        val responseBytes = PtpPacketSerializer.encodeResponse(
            PtpResponsePacket(
                responseCode = responseCode,
                transactionId = transactionId,
            )
        )
        writeChannel.writeFully(responseBytes, 0, responseBytes.size)
        writeChannel.flush()
    }

    private suspend fun readNextContainer(channel: ByteReadChannel): ByteArray {
        val headerBytes = ByteArray(PtpConstants.PTP_CONTAINER_HEADER_SIZE)
        channel.readFully(headerBytes, 0, headerBytes.size)
        val header = PtpPacketSerializer.decodeHeader(headerBytes)
        val remaining = (header.length - PtpConstants.PTP_CONTAINER_HEADER_SIZE).coerceAtLeast(0)
        if (remaining == 0) return headerBytes
        val full = ByteArray(header.length)
        headerBytes.copyInto(full, 0, 0, headerBytes.size)
        channel.readFully(full, headerBytes.size, header.length)
        return full
    }

    private fun encodeMinimalObjectInfo(fileName: String, sizeBytes: Int): ByteArray {
        val charCount = fileName.length + 1 // including null terminator
        val total = 52 + 1 + (charCount * 2)
        val out = ByteArray(total)
        // ObjectCompressedSize at offset 8 (Little-Endian UInt32)
        out[8] = (sizeBytes and 0xFF).toByte()
        out[9] = ((sizeBytes ushr 8) and 0xFF).toByte()
        out[10] = ((sizeBytes ushr 16) and 0xFF).toByte()
        out[11] = ((sizeBytes ushr 24) and 0xFF).toByte()
        // Filename PTP String at offset 52
        out[52] = charCount.toByte()
        var pos = 53
        for (ch in fileName) {
            val code = ch.code
            out[pos++] = (code and 0xFF).toByte()
            out[pos++] = ((code ushr 8) and 0xFF).toByte()
        }
        out[pos++] = 0
        out[pos] = 0
        return out
    }
}
