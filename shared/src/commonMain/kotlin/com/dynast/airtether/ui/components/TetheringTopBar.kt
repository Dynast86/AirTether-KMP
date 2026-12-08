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
import airtether_kmp.shared.generated.resources.ptp_status_off
import airtether_kmp.shared.generated.resources.ptp_status_on
import airtether_kmp.shared.generated.resources.session_label
import airtether_kmp.shared.generated.resources.settings_title
import airtether_kmp.shared.generated.resources.status_wifi_ptp_connected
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.sync.DriveSyncSettings
import com.dynast.airtether.model.AppLanguage
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.model.ThemeMode
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

@Composable
fun TetheringTopBar(
    sessionName: String,
    serverStatus: ServerStatus,
    totalCount: Int,
    hasMockItems: Boolean,
    isPtpConnected: Boolean,
    isLiveFollowEnabled: Boolean = true,
    isExifOverlayVisible: Boolean = true,
    ptpEndpointLabel: String? = null,
    ptpErrorMessage: String? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    isDynamicColorEnabled: Boolean = true,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    userProfile: UserProfile = UserProfile(),
    googleAuthState: GoogleAuthState = GoogleAuthState.SignedOut,
    driveSyncSettings: DriveSyncSettings = DriveSyncSettings(),
    driveUploadedCount: Int = 0,
    driveActiveUploadCount: Int = 0,
    driveFailedUploadCount: Int = 0,
    selectedDriveUploadStatus: com.dynast.airtether.core.googledrive.sync.DriveUploadStatus? = null,
    latestDriveUploadError: String? = null,
    isGoogleOAuthConfigured: Boolean = false,
    hasSelectedCompletedItem: Boolean = false,
    onSimulateIncomingPhoto: () -> Unit,
    onLoadDemoSession: () -> Unit = {},
    onToggleServerStatus: () -> Unit,
    onUpdateSessionName: (String) -> Unit,
    onClearMockItems: () -> Unit,
    onTogglePtpSession: () -> Unit,
    onConnectWifiPtp: (host: String, port: Int) -> Unit = { _, _ -> },
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleDynamicColor: () -> Unit = {},
    onSetAppLanguage: (AppLanguage) -> Unit = {},
    onToggleLiveFollow: () -> Unit = {},
    onToggleExifOverlay: () -> Unit = {},
    onSignInGoogleDrive: () -> Unit = {},
    onSignOutGoogleDrive: () -> Unit = {},
    onToggleDriveAutoUpload: () -> Unit = {},
    onUpdateDriveFormatFilter: (includeRaw: Boolean, includeJpg: Boolean) -> Unit = { _, _ -> },
    onUploadSelectedToDrive: () -> Unit = {},
    onUploadRatedToDrive: (minRating: Int) -> Unit = {},
    onOpenVirtualCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current
    val clipboardManager = LocalClipboardManager.current

    var isEditingSessionName by remember { mutableStateOf(false) }
    var draftSessionName by remember(sessionName) { mutableStateOf(sessionName) }
    var isConnectingWifiPtp by remember { mutableStateOf(false) }
    var draftPtpHost by remember { mutableStateOf("192.168.0.") }
    var draftPtpPort by remember { mutableStateOf("15740") }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isFtpGuideOpen by remember { mutableStateOf(false) }
    var isDemoMenuExpanded by remember { mutableStateOf(false) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    if (isFtpGuideOpen) {
        FtpConnectionGuideDialog(
            serverStatus = serverStatus,
            copiedLabel = copiedLabel,
            onCopy = { label, value ->
                clipboardManager.setText(AnnotatedString(value))
                copiedLabel = label
            },
            onToggleServerStatus = onToggleServerStatus,
            onDismiss = {
                isFtpGuideOpen = false
                copiedLabel = null
            }
        )
    }

    if (isSettingsOpen) {
        AirTetherSettingsDialog(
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
            hasSelectedCompletedItem = hasSelectedCompletedItem,
            onSetThemeMode = onSetThemeMode,
            onToggleDynamicColor = onToggleDynamicColor,
            onSetAppLanguage = onSetAppLanguage,
            onToggleLiveFollow = onToggleLiveFollow,
            onToggleExifOverlay = onToggleExifOverlay,
            onSignInGoogleDrive = onSignInGoogleDrive,
            onSignOutGoogleDrive = onSignOutGoogleDrive,
            onToggleDriveAutoUpload = onToggleDriveAutoUpload,
            onUpdateDriveFormatFilter = onUpdateDriveFormatFilter,
            onUploadSelectedToDrive = onUploadSelectedToDrive,
            onUploadRatedToDrive = onUploadRatedToDrive,
            onDismiss = { isSettingsOpen = false }
        )
    }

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
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Fixed Left Brand: AirTether stays pinned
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

            // Horizontally Scrollable Pill Menu starting from SESSION
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    onClick = { isFtpGuideOpen = true }
                )

                PtpStatusChip(
                    isConnected = isPtpConnected,
                    onClick = onTogglePtpSession
                )

                Spacer(modifier = Modifier.width(2.dp))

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

                // Demo / Simulation Dropdown Menu (separated from production UI)
                Box {
                    ExpressivePillChip(
                        label = if (hasMockItems) "DEMO • ON ▾" else "DEMO ▾",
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
                                    fontSize = 12.sp,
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
                                    text = "Load Sample Session",
                                    fontSize = 12.sp,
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
                                        fontSize = 12.sp,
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

            Box(
                modifier = Modifier
                    .height(20.dp)
                    .width(1.dp)
                    .background(colorScheme.outlineVariant)
            )

            // Fixed Right Google-Style Profile & Settings Avatar Button
            ProfileAvatarBadge(
                userProfile = userProfile,
                size = 38.dp,
                showSettingsDot = false,
                modifier = Modifier
                    .clip(CircleShape)
                    .semantics { contentDescription = settingsLabel }
                    .clickable { isSettingsOpen = true }
            )
        }
    }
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

@Composable
private fun FtpConnectionGuideDialog(
    serverStatus: ServerStatus,
    copiedLabel: String?,
    onCopy: (label: String, value: String) -> Unit,
    onToggleServerStatus: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val running = serverStatus as? ServerStatus.Running
    val ip = running?.ipAddress ?: "192.168.43.1"
    val port = running?.port ?: 2121
    val endpoint = "ftp://$ip:$port"
    val isRunning = running != null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colorScheme.surfaceContainerHigh,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = "FTP Server & Camera Setup Guide",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorScheme.surfaceContainer)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isRunning) "LISTENING • $endpoint" else "SERVER STOPPED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isRunning) semantic.success else semantic.warning
                    )
                    Text(
                        text = "Host: $ip   •   Port: $port   •   Passive: 2122",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Auth: Anonymous (any username/password accepted) • Mode: Passive (PASV)",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer)
                            .clickable { onCopy("URL", endpoint) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (copiedLabel == "URL") "✓ Copied URL" else "Copy ftp://IP:Port",
                            fontSize = 11.sp,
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
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (copiedLabel == "IP") "✓ Copied IP" else "Copy IP Only",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Camera FTP Checklist",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "1. Connect camera and this device to the same Wi-Fi / Hotspot.",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "2. Set FTP Server Host = $ip, Port = $port, Passive Mode = ON.",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "3. Enable Auto Transfer after Shooting (RAW or JPG).",
                        fontSize = 11.sp,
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
                    text = if (isRunning) "Stop FTP Server" else "Start FTP Server",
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
