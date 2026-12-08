package com.dynast.airtether.ui.components.settings

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.settings_drive_auto_upload_signed_out
import airtether_kmp.shared.generated.resources.settings_drive_auto_upload_title
import airtether_kmp.shared.generated.resources.settings_drive_backup_title
import airtether_kmp.shared.generated.resources.settings_drive_badge_auto
import airtether_kmp.shared.generated.resources.settings_drive_badge_off
import airtether_kmp.shared.generated.resources.settings_drive_badge_ready
import airtether_kmp.shared.generated.resources.settings_drive_folder_path
import airtether_kmp.shared.generated.resources.settings_drive_jpg_off
import airtether_kmp.shared.generated.resources.settings_drive_jpg_on
import airtether_kmp.shared.generated.resources.settings_drive_raw_off
import airtether_kmp.shared.generated.resources.settings_drive_raw_on
import airtether_kmp.shared.generated.resources.settings_drive_stats
import airtether_kmp.shared.generated.resources.settings_drive_stats_failed
import airtether_kmp.shared.generated.resources.settings_drive_status_failed
import airtether_kmp.shared.generated.resources.settings_drive_status_queued
import airtether_kmp.shared.generated.resources.settings_drive_status_uploaded
import airtether_kmp.shared.generated.resources.settings_drive_status_uploading
import airtether_kmp.shared.generated.resources.settings_drive_upload_rated
import airtether_kmp.shared.generated.resources.settings_drive_upload_selected
import airtether_kmp.shared.generated.resources.settings_section_cloud
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.sync.DriveUploadStatus
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

/**
 * Google Drive 클라우드 백업 설정 및 수동 업로드 섹션.
 */
@Composable
internal fun SettingsCloudDriveSection(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val isGoogleSignedIn = state.googleAuthState is GoogleAuthState.SignedIn

    Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2)) {
        SectionOverline(text = stringResource(Res.string.settings_section_cloud))

        Surface(
            shape = RoundedCornerShape(AirTetherRadius.Card),
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space12),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.settings_drive_backup_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.settings_drive_folder_path, state.sessionName),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val badgeText = when {
                        isGoogleSignedIn && state.driveActiveUploadCount > 0 -> "↑${state.driveActiveUploadCount}"
                        isGoogleSignedIn && state.driveSyncSettings.autoUploadEnabled ->
                            stringResource(Res.string.settings_drive_badge_auto)
                        isGoogleSignedIn -> stringResource(Res.string.settings_drive_badge_ready)
                        else -> stringResource(Res.string.settings_drive_badge_off)
                    }
                    val badgeBg = if (isGoogleSignedIn) semantic.successContainer else colorScheme.surfaceContainerHigh
                    val badgeFg = if (isGoogleSignedIn) semantic.onSuccessContainer else colorScheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeBg)
                            .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space2)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = AirTetherTextSize.Badge,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }
                }

                val baseStats = stringResource(
                    Res.string.settings_drive_stats,
                    state.driveUploadedCount,
                    state.driveActiveUploadCount
                )
                val failedSuffix = if (state.driveFailedUploadCount > 0) {
                    stringResource(Res.string.settings_drive_stats_failed, state.driveFailedUploadCount)
                } else {
                    ""
                }
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_drive_auto_upload_title),
                    subtitle = if (isGoogleSignedIn) {
                        baseStats + failedSuffix
                    } else {
                        stringResource(Res.string.settings_drive_auto_upload_signed_out)
                    },
                    checked = state.driveSyncSettings.autoUploadEnabled,
                    onCheckedChange = { actions.onToggleDriveAutoUpload() },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .padding(AirTetherDimens.Space4),
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
                ) {
                    ThemeModeSegmentPill(
                        icon = "",
                        label = stringResource(
                            if (state.driveSyncSettings.includeRaw) Res.string.settings_drive_raw_on
                            else Res.string.settings_drive_raw_off
                        ),
                        selected = state.driveSyncSettings.includeRaw,
                        onClick = {
                            actions.onUpdateDriveFormatFilter(
                                !state.driveSyncSettings.includeRaw,
                                state.driveSyncSettings.includeJpg
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeSegmentPill(
                        icon = "",
                        label = stringResource(
                            if (state.driveSyncSettings.includeJpg) Res.string.settings_drive_jpg_on
                            else Res.string.settings_drive_jpg_off
                        ),
                        selected = state.driveSyncSettings.includeJpg,
                        onClick = {
                            actions.onUpdateDriveFormatFilter(
                                state.driveSyncSettings.includeRaw,
                                !state.driveSyncSettings.includeJpg
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isGoogleSignedIn) {
                    DriveUploadActionRow(state = state, actions = actions)
                    DriveUploadStatusBanner(
                        selectedStatus = state.selectedDriveUploadStatus,
                        latestError = state.latestDriveUploadError,
                    )
                }
            }
        }
    }
}

@Composable
private fun DriveUploadActionRow(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space6)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(
                    if (state.hasSelectedCompletedItem) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
                )
                .clickable(
                    enabled = state.hasSelectedCompletedItem,
                    onClick = actions.onUploadSelectedToDrive
                )
                .padding(vertical = AirTetherDimens.Space8),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(Res.string.settings_drive_upload_selected),
                fontSize = AirTetherTextSize.Label,
                fontWeight = FontWeight.Bold,
                color = if (state.hasSelectedCompletedItem) {
                    colorScheme.onPrimaryContainer
                } else {
                    colorScheme.onSurfaceVariant
                }
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(semantic.successContainer)
                .clickable { actions.onUploadRatedToDrive(1) }
                .padding(vertical = AirTetherDimens.Space8),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(Res.string.settings_drive_upload_rated),
                fontSize = AirTetherTextSize.Label,
                fontWeight = FontWeight.Bold,
                color = semantic.onSuccessContainer
            )
        }
    }
}

@Composable
private fun DriveUploadStatusBanner(
    selectedStatus: DriveUploadStatus?,
    latestError: String?,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    when (selectedStatus) {
        is DriveUploadStatus.Queued -> {
            Text(
                text = stringResource(Res.string.settings_drive_status_queued),
                fontSize = AirTetherTextSize.Label,
                color = colorScheme.onSurfaceVariant,
            )
        }

        is DriveUploadStatus.Uploading -> {
            val percent = (selectedStatus.progress * 100f).toInt().coerceIn(0, 100)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
            ) {
                Text(
                    text = stringResource(Res.string.settings_drive_status_uploading, percent),
                    fontSize = AirTetherTextSize.Label,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary,
                )
                LinearProgressIndicator(
                    progress = { selectedStatus.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AirTetherComponentSize.LinearProgressSm)
                        .clip(CircleShape),
                )
            }
        }

        is DriveUploadStatus.Uploaded -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AirTetherRadius.Small))
                    .background(semantic.successContainer.copy(alpha = AirTetherAlpha.BadgeWash))
                    .padding(horizontal = AirTetherDimens.Space10, vertical = AirTetherDimens.Space6)
            ) {
                Text(
                    text = stringResource(Res.string.settings_drive_status_uploaded, selectedStatus.driveFileId),
                    fontSize = AirTetherTextSize.Label,
                    fontWeight = FontWeight.Medium,
                    color = semantic.onSuccessContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        else -> Unit
    }

    if (!latestError.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AirTetherRadius.Small))
                .background(colorScheme.errorContainer)
                .padding(horizontal = AirTetherDimens.Space10, vertical = AirTetherDimens.Space8)
        ) {
            SelectionContainer {
                Text(
                    text = stringResource(Res.string.settings_drive_status_failed, latestError),
                    fontSize = AirTetherTextSize.Label,
                    color = colorScheme.onErrorContainer,
                )
            }
        }
    }
}
