package com.dynast.airtether.core.googledrive.config

import android.content.Context

/**
 * Holds Android application context and OAuth configuration supplied at startup by MainActivity
 * (loaded from local.properties -> generated string resource, never committed to Git).
 */
object AndroidGoogleOAuthContext {
    @Volatile
    var appContext: Context? = null

    @Volatile
    var configuredClientId: String = ""

    @Volatile
    var configuredRedirectUri: String = GoogleOAuthConfig.DEFAULT_ANDROID_REDIRECT_URI
}

actual fun loadDefaultGoogleOAuthConfig(): GoogleOAuthConfig {
    return GoogleOAuthConfig(
        clientId = AndroidGoogleOAuthContext.configuredClientId.trim(),
        clientSecret = null, // Native Android OAuth clients use PKCE without a client secret
        redirectUri = AndroidGoogleOAuthContext.configuredRedirectUri.trim()
            .ifEmpty { GoogleOAuthConfig.DEFAULT_ANDROID_REDIRECT_URI },
    )
}
