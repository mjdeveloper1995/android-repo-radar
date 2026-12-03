package dev.mayurjain.reporadar.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Colours Material 3 has no slot for. */
@Immutable
data class RadarColors(
    val star: Color,
    val fresh: Color,
    val warning: Color,
)

private val LightRadar = RadarColors(star = Color(0xFFD97706), fresh = Color(0xFF15803D), warning = Color(0xFFB45309))
private val DarkRadar = RadarColors(star = Color(0xFFFBBF24), fresh = Color(0xFF4ADE80), warning = Color(0xFFFBBF24))

val LocalRadarColors = staticCompositionLocalOf { LightRadar }

private val LightScheme = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Pink,
    onSecondary = Color.White,
    // Selected chips, segmented buttons and the nav indicator use this: keep it in the violet family.
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF3B0F8C),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECE8F6),
    onSurfaceVariant = Color(0xFF5B5670),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1EDFA),
    surfaceContainerHigh = Color(0xFFEBE6F7),
    outline = Color(0xFFCAC4DA),
    outlineVariant = Color(0xFFE3DEEF),
)

private val DarkScheme = darkColorScheme(
    primary = VioletLight,
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE4FF),
    secondary = PinkLight,
    onSecondary = Color(0xFF500724),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE4FF),
    background = Ink,
    onBackground = Color(0xFFEDEAF7),
    surface = Ink,
    onSurface = Color(0xFFEDEAF7),
    surfaceVariant = InkCard,
    onSurfaceVariant = Color(0xFFB8B2CC),
    surfaceContainerLowest = InkSoft,
    surfaceContainerLow = InkSoft,
    surfaceContainer = InkSoft,
    surfaceContainerHigh = InkCard,
    outline = Color(0xFF5B5670),
    outlineVariant = Color(0xFF3A3550),
)

private val RadarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun RepoRadarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRadarColors provides if (darkTheme) DarkRadar else LightRadar) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = RadarTypography,
            shapes = RadarShapes,
            content = content,
        )
    }
}

object RadarTheme {
    val colors: RadarColors
        @Composable get() = LocalRadarColors.current
}
