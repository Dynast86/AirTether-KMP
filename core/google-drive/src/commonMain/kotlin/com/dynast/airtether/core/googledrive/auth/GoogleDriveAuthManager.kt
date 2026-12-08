package com.dynast.airtether.core.googledrive.auth

import com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig
import com.dynast.airtether.core.googledrive.config.loadDefaultGoogleOAuthConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates Google OAuth 2.0 + PKCE sign-in, session restoration, automatic access-token
 * refresh, and sign-out across Android, iOS, and Desktop.
 */
class GoogleDriveAuthManager(
    private val configProvider: () -> GoogleOAuthConfig = ::loadDefaultGoogleOAuthConfig,
    private val oauthClient: GoogleOAuthClient = GoogleOAuthClient(),
    private val browserLauncher: GoogleAuthBrowserLauncher = createPlatformAuthBrowserLauncher(),
    private val tokenStore: OAuthTokenStore = createPlatformTokenStore(),
    private val clockMillis: () -> Long = ::currentEpochMillis,
) {
    private val tokenMutex = Mutex()
    private var cachedTokens: GoogleOAuthTokens? = null

    private val _authState = MutableStateFlow<GoogleAuthState>(GoogleAuthState.SignedOut)
    val authState: StateFlow<GoogleAuthState> = _authState.asStateFlow()

    val isConfigured: Boolean
        get() = configProvider().isConfigured

    suspend fun restoreSession() {
        tokenMutex.withLock {
            val saved = runCatching { tokenStore.load() }.getOrNull()
            if (saved == null) {
                cachedTokens = null
                _authState.value = GoogleAuthState.SignedOut
                return
            }
            cachedTokens = saved
            _authState.value = saved.toSignedInState()
        }
    }

    suspend fun signIn(): Result<GoogleOAuthTokens> {
        val config = configProvider()
        if (!config.isConfigured) {
            val message = "Google OAuth Client ID is not configured. See docs/GOOGLE_DRIVE_OAUTH_SETUP.md."
            _authState.value = GoogleAuthState.Error(message)
            return Result.failure(IllegalStateException(message))
        }

        _authState.value = GoogleAuthState.Authenticating
        return runCatching {
            val redirectUri = browserLauncher.prepareRedirectUri(config.redirectUri)
            val pkce = PkceGenerator.generate()
            val state = PkceGenerator.generateState()
            val authUrl = oauthClient.buildAuthorizationUrl(
                config = config,
                pkce = pkce,
                state = state,
                redirectUri = redirectUri,
            )

            when (val callback = browserLauncher.launchAndAwaitCallback(authUrl, redirectUri, state)) {
                is OAuthCallbackResult.Cancelled -> {
                    _authState.value = currentSignedInOrSignedOutState()
                    error("Google sign-in cancelled")
                }
                is OAuthCallbackResult.Error -> {
                    val detail = callback.description ?: callback.error
                    _authState.value = GoogleAuthState.Error("OAuth error: $detail")
                    error("OAuth error: $detail")
                }
                is OAuthCallbackResult.Success -> {
                    if (callback.state != state) {
                        val msg = "OAuth state mismatch (possible CSRF)"
                        _authState.value = GoogleAuthState.Error(msg)
                        error(msg)
                    }
                    val tokens = oauthClient.exchangeCodeForTokens(
                        config = config,
                        code = callback.code,
                        codeVerifier = pkce.codeVerifier,
                        redirectUri = redirectUri,
                    ).getOrThrow()

                    tokenMutex.withLock {
                        cachedTokens = tokens
                        tokenStore.save(tokens)
                        _authState.value = tokens.toSignedInState()
                    }
                    tokens
                }
            }
        }.onFailure { err ->
            if (_authState.value is GoogleAuthState.Authenticating) {
                _authState.value = GoogleAuthState.Error(err.message ?: "Google sign-in failed")
            }
        }
    }

    /**
     * Returns a valid Bearer access token, automatically refreshing via refresh_token if needed.
     */
    suspend fun getValidAccessToken(): Result<String> = tokenMutex.withLock {
        val current = cachedTokens ?: runCatching { tokenStore.load() }.getOrNull()?.also {
            cachedTokens = it
        }
        if (current == null) {
            _authState.value = GoogleAuthState.SignedOut
            return Result.failure(IllegalStateException("Not signed in to Google Drive"))
        }

        val now = clockMillis()
        if (!current.isExpired(now)) {
            return Result.success(current.accessToken)
        }

        val refreshToken = current.refreshToken
        if (refreshToken.isNullOrBlank()) {
            _authState.value = GoogleAuthState.Error("Session expired. Please sign in again.")
            return Result.failure(IllegalStateException("Missing refresh token; re-authentication required"))
        }

        val config = configProvider()
        val refreshed = oauthClient.refreshAccessToken(
            config = config,
            refreshToken = refreshToken,
            existingEmail = current.userEmail,
            existingName = current.userName,
            existingAvatarUrl = current.userAvatarUrl,
        )
        return refreshed.fold(
            onSuccess = { newTokens ->
                cachedTokens = newTokens
                runBestEffort { tokenStore.save(newTokens) }
                _authState.value = newTokens.toSignedInState()
                Result.success(newTokens.accessToken)
            },
            onFailure = { err ->
                _authState.value = GoogleAuthState.Error(err.message ?: "Token refresh failed")
                Result.failure(err)
            },
        )
    }

    suspend fun signOut() {
        tokenMutex.withLock {
            val existing = cachedTokens ?: runCatching { tokenStore.load() }.getOrNull()
            val tokenToRevoke = existing?.refreshToken ?: existing?.accessToken
            if (tokenToRevoke != null) {
                runBestEffort { oauthClient.revokeToken(tokenToRevoke) }
            }
            cachedTokens = null
            runBestEffort { tokenStore.clear() }
            _authState.value = GoogleAuthState.SignedOut
        }
    }

    private inline fun runBestEffort(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 토큰 저장소 또는 취소 호출 실패는 인증 흐름을 중단하지 않음
        }
    }

    private fun currentSignedInOrSignedOutState(): GoogleAuthState {
        return cachedTokens?.toSignedInState() ?: GoogleAuthState.SignedOut
    }

    private fun GoogleOAuthTokens.toSignedInState(): GoogleAuthState.SignedIn =
        GoogleAuthState.SignedIn(
            accountEmail = userEmail,
            expiresAtEpochMillis = expiresAtEpochMillis,
            accountName = userName,
            avatarUrl = userAvatarUrl,
        )
}
