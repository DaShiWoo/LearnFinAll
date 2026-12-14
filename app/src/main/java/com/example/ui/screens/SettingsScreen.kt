package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AppSoundEffect
import com.example.audio.AudioSettings
import com.example.audio.LocalAudioEngine
import com.example.data.model.StreakState
import com.example.i18n.tr
import com.example.settings.AppAccentColor
import com.example.settings.AppFontFamily
import com.example.settings.AppLanguage
import com.example.settings.AppSettings
import com.example.settings.AppSettingsManager
import com.example.settings.AppThemeMode
import com.example.settings.UiCornerStyle
import com.example.ui.scaling.LocalViewportMetrics
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose400
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    audioSettings: AudioSettings,
    streakState: StreakState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAccentColor: (AppAccentColor) -> Unit,
    onSetFontFamily: (AppFontFamily) -> Unit,
    onSetCornerStyle: (UiCornerStyle) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onToggleUiSfx: (Boolean) -> Unit,
    onToggleLessonCues: (Boolean) -> Unit,
    onToggleVisualMusic: (Boolean) -> Unit,
    onUpdateDailyNewCardLimit: (Int) -> Unit,
    onToggleBacklogMode: (Boolean) -> Unit,
    onRecalibrateScreen: () -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audioEngine = LocalAudioEngine.current
    val viewport = LocalViewportMetrics.current
    val cardShape = MaterialTheme.shapes.medium
    val chipShape = MaterialTheme.shapes.small

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Назад", "Back"),
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = tr("Налаштування", "Settings"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = tr(
                                "Мова, тема, шрифти, масштабування й звук",
                                "Language, theme, fonts, scaling & audio"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Live Preview Card
        item {
            SettingsLivePreviewCard(settings = settings)
        }

        // 1. Language Switcher
        item {
            SettingsSectionCard(
                icon = Icons.Filled.Translate,
                title = tr("Мова інтерфейсу", "App Language"),
                subtitle = tr(
                    "Миттєво перекладає весь додаток, озвучку й ШІ-Ментора",
                    "Instantly translates the entire app, voiceover & AI Mentor"
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageOptionPill(
                        badge = "UA",
                        label = "Українська",
                        selected = settings.language == AppLanguage.UK,
                        onClick = {
                            audioEngine?.playSfx(AppSoundEffect.TAB_SWITCH)
                            onSetLanguage(AppLanguage.UK)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_lang_uk")
                    )
                    LanguageOptionPill(
                        badge = "EN",
                        label = "English",
                        selected = settings.language == AppLanguage.EN,
                        onClick = {
                            audioEngine?.playSfx(AppSoundEffect.TAB_SWITCH)
                            onSetLanguage(AppLanguage.EN)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_lang_en")
                    )
                }
            }
        }

        // 2. Theme & Accent Color
        item {
            SettingsSectionCard(
                icon = Icons.Filled.Palette,
                title = tr("Тема та акцентний колір", "Theme & Accent Color"),
                subtitle = tr(
                    "Оберіть палітру фону та головний акцент інтерфейсу",
                    "Pick your surface palette and primary interface accent"
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemePreviewTile(
                            title = tr("Графіт", "Dark Slate"),
                            bgColor = Color(0xFF0F172A),
                            cardColor = Color(0xFF1E293B),
                            textColor = Color(0xFFF8FAFC),
                            selected = settings.themeMode == AppThemeMode.DARK_SLATE,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetThemeMode(AppThemeMode.DARK_SLATE)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_dark_slate")
                        )
                        ThemePreviewTile(
                            title = tr("AMOLED Чорна", "AMOLED Black"),
                            bgColor = Color(0xFF000000),
                            cardColor = Color(0xFF111824),
                            textColor = Color(0xFFFFFFFF),
                            selected = settings.themeMode == AppThemeMode.AMOLED_BLACK,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetThemeMode(AppThemeMode.AMOLED_BLACK)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_amoled")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemePreviewTile(
                            title = tr("Глибокий індиго", "Midnight Indigo"),
                            bgColor = Color(0xFF0E132B),
                            cardColor = Color(0xFF1E2752),
                            textColor = Color(0xFFF5F7FF),
                            selected = settings.themeMode == AppThemeMode.MIDNIGHT_INDIGO,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetThemeMode(AppThemeMode.MIDNIGHT_INDIGO)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_indigo")
                        )
                        ThemePreviewTile(
                            title = tr("Світлий день", "Light Day"),
                            bgColor = Color(0xFFF1F5F9),
                            cardColor = Color(0xFFFFFFFF),
                            textColor = Color(0xFF0F172A),
                            selected = settings.themeMode == AppThemeMode.LIGHT_DAY,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetThemeMode(AppThemeMode.LIGHT_DAY)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_light")
                        )
                    }

                    HorizontalDivider(color = Slate700.copy(alpha = 0.6f))

                    Text(
                        text = tr("Акцентний колір", "Accent Color"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccentSwatchItem(
                            color = Color(0xFF38BDF8),
                            label = tr("Небо", "Sky"),
                            selected = settings.accentColor == AppAccentColor.SKY,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetAccentColor(AppAccentColor.SKY)
                            },
                            modifier = Modifier.testTag("settings_accent_sky")
                        )
                        AccentSwatchItem(
                            color = Color(0xFF10B981),
                            label = tr("Смарагд", "Emerald"),
                            selected = settings.accentColor == AppAccentColor.EMERALD,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetAccentColor(AppAccentColor.EMERALD)
                            },
                            modifier = Modifier.testTag("settings_accent_emerald")
                        )
                        AccentSwatchItem(
                            color = Color(0xFF8B5CF6),
                            label = tr("Фіолет", "Violet"),
                            selected = settings.accentColor == AppAccentColor.VIOLET,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetAccentColor(AppAccentColor.VIOLET)
                            },
                            modifier = Modifier.testTag("settings_accent_violet")
                        )
                        AccentSwatchItem(
                            color = Color(0xFFF59E0B),
                            label = tr("Бурштин", "Amber"),
                            selected = settings.accentColor == AppAccentColor.AMBER,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetAccentColor(AppAccentColor.AMBER)
                            },
                            modifier = Modifier.testTag("settings_accent_amber")
                        )
                        AccentSwatchItem(
                            color = Color(0xFFF43F5E),
                            label = tr("Рубін", "Rose"),
                            selected = settings.accentColor == AppAccentColor.ROSE,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetAccentColor(AppAccentColor.ROSE)
                            },
                            modifier = Modifier.testTag("settings_accent_rose")
                        )
                    }
                }
            }
        }

        // 3. Typography & Corner Shape
        item {
            SettingsSectionCard(
                icon = Icons.Filled.FontDownload,
                title = tr("Шрифти та форма елементів", "Typography & Shapes"),
                subtitle = tr(
                    "Реальні вбудовані гарнітури та стиль округлення карток",
                    "Bundled Google Fonts & card corner geometry"
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FontFamilyCard(
                            name = tr("Сучасний", "Modern"),
                            subtitle = "Manrope + Inter",
                            previewFamily = ManropeFontFamily,
                            selected = settings.fontFamily == AppFontFamily.MODERN,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetFontFamily(AppFontFamily.MODERN)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_font_modern")
                        )
                        FontFamilyCard(
                            name = tr("М’який", "Rounded"),
                            subtitle = "Nunito",
                            previewFamily = NunitoFontFamily,
                            selected = settings.fontFamily == AppFontFamily.ROUNDED,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetFontFamily(AppFontFamily.ROUNDED)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_font_rounded")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FontFamilyCard(
                            name = tr("Редакційний", "Editorial"),
                            subtitle = "Lora Serif",
                            previewFamily = LoraFontFamily,
                            selected = settings.fontFamily == AppFontFamily.EDITORIAL,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetFontFamily(AppFontFamily.EDITORIAL)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_font_editorial")
                        )
                        FontFamilyCard(
                            name = tr("Термінал", "Tech Mono"),
                            subtitle = "JetBrains Mono",
                            previewFamily = JetBrainsMonoFontFamily,
                            selected = settings.fontFamily == AppFontFamily.TECH_MONO,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetFontFamily(AppFontFamily.TECH_MONO)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_font_mono")
                        )
                    }

                    HorizontalDivider(color = Slate700.copy(alpha = 0.6f))

                    Text(
                        text = tr("Округлення карток", "Corner Radius Style"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CornerStyleChip(
                            label = tr("Строгі", "Compact"),
                            radiusDp = 6,
                            selected = settings.cornerStyle == UiCornerStyle.COMPACT,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetCornerStyle(UiCornerStyle.COMPACT)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_corner_compact")
                        )
                        CornerStyleChip(
                            label = tr("Баланс", "Balanced"),
                            radiusDp = 14,
                            selected = settings.cornerStyle == UiCornerStyle.BALANCED,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetCornerStyle(UiCornerStyle.BALANCED)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_corner_balanced")
                        )
                        CornerStyleChip(
                            label = tr("Плавні", "Rounded"),
                            radiusDp = 22,
                            selected = settings.cornerStyle == UiCornerStyle.ROUNDED,
                            onClick = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onSetCornerStyle(UiCornerStyle.ROUNDED)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_corner_rounded")
                        )
                    }
                }
            }
        }

        // 4. Sizes & Vector Scaling
        item {
            val uiPercent = (settings.uiScaleMultiplier * 100f).roundToInt()
            val fontPercent = (settings.fontScaleMultiplier * 100f).roundToInt()

            SettingsSectionCard(
                icon = Icons.Filled.AspectRatio,
                title = tr("Розміри та векторний масштаб", "Sizes & Vector Scaling"),
                subtitle = tr(
                    "Незалежне налаштування масштабу елементів і розміру тексту",
                    "Independent fine-tuning for UI vector scale and text size"
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // UI Scale Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Масштаб інтерфейсу", "UI Vector Scale"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = chipShape, color = SkyContainer) {
                                    Text(
                                        text = "$uiPercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Sky400,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (uiPercent != 100) {
                                    Surface(
                                        shape = chipShape,
                                        color = Slate850,
                                        border = BorderStroke(1.dp, Slate700),
                                        modifier = Modifier
                                            .clip(chipShape)
                                            .clickable {
                                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                                onSetUiScale(1.0f)
                                            }
                                    ) {
                                        Text(
                                            text = "100%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = settings.uiScaleMultiplier,
                            onValueChange = { raw ->
                                val snapped = (raw * 20f).roundToInt() / 20f
                                onSetUiScale(snapped)
                            },
                            valueRange = AppSettingsManager.MIN_UI_SCALE..AppSettingsManager.MAX_UI_SCALE,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = Sky400,
                                activeTrackColor = Sky400,
                                inactiveTrackColor = Slate700
                            ),
                            modifier = Modifier.testTag("settings_ui_scale_slider")
                        )
                    }

                    // Text Font Scale Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Розмір тексту", "Text Size"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = chipShape, color = SkyContainer) {
                                    Text(
                                        text = "$fontPercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Sky400,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (fontPercent != 100) {
                                    Surface(
                                        shape = chipShape,
                                        color = Slate850,
                                        border = BorderStroke(1.dp, Slate700),
                                        modifier = Modifier
                                            .clip(chipShape)
                                            .clickable {
                                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                                onSetFontScale(1.0f)
                                            }
                                    ) {
                                        Text(
                                            text = "100%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = settings.fontScaleMultiplier,
                            onValueChange = { raw ->
                                val snapped = (raw * 20f).roundToInt() / 20f
                                onSetFontScale(snapped)
                            },
                            valueRange = AppSettingsManager.MIN_FONT_SCALE..AppSettingsManager.MAX_FONT_SCALE,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = Sky400,
                                activeTrackColor = Sky400,
                                inactiveTrackColor = Slate700
                            ),
                            modifier = Modifier.testTag("settings_font_scale_slider")
                        )
                    }

                    // Calibration Info & Recalibrate button
                    Surface(
                        shape = chipShape,
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Векторне калібрування екрану", "Pixel Viewport Calibration"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${viewport.visibleWidthPx}×${viewport.visibleHeightPx} px · ${"%.2f".format(viewport.vectorScaleFactor)}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                    onRecalibrateScreen()
                                },
                                border = BorderStroke(1.dp, Sky400.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settings_recalibrate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tr("Оновити", "Recalibrate"),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Audio & Music
        item {
            SettingsSectionCard(
                icon = Icons.Filled.MusicNote,
                title = tr("Звук і музика", "Audio & Soundscape"),
                subtitle = tr(
                    "Офлайн-синтезатор тактильних звуків, акцентів і lo-fi фону",
                    "Offline procedural synth for UI feedback, lesson cues & lo-fi music"
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        icon = Icons.Filled.TouchApp,
                        title = tr("Звуки інтерфейсу", "UI Sound Effects"),
                        subtitle = tr("Кліки, переходи, нарахування XP", "Taps, tab switches & XP chimes"),
                        checked = audioSettings.uiSfxEnabled,
                        onCheckedChange = onToggleUiSfx,
                        testTag = "settings_audio_ui_sfx"
                    )
                    HorizontalDivider(color = Slate700.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = tr("Сигнали уваги в уроках", "Lesson Attention Cues"),
                        subtitle = tr("Акценти сцен, інсайти й викриття багів", "Scene transitions, insights & bug alerts"),
                        checked = audioSettings.lessonCuesEnabled,
                        onCheckedChange = onToggleLessonCues,
                        testTag = "settings_audio_lesson_cues"
                    )
                    HorizontalDivider(color = Slate700.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        icon = Icons.Filled.MusicNote,
                        title = tr("Фонова lo-fi музика", "Visual Lo-Fi Music"),
                        subtitle = tr("Спокійний кодинг-ритм під візуалізації", "Calm coding pulse during visual explainers"),
                        checked = audioSettings.visualMusicEnabled,
                        onCheckedChange = onToggleVisualMusic,
                        testTag = "settings_audio_visual_music"
                    )
                }
            }
        }

        // 6. Learning Pace
        item {
            val clampedLimit = streakState.dailyNewCardLimit.coerceIn(1, 5)
            SettingsSectionCard(
                icon = Icons.Filled.School,
                title = tr("Темп навчання", "Learning Pace"),
                subtitle = tr(
                    "Контроль навантаження на день та робота із завалом повторень",
                    "Daily new-card cap and overdue review backlog mode"
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Ліміт нових карток на день", "Daily New Card Limit"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(
                                    "Від 1 до 5, щоб уникати перевтоми",
                                    "1 to 5 cards per day to stay sustainable"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                    onUpdateDailyNewCardLimit((clampedLimit - 1).coerceAtLeast(1))
                                },
                                enabled = clampedLimit > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_daily_limit_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = tr("Зменшити", "Decrease"),
                                    tint = if (clampedLimit > 1) Sky400 else TextMuted
                                )
                            }
                            Text(
                                text = "$clampedLimit",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                    onUpdateDailyNewCardLimit((clampedLimit + 1).coerceAtMost(5))
                                },
                                enabled = clampedLimit < 5,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_daily_limit_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = tr("Збільшити", "Increase"),
                                    tint = if (clampedLimit < 5) Sky400 else TextMuted
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Slate700.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Режим розгрібання завалу", "Backlog Catch-Up Mode"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(
                                    "Тимчасово вимикає нові картки, поки є повторення",
                                    "Pauses new cards so you can clear due reviews first"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = streakState.backlogModeEnabled,
                            onCheckedChange = {
                                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                                onToggleBacklogMode(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnSky,
                                checkedTrackColor = Sky400,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = Slate700
                            ),
                            modifier = Modifier.testTag("settings_backlog_switch")
                        )
                    }
                }
            }
        }

        // 7. Reset Defaults & Version Footer
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                        onResetDefaults()
                    },
                    shape = cardShape,
                    border = BorderStroke(1.dp, Rose400.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_reset_defaults")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Скинути вигляд до стандартного", "Reset Appearance to Defaults"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Text(
                    text = "FinData Gym · v4.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SettingsLivePreviewCard(settings: AppSettings) {
    val cardShape = MaterialTheme.shapes.medium
    val chipShape = MaterialTheme.shapes.small
    val uiPct = (settings.uiScaleMultiplier * 100f).roundToInt()
    val textPct = (settings.fontScaleMultiplier * 100f).roundToInt()

    Surface(
        shape = cardShape,
        color = Slate800,
        border = BorderStroke(1.5.dp, Sky400.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = chipShape, color = SkyContainer) {
                    Text(
                        text = tr("ЖИВЕ ПРЕВ’Ю", "LIVE PREVIEW"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky400,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(shape = chipShape, color = EmeraldContainer) {
                    Text(
                        text = "+25 XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = tr(
                    "Прибуток ≠ Гроші на рахунку",
                    "Profit ≠ Cash in the Bank"
                ),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = tr(
                    "Ось так виглядатимуть ваші уроки, шрифти та картки в обраній темі.",
                    "This is how your lessons, fonts, and cards look with your active theme."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = "UI $uiPct% · ${tr("Текст", "Text")} $textPct%",
                style = MaterialTheme.typography.labelSmall,
                color = Sky300
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SkyContainer
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun LanguageOptionPill(
    badge: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        shape = shape,
        color = if (selected) SkyContainer else Slate850,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Sky400 else Slate700),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) Sky400 else Slate700
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) OnSky else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Sky400 else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemePreviewTile(
    title: String,
    bgColor: Color,
    cardColor: Color,
    textColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        shape = shape,
        color = if (selected) SkyContainer else Slate850,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Sky400 else Slate700),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .border(1.dp, Slate700.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(cardColor)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(textColor.copy(alpha = 0.8f))
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Sky400)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Sky400 else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentSwatchItem(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (selected) {
                        Modifier.border(2.5.dp, TextPrimary, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Sky400 else TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun FontFamilyCard(
    name: String,
    subtitle: String,
    previewFamily: FontFamily,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        shape = shape,
        color = if (selected) SkyContainer else Slate850,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Sky400 else Slate700),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aa",
                    fontFamily = previewFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (selected) Sky400 else TextPrimary
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = name,
                fontFamily = previewFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CornerStyleChip(
    label: String,
    radiusDp: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(radiusDp.dp)
    Surface(
        shape = chipShape,
        color = if (selected) SkyContainer else Slate850,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Sky400 else Slate700),
        modifier = modifier
            .clip(chipShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Sky400 else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) Sky400 else TextMuted,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnSky,
                checkedTrackColor = Sky400,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Slate700
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
