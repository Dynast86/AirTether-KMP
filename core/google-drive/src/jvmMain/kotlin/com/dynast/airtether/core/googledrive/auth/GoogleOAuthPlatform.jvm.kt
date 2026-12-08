package com.dynast.airtether.core.googledrive.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.awt.Desktop
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

internal actual fun secureRandomBytes(size: Int): ByteArray {
    return ByteArray(size).also { SecureRandom().nextBytes(it) }
}

internal actual fun currentEpochMillis(): Long = System.currentTimeMillis()

internal actual fun createDefaultHttpClient(): HttpClient = HttpClient(OkHttp) {
    engine {
        config {
            connectTimeout(20, TimeUnit.SECONDS)
            readTimeout(45, TimeUnit.SECONDS)
            writeTimeout(45, TimeUnit.SECONDS)
            callTimeout(60, TimeUnit.SECONDS)
            retryOnConnectionFailure(true)
        }
    }
}

/**
 * Desktop OAuth 2.0 loopback flow:
 * 1. Binds an ephemeral local socket on `127.0.0.1:<port>`.
 * 2. Launches the OS default browser to Google's consent screen.
 * 3. Receives the HTTP GET `/callback?code=...&state=...` redirect and responds with a close-tab page.
 */
private class DesktopLoopbackBrowserLauncher(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : GoogleAuthBrowserLauncher {
    private var boundServerSocket: ServerSocket? = null

    override suspend fun prepareRedirectUri(configuredRedirectUri: String): String = withContext(ioDispatcher) {
        boundServerSocket?.close()
        val socket = ServerSocket(0, 50, InetAddress.getByName(LOOPBACK_HOST))
        socket.soTimeout = 300_000 // 5 minutes timeout for user sign-in
        boundServerSocket = socket
        "http://$LOOPBACK_HOST:${socket.localPort}$CALLBACK_PATH"
    }

    override suspend fun launchAndAwaitCallback(
        authUrl: String,
        redirectUri: String,
        expectedState: String,
    ): OAuthCallbackResult = withContext(ioDispatcher) {
        val server = boundServerSocket ?: return@withContext OAuthCallbackResult.Error(
            error = "loopback_not_bound",
            description = "Loopback callback listener was not prepared",
        )
        boundServerSocket = null

        try {
            openSystemBrowser(authUrl)
            awaitCallbackResult(server)
        } catch (_: SocketTimeoutException) {
            try { server.close() } catch (_: Exception) {}
            OAuthCallbackResult.Error(
                error = "timeout",
                description = "브라우저에서 Google 로그인 콜백을 받지 못했습니다 (시간 초과). 브라우저에서 권한 허용까지 완료했는지 확인 후 다시 시도해 주세요.",
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            try { server.close() } catch (_: Exception) {}
            OAuthCallbackResult.Error("loopback_failed", t.message)
        }
    }

    private fun awaitCallbackResult(server: ServerSocket): OAuthCallbackResult {
        server.use { srv ->
            while (true) {
                val client = srv.accept()
                client.soTimeout = 5_000
                val result = client.use { handleClientConnection(it) }
                if (result != null) {
                    return result
                }
            }
        }
    }

    private fun handleClientConnection(sock: Socket): OAuthCallbackResult? {
        val requestLine = readHttpRequestLine(sock)
        if (requestLine.isBlank()) {
            // Ignore Chrome speculative/preconnect sockets
            return null
        }

        val rawPath = requestLine.split(" ").getOrNull(1).orEmpty()
        val pathOnly = rawPath.substringBefore('?')
        if (pathOnly != CALLBACK_PATH) {
            // Ignore /favicon.ico or unrelated browser probes
            writeNotFoundResponse(sock)
            return null
        }

        val params = parseQueryParams(rawPath.substringAfter('?', ""))
        val error = params["error"]
        writeCallbackHtmlResponse(sock, error)
        return buildCallbackResult(params, error)
    }

    private fun readHttpRequestLine(sock: Socket): String {
        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
        val requestLine = reader.readLine().orEmpty()
        if (requestLine.isBlank()) return ""
        // Drain remaining HTTP request headers cleanly to avoid TCP RST
        while (true) {
            val headerLine = reader.readLine() ?: break
            if (headerLine.isEmpty()) break
        }
        return requestLine
    }

    private fun writeNotFoundResponse(sock: Socket) {
        val notFound = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        sock.getOutputStream().write(notFound.toByteArray(Charsets.UTF_8))
        sock.getOutputStream().flush()
    }

    private fun writeCallbackHtmlResponse(sock: Socket, error: String?) {
        val html = if (error != null) {
            "<html><body style='font-family:sans-serif;padding:32px'><h2>Google Drive Sign-In Failed</h2><p>$error</p><p>You may close this tab.</p></body></html>"
        } else {
            "<html><body style='font-family:sans-serif;padding:32px'><h2>AirTether Connected to Google Drive</h2><p>로그인 완료! 이 브라우저 탭을 닫고 AirTether 앱으로 돌아가세요.</p></body></html>"
        }
        val httpResponse = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/html; charset=UTF-8\r\n")
            append("Content-Length: ${html.toByteArray(Charsets.UTF_8).size}\r\n")
            append("Connection: close\r\n\r\n")
            append(html)
        }
        sock.getOutputStream().write(httpResponse.toByteArray(Charsets.UTF_8))
        sock.getOutputStream().flush()
    }

    private fun buildCallbackResult(
        params: Map<String, String>,
        error: String?,
    ): OAuthCallbackResult {
        if (!error.isNullOrBlank()) {
            return OAuthCallbackResult.Error(
                error = error,
                description = params["error_description"],
            )
        }
        val code = params["code"]
        return if (code.isNullOrBlank()) {
            OAuthCallbackResult.Cancelled
        } else {
            OAuthCallbackResult.Success(code = code, state = params["state"])
        }
    }

    private fun openSystemBrowser(url: String) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
            return
        }
        val os = System.getProperty("os.name").lowercase()
        val cmd = when {
            os.contains("mac") -> listOf("open", url)
            os.contains("win") -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
            else -> listOf("xdg-open", url)
        }
        ProcessBuilder(cmd).start()
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val key = URLDecoder.decode(pair.substring(0, idx), Charsets.UTF_8)
            val value = URLDecoder.decode(pair.substring(idx + 1), Charsets.UTF_8)
            key to value
        }.toMap()
    }

    private companion object {
        const val LOOPBACK_HOST = "127.0.0.1"
        const val CALLBACK_PATH = "/callback"
    }
}

actual fun createPlatformAuthBrowserLauncher(): GoogleAuthBrowserLauncher =
    DesktopLoopbackBrowserLauncher()

/**
 * Stores Desktop OAuth tokens under `~/.airtether/google_oauth_tokens.json` with owner-only (0600) permissions.
 */
private class DesktopFileTokenStore(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : OAuthTokenStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun tokenFile(): File {
        val dir = File(System.getProperty("user.home"), ".airtether")
        Files.createDirectories(dir.toPath())
        return File(dir, "google_oauth_tokens.json")
    }

    override suspend fun load(): GoogleOAuthTokens? = withContext(ioDispatcher) {
        val file = tokenFile()
        if (!file.isFile) return@withContext null
        runCatching {
            json.decodeFromString<GoogleOAuthTokens>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    override suspend fun save(tokens: GoogleOAuthTokens): Unit = withContext(ioDispatcher) {
        val file = tokenFile()
        file.writeText(json.encodeToString(tokens), Charsets.UTF_8)
        try {
            Files.setPosixFilePermissions(
                file.toPath(),
                PosixFilePermissions.fromString("rw-------"),
            )
        } catch (_: Exception) {
            // Windows 등 POSIX 권한 미지원 파일시스템에서는 무시
        }
    }

    override suspend fun clear() = withContext(ioDispatcher) {
        Files.deleteIfExists(tokenFile().toPath())
        Unit
    }
}

actual fun createPlatformTokenStore(): OAuthTokenStore = DesktopFileTokenStore()
