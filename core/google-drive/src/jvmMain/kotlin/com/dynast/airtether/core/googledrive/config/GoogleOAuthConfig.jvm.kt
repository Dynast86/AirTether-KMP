package com.dynast.airtether.core.googledrive.config

import java.io.File
import java.util.Properties

/**
 * Loads Desktop Google OAuth configuration from:
 * 1. Environment variables: `AIRTETHER_GOOGLE_DESKTOP_CLIENT_ID`, `AIRTETHER_GOOGLE_DESKTOP_CLIENT_SECRET`
 * 2. JVM system properties: `airtether.google.desktop.clientId`, `airtether.google.desktop.clientSecret`
 * 3. Project root `local.properties` keys: `GOOGLE_OAUTH_DESKTOP_CLIENT_ID`, `GOOGLE_OAUTH_DESKTOP_CLIENT_SECRET`
 */
actual fun loadDefaultGoogleOAuthConfig(): GoogleOAuthConfig {
    val localProps = loadLocalPropertiesIfPresent()
    val clientId = System.getenv("AIRTETHER_GOOGLE_DESKTOP_CLIENT_ID")
        ?: System.getProperty("airtether.google.desktop.clientId")
        ?: localProps.getProperty("GOOGLE_OAUTH_DESKTOP_CLIENT_ID")
        ?: ""
    val clientSecret = System.getenv("AIRTETHER_GOOGLE_DESKTOP_CLIENT_SECRET")
        ?: System.getProperty("airtether.google.desktop.clientSecret")
        ?: localProps.getProperty("GOOGLE_OAUTH_DESKTOP_CLIENT_SECRET")
        ?.takeIf { it.isNotBlank() }

    return GoogleOAuthConfig(
        clientId = clientId.trim(),
        clientSecret = clientSecret?.trim()?.takeIf { it.isNotEmpty() },
        redirectUri = GoogleOAuthConfig.DEFAULT_DESKTOP_REDIRECT_URI,
    )
}

private fun loadLocalPropertiesIfPresent(): Properties {
    val props = Properties()
    val candidates = listOf(
        File("local.properties"),
        File("../local.properties"),
    )
    val file = candidates.firstOrNull { it.isFile } ?: return props
    runCatching {
        file.inputStream().use { props.load(it) }
    }
    return props
}
