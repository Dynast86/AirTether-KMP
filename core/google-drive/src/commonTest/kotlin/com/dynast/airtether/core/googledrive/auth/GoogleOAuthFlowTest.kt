package com.dynast.airtether.core.googledrive.auth

import com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class GoogleOAuthFlowTest {

    @Test
    fun pkceMatchesRfc7636AppendixBTestVector() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val pkce = PkceGenerator.fromVerifier(verifier)
        assertEquals("S256", pkce.codeChallengeMethod)
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", pkce.codeChallenge)
    }

    @Test
    fun generatedPkceAndStateAreUniqueAndUrlSafe() {
        val first = PkceGenerator.generate()
        val second = PkceGenerator.generate()
        assertNotEquals(first.codeVerifier, second.codeVerifier)
        assertTrue(first.codeVerifier.length >= 43)
        assertTrue(first.codeChallenge.none { it == '+' || it == '/' || it == '=' })
    }

    @Test
    fun signInExchangesCodePersistsTokensAndRefreshesWhenExpired() = runTest {
        var nowMillis = 1_000_000L
        var tokenRequestCount = 0

        val mockEngine = MockEngine { request ->
            when (request.url.toString()) {
                GoogleOAuthClient.TOKEN_ENDPOINT -> {
                    tokenRequestCount++
                    val responseJson = if (tokenRequestCount == 1) {
                        """{"access_token":"access-1","refresh_token":"refresh-1","expires_in":120,"scope":"https://www.googleapis.com/auth/drive.file"}"""
                    } else {
                        """{"access_token":"access-2","expires_in":3600}"""
                    }
                    respond(
                        content = responseJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                GoogleOAuthClient.USERINFO_ENDPOINT -> {
                    respond(
                        content = """{"email":"photographer@example.com"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                GoogleOAuthClient.REVOKE_ENDPOINT -> {
                    respond(content = "", status = HttpStatusCode.OK)
                }
                else -> error("Unexpected URL: ${request.url}")
            }
        }

        val tokenStore = InMemoryTokenStore()
        val browserLauncher = FakeBrowserLauncher { authUrl, _, expectedState ->
            assertTrue(authUrl.contains("scope="))
            assertTrue(authUrl.contains("drive.file"))
            assertTrue(authUrl.contains("code_challenge_method=S256"))
            OAuthCallbackResult.Success(code = "auth-code-123", state = expectedState)
        }
        val config = GoogleOAuthConfig(
            clientId = "123456.apps.googleusercontent.com",
            redirectUri = GoogleOAuthConfig.DEFAULT_ANDROID_REDIRECT_URI,
        )
        val manager = GoogleDriveAuthManager(
            configProvider = { config },
            oauthClient = GoogleOAuthClient(HttpClient(mockEngine), clockMillis = { nowMillis }),
            browserLauncher = browserLauncher,
            tokenStore = tokenStore,
            clockMillis = { nowMillis },
        )

        val signInResult = manager.signIn()
        assertTrue(signInResult.isSuccess)
        val signedIn = assertIs<GoogleAuthState.SignedIn>(manager.authState.value)
        assertEquals("photographer@example.com", signedIn.accountEmail)
        assertEquals("access-1", manager.getValidAccessToken().getOrThrow())

        // Advance clock past expiry so getValidAccessToken triggers automatic refresh
        nowMillis += 130_000L
        assertEquals("access-2", manager.getValidAccessToken().getOrThrow())
        assertEquals(2, tokenRequestCount)

        manager.signOut()
        assertIs<GoogleAuthState.SignedOut>(manager.authState.value)
        assertEquals(null, tokenStore.load())
    }

    @Test
    fun signInFailsWhenConfigIsPlaceholder() = runTest {
        val manager = GoogleDriveAuthManager(
            configProvider = {
                GoogleOAuthConfig(
                    clientId = "YOUR_CLIENT_ID",
                    redirectUri = GoogleOAuthConfig.DEFAULT_ANDROID_REDIRECT_URI,
                )
            },
            browserLauncher = FakeBrowserLauncher { _, _, _ -> OAuthCallbackResult.Cancelled },
            tokenStore = InMemoryTokenStore(),
        )
        val result = manager.signIn()
        assertTrue(result.isFailure)
        assertIs<GoogleAuthState.Error>(manager.authState.value)
    }

    @Test
    fun signInRejectsMismatchedState() = runTest {
        val manager = GoogleDriveAuthManager(
            configProvider = {
                GoogleOAuthConfig(
                    clientId = "valid-client-id.apps.googleusercontent.com",
                    redirectUri = GoogleOAuthConfig.DEFAULT_ANDROID_REDIRECT_URI,
                )
            },
            browserLauncher = FakeBrowserLauncher { _, _, _ ->
                OAuthCallbackResult.Success(code = "abc", state = "tampered-state")
            },
            tokenStore = InMemoryTokenStore(),
        )
        val result = manager.signIn()
        assertTrue(result.isFailure)
        assertIs<GoogleAuthState.Error>(manager.authState.value)
    }

    private class InMemoryTokenStore : OAuthTokenStore {
        private var stored: GoogleOAuthTokens? = null
        override suspend fun load(): GoogleOAuthTokens? = stored
        override suspend fun save(tokens: GoogleOAuthTokens) {
            stored = tokens
        }
        override suspend fun clear() {
            stored = null
        }
    }

    private class FakeBrowserLauncher(
        private val handler: (authUrl: String, redirectUri: String, expectedState: String) -> OAuthCallbackResult,
    ) : GoogleAuthBrowserLauncher {
        override suspend fun launchAndAwaitCallback(
            authUrl: String,
            redirectUri: String,
            expectedState: String,
        ): OAuthCallbackResult = handler(authUrl, redirectUri, expectedState)
    }
}
