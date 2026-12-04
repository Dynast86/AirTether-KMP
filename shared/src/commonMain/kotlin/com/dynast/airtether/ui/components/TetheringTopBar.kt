package com.dynast.airtether.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    isDynamicColorEnabled: Boolean = true,
    onToggleLiveFollow: () -> Unit,
    onToggleExifOverlay: () -> Unit,
    onSimulateIncomingPhoto: () -> Unit,
    onToggleServerStatus: () -> Unit,
    onUpdateSessionName: (String) -> Unit,
    onClearMockItems: () -> Unit,
    onTogglePtpSession: () -> Unit,
    onToggleLiveView: () -> Unit,
    onTriggerShutter: () -> Unit,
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
                    text = "Connect Wi-Fi PTP / Virtual Phone Cam",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Enter Nikon camera or Phone Virtual Camera IP address on the same Wi-Fi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftPtpHost,
                        onValueChange = { draftPtpHost = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("IP Address (e.g. 192.168.0.15)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPtpPort,
                        onValueChange = { draftPtpPort = it.filter(Char::isDigit) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("PTP/IP Port (default 15740)") },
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
                    Text("Connect & LiveView", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isConnectingWifiPtp = false }) {
                    Text("Cancel")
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
                    text = "Rename Session",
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
                    label = { Text("Session Name") },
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
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingSessionName = false }) {
                    Text("Cancel")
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
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Brand + Session Name + FTP IP/Port Badge + PTP Status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        text = "AirTether",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        ),
                        color = colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .height(20.dp)
                        .width(1.dp)
                        .background(colorScheme.outlineVariant)
                )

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
                        text = "SESSION",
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
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            // Right: Clear Sample, Phone Cam, Wi-Fi PTP, LiveView, Shutter, Simulate Shot, Live Follow, EXIF, Theme Menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMockItems) {
                    ExpressivePillChip(
                        label = "Clear Sample",
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurfaceVariant,
                        onClick = onClearMockItems
                    )
                }

                if (onOpenVirtualCamera != null) {
                    ExpressivePillChip(
                        label = "Phone Cam",
                        containerColor = semantic.successContainer,
                        contentColor = semantic.onSuccessContainer,
                        onClick = onOpenVirtualCamera
                    )
                }

                ExpressivePillChip(
                    label = if (ptpEndpointLabel != null && isPtpConnected) "Wi-Fi: $ptpEndpointLabel" else "Wi-Fi PTP",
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

                LiveViewToggleChip(
                    isActive = isLiveViewActive,
                    onClick = onToggleLiveView
                )

                if (isPtpConnected) {
                    ExpressivePillChip(
                        label = "SHUTTER",
                        containerColor = semantic.warningContainer,
                        contentColor = semantic.onWarningContainer,
                        onClick = onTriggerShutter
                    )
                }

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
                        text = "+ Simulate FTP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                LiveFollowToggleChip(
                    isLiveFollowEnabled = isLiveFollowEnabled,
                    onClick = onToggleLiveFollow
                )

                ExifToggleChip(
                    isVisible = isExifOverlayVisible,
                    onClick = onToggleExifOverlay
                )

                // Expressive Theme & Color Harmony Menu
                Box {
                    val themeLabel = when (themeMode) {
                        ThemeMode.SYSTEM -> "AUTO"
                        ThemeMode.LIGHT -> "LIGHT"
                        ThemeMode.DARK -> "DARK"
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
                            text = "APPEARANCE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        ThemeModeOptionItem(
                            icon = "◐",
                            title = "System (Auto)",
                            subtitle = "Follow OS Dark / Light",
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = {
                                onSetThemeMode(ThemeMode.SYSTEM)
                                isAppearanceMenuOpen = false
                            }
                        )
                        ThemeModeOptionItem(
                            icon = "☀",
                            title = "Light Mode",
                            subtitle = "Bright studio surface",
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = {
                                onSetThemeMode(ThemeMode.LIGHT)
                                isAppearanceMenuOpen = false
                            }
                        )
                        ThemeModeOptionItem(
                            icon = "☾",
                            title = "Dark Mode",
                            subtitle = "Low-glare darkroom",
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
                                            text = "Color Harmony",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isPlatformDynamicColorSupported) {
                                                "Android Dynamic Color + Harmony"
                                            } else {
                                                "Harmonize status accents"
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
    val label = if (isConnected) "PTP: ON" else "PTP: OFF"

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
private fun LiveViewToggleChip(
    isActive: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val containerColor = if (isActive) semantic.dangerContainer else colorScheme.surfaceContainerHigh
    val contentColor = if (isActive) semantic.onDangerContainer else colorScheme.onSurfaceVariant
    val dotColor = if (isActive) semantic.danger else colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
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
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val (dotColor, statusLabel, containerColor, textColor) = when (serverStatus) {
        is ServerStatus.Running -> Quadruple(
            semantic.success,
            "FTP • ${serverStatus.ipAddress}:${serverStatus.port}",
            semantic.successContainer,
            semantic.onSuccessContainer
        )
        ServerStatus.Starting -> Quadruple(
            semantic.warning,
            "FTP STARTING...",
            semantic.warningContainer,
            semantic.onWarningContainer
        )
        ServerStatus.Stopped -> Quadruple(
            colorScheme.onSurfaceVariant,
            "FTP STOPPED",
            colorScheme.surfaceContainerHigh,
            colorScheme.onSurfaceVariant
        )
        is ServerStatus.Error -> Quadruple(
            semantic.danger,
            "FTP ERROR • ${serverStatus.message}",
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

@Composable
private fun LiveFollowToggleChip(
    isLiveFollowEnabled: Boolean,
    onClick: () -> Unit
) {
    val semantic = AirTetherThemeTokens.semanticColors
    val containerColor = if (isLiveFollowEnabled) semantic.successContainer else semantic.warningContainer
    val contentColor = if (isLiveFollowEnabled) semantic.onSuccessContainer else semantic.onWarningContainer
    val dotColor = if (isLiveFollowEnabled) semantic.success else semantic.warning
    val label = if (isLiveFollowEnabled) "FOLLOW: ON" else "FOLLOW: PAUSED"

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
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
            color = contentColor
        )
    }
}

@Composable
private fun ExifToggleChip(
    isVisible: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isVisible) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
    val textColor = if (isVisible) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isVisible) "EXIF: ON" else "EXIF: OFF",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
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
