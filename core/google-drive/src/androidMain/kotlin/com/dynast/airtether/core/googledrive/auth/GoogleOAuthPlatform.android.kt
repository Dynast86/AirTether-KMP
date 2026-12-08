package com.dynast.airtether.core.googledrive.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.dynast.airtether.core.googledrive.config.AndroidGoogleOAuthContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal actual fun secureRandomBytes(size: Int): ByteArray {
    return ByteArray(size).also { SecureRandom().nextBytes(it) }
}

internal actual fun currentEpochMillis(): Long = System.currentTimeMillis()

internal actual fun createDefaultHttpClient(): HttpClient = HttpClient(OkHttp) {
    engine {
        config {
            connectTimeout(20, TimeUnit.SECONDS)
            readTimeout(45, TimeUnit.SECONDS)
            writeTimeout(45, TimeUnit.SECONDS)
            callTimeout(60, TimeUnit.SECONDS)
            retryOnConnectionFailure(true)
        }
    }
}

/**
 * Bridges Android Activity deep-link redirect callbacks (`com.dynast.airtether:/oauth2redirect`)
 * back into the suspending [GoogleAuthBrowserLauncher] flow.
 */
object AndroidGoogleOAuthBridge {
    @Volatile
    private var pendingCallback: CompletableDeferred<OAuthCallbackResult>? = null

    fun createPendingCallback(): CompletableDeferred<OAuthCallbackResult> {
        pendingCallback?.complete(OAuthCallbackResult.Cancelled)
        return CompletableDeferred<OAuthCallbackResult>().also { pendingCallback = it }
    }

    /**
     * Call from `MainActivity.onCreate` and `MainActivity.onNewIntent` whenever an Intent
     * with the OAuth redirect scheme arrives.
     */
    fun handleRedirectIntent(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return handleRedirectUri(data)
    }

    fun handleRedirectUri(uri: Uri): Boolean {
        val deferred = pendingCallback ?: return false
        val expectedRedirect = Uri.parse(AndroidGoogleOAuthContext.configuredRedirectUri)
        if (uri.scheme != expectedRedirect.scheme) return false
        if (!expectedRedirect.path.isNullOrEmpty() && uri.path != expectedRedirect.path) return false

        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            deferred.complete(
                OAuthCallbackResult.Error(
                    error = error,
                    description = uri.getQueryParameter("error_description"),
                )
            )
            pendingCallback = null
            return true
        }
        val code = uri.getQueryParameter("code")
        val state = uri.getQueryParameter("state")
        if (!code.isNullOrBlank()) {
            deferred.complete(OAuthCallbackResult.Success(code = code, state = state))
            pendingCallback = null
            return true
        }
        return false
    }

    fun cancelPendingIfActive() {
        pendingCallback?.takeIf { !it.isCompleted }?.complete(OAuthCallbackResult.Cancelled)
        pendingCallback = null
    }
}

private class AndroidCustomTabsBrowserLauncher : GoogleAuthBrowserLauncher {
    override suspend fun launchAndAwaitCallback(
        authUrl: String,
        redirectUri: String,
        expectedState: String,
    ): OAuthCallbackResult {
        val context = AndroidGoogleOAuthContext.appContext
            ?: return OAuthCallbackResult.Error("android_context_missing", "Android context is not initialized")

        val deferred = AndroidGoogleOAuthBridge.createPendingCallback()
        withContext(Dispatchers.Main) {
            runCatching {
                val customTabsIntent = CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .build()
                customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTabsIntent.launchUrl(context, Uri.parse(authUrl))
            }.onFailure {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
        return deferred.await()
    }
}

actual fun createPlatformAuthBrowserLauncher(): GoogleAuthBrowserLauncher =
    AndroidCustomTabsBrowserLauncher()

/**
 * Encrypts OAuth tokens using an Android Keystore AES-256-GCM key before persisting to SharedPreferences.
 */
private class AndroidKeystoreTokenStore : OAuthTokenStore {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): GoogleOAuthTokens? = withContext(Dispatchers.IO) {
        val prefs = prefs() ?: return@withContext null
        val encoded = prefs.getString(KEY_ENCRYPTED_TOKENS, null) ?: return@withContext null
        runCatching {
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            if (raw.size <= GCM_IV_LENGTH) return@runCatching null
            val iv = raw.copyOfRange(0, GCM_IV_LENGTH)
            val cipherText = raw.copyOfRange(GCM_IV_LENGTH, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainJson = cipher.doFinal(cipherText).decodeToString()
            json.decodeFromString<GoogleOAuthTokens>(plainJson)
        }.getOrNull()
    }

    override suspend fun save(tokens: GoogleOAuthTokens) = withContext(Dispatchers.IO) {
        val prefs = prefs() ?: return@withContext
        val plainBytes = json.encodeToString(tokens).encodeToByteArray()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        val combined = ByteArray(iv.size + encrypted.size)
        iv.copyInto(combined, destinationOffset = 0)
        encrypted.copyInto(combined, destinationOffset = iv.size)
        prefs.edit()
            .putString(KEY_ENCRYPTED_TOKENS, Base64.encodeToString(combined, Base64.NO_WRAP))
            .apply()
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        prefs()?.edit()?.remove(KEY_ENCRYPTED_TOKENS)?.apply()
        Unit
    }

    private fun prefs() = AndroidGoogleOAuthContext.appContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "airtether_google_oauth"
        private const val KEY_ENCRYPTED_TOKENS = "encrypted_tokens_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "airtether_google_oauth_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}

actual fun createPlatformTokenStore(): OAuthTokenStore = AndroidKeystoreTokenStore()
