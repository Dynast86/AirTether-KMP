package com.dynast.airtether.core.googledrive.auth

import kotlinx.serialization.Serializable

/**
 * Persisted OAuth 2.0 token bundle for Google Drive API access.
 */
@Serializable
data class GoogleOAuthTokens(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtEpochMillis: Long,
    val idToken: String? = null,
    val scope: String? = null,
    val userEmail: String? = null,
    val userName: String? = null,
    val userAvatarUrl: String? = null,
) {
    fun isExpired(nowEpochMillis: Long, leewayMillis: Long = 60_000L): Boolean {
        return nowEpochMillis + leewayMillis >= expiresAtEpochMillis
    }
}

/**
 * Authentication state exposed to the UI via StateFlow.
 */
sealed interface GoogleAuthState {
    data object SignedOut : GoogleAuthState
    data object Authenticating : GoogleAuthState
    data class SignedIn(
        val accountEmail: String?,
        val expiresAtEpochMillis: Long,
        val accountName: String? = null,
        val avatarUrl: String? = null,
    ) : GoogleAuthState
    data class Error(val message: String) : GoogleAuthState
}

/**
 * Result returned by the platform OAuth system browser flow.
 */
sealed interface OAuthCallbackResult {
    data class Success(val code: String, val state: String?) : OAuthCallbackResult
    data object Cancelled : OAuthCallbackResult
    data class Error(val error: String, val description: String? = null) : OAuthCallbackResult
}

/**
 * Platform abstraction for launching the system browser (Custom Tabs / ASWebAuthenticationSession /
 * Desktop Loopback) and awaiting the OAuth 2.0 redirect callback.
 */
interface GoogleAuthBrowserLauncher {
    /**
     * Resolves the concrete redirect URI to use for this auth attempt (e.g. binding an ephemeral
     * loopback port on Desktop when configured with port 0).
     */
    suspend fun prepareRedirectUri(configuredRedirectUri: String): String = configuredRedirectUri

    /**
     * Opens [authUrl] in the platform system browser and suspends until the redirect callback
     * arrives or the user cancels.
     */
    suspend fun launchAndAwaitCallback(
        authUrl: String,
        redirectUri: String,
        expectedState: String,
    ): OAuthCallbackResult
}

/**
 * Secure platform storage for OAuth tokens (Android Keystore, iOS Keychain, Desktop 0600 file).
 */
interface OAuthTokenStore {
    suspend fun load(): GoogleOAuthTokens?
    suspend fun save(tokens: GoogleOAuthTokens)
    suspend fun clear()
}

expect fun createPlatformAuthBrowserLauncher(): GoogleAuthBrowserLauncher
expect fun createPlatformTokenStore(): OAuthTokenStore
internal expect fun currentEpochMillis(): Long
