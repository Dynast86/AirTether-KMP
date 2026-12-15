package com.dynast.airtether.viewmodel

import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ThemeMode

/**
 * User intents in the MVI / Unidirectional Data Flow architecture.
 */
sealed interface TetheringIntent {
    data class SelectItem(val itemId: String, val isUserGesture: Boolean = true) : TetheringIntent
    data object SelectNextItem : TetheringIntent
    data object SelectPreviousItem : TetheringIntent
    data object ToggleLiveFollow : TetheringIntent
    data object PauseLiveFollowOnGesture : TetheringIntent
    data object ToggleExifOverlay : TetheringIntent
    data class UpdateRating(
        val itemId: String,
        val rating: Int,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class UpdateFlag(
        val itemId: String,
        val flag: CullingFlag,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class UpdateColorLabel(
        val itemId: String,
        val colorLabel: ColorLabel,
        val toggleIfSame: Boolean = true,
    ) : TetheringIntent
    data class SetRatingFilter(val minRating: Int) : TetheringIntent
    data class SetFlagFilter(val flag: CullingFlag?) : TetheringIntent
    data class UpdateSessionName(val sessionName: String) : TetheringIntent
    data object LoadDemoSession : TetheringIntent
    data object ClearMockItems : TetheringIntent
    data object SimulateIncomingPhoto : TetheringIntent
    data class RetryTransfer(val itemId: String) : TetheringIntent
    data object ToggleServerStatus : TetheringIntent
    data object TogglePtpSession : TetheringIntent
    data object ToggleLiveView : TetheringIntent
    data class SetLiveViewFps(val option: com.dynast.airtether.domain.port.LiveViewFpsOption) : TetheringIntent
    data object TriggerPtpShutter : TetheringIntent
    data class ConnectWifiPtp(val host: String, val port: Int = 15740) : TetheringIntent
    data object SignInGoogleDrive : TetheringIntent
    data object SignOutGoogleDrive : TetheringIntent
    data object ToggleDriveAutoUpload : TetheringIntent
    data class UpdateDriveFormatFilter(val includeRaw: Boolean, val includeJpg: Boolean) : TetheringIntent
    data class UploadItemToDrive(val itemId: String) : TetheringIntent
    data class UploadRatedItemsToDrive(val minRating: Int = 1) : TetheringIntent
    data class SetThemeMode(val mode: ThemeMode) : TetheringIntent
    data object ToggleDynamicColor : TetheringIntent
    data class SetAppLanguage(val language: AppLanguage) : TetheringIntent
}
