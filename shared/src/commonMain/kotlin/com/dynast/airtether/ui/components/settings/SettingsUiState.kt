package com.dynast.airtether.ui.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.sync.DriveSyncSettings
import com.dynast.airtether.core.googledrive.sync.DriveUploadStatus
import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.viewmodel.TetheringIntent

/**
 * 설정 팝오버 다이얼로그 렌더링에 필요한 불변 UI 상태 모델.
 */
@Immutable
data class SettingsUiState(
    val sessionName: String = "Studio_Portrait_S01",
    val userProfile: UserProfile = UserProfile(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isDynamicColorEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val isLiveFollowEnabled: Boolean = true,
    val isExifOverlayVisible: Boolean = true,
    val googleAuthState: GoogleAuthState = GoogleAuthState.SignedOut,
    val driveSyncSettings: DriveSyncSettings = DriveSyncSettings(),
    val driveUploadedCount: Int = 0,
    val driveActiveUploadCount: Int = 0,
    val driveFailedUploadCount: Int = 0,
    val selectedDriveUploadStatus: DriveUploadStatus? = null,
    val latestDriveUploadError: String? = null,
    val isGoogleOAuthConfigured: Boolean = false,
    val hasSelectedCompletedItem: Boolean = false,
)

/**
 * 설정 팝오버 다이얼로그에서 발생하는 사용자 액션 콜백 묶음.
 */
@Immutable
data class SettingsActions(
    val onSetThemeMode: (ThemeMode) -> Unit = {},
    val onToggleDynamicColor: () -> Unit = {},
    val onSetAppLanguage: (AppLanguage) -> Unit = {},
    val onToggleLiveFollow: () -> Unit = {},
    val onToggleExifOverlay: () -> Unit = {},
    val onSignInGoogleDrive: () -> Unit = {},
    val onSignOutGoogleDrive: () -> Unit = {},
    val onToggleDriveAutoUpload: () -> Unit = {},
    val onUpdateDriveFormatFilter: (includeRaw: Boolean, includeJpg: Boolean) -> Unit = { _, _ -> },
    val onUploadSelectedToDrive: () -> Unit = {},
    val onUploadRatedToDrive: (minRating: Int) -> Unit = {},
)

/**
 * 전체 [TetheringUiState]에서 [SettingsUiState] 슬라이스를 추출한다.
 */
fun TetheringUiState.toSettingsUiState(): SettingsUiState = SettingsUiState(
    sessionName = sessionName,
    userProfile = userProfile,
    themeMode = themeMode,
    isDynamicColorEnabled = isDynamicColorEnabled,
    appLanguage = appLanguage,
    isLiveFollowEnabled = isLiveFollowEnabled,
    isExifOverlayVisible = isExifOverlayVisible,
    googleAuthState = googleAuthState,
    driveSyncSettings = driveSyncSettings,
    driveUploadedCount = driveUploadedCount,
    driveActiveUploadCount = driveActiveUploadCount,
    driveFailedUploadCount = driveFailedUploadCount,
    selectedDriveUploadStatus = selectedDriveUploadStatus,
    latestDriveUploadError = latestDriveUploadError,
    isGoogleOAuthConfigured = isGoogleOAuthConfigured,
    hasSelectedCompletedItem = selectedItem?.transferStatus is TransferStatus.Completed,
)

/**
 * [onIntent] 참조를 기준으로 안정적인 [SettingsActions] 인스턴스를 생성 및 기억한다.
 */
@Composable
fun rememberSettingsActions(
    selectedItemId: String?,
    onIntent: (TetheringIntent) -> Unit,
): SettingsActions = remember(selectedItemId, onIntent) {
    SettingsActions(
        onSetThemeMode = { mode -> onIntent(TetheringIntent.SetThemeMode(mode)) },
        onToggleDynamicColor = { onIntent(TetheringIntent.ToggleDynamicColor) },
        onSetAppLanguage = { lang -> onIntent(TetheringIntent.SetAppLanguage(lang)) },
        onToggleLiveFollow = { onIntent(TetheringIntent.ToggleLiveFollow) },
        onToggleExifOverlay = { onIntent(TetheringIntent.ToggleExifOverlay) },
        onSignInGoogleDrive = { onIntent(TetheringIntent.SignInGoogleDrive) },
        onSignOutGoogleDrive = { onIntent(TetheringIntent.SignOutGoogleDrive) },
        onToggleDriveAutoUpload = { onIntent(TetheringIntent.ToggleDriveAutoUpload) },
        onUpdateDriveFormatFilter = { includeRaw, includeJpg ->
            onIntent(TetheringIntent.UpdateDriveFormatFilter(includeRaw, includeJpg))
        },
        onUploadSelectedToDrive = {
            selectedItemId?.let { itemId ->
                onIntent(TetheringIntent.UploadItemToDrive(itemId))
            }
        },
        onUploadRatedToDrive = { minRating ->
            onIntent(TetheringIntent.UploadRatedItemsToDrive(minRating))
        },
    )
}
