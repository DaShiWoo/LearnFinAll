package com.example.ui.visuals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualBarItem
import com.example.data.model.VisualBucketItem
import com.example.data.model.VisualGridRow
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Rose400
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Cinema Stage 3: GRID X-RAY (LEFT JOIN Fan-Out, Power Query Expand, SQL NULL Trap, DAX Total, DIVIDE).
 * - Phase 1 (0.00..0.34): Column headers + rows fly in sequentially with spring slide.
 * - Phase 2 (0.28..0.76): A live neon X-Ray scanner beam sweeps vertically down the table;
 *   when rose/duplicate/error rows exist, a glowing Bezier fork connector draws on the left gutter
 *   linking the cloned/flagged rows while a crimson pulse highlights the exact bug!
 *   When emerald fixed rows exist, an emerald verification beam sweeps & locks them in cleanly.
 * - Phase 3 (0.76..1.00): Settled spotlight on flagged/verified rows.
 */
@Composable
internal fun GridXrayCinemaStage(
    columns: List<String>,
    rows: List<VisualGridRow>,
    t: Float,
    modifier: Modifier = Modifier
) {
    val visibleRows = rows.take(5)
    val roseIndices = visibleRows.mapIndexedNotNull { i, r ->
        if (r.tone.equals("rose", ignoreCase = true)) i else null
    }
    val hasFanOutOrAlert = roseIndices.isNotEmpty()
    val scanP = easeInOutCubic(scenePhase(t, 0.24f, 0.78f))
    val forkP = easeOutCubic(scenePhase(t, 0.34f, 0.68f))
    val scanColor = if (hasFanOutOrAlert) Rose400 else Emerald400

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (columns.isNotEmpty()) {
            val headerIn = easeOutCubic(scenePhase(t, 0.0f, 0.16f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = headerIn }
                    .background(Slate850, RoundedCornerShape(9.dp))
                    .padding(start = if (hasFanOutOrAlert) 24.dp else 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                columns.forEach { col ->
                    Text(
                        text = col,
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(66.dp))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val rowCount = visibleRows.size.coerceAtLeast(1)
                    // 1. Live horizontal X-Ray laser bar sweeping top-to-bottom across the table
                    if (scanP in 0.02f..0.98f) {
                        val scanY = size.height * scanP
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    scanColor.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                startY = (scanY - 22.dp.toPx()).coerceAtLeast(0f),
                                endY = (scanY + 22.dp.toPx()).coerceAtMost(size.height)
                            )
                        )
                        drawLine(
                            color = scanColor.copy(alpha = 0.85f),
                            start = Offset(0f, scanY),
                            end = Offset(size.width, scanY),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }

                    // 2. Left-gutter glowing Bezier fork / alert bracket linking flagged rose rows
                    if (hasFanOutOrAlert && forkP > 0.02f) {
                        val gutterX = 8.dp.toPx()
                        val rowH = size.height / rowCount
                        val firstY = rowH * (roseIndices.first() + 0.5f)
                        val anchor = Offset(gutterX, firstY)

                        drawGlowOrb(center = anchor, radiusPx = 3.5.dp.toPx(), color = Rose400, alpha = forkP)

                        roseIndices.forEach { rIdx ->
                            val targetY = rowH * (rIdx + 0.5f)
                            val target = Offset(19.dp.toPx(), targetY)
                            val endX = anchor.x + (target.x - anchor.x) * forkP
                            val endY = anchor.y + (target.y - anchor.y) * forkP

                            val curve = Path().apply {
                                moveTo(anchor.x, anchor.y)
                                cubicTo(
                                    anchor.x, (anchor.y + endY) / 2f,
                                    anchor.x + 8.dp.toPx(), endY,
                                    endX, endY
                                )
                            }
                            drawPath(
                                path = curve,
                                color = Rose400.copy(alpha = 0.85f * forkP),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                            if (forkP > 0.7f) {
                                drawCircle(
                                    color = Rose400,
                                    radius = 2.4.dp.toPx(),
                                    center = Offset(endX, endY)
                                )
                            }
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (hasFanOutOrAlert) 22.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                visibleRows.forEachIndexed { idx, row ->
                    val entrance = staggerPhase(t, index = idx, start = 0.04f, stepDelay = 0.08f, duration = 0.24f)
                    val palette = resolveCinemaPalette(row.tone)
                    val isFlagged = row.tone.equals("rose", ignoreCase = true)
                    val isVerified = row.tone.equals("emerald", ignoreCase = true)
                    val rowCenterNorm = (idx + 0.5f) / visibleRows.size.coerceAtLeast(1)
                    val isBeamHit = scanP >= rowCenterNorm - 0.06f

                    // Subtle micro-shake on rose error rows right as the X-ray beam hits them
                    val shakeX = if (isFlagged && scanP in (rowCenterNorm - 0.06f)..(rowCenterNorm + 0.14f)) {
                        val local = (scanP - (rowCenterNorm - 0.06f)) / 0.20f
                        sin(local * 4f * PI.toFloat()) * 4.5f
                    } else {
                        0f
                    }

                    val highlightBoost = if (isBeamHit && (isFlagged || isVerified)) 1f else 0.35f

                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (isBeamHit) palette.container.copy(alpha = 0.78f) else CinemaCardBg,
                        border = BorderStroke(
                            width = if (isBeamHit && (isFlagged || isVerified)) 1.4.dp else 1.dp,
                            color = palette.border.copy(alpha = 0.35f + 0.65f * highlightBoost)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = entrance
                                translationX = (1f - entrance) * 24f + shakeX
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.cells.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = if (isFlagged || isVerified) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp)
                                )
                            }
                            if (!row.tag.isNullOrBlank()) {
                                val tagScale = if (isBeamHit) {
                                    easeOutBack(scenePhase(t, 0.28f + idx * 0.09f, 0.50f + idx * 0.09f))
                                } else {
                                    0.85f
                                }
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = palette.container,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = tagScale.coerceIn(0.8f, 1.08f)
                                        scaleY = tagScale.coerceIn(0.8f, 1.08f)
                                    }
                                ) {
                                    Text(
                                        text = row.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onContainerText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cinema Stage 4: BAR DELTA (Margin vs Markup, FIFO vs Weighted Avg, Price-Volume-Mix, =AVERAGE() Trap).
 * - Bars grow with spring overshoot (`easeOutBack`), leaving a glowing leading-edge beacon.
 * - Every displayed number rolls up live like a mechanical odometer (`0 → 28 000 грн`, `0 → 14,0%`)!
 * - When comparing 2+ bars, a dashed vertical reference line drops from the shortest/baseline bar
 *   so the user *visually sees* the exact illusion/delta gap, while the delta pill pops in with a bounce!
 */
@Composable
internal fun BarDeltaCinemaStage(
    bars: List<VisualBarItem>,
    t: Float,
    modifier: Modifier = Modifier
) {
    val visibleBars = bars.take(3)
    val growP = scenePhase(t, 0.10f, 0.62f)
    val deltaPopP = easeOutBack(scenePhase(t, 0.52f, 0.78f))

    // Reference comparison ratio from the lowest non-zero bar (visually exposes the surplus/illusion delta)
    val refRatio = visibleBars
        .map { b -> (b.value / (if (b.maxValue > 0f) b.maxValue else 1f)).coerceIn(0.05f, 1f) }
        .minOrNull()
        ?.takeIf { visibleBars.size >= 2 }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        visibleBars.forEachIndexed { idx, bar ->
            val entrance = staggerPhase(t, index = idx, start = 0.0f, stepDelay = 0.07f, duration = 0.20f)
            val palette = resolveCinemaPalette(bar.tone)
            val safeMax = if (bar.maxValue > 0f) bar.maxValue else 1f
            val targetRatio = (bar.value / safeMax).coerceIn(0.06f, 1f)
            val barPhase = scenePhase(t, 0.12f + idx * 0.08f, 0.58f + idx * 0.08f)
            val animatedRatio = (targetRatio * easeOutBack(barPhase, overshoot = 0.85f)).coerceIn(0f, 1f)
            val odometerDisplay = animateOdometerText(bar.display, barPhase)

            Surface(
                shape = RoundedCornerShape(13.dp),
                color = CinemaCardBg.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = entrance
                        translationY = (1f - entrance) * 16f
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = odometerDisplay,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onContainerText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .drawBehind {
                                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    // Recessed chart track + subtle 25/50/75% grid ticks
                                    drawRoundRect(
                                        color = Slate800,
                                        size = size,
                                        cornerRadius = corner
                                    )
                                    for (tick in 1..3) {
                                        val tx = size.width * (tick / 4f)
                                        drawLine(
                                            color = Slate700.copy(alpha = 0.55f),
                                            start = Offset(tx, 2.dp.toPx()),
                                            end = Offset(tx, size.height - 2.dp.toPx()),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }

                                    // Animated Neon Gradient Bar
                                    val barW = (size.width * animatedRatio).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                palette.accent.copy(alpha = 0.55f),
                                                palette.accent
                                            ),
                                            startX = 0f,
                                            endX = barW
                                        ),
                                        size = Size(width = barW, height = size.height),
                                        cornerRadius = corner
                                    )

                                    // Leading-edge bright highlight strip
                                    if (barW > 10.dp.toPx()) {
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.48f),
                                            topLeft = Offset(barW - 4.dp.toPx(), 3.dp.toPx()),
                                            size = Size(2.5.dp.toPx(), size.height - 6.dp.toPx()),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                    }

                                    // Dashed comparison reference hairline when this bar exceeds baseline
                                    if (refRatio != null && targetRatio > refRatio + 0.06f && growP > 0.65f) {
                                        val refX = size.width * refRatio
                                        val lineAlpha = scenePhase(t, 0.50f, 0.72f)
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.72f * lineAlpha),
                                            start = Offset(refX, 0f),
                                            end = Offset(refX, size.height),
                                            strokeWidth = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                                        )
                                    }
                                }
                        )

                        if (!bar.deltaTag.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = palette.container,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.graphicsLayer {
                                    alpha = scenePhase(t, 0.48f, 0.68f)
                                    val s = (0.78f + 0.22f * deltaPopP).coerceIn(0.78f, 1.06f)
                                    scaleX = s
                                    scaleY = s
                                }
                            ) {
                                Text(
                                    text = bar.deltaTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onContainerText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cinema Stage 5: LEDGER SPLIT (TOV+FOP Consolidation, Boss Fight 18M → 11.5M Bridge).
 * - Top: Unified Proportional Money-Block Slicer Canvas! Draws the full combined block first,
 *   then sweeps an animated glowing laser scissor across fake/eliminated chunks, physically
 *   detaching & dropping the fake segments below the baseline while the true block glows emerald!
 * - Bottom: Staggered breakdown cards with rolling odometer amounts and strikethrough cut animation.
 */
@Composable
internal fun LedgerSplitCinemaStage(
    buckets: List<VisualBucketItem>,
    t: Float,
    modifier: Modifier = Modifier
) {
    val visibleBuckets = buckets.take(4)
    val totalShare = visibleBuckets.sumOf { it.share.coerceAtLeast(0.05f).toDouble() }.toFloat().coerceAtLeast(0.01f)
    val laserP = scenePhase(t, 0.22f, 0.56f)
    val detachP = easeInOutCubic(scenePhase(t, 0.44f, 0.78f))
    val odometerP = scenePhase(t, 0.14f, 0.66f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Unified Money-Block Slicer Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .drawBehind {
                    val blockH = 22.dp.toPx()
                    val baseY = 6.dp.toPx()
                    val gap = 4.dp.toPx()
                    val totalGap = gap * (visibleBuckets.size - 1).coerceAtLeast(0)
                    val usableW = (size.width - totalGap).coerceAtLeast(1f)
                    val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    var cursorX = 0f
                    visibleBuckets.forEachIndexed { idx, bucket ->
                        val palette = resolveCinemaPalette(bucket.tone)
                        val normW = usableW * (bucket.share.coerceAtLeast(0.05f) / totalShare)
                        val isCutChunk = bucket.tone.equals("muted", ignoreCase = true) ||
                            bucket.tone.equals("rose", ignoreCase = true) ||
                            bucket.amount.contains("−") ||
                            bucket.amount.startsWith("-")

                        // Eliminated/cut chunks physically drop downward & dim after the laser slice passes!
                        val dropY = if (isCutChunk && visibleBuckets.size > 1) {
                            14.dp.toPx() * detachP
                        } else {
                            0f
                        }
                        val chunkAlpha = if (isCutChunk && visibleBuckets.size > 1) {
                            1f - 0.52f * detachP
                        } else {
                            1f
                        }
                        val growW = normW * easeOutCubic(scenePhase(t, 0.04f, 0.28f))

                        // Ghost outline left behind where the cut chunk used to sit
                        if (dropY > 1f) {
                            drawRoundRect(
                                color = palette.accent.copy(alpha = 0.22f),
                                topLeft = Offset(cursorX, baseY),
                                size = Size(growW, blockH),
                                cornerRadius = corner,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                                )
                            )
                        }

                        // Solid glowing block
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = 0.92f * chunkAlpha),
                                    palette.accent.copy(alpha = 0.55f * chunkAlpha)
                                ),
                                startY = baseY + dropY,
                                endY = baseY + dropY + blockH
                            ),
                            topLeft = Offset(cursorX, baseY + dropY),
                            size = Size(growW, blockH),
                            cornerRadius = corner
                        )

                        // Laser cut beam at the boundary before a cut chunk
                        if (idx > 0 && isCutChunk && laserP > 0.02f) {
                            val cutX = cursorX - gap / 2f
                            drawLaserDivider(
                                start = Offset(cutX, 0f),
                                end = Offset(cutX, size.height),
                                progress = laserP,
                                color = Rose400
                            )
                        }

                        cursorX += normW + gap
                    }
                }
        )

        // 2. Breakdown Ledger Cards with animated strikethrough & odometer
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            visibleBuckets.forEachIndexed { idx, bucket ->
                val entrance = staggerPhase(t, index = idx, start = 0.06f, stepDelay = 0.08f, duration = 0.22f)
                val palette = resolveCinemaPalette(bucket.tone)
                val isEliminated = bucket.tone.equals("muted", ignoreCase = true) || bucket.share <= 0.001f
                val isCutAlert = bucket.tone.equals("rose", ignoreCase = true) || bucket.amount.contains("−")
                val strikeActive = isEliminated && detachP > 0.4f
                val animatedAmount = animateOdometerText(bucket.amount, odometerP)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (strikeActive) Slate850.copy(alpha = 0.65f) else CinemaCardBg.copy(alpha = 0.94f),
                    border = BorderStroke(
                        width = if (!isEliminated && !isCutAlert) 1.3.dp else 1.dp,
                        color = if (strikeActive) Slate700 else palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = entrance * (if (strikeActive) 0.72f else 1f)
                            translationX = if (strikeActive) 8f * detachP else (1f - entrance) * 18f
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = bucket.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (strikeActive) TextMuted else TextPrimary,
                                textDecoration = if (strikeActive) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = animatedAmount,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (strikeActive) TextMuted else palette.onContainerText,
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = if (strikeActive) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }

                        if (!bucket.tag.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = palette.container,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Text(
                                    text = bucket.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onContainerText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
