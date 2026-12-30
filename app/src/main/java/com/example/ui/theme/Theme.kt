package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArkDeckOledScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = OledBlack,
    primaryContainer = OledSurfaceHighest,
    onPrimaryContainer = PureWhite,
    secondary = SoftWhite,
    onSecondary = OledBlack,
    secondaryContainer = OledSurfaceHigh,
    onSecondaryContainer = SoftWhite,
    tertiary = TitaniumSilver,
    onTertiary = OledBlack,
    tertiaryContainer = DestructiveContainer,
    onTertiaryContainer = DestructiveMuted,
    background = OledBlack,
    onBackground = SoftWhite,
    surface = OledBlack,
    onSurface = SoftWhite,
    surfaceVariant = OledSurface,
    onSurfaceVariant = TitaniumSilver,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledSurfaceLow,
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledSurfaceHigh,
    surfaceContainerHighest = OledSurfaceHighest,
    outline = HairlineStrong,
    outlineVariant = HairlineDark,
    error = DestructiveMuted,
    onError = OledBlack
)

val ArkDeckShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArkDeckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArkDeckOledScheme,
        typography = ArkDeckTypography,
        shapes = ArkDeckShapes,
        content = content
    )
}
