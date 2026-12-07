package com.dynast.airtether.core.googledrive.auth

import com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal expect fun createDefaultHttpClient(): HttpClient

/**
 * Pure KMP Google OAuth 2.0 + PKCE HTTP client.
 */
class GoogleOAuthClient(
    private val httpClient: HttpClient = createDefaultHttpClient(),
    private val clockMillis: () -> Long = ::currentEpochMillis,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun buildAuthorizationUrl(
        config: GoogleOAuthConfig,
        pkce: PkceChallenge,
        state: String,
        redirectUri: String = config.redirectUri,
    ): String {
        return URLBuilder(AUTHORIZATION_ENDPOINT).apply {
            parameters.append("client_id", config.clientId)
            parameters.append("redirect_uri", redirectUri)
            parameters.append("response_type", "code")
            parameters.append("scope", config.scopes.joinToString(" "))
            parameters.append("code_challenge", pkce.codeChallenge)
            parameters.append("code_challenge_method", pkce.codeChallengeMethod)
            parameters.append("state", state)
            parameters.append("access_type", "offline")
            parameters.append("prompt", "consent")
        }.buildString()
    }

    suspend fun exchangeCodeForTokens(
        config: GoogleOAuthConfig,
        code: String,
        codeVerifier: String,
        redirectUri: String = config.redirectUri,
    ): Result<GoogleOAuthTokens> = runCatching {
        val response = httpClient.submitForm(
            url = TOKEN_ENDPOINT,
            formParameters = Parameters.build {
                append("grant_type", "authorization_code")
                append("code", code)
                append("client_id", config.clientId)
                if (!config.clientSecret.isNullOrBlank()) {
                    append("client_secret", config.clientSecret)
                }
                append("redirect_uri", redirectUri)
                append("code_verifier", codeVerifier)
            },
        )
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val err = runCatching { json.decodeFromString<OAuthErrorResponse>(body) }.getOrNull()
            error(err?.errorDescription ?: err?.error ?: "Token exchange failed (${response.status.value})")
        }
        val dto = json.decodeFromString<TokenResponseDto>(body)
        val expiresAt = clockMillis() + (dto.expiresInSeconds * 1000L)
        val profile = fetchUserProfile(dto.accessToken)
        GoogleOAuthTokens(
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken,
            expiresAtEpochMillis = expiresAt,
            idToken = dto.idToken,
            scope = dto.scope,
            userEmail = profile?.email,
            userName = profile?.name,
            userAvatarUrl = profile?.picture,
        )
    }

    suspend fun refreshAccessToken(
        config: GoogleOAuthConfig,
        refreshToken: String,
        existingEmail: String? = null,
        existingName: String? = null,
        existingAvatarUrl: String? = null,
    ): Result<GoogleOAuthTokens> = runCatching {
        val response = httpClient.submitForm(
            url = TOKEN_ENDPOINT,
            formParameters = Parameters.build {
                append("grant_type", "refresh_token")
                append("refresh_token", refreshToken)
                append("client_id", config.clientId)
                if (!config.clientSecret.isNullOrBlank()) {
                    append("client_secret", config.clientSecret)
                }
            },
        )
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val err = runCatching { json.decodeFromString<OAuthErrorResponse>(body) }.getOrNull()
            error(err?.errorDescription ?: err?.error ?: "Token refresh failed (${response.status.value})")
        }
        val dto = json.decodeFromString<TokenResponseDto>(body)
        val expiresAt = clockMillis() + (dto.expiresInSeconds * 1000L)
        val profile = if (existingEmail == null || existingName == null) fetchUserProfile(dto.accessToken) else null
        GoogleOAuthTokens(
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken ?: refreshToken,
            expiresAtEpochMillis = expiresAt,
            idToken = dto.idToken,
            scope = dto.scope,
            userEmail = existingEmail ?: profile?.email,
            userName = existingName ?: profile?.name,
            userAvatarUrl = existingAvatarUrl ?: profile?.picture,
        )
    }

    suspend fun fetchUserEmail(accessToken: String): String? = fetchUserProfile(accessToken)?.email

    private suspend fun fetchUserProfile(accessToken: String): UserInfoDto? = runCatching {
        val response = httpClient.get(USERINFO_ENDPOINT) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        if (!response.status.isSuccess()) return@runCatching null
        json.decodeFromString<UserInfoDto>(response.bodyAsText())
    }.getOrNull()

    suspend fun revokeToken(token: String): Result<Unit> = runCatching {
        httpClient.submitForm(
            url = REVOKE_ENDPOINT,
            formParameters = Parameters.build {
                append("token", token)
            },
        )
    }

    @Serializable
    private data class TokenResponseDto(
        @SerialName("access_token") val accessToken: String,
        @SerialName("expires_in") val expiresInSeconds: Long = 3600L,
        @SerialName("refresh_token") val refreshToken: String? = null,
        @SerialName("id_token") val idToken: String? = null,
        @SerialName("scope") val scope: String? = null,
    )

    @Serializable
    private data class UserInfoDto(
        val email: String? = null,
        val name: String? = null,
        val picture: String? = null,
    )

    @Serializable
    private data class OAuthErrorResponse(
        val error: String? = null,
        @SerialName("error_description") val errorDescription: String? = null,
    )

    companion object {
        const val AUTHORIZATION_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        const val USERINFO_ENDPOINT = "https://www.googleapis.com/oauth2/v3/userinfo"
        const val REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke"
    }
}
