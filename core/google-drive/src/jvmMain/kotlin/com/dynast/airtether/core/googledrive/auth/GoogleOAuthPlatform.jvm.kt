package com.dynast.airtether.core.googledrive.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.awt.Desktop
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom

internal actual fun secureRandomBytes(size: Int): ByteArray {
    return ByteArray(size).also { SecureRandom().nextBytes(it) }
}

internal actual fun currentEpochMillis(): Long = System.currentTimeMillis()

internal actual fun createDefaultHttpClient(): HttpClient = HttpClient(CIO)

/**
 * Desktop OAuth 2.0 loopback flow:
 * 1. Binds an ephemeral local socket on `127.0.0.1:<port>`.
 * 2. Launches the OS default browser to Google's consent screen.
 * 3. Receives the HTTP GET `/callback?code=...&state=...` redirect and responds with a close-tab page.
 */
private class DesktopLoopbackBrowserLauncher : GoogleAuthBrowserLauncher {
    private var boundServerSocket: ServerSocket? = null

    override suspend fun prepareRedirectUri(configuredRedirectUri: String): String = withContext(Dispatchers.IO) {
        boundServerSocket?.close()
        val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        socket.soTimeout = 180_000 // 3 minutes timeout for user sign-in
        boundServerSocket = socket
        "http://127.0.0.1:${socket.localPort}/callback"
    }

    override suspend fun launchAndAwaitCallback(
        authUrl: String,
        redirectUri: String,
        expectedState: String,
    ): OAuthCallbackResult = withContext(Dispatchers.IO) {
        val server = boundServerSocket ?: return@withContext OAuthCallbackResult.Error(
            error = "loopback_not_bound",
            description = "Loopback callback listener was not prepared",
        )
        boundServerSocket = null

        try {
            openSystemBrowser(authUrl)
            server.use { srv ->
                val client = srv.accept()
                client.use { sock ->
                    val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                    val requestLine = reader.readLine().orEmpty()
                    // Example: GET /callback?state=abc&code=xyz HTTP/1.1
                    val rawPath = requestLine.split(" ").getOrNull(1).orEmpty()
                    val query = rawPath.substringAfter('?', "")
                    val params = parseQueryParams(query)

                    val error = params["error"]
                    val html = if (error != null) {
                        "<html><body style='font-family:sans-serif;padding:32px'><h2>Google Drive Sign-In Failed</h2><p>$error</p><p>You may close this tab.</p></body></html>"
                    } else {
                        "<html><body style='font-family:sans-serif;padding:32px'><h2>AirTether Connected to Google Drive</h2><p>You can close this browser tab and return to AirTether.</p></body></html>"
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

                    if (!error.isNullOrBlank()) {
                        return@withContext OAuthCallbackResult.Error(
                            error = error,
                            description = params["error_description"],
                        )
                    }
                    val code = params["code"]
                    if (code.isNullOrBlank()) {
                        return@withContext OAuthCallbackResult.Cancelled
                    }
                    OAuthCallbackResult.Success(code = code, state = params["state"])
                }
            }
        } catch (t: Throwable) {
            runCatching { server.close() }
            OAuthCallbackResult.Error("loopback_failed", t.message)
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
}

actual fun createPlatformAuthBrowserLauncher(): GoogleAuthBrowserLauncher =
    DesktopLoopbackBrowserLauncher()

/**
 * Stores Desktop OAuth tokens under `~/.airtether/google_oauth_tokens.json` with owner-only (0600) permissions.
 */
private class DesktopFileTokenStore : OAuthTokenStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun tokenFile(): File {
        val dir = File(System.getProperty("user.home"), ".airtether")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "google_oauth_tokens.json")
    }

    override suspend fun load(): GoogleOAuthTokens? = withContext(Dispatchers.IO) {
        val file = tokenFile()
        if (!file.isFile) return@withContext null
        runCatching {
            json.decodeFromString<GoogleOAuthTokens>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    override suspend fun save(tokens: GoogleOAuthTokens) = withContext(Dispatchers.IO) {
        val file = tokenFile()
        file.writeText(json.encodeToString(tokens), Charsets.UTF_8)
        runCatching {
            Files.setPosixFilePermissions(
                file.toPath(),
                PosixFilePermissions.fromString("rw-------"),
            )
        }
        Unit
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        val file = tokenFile()
        if (file.exists()) file.delete()
        Unit
    }
}

actual fun createPlatformTokenStore(): OAuthTokenStore = DesktopFileTokenStore()
