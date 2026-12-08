package com.dynast.airtether.ui.components.topbar

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_phone_cam
import airtether_kmp.shared.generated.resources.action_wifi_ptp
import airtether_kmp.shared.generated.resources.app_name
import airtether_kmp.shared.generated.resources.session_label
import airtether_kmp.shared.generated.resources.settings_title
import airtether_kmp.shared.generated.resources.status_wifi_ptp_connected
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynast.airtether.ui.components.ProfileAvatarBadge
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import com.dynast.airtether.ui.util.createPlainTextClipEntry
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * AirTether 상단 컨트롤 바.
 *
 * 좌측 브랜드 로고, 중앙 스크롤 가능한 세션/FTP/PTP/데모 칩 목록,
 * 우측 프로필·설정 진입 아바타 버튼을 배치한다.
 *
 * @param state 상단 바 렌더링에 필요한 불변 UI 상태
 * @param actions 상단 바 사용자 인터랙션 콜백 묶음
 * @param modifier 외부 레이아웃 수정자
 */
@Composable
fun TetheringTopBar(
    state: TopBarUiState,
    actions: TopBarActions,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    var isEditingSessionName by remember { mutableStateOf(false) }
    var draftSessionName by remember(state.sessionName) { mutableStateOf(state.sessionName) }
    var isConnectingWifiPtp by remember { mutableStateOf(false) }
    var draftPtpHost by remember { mutableStateOf(AirTetherViewerDefaults.DefaultPtpHostPrefix) }
    var draftPtpPort by remember { mutableStateOf(AirTetherViewerDefaults.DefaultPtpPort.toString()) }
    var isFtpGuideOpen by remember { mutableStateOf(false) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    if (isFtpGuideOpen) {
        FtpConnectionGuideDialog(
            serverStatus = state.serverStatus,
            copiedLabel = copiedLabel,
            onCopy = { label, value ->
                clipboardScope.launch {
                    clipboard.setClipEntry(createPlainTextClipEntry(value))
                    copiedLabel = label
                }
            },
            onToggleServerStatus = actions.onToggleServerStatus,
            onDismiss = {
                isFtpGuideOpen = false
                copiedLabel = null
            }
        )
    }

    if (isConnectingWifiPtp) {
        WifiPtpConnectDialog(
            host = draftPtpHost,
            port = draftPtpPort,
            errorMessage = state.ptpErrorMessage,
            onHostChange = { draftPtpHost = it },
            onPortChange = { draftPtpPort = it },
            onConfirm = { host, port ->
                actions.onConnectWifiPtp(host, port)
                isConnectingWifiPtp = false
            },
            onDismiss = { isConnectingWifiPtp = false }
        )
    }

    if (isEditingSessionName) {
        RenameSessionDialog(
            sessionName = draftSessionName,
            onSessionNameChange = { draftSessionName = it },
            onConfirm = { name ->
                actions.onUpdateSessionName(name)
                isEditingSessionName = false
            },
            onDismiss = { isEditingSessionName = false }
        )
    }

    val settingsLabel = stringResource(Res.string.settings_title)

    Surface(
        color = colorScheme.surfaceContainer,
        shape = RoundedCornerShape(spacing.paneCornerRadius),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.topBarHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AirTetherDimens.Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
        ) {
            BrandHeader()

            TopBarVerticalDivider()

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
            ) {
                SessionPillButton(
                    sessionName = state.sessionName,
                    totalCount = state.totalCount,
                    onClick = {
                        draftSessionName = state.sessionName
                        isEditingSessionName = true
                    }
                )

                FtpServerStatusBadge(
                    serverStatus = state.serverStatus,
                    onClick = { isFtpGuideOpen = true }
                )

                PtpStatusChip(
                    isConnected = state.isPtpConnected,
                    onClick = actions.onTogglePtpSession
                )

                Spacer(modifier = Modifier.width(AirTetherDimens.Space2))

                actions.onOpenVirtualCamera?.let { openVirtualCam ->
                    ExpressivePillChip(
                        label = stringResource(Res.string.action_phone_cam),
                        containerColor = semantic.successContainer,
                        contentColor = semantic.onSuccessContainer,
                        onClick = openVirtualCam
                    )
                }

                val endpointLabel = state.ptpEndpointLabel
                val isWifiPtpActive = endpointLabel != null && state.isPtpConnected
                ExpressivePillChip(
                    label = if (isWifiPtpActive) {
                        stringResource(Res.string.status_wifi_ptp_connected, endpointLabel)
                    } else {
                        stringResource(Res.string.action_wifi_ptp)
                    },
                    containerColor = if (isWifiPtpActive) {
                        colorScheme.primaryContainer
                    } else {
                        colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isWifiPtpActive) {
                        colorScheme.onPrimaryContainer
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    onClick = { isConnectingWifiPtp = true }
                )

                DemoMenuPill(
                    hasMockItems = state.hasMockItems,
                    onSimulateIncomingPhoto = actions.onSimulateIncomingPhoto,
                    onLoadDemoSession = actions.onLoadDemoSession,
                    onClearMockItems = actions.onClearMockItems,
                )
            }

            TopBarVerticalDivider()

            ProfileAvatarBadge(
                userProfile = state.userProfile,
                size = AirTetherComponentSize.TopBarAvatar,
                showSettingsDot = false,
                modifier = Modifier
                    .clip(CircleShape)
                    .semantics { contentDescription = settingsLabel }
                    .clickable(onClick = actions.onOpenSettings)
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
    ) {
        Box(
            modifier = Modifier
                .size(AirTetherComponentSize.BrandDot)
                .clip(CircleShape)
                .background(colorScheme.primary)
        )
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = AirTetherTextSize.LetterSpacingBrand
            ),
            color = colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun TopBarVerticalDivider() {
    Box(
        modifier = Modifier
            .height(AirTetherComponentSize.TopBarDividerHeight)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun SessionPillButton(
    sessionName: String,
    totalCount: Int,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
    ) {
        Text(
            text = stringResource(Res.string.session_label),
            fontSize = AirTetherTextSize.Caption,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant
        )
        Text(
            text = sessionName,
            fontSize = AirTetherTextSize.Body,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = colorScheme.onSurface
        )
        Text(
            text = "($totalCount)",
            fontSize = AirTetherTextSize.Label,
            color = colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "✎",
            fontSize = AirTetherTextSize.Label,
            color = colorScheme.onSurfaceVariant
        )
    }
}
