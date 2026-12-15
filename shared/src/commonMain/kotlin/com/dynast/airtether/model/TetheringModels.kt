package com.dynast.airtether.model

import androidx.compose.runtime.Immutable
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.sync.DriveSyncSettings
import com.dynast.airtether.core.googledrive.sync.DriveUploadStatus
import com.dynast.airtether.domain.port.LiveViewFramePacket
import kotlin.math.roundToInt

/**
 * Represents the real-time ingestion status of a tethered media item via FTP (Port 2121) or USB PTP.
 */
sealed interface TransferStatus {
    data class Transferring(val progress: Float) : TransferStatus {
        val progressPercent: Int
            get() = (progress.coerceIn(0f, 1f) * 100).roundToInt()
    }

    data object Completed : TransferStatus

    data class Failed(val reason: String = "FTP stream interrupted") : TransferStatus
}

/**
 * Essential EXIF metadata parsed directly from embedded TIFF/JPEG headers.
 */
@Immutable
data class ExifMetadata(
    val shutterSpeed: String,
    val aperture: String,
    val iso: Int,
    val focalLength: String,
    val cameraModel: String
)

/**
 * Culling pick/reject flag compatible with Adobe Lightroom & Capture One workflows.
 */
enum class CullingFlag {
    UNFLAGGED,
    PICK,
    REJECT
}

/**
 * Color label metadata exported to `xmp:Label` in XMP sidecars.
 */
enum class ColorLabel(val xmpName: String, val colorHex: Long) {
    NONE("", 0x00000000),
    RED("Red", 0xFFEF4444),
    YELLOW("Yellow", 0xFFEAB308),
    GREEN("Green", 0xFF22C55E),
    BLUE("Blue", 0xFF3B82F6),
    PURPLE("Purple", 0xFFA855F7)
}

/**
 * Represents a single photo asset ingested during a tethering session.
 */
@Immutable
data class TetherMediaItem(
    val id: String,
    val fileName: String,
    val fileSize: Long,
    val transferStatus: TransferStatus,
    val localUri: String?,
    val exifMetadata: ExifMetadata?,
    val rating: Int = 0,
    val flag: CullingFlag = CullingFlag.UNFLAGGED,
    val colorLabel: ColorLabel = ColorLabel.NONE,
    val capturedAt: String = "10:42:00",
    val previewAccentHex: Long = 0xFF38BDF8,
    val previewUri: String? = null
) {
    val displayUri: String?
        get() = previewUri ?: localUri
    val extension: String
        get() = fileName.substringAfterLast('.', "").uppercase()

    val isRaw: Boolean
        get() = extension in RAW_EXTENSIONS

    val formatBadge: String
        get() = if (isRaw) "RAW" else "JPG"

    val isMockItem: Boolean
        get() = id.startsWith(MOCK_ID_PREFIX) || id.startsWith(LEGACY_MOCK_ID_PREFIX)

    val formattedFileSize: String
        get() {
            val mb = fileSize / (1024.0 * 1024.0)
            val roundedTenths = (mb * 10.0).roundToInt() / 10.0
            return "$roundedTenths MB"
        }

    companion object {
        private const val MOCK_ID_PREFIX = "mock-"
        private const val LEGACY_MOCK_ID_PREFIX = "item_"
        private val RAW_EXTENSIONS = setOf("ARW", "CR3", "CR2", "NEF", "RAF", "DNG", "ORF", "RW2")
    }
}

/**
 * Embedded FTP / USB PTP ingestion server status.
 */
sealed interface ServerStatus {
    data class Running(
        val ipAddress: String = "192.168.43.1",
        val port: Int = 2121
    ) : ServerStatus {
        val endpointLabel: String
            get() = "ftp://$ipAddress:$port"
    }

    data object Starting : ServerStatus

    data object Stopped : ServerStatus

    data class Error(val message: String) : ServerStatus
}

/**
 * Application color theme mode (Follow System / Light / Dark).
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Application display language override (Follow System / Korean / English).
 */
enum class AppLanguage {
    SYSTEM,
    KOREAN,
    ENGLISH
}

/**
 * Signed-in user profile (e.g. Google account for Google Photos sync & top-right avatar).
 */
@Immutable
data class UserProfile(
    val displayName: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null
) {
    val isSignedIn: Boolean
        get() = !email.isNullOrBlank()
}

/**
 * Single source of truth UI state for the Tethering screen (MVI / UDF).
 */
@Immutable
data class TetheringUiState(
    val serverStatus: ServerStatus = ServerStatus.Running(ipAddress = "192.168.43.1", port = 2121),
    val isLiveFollowEnabled: Boolean = true,
    val items: List<TetherMediaItem> = emptyList(),
    val selectedItemId: String? = null,
    val isExifOverlayVisible: Boolean = true,
    val sessionName: String = "Studio_Portrait_S01",
    val minRatingFilter: Int = 0,
    val flagFilter: CullingFlag? = null,
    val isPtpConnected: Boolean = false,
    val isLiveViewActive: Boolean = false,
    val liveViewFrame: LiveViewFramePacket? = null,
    val liveViewFpsOption: com.dynast.airtether.domain.port.LiveViewFpsOption =
        com.dynast.airtether.domain.port.LiveViewFpsOption.AUTO,
    val liveViewMeasuredFps: Int = 0,
    val ptpEndpointLabel: String? = null,
    val ptpErrorMessage: String? = null,
    val googleAuthState: GoogleAuthState = GoogleAuthState.SignedOut,
    val driveSyncSettings: DriveSyncSettings = DriveSyncSettings(),
    val driveUploadStatuses: Map<String, DriveUploadStatus> = emptyMap(),
    val isGoogleOAuthConfigured: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isDynamicColorEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val userProfile: UserProfile = UserProfile(),
) {
    val visibleItems: List<TetherMediaItem>
        get() = items.filter { item ->
            (minRatingFilter <= 0 || item.rating >= minRatingFilter) &&
                    (flagFilter == null || item.flag == flagFilter)
        }

    val selectedItem: TetherMediaItem?
        get() = visibleItems.find { it.id == selectedItemId } ?: visibleItems.firstOrNull() ?: items.firstOrNull()

    val completedCount: Int
        get() = items.count { it.transferStatus is TransferStatus.Completed }

    val transferringCount: Int
        get() = items.count { it.transferStatus is TransferStatus.Transferring }

    val driveUploadedCount: Int
        get() = driveUploadStatuses.values.count {
            it is DriveUploadStatus.Uploaded
        }

    val driveActiveUploadCount: Int
        get() = driveUploadStatuses.values.count {
            it is DriveUploadStatus.Queued ||
                    it is DriveUploadStatus.Uploading
        }

    val driveFailedUploadCount: Int
        get() = driveUploadStatuses.values.count {
            it is DriveUploadStatus.Failed
        }

    val selectedDriveUploadStatus: DriveUploadStatus?
        get() = selectedItem?.id?.let { driveUploadStatuses[it] }

    val latestDriveUploadError: String?
        get() = (selectedDriveUploadStatus as? DriveUploadStatus.Failed)?.reason
            ?: driveUploadStatuses.values
                .filterIsInstance<DriveUploadStatus.Failed>()
                .lastOrNull()
                ?.reason

    val hasMockItems: Boolean
        get() = items.any { it.isMockItem }
}
