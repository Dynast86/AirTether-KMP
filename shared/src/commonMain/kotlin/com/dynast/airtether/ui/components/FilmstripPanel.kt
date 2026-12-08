package com.dynast.airtether.ui.components

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_retry
import airtether_kmp.shared.generated.resources.action_show_all
import airtether_kmp.shared.generated.resources.badge_new
import airtether_kmp.shared.generated.resources.filmstrip_empty_filtered
import airtether_kmp.shared.generated.resources.filmstrip_empty_queue
import airtether_kmp.shared.generated.resources.filmstrip_header
import airtether_kmp.shared.generated.resources.filmstrip_ingesting_count
import airtether_kmp.shared.generated.resources.filmstrip_ready_count
import airtether_kmp.shared.generated.resources.filter_all
import airtether_kmp.shared.generated.resources.status_ready
import airtether_kmp.shared.generated.resources.transfer_ingesting_ftp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size as CoilSize
import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.ui.layout.LocalExpressiveSpacing
import com.dynast.airtether.ui.layout.expressiveSegmentedItemShape
import com.dynast.airtether.ui.theme.AirTetherThemeTokens
import org.jetbrains.compose.resources.stringResource

@Composable
fun FilmstripPanel(
    items: List<TetherMediaItem>,
    selectedItemId: String?,
    completedCount: Int,
    transferringCount: Int,
    minRatingFilter: Int,
    flagFilter: CullingFlag? = null,
    onSetRatingFilter: (Int) -> Unit,
    onSetFlagFilter: (CullingFlag?) -> Unit = {},
    onSelectItem: (String) -> Unit,
    onUpdateRating: (String, Int, Boolean) -> Unit,
    onRetryTransfer: (String) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val spacing = LocalExpressiveSpacing.current

    Surface(
        color = colorScheme.surfaceContainer,
        modifier = modifier.fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Expressive Pane Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.paneInnerPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.filmstrip_header),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (transferringCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.filmstrip_ingesting_count, transferringCount),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(semantic.successContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.filmstrip_ready_count, completedCount),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = semantic.onSuccessContainer
                        )
                    }
                }
            }

            // Expressive Connected Segmented Rating & Flag Filter Bar
            RatingFilterBar(
                minRatingFilter = minRatingFilter,
                flagFilter = flagFilter,
                onSelectFilter = onSetRatingFilter,
                onSelectFlagFilter = onSetFlagFilter,
                modifier = Modifier.padding(horizontal = spacing.paneInnerPadding)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Expressive Segmented LazyColumn Filmstrip List or Empty State
            if (items.isEmpty()) {
                val hasActiveFilter = minRatingFilter > 0 || flagFilter != null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(spacing.paneInnerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when {
                                minRatingFilter > 0 -> stringResource(Res.string.filmstrip_empty_filtered, minRatingFilter)
                                flagFilter == CullingFlag.PICK -> "No Picked photos"
                                flagFilter == CullingFlag.REJECT -> "No Rejected photos"
                                else -> stringResource(Res.string.filmstrip_empty_queue)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                        if (hasActiveFilter) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer)
                                    .clickable {
                                        onSetRatingFilter(0)
                                        if (flagFilter != null) onSetFlagFilter(null)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.action_show_all),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = spacing.paneInnerPadding,
                        end = spacing.paneInnerPadding,
                        bottom = spacing.paneInnerPadding + bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.listItemGap)
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isSelected = item.id == selectedItemId
                        val isLatest = index == 0
                        val itemShape = expressiveSegmentedItemShape(
                            index = index,
                            totalCount = items.size,
                            isSelected = isSelected
                        )
                        FilmstripItemCard(
                            item = item,
                            isSelected = isSelected,
                            isLatest = isLatest,
                            shape = itemShape,
                            onClick = { onSelectItem(item.id) },
                            onRatingChange = { star, toggle -> onUpdateRating(item.id, star, toggle) },
                            onRetry = { onRetryTransfer(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingFilterBar(
    minRatingFilter: Int,
    flagFilter: CullingFlag?,
    onSelectFilter: (Int) -> Unit,
    onSelectFlagFilter: (CullingFlag?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val allLabel = stringResource(Res.string.filter_all)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val options = listOf(0, 1, 2, 3, 4, 5)
            options.forEach { rating ->
                val isSelected = minRatingFilter == rating
                val bgColor = when {
                    isSelected && rating == 0 -> colorScheme.primaryContainer
                    isSelected -> semantic.warningContainer
                    else -> Color.Transparent
                }
                val textColor = when {
                    isSelected && rating == 0 -> colorScheme.onPrimaryContainer
                    isSelected -> semantic.onWarningContainer
                    else -> colorScheme.onSurfaceVariant
                }
                val label = when (rating) {
                    0 -> allLabel
                    5 -> "★5"
                    else -> "★$rating+"
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable {
                            val next = if (isSelected && rating != 0) 0 else rating
                            onSelectFilter(next)
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlagFilterPill(
                label = allLabel,
                selected = flagFilter == null,
                selectedBg = colorScheme.primaryContainer,
                selectedText = colorScheme.onPrimaryContainer,
                onClick = { onSelectFlagFilter(null) },
                modifier = Modifier.weight(1f)
            )
            FlagFilterPill(
                label = "✓ PICK",
                selected = flagFilter == CullingFlag.PICK,
                selectedBg = semantic.successContainer,
                selectedText = semantic.onSuccessContainer,
                onClick = { onSelectFlagFilter(CullingFlag.PICK) },
                modifier = Modifier.weight(1f)
            )
            FlagFilterPill(
                label = "✕ REJECT",
                selected = flagFilter == CullingFlag.REJECT,
                selectedBg = semantic.dangerContainer,
                selectedText = semantic.onDangerContainer,
                onClick = { onSelectFlagFilter(CullingFlag.REJECT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FlagFilterPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) selectedText else colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun FilmstripItemCard(
    item: TetherMediaItem,
    isSelected: Boolean,
    isLatest: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRatingChange: (Int, Boolean) -> Unit,
    onRetry: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors

    val cardBackground = when {
        isSelected -> colorScheme.primaryContainer
        item.transferStatus is TransferStatus.Failed -> semantic.dangerContainer.copy(alpha = 0.45f)
        else -> colorScheme.surfaceContainerLow
    }
    val primaryTextColor = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface
    val secondaryTextColor = if (isSelected) {
        colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        colorScheme.onSurfaceVariant
    }

    val borderModifier = when {
        isSelected -> Modifier.border(1.5.dp, colorScheme.primary, shape)
        item.transferStatus is TransferStatus.Failed -> Modifier.border(1.dp, semantic.danger.copy(alpha = 0.55f), shape)
        else -> Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBackground)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThumbnailPreviewBox(
                item = item,
                isLatest = isLatest
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fileName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    FormatBadgePill(
                        isRaw = item.isRaw,
                        extension = item.extension
                    )
                }

                Text(
                    text = "${item.formattedFileSize} • ${item.capturedAt}",
                    fontSize = 11.sp,
                    color = secondaryTextColor,
                    fontFamily = FontFamily.Monospace
                )

                item.exifMetadata?.let { exif ->
                    Text(
                        text = "${exif.focalLength}  ${exif.aperture}  ${exif.shutterSpeed}  ISO ${exif.iso}",
                        fontSize = 10.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (val status = item.transferStatus) {
            is TransferStatus.Transferring -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.transfer_ingesting_ftp),
                            fontSize = 10.sp,
                            color = colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${status.progressPercent}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { status.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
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
                        starFontSize = 14.sp,
                        compact = true,
                        showAlwaysZeroButton = false,
                        unfilledColor = secondaryTextColor.copy(alpha = 0.6f),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.colorLabel != ColorLabel.NONE) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.colorLabel.colorHex))
                                    .border(1.dp, colorScheme.surface, CircleShape)
                            )
                        }
                        when (item.flag) {
                            CullingFlag.PICK -> {
                                Text(
                                    text = "PICK",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) colorScheme.onPrimaryContainer else semantic.success
                                )
                            }
                            CullingFlag.REJECT -> {
                                Text(
                                    text = "REJ",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.danger
                                )
                            }
                            CullingFlag.UNFLAGGED -> {
                                Text(
                                    text = stringResource(Res.string.status_ready),
                                    fontSize = 9.sp,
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
                        fontSize = 10.sp,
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
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.action_retry),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = semantic.onDangerContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThumbnailPreviewBox(
    item: TetherMediaItem,
    isLatest: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val platformContext = LocalPlatformContext.current
    val accent = Color(item.previewAccentHex)
    val uri = item.displayUri
    var isLoaded by remember(uri) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(width = 74.dp, height = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.42f),
                        colorScheme.surfaceContainerHighest
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isLoaded) {
            Text(
                text = item.extension,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurface
            )
        }

        if (uri != null) {
            val request = remember(uri, platformContext) {
                ImageRequest.Builder(platformContext)
                    .data(uri)
                    .size(CoilSize(256, 256))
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
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = stringResource(Res.string.badge_new),
                    fontSize = 7.sp,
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
    extension: String
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AirTetherThemeTokens.semanticColors
    val containerColor = if (isRaw) semantic.warningContainer else colorScheme.secondaryContainer
    val textColor = if (isRaw) semantic.onWarningContainer else colorScheme.onSecondaryContainer

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isRaw) "RAW•$extension" else "JPG",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}
