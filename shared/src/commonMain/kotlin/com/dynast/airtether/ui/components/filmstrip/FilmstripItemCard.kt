package com.dynast.airtether.ui.components.filmstrip

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_retry
import airtether_kmp.shared.generated.resources.badge_flag_pick
import airtether_kmp.shared.generated.resources.badge_flag_reject
import airtether_kmp.shared.generated.resources.badge_format_jpg
import airtether_kmp.shared.generated.resources.badge_format_raw
import airtether_kmp.shared.generated.resources.badge_new
import airtether_kmp.shared.generated.resources.status_ready
import airtether_kmp.shared.generated.resources.transfer_ingesting_ftp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.ui.components.StarRatingControl
import com.dynast.airtether.ui.theme.AirTetherAlpha
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherRadius
import com.dynast.airtether.ui.theme.AirTetherTextSize
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import com.dynast.airtether.ui.theme.AirTetherViewerDefaults
import org.jetbrains.compose.resources.stringResource
import coil3.size.Size as CoilSize

/**
 * 필름스트립 내 단일 미디어 아이템 카드(썸네일, 파일 정보, 전송 상태, 별점·플래그 표시).
 */
@Composable
internal fun FilmstripItemCard(
    item: TetherMediaItem,
    isSelected: Boolean,
    isLatest: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRatingChange: (Int, Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    val cardBackground = when {
        isSelected -> colorScheme.primaryContainer
        item.transferStatus is TransferStatus.Failed -> semantic.dangerContainer.copy(alpha = AirTetherAlpha.FailedCard)
        else -> colorScheme.surfaceContainerLow
    }
    val primaryTextColor = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface
    val secondaryTextColor = if (isSelected) {
        colorScheme.onPrimaryContainer.copy(alpha = AirTetherAlpha.SecondaryMuted)
    } else {
        colorScheme.onSurfaceVariant
    }

    val borderModifier = when {
        isSelected -> Modifier.border(AirTetherBorder.Selected, colorScheme.primary, shape)
        item.transferStatus is TransferStatus.Failed -> Modifier.border(
            AirTetherBorder.Hairline,
            semantic.danger.copy(alpha = AirTetherAlpha.Border),
            shape
        )
        else -> Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBackground)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(AirTetherDimens.Space12)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThumbnailPreviewBox(
                item = item,
                isLatest = isLatest
            )

            Spacer(modifier = Modifier.width(AirTetherDimens.Space12))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fileName,
                        fontSize = AirTetherTextSize.Title,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(AirTetherDimens.Space6))

                    FormatBadgePill(
                        isRaw = item.isRaw,
                        extension = item.extension
                    )
                }

                Text(
                    text = "${item.formattedFileSize} • ${item.capturedAt}",
                    fontSize = AirTetherTextSize.Label,
                    color = secondaryTextColor,
                    fontFamily = FontFamily.Monospace
                )

                item.exifMetadata?.let { exif ->
                    Text(
                        text = "${exif.focalLength}  ${exif.aperture}  ${exif.shutterSpeed}  ISO ${exif.iso}",
                        fontSize = AirTetherTextSize.Caption,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AirTetherDimens.Space8))

        FilmstripItemFooter(
            item = item,
            isSelected = isSelected,
            secondaryTextColor = secondaryTextColor,
            onRatingChange = onRatingChange,
            onRetry = onRetry,
        )
    }
}

@Composable
private fun FilmstripItemFooter(
    item: TetherMediaItem,
    isSelected: Boolean,
    secondaryTextColor: Color,
    onRatingChange: (Int, Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    when (val status = item.transferStatus) {
        is TransferStatus.Transferring -> {
            Column(verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space4)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.transfer_ingesting_ftp),
                        fontSize = AirTetherTextSize.Caption,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${status.progressPercent}%",
                        fontSize = AirTetherTextSize.Caption,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { status.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AirTetherComponentSize.LinearProgressMd)
                        .clip(CircleShape),
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceContainerHighest
                )
            }
        }

        TransferStatus.Completed -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarRatingControl(
                    rating = item.rating,
                    onRatingChange = onRatingChange,
                    starFontSize = AirTetherTextSize.Headline,
                    compact = true,
                    showAlwaysZeroButton = false,
                    unfilledColor = secondaryTextColor.copy(alpha = AirTetherAlpha.UnfilledStar),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AirTetherDimens.Space5),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.colorLabel != ColorLabel.NONE) {
                        Box(
                            modifier = Modifier
                                .size(AirTetherComponentSize.ColorDot)
                                .clip(CircleShape)
                                .background(Color(item.colorLabel.colorHex))
                                .border(AirTetherBorder.Hairline, colorScheme.surface, CircleShape)
                        )
                    }
                    when (item.flag) {
                        CullingFlag.PICK -> {
                            Text(
                                text = stringResource(Res.string.badge_flag_pick),
                                fontSize = AirTetherTextSize.Badge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colorScheme.onPrimaryContainer else semantic.success
                            )
                        }
                        CullingFlag.REJECT -> {
                            Text(
                                text = stringResource(Res.string.badge_flag_reject),
                                fontSize = AirTetherTextSize.Badge,
                                fontWeight = FontWeight.Bold,
                                color = semantic.danger
                            )
                        }
                        CullingFlag.UNFLAGGED -> {
                            Text(
                                text = stringResource(Res.string.status_ready),
                                fontSize = AirTetherTextSize.Badge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colorScheme.onPrimaryContainer else semantic.success
                            )
                        }
                    }
                }
            }
        }

        is TransferStatus.Failed -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.reason,
                    fontSize = AirTetherTextSize.Caption,
                    color = semantic.danger,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(semantic.dangerContainer)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = AirTetherDimens.Space10, vertical = AirTetherDimens.Space4)
                ) {
                    Text(
                        text = stringResource(Res.string.action_retry),
                        fontSize = AirTetherTextSize.Badge,
                        fontWeight = FontWeight.Bold,
                        color = semantic.onDangerContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ThumbnailPreviewBox(
    item: TetherMediaItem,
    isLatest: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    val platformContext = LocalPlatformContext.current
    val accent = Color(item.previewAccentHex)
    val uri = item.displayUri
    var isLoaded by remember(uri) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(width = AirTetherComponentSize.ThumbWidth, height = AirTetherComponentSize.ThumbHeight)
            .clip(RoundedCornerShape(AirTetherRadius.Thumb))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = AirTetherAlpha.ThumbAccent),
                        colorScheme.surfaceContainerHighest
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isLoaded) {
            Text(
                text = item.extension,
                fontSize = AirTetherTextSize.Label,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurface
            )
        }

        if (uri != null) {
            val request = remember(uri, platformContext) {
                ImageRequest.Builder(platformContext)
                    .data(uri)
                    .size(CoilSize(AirTetherViewerDefaults.ThumbCoilSize, AirTetherViewerDefaults.ThumbCoilSize))
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = item.fileName,
                contentScale = ContentScale.Crop,
                onSuccess = { isLoaded = true },
                onError = { isLoaded = false },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isLatest) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(AirTetherDimens.Space4)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .padding(horizontal = AirTetherDimens.Space5, vertical = 1.dp)
            ) {
                Text(
                    text = stringResource(Res.string.badge_new),
                    fontSize = AirTetherTextSize.Micro,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun FormatBadgePill(
    isRaw: Boolean,
    extension: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val containerColor = if (isRaw) semantic.warningContainer else colorScheme.secondaryContainer
    val textColor = if (isRaw) semantic.onWarningContainer else colorScheme.onSecondaryContainer

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = AirTetherDimens.Space7, vertical = AirTetherDimens.Space2)
    ) {
        Text(
            text = if (isRaw) {
                stringResource(Res.string.badge_format_raw, extension)
            } else {
                stringResource(Res.string.badge_format_jpg)
            },
            fontSize = AirTetherTextSize.Badge,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}
