package com.dynast.airtether.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.dynast.airtether.model.ThemeMode

// Legacy studio palette tokens (kept for backwards compatibility where referenced)
val StudioBackground = Color(0xFF0B0E14)
val StudioSurface = Color(0xFF131822)
val StudioSurfaceVariant = Color(0xFF1C2331)
val StudioBorder = Color(0xFF2A3447)
val StudioPrimary = Color(0xFF38BDF8)
val StudioSecondary = Color(0xFF10B981)
val StudioWarning = Color(0xFFF59E0B)
val StudioDanger = Color(0xFFF43F5E)
val StudioTextPrimary = Color(0xFFF1F5F9)
val StudioTextSecondary = Color(0xFF94A3B8)

/**
 * Semantic status colors harmonized with the active Material 3 [ColorScheme.primary]
 * (Material 3 Color Harmony).
 */
@Immutable
data class AirTetherSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val viewerCanvas: Color,
)

private val AirTetherDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF003549),
    primaryContainer = Color(0xFF004D68),
    onPrimaryContainer = Color(0xFFC4E7FF),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF003826),
    secondaryContainer = Color(0xFF005139),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = Color(0xFF5F4100),
    onTertiaryContainer = Color(0xFFFEF08A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6ECF5),
    surface = Color(0xFF11161F),
    onSurface = Color(0xFFE6ECF5),
    surfaceVariant = Color(0xFF1E2634),
    onSurfaceVariant = Color(0xFF9AA8BC),
    surfaceContainerLowest = Color(0xFF090C11),
    surfaceContainerLow = Color(0xFF11161F),
    surfaceContainer = Color(0xFF161D28),
    surfaceContainerHigh = Color(0xFF1F2836),
    surfaceContainerHighest = Color(0xFF283344),
    outline = Color(0xFF424E63),
    outlineVariant = Color(0xFF283244),
    inverseSurface = Color(0xFFE6ECF5),
    inverseOnSurface = Color(0xFF181D26),
    inversePrimary = Color(0xFF00668A),
)

private val AirTetherLightColorScheme = lightColorScheme(
    primary = Color(0xFF006488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC5E7FF),
    onPrimaryContainer = Color(0xFF001E2C),
    secondary = Color(0xFF006C4C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF8EF7CC),
    onSecondaryContainer = Color(0xFF002115),
    tertiary = Color(0xFF835400),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB2),
    onTertiaryContainer = Color(0xFF291800),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF171C24),
    surface = Color(0xFFF8FAFD),
    onSurface = Color(0xFF171C24),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5F9),
    surfaceContainer = Color(0xFFE9EFF6),
    surfaceContainerHigh = Color(0xFFE0E7F0),
    surfaceContainerHighest = Color(0xFFD5DFEA),
    outline = Color(0xFF748196),
    outlineVariant = Color(0xFFC6D0DE),
    inverseSurface = Color(0xFF2B313B),
    inverseOnSurface = Color(0xFFEEF2F7),
    inversePrimary = Color(0xFF7DD3FC),
)

/**
 * Material 3 Expressive rounded shape scale.
 */
private val AirTetherExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Blends a semantic [designColor] subtly toward the active theme [sourceColor]
 * so status indicators (success, warning, danger) harmonize naturally with Material You / Dynamic Color.
 */
fun harmonizeColor(
    designColor: Color,
    sourceColor: Color,
    factor: Float = 0.16f
): Color = lerp(designColor, sourceColor, factor.coerceIn(0f, 0.35f))

private fun buildSemanticColors(
    colorScheme: ColorScheme,
    darkTheme: Boolean,
    harmonize: Boolean
): AirTetherSemanticColors {
    val primary = colorScheme.primary
    fun maybeHarmonize(color: Color, factor: Float = 0.14f): Color =
        if (harmonize) harmonizeColor(color, primary, factor) else color

    return if (darkTheme) {
        AirTetherSemanticColors(
            success = maybeHarmonize(Color(0xFF34D399)),
            onSuccess = Color(0xFF003826),
            successContainer = maybeHarmonize(Color(0xFF0F3D2E), 0.18f),
            onSuccessContainer = Color(0xFFA7F3D0),
            warning = maybeHarmonize(Color(0xFFFBBF24)),
            onWarning = Color(0xFF422C00),
            warningContainer = maybeHarmonize(Color(0xFF463307), 0.18f),
            onWarningContainer = Color(0xFFFEF08A),
            danger = maybeHarmonize(Color(0xFFFB7185)),
            onDanger = Color(0xFF560A1B),
            dangerContainer = maybeHarmonize(Color(0xFF4D1321), 0.18f),
            onDangerContainer = Color(0xFFFFD6DC),
            viewerCanvas = colorScheme.surfaceContainerLowest,
        )
    } else {
        AirTetherSemanticColors(
            success = maybeHarmonize(Color(0xFF047857)),
            onSuccess = Color(0xFFFFFFFF),
            successContainer = maybeHarmonize(Color(0xFFD1FAE5), 0.18f),
            onSuccessContainer = Color(0xFF064E3B),
            warning = maybeHarmonize(Color(0xFFB45309)),
            onWarning = Color(0xFFFFFFFF),
            warningContainer = maybeHarmonize(Color(0xFFFEF3C7), 0.18f),
            onWarningContainer = Color(0xFF78350F),
            danger = maybeHarmonize(Color(0xFFBE123C)),
            onDanger = Color(0xFFFFFFFF),
            dangerContainer = maybeHarmonize(Color(0xFFFFE4E6), 0.18f),
            onDangerContainer = Color(0xFF881337),
            viewerCanvas = colorScheme.surfaceContainerLow,
        )
    }
}

val LocalAirTetherSemanticColors = staticCompositionLocalOf {
    buildSemanticColors(
        colorScheme = AirTetherDarkColorScheme,
        darkTheme = true,
        harmonize = false
    )
}

object AirTetherThemeTokens {
    val semanticColors: AirTetherSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAirTetherSemanticColors.current
}

@Composable
fun AirTetherTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val dynamicScheme = if (dynamicColor) {
        platformDynamicColorScheme(darkTheme = darkTheme)
    } else {
        null
    }

    val colorScheme = dynamicScheme ?: if (darkTheme) {
        AirTetherDarkColorScheme
    } else {
        AirTetherLightColorScheme
    }

    val semanticColors = buildSemanticColors(
        colorScheme = colorScheme,
        darkTheme = darkTheme,
        harmonize = dynamicColor
    )

    SyncPlatformSystemBars(darkTheme = darkTheme)

    CompositionLocalProvider(
        LocalAirTetherSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AirTetherExpressiveShapes,
            content = content
        )
    }
}
