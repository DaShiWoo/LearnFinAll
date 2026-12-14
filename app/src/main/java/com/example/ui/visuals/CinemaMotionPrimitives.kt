package com.example.ui.visuals

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin

internal val CinemaStageBg = Color(0xFF060B16)
internal val CinemaCardBg = Color(0xFF0C1424)
internal val CinemaGridDot = Color(0xFF23324D)

internal data class CinemaPalette(
    val container: Color,
    val accent: Color,
    val glow: Color,
    val onContainerText: Color,
    val border: Color
)

internal fun resolveCinemaPalette(tone: String?): CinemaPalette = when (tone?.lowercase()) {
    "emerald", "ok", "good" -> CinemaPalette(
        container = EmeraldContainer,
        accent = Emerald400,
        glow = Emerald400.copy(alpha = 0.28f),
        onContainerText = Emerald400,
        border = Emerald400.copy(alpha = 0.72f)
    )
    "amber", "warn" -> CinemaPalette(
        container = AmberContainer,
        accent = Amber400,
        glow = Amber400.copy(alpha = 0.26f),
        onContainerText = Amber400,
        border = Amber400.copy(alpha = 0.72f)
    )
    "rose", "blocked", "alert", "error" -> CinemaPalette(
        container = RoseContainer,
        accent = Rose400,
        glow = Rose400.copy(alpha = 0.28f),
        // WCAG 2.1 AA compliant: Rose300 (#FDA4AF) on RoseContainer (#881337) = 5.06:1
        onContainerText = Rose300,
        border = Rose400.copy(alpha = 0.78f)
    )
    "muted", "neutral" -> CinemaPalette(
        container = Slate850,
        accent = Slate500,
        glow = Slate500.copy(alpha = 0.16f),
        onContainerText = TextSecondary,
        border = Slate500.copy(alpha = 0.55f)
    )
    else -> CinemaPalette(
        container = SkyContainer,
        accent = Sky400,
        glow = Sky400.copy(alpha = 0.26f),
        onContainerText = Sky300,
        border = Sky400.copy(alpha = 0.72f)
    )
}

/**
 * Remotion-style normalized local phase helper: maps global scene progress [t] in [0..1]
 * onto a sub-window [start..end] clamped to [0..1].
 */
internal fun scenePhase(t: Float, start: Float, end: Float): Float {
    if (end <= start) return if (t >= end) 1f else 0f
    return ((t - start) / (end - start)).coerceIn(0f, 1f)
}

internal fun easeOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return 1f - (1f - c).pow(3)
}

internal fun easeInOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
}

/**
 * Spring-like overshoot easing (Remotion / Manim pop-in feel) without unstable physics loops.
 */
internal fun easeOutBack(x: Float, overshoot: Float = 1.35f): Float {
    val c = x.coerceIn(0f, 1f)
    val c3 = overshoot + 1f
    return (1f + c3 * (c - 1f).pow(3) + overshoot * (c - 1f).pow(2)).coerceAtLeast(0f)
}

internal fun staggerPhase(
    t: Float,
    index: Int,
    start: Float = 0.04f,
    stepDelay: Float = 0.08f,
    duration: Float = 0.24f
): Float = easeOutCubic(scenePhase(t, start + index * stepDelay, start + index * stepDelay + duration))

/**
 * Formats a display string like "28 000 грн", "+1 200 000 грн", "30,0%", "−50 000 грн"
 * with a live rolling odometer count-up synced to [progress] in [0..1].
 */
private val PRIMARY_NUMBER_REGEX = Regex("""([+−\-]?)(\d+(?:[\s\u00A0]\d+)*)(?:([,.])(\d+))?""")

internal fun animateOdometerText(raw: String, progress: Float): String {
    val p = easeOutCubic(progress)
    if (p >= 0.995f || raw.isBlank()) return raw
    val match = PRIMARY_NUMBER_REGEX.find(raw) ?: return raw

    val sign = match.groupValues[1]
    val intRaw = match.groupValues[2]
    val sep = match.groupValues[3]
    val fracRaw = match.groupValues[4]

    val hasSpaces = intRaw.contains(' ') || intRaw.contains('\u00A0')
    val cleanInt = intRaw.replace(" ", "").replace("\u00A0", "")
    val baseNumber = if (fracRaw.isNotEmpty()) {
        "$cleanInt.$fracRaw".toDoubleOrNull()
    } else {
        cleanInt.toDoubleOrNull()
    } ?: return raw

    // Avoid rolling tiny indices/years like "2026" or "1" when inside labels without units
    if (baseNumber == 0.0) return raw

    val current = baseNumber * p
    val formatted = if (fracRaw.isNotEmpty()) {
        val decimals = fracRaw.length.coerceAtMost(2)
        val scale = 10.0.pow(decimals)
        val scaled = (current * scale).roundToLong()
        val whole = scaled / scale.toLong()
        val frac = (scaled % scale.toLong()).toString().padStart(decimals, '0')
        val wholeStr = formatWithSpaces(whole, hasSpaces)
        "$sign$wholeStr$sep$frac"
    } else {
        val whole = current.roundToLong()
        "$sign${formatWithSpaces(whole, hasSpaces)}"
    }

    return raw.replaceRange(match.range, formatted)
}

private fun formatWithSpaces(value: Long, useSpaces: Boolean): String {
    val raw = value.toString()
    if (!useSpaces || raw.length <= 3) return raw
    val sb = StringBuilder()
    var count = 0
    for (i in raw.lastIndex downTo 0) {
        if (count > 0 && count % 3 == 0) sb.append(' ')
        sb.append(raw[i])
        count++
    }
    return sb.reverse().toString()
}

/**
 * Draws the obsidian Remotion/3Blue1Brown cinema backdrop with subtle dot-matrix grid,
 * top ambient tone glow, and subtle corner viewfinder ticks.
 */
internal fun DrawScope.drawCinemaStageBackdrop(accentColor: Color, pulse: Float) {
    drawRoundRect(
        color = CinemaStageBg,
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
    )

    // Ambient radial studio spotlight drifting subtly with scene progress
    val spotCenterX = size.width * (0.28f + 0.44f * pulse)
    val spotCenterY = size.height * 0.22f
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(spotCenterX, spotCenterY),
            radius = size.maxDimension * 0.72f
        )
    )

    // Crisp engineering dot-grid
    val spacing = 20.dp.toPx()
    val dotR = 1.dp.toPx()
    var y = spacing / 2f
    while (y < size.height) {
        var x = spacing / 2f
        while (x < size.width) {
            drawCircle(
                color = CinemaGridDot.copy(alpha = 0.55f),
                radius = dotR,
                center = Offset(x, y)
            )
            x += spacing
        }
        y += spacing
    }

    // Subtle cinema viewfinder corner brackets
    val pad = 8.dp.toPx()
    val arm = 10.dp.toPx()
    val tickColor = Slate700.copy(alpha = 0.85f)
    val tickStroke = 1.5.dp.toPx()
    // Top-left
    drawLine(tickColor, Offset(pad, pad), Offset(pad + arm, pad), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(pad, pad), Offset(pad, pad + arm), tickStroke, StrokeCap.Round)
    // Top-right
    drawLine(tickColor, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), tickStroke, StrokeCap.Round)
    // Bottom-left
    drawLine(tickColor, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), tickStroke, StrokeCap.Round)
    // Bottom-right
    drawLine(tickColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - arm, size.height - pad), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - arm), tickStroke, StrokeCap.Round)
}

internal fun DrawScope.drawGlowOrb(
    center: Offset,
    radiusPx: Float,
    color: Color,
    coreColor: Color = Color.White,
    alpha: Float = 1f
) {
    if (alpha <= 0.01f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.48f * alpha), Color.Transparent),
            center = center,
            radius = radiusPx * 2.8f
        ),
        radius = radiusPx * 2.8f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radiusPx,
        center = center
    )
    drawCircle(
        color = coreColor.copy(alpha = 0.9f * alpha),
        radius = radiusPx * 0.45f,
        center = center
    )
}

internal fun DrawScope.drawLaserDivider(
    start: Offset,
    end: Offset,
    progress: Float,
    color: Color
) {
    val p = easeInOutCubic(progress)
    if (p <= 0.01f) return
    val tip = Offset(
        x = start.x + (end.x - start.x) * p,
        y = start.y + (end.y - start.y) * p
    )
    drawLine(
        color = color.copy(alpha = 0.25f),
        start = start,
        end = tip,
        strokeWidth = 7.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = start,
        end = tip,
        strokeWidth = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
        cap = StrokeCap.Round
    )
    if (p < 0.98f) {
        drawGlowOrb(center = tip, radiusPx = 4.dp.toPx(), color = color)
    }
}

internal fun DrawScope.drawArrowHead(
    tip: Offset,
    from: Offset,
    color: Color,
    sizePx: Float = 8.dp.toPx(),
    strokePx: Float = 2.dp.toPx()
) {
    val angle = atan2((tip.y - from.y).toDouble(), (tip.x - from.x).toDouble())
    val wing = PI / 5.2
    val p1 = Offset(
        x = tip.x - (sizePx * cos(angle - wing)).toFloat(),
        y = tip.y - (sizePx * sin(angle - wing)).toFloat()
    )
    val p2 = Offset(
        x = tip.x - (sizePx * cos(angle + wing)).toFloat(),
        y = tip.y - (sizePx * sin(angle + wing)).toFloat()
    )
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(tip.x, tip.y)
        lineTo(p2.x, p2.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
}
