package com.example.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String) {
    UK("uk"),
    EN("en");

    fun pick(uk: String, en: String): String = if (this == EN) en else uk

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UK
    }
}

enum class AppThemeMode(val id: String) {
    DARK_SLATE("dark_slate"),
    AMOLED_BLACK("amoled_black"),
    MIDNIGHT_INDIGO("midnight_indigo"),
    LIGHT_DAY("light_day");

    val isLight: Boolean get() = this == LIGHT_DAY

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: DARK_SLATE
    }
}

enum class AppAccentColor(val id: String) {
    SKY("sky"),
    EMERALD("emerald"),
    VIOLET("violet"),
    AMBER("amber"),
    ROSE("rose");

    companion object {
        fun fromId(id: String?): AppAccentColor =
            entries.firstOrNull { it.id == id } ?: SKY
    }
}

enum class AppFontFamily(val id: String) {
    MODERN("modern"),       // Manrope + Inter
    ROUNDED("rounded"),     // Nunito
    EDITORIAL("editorial"), // Lora serif
    TECH_MONO("tech_mono"); // JetBrains Mono

    companion object {
        fun fromId(id: String?): AppFontFamily =
            entries.firstOrNull { it.id == id } ?: MODERN
    }
}

enum class UiCornerStyle(val id: String) {
    COMPACT("compact"),
    BALANCED("balanced"),
    ROUNDED("rounded");

    companion object {
        fun fromId(id: String?): UiCornerStyle =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.UK,
    val themeMode: AppThemeMode = AppThemeMode.DARK_SLATE,
    val accentColor: AppAccentColor = AppAccentColor.SKY,
    val fontFamily: AppFontFamily = AppFontFamily.MODERN,
    val cornerStyle: UiCornerStyle = UiCornerStyle.BALANCED,
    val uiScaleMultiplier: Float = 1.0f,
    val fontScaleMultiplier: Float = 1.0f
)

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.UK }
val LocalAppSettingsManager = staticCompositionLocalOf<AppSettingsManager?> { null }

/**
 * Persists and broadcasts all appearance, typography, vector scale, and language preferences.
 */
class AppSettingsManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setLanguage(language: AppLanguage) = update(_settings.value.copy(language = language))

    fun setThemeMode(mode: AppThemeMode) = update(_settings.value.copy(themeMode = mode))

    fun setAccentColor(accent: AppAccentColor) = update(_settings.value.copy(accentColor = accent))

    fun setFontFamily(family: AppFontFamily) = update(_settings.value.copy(fontFamily = family))

    fun setCornerStyle(style: UiCornerStyle) = update(_settings.value.copy(cornerStyle = style))

    fun setUiScaleMultiplier(scale: Float) =
        update(_settings.value.copy(uiScaleMultiplier = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)))

    fun setFontScaleMultiplier(scale: Float) =
        update(_settings.value.copy(fontScaleMultiplier = scale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)))

    fun resetToDefaults() = update(AppSettings())

    private fun load(): AppSettings = AppSettings(
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)),
        themeMode = AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, null)),
        accentColor = AppAccentColor.fromId(prefs.getString(KEY_ACCENT_COLOR, null)),
        fontFamily = AppFontFamily.fromId(prefs.getString(KEY_FONT_FAMILY, null)),
        cornerStyle = UiCornerStyle.fromId(prefs.getString(KEY_CORNER_STYLE, null)),
        uiScaleMultiplier = prefs.getFloat(KEY_UI_SCALE, 1.0f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE),
        fontScaleMultiplier = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    )

    private fun update(updated: AppSettings) {
        _settings.value = updated
        prefs.edit()
            .putString(KEY_LANGUAGE, updated.language.code)
            .putString(KEY_THEME_MODE, updated.themeMode.id)
            .putString(KEY_ACCENT_COLOR, updated.accentColor.id)
            .putString(KEY_FONT_FAMILY, updated.fontFamily.id)
            .putString(KEY_CORNER_STYLE, updated.cornerStyle.id)
            .putFloat(KEY_UI_SCALE, updated.uiScaleMultiplier)
            .putFloat(KEY_FONT_SCALE, updated.fontScaleMultiplier)
            .commit()
    }

    companion object {
        private const val PREFS_NAME = "findata_app_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_FONT_FAMILY = "font_family"
        private const val KEY_CORNER_STYLE = "corner_style"
        private const val KEY_UI_SCALE = "ui_scale_multiplier"
        private const val KEY_FONT_SCALE = "font_scale_multiplier"

        const val MIN_UI_SCALE = 0.85f
        const val MAX_UI_SCALE = 1.25f
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.35f
    }
}
