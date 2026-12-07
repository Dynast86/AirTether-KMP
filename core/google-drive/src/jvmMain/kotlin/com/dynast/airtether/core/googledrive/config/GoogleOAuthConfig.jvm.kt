package com.dynast.airtether.core.googledrive.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Properties

/**
 * Loads Desktop Google OAuth configuration with the following priority:
 * 1. Environment variables: `AIRTETHER_GOOGLE_DESKTOP_CLIENT_ID`, `AIRTETHER_GOOGLE_DESKTOP_CLIENT_SECRET`
 * 2. JVM system properties: `airtether.google.desktop.clientId`, `airtether.google.desktop.clientSecret`
 * 3. Project root `local.properties`: `GOOGLE_OAUTH_DESKTOP_CLIENT_ID`, `GOOGLE_OAUTH_DESKTOP_CLIENT_SECRET`
 * 4. Google Cloud Console downloaded JSON (`client_secret_*.json`) placed in the project root,
 *    parent directory (when running from `:desktopApp`), or `~/.airtether/`.
 */
actual fun loadDefaultGoogleOAuthConfig(): GoogleOAuthConfig {
    val localProps = loadLocalPropertiesIfPresent()
    val jsonCredentials = loadClientSecretJsonIfPresent()

    val clientId = System.getenv("AIRTETHER_GOOGLE_DESKTOP_CLIENT_ID")
        ?: System.getProperty("airtether.google.desktop.clientId")
        ?: localProps.getProperty("GOOGLE_OAUTH_DESKTOP_CLIENT_ID")?.takeIf { it.isNotBlank() }
        ?: jsonCredentials?.clientId
        ?: ""
    val clientSecret = System.getenv("AIRTETHER_GOOGLE_DESKTOP_CLIENT_SECRET")
        ?: System.getProperty("airtether.google.desktop.clientSecret")
        ?: localProps.getProperty("GOOGLE_OAUTH_DESKTOP_CLIENT_SECRET")?.takeIf { it.isNotBlank() }
        ?: jsonCredentials?.clientSecret

    return GoogleOAuthConfig(
        clientId = clientId.trim(),
        clientSecret = clientSecret?.trim()?.takeIf { it.isNotEmpty() },
        redirectUri = GoogleOAuthConfig.DEFAULT_DESKTOP_REDIRECT_URI,
    )
}

internal fun parseGoogleClientSecretJson(rawJson: String): DesktopJsonCredentials? {
    val json = Json { ignoreUnknownKeys = true }
    return runCatching {
        val wrapper = json.decodeFromString<GoogleClientSecretJsonWrapper>(rawJson)
        val entry = wrapper.installed ?: wrapper.web ?: return@runCatching null
        if (entry.clientId.isBlank()) return@runCatching null
        DesktopJsonCredentials(
            clientId = entry.clientId.trim(),
            clientSecret = entry.clientSecret?.trim()?.takeIf { it.isNotEmpty() },
        )
    }.getOrNull()
}

internal data class DesktopJsonCredentials(
    val clientId: String,
    val clientSecret: String?,
)

@Serializable
private data class GoogleClientSecretJsonWrapper(
    val installed: GoogleClientSecretEntry? = null,
    val web: GoogleClientSecretEntry? = null,
)

@Serializable
private data class GoogleClientSecretEntry(
    @SerialName("client_id") val clientId: String = "",
    @SerialName("client_secret") val clientSecret: String? = null,
)

private fun loadClientSecretJsonIfPresent(): DesktopJsonCredentials? {
    val searchDirs = listOfNotNull(
        File("."),
        File(".."),
        System.getProperty("user.home")?.let { File(it, ".airtether") },
    )
    for (dir in searchDirs) {
        val match = dir.listFiles { file ->
            file.isFile && file.name.startsWith("client_secret_") && file.name.endsWith(".json")
        }?.sortedBy { it.name }?.firstOrNull() ?: continue
        val parsed = runCatching { parseGoogleClientSecretJson(match.readText(Charsets.UTF_8)) }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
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
