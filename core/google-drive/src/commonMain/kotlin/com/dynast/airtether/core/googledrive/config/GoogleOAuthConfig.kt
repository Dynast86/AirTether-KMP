package com.dynast.airtether.core.googledrive.config

/**
 * Platform-supplied Google OAuth 2.0 client configuration.
 *
 * Uses the non-sensitive `drive.file` scope so AirTether can create and upload
 * RAW/JPG files inside its own `AirTether/<SessionName>` folders without requiring
 * broad Drive read access.
 */
data class GoogleOAuthConfig(
    val clientId: String,
    val clientSecret: String? = null,
    val redirectUri: String,
    val scopes: List<String> = DEFAULT_SCOPES,
) {
    val isConfigured: Boolean
        get() = clientId.isNotBlank() && !clientId.startsWith("YOUR_")

    companion object {
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
        const val SCOPE_OPENID = "openid"
        const val SCOPE_EMAIL = "email"
        const val SCOPE_PROFILE = "profile"

        val DEFAULT_SCOPES: List<String> = listOf(
            SCOPE_DRIVE_FILE,
            SCOPE_OPENID,
            SCOPE_EMAIL,
            SCOPE_PROFILE,
        )

        const val DEFAULT_ANDROID_REDIRECT_URI = "com.dynast.airtether:/oauth2redirect"
        const val DEFAULT_IOS_REDIRECT_URI = "com.dynast.airtether:/oauth2redirect"
        const val DEFAULT_DESKTOP_REDIRECT_URI = "http://127.0.0.1:0/callback"
    }
}

/**
 * Loads the platform-specific OAuth configuration (injected via local.properties,
 * Info.plist/xcconfig, or environment variables — never committed to Git).
 */
expect fun loadDefaultGoogleOAuthConfig(): GoogleOAuthConfig
