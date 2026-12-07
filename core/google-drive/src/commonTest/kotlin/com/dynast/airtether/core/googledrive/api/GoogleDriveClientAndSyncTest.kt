package com.dynast.airtether.core.googledrive.api

import com.dynast.airtether.core.googledrive.auth.GoogleAuthBrowserLauncher
import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import com.dynast.airtether.core.googledrive.auth.GoogleOAuthTokens
import com.dynast.airtether.core.googledrive.auth.OAuthCallbackResult
import com.dynast.airtether.core.googledrive.auth.OAuthTokenStore
import com.dynast.airtether.core.googledrive.config.GoogleOAuthConfig
import com.dynast.airtether.core.googledrive.sync.DriveUploadStatus
import com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GoogleDriveClientAndSyncTest {

    @Test
    fun mimeTypesHandleRawAndJpgExtensions() {
        assertEquals("image/x-sony-arw", GoogleDriveClient.mimeTypeForFileName("_DSC1048.ARW"))
        assertEquals("image/x-canon-cr3", GoogleDriveClient.mimeTypeForFileName("IMG_001.CR3"))
        assertEquals("image/x-nikon-nef", GoogleDriveClient.mimeTypeForFileName("DSC_0001.NEF"))
        assertEquals("image/jpeg", GoogleDriveClient.mimeTypeForFileName("IMG_001.JPG"))
    }

    @Test
    fun uploadsRawFileInResumableChunksAndCachesFolders() = runTest {
        var folderCreateCount = 0
        var chunkUploadCalls = 0
        val uploadSessionUrl = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&upload_id=abc"

        val mockEngine = MockEngine { request ->
            val url = request.url.toString()
            when {
                url.startsWith(GoogleDriveClient.DRIVE_FILES_ENDPOINT) && request.method == HttpMethod.Get -> {
                    respond(
                        content = """{"files":[]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                url == GoogleDriveClient.DRIVE_FILES_ENDPOINT && request.method == HttpMethod.Post -> {
                    folderCreateCount++
                    val folderId = if (folderCreateCount == 1) "root-airtether" else "session-s01"
                    respond(
                        content = """{"id":"$folderId","name":"folder"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                url.startsWith(GoogleDriveClient.DRIVE_UPLOAD_ENDPOINT) && request.method == HttpMethod.Post -> {
                    respond(
                        content = "",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.Location, uploadSessionUrl),
                    )
                }
                url == uploadSessionUrl && request.method == HttpMethod.Put -> {
                    chunkUploadCalls++
                    if (chunkUploadCalls == 1) {
                        respond(content = "", status = HttpStatusCode(308, "Resume Incomplete"))
                    } else {
                        respond(
                            content = """{"id":"drive-file-99","name":"_DSC1048.ARW"}""",
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    }
                }
                else -> error("Unexpected request: ${request.method} $url")
            }
        }

        val client = GoogleDriveClient(
            accessTokenProvider = { Result.success("valid-token") },
            httpClient = HttpClient(mockEngine),
            chunkSizeBytes = GoogleDriveClient.MIN_RESUMABLE_CHUNK_BYTES,
            multipartThresholdBytes = 0,
        )

        val progressEvents = mutableListOf<Float>()
        val rawPayload = ByteArray(GoogleDriveClient.MIN_RESUMABLE_CHUNK_BYTES + 1024) { 0x42 }
        val result = client.uploadFile(
            sessionName = "Studio_Portrait_S01",
            fileName = "_DSC1048.ARW",
            bytes = rawPayload,
            onProgress = { progressEvents += it },
        )

        val uploaded = result.getOrThrow()
        assertEquals("drive-file-99", uploaded.id)
        assertEquals("session-s01", uploaded.folderId)
        assertEquals(2, folderCreateCount)
        assertEquals(2, chunkUploadCalls)
        assertTrue(progressEvents.last() == 1f)
    }

    @Test
    fun uploadsSmallJpgViaMultipartPostWithoutPut() = runTest {
        var multipartPostCalls = 0
        val mockEngine = MockEngine { request ->
            val url = request.url.toString()
            when {
                url.startsWith(GoogleDriveClient.DRIVE_FILES_ENDPOINT) && request.method == HttpMethod.Get -> {
                    respond(
                        content = """{"files":[{"id":"existing-folder","name":"AirTether"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                url.startsWith(GoogleDriveClient.DRIVE_UPLOAD_ENDPOINT) &&
                    url.contains("uploadType=multipart") &&
                    request.method == HttpMethod.Post -> {
                    multipartPostCalls++
                    respond(
                        content = """{"id":"drive-jpg-1","name":"20240522_192146.jpg"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("Unexpected request: ${request.method} $url")
            }
        }

        val client = GoogleDriveClient(
            accessTokenProvider = { Result.success("valid-token") },
            httpClient = HttpClient(mockEngine),
        )

        val uploaded = client.uploadFile(
            sessionName = "Studio_Portrait_S01",
            fileName = "20240522_192146.jpg",
            bytes = ByteArray(1024) { 0x11 },
        ).getOrThrow()

        assertEquals("drive-jpg-1", uploaded.id)
        assertEquals(1, multipartPostCalls)
    }

    @Test
    fun syncManagerRespectsAutoUploadToggleAndUploadsOnIngest() = runTest {
        val mockEngine = MockEngine { request ->
            val url = request.url.toString()
            when {
                url.startsWith(GoogleDriveClient.DRIVE_FILES_ENDPOINT) && request.method == HttpMethod.Get -> {
                    respond(
                        content = """{"files":[{"id":"existing-folder","name":"AirTether"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                url.startsWith(GoogleDriveClient.DRIVE_UPLOAD_ENDPOINT) &&
                    url.contains("uploadType=multipart") &&
                    request.method == HttpMethod.Post -> {
                    respond(
                        content = """{"id":"uploaded-raw-1","name":"_DSC2001.ARW"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("Unexpected request: ${request.method} $url")
            }
        }

        val tokenStore = object : OAuthTokenStore {
            private var tokens: GoogleOAuthTokens? = GoogleOAuthTokens(
                accessToken = "token-ok",
                refreshToken = "refresh-ok",
                expiresAtEpochMillis = Long.MAX_VALUE / 2,
                userEmail = "studio@example.com",
            )
            override suspend fun load(): GoogleOAuthTokens? = tokens
            override suspend fun save(tokens: GoogleOAuthTokens) { this.tokens = tokens }
            override suspend fun clear() { tokens = null }
        }
        val authManager = GoogleDriveAuthManager(
            configProvider = {
                GoogleOAuthConfig(
                    clientId = "client.apps.googleusercontent.com",
                    redirectUri = GoogleOAuthConfig.DEFAULT_DESKTOP_REDIRECT_URI,
                )
            },
            browserLauncher = object : GoogleAuthBrowserLauncher {
                override suspend fun launchAndAwaitCallback(
                    authUrl: String,
                    redirectUri: String,
                    expectedState: String,
                ): OAuthCallbackResult = OAuthCallbackResult.Cancelled
            },
            tokenStore = tokenStore,
        )
        authManager.restoreSession()

        val syncManager = GoogleDriveSyncManager(
            authManager = authManager,
            driveClient = GoogleDriveClient(
                accessTokenProvider = authManager::getValidAccessToken,
                httpClient = HttpClient(mockEngine),
            ),
            fileReader = { ByteArray(1024) { 1 } },
            scope = this,
        )

        // Auto-upload off by default -> should not enqueue
        syncManager.onPhotoIngested("item_1", "SessionA", "_DSC2001.ARW", "/tmp/a.arw", isRaw = true)
        assertEquals(null, syncManager.uploadStatuses.value["item_1"])

        // Enable auto-upload -> should upload automatically
        syncManager.setAutoUploadEnabled(true)
        syncManager.onPhotoIngested("item_1", "SessionA", "_DSC2001.ARW", "/tmp/a.arw", isRaw = true)
        val completedMap = syncManager.uploadStatuses.first { statuses ->
            statuses["item_1"] is DriveUploadStatus.Uploaded || statuses["item_1"] is DriveUploadStatus.Failed
        }
        val status = assertIs<DriveUploadStatus.Uploaded>(completedMap["item_1"])
        assertEquals("uploaded-raw-1", status.driveFileId)
    }
}
