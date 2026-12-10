package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FinDataDarkColorScheme = darkColorScheme(
    primary = Sky400,
    onPrimary = OnSky,
    primaryContainer = SkyContainer,
    onPrimaryContainer = Sky300,
    secondary = Emerald500,
    onSecondary = OnEmerald,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = Emerald400,
    tertiary = Amber400,
    onTertiary = Slate950,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Amber400,
    error = Rose400,
    onError = Slate950,
    errorContainer = RoseContainer,
    onErrorContainer = Rose400,
    background = Slate900,
    onBackground = TextPrimary,
    surface = Slate800,
    onSurface = TextPrimary,
    surfaceVariant = Slate850,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate850,
    surfaceContainer = Slate800,
    surfaceContainerHigh = Slate750,
    surfaceContainerHighest = Slate700,
    outline = Slate700,
    outlineVariant = Slate600
)

private val FinDataShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FinDataGymTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FinDataDarkColorScheme,
        typography = Typography,
        shapes = FinDataShapes,
        content = content
    )
}
