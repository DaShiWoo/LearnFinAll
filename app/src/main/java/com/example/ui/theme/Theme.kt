package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.settings.AppAccentColor
import com.example.settings.AppFontFamily
import com.example.settings.AppThemeMode
import com.example.settings.UiCornerStyle

private fun buildShapes(cornerStyle: UiCornerStyle): Shapes = when (cornerStyle) {
    UiCornerStyle.COMPACT -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(18.dp)
    )
    UiCornerStyle.BALANCED -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
    UiCornerStyle.ROUNDED -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp)
    )
}

@Composable
fun FinDataGymTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_SLATE,
    accentColor: AppAccentColor = AppAccentColor.SKY,
    fontFamily: AppFontFamily = AppFontFamily.MODERN,
    cornerStyle: UiCornerStyle = UiCornerStyle.BALANCED,
    content: @Composable () -> Unit
) {
    val tokens = remember(themeMode, accentColor) {
        ActiveThemeTokens.resolveTokens(themeMode, accentColor)
    }
    ActiveThemeTokens.current = tokens

    val colorScheme = remember(tokens, themeMode) {
        if (themeMode.isLight) {
            lightColorScheme(
                primary = tokens.accent400,
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.accentContainer,
                onPrimaryContainer = tokens.accent300,
                secondary = tokens.emerald500,
                onSecondary = tokens.onEmerald,
                secondaryContainer = tokens.emeraldContainer,
                onSecondaryContainer = tokens.emerald400,
                tertiary = tokens.amber400,
                onTertiary = tokens.textPrimary,
                tertiaryContainer = tokens.amberContainer,
                onTertiaryContainer = tokens.amber500,
                error = tokens.rose400,
                onError = tokens.onAccent,
                errorContainer = tokens.roseContainer,
                onErrorContainer = tokens.rose300,
                background = tokens.slate900,
                onBackground = tokens.textPrimary,
                surface = tokens.slate800,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.slate850,
                onSurfaceVariant = tokens.textSecondary,
                surfaceContainerLowest = tokens.slate800,
                surfaceContainerLow = tokens.slate850,
                surfaceContainer = tokens.slate900,
                surfaceContainerHigh = tokens.slate950,
                surfaceContainerHighest = tokens.slate700,
                outline = tokens.slate700,
                outlineVariant = tokens.slate600
            )
        } else {
            darkColorScheme(
                primary = tokens.accent400,
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.accentContainer,
                onPrimaryContainer = tokens.accent300,
                secondary = tokens.emerald500,
                onSecondary = tokens.onEmerald,
                secondaryContainer = tokens.emeraldContainer,
                onSecondaryContainer = tokens.emerald400,
                tertiary = tokens.amber400,
                onTertiary = tokens.slate950,
                tertiaryContainer = tokens.amberContainer,
                onTertiaryContainer = tokens.amber400,
                error = tokens.rose400,
                onError = tokens.slate950,
                errorContainer = tokens.roseContainer,
                onErrorContainer = tokens.rose400,
                background = tokens.slate900,
                onBackground = tokens.textPrimary,
                surface = tokens.slate800,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.slate850,
                onSurfaceVariant = tokens.textSecondary,
                surfaceContainerLowest = tokens.slate950,
                surfaceContainerLow = tokens.slate850,
                surfaceContainer = tokens.slate800,
                surfaceContainerHigh = tokens.slate750,
                surfaceContainerHighest = tokens.slate700,
                outline = tokens.slate700,
                outlineVariant = tokens.slate600
            )
        }
    }

    val typography = remember(fontFamily) { buildFinDataTypography(fontFamily) }
    val shapes = remember(cornerStyle) { buildShapes(cornerStyle) }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content
    )
}
