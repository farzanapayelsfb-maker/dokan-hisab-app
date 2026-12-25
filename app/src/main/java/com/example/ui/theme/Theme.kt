package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = LeafSecondary,
    onSecondary = LeafOnSecondary,
    secondaryContainer = LeafSecondaryContainer,
    onSecondaryContainer = LeafOnSecondaryContainer,
    tertiary = DueTertiary,
    onTertiary = DueOnTertiary,
    tertiaryContainer = DueTertiaryContainer,
    onTertiaryContainer = DueOnTertiaryContainer,
    background = SoftWhiteBackground,
    onBackground = InkOnSurface,
    surface = CrispWhiteSurface,
    onSurface = InkOnSurface,
    surfaceVariant = MintSurfaceVariant,
    onSurfaceVariant = MutedInkOnSurfaceVariant,
    surfaceContainerLowest = CrispWhiteSurface,
    surfaceContainerLow = MintSurfaceContainerLow,
    surfaceContainer = SoftWhiteBackground,
    surfaceContainerHigh = MintSurfaceContainerHigh,
    surfaceContainerHighest = MintSurfaceVariant,
    outline = SoftOutline,
    outlineVariant = HairlineOutlineVariant,
    error = DangerError,
    onError = DangerOnError,
    errorContainer = DangerErrorContainer,
    onErrorContainer = DangerOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = DarkEmeraldOnPrimaryContainer,
    secondary = DarkLeafSecondary,
    onSecondary = DarkLeafOnSecondary,
    secondaryContainer = DarkLeafSecondaryContainer,
    onSecondaryContainer = DarkLeafOnSecondaryContainer,
    tertiary = DarkDueTertiary,
    onTertiary = DarkDueOnTertiary,
    tertiaryContainer = DarkDueTertiaryContainer,
    onTertiaryContainer = DarkDueOnTertiaryContainer,
    background = DarkForestBackground,
    onBackground = DarkForestOnSurface,
    surface = DarkForestSurface,
    onSurface = DarkForestOnSurface,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkForestOnSurfaceVariant,
    outline = DarkForestOutline,
    outlineVariant = DarkForestOutlineVariant,
    error = DangerErrorContainer,
    onError = DangerOnErrorContainer,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AmarDokanHisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Intentionally keep the green-and-white brand palette instead of Android dynamic colors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
