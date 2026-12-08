package com.dynast.airtether.ingest

import com.dynast.airtether.domain.port.IngestService
import com.dynast.airtether.domain.port.PhotoStorage
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.viewmodel.IngestionEvent
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.InetSocketAddress
import io.ktor.network.sockets.ServerSocket
import io.ktor.network.sockets.Socket
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.readAvailable
import io.ktor.utils.io.readLineStrict
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Lightweight KMP FTP listener (default Port 2121) built on Ktor Sockets.
 * Supports standard camera FTP tethering commands (USER, PASS, SYST, FEAT,
 * OPTS, PWD, CWD, TYPE, PASV, EPSV, SIZE, STOR, NOOP, QUIT).
 */
class FtpIngestService(
    private val photoStorage: PhotoStorage,
    private val bindHost: String = "0.0.0.0",
    private val advertisedHost: String = "127.0.0.1",
    private val passivePort: Int = 2122,
    private val ioContext: CoroutineContext = Dispatchers.Default,
    private val hostProvider: () -> String = { advertisedHost },
) : IngestService {

    private val _serverStatus = MutableStateFlow<ServerStatus>(ServerStatus.Stopped)
    override val serverStatus: StateFlow<ServerStatus> = _serverStatus.asStateFlow()

    private val _events = MutableSharedFlow<IngestionEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<IngestionEvent> = _events.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + ioContext)
    private var selectorManager: SelectorManager? = null
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var fileCounter: Long = 0L

    var boundPort: Int? = null
        private set

    fun refreshAdvertisedHost(): String {
        val resolved = resolveCurrentAdvertisedHost()
        val currentPort = boundPort
        if (currentPort != null && _serverStatus.value is ServerStatus.Running) {
            _serverStatus.value = ServerStatus.Running(ipAddress = resolved, port = currentPort)
        }
        return resolved
    }

    private fun resolveCurrentAdvertisedHost(): String {
        val candidate = runCatching { hostProvider() }.getOrNull()?.trim()
        return if (!candidate.isNullOrEmpty()) candidate else advertisedHost
    }

    override suspend fun startFtpServer(port: Int) {
        if (_serverStatus.value is ServerStatus.Running || _serverStatus.value is ServerStatus.Starting) {
            return
        }
        _serverStatus.value = ServerStatus.Starting
        try {
            val selector = SelectorManager(ioContext)
            val server = aSocket(selector).tcp().bind(InetSocketAddress(bindHost, port))
            val actualPort = (server.localAddress as? InetSocketAddress)?.port ?: port

            selectorManager = selector
            serverSocket = server
            boundPort = actualPort
            _serverStatus.value = ServerStatus.Running(
                ipAddress = resolveCurrentAdvertisedHost(),
                port = actualPort,
            )

            acceptJob = scope.launch {
                while (isActive) {
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    launch { handleControlClient(client, selector) }
                }
            }
        } catch (t: Throwable) {
            _serverStatus.value = ServerStatus.Error(t.message ?: "Failed to bind FTP port $port")
            cleanupSockets()
        }
    }

    override suspend fun stopFtpServer() {
        cleanupSockets()
        acceptJob?.cancelAndJoin()
        acceptJob = null
        boundPort = null
        _serverStatus.value = ServerStatus.Stopped
    }

    private fun cleanupSockets() {
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        try { selectorManager?.close() } catch (_: Exception) {}
        selectorManager = null
    }

    private suspend fun handleControlClient(
        controlSocket: Socket,
        selector: SelectorManager,
    ) {
        val session = ControlSession(controlSocket, selector)
        try {
            session.sendReply("220 AirTether FTP Ready")
            session.processCommands()
        } catch (_: Throwable) {
            // Control socket closed or interrupted
        } finally {
            session.close()
        }
    }

    private inner class ControlSession(
        private val controlSocket: Socket,
        private val selector: SelectorManager,
    ) {
        private val readChannel: ByteReadChannel = controlSocket.openReadChannel()
        private val writeChannel: ByteWriteChannel = controlSocket.openWriteChannel()
        private var passiveServer: ServerSocket? = null
        private var currentDir = "/"

        suspend fun sendReply(line: String) {
            sendRaw("$line\r\n")
        }

        suspend fun processCommands() {
            while (true) {
                val line = readChannel.readLineStrict(limit = MAX_CONTROL_LINE_BYTES)?.trim() ?: break
                if (line.isEmpty()) continue

                val command = parseFtpCommand(line)
                if (!dispatchCommand(command.name, command.arg)) break
            }
        }

        fun close() {
            try { passiveServer?.close() } catch (_: Exception) {}
            passiveServer = null
            try { controlSocket.close() } catch (_: Exception) {}
        }

        private suspend fun sendRaw(text: String) {
            writeChannel.writeStringUtf8(text)
            writeChannel.flush()
        }

        private suspend fun dispatchCommand(cmd: String, arg: String): Boolean {
            when (cmd) {
                "USER" -> sendReply("331 User name okay, need password")
                "PASS" -> sendReply("230 User logged in, proceed")
                "SYST" -> sendReply("215 UNIX Type: L8")
                "FEAT" -> sendRaw("211-Features:\r\n PASV\r\n EPSV\r\n UTF8\r\n SIZE\r\n211 End\r\n")
                "OPTS" -> sendReply("200 Always in UTF8 mode")
                "PWD", "XPWD" -> sendReply("257 \"$currentDir\" is current directory")
                "CWD", "XCWD" -> handleChangeDirectory(arg)
                "TYPE" -> sendReply("200 Type set to $arg")
                "NOOP" -> sendReply("200 OK")
                "SIZE" -> sendReply("550 Could not get file size")
                "PASV" -> handlePasv()
                "EPSV" -> handleEpsv()
                "STOR" -> handleStor(arg)
                "QUIT" -> {
                    sendReply("221 Goodbye")
                    return false
                }
                else -> sendReply("502 Command not implemented: $cmd")
            }
            return true
        }

        private suspend fun handleChangeDirectory(arg: String) {
            currentDir = if (arg.startsWith("/")) arg else "$currentDir/$arg".replace("//", "/")
            sendReply("250 Directory successfully changed")
        }

        private suspend fun openPassiveDataPort(): Int {
            try { passiveServer?.close() } catch (_: Exception) {}
            val dataServer = bindPassiveServer(selector)
            passiveServer = dataServer
            return (dataServer.localAddress as? InetSocketAddress)?.port ?: 0
        }

        private suspend fun handlePasv() {
            val dataPort = openPassiveDataPort()
            val ipParts = resolvePasvIp(controlSocket).split('.')
            val p1 = dataPort / 256
            val p2 = dataPort % 256
            sendReply("227 Entering Passive Mode (${ipParts[0]},${ipParts[1]},${ipParts[2]},${ipParts[3]},$p1,$p2)")
        }

        private suspend fun handleEpsv() {
            val dataPort = openPassiveDataPort()
            sendReply("229 Entering Extended Passive Mode (|||$dataPort|)")
        }

        private suspend fun handleStor(arg: String) {
            val dataServer = passiveServer
            if (dataServer == null) {
                sendReply("425 Use PASV or EPSV first")
                return
            }

            val fileName = arg.substringAfterLast('/').substringAfterLast('\\')
                .ifBlank { "capture_${++fileCounter}.bin" }
            sendReply("150 Opening binary mode data connection for $fileName")

            val dataSocket = acceptAndClosePassiveServer(dataServer)
            if (dataSocket == null) {
                sendReply("425 Cannot open data connection")
                return
            }

            val ok = receiveFile(fileName, dataSocket)
            try { dataSocket.close() } catch (_: Exception) {}
            sendReply(
                if (ok) "226 Transfer complete" else "451 Requested action aborted: local error in processing"
            )
        }

        private suspend fun acceptAndClosePassiveServer(dataServer: ServerSocket): Socket? {
            val dataSocket = runCatching { dataServer.accept() }.getOrNull()
            try { dataServer.close() } catch (_: Exception) {}
            passiveServer = null
            return dataSocket
        }
    }

    private fun parseFtpCommand(line: String): FtpCommand {
        val spaceIdx = line.indexOf(' ')
        if (spaceIdx < 0) return FtpCommand(name = line.uppercase(), arg = "")
        return FtpCommand(
            name = line.substring(0, spaceIdx).uppercase(),
            arg = line.substring(spaceIdx + 1).trim(),
        )
    }

    private data class FtpCommand(val name: String, val arg: String)

    private suspend fun receiveFile(fileName: String, dataSocket: Socket): Boolean {
        val itemId = "ftp-${++fileCounter}-${fileName.hashCode()}"
        val mimeType = guessMimeType(fileName)
        var pendingHandle: String? = null

        return try {
            pendingHandle = photoStorage.createPendingFile(fileName, mimeType)
            val initialItem = TetherMediaItem(
                id = itemId,
                fileName = fileName,
                fileSize = 0L,
                transferStatus = TransferStatus.Transferring(0f),
                localUri = null,
                exifMetadata = null,
            )
            _events.emit(IngestionEvent.TransferStarted(initialItem))

            val channel = dataSocket.openReadChannel()
            val buffer = ByteArray(32 * 1024)
            var totalBytes = 0L

            while (true) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read < 0) break
                if (read == 0) continue

                val chunk = if (read == buffer.size) buffer else buffer.copyOf(read)
                photoStorage.writeChunk(pendingHandle, chunk, totalBytes)
                totalBytes += read
                _events.emit(IngestionEvent.TransferProgress(itemId, progress = 0.5f))
            }

            val savedPath = photoStorage.commitPendingFile(pendingHandle)
            pendingHandle = null
            _events.emit(
                IngestionEvent.TransferCompleted(
                    itemId = itemId,
                    localUri = savedPath,
                    exifMetadata = null,
                    fileSizeBytes = totalBytes,
                )
            )
            true
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            pendingHandle?.let { handle ->
                try {
                    photoStorage.abortPendingFile(handle)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // 중단된 임시 파일 정리 실패 무시
                }
            }
            _events.emit(IngestionEvent.TransferFailed(itemId, t.message ?: "FTP transfer failed"))
            false
        }
    }

    private suspend fun bindPassiveServer(selector: SelectorManager): ServerSocket {
        if (passivePort > 0) {
            try {
                return aSocket(selector).tcp().bind(InetSocketAddress(bindHost, passivePort))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 지정된 패시브 포트 바인딩 실패 시 임의 포트로 폴백
            }
        }
        return aSocket(selector).tcp().bind(InetSocketAddress(bindHost, 0))
    }

    private fun resolvePasvIp(controlSocket: Socket): String {
        val fallbackHost = resolveCurrentAdvertisedHost()
        val localHost = (controlSocket.localAddress as? InetSocketAddress)?.hostname
        val candidate = when {
            localHost == null -> fallbackHost
            localHost == "0.0.0.0" || localHost == "::" || localHost == "0:0:0:0:0:0:0:0" -> fallbackHost
            localHost.contains('.') -> localHost
            else -> fallbackHost
        }
        return if (candidate.split('.').size == 4) candidate else "127.0.0.1"
    }

    private fun guessMimeType(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "dng" -> "image/x-adobe-dng"
            "arw" -> "image/x-sony-arw"
            "cr2" -> "image/x-canon-cr2"
            "cr3" -> "image/x-canon-cr3"
            "nef" -> "image/x-nikon-nef"
            "raf" -> "image/x-fuji-raf"
            else -> "application/octet-stream"
        }
    }

    private companion object {
        const val MAX_CONTROL_LINE_BYTES = 4096L
    }
}
