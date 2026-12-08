package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.cd_profile_avatar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dynast.airtether.model.UserProfile
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import org.jetbrains.compose.resources.stringResource
import coil3.size.Size as CoilSize

private const val DEFAULT_INITIAL = "AT"
private const val MONOGRAM_SCALE = 0.34f
private const val GEAR_SCALE = 0.22f
private const val GEAR_BADGE_SCALE = 0.38f

/**
 * Google 스타일의 4색/테마 링을 두른 원형 프로필 아바타 배지.
 *
 * [userProfile]에 아바타 URL이 있으면 이미지를 로드하고, 없거나 로드 전에는 이니셜 모노그램을 표시한다.
 *
 * @param userProfile 표시할 사용자 프로필 정보
 * @param size 아바타 전체 지름 크기
 * @param showSettingsDot 우하단 설정 기어 뱃지 표시 여부
 * @param modifier 외부 레이아웃/클릭 수정자
 */
@Composable
fun ProfileAvatarBadge(
    userProfile: UserProfile,
    size: Dp,
    modifier: Modifier = Modifier,
    showSettingsDot: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val platformContext = LocalPlatformContext.current
    val avatarUrl = userProfile.avatarUrl?.takeIf { it.isNotBlank() }
    var isLoaded by remember(avatarUrl) { mutableStateOf(false) }

    val ringBrush = remember {
        Brush.sweepGradient(colors = AirTetherViewerDefaults.GoogleRingColors)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(width = AirTetherBorder.AvatarRing, brush = ringBrush, shape = CircleShape)
                .padding(AirTetherDimens.Space3)
                .clip(CircleShape)
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (!isLoaded) {
                val initial = userProfile.displayName
                    ?.trim()
                    ?.firstOrNull()
                    ?.uppercaseChar()
                    ?.toString()
                    ?: DEFAULT_INITIAL
                val monogramSize = (size.value * MONOGRAM_SCALE).sp
                Text(
                    text = initial,
                    style = TextStyle(
                        fontSize = monogramSize,
                        lineHeight = monogramSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        ),
                    ),
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }

            if (avatarUrl != null) {
                val request = remember(avatarUrl, platformContext) {
                    ImageRequest.Builder(platformContext)
                        .data(avatarUrl)
                        .size(CoilSize(AirTetherViewerDefaults.AvatarCoilSize, AirTetherViewerDefaults.AvatarCoilSize))
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = userProfile.displayName ?: stringResource(Res.string.cd_profile_avatar),
                    contentScale = ContentScale.Crop,
                    onSuccess = { isLoaded = true },
                    onError = { isLoaded = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showSettingsDot) {
            val gearSize = (size.value * GEAR_SCALE).sp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * GEAR_BADGE_SCALE).dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerLowest)
                    .border(AirTetherBorder.Hairline, colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⚙",
                    style = TextStyle(
                        fontSize = gearSize,
                        lineHeight = gearSize,
                        textAlign = TextAlign.Center,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
