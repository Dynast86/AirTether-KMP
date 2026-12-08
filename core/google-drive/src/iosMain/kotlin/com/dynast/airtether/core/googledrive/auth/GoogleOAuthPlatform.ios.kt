@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dynast.airtether.core.googledrive.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.Foundation.NSDate
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import platform.Foundation.NSUserDefaults
import platform.Foundation.timeIntervalSince1970
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import kotlin.coroutines.resume

internal actual fun secureRandomBytes(size: Int): ByteArray {
    val bytes = ByteArray(size)
    if (size > 0) {
        bytes.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, size.toULong(), pinned.addressOf(0))
        }
    }
    return bytes
}

internal actual fun currentEpochMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

internal actual fun createDefaultHttpClient(): HttpClient = HttpClient(Darwin)

private class IosPresentationContextProvider :
    NSObject(),
    ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(
        session: ASWebAuthenticationSession,
    ): ASPresentationAnchor {
        val windows = UIApplication.sharedApplication.windows
        val keyWindow = windows.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
        return keyWindow ?: UIWindow()
    }
}

private class IosWebAuthBrowserLauncher : GoogleAuthBrowserLauncher {
    private val presentationProvider = IosPresentationContextProvider()

    override suspend fun launchAndAwaitCallback(
        authUrl: String,
        redirectUri: String,
        expectedState: String,
    ): OAuthCallbackResult = withContext(Dispatchers.Main) {
        val url = NSURL.URLWithString(authUrl)
            ?: return@withContext OAuthCallbackResult.Error("invalid_auth_url", "Invalid OAuth URL")
        val callbackScheme = redirectUri.substringBefore(':').takeIf { it.isNotBlank() }

        suspendCancellableCoroutine { cont ->
            val session = ASWebAuthenticationSession(
                uRL = url,
                callbackURLScheme = callbackScheme,
            ) { callbackUrl, error ->
                if (!cont.isActive) return@ASWebAuthenticationSession
                if (error != null) {
                    // Code 1 = ASWebAuthenticationSessionErrorCodeCanceledLogin
                    if (error.code == 1L) {
                        cont.resume(OAuthCallbackResult.Cancelled)
                    } else {
                        cont.resume(
                            OAuthCallbackResult.Error(
                                error = "ios_web_auth_error",
                                description = error.localizedDescription,
                            )
                        )
                    }
                    return@ASWebAuthenticationSession
                }
                if (callbackUrl == null) {
                    cont.resume(OAuthCallbackResult.Cancelled)
                    return@ASWebAuthenticationSession
                }
                val components = NSURLComponents.componentsWithURL(callbackUrl, resolvingAgainstBaseURL = false)
                val queryItems = components?.queryItems.orEmpty().mapNotNull { it as? NSURLQueryItem }
                val params = queryItems.associate { it.name to it.value.orEmpty() }

                val oauthError = params["error"]
                if (!oauthError.isNullOrBlank()) {
                    cont.resume(
                        OAuthCallbackResult.Error(
                            error = oauthError,
                            description = params["error_description"],
                        )
                    )
                    return@ASWebAuthenticationSession
                }
                val code = params["code"]
                if (code.isNullOrBlank()) {
                    cont.resume(OAuthCallbackResult.Cancelled)
                } else {
                    cont.resume(OAuthCallbackResult.Success(code = code, state = params["state"]))
                }
            }
            session.presentationContextProvider = presentationProvider
            session.prefersEphemeralWebBrowserSession = false
            cont.invokeOnCancellation { session.cancel() }
            if (!session.start() && cont.isActive) {
                cont.resume(
                    OAuthCallbackResult.Error(
                        error = "ios_session_start_failed",
                        description = "Failed to start ASWebAuthenticationSession",
                    )
                )
            }
        }
    }
}

actual fun createPlatformAuthBrowserLauncher(): GoogleAuthBrowserLauncher =
    IosWebAuthBrowserLauncher()

/**
 * iOS token persistence (uses NSUserDefaults for initial KMP portability; can be upgraded to
 * Keychain Services wrapper when running on Xcode/macOS).
 */
private class IosTokenStore : OAuthTokenStore {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): GoogleOAuthTokens? {
        val raw = NSUserDefaults.standardUserDefaults.stringForKey(KEY_TOKENS) ?: return null
        return runCatching { json.decodeFromString<GoogleOAuthTokens>(raw) }.getOrNull()
    }

    override suspend fun save(tokens: GoogleOAuthTokens) {
        NSUserDefaults.standardUserDefaults.setObject(json.encodeToString(tokens), forKey = KEY_TOKENS)
    }

    override suspend fun clear() {
        NSUserDefaults.standardUserDefaults.removeObjectForKey(KEY_TOKENS)
    }

    companion object {
        private const val KEY_TOKENS = "airtether_google_oauth_tokens_v1"
    }
}

actual fun createPlatformTokenStore(): OAuthTokenStore = IosTokenStore()
