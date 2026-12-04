package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowDarkColorScheme = darkColorScheme(
    primary = AtomicViolet,
    onPrimary = ObsidianVoid,
    primaryContainer = AtomicContainer,
    onPrimaryContainer = OnAtomicContainer,
    secondary = CrimsonAccent,
    onSecondary = ObsidianVoid,
    secondaryContainer = CrimsonContainer,
    onSecondaryContainer = OnCrimsonContainer,
    tertiary = GoldCoin,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = MoonlightSilver,
    surface = MidnightSurface,
    onSurface = MoonlightSilver,
    surfaceVariant = ElevatedShadowSurface,
    onSurfaceVariant = AshMuted,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = ElevatedShadowSurface,
    surfaceContainerHigh = CardHighlightSurface,
    outline = DeepPlumBorder,
    outlineVariant = DeepPlumBorder
)

private val ShadowLightColorScheme = lightColorScheme(
    primary = DeepVioletPrimary,
    onPrimary = ParchmentSurface,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = InkDark,
    secondary = LightCrimson,
    onSecondary = ParchmentSurface,
    secondaryContainer = LightCrimsonContainer,
    onSecondaryContainer = InkDark,
    tertiary = GoldCoin,
    onTertiary = InkDark,
    background = ParchmentLight,
    onBackground = InkDark,
    surface = ParchmentSurface,
    onSurface = InkDark,
    surfaceVariant = ParchmentCard,
    onSurfaceVariant = InkMuted,
    outline = DeepPlumBorder.copy(alpha = 0.25f)
)

val ShadowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SchattenkodexTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ShadowDarkColorScheme else ShadowLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content
    )
}
