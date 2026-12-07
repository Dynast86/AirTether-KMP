package com.dynast.airtether.core.googledrive.api

import com.dynast.airtether.core.googledrive.auth.createDefaultHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class DriveUploadedFile(
    val id: String,
    val name: String,
    val folderId: String,
)

/**
 * Pure KMP Google Drive API v3 client using the `drive.file` scope.
 *
 * Automatically manages the `AirTether/<sessionName>` folder hierarchy and uploads
 * large RAW/JPG files via Google Drive resumable upload sessions with chunked progress.
 */
class GoogleDriveClient(
    private val accessTokenProvider: suspend () -> Result<String>,
    private val httpClient: HttpClient = createDefaultHttpClient(),
    private val rootFolderName: String = DEFAULT_ROOT_FOLDER_NAME,
    private val chunkSizeBytes: Int = DEFAULT_CHUNK_SIZE_BYTES,
    private val multipartThresholdBytes: Int = DEFAULT_MULTIPART_THRESHOLD_BYTES,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }
    private val folderMutex = Mutex()
    private var cachedRootFolderId: String? = null
    private val cachedSessionFolders = mutableMapOf<String, String>()

    fun clearFolderCache() {
        cachedRootFolderId = null
        cachedSessionFolders.clear()
    }

    suspend fun ensureSessionFolder(sessionName: String): Result<String> = runCatching {
        val safeSession = sanitizeFolderName(sessionName)
        folderMutex.withLock {
            cachedSessionFolders[safeSession]?.let { return@runCatching it }
            println("[GoogleDrive] Ensuring session folder '$rootFolderName/$safeSession'...")
            val accessToken = accessTokenProvider().getOrThrow()
            val rootId = cachedRootFolderId ?: findOrCreateFolder(
                accessToken = accessToken,
                folderName = rootFolderName,
                parentId = null,
            ).also { cachedRootFolderId = it }

            findOrCreateFolder(
                accessToken = accessToken,
                folderName = safeSession,
                parentId = rootId,
            ).also {
                cachedSessionFolders[safeSession] = it
                println("[GoogleDrive] Session folder ready: '$rootFolderName/$safeSession' (id=$it)")
            }
        }
    }

    suspend fun uploadFile(
        sessionName: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String = mimeTypeForFileName(fileName),
        onProgress: (Float) -> Unit = {},
    ): Result<DriveUploadedFile> = runCatching {
        println("[GoogleDrive] uploadFile start: name='$fileName', size=${bytes.size} bytes, mimeType=$mimeType, session='$sessionName'")
        val folderId = ensureSessionFolder(sessionName).getOrThrow()
        val accessToken = accessTokenProvider().getOrThrow()

        val metadataJson = json.encodeToString(
            CreateFileMetadataRequest(
                name = fileName,
                parents = listOf(folderId),
                mimeType = mimeType,
            )
        )

        // For files <= 5 MiB (e.g. JPGs), use single-request POST uploadType=multipart
        // to avoid HTTP PUT/308 interference on restricted corporate networks.
        if (bytes.size <= multipartThresholdBytes) {
            return@runCatching uploadMultipart(
                accessToken = accessToken,
                folderId = folderId,
                fileName = fileName,
                metadataJson = metadataJson,
                bytes = bytes,
                mimeType = mimeType,
                onProgress = onProgress,
            )
        }

        // 1. Initiate resumable upload session (for large RAW files > 5 MiB)
        println("[GoogleDrive] Initiating resumable upload session for '$fileName' (folderId=$folderId)...")
        val initResponse = httpClient.post(DRIVE_UPLOAD_ENDPOINT) {
            parameter("uploadType", "resumable")
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            header("X-Upload-Content-Type", mimeType)
            header("X-Upload-Content-Length", bytes.size.toString())
            setBody(ByteArrayContent(metadataJson.encodeToByteArray(), ContentType.Application.Json))
        }
        println("[GoogleDrive] Resumable init HTTP ${initResponse.status.value} for '$fileName'")
        if (!initResponse.status.isSuccess()) {
            error("Failed to start Drive upload (${initResponse.status.value}): ${initResponse.bodyAsText()}")
        }
        val uploadSessionUri = initResponse.headers[HttpHeaders.Location]
            ?: error("Google Drive resumable upload did not return a Location header")
        onProgress(0.05f)

        // 2. Upload file in chunks (must be multiples of 256 KiB except final chunk)
        val totalSize = bytes.size
        if (totalSize == 0) {
            val emptyResponse = httpClient.put(uploadSessionUri) {
                header(HttpHeaders.ContentLength, "0")
                setBody(ByteArrayContent(ByteArray(0), ContentType.parse(mimeType)))
            }
            if (!emptyResponse.status.isSuccess()) {
                error("Drive upload failed (${emptyResponse.status.value}): ${emptyResponse.bodyAsText()}")
            }
            onProgress(1f)
            val created = json.decodeFromString<DriveFileDto>(emptyResponse.bodyAsText())
            return@runCatching DriveUploadedFile(id = created.id, name = created.name, folderId = folderId)
        }

        val effectiveChunkSize = chunkSizeBytes.coerceAtLeast(MIN_RESUMABLE_CHUNK_BYTES)
        var offset = 0
        var lastResponseBody = ""
        while (offset < totalSize) {
            val endExclusive = minOf(offset + effectiveChunkSize, totalSize)
            val chunk = bytes.copyOfRange(offset, endExclusive)
            val lastByteIndex = endExclusive - 1
            val contentRange = "bytes $offset-$lastByteIndex/$totalSize"

            println("[GoogleDrive] PUT chunk '$fileName': $contentRange (${chunk.size} bytes)...")
            val chunkResponse = httpClient.put(uploadSessionUri) {
                header("Content-Range", contentRange)
                setBody(ByteArrayContent(chunk, ContentType.parse(mimeType)))
            }
            val code = chunkResponse.status.value
            println("[GoogleDrive] PUT chunk '$fileName' response: HTTP $code")
            if (code == 308) {
                // Resume Incomplete — chunk accepted, continue with next chunk
                offset = endExclusive
                onProgress((offset.toFloat() / totalSize.toFloat()).coerceIn(0.05f, 0.99f))
            } else if (chunkResponse.status.isSuccess()) {
                offset = endExclusive
                lastResponseBody = chunkResponse.bodyAsText()
                onProgress(1f)
            } else {
                error("Drive chunk upload failed ($code): ${chunkResponse.bodyAsText()}")
            }
        }

        val created = json.decodeFromString<DriveFileDto>(lastResponseBody)
        DriveUploadedFile(
            id = created.id,
            name = created.name,
            folderId = folderId,
        )
    }

    private suspend fun uploadMultipart(
        accessToken: String,
        folderId: String,
        fileName: String,
        metadataJson: String,
        bytes: ByteArray,
        mimeType: String,
        onProgress: (Float) -> Unit,
    ): DriveUploadedFile {
        val boundary = "airtether_drive_boundary_7f9a3c"
        val prefix = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$boundary\r\n")
            append("Content-Type: $mimeType\r\n\r\n")
        }.encodeToByteArray()
        val suffix = "\r\n--$boundary--\r\n".encodeToByteArray()

        val body = ByteArray(prefix.size + bytes.size + suffix.size)
        prefix.copyInto(body, destinationOffset = 0)
        bytes.copyInto(body, destinationOffset = prefix.size)
        suffix.copyInto(body, destinationOffset = prefix.size + bytes.size)

        onProgress(0.10f)
        println("[GoogleDrive] POST multipart upload '$fileName' (${bytes.size} bytes, body=${body.size} bytes, folderId=$folderId)...")
        val response = httpClient.post(DRIVE_UPLOAD_ENDPOINT) {
            parameter("uploadType", "multipart")
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            setBody(
                ByteArrayContent(
                    bytes = body,
                    contentType = ContentType.parse("multipart/related; boundary=$boundary"),
                )
            )
        }
        println("[GoogleDrive] POST multipart '$fileName' response: HTTP ${response.status.value}")
        if (!response.status.isSuccess()) {
            error("Drive multipart upload failed (${response.status.value}): ${response.bodyAsText()}")
        }
        onProgress(1f)
        val created = json.decodeFromString<DriveFileDto>(response.bodyAsText())
        return DriveUploadedFile(
            id = created.id,
            name = created.name,
            folderId = folderId,
        )
    }

    private suspend fun findOrCreateFolder(
        accessToken: String,
        folderName: String,
        parentId: String?,
    ): String {
        val escapedName = folderName.replace("'", "\\'")
        val query = buildString {
            append("name = '")
            append(escapedName)
            append("' and mimeType = '")
            append(FOLDER_MIME_TYPE)
            append("' and trashed = false")
            if (parentId != null) {
                append(" and '")
                append(parentId)
                append("' in parents")
            }
        }
        val listResponse = httpClient.get(DRIVE_FILES_ENDPOINT) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            parameter("q", query)
            parameter("fields", "files(id,name)")
            parameter("pageSize", "1")
        }
        if (listResponse.status.isSuccess()) {
            val existing = json.decodeFromString<DriveFileListDto>(listResponse.bodyAsText())
                .files
                .firstOrNull()
            if (existing != null) {
                return existing.id
            }
        }

        val createBody = json.encodeToString(
            CreateFileMetadataRequest(
                name = folderName,
                mimeType = FOLDER_MIME_TYPE,
                parents = parentId?.let { listOf(it) },
            )
        )
        val createResponse = httpClient.post(DRIVE_FILES_ENDPOINT) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            setBody(ByteArrayContent(createBody.encodeToByteArray(), ContentType.Application.Json))
        }
        if (!createResponse.status.isSuccess()) {
            error("Failed to create Drive folder '$folderName' (${createResponse.status.value}): ${createResponse.bodyAsText()}")
        }
        return json.decodeFromString<DriveFileDto>(createResponse.bodyAsText()).id
    }

    private fun sanitizeFolderName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        return cleaned.ifEmpty { "Default_Session" }
    }

    @Serializable
    private data class CreateFileMetadataRequest(
        val name: String,
        val mimeType: String? = null,
        val parents: List<String>? = null,
    )

    @Serializable
    private data class DriveFileListDto(
        val files: List<DriveFileDto> = emptyList(),
    )

    @Serializable
    private data class DriveFileDto(
        val id: String,
        val name: String = "",
    )

    companion object {
        const val DEFAULT_ROOT_FOLDER_NAME = "AirTether"
        const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
        const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"

        // Google Drive resumable upload chunks must be multiples of 256 KiB.
        const val MIN_RESUMABLE_CHUNK_BYTES = 256 * 1024
        const val DEFAULT_CHUNK_SIZE_BYTES = 512 * 1024 // 512 KiB chunks for reliable resumable progress
        const val DEFAULT_MULTIPART_THRESHOLD_BYTES = 5 * 1024 * 1024 // Google Drive API v3 multipart limit (5 MiB)

        fun mimeTypeForFileName(fileName: String): String {
            return when (fileName.substringAfterLast('.', "").uppercase()) {
                "JPG", "JPEG" -> "image/jpeg"
                "PNG" -> "image/png"
                "HEIF", "HEIC" -> "image/heic"
                "DNG" -> "image/x-adobe-dng"
                "ARW" -> "image/x-sony-arw"
                "CR2" -> "image/x-canon-cr2"
                "CR3" -> "image/x-canon-cr3"
                "NEF" -> "image/x-nikon-nef"
                "RAF" -> "image/x-fuji-raf"
                "ORF" -> "image/x-olympus-orf"
                "RW2" -> "image/x-panasonic-rw2"
                "XMP" -> "application/rdf+xml"
                else -> "application/octet-stream"
            }
        }
    }
}
