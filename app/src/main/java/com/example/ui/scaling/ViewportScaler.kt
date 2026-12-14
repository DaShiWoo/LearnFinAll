package com.example.ui.scaling

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Exact pixel snapshot of the currently visible application viewport (excluding system bars & cutout).
 */
data class RawViewportSnapshot(
    val windowWidthPx: Int,
    val windowHeightPx: Int,
    val visibleWidthPx: Int,
    val visibleHeightPx: Int,
    val insetLeftPx: Int,
    val insetTopPx: Int,
    val insetRightPx: Int,
    val insetBottomPx: Int,
    val nativeDensity: Float,
    val isLandscape: Boolean
)

/**
 * Persisted vector calibration for a single screen orientation (portrait OR landscape).
 */
data class OrientationViewportProfile(
    val visibleWidthPx: Int,
    val visibleHeightPx: Int,
    val vectorScaleFactor: Float,
    val calibratedDensity: Float,
    val measuredDirectly: Boolean
)

/**
 * One-time calibrated scaling profile stored on first launch for both vertical and horizontal modes.
 */
data class CalibratedViewportProfile(
    val screenFingerprint: String,
    val nativeDensity: Float,
    val portrait: OrientationViewportProfile,
    val landscape: OrientationViewportProfile,
    val calibratedAtMs: Long
)

/**
 * Active vector scaling metrics exposed to the entire Compose hierarchy.
 */
data class ActiveViewportMetrics(
    val isLandscape: Boolean,
    val visibleWidthPx: Int,
    val visibleHeightPx: Int,
    val vectorScaleFactor: Float,
    val calibratedDensity: Float,
    val effectiveWidthDp: Float,
    val effectiveHeightDp: Float,
    val isCalibrated: Boolean
)

/**
 * Deterministic layout & vector-scale budget for fullscreen mode so 100% of visible elements
 * (stage, controls, subtitles, stepper) fit strictly inside the screen without overflow.
 */
data class FullscreenViewportPlan(
    val useSplitLandscapeLayout: Boolean,
    val extraVectorScale: Float,
    val isCompactVertical: Boolean
)

val LocalViewportMetrics = staticCompositionLocalOf {
    ActiveViewportMetrics(
        isLandscape = false,
        visibleWidthPx = 1080,
        visibleHeightPx = 2200,
        vectorScaleFactor = 1f,
        calibratedDensity = 2.75f,
        effectiveWidthDp = 412f,
        effectiveHeightDp = 820f,
        isCalibrated = false
    )
}

interface ViewportProfileStorage {
    fun read(): CalibratedViewportProfile?
    fun write(profile: CalibratedViewportProfile)
    fun clear()
}

interface ViewportPixelMeasurer {
    fun measure(context: Context): RawViewportSnapshot
}

/**
 * Pure deterministic calculator that turns exact visible pixel dimensions into
 * crisp vector scale factors for both portrait (vertical) and landscape (horizontal) layouts.
 */
object ViewportScaleCalculator {
    // Reference usable viewport in logical dp (excluding status/navigation bars)
    const val REF_PORTRAIT_WIDTH_DP = 412f
    const val REF_PORTRAIT_HEIGHT_DP = 820f

    const val REF_LANDSCAPE_WIDTH_DP = 820f
    const val REF_LANDSCAPE_HEIGHT_DP = 392f

    // Safe ergonomic bounds so tiny screens fit cleanly and tablets keep NavigationRail canonical layout
    const val MIN_PORTRAIT_SCALE = 0.82f
    const val MAX_PORTRAIT_SCALE = 1.12f

    const val MIN_LANDSCAPE_SCALE = 0.80f
    const val MAX_LANDSCAPE_SCALE = 1.12f

    // Minimum logical budgets needed for all fullscreen controls + comfortable stage
    private const val FULLSCREEN_PORTRAIT_MIN_WIDTH_DP = 356f
    private const val FULLSCREEN_PORTRAIT_MIN_HEIGHT_DP = 600f
    private const val FULLSCREEN_LANDSCAPE_MIN_WIDTH_DP = 620f
    private const val FULLSCREEN_LANDSCAPE_MIN_HEIGHT_DP = 340f

    /**
     * Given the exact visible fullscreen container dimensions in dp (after safe insets),
     * determines whether to use the 2-column horizontal cinema split and computes any extra
     * vector scale factor needed so ZERO elements overflow off-screen.
     */
    fun calculateFullscreenFit(
        availableWidthDp: Float,
        availableHeightDp: Float
    ): FullscreenViewportPlan {
        val safeW = availableWidthDp.coerceAtLeast(160f)
        val safeH = availableHeightDp.coerceAtLeast(160f)
        val useSplitLandscape = safeW > safeH && safeW >= 480f

        val extraScale = if (useSplitLandscape) {
            val wRatio = safeW / FULLSCREEN_LANDSCAPE_MIN_WIDTH_DP
            val hRatio = safeH / FULLSCREEN_LANDSCAPE_MIN_HEIGHT_DP
            min(1f, min(wRatio, hRatio)).coerceIn(0.72f, 1f)
        } else {
            val wRatio = safeW / FULLSCREEN_PORTRAIT_MIN_WIDTH_DP
            val hRatio = safeH / FULLSCREEN_PORTRAIT_MIN_HEIGHT_DP
            min(1f, min(wRatio, hRatio)).coerceIn(0.74f, 1f)
        }

        val effectiveH = safeH / extraScale
        return FullscreenViewportPlan(
            useSplitLandscapeLayout = useSplitLandscape,
            extraVectorScale = extraScale,
            isCompactVertical = if (useSplitLandscape) effectiveH < 370f else effectiveH < 660f
        )
    }

    fun buildScreenFingerprint(
        windowWidthPx: Int,
        windowHeightPx: Int,
        nativeDensity: Float
    ): String {
        val longSide = max(windowWidthPx, windowHeightPx)
        val shortSide = min(windowWidthPx, windowHeightPx)
        val densityKey = (nativeDensity * 100f).roundToInt()
        return "${longSide}x${shortSide}@$densityKey"
    }

    fun calculateOrientationProfile(
        visibleWidthPx: Int,
        visibleHeightPx: Int,
        nativeDensity: Float,
        isLandscape: Boolean,
        measuredDirectly: Boolean
    ): OrientationViewportProfile {
        val safeDensity = nativeDensity.coerceAtLeast(0.75f)
        val safeWidthPx = visibleWidthPx.coerceAtLeast(1)
        val safeHeightPx = visibleHeightPx.coerceAtLeast(1)

        val rawWidthDp = safeWidthPx / safeDensity
        val rawHeightDp = safeHeightPx / safeDensity

        val refWidthDp = if (isLandscape) REF_LANDSCAPE_WIDTH_DP else REF_PORTRAIT_WIDTH_DP
        val refHeightDp = if (isLandscape) REF_LANDSCAPE_HEIGHT_DP else REF_PORTRAIT_HEIGHT_DP

        val widthScale = rawWidthDp / refWidthDp
        val heightScale = rawHeightDp / refHeightDp

        // Fit proportionally inside BOTH visible width and visible height so nothing clips or overflows
        val rawVectorScale = min(widthScale, heightScale)
        val minBound = if (isLandscape) MIN_LANDSCAPE_SCALE else MIN_PORTRAIT_SCALE
        val maxBound = if (isLandscape) MAX_LANDSCAPE_SCALE else MAX_PORTRAIT_SCALE
        val clampedScale = rawVectorScale.coerceIn(minBound, maxBound)

        return OrientationViewportProfile(
            visibleWidthPx = safeWidthPx,
            visibleHeightPx = safeHeightPx,
            vectorScaleFactor = clampedScale,
            calibratedDensity = safeDensity * clampedScale,
            measuredDirectly = measuredDirectly
        )
    }

    /**
     * Builds the initial calibration for BOTH vertical (portrait) and horizontal (landscape)
     * orientations from the exact pixel viewport measured on first app startup.
     */
    fun buildInitialProfile(
        snapshot: RawViewportSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): CalibratedViewportProfile {
        val fingerprint = buildScreenFingerprint(
            windowWidthPx = snapshot.windowWidthPx,
            windowHeightPx = snapshot.windowHeightPx,
            nativeDensity = snapshot.nativeDensity
        )

        val shortWindowPx = min(snapshot.windowWidthPx, snapshot.windowHeightPx).coerceAtLeast(1)
        val longWindowPx = max(snapshot.windowWidthPx, snapshot.windowHeightPx).coerceAtLeast(1)

        val currentProfile = calculateOrientationProfile(
            visibleWidthPx = snapshot.visibleWidthPx,
            visibleHeightPx = snapshot.visibleHeightPx,
            nativeDensity = snapshot.nativeDensity,
            isLandscape = snapshot.isLandscape,
            measuredDirectly = true
        )

        // Pre-calibrate the opposite orientation using exact transposed hardware pixels & insets
        val statusBarEstimatePx = max(snapshot.insetTopPx, (24f * snapshot.nativeDensity).roundToInt())
        val navBarEstimatePx = max(
            max(snapshot.insetBottomPx, snapshot.insetRightPx),
            snapshot.insetLeftPx
        )

        return if (!snapshot.isLandscape) {
            // Started in portrait: portrait is exact live pixels, landscape is pre-calibrated from transposed pixels
            val estimatedLandscapeVisibleW = (longWindowPx - navBarEstimatePx).coerceAtLeast(1)
            val estimatedLandscapeVisibleH = (shortWindowPx - statusBarEstimatePx).coerceAtLeast(1)
            val landscapeProfile = calculateOrientationProfile(
                visibleWidthPx = estimatedLandscapeVisibleW,
                visibleHeightPx = estimatedLandscapeVisibleH,
                nativeDensity = snapshot.nativeDensity,
                isLandscape = true,
                measuredDirectly = false
            )
            CalibratedViewportProfile(
                screenFingerprint = fingerprint,
                nativeDensity = snapshot.nativeDensity,
                portrait = currentProfile,
                landscape = landscapeProfile,
                calibratedAtMs = nowMs
            )
        } else {
            // Started in landscape: landscape is exact live pixels, portrait is pre-calibrated from transposed pixels
            val estimatedPortraitVisibleW = shortWindowPx.coerceAtLeast(1)
            val estimatedPortraitVisibleH = (longWindowPx - statusBarEstimatePx - navBarEstimatePx).coerceAtLeast(1)
            val portraitProfile = calculateOrientationProfile(
                visibleWidthPx = estimatedPortraitVisibleW,
                visibleHeightPx = estimatedPortraitVisibleH,
                nativeDensity = snapshot.nativeDensity,
                isLandscape = false,
                measuredDirectly = false
            )
            CalibratedViewportProfile(
                screenFingerprint = fingerprint,
                nativeDensity = snapshot.nativeDensity,
                portrait = portraitProfile,
                landscape = currentProfile,
                calibratedAtMs = nowMs
            )
        }
    }
}

/**
 * Reads exact pixel window bounds and system bar / display cutout insets from Android WindowMetrics.
 */
object AndroidViewportPixelMeasurer : ViewportPixelMeasurer {
    override fun measure(context: Context): RawViewportSnapshot {
        val dm = context.resources.displayMetrics
        val nativeDensity = dm.density.coerceAtLeast(0.75f)
        val activity = context.findActivity()
        val wm = (activity?.windowManager
            ?: context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val metrics = wm.currentWindowMetrics
            val bounds = metrics.bounds
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            val windowW = bounds.width().coerceAtLeast(1)
            val windowH = bounds.height().coerceAtLeast(1)
            val visibleW = (windowW - insets.left - insets.right).coerceAtLeast(1)
            val visibleH = (windowH - insets.top - insets.bottom).coerceAtLeast(1)

            return RawViewportSnapshot(
                windowWidthPx = windowW,
                windowHeightPx = windowH,
                visibleWidthPx = visibleW,
                visibleHeightPx = visibleH,
                insetLeftPx = insets.left,
                insetTopPx = insets.top,
                insetRightPx = insets.right,
                insetBottomPx = insets.bottom,
                nativeDensity = nativeDensity,
                isLandscape = windowW > windowH
            )
        }

        val windowW = dm.widthPixels.coerceAtLeast(1)
        val windowH = dm.heightPixels.coerceAtLeast(1)
        val statusBarPx = readSystemDimenPx(context, "status_bar_height")
        val navBarPx = readSystemDimenPx(context, "navigation_bar_height")
        val isLandscape = windowW > windowH

        val insetTop = statusBarPx
        val insetBottom = if (isLandscape) 0 else navBarPx
        val insetRight = if (isLandscape) navBarPx else 0

        return RawViewportSnapshot(
            windowWidthPx = windowW,
            windowHeightPx = windowH,
            visibleWidthPx = (windowW - insetRight).coerceAtLeast(1),
            visibleHeightPx = (windowH - insetTop - insetBottom).coerceAtLeast(1),
            insetLeftPx = 0,
            insetTopPx = insetTop,
            insetRightPx = insetRight,
            insetBottomPx = insetBottom,
            nativeDensity = nativeDensity,
            isLandscape = isLandscape
        )
    }

    private fun readSystemDimenPx(context: Context, name: String): Int {
        val resId = context.resources.getIdentifier(name, "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

/**
 * Synchronous SharedPreferences persistence so the first-launch calibration survives app restarts
 * and never has to be recomputed on subsequent launches.
 */
class SharedPrefsViewportProfileStorage(context: Context) : ViewportProfileStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): CalibratedViewportProfile? {
        val fingerprint = prefs.getString(KEY_FINGERPRINT, null)?.takeIf { it.isNotBlank() } ?: return null
        val nativeDensity = prefs.getFloat(KEY_NATIVE_DENSITY, 0f)
        if (nativeDensity <= 0f) return null

        val pWidth = prefs.getInt(KEY_PORTRAIT_W, 0)
        val pHeight = prefs.getInt(KEY_PORTRAIT_H, 0)
        val pScale = prefs.getFloat(KEY_PORTRAIT_SCALE, 0f)
        val pDensity = prefs.getFloat(KEY_PORTRAIT_DENSITY, 0f)
        val pDirect = prefs.getBoolean(KEY_PORTRAIT_DIRECT, false)

        val lWidth = prefs.getInt(KEY_LANDSCAPE_W, 0)
        val lHeight = prefs.getInt(KEY_LANDSCAPE_H, 0)
        val lScale = prefs.getFloat(KEY_LANDSCAPE_SCALE, 0f)
        val lDensity = prefs.getFloat(KEY_LANDSCAPE_DENSITY, 0f)
        val lDirect = prefs.getBoolean(KEY_LANDSCAPE_DIRECT, false)

        if (pWidth <= 0 || pHeight <= 0 || pScale <= 0f || lWidth <= 0 || lHeight <= 0 || lScale <= 0f) {
            return null
        }

        return CalibratedViewportProfile(
            screenFingerprint = fingerprint,
            nativeDensity = nativeDensity,
            portrait = OrientationViewportProfile(
                visibleWidthPx = pWidth,
                visibleHeightPx = pHeight,
                vectorScaleFactor = pScale,
                calibratedDensity = pDensity,
                measuredDirectly = pDirect
            ),
            landscape = OrientationViewportProfile(
                visibleWidthPx = lWidth,
                visibleHeightPx = lHeight,
                vectorScaleFactor = lScale,
                calibratedDensity = lDensity,
                measuredDirectly = lDirect
            ),
            calibratedAtMs = prefs.getLong(KEY_CALIBRATED_AT, 0L)
        )
    }

    override fun write(profile: CalibratedViewportProfile) {
        prefs.edit()
            .putString(KEY_FINGERPRINT, profile.screenFingerprint)
            .putFloat(KEY_NATIVE_DENSITY, profile.nativeDensity)
            .putInt(KEY_PORTRAIT_W, profile.portrait.visibleWidthPx)
            .putInt(KEY_PORTRAIT_H, profile.portrait.visibleHeightPx)
            .putFloat(KEY_PORTRAIT_SCALE, profile.portrait.vectorScaleFactor)
            .putFloat(KEY_PORTRAIT_DENSITY, profile.portrait.calibratedDensity)
            .putBoolean(KEY_PORTRAIT_DIRECT, profile.portrait.measuredDirectly)
            .putInt(KEY_LANDSCAPE_W, profile.landscape.visibleWidthPx)
            .putInt(KEY_LANDSCAPE_H, profile.landscape.visibleHeightPx)
            .putFloat(KEY_LANDSCAPE_SCALE, profile.landscape.vectorScaleFactor)
            .putFloat(KEY_LANDSCAPE_DENSITY, profile.landscape.calibratedDensity)
            .putBoolean(KEY_LANDSCAPE_DIRECT, profile.landscape.measuredDirectly)
            .putLong(KEY_CALIBRATED_AT, profile.calibratedAtMs)
            .commit()
    }

    override fun clear() {
        prefs.edit().clear().commit()
    }

    companion object {
        private const val PREFS_NAME = "findata_viewport_scale_profile"
        private const val KEY_FINGERPRINT = "screen_fingerprint"
        private const val KEY_NATIVE_DENSITY = "native_density"
        private const val KEY_CALIBRATED_AT = "calibrated_at_ms"

        private const val KEY_PORTRAIT_W = "portrait_visible_w_px"
        private const val KEY_PORTRAIT_H = "portrait_visible_h_px"
        private const val KEY_PORTRAIT_SCALE = "portrait_scale"
        private const val KEY_PORTRAIT_DENSITY = "portrait_density"
        private const val KEY_PORTRAIT_DIRECT = "portrait_measured_directly"

        private const val KEY_LANDSCAPE_W = "landscape_visible_w_px"
        private const val KEY_LANDSCAPE_H = "landscape_visible_h_px"
        private const val KEY_LANDSCAPE_SCALE = "landscape_scale"
        private const val KEY_LANDSCAPE_DENSITY = "landscape_density"
        private const val KEY_LANDSCAPE_DIRECT = "landscape_measured_directly"
    }
}

/**
 * Coordinates one-time pixel-exact viewport calibration on first launch for both portrait & landscape.
 *
 * Behavior:
 * - First launch: measures exact pixel visible screen bounds and persists BOTH portrait and landscape
 *   vector scaling profiles immediately.
 * - First visit to the opposite orientation (if pre-calibrated from transposed pixels): captures exact
 *   live orientation insets once and locks it permanently.
 * - All subsequent launches & rotations on the same display: loads the persisted profile directly
 *   with zero recalculation.
 */
class ViewportCalibrationManager(
    private val storage: ViewportProfileStorage,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    fun resolveProfile(snapshot: RawViewportSnapshot): CalibratedViewportProfile {
        val currentFingerprint = ViewportScaleCalculator.buildScreenFingerprint(
            windowWidthPx = snapshot.windowWidthPx,
            windowHeightPx = snapshot.windowHeightPx,
            nativeDensity = snapshot.nativeDensity
        )

        val cached = storage.read()
        if (cached == null || cached.screenFingerprint != currentFingerprint) {
            val initial = ViewportScaleCalculator.buildInitialProfile(snapshot, nowProvider())
            storage.write(initial)
            return initial
        }

        // If user rotates into the opposite orientation for the very first time, lock its exact live insets once
        if (snapshot.isLandscape && !cached.landscape.measuredDirectly) {
            val exactLandscape = ViewportScaleCalculator.calculateOrientationProfile(
                visibleWidthPx = snapshot.visibleWidthPx,
                visibleHeightPx = snapshot.visibleHeightPx,
                nativeDensity = snapshot.nativeDensity,
                isLandscape = true,
                measuredDirectly = true
            )
            val refined = cached.copy(landscape = exactLandscape)
            storage.write(refined)
            return refined
        }

        if (!snapshot.isLandscape && !cached.portrait.measuredDirectly) {
            val exactPortrait = ViewportScaleCalculator.calculateOrientationProfile(
                visibleWidthPx = snapshot.visibleWidthPx,
                visibleHeightPx = snapshot.visibleHeightPx,
                nativeDensity = snapshot.nativeDensity,
                isLandscape = false,
                measuredDirectly = true
            )
            val refined = cached.copy(portrait = exactPortrait)
            storage.write(refined)
            return refined
        }

        // Already calibrated for both orientations -> return persisted profile without recalculation
        return cached
    }

    fun toActiveMetrics(
        profile: CalibratedViewportProfile,
        isLandscape: Boolean
    ): ActiveViewportMetrics {
        val active = if (isLandscape) profile.landscape else profile.portrait
        return ActiveViewportMetrics(
            isLandscape = isLandscape,
            visibleWidthPx = active.visibleWidthPx,
            visibleHeightPx = active.visibleHeightPx,
            vectorScaleFactor = active.vectorScaleFactor,
            calibratedDensity = active.calibratedDensity,
            effectiveWidthDp = active.visibleWidthPx / active.calibratedDensity,
            effectiveHeightDp = active.visibleHeightPx / active.calibratedDensity,
            isCalibrated = true
        )
    }
}

/**
 * Root Compose wrapper that applies the one-time pixel-calibrated vector density
 * across every UI element (typography, shapes, icons, spacing, and Canvas graphics)
 * for both vertical (portrait) and horizontal (landscape) orientations.
 */
@Composable
fun VectorScaledViewport(
    uiScaleMultiplier: Float = 1.0f,
    fontScaleMultiplier: Float = 1.0f,
    recalibrationNonce: Int = 0,
    measurer: ViewportPixelMeasurer = AndroidViewportPixelMeasurer,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentDensity = LocalDensity.current

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    val calibrationManager = remember(context) {
        ViewportCalibrationManager(SharedPrefsViewportProfileStorage(context))
    }

    val activeMetrics = remember(
        calibrationManager,
        isLandscape,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        configuration.densityDpi,
        recalibrationNonce
    ) {
        val snapshot = measurer.measure(context)
        val profile = calibrationManager.resolveProfile(snapshot)
        calibrationManager.toActiveMetrics(profile, isLandscape = isLandscape)
    }

    val safeUiScale = uiScaleMultiplier.coerceIn(0.85f, 1.25f)
    val safeFontScale = fontScaleMultiplier.coerceIn(0.85f, 1.35f)
    val vectorDensity = remember(
        activeMetrics.calibratedDensity,
        currentDensity.fontScale,
        safeUiScale,
        safeFontScale
    ) {
        Density(
            density = activeMetrics.calibratedDensity * safeUiScale,
            fontScale = currentDensity.fontScale * safeFontScale
        )
    }

    CompositionLocalProvider(
        LocalDensity provides vectorDensity,
        LocalViewportMetrics provides activeMetrics
    ) {
        content()
    }
}
