package com.dynast.airtether.core.googledrive.config

import platform.Foundation.NSBundle

/**
 * Loads iOS Google OAuth configuration from `Info.plist` keys:
 * - `GoogleOAuthClientId` (populated via `Config.xcconfig` / `$(GOOGLE_OAUTH_IOS_CLIENT_ID)`)
 * - `GoogleOAuthRedirectUri` (optional; defaults to `com.dynast.airtether:/oauth2redirect`)
 */
actual fun loadDefaultGoogleOAuthConfig(): GoogleOAuthConfig {
    val bundle = NSBundle.mainBundle
    val clientId = (bundle.objectForInfoDictionaryKey("GoogleOAuthClientId") as? String).orEmpty().trim()
    val redirectUri = (bundle.objectForInfoDictionaryKey("GoogleOAuthRedirectUri") as? String)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: GoogleOAuthConfig.DEFAULT_IOS_REDIRECT_URI

    return GoogleOAuthConfig(
        clientId = clientId,
        clientSecret = null,
        redirectUri = redirectUri,
    )
}
