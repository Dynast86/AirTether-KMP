package com.dynast.airtether.ui.components.viewer

import airtether_kmp.shared.generated.resources.Res
import airtether_kmp.shared.generated.resources.action_load_sample_session
import airtether_kmp.shared.generated.resources.viewer_empty_subtitle
import airtether_kmp.shared.generated.resources.viewer_empty_title
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dynast.airtether.model.ServerStatus
import com.dynast.airtether.ui.theme.AirTetherBorder
import com.dynast.airtether.ui.theme.AirTetherComponentSize
import com.dynast.airtether.ui.theme.AirTetherDimens
import com.dynast.airtether.ui.theme.AirTetherTextSize
import org.jetbrains.compose.resources.stringResource

/**
 * 수신된 사진이 없을 때 표시하는 FTP 대기 안내 및 샘플 세션 진입 플레이스홀더.
 */
@Composable
internal fun EmptyViewerPlaceholder(
    serverStatus: ServerStatus,
    onLoadDemoSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val endpointText = (serverStatus as? ServerStatus.Running)?.endpointLabel
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AirTetherDimens.Space8)
        ) {
            Box(
                modifier = Modifier
                    .size(AirTetherComponentSize.EmptyDot)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
            )
            Text(
                text = stringResource(Res.string.viewer_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            if (endpointText != null) {
                Text(
                    text = endpointText,
                    fontSize = AirTetherTextSize.Title,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.primary
                )
            }
            Text(
                text = stringResource(Res.string.viewer_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .padding(top = AirTetherDimens.Space6)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .border(AirTetherBorder.Hairline, colorScheme.outlineVariant, CircleShape)
                    .clickable(onClick = onLoadDemoSession)
                    .padding(horizontal = AirTetherDimens.Space14, vertical = AirTetherDimens.Space7)
            ) {
                Text(
                    text = stringResource(Res.string.action_load_sample_session),
                    fontSize = AirTetherTextSize.Label,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
