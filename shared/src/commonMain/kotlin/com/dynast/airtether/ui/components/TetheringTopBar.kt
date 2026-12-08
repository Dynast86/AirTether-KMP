package com.dynast.airtether.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.ui.theme.StudioBorder
import com.dynast.airtether.ui.theme.StudioDanger
import com.dynast.airtether.ui.theme.StudioPrimary
import com.dynast.airtether.ui.theme.StudioSecondary
import com.dynast.airtether.ui.theme.StudioSurface
import com.dynast.airtether.ui.theme.StudioSurfaceVariant
import com.dynast.airtether.ui.theme.StudioTextPrimary
import com.dynast.airtether.ui.theme.StudioTextSecondary
import com.dynast.airtether.ui.theme.StudioWarning

@Composable
fun TetheringTopBar(
    sessionName: String,
    serverStatus: ServerStatus,
    isLiveFollowEnabled: Boolean,
    isExifOverlayVisible: Boolean,
    totalCount: Int,
    hasMockItems: Boolean,
    isPtpConnected: Boolean,
    isLiveViewActive: Boolean,
    ptpEndpointLabel: String? = null,
    ptpErrorMessage: String? = null,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onSimulateIncomingPhoto: () -> Unit,
    onLoadDemoSession: () -> Unit = {},
    onToggleServerStatus: () -> Unit,
    onUpdateSessionName: (String) -> Unit,
    onClearMockItems: () -> Unit,
    onTogglePtpSession: () -> Unit,
    onToggleLiveView: () -> Unit,
    onTriggerShutter: () -> Unit,
    onConnectWifiPtp: (host: String, port: Int) -> Unit = { _, _ -> },
    onOpenVirtualCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isEditingSessionName by remember { mutableStateOf(false) }
    var draftSessionName by remember(sessionName) { mutableStateOf(sessionName) }
    var isConnectingWifiPtp by remember { mutableStateOf(false) }
    var draftPtpHost by remember { mutableStateOf("192.168.0.") }
    var draftPtpPort by remember { mutableStateOf("15740") }
    var isFtpGuideOpen by remember { mutableStateOf(false) }
    var isDemoMenuExpanded by remember { mutableStateOf(false) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val clipboardManager = LocalClipboardManager.current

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

    if (isConnectingWifiPtp) {
        AlertDialog(
            onDismissRequest = { isConnectingWifiPtp = false },
            containerColor = StudioSurface,
            titleContentColor = StudioTextPrimary,
            textContentColor = StudioTextSecondary,
            title = {
                Text(
                    text = "Connect Wi-Fi PTP / Virtual Phone Cam",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Enter Nikon camera or Phone Virtual Camera IP address on the same Wi-Fi.",
                        fontSize = 12.sp,
                        color = StudioTextSecondary
                    )
                    OutlinedTextField(
                        value = draftPtpHost,
                        onValueChange = { draftPtpHost = it },
                        singleLine = true,
                        label = { Text("IP Address (e.g. 192.168.0.15)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary,
                            focusedBorderColor = StudioPrimary,
                            unfocusedBorderColor = StudioBorder,
                            focusedLabelColor = StudioPrimary,
                            unfocusedLabelColor = StudioTextSecondary,
                            cursorColor = StudioPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPtpPort,
                        onValueChange = { draftPtpPort = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("PTP/IP Port (default 15740)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary,
                            focusedBorderColor = StudioPrimary,
                            unfocusedBorderColor = StudioBorder,
                            focusedLabelColor = StudioPrimary,
                            unfocusedLabelColor = StudioTextSecondary,
                            cursorColor = StudioPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!ptpErrorMessage.isNullOrBlank()) {
                        Text(
                            text = ptpErrorMessage,
                            fontSize = 11.sp,
                            color = StudioDanger
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = draftPtpHost.trim().isNotEmpty(),
                    onClick = {
                        val port = draftPtpPort.toIntOrNull() ?: 15740
                        onConnectWifiPtp(draftPtpHost.trim(), port)
                        isConnectingWifiPtp = false
                    }
                ) {
                    Text("Connect & LiveView", color = StudioPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isConnectingWifiPtp = false }) {
                    Text("Cancel", color = StudioTextSecondary)
                }
            }
        )
    }

    if (isEditingSessionName) {
        AlertDialog(
            onDismissRequest = { isEditingSessionName = false },
            containerColor = StudioSurface,
            titleContentColor = StudioTextPrimary,
            textContentColor = StudioTextSecondary,
            title = {
                Text(
                    text = "Rename Session",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = draftSessionName,
                    onValueChange = { draftSessionName = it },
                    singleLine = true,
                    label = { Text("Session Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = StudioTextPrimary,
                        unfocusedTextColor = StudioTextPrimary,
                        focusedBorderColor = StudioPrimary,
                        unfocusedBorderColor = StudioBorder,
                        focusedLabelColor = StudioPrimary,
                        unfocusedLabelColor = StudioTextSecondary,
                        cursorColor = StudioPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draftSessionName.trim().isNotEmpty(),
                    onClick = {
                        onUpdateSessionName(draftSessionName)
                        isEditingSessionName = false
                    }
                ) {
                    Text("Save", color = StudioPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingSessionName = false }) {
                    Text("Cancel", color = StudioTextSecondary)
                }
            }
        )
    }

    Surface(
        color = StudioSurface,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .border(width = 1.dp, color = StudioBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Brand + Session Name + FTP IP/Port Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(StudioPrimary)
                    )
                    Text(
                        text = "AirTether",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = StudioTextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .height(20.dp)
                        .width(1.dp)
                        .background(StudioBorder)
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioSurfaceVariant)
                        .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                        .clickable {
                            draftSessionName = sessionName
                            isEditingSessionName = true
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SESSION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = sessionName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "($totalCount)",
                        fontSize = 11.sp,
                        color = StudioPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "✎",
                        fontSize = 11.sp,
                        color = StudioTextSecondary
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
            }

            // Right: Phone Cam, Wi-Fi PTP, LiveView, Shutter, Demo Menu, Live Follow, EXIF HUD
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onOpenVirtualCamera != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioSecondary.copy(alpha = 0.16f))
                            .border(1.dp, StudioSecondary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenVirtualCamera)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Phone Cam",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioSurfaceVariant)
                        .border(
                            1.dp,
                            if (ptpEndpointLabel != null && isPtpConnected) StudioPrimary.copy(alpha = 0.7f) else StudioBorder,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { isConnectingWifiPtp = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (ptpEndpointLabel != null && isPtpConnected) "Wi-Fi: $ptpEndpointLabel" else "Wi-Fi PTP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ptpEndpointLabel != null && isPtpConnected) StudioPrimary else StudioTextSecondary
                    )
                }

                LiveViewToggleChip(
                    isActive = isLiveViewActive,
                    onClick = onToggleLiveView
                )

                if (isPtpConnected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioWarning.copy(alpha = 0.16f))
                            .border(1.dp, StudioWarning.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onTriggerShutter)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SHUTTER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioWarning
                        )
                    }
                }

                // Demo / Simulation Dropdown Menu (separated from production UI)
                Box {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (hasMockItems) StudioWarning.copy(alpha = 0.14f) else StudioSurfaceVariant
                            )
                            .border(
                                1.dp,
                                if (hasMockItems) StudioWarning.copy(alpha = 0.55f) else StudioBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { isDemoMenuExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (hasMockItems) "DEMO • ON ▾" else "DEMO ▾",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasMockItems) StudioWarning else StudioTextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = isDemoMenuExpanded,
                        onDismissRequest = { isDemoMenuExpanded = false },
                        containerColor = StudioSurface,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "+ Simulate FTP Shot",
                                    fontSize = 12.sp,
                                    color = StudioPrimary,
                                    fontWeight = FontWeight.SemiBold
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
                                    color = StudioTextPrimary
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
                                        text = "Clear Sample Items",
                                        fontSize = 12.sp,
                                        color = StudioDanger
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

                LiveFollowToggleChip(
                    isLiveFollowEnabled = isLiveFollowEnabled,
                    onClick = onToggleLiveFollow
                )

                ExifToggleChip(
                    isVisible = isExifOverlayVisible,
                    onClick = onToggleExifOverlay
                )
            }
        }
    }
}

@Composable
private fun PtpStatusChip(
    isConnected: Boolean,
    onClick: () -> Unit
) {
    val dotColor = if (isConnected) StudioSecondary else StudioTextSecondary
    val borderColor = if (isConnected) StudioSecondary.copy(alpha = 0.5f) else StudioBorder
    val label = if (isConnected) "PTP: ON" else "PTP: OFF"

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(StudioSurfaceVariant)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = StudioTextPrimary
        )
    }
}

@Composable
private fun LiveViewToggleChip(
    isActive: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isActive) StudioDanger.copy(alpha = 0.18f) else StudioSurfaceVariant
    val borderColor = if (isActive) StudioDanger.copy(alpha = 0.65f) else StudioBorder
    val contentColor = if (isActive) StudioDanger else StudioTextSecondary

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(contentColor)
        )
        Text(
            text = if (isActive) "LIVE VIEW: ON" else "LIVE VIEW",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
private fun FtpServerStatusBadge(
    serverStatus: ServerStatus,
    onClick: () -> Unit
) {
    val (dotColor, statusLabel, borderColor) = when (serverStatus) {
        is ServerStatus.Running -> Triple(
            StudioSecondary,
            "FTP LISTEN • ${serverStatus.ipAddress}:${serverStatus.port}",
            StudioSecondary.copy(alpha = 0.45f)
        )
        ServerStatus.Starting -> Triple(
            StudioWarning,
            "FTP STARTING...",
            StudioWarning.copy(alpha = 0.45f)
        )
        ServerStatus.Stopped -> Triple(
            StudioTextSecondary,
            "FTP STOPPED (TAP TO START)",
            StudioBorder
        )
        is ServerStatus.Error -> Triple(
            StudioDanger,
            "FTP ERROR • ${serverStatus.message}",
            StudioDanger.copy(alpha = 0.5f)
        )
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(StudioSurfaceVariant)
            .border(1.dp, borderColor, RoundedCornerShape(50))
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
            color = StudioTextPrimary
        )
    }
}

@Composable
private fun LiveFollowToggleChip(
    isLiveFollowEnabled: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isLiveFollowEnabled) {
        StudioSecondary.copy(alpha = 0.18f)
    } else {
        StudioWarning.copy(alpha = 0.15f)
    }
    val borderColor = if (isLiveFollowEnabled) {
        StudioSecondary.copy(alpha = 0.6f)
    } else {
        StudioWarning.copy(alpha = 0.5f)
    }
    val contentColor = if (isLiveFollowEnabled) StudioSecondary else StudioWarning
    val label = if (isLiveFollowEnabled) "LIVE FOLLOW: ON" else "LIVE FOLLOW: PAUSED"

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(contentColor)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
private fun ExifToggleChip(
    isVisible: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isVisible) {
        StudioPrimary.copy(alpha = 0.18f)
    } else {
        StudioSurfaceVariant
    }
    val borderColor = if (isVisible) StudioPrimary.copy(alpha = 0.6f) else StudioBorder
    val textColor = if (isVisible) StudioPrimary else StudioTextSecondary

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isVisible) "EXIF HUD: ON" else "EXIF HUD: OFF",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun FtpConnectionGuideDialog(
    serverStatus: ServerStatus,
    copiedLabel: String?,
    onCopy: (label: String, value: String) -> Unit,
    onToggleServerStatus: () -> Unit,
    onDismiss: () -> Unit,
) {
    val running = serverStatus as? ServerStatus.Running
    val ip = running?.ipAddress ?: "192.168.43.1"
    val port = running?.port ?: 2121
    val endpoint = "ftp://$ip:$port"
    val isRunning = running != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        textContentColor = StudioTextSecondary,
        title = {
            Text(
                text = "FTP Server & Camera Setup Guide",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Status + Endpoint card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioSurfaceVariant)
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isRunning) "LISTENING • $endpoint" else "SERVER STOPPED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isRunning) StudioSecondary else StudioWarning
                    )
                    Text(
                        text = "Host: $ip   •   Port: $port   •   Passive: 2122",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "Auth: Anonymous (any username/password accepted) • Mode: Passive (PASV)",
                        fontSize = 11.sp,
                        color = StudioTextSecondary
                    )
                }

                // Copy buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(StudioPrimary.copy(alpha = 0.16f))
                            .border(1.dp, StudioPrimary.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                            .clickable { onCopy("URL", endpoint) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (copiedLabel == "URL") "✓ Copied URL" else "Copy ftp://IP:Port",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(StudioSurfaceVariant)
                            .border(1.dp, StudioBorder, RoundedCornerShape(7.dp))
                            .clickable { onCopy("IP", ip) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (copiedLabel == "IP") "✓ Copied IP" else "Copy IP Only",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioTextPrimary
                        )
                    }
                }

                // Quick camera checklist
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Camera FTP Checklist",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "1. Connect camera and this device to the same Wi-Fi / Hotspot.",
                        fontSize = 11.sp,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = "2. Set FTP Server Host = $ip, Port = $port, Passive Mode = ON.",
                        fontSize = 11.sp,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = "3. Enable Auto Transfer after Shooting (RAW or JPG).",
                        fontSize = 11.sp,
                        color = StudioTextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onToggleServerStatus) {
                Text(
                    text = if (isRunning) "Stop FTP Server" else "Start FTP Server",
                    color = if (isRunning) StudioDanger else StudioSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = StudioTextSecondary)
            }
        }
    )
}
