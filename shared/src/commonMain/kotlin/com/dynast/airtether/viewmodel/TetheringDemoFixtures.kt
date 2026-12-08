package com.dynast.airtether.viewmodel

import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.TransferStatus

/**
 * Sample fixtures and initial state factories used for production startup and Demo mode.
 */
internal object TetheringDemoFixtures {
    const val DEFAULT_FTP_PORT = 2121
    const val DEFAULT_SESSION_NAME = "Studio_Portrait_S01"
    const val MOCK_LOCAL_URI_PREFIX = "file:///storage/emulated/0/Pictures/AirTether/"

    private const val CAMERA_SONY_A7RV = "Sony ILCE-7RM5"
    private const val CAMERA_CANON_R5_M2 = "Canon EOS R5 Mark II"
    private const val CAMERA_NIKON_Z8 = "Nikon Z8"

    val ACCENT_PALETTE = listOf(
        0xFF38BDF8,
        0xFFA855F7,
        0xFF10B981,
        0xFFF59E0B,
        0xFFF43F5E,
        0xFF6366F1,
    )

    val SAMPLE_EXIF_PRESETS = listOf(
        ExifMetadata(
            shutterSpeed = "1/1600s",
            aperture = "f/1.4",
            iso = 100,
            focalLength = "50mm",
            cameraModel = CAMERA_SONY_A7RV,
        ),
        ExifMetadata(
            shutterSpeed = "1/800s",
            aperture = "f/2.8",
            iso = 250,
            focalLength = "85mm",
            cameraModel = "Sony ILCE-1",
        ),
        ExifMetadata(
            shutterSpeed = "1/2500s",
            aperture = "f/1.2",
            iso = 160,
            focalLength = "35mm",
            cameraModel = CAMERA_CANON_R5_M2,
        ),
        ExifMetadata(
            shutterSpeed = "1/500s",
            aperture = "f/4.0",
            iso = 64,
            focalLength = "70mm",
            cameraModel = CAMERA_NIKON_Z8,
        ),
    )

    fun createInitialProductionState(): TetheringUiState {
        return TetheringUiState(
            serverStatus = ServerStatus.Running(),
            isLiveFollowEnabled = true,
            items = emptyList(),
            selectedItemId = null,
            isExifOverlayVisible = true,
            sessionName = DEFAULT_SESSION_NAME,
        )
    }

    fun createInitialMockState(): TetheringUiState {
        val mockItems = createSampleMockItems()
        return TetheringUiState(
            serverStatus = ServerStatus.Running(),
            isLiveFollowEnabled = true,
            items = mockItems,
            selectedItemId = "item_1047",
            isExifOverlayVisible = true,
            sessionName = DEFAULT_SESSION_NAME,
        )
    }

    fun createSampleMockItems(): List<TetherMediaItem> {
        return listOf(
            TetherMediaItem(
                id = "item_1048",
                fileName = "_DSC1048.ARW",
                fileSize = 62_914_560L,
                transferStatus = TransferStatus.Transferring(progress = 0.34f),
                localUri = null,
                exifMetadata = ExifMetadata(
                    shutterSpeed = "1/1600s",
                    aperture = "f/1.4",
                    iso = 100,
                    focalLength = "50mm",
                    cameraModel = CAMERA_SONY_A7RV,
                ),
                rating = 0,
                capturedAt = "10:42:41",
                previewAccentHex = 0xFF38BDF8,
            ),
            TetherMediaItem(
                id = "item_1047",
                fileName = "_DSC1047.ARW",
                fileSize = 61_341_696L,
                transferStatus = TransferStatus.Completed,
                localUri = "${MOCK_LOCAL_URI_PREFIX}_DSC1047.ARW",
                exifMetadata = ExifMetadata(
                    shutterSpeed = "1/1250s",
                    aperture = "f/1.4",
                    iso = 100,
                    focalLength = "50mm",
                    cameraModel = CAMERA_SONY_A7RV,
                ),
                rating = 5,
                flag = CullingFlag.PICK,
                colorLabel = ColorLabel.GREEN,
                capturedAt = "10:42:19",
                previewAccentHex = 0xFFA855F7,
            ),
            TetherMediaItem(
                id = "item_1046",
                fileName = "_DSC1046.JPG",
                fileSize = 15_728_640L,
                transferStatus = TransferStatus.Completed,
                localUri = "${MOCK_LOCAL_URI_PREFIX}_DSC1046.JPG",
                exifMetadata = ExifMetadata(
                    shutterSpeed = "1/800s",
                    aperture = "f/2.0",
                    iso = 200,
                    focalLength = "85mm",
                    cameraModel = CAMERA_SONY_A7RV,
                ),
                rating = 4,
                capturedAt = "10:41:52",
                previewAccentHex = 0xFF10B981,
            ),
            TetherMediaItem(
                id = "item_1045",
                fileName = "_DSC1045.CR3",
                fileSize = 48_234_496L,
                transferStatus = TransferStatus.Completed,
                localUri = "${MOCK_LOCAL_URI_PREFIX}_DSC1045.CR3",
                exifMetadata = ExifMetadata(
                    shutterSpeed = "1/2000s",
                    aperture = "f/1.2",
                    iso = 160,
                    focalLength = "85mm",
                    cameraModel = CAMERA_CANON_R5_M2,
                ),
                rating = 3,
                capturedAt = "10:41:10",
                previewAccentHex = 0xFFF59E0B,
            ),
            TetherMediaItem(
                id = "item_1044",
                fileName = "_DSC1044.NEF",
                fileSize = 51_380_224L,
                transferStatus = TransferStatus.Failed(reason = "FTP packet timeout"),
                localUri = null,
                exifMetadata = ExifMetadata(
                    shutterSpeed = "1/640s",
                    aperture = "f/2.8",
                    iso = 64,
                    focalLength = "70mm",
                    cameraModel = CAMERA_NIKON_Z8,
                ),
                rating = 0,
                capturedAt = "10:40:33",
                previewAccentHex = 0xFFF43F5E,
            ),
        )
    }
}
