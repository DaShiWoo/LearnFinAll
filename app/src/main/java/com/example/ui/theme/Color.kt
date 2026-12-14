package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.settings.AppAccentColor
import com.example.settings.AppThemeMode

data class ThemeColorTokens(
    val slate950: Color,
    val slate900: Color,
    val slate850: Color,
    val slate800: Color,
    val slate750: Color,
    val slate700: Color,
    val slate600: Color,
    val slate500: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent400: Color,
    val accent300: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val emerald500: Color,
    val emerald400: Color,
    val emeraldContainer: Color,
    val onEmerald: Color,
    val amber400: Color,
    val amber500: Color,
    val amberContainer: Color,
    val rose400: Color,
    val rose300: Color,
    val roseContainer: Color
)

object ActiveThemeTokens {
    var current by mutableStateOf(resolveTokens(AppThemeMode.DARK_SLATE, AppAccentColor.SKY))
        internal set

    fun resolveTokens(mode: AppThemeMode, accent: AppAccentColor): ThemeColorTokens {
        val isLight = mode.isLight
        val (a400, a300, aContainer, onAccent) = when (accent) {
            AppAccentColor.SKY -> AccentQuad(
                c400 = if (isLight) Color(0xFF0284C7) else Color(0xFF38BDF8),
                c300 = if (isLight) Color(0xFF0369A1) else Color(0xFF7DD3FC),
                container = if (isLight) Color(0xFFE0F2FE) else Color(0xFF0D2D45),
                onAccent = if (isLight) Color(0xFFFFFFFF) else Color(0xFF052033)
            )
            AppAccentColor.EMERALD -> AccentQuad(
                c400 = if (isLight) Color(0xFF059669) else Color(0xFF34D399),
                c300 = if (isLight) Color(0xFF047857) else Color(0xFF6EE7B7),
                container = if (isLight) Color(0xFFD1FAE5) else Color(0xFF0A2E25),
                onAccent = if (isLight) Color(0xFFFFFFFF) else Color(0xFF032219)
            )
            AppAccentColor.VIOLET -> AccentQuad(
                c400 = if (isLight) Color(0xFF7C3AED) else Color(0xFFA78BFA),
                c300 = if (isLight) Color(0xFF6D28D9) else Color(0xFFC4B5FD),
                container = if (isLight) Color(0xFFEDE9FE) else Color(0xFF231845),
                onAccent = if (isLight) Color(0xFFFFFFFF) else Color(0xFF1A0E38)
            )
            AppAccentColor.AMBER -> AccentQuad(
                c400 = if (isLight) Color(0xFFD97706) else Color(0xFFFBBF24),
                c300 = if (isLight) Color(0xFFB45309) else Color(0xFFFDE68A),
                container = if (isLight) Color(0xFFFEF3C7) else Color(0xFF33230C),
                onAccent = if (isLight) Color(0xFFFFFFFF) else Color(0xFF291704)
            )
            AppAccentColor.ROSE -> AccentQuad(
                c400 = if (isLight) Color(0xFFE11D48) else Color(0xFFFB7185),
                c300 = if (isLight) Color(0xFFBE123C) else Color(0xFFFDA4AF),
                container = if (isLight) Color(0xFFFFE4E6) else Color(0xFF3D1020),
                onAccent = if (isLight) Color(0xFFFFFFFF) else Color(0xFF2B0612)
            )
        }

        return when (mode) {
            AppThemeMode.DARK_SLATE -> ThemeColorTokens(
                slate950 = Color(0xFF0B1220),
                slate900 = Color(0xFF0F172A),
                slate850 = Color(0xFF162032),
                slate800 = Color(0xFF1E293B),
                slate750 = Color(0xFF263449),
                slate700 = Color(0xFF334155),
                slate600 = Color(0xFF475569),
                slate500 = Color(0xFF64748B),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                accent400 = a400,
                accent300 = a300,
                accentContainer = aContainer,
                onAccent = onAccent,
                emerald500 = Color(0xFF10B981),
                emerald400 = Color(0xFF34D399),
                emeraldContainer = Color(0xFF0A2E25),
                onEmerald = Color(0xFF032219),
                amber400 = Color(0xFFFBBF24),
                amber500 = Color(0xFFF59E0B),
                amberContainer = Color(0xFF2B2112),
                rose400 = Color(0xFFFB7185),
                rose300 = Color(0xFFFDA4AF),
                roseContainer = Color(0xFF4C1124)
            )

            AppThemeMode.AMOLED_BLACK -> ThemeColorTokens(
                slate950 = Color(0xFF000000),
                slate900 = Color(0xFF05070B),
                slate850 = Color(0xFF0B0F17),
                slate800 = Color(0xFF111824),
                slate750 = Color(0xFF1A2232),
                slate700 = Color(0xFF273245),
                slate600 = Color(0xFF3C4A63),
                slate500 = Color(0xFF5A6B85),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFD4DEE9),
                textMuted = Color(0xFF8F9FB5),
                accent400 = a400,
                accent300 = a300,
                accentContainer = aContainer,
                onAccent = onAccent,
                emerald500 = Color(0xFF10B981),
                emerald400 = Color(0xFF34D399),
                emeraldContainer = Color(0xFF07231C),
                onEmerald = Color(0xFF021A13),
                amber400 = Color(0xFFFBBF24),
                amber500 = Color(0xFFF59E0B),
                amberContainer = Color(0xFF241A0A),
                rose400 = Color(0xFFFB7185),
                rose300 = Color(0xFFFDA4AF),
                roseContainer = Color(0xFF3F0D1D)
            )

            AppThemeMode.MIDNIGHT_INDIGO -> ThemeColorTokens(
                slate950 = Color(0xFF070A1A),
                slate900 = Color(0xFF0E132B),
                slate850 = Color(0xFF151C3D),
                slate800 = Color(0xFF1E2752),
                slate750 = Color(0xFF283366),
                slate700 = Color(0xFF394680),
                slate600 = Color(0xFF505E99),
                slate500 = Color(0xFF707DB5),
                textPrimary = Color(0xFFF5F7FF),
                textSecondary = Color(0xFFCDD5F3),
                textMuted = Color(0xFF939FCA),
                accent400 = a400,
                accent300 = a300,
                accentContainer = aContainer,
                onAccent = onAccent,
                emerald500 = Color(0xFF10B981),
                emerald400 = Color(0xFF34D399),
                emeraldContainer = Color(0xFF0C2E2B),
                onEmerald = Color(0xFF032219),
                amber400 = Color(0xFFFBBF24),
                amber500 = Color(0xFFF59E0B),
                amberContainer = Color(0xFF2E2212),
                rose400 = Color(0xFFFB7185),
                rose300 = Color(0xFFFDA4AF),
                roseContainer = Color(0xFF4F132C)
            )

            AppThemeMode.LIGHT_DAY -> ThemeColorTokens(
                slate950 = Color(0xFFE2E8F0),
                slate900 = Color(0xFFF1F5F9),
                slate850 = Color(0xFFF8FAFC),
                slate800 = Color(0xFFFFFFFF),
                slate750 = Color(0xFFF1F5F9),
                slate700 = Color(0xFFCBD5E1),
                slate600 = Color(0xFF94A3B8),
                slate500 = Color(0xFF64748B),
                textPrimary = Color(0xFF0F172A),
                textSecondary = Color(0xFF334155),
                textMuted = Color(0xFF64748B),
                accent400 = a400,
                accent300 = a300,
                accentContainer = aContainer,
                onAccent = onAccent,
                emerald500 = Color(0xFF059669),
                emerald400 = Color(0xFF047857),
                emeraldContainer = Color(0xFFD1FAE5),
                onEmerald = Color(0xFFFFFFFF),
                amber400 = Color(0xFFD97706),
                amber500 = Color(0xFFB45309),
                amberContainer = Color(0xFFFEF3C7),
                rose400 = Color(0xFFE11D48),
                rose300 = Color(0xFFBE123C),
                roseContainer = Color(0xFFFFE4E6)
            )
        }
    }

    private data class AccentQuad(
        val c400: Color,
        val c300: Color,
        val container: Color,
        val onAccent: Color
    )
}

// Reactive theme tokens so every screen updates instantaneously when Theme or Accent changes!
val Slate950: Color get() = ActiveThemeTokens.current.slate950
val Slate900: Color get() = ActiveThemeTokens.current.slate900
val Slate850: Color get() = ActiveThemeTokens.current.slate850
val Slate800: Color get() = ActiveThemeTokens.current.slate800
val Slate750: Color get() = ActiveThemeTokens.current.slate750
val Slate700: Color get() = ActiveThemeTokens.current.slate700
val Slate600: Color get() = ActiveThemeTokens.current.slate600
val Slate500: Color get() = ActiveThemeTokens.current.slate500

val TextPrimary: Color get() = ActiveThemeTokens.current.textPrimary
val TextSecondary: Color get() = ActiveThemeTokens.current.textSecondary
val TextMuted: Color get() = ActiveThemeTokens.current.textMuted

val Sky400: Color get() = ActiveThemeTokens.current.accent400
val Sky300: Color get() = ActiveThemeTokens.current.accent300
val SkyContainer: Color get() = ActiveThemeTokens.current.accentContainer
val OnSky: Color get() = ActiveThemeTokens.current.onAccent

val Emerald500: Color get() = ActiveThemeTokens.current.emerald500
val Emerald400: Color get() = ActiveThemeTokens.current.emerald400
val EmeraldContainer: Color get() = ActiveThemeTokens.current.emeraldContainer
val OnEmerald: Color get() = ActiveThemeTokens.current.onEmerald

val Amber400: Color get() = ActiveThemeTokens.current.amber400
val Amber500: Color get() = ActiveThemeTokens.current.amber500
val AmberContainer: Color get() = ActiveThemeTokens.current.amberContainer

val Rose400: Color get() = ActiveThemeTokens.current.rose400
val Rose300: Color get() = ActiveThemeTokens.current.rose300
val RoseContainer: Color get() = ActiveThemeTokens.current.roseContainer
