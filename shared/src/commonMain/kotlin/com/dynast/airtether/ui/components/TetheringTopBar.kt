package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_cancel
import airtether_kmp.shared.generated.resources.action_clear_sample
import airtether_kmp.shared.generated.resources.action_phone_cam
import airtether_kmp.shared.generated.resources.action_save
import airtether_kmp.shared.generated.resources.action_simulate_ftp
import airtether_kmp.shared.generated.resources.action_wifi_ptp
import airtether_kmp.shared.generated.resources.app_name
import airtether_kmp.shared.generated.resources.dialog_rename_session_label
import airtether_kmp.shared.generated.resources.dialog_rename_session_title
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_connect
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_desc
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_ip_label
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_port_label
import airtether_kmp.shared.generated.resources.dialog_wifi_ptp_title
import airtether_kmp.shared.generated.resources.ftp_status_error
import airtether_kmp.shared.generated.resources.ftp_status_running
import airtether_kmp.shared.generated.resources.ftp_status_starting
import airtether_kmp.shared.generated.resources.ftp_status_stopped
import airtether_kmp.shared.generated.resources.menu_appearance_header
import airtether_kmp.shared.generated.resources.ptp_status_off
import airtether_kmp.shared.generated.resources.ptp_status_on
import airtether_kmp.shared.generated.resources.session_label
import airtether_kmp.shared.generated.resources.status_wifi_ptp_connected
import airtether_kmp.shared.generated.resources.theme_auto_short
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_android
import airtether_kmp.shared.generated.resources.theme_color_harmony_subtitle_default
import airtether_kmp.shared.generated.resources.theme_color_harmony_title
import airtether_kmp.shared.generated.resources.theme_dark_short
import airtether_kmp.shared.generated.resources.theme_dark_subtitle
import airtether_kmp.shared.generated.resources.theme_dark_title
import airtether_kmp.shared.generated.resources.theme_light_short
import airtether_kmp.shared.generated.resources.theme_light_subtitle
import airtether_kmp.shared.generated.resources.theme_light_title
import airtether_kmp.shared.generated.resources.theme_system_subtitle
import airtether_kmp.shared.generated.resources.theme_system_title
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.isPlatformDynamicColorSupported
import org.jetbrains.compose.resources.stringResource

@Composable
fun TetheringTopBar(
    sessionName: String,
    serverStatus: ServerStatus,
    totalCount: Int,
    hasMockItems: Boolean,
    isPtpConnected: Boolean,
    ptpEndpointLabel: String? = null,
    ptpErrorMessage: String? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    isDynamicColorEnabled: Boolean = true,
    onSimulateIncomingPhoto: () -> Unit,
    onToggleServerStatus: () -> Unit,
    onUpdateSessionName: (String) -> Unit,
    onClearMockItems: () -> Unit,
    onTogglePtpSession: () -> Unit,
    onConnectWifiPtp: (host: String, port: Int) -> Unit = { _, _ -> },
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleDynamicColor: () -> Unit = {},
    onOpenVirtualCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current

    var isEditingSessionName by remember { mutableStateOf(false) }
    var draftSessionName by remember(sessionName) { mutableStateOf(sessionName) }
    var isConnectingWifiPtp by remember { mutableStateOf(false) }
    var draftPtpHost by remember { mutableStateOf("192.168.0.") }
    var draftPtpPort by remember { mutableStateOf("15740") }
    var isAppearanceMenuOpen by remember { mutableStateOf(false) }

    if (isConnectingWifiPtp) {
        AlertDialog(
            onDismissRequest = { isConnectingWifiPtp = false },
            shape = RoundedCornerShape(28.dp),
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(Res.string.dialog_wifi_ptp_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftPtpHost,
                        onValueChange = { draftPtpHost = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(stringResource(Res.string.dialog_wifi_ptp_ip_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPtpPort,
                        onValueChange = { draftPtpPort = it.filter(Char::isDigit) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(stringResource(Res.string.dialog_wifi_ptp_port_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!ptpErrorMessage.isNullOrBlank()) {
                        Text(
                            text = ptpErrorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.danger
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    enabled = draftPtpHost.trim().isNotEmpty(),
                    onClick = {
                        val port = draftPtpPort.toIntOrNull() ?: 15740
                        onConnectWifiPtp(draftPtpHost.trim(), port)
                        isConnectingWifiPtp = false
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.dialog_wifi_ptp_connect),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { isConnectingWifiPtp = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }

    if (isEditingSessionName) {
        AlertDialog(
            onDismissRequest = { isEditingSessionName = false },
            shape = RoundedCornerShape(28.dp),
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
                    value = draftSessionName,
                    onValueChange = { draftSessionName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(Res.string.dialog_rename_session_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FilledTonalButton(
                    enabled = draftSessionName.trim().isNotEmpty(),
                    onClick = {
                        onUpdateSessionName(draftSessionName)
                        isEditingSessionName = false
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.action_save),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingSessionName = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        )
    }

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
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fixed Left Brand: AirTether stays pinned while items from Session onward scroll
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primary)
                )
                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .height(20.dp)
                    .width(1.dp)
                    .background(colorScheme.outlineVariant)
            )

            // Horizontally Scrollable Controls starting from SESSION
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .clickable {
                            draftSessionName = sessionName
                            isEditingSessionName = true
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.session_label),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sessionName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "($totalCount)",
                        fontSize = 11.sp,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "✎",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                FtpServerStatusBadge(
                    serverStatus = serverStatus,
                    onClick = onToggleServerStatus
                )

                PtpStatusChip(
                    isConnected = isPtpConnected,
                    onClick = onTogglePtpSession
                )

                Spacer(modifier = Modifier.width(4.dp))

                if (hasMockItems) {
                    ExpressivePillChip(
                        label = stringResource(Res.string.action_clear_sample),
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurfaceVariant,
                        onClick = onClearMockItems
                    )
                }

                if (onOpenVirtualCamera != null) {
                    ExpressivePillChip(
                        label = stringResource(Res.string.action_phone_cam),
                        containerColor = semantic.successContainer,
                        contentColor = semantic.onSuccessContainer,
                        onClick = onOpenVirtualCamera
                    )
                }

                ExpressivePillChip(
                    label = if (ptpEndpointLabel != null && isPtpConnected) {
                        stringResource(Res.string.status_wifi_ptp_connected, ptpEndpointLabel)
                    } else {
                        stringResource(Res.string.action_wifi_ptp)
                    },
                    containerColor = if (ptpEndpointLabel != null && isPtpConnected) {
                        colorScheme.primaryContainer
                    } else {
                        colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (ptpEndpointLabel != null && isPtpConnected) {
                        colorScheme.onPrimaryContainer
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    onClick = { isConnectingWifiPtp = true }
                )

                FilledTonalButton(
                    onClick = onSimulateIncomingPhoto,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.action_simulate_ftp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Expressive Theme & Color Harmony Menu
                Box {
                    val themeLabel = when (themeMode) {
                        ThemeMode.SYSTEM -> stringResource(Res.string.theme_auto_short)
                        ThemeMode.LIGHT -> stringResource(Res.string.theme_light_short)
                        ThemeMode.DARK -> stringResource(Res.string.theme_dark_short)
                    }
                    val themeIcon = when (themeMode) {
                        ThemeMode.SYSTEM -> "◐"
                        ThemeMode.LIGHT -> "☀"
                        ThemeMode.DARK -> "☾"
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colorScheme.secondaryContainer)
                            .clickable { isAppearanceMenuOpen = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = themeIcon,
                            fontSize = 12.sp,
                            color = colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = themeLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSecondaryContainer
                        )
                    }

                    DropdownMenu(
                        expanded = isAppearanceMenuOpen,
                        onDismissRequest = { isAppearanceMenuOpen = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = stringResource(Res.string.menu_appearance_header),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        ThemeModeOptionItem(
                            icon = "◐",
                            title = stringResource(Res.string.theme_system_title),
                            subtitle = stringResource(Res.string.theme_system_subtitle),
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = {
                                onSetThemeMode(ThemeMode.SYSTEM)
                                isAppearanceMenuOpen = false
                            }
                        )
                        ThemeModeOptionItem(
                            icon = "☀",
                            title = stringResource(Res.string.theme_light_title),
                            subtitle = stringResource(Res.string.theme_light_subtitle),
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = {
                                onSetThemeMode(ThemeMode.LIGHT)
                                isAppearanceMenuOpen = false
                            }
                        )
                        ThemeModeOptionItem(
                            icon = "☾",
                            title = stringResource(Res.string.theme_dark_title),
                            subtitle = stringResource(Res.string.theme_dark_subtitle),
                            selected = themeMode == ThemeMode.DARK,
                            onClick = {
                                onSetThemeMode(ThemeMode.DARK)
                                isAppearanceMenuOpen = false
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = colorScheme.outlineVariant
                        )

                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(Res.string.theme_color_harmony_title),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isPlatformDynamicColorSupported) {
                                                stringResource(Res.string.theme_color_harmony_subtitle_android)
                                            } else {
                                                stringResource(Res.string.theme_color_harmony_subtitle_default)
                                            },
                                            fontSize = 11.sp,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isDynamicColorEnabled,
                                        onCheckedChange = { onToggleDynamicColor() }
                                    )
                                }
                            },
                            onClick = onToggleDynamicColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeOptionItem(
    icon: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    DropdownMenuItem(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh),
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = icon,
                    fontSize = 14.sp,
                    color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = if (selected) {
                            colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        } else {
                            colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (selected) {
                    Text(
                        text = "✓",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }
        },
        onClick = onClick
    )
}

@Composable
private fun ExpressivePillChip(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
private fun PtpStatusChip(
    isConnected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val dotColor = if (isConnected) semantic.success else colorScheme.onSurfaceVariant
    val containerColor = if (isConnected) semantic.successContainer else colorScheme.surfaceContainerHigh
    val textColor = if (isConnected) semantic.onSuccessContainer else colorScheme.onSurface
    val label = if (isConnected) {
        stringResource(Res.string.ptp_status_on)
    } else {
        stringResource(Res.string.ptp_status_off)
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}

@Composable
private fun FtpServerStatusBadge(
    serverStatus: ServerStatus,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val (dotColor, statusLabel, containerColor, textColor) = when (serverStatus) {
        is ServerStatus.Running -> Quadruple(
            semantic.success,
            stringResource(Res.string.ftp_status_running, serverStatus.ipAddress, serverStatus.port),
            semantic.successContainer,
            semantic.onSuccessContainer
        )
        ServerStatus.Starting -> Quadruple(
            semantic.warning,
            stringResource(Res.string.ftp_status_starting),
            semantic.warningContainer,
            semantic.onWarningContainer
        )
        ServerStatus.Stopped -> Quadruple(
            colorScheme.onSurfaceVariant,
            stringResource(Res.string.ftp_status_stopped),
            colorScheme.surfaceContainerHigh,
            colorScheme.onSurfaceVariant
        )
        is ServerStatus.Error -> Quadruple(
            semantic.danger,
            stringResource(Res.string.ftp_status_error, serverStatus.message),
            semantic.dangerContainer,
            semantic.onDangerContainer
        )
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = statusLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
