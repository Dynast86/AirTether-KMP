package com.dynast.airtether.ui.components.topbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.viewmodel.TetheringIntent

/**
 * 상단 테더링 바([TetheringTopBar]) 렌더링에 필요한 불변 UI 상태 모델.
 */
@Immutable
data class TopBarUiState(
    val sessionName: String,
    val serverStatus: ServerStatus,
    val totalCount: Int,
    val hasMockItems: Boolean,
    val isPtpConnected: Boolean,
    val ptpEndpointLabel: String? = null,
    val ptpErrorMessage: String? = null,
    val userProfile: UserProfile = UserProfile(),
)

/**
 * 상단 테더링 바에서 발생하는 사용자 액션 콜백 묶음.
 */
@Immutable
data class TopBarActions(
    val onSimulateIncomingPhoto: () -> Unit = {},
    val onLoadDemoSession: () -> Unit = {},
    val onToggleServerStatus: () -> Unit = {},
    val onUpdateSessionName: (String) -> Unit = {},
    val onClearMockItems: () -> Unit = {},
    val onTogglePtpSession: () -> Unit = {},
    val onConnectWifiPtp: (host: String, port: Int) -> Unit = { _, _ -> },
    val onOpenSettings: () -> Unit = {},
    val onOpenVirtualCamera: (() -> Unit)? = null,
)

/**
 * 전체 [TetheringUiState]에서 [TopBarUiState] 슬라이스를 추출한다.
 */
fun TetheringUiState.toTopBarUiState(): TopBarUiState = TopBarUiState(
    sessionName = sessionName,
    serverStatus = serverStatus,
    totalCount = items.size,
    hasMockItems = hasMockItems,
    isPtpConnected = isPtpConnected,
    ptpEndpointLabel = ptpEndpointLabel,
    ptpErrorMessage = ptpErrorMessage,
    userProfile = userProfile,
)

/**
 * [onIntent] 및 상위 다이얼로그/카메라 트리거를 안정적인 [TopBarActions]로 기억한다.
 */
@Composable
fun rememberTopBarActions(
    onIntent: (TetheringIntent) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVirtualCamera: (() -> Unit)? = null,
): TopBarActions = remember(onIntent, onOpenSettings, onOpenVirtualCamera) {
    TopBarActions(
        onSimulateIncomingPhoto = { onIntent(TetheringIntent.SimulateIncomingPhoto) },
        onLoadDemoSession = { onIntent(TetheringIntent.LoadDemoSession) },
        onToggleServerStatus = { onIntent(TetheringIntent.ToggleServerStatus) },
        onUpdateSessionName = { name -> onIntent(TetheringIntent.UpdateSessionName(name)) },
        onClearMockItems = { onIntent(TetheringIntent.ClearMockItems) },
        onTogglePtpSession = { onIntent(TetheringIntent.TogglePtpSession) },
        onConnectWifiPtp = { host, port -> onIntent(TetheringIntent.ConnectWifiPtp(host, port)) },
        onOpenSettings = onOpenSettings,
        onOpenVirtualCamera = onOpenVirtualCamera,
    )
}
