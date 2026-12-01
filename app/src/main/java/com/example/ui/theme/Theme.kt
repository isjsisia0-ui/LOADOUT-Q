package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBorderSubtle = androidx.compose.ui.graphics.Color(0xFF1F2A3C)

private val TacticalDarkColorScheme = darkColorScheme(
    primary = TacticalCyan,
    onPrimary = OnAccentDark,
    primaryContainer = TacticalCyanDim,
    onPrimaryContainer = TacticalCyan,
    secondary = TacticalAmber,
    onSecondary = OnAccentDark,
    secondaryContainer = TacticalAmberDim,
    onSecondaryContainer = TacticalAmber,
    tertiary = SignalEmerald,
    onTertiary = OnAccentDark,
    tertiaryContainer = SignalEmeraldDim,
    onTertiaryContainer = SignalEmerald,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceLow,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceBorder,
    outline = SurfaceBorder,
    outlineVariant = ColorBorderSubtle,
    error = AlertCoral,
    onError = OnAccentDark,
    errorContainer = AlertCoralDim,
    onErrorContainer = AlertCoral
)

val LoadoutIQShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LoadoutIQTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = LoadoutIQTypography,
        shapes = LoadoutIQShapes,
        content = content
    )
}
