package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.LessonLocalizer
import com.example.settings.AppAccentColor
import com.example.settings.AppFontFamily
import com.example.settings.AppLanguage
import com.example.settings.AppSettings
import com.example.settings.AppSettingsManager
import com.example.settings.AppThemeMode
import com.example.settings.UiCornerStyle
import com.example.ui.theme.ActiveThemeTokens
import com.example.ui.theme.buildFinDataTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppSettingsTest {

    @Test
    fun `settings persist across AppSettingsManager instances clamp scales and reset cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager1 = AppSettingsManager(context)
        manager1.resetToDefaults()

        assertEquals(AppSettings(), manager1.settings.value)

        manager1.setLanguage(AppLanguage.EN)
        manager1.setThemeMode(AppThemeMode.LIGHT_DAY)
        manager1.setAccentColor(AppAccentColor.EMERALD)
        manager1.setFontFamily(AppFontFamily.EDITORIAL)
        manager1.setCornerStyle(UiCornerStyle.ROUNDED)
        // Out-of-bounds scale values must clamp cleanly
        manager1.setUiScaleMultiplier(3.5f)
        manager1.setFontScaleMultiplier(0.2f)

        val manager2 = AppSettingsManager(context)
        val reloaded = manager2.settings.value
        assertEquals(AppLanguage.EN, reloaded.language)
        assertEquals(AppThemeMode.LIGHT_DAY, reloaded.themeMode)
        assertEquals(AppAccentColor.EMERALD, reloaded.accentColor)
        assertEquals(AppFontFamily.EDITORIAL, reloaded.fontFamily)
        assertEquals(UiCornerStyle.ROUNDED, reloaded.cornerStyle)
        assertEquals(AppSettingsManager.MAX_UI_SCALE, reloaded.uiScaleMultiplier, 1e-4f)
        assertEquals(AppSettingsManager.MIN_FONT_SCALE, reloaded.fontScaleMultiplier, 1e-4f)

        manager2.resetToDefaults()
        assertEquals(AppSettings(), AppSettingsManager(context).settings.value)
    }

    @Test
    fun `all 4 theme modes x 5 accents resolve distinct palettes and all 4 font families build typography`() {
        val backgroundsByMode = AppThemeMode.entries.map { mode ->
            ActiveThemeTokens.resolveTokens(mode, AppAccentColor.SKY).slate900
        }.toSet()
        assertEquals("Each theme mode must have a distinct background color", 4, backgroundsByMode.size)

        val primariesByAccent = AppAccentColor.entries.map { accent ->
            ActiveThemeTokens.resolveTokens(AppThemeMode.DARK_SLATE, accent).accent400
        }.toSet()
        assertEquals("Each accent color must resolve a distinct primary color", 5, primariesByAccent.size)

        val darkTokens = ActiveThemeTokens.resolveTokens(AppThemeMode.DARK_SLATE, AppAccentColor.SKY)
        val lightTokens = ActiveThemeTokens.resolveTokens(AppThemeMode.LIGHT_DAY, AppAccentColor.SKY)
        assertNotEquals(darkTokens.textPrimary, lightTokens.textPrimary)
        assertNotEquals(darkTokens.slate800, lightTokens.slate800)

        AppFontFamily.entries.forEach { font ->
            val typo = buildFinDataTypography(font)
            assertNotNull("Typography must build cleanly for $font", typo.headlineMedium)
            assertNotNull("Body typography must build cleanly for $font", typo.bodyMedium)
        }
    }

    @Test
    fun `LessonLocalizer provides English titles for all 30 bundled Wave 1 and Wave 2 lessons`() {
        assertEquals(30, LessonLocalizer.titleMapEn.size)
        LessonLocalizer.titleMapEn.forEach { (id, enTitle) ->
            assertTrue("English title for $id must not be blank", enTitle.isNotBlank())
            assertEquals(enTitle, LessonLocalizer.localizedTitle(id, "Українська назва", AppLanguage.EN))
            assertEquals("Українська назва", LessonLocalizer.localizedTitle(id, "Українська назва", AppLanguage.UK))
        }
        assertEquals("Finance UA", LessonLocalizer.localizedModule("Фінанси UA", AppLanguage.EN))
        assertEquals("Фінанси UA", LessonLocalizer.localizedModule("Фінанси UA", AppLanguage.UK))
    }
}
