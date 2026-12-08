package com.dynast.airtether.ui.components.settings

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.settings_drive_badge
import airtether_kmp.shared.generated.resources.settings_google_badge
import airtether_kmp.shared.generated.resources.settings_google_oauth_missing
import airtether_kmp.shared.generated.resources.settings_google_signin_button
import airtether_kmp.shared.generated.resources.settings_google_signing_in
import airtether_kmp.shared.generated.resources.settings_google_signout_button
import airtether_kmp.shared.generated.resources.settings_guest_email
import airtether_kmp.shared.generated.resources.settings_guest_name
import airtether_kmp.shared.generated.resources.settings_local_badge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.ui.components.ProfileAvatarBadge
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

/**
 * 설정 다이얼로그 내 프로필 카드(아바타, 이름, 이메일, 인증 배지).
 */
@Composable
internal fun SettingsProfileCard(userProfile: UserProfile) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(AirTetherRadius.ProfileCard),
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space14)
        ) {
            ProfileAvatarBadge(
                userProfile = userProfile,
                size = AirTetherComponentSize.SettingsProfileAvatar,
                showSettingsDot = false
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space2)
            ) {
                Text(
                    text = userProfile.displayName ?: stringResource(Res.string.settings_guest_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = userProfile.email ?: stringResource(Res.string.settings_guest_email),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(AirTetherDimens.Space2))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space2)
                ) {
                    Text(
                        text = if (userProfile.isSignedIn) {
                            stringResource(Res.string.settings_google_badge)
                        } else {
                            stringResource(Res.string.settings_local_badge)
                        },
                        fontSize = AirTetherTextSize.Caption,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

/**
 * Google Drive OAuth 로그인/로그아웃 및 설정 안내 카드.
 */
@Composable
internal fun SettingsGoogleAccountCard(
    googleAuthState: GoogleAuthState,
    isGoogleOAuthConfigured: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val isGoogleSignedIn = googleAuthState is GoogleAuthState.SignedIn
    val isGoogleAuthenticating = googleAuthState is GoogleAuthState.Authenticating

    Surface(
        shape = RoundedCornerShape(AirTetherRadius.LargeCard),
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AirTetherRadius.LargeCard))
            .clickable(enabled = !isGoogleAuthenticating) {
                if (isGoogleSignedIn) onSignOut() else onSignIn()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AirTetherDimens.Space16, vertical = AirTetherDimens.Space12),
            verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
                ) {
                    Box(
                        modifier = Modifier
                            .size(AirTetherComponentSize.GoogleIcon)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            fontSize = AirTetherTextSize.Body,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.primary
                        )
                    }
                    Text(
                        text = when {
                            isGoogleAuthenticating -> stringResource(Res.string.settings_google_signing_in)
                            isGoogleSignedIn -> stringResource(Res.string.settings_google_signout_button)
                            else -> stringResource(Res.string.settings_google_signin_button)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isGoogleSignedIn) colorScheme.error else colorScheme.onSurface
                    )
                }
                if (isGoogleSignedIn) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(semantic.successContainer)
                            .padding(horizontal = AirTetherDimens.Space8, vertical = AirTetherDimens.Space2)
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_drive_badge),
                            fontSize = AirTetherTextSize.Badge,
                            fontWeight = FontWeight.Bold,
                            color = semantic.onSuccessContainer
                        )
                    }
                }
            }

            if (googleAuthState is GoogleAuthState.Error) {
                Text(
                    text = googleAuthState.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.error
                )
            } else if (!isGoogleOAuthConfigured && !isGoogleSignedIn) {
                Text(
                    text = stringResource(Res.string.settings_google_oauth_missing),
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.warning
                )
            }
        }
    }
}

@Composable
internal fun SectionOverline(text: String) {
    Text(
        text = text,
        fontSize = AirTetherTextSize.Caption,
        fontWeight = FontWeight.Bold,
        letterSpacing = AirTetherTextSize.LetterSpacingHeader,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = AirTetherDimens.Space8,
            bottom = AirTetherDimens.Space2,
            top = AirTetherDimens.Space2
        )
    )
}

@Composable
internal fun ThemeModeSegmentPill(
    icon: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        if (selected) colorScheme.primaryContainer else Color.Transparent
    )
    val contentColor by animateColorAsState(
        if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
    )

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = AirTetherDimens.Space8, horizontal = AirTetherDimens.Space6),
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon.isNotEmpty()) {
            Text(
                text = icon,
                fontSize = AirTetherTextSize.Body,
                color = contentColor
            )
        }
        Text(
            text = label,
            fontSize = AirTetherTextSize.Label,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space10)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
