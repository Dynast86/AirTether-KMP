package com.dynast.airtether.ui.components.topbar

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_clear_sample
import airtether_kmp.shared.generated.resources.action_load_sample_session
import airtether_kmp.shared.generated.resources.action_simulate_ftp
import airtether_kmp.shared.generated.resources.ftp_status_error
import airtether_kmp.shared.generated.resources.ftp_status_running
import airtether_kmp.shared.generated.resources.ftp_status_starting
import airtether_kmp.shared.generated.resources.ftp_status_stopped
import airtether_kmp.shared.generated.resources.ptp_status_off
import airtether_kmp.shared.generated.resources.ptp_status_on
import airtether_kmp.shared.generated.resources.top_bar_demo
import airtether_kmp.shared.generated.resources.top_bar_demo_on
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

/**
 * 상단 바에서 공통으로 사용하는 캡슐형 액션 칩.
 */
@Composable
internal fun ExpressivePillChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space7),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = AirTetherTextSize.Label,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

/**
 * PTP 연결 상태를 표시하고 토글하는 칩.
 */
@Composable
internal fun PtpStatusChip(
    isConnected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val dotColor = if (isConnected) semantic.success else colorScheme.onSurfaceVariant
    val containerColor = if (isConnected) semantic.successContainer else colorScheme.surfaceContainerHigh
    val textColor = if (isConnected) semantic.onSuccessContainer else colorScheme.onSurface
    val label = stringResource(
        if (isConnected) Res.string.ptp_status_on else Res.string.ptp_status_off
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
    ) {
        Box(
            modifier = Modifier
                .size(AirTetherComponentSize.StatusDotSm)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            fontSize = AirTetherTextSize.Label,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}

/**
 * FTP 서버 수신 상태 배지. 클릭 시 연결 가이드 다이얼로그를 연다.
 */
@Composable
internal fun FtpServerStatusBadge(
    serverStatus: ServerStatus,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spec = when (serverStatus) {
        is ServerStatus.Running -> FtpBadgeSpec(
            dotColor = semantic.success,
            label = stringResource(Res.string.ftp_status_running, serverStatus.ipAddress, serverStatus.port),
            containerColor = semantic.successContainer,
            textColor = semantic.onSuccessContainer
        )
        ServerStatus.Starting -> FtpBadgeSpec(
            dotColor = semantic.warning,
            label = stringResource(Res.string.ftp_status_starting),
            containerColor = semantic.warningContainer,
            textColor = semantic.onWarningContainer
        )
        ServerStatus.Stopped -> FtpBadgeSpec(
            dotColor = colorScheme.onSurfaceVariant,
            label = stringResource(Res.string.ftp_status_stopped),
            containerColor = colorScheme.surfaceContainerHigh,
            textColor = colorScheme.onSurfaceVariant
        )
        is ServerStatus.Error -> FtpBadgeSpec(
            dotColor = semantic.danger,
            label = stringResource(Res.string.ftp_status_error, serverStatus.message),
            containerColor = semantic.dangerContainer,
            textColor = semantic.onDangerContainer
        )
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(spec.containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = AirTetherDimens.Space12, vertical = AirTetherDimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
    ) {
        Box(
            modifier = Modifier
                .size(AirTetherComponentSize.StatusDotMd)
                .clip(CircleShape)
                .background(spec.dotColor)
        )
        Text(
            text = spec.label,
            fontSize = AirTetherTextSize.Label,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = spec.textColor
        )
    }
}

/**
 * 데모 사진 시뮬레이션 및 샘플 세션 관리 드롭다운 칩.
 */
@Composable
internal fun DemoMenuPill(
    hasMockItems: Boolean,
    onSimulateIncomingPhoto: () -> Unit,
    onLoadDemoSession: () -> Unit,
    onClearMockItems: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    var isDemoMenuExpanded by remember { mutableStateOf(false) }

    Box {
        ExpressivePillChip(
            label = stringResource(if (hasMockItems) Res.string.top_bar_demo_on else Res.string.top_bar_demo),
            containerColor = if (hasMockItems) semantic.warningContainer else colorScheme.surfaceContainerHigh,
            contentColor = if (hasMockItems) semantic.onWarningContainer else colorScheme.onSurfaceVariant,
            onClick = { isDemoMenuExpanded = true }
        )
        DropdownMenu(
            expanded = isDemoMenuExpanded,
            onDismissRequest = { isDemoMenuExpanded = false },
            containerColor = colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.action_simulate_ftp),
                        fontSize = AirTetherTextSize.Body,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                },
                onClick = {
                    isDemoMenuExpanded = false
                    onSimulateIncomingPhoto()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.action_load_sample_session),
                        fontSize = AirTetherTextSize.Body,
                        color = colorScheme.onSurface
                    )
                },
                onClick = {
                    isDemoMenuExpanded = false
                    onLoadDemoSession()
                }
            )
            if (hasMockItems) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.action_clear_sample),
                            fontSize = AirTetherTextSize.Body,
                            color = semantic.danger
                        )
                    },
                    onClick = {
                        isDemoMenuExpanded = false
                        onClearMockItems()
                    }
                )
            }
        }
    }
}

private data class FtpBadgeSpec(
    val dotColor: Color,
    val label: String,
    val containerColor: Color,
    val textColor: Color,
)
