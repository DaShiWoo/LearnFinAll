package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.scaling.CalibratedViewportProfile
import com.example.ui.scaling.RawViewportSnapshot
import com.example.ui.scaling.SharedPrefsViewportProfileStorage
import com.example.ui.scaling.ViewportCalibrationManager
import com.example.ui.scaling.ViewportProfileStorage
import com.example.ui.scaling.ViewportScaleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewportScalerTest {

    private class CountingStorage : ViewportProfileStorage {
        var stored: CalibratedViewportProfile? = null
        var writeCount: Int = 0

        override fun read(): CalibratedViewportProfile? = stored

        override fun write(profile: CalibratedViewportProfile) {
            stored = profile
            writeCount++
        }

        override fun clear() {
            stored = null
        }
    }

    @Test
    fun firstLaunchCalibratesBothOrientationsOnceAndReusesCache() {
        val storage = CountingStorage()
        val manager = ViewportCalibrationManager(storage, nowProvider = { 1000L })

        val portraitSnapshot = RawViewportSnapshot(
            windowWidthPx = 1080,
            windowHeightPx = 2400,
            visibleWidthPx = 1080,
            visibleHeightPx = 2180,
            insetLeftPx = 0,
            insetTopPx = 90,
            insetRightPx = 0,
            insetBottomPx = 130,
            nativeDensity = 2.75f,
            isLandscape = false
        )

        // 1. First startup computes BOTH vertical (portrait) and horizontal (landscape) profiles
        val initial = manager.resolveProfile(portraitSnapshot)
        assertEquals(1, storage.writeCount)
        assertTrue(initial.portrait.measuredDirectly)
        assertFalse(initial.landscape.measuredDirectly)
        assertEquals(1080, initial.portrait.visibleWidthPx)
        assertEquals(2180, initial.portrait.visibleHeightPx)
        assertTrue(initial.landscape.visibleWidthPx > initial.landscape.visibleHeightPx)

        // 2. Second launch on the same screen does NOT recalculate or rewrite
        val secondLaunch = manager.resolveProfile(portraitSnapshot)
        assertEquals(1, storage.writeCount)
        assertEquals(initial, secondLaunch)

        // 3. First rotation into landscape locks exact live landscape pixels once
        val landscapeSnapshot = RawViewportSnapshot(
            windowWidthPx = 2400,
            windowHeightPx = 1080,
            visibleWidthPx = 2270,
            visibleHeightPx = 990,
            insetLeftPx = 0,
            insetTopPx = 90,
            insetRightPx = 130,
            insetBottomPx = 0,
            nativeDensity = 2.75f,
            isLandscape = true
        )
        val afterFirstRotation = manager.resolveProfile(landscapeSnapshot)
        assertEquals(2, storage.writeCount)
        assertTrue(afterFirstRotation.portrait.measuredDirectly)
        assertTrue(afterFirstRotation.landscape.measuredDirectly)
        assertEquals(2270, afterFirstRotation.landscape.visibleWidthPx)
        assertEquals(990, afterFirstRotation.landscape.visibleHeightPx)

        // 4. Subsequent rotations & restarts never recalculate again
        manager.resolveProfile(portraitSnapshot)
        manager.resolveProfile(landscapeSnapshot)
        manager.resolveProfile(portraitSnapshot)
        assertEquals(2, storage.writeCount)
    }

    @Test
    fun compactPhoneAndTabletVectorScaleRespectBoundsAndProportions() {
        // Compact 720x1520 phone (density 2.0 -> 360dp x 690dp visible)
        val compactPortrait = ViewportScaleCalculator.calculateOrientationProfile(
            visibleWidthPx = 720,
            visibleHeightPx = 1380,
            nativeDensity = 2.0f,
            isLandscape = false,
            measuredDirectly = true
        )
        assertTrue(compactPortrait.vectorScaleFactor < 0.90f)
        assertTrue(compactPortrait.vectorScaleFactor >= ViewportScaleCalculator.MIN_PORTRAIT_SCALE)
        assertEquals(
            2.0f * compactPortrait.vectorScaleFactor,
            compactPortrait.calibratedDensity,
            0.0001f
        )

        // Compact phone rotated to landscape (1380x640 visible -> 690dp x 320dp)
        val compactLandscape = ViewportScaleCalculator.calculateOrientationProfile(
            visibleWidthPx = 1380,
            visibleHeightPx = 640,
            nativeDensity = 2.0f,
            isLandscape = true,
            measuredDirectly = true
        )
        assertTrue(compactLandscape.vectorScaleFactor in ViewportScaleCalculator.MIN_LANDSCAPE_SCALE..0.85f)

        // 10" Tablet (1600x2440 visible, density 2.0 -> 800dp x 1220dp)
        // Must clamp scale so effective width remains >= 700dp for NavigationRail
        val tabletPortrait = ViewportScaleCalculator.calculateOrientationProfile(
            visibleWidthPx = 1600,
            visibleHeightPx = 2440,
            nativeDensity = 2.0f,
            isLandscape = false,
            measuredDirectly = true
        )
        assertEquals(ViewportScaleCalculator.MAX_PORTRAIT_SCALE, tabletPortrait.vectorScaleFactor, 0.0001f)
        val effectiveTabletWidthDp = tabletPortrait.visibleWidthPx / tabletPortrait.calibratedDensity
        assertTrue("Tablet must retain >= 700dp effective width", effectiveTabletWidthDp >= 700f)
    }

    @Test
    fun sharedPrefsStoragePersistsBothOrientationsAcrossColdRestart() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = SharedPrefsViewportProfileStorage(context)
        storage.clear()

        val manager1 = ViewportCalibrationManager(storage, nowProvider = { 42_000L })
        val snapshot = RawViewportSnapshot(
            windowWidthPx = 1080,
            windowHeightPx = 2340,
            visibleWidthPx = 1080,
            visibleHeightPx = 2140,
            insetLeftPx = 0,
            insetTopPx = 80,
            insetRightPx = 0,
            insetBottomPx = 120,
            nativeDensity = 3.0f,
            isLandscape = false
        )
        val saved = manager1.resolveProfile(snapshot)

        // Cold restart: fresh storage instance reads persisted calibration from disk
        val restored = SharedPrefsViewportProfileStorage(context).read()
        assertNotNull(restored)
        assertEquals(saved.screenFingerprint, restored!!.screenFingerprint)
        assertEquals(saved.portrait.visibleWidthPx, restored.portrait.visibleWidthPx)
        assertEquals(saved.portrait.visibleHeightPx, restored.portrait.visibleHeightPx)
        assertEquals(saved.portrait.vectorScaleFactor, restored.portrait.vectorScaleFactor, 0.0001f)
        assertEquals(saved.landscape.visibleWidthPx, restored.landscape.visibleWidthPx)
        assertEquals(saved.landscape.visibleHeightPx, restored.landscape.visibleHeightPx)
        assertEquals(saved.landscape.vectorScaleFactor, restored.landscape.vectorScaleFactor, 0.0001f)

        val portraitMetrics = manager1.toActiveMetrics(restored, isLandscape = false)
        val landscapeMetrics = manager1.toActiveMetrics(restored, isLandscape = true)
        assertFalse(portraitMetrics.isLandscape)
        assertTrue(landscapeMetrics.isLandscape)
        assertTrue(landscapeMetrics.effectiveWidthDp > portraitMetrics.effectiveWidthDp)
    }

    @Test
    fun fullscreenFitPlanAdaptsBothPortraitAndLandscapeWithoutOverflow() {
        // Short portrait phone (340dp x 520dp) -> portrait mode with proportional extra vector shrink
        val tightPortrait = ViewportScaleCalculator.calculateFullscreenFit(340f, 520f)
        assertFalse(tightPortrait.useSplitLandscapeLayout)
        assertTrue(tightPortrait.extraVectorScale < 1f)
        assertTrue(tightPortrait.extraVectorScale >= 0.74f)

        // Standard portrait phone (412dp x 820dp) -> portrait mode at 1.0x
        val normalPortrait = ViewportScaleCalculator.calculateFullscreenFit(412f, 820f)
        assertFalse(normalPortrait.useSplitLandscapeLayout)
        assertEquals(1f, normalPortrait.extraVectorScale, 0.0001f)

        // Landscape phone (780dp x 330dp) -> 2-column cinema split with fit guard
        val landscapePhone = ViewportScaleCalculator.calculateFullscreenFit(780f, 330f)
        assertTrue(landscapePhone.useSplitLandscapeLayout)
        assertTrue(landscapePhone.extraVectorScale in 0.72f..1f)

        // Sandboxed HTML artifacts always receive the responsive SVG flex-fit guard
        val sanitized = com.example.ui.visuals.ArtifactHtmlSanitizer.buildSandboxedDocument(
            "<html><head><style>.stage-box{flex:1;}</style></head><body><div class='wrap'><div class='stage-box'><svg></svg></div></div></body></html>"
        )
        assertNotNull(sanitized)
        assertTrue(sanitized!!.contains("id=\"fin-viewport-fit\""))
        assertTrue(sanitized.contains("min-height: 0 !important"))
    }
}
