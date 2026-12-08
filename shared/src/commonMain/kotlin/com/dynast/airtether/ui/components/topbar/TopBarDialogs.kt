package com.dynast.airtether.ui.components.topbar

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_cancel
import airtether_kmp.shared.generated.resources.action_save
import airtether_kmp.shared.generated.resources.action_start_ftp_server
import airtether_kmp.shared.generated.resources.action_stop_ftp_server
import airtether_kmp.shared.generated.resources.dialog_ftp_guide_title
import airtether_kmp.shared.generated.resources.dialog_rename_session_label
import airtether_kmp.shared.generated.resources.dialog_rename_session_title
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_connect
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_desc
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_ip_label
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_port_label
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_title
import airtether_kmp.shared.generated.resources.ftp_guide_auth_mode
import airtether_kmp.shared.generated.resources.ftp_guide_checklist_title
import airtether_kmp.shared.generated.resources.ftp_guide_copied_ip
import airtether_kmp.shared.generated.resources.ftp_guide_copied_url
import airtether_kmp.shared.generated.resources.ftp_guide_copy_ip
import airtether_kmp.shared.generated.resources.ftp_guide_copy_url
import airtether_kmp.shared.generated.resources.ftp_guide_endpoint_info
import airtether_kmp.shared.generated.resources.ftp_guide_listening
import airtether_kmp.shared.generated.resources.ftp_guide_step_1
import airtether_kmp.shared.generated.resources.ftp_guide_step_2
import airtether_kmp.shared.generated.resources.ftp_guide_step_3
import airtether_kmp.shared.generated.resources.ftp_guide_stopped
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import org.jetbrains.compose.resources.stringResource

/**
 * Wi-Fi PTP/IP 카메라 또는 가상 폰 카메라 연결 다이얼로그.
 */
@Composable
internal fun WifiPtpConnectDialog(
    host: String,
    port: String,
    errorMessage: String?,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onConfirm: (host: String, port: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(AirTetherRadius.Dialog),
        containerColor = colorScheme.surfaceContainerHigh,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(Res.string.dialog_wifi_ptp_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space12)) {
                Text(
                    text = stringResource(Res.string.dialog_wifi_ptp_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = onHostChange,
                    singleLine = true,
                    shape = RoundedCornerShape(AirTetherRadius.Input),
                    label = { Text(stringResource(Res.string.dialog_wifi_ptp_ip_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { onPortChange(it.filter(Char::isDigit)) },
                    singleLine = true,
                    shape = RoundedCornerShape(AirTetherRadius.Input),
                    label = { Text(stringResource(Res.string.dialog_wifi_ptp_port_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.danger
                    )
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                enabled = host.trim().isNotEmpty(),
                onClick = {
                    val resolvedPort = port.toIntOrNull() ?: AirTetherViewerDefaults.DefaultPtpPort
                    onConfirm(host.trim(), resolvedPort)
                }
            ) {
                Text(
                    text = stringResource(Res.string.dialog_wifi_ptp_connect),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}

/**
 * 테더링 세션 이름 변경 다이얼로그.
 */
@Composable
internal fun RenameSessionDialog(
    sessionName: String,
    onSessionNameChange: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(AirTetherRadius.Dialog),
        containerColor = colorScheme.surfaceContainerHigh,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(Res.string.dialog_rename_session_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = sessionName,
                onValueChange = onSessionNameChange,
                singleLine = true,
                shape = RoundedCornerShape(AirTetherRadius.Input),
                label = { Text(stringResource(Res.string.dialog_rename_session_label)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            FilledTonalButton(
                enabled = sessionName.trim().isNotEmpty(),
                onClick = { onConfirm(sessionName) }
            ) {
                Text(
                    text = stringResource(Res.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}

/**
 * 내장 FTP 서버 접속 정보 복사 및 카메라 설정 체크리스트 다이얼로그.
 */
@Composable
internal fun FtpConnectionGuideDialog(
    serverStatus: ServerStatus,
    copiedLabel: String?,
    onCopy: (label: String, value: String) -> Unit,
    onToggleServerStatus: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val running = serverStatus as? ServerStatus.Running
    val ip = running?.ipAddress ?: AirTetherViewerDefaults.DefaultFtpFallbackIp
    val port = running?.port ?: AirTetherViewerDefaults.DefaultFtpPort
    val endpoint = "ftp://$ip:$port"
    val isRunning = running != null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(AirTetherRadius.Dialog),
        containerColor = colorScheme.surfaceContainerHigh,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(Res.string.dialog_ftp_guide_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space12)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AirTetherRadius.Medium))
                        .background(colorScheme.surfaceContainer)
                        .padding(AirTetherDimens.Space14),
                    verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
                ) {
                    Text(
                        text = if (isRunning) {
                            stringResource(Res.string.ftp_guide_listening, endpoint)
                        } else {
                            stringResource(Res.string.ftp_guide_stopped)
                        },
                        fontSize = AirTetherTextSize.Body,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isRunning) semantic.success else semantic.warning
                    )
                    Text(
                        text = stringResource(
                            Res.string.ftp_guide_endpoint_info,
                            ip,
                            port,
                            AirTetherViewerDefaults.DefaultPassivePort
                        ),
                        fontSize = AirTetherTextSize.Label,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.ftp_guide_auth_mode),
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer)
                            .clickable { onCopy("URL", endpoint) }
                            .padding(vertical = AirTetherDimens.Space9),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                if (copiedLabel == "URL") Res.string.ftp_guide_copied_url
                                else Res.string.ftp_guide_copy_url
                            ),
                            fontSize = AirTetherTextSize.Label,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainerHighest)
                            .clickable { onCopy("IP", ip) }
                            .padding(vertical = AirTetherDimens.Space9),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                if (copiedLabel == "IP") Res.string.ftp_guide_copied_ip
                                else Res.string.ftp_guide_copy_ip
                            ),
                            fontSize = AirTetherTextSize.Label,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)) {
                    Text(
                        text = stringResource(Res.string.ftp_guide_checklist_title),
                        fontSize = AirTetherTextSize.Label,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.ftp_guide_step_1),
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(Res.string.ftp_guide_step_2, ip, port),
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(Res.string.ftp_guide_step_3),
                        fontSize = AirTetherTextSize.Label,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = onToggleServerStatus,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isRunning) semantic.dangerContainer else semantic.successContainer,
                    contentColor = if (isRunning) semantic.onDangerContainer else semantic.onSuccessContainer
                )
            ) {
                Text(
                    text = stringResource(
                        if (isRunning) Res.string.action_stop_ftp_server
                        else Res.string.action_start_ftp_server
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    )
}
