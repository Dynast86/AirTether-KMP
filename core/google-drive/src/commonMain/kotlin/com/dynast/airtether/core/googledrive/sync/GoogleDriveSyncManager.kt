package com.dynast.airtether.core.googledrive.sync

import com.dynast.airtether.core.googledrive.api.GoogleDriveClient
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Manages background Google Drive uploads with bounded concurrency so large RAW uploads
 * never starve live Wi-Fi FTP / USB PTP tethering transfers.
 */
class GoogleDriveSyncManager(
    private val authManager: GoogleDriveAuthManager,
    private val driveClient: GoogleDriveClient = GoogleDriveClient(
        accessTokenProvider = authManager::getValidAccessToken,
    ),
    private val fileReader: suspend (String) -> ByteArray? = ::readLocalFileBytes,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    maxConcurrentUploads: Int = 2,
) {
    private val uploadSemaphore = Semaphore(maxConcurrentUploads.coerceAtLeast(1))

    private val _settings = MutableStateFlow(DriveSyncSettings())
    val settings: StateFlow<DriveSyncSettings> = _settings.asStateFlow()

    private val _uploadStatuses = MutableStateFlow<Map<String, DriveUploadStatus>>(emptyMap())
    val uploadStatuses: StateFlow<Map<String, DriveUploadStatus>> = _uploadStatuses.asStateFlow()

    fun setAutoUploadEnabled(enabled: Boolean) {
        _settings.update { it.copy(autoUploadEnabled = enabled) }
    }

    fun updateFormatFilter(includeRaw: Boolean, includeJpg: Boolean) {
        _settings.update { it.copy(includeRaw = includeRaw, includeJpg = includeJpg) }
    }

    /**
     * Called automatically when a tethered photo finishes transferring locally.
     * Enqueues the upload only if signed in, auto-upload is enabled, and the format is allowed.
     */
    fun onPhotoIngested(
        itemId: String,
        sessionName: String,
        fileName: String,
        localUri: String,
        isRaw: Boolean,
    ) {
        val currentSettings = _settings.value
        if (!currentSettings.autoUploadEnabled) return
        if (authManager.authState.value !is GoogleAuthState.SignedIn) return
        if (isRaw && !currentSettings.includeRaw) return
        if (!isRaw && !currentSettings.includeJpg) return

        enqueueUpload(
            itemId = itemId,
            sessionName = sessionName,
            fileName = fileName,
            localUri = localUri,
        )
    }

    /**
     * Manually or automatically enqueues a single item for upload to `AirTether/<sessionName>/<fileName>`.
     */
    fun enqueueUpload(
        itemId: String,
        sessionName: String,
        fileName: String,
        localUri: String?,
    ) {
        val existing = _uploadStatuses.value[itemId]
        if (existing is DriveUploadStatus.Queued || existing is DriveUploadStatus.Uploading || existing is DriveUploadStatus.Uploaded) {
            return
        }
        if (authManager.authState.value !is GoogleAuthState.SignedIn) {
            setStatus(itemId, DriveUploadStatus.Failed("Sign in to Google Drive first"))
            return
        }
        if (localUri.isNullOrBlank()) {
            setStatus(itemId, DriveUploadStatus.Failed("Local file is not available yet"))
            return
        }

        println("[GoogleDriveSync] ENQUEUE '$fileName' (id=$itemId, session='$sessionName', uri=$localUri)")
        setStatus(itemId, DriveUploadStatus.Queued)
        scope.launch {
            uploadSemaphore.withPermit {
                setStatus(itemId, DriveUploadStatus.Uploading(0.02f))
                println("[GoogleDriveSync] READING '$fileName' from $localUri...")
                val readResult = runCatching { fileReader(localUri) }
                val bytes = readResult.getOrNull()
                if (bytes == null) {
                    val detail = readResult.exceptionOrNull()?.message?.let { ": $it" } ?: ""
                    val reason = "Could not read local file ($localUri)$detail"
                    println("[GoogleDriveSync] FAILED '$fileName': $reason")
                    setStatus(itemId, DriveUploadStatus.Failed(reason))
                    return@withPermit
                }
                println("[GoogleDriveSync] READ OK '$fileName' (${bytes.size} bytes), starting Drive upload...")
                val result = driveClient.uploadFile(
                    sessionName = sessionName,
                    fileName = fileName,
                    bytes = bytes,
                    onProgress = { progress ->
                        setStatus(itemId, DriveUploadStatus.Uploading(progress))
                    },
                )
                result.fold(
                    onSuccess = { uploaded ->
                        println("[GoogleDriveSync] UPLOADED '$fileName' -> id=${uploaded.id}, folderId=${uploaded.folderId}")
                        setStatus(itemId, DriveUploadStatus.Uploaded(uploaded.id))
                    },
                    onFailure = { err ->
                        val reason = err.message ?: err::class.simpleName ?: "Drive upload failed"
                        println("[GoogleDriveSync] FAILED '$fileName': $reason")
                        setStatus(itemId, DriveUploadStatus.Failed(reason))
                    },
                )
            }
        }
    }

    fun clearStatuses() {
        driveClient.clearFolderCache()
        _uploadStatuses.value = emptyMap()
    }

    private fun setStatus(itemId: String, status: DriveUploadStatus) {
        _uploadStatuses.update { it + (itemId to status) }
    }
}
