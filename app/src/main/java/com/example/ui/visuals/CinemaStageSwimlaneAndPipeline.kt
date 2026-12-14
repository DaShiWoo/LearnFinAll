package com.example.ui.visuals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualLane
import com.example.data.model.VisualPipeNode
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Rose400
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Cinema Stage 1: SWIMLANE RACE (Money / Calendar / Cash Conversion Timeline).
 * - Phase 1 (0.00..0.22): Tracks enter staggered with spring lift.
 * - Phase 2 (0.18..0.72): Live vertical playhead sweeps across tracks; glowing money/event packets
 *   shoot forward with comet trails, rolling odometers count up, and blocked tracks physically
 *   hit a pulsing crimson hazard gate with collision ripples!
 * - Phase 3 (0.72..1.00): Clean settled comparison with active glow pulse.
 */
@Composable
internal fun SwimlaneCinemaStage(
    lanes: List<VisualLane>,
    t: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val visibleLanes = lanes.take(3)
    val playheadP = easeInOutCubic(scenePhase(t, 0.12f, 0.78f))
    val odometerP = scenePhase(t, 0.20f, 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // Vertical cinema playhead laser sweeping across all tracks simultaneously
                val padX = 12.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val headX = padX + usableW * playheadP
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Sky400.copy(alpha = 0.0f),
                            Sky400.copy(alpha = 0.42f),
                            Sky400.copy(alpha = 0.0f)
                        )
                    ),
                    start = Offset(headX, 0f),
                    end = Offset(headX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visibleLanes.forEachIndexed { idx, lane ->
                val entrance = staggerPhase(t, index = idx, start = 0.0f, stepDelay = 0.07f, duration = 0.22f)
                val lanePalette = resolveCinemaPalette(lane.state)
                val primaryToken = lane.tokens.firstOrNull()
                val tokenPalette = resolveCinemaPalette(primaryToken?.tone ?: lane.state)
                val targetPos = (primaryToken?.pos ?: 0.5f).coerceIn(0.08f, 0.92f)

                val isBlocked = lane.state.equals("blocked", ignoreCase = true) ||
                    primaryToken?.status.equals("blocked", ignoreCase = true)
                val isWaiting = primaryToken?.status.equals("waiting", ignoreCase = true)

                val travelP = easeOutCubic(scenePhase(t, 0.16f + idx * 0.05f, 0.68f + idx * 0.04f))
                // If blocked, token approaches barrier and gently recoils with a spring bump
                val rawPos = targetPos * travelP
                val bounceDelta = if (isBlocked && travelP > 0.72f) {
                    val bouncePhase = ((travelP - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    -0.045f * sin(bouncePhase * PI.toFloat())
                } else {
                    0f
                }
                val currentPos = (rawPos + bounceDelta).coerceIn(0.03f, 0.92f)
                val animatedBadge = animateOdometerText(lane.badge, odometerP)

                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = CinemaCardBg.copy(alpha = 0.94f),
                    border = BorderStroke(
                        width = if (travelP > 0.6f && !isWaiting) 1.3.dp else 1.dp,
                        color = lanePalette.border.copy(alpha = 0.35f + 0.55f * travelP)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = entrance
                            translationY = (1f - entrance) * 18f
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
                                text = lane.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = lanePalette.container,
                                border = BorderStroke(1.dp, lanePalette.border)
                            ) {
                                Text(
                                    text = animatedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lanePalette.onContainerText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Motion Track Canvas: Glowing energy rail + particle wake + barrier gate
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .drawBehind {
                                    val midY = size.height / 2f
                                    val trackH = 6.dp.toPx()
                                    val corner = CornerRadius(trackH / 2f, trackH / 2f)

                                    // Base recessed rail
                                    drawRoundRect(
                                        color = Slate800,
                                        topLeft = Offset(0f, midY - trackH / 2f),
                                        size = Size(size.width, trackH),
                                        cornerRadius = corner
                                    )

                                    // Subtle milestone ticks along the timeline (25%, 50%, 75%)
                                    for (tick in 1..3) {
                                        val tx = size.width * (tick / 4f)
                                        drawLine(
                                            color = Slate700.copy(alpha = 0.7f),
                                            start = Offset(tx, midY - 6.dp.toPx()),
                                            end = Offset(tx, midY + 6.dp.toPx()),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }

                                    // Glowing animated comet fill
                                    val trailEndX = (size.width * currentPos).coerceIn(8f, size.width)
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                tokenPalette.accent.copy(alpha = 0.18f),
                                                tokenPalette.accent.copy(alpha = 0.92f)
                                            ),
                                            startX = 0f,
                                            endX = trailEndX
                                        ),
                                        topLeft = Offset(0f, midY - trackH / 2f),
                                        size = Size(trailEndX, trackH),
                                        cornerRadius = corner
                                    )

                                    // Streaming energy droplets inside active rail
                                    if (!isWaiting && travelP > 0.05f) {
                                        val particleCount = 4
                                        for (pIdx in 0 until particleCount) {
                                            val frac = ((t * 2.2f + pIdx * 0.25f) % 1f)
                                            val px = trailEndX * frac
                                            drawGlowOrb(
                                                center = Offset(px, midY),
                                                radiusPx = 2.6.dp.toPx(),
                                                color = tokenPalette.accent,
                                                alpha = 0.75f * (1f - abs(frac - 0.8f)).coerceIn(0.25f, 1f)
                                            )
                                        }
                                    }

                                    // Leading energy head orb
                                    drawGlowOrb(
                                        center = Offset(trailEndX, midY),
                                        radiusPx = 4.2.dp.toPx(),
                                        color = tokenPalette.accent,
                                        alpha = if (isWaiting) 0.4f else 0.95f
                                    )

                                    // Pulsing Crimson Barrier Gate when blocked
                                    if (isBlocked) {
                                        val barrierX = (size.width * (targetPos + 0.14f))
                                            .coerceIn(size.width * 0.36f, size.width * 0.84f)
                                        val pulseRing = ((t * 3f) % 1f)
                                        // Impact shockwave ring when token hits barrier
                                        if (travelP > 0.65f) {
                                            drawCircle(
                                                color = Rose400.copy(alpha = (1f - pulseRing) * 0.45f),
                                                radius = 6.dp.toPx() + 14.dp.toPx() * pulseRing,
                                                center = Offset(barrierX, midY)
                                            )
                                        }
                                        drawLine(
                                            color = Rose400.copy(alpha = 0.28f),
                                            start = Offset(barrierX, 2f),
                                            end = Offset(barrierX, size.height - 2f),
                                            strokeWidth = 7.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = Rose400,
                                            start = Offset(barrierX, 2f),
                                            end = Offset(barrierX, size.height - 2f),
                                            strokeWidth = 2.4.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val trackWidthPx = with(density) { maxWidth.toPx() }
                            val approxTokenPx = with(density) { 126.dp.toPx() }
                            val maxTravelPx = (trackWidthPx - approxTokenPx).coerceAtLeast(0f)

                            if (primaryToken != null) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = tokenPalette.container,
                                    border = BorderStroke(1.2.dp, tokenPalette.border),
                                    modifier = Modifier.graphicsLayer {
                                        translationX = maxTravelPx * currentPos
                                    }
                                ) {
                                    Text(
                                        text = primaryToken.text,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokenPalette.onContainerText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
 * Cinema Stage 2: PIPELINE FLOW (Query Folding, 1C/BAS SQL Filter, Star Schema, Medallion ETL).
 * - Multi-particle glowing data stream pours continuously through vertical neon pipes between nodes.
 * - Broken / overloaded (`rose`) stages display a dense, turbulent red traffic jam + pulsing warning ring.
 * - Healthy / folded (`emerald`) stages display a glowing cyan/emerald laser filter slice reducing
 *   stream width into clean, fast-moving packets!
 * - Spotlight wave highlights Node 1 → Node 2 → Node 3 sequentially as the scene plays!
 */
@Composable
internal fun PipelineCinemaStage(
    nodes: List<VisualPipeNode>,
    t: Float,
    modifier: Modifier = Modifier
) {
    val visibleNodes = nodes.take(4)
    val count = visibleNodes.size.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        visibleNodes.forEachIndexed { idx, node ->
            val entrance = staggerPhase(t, index = idx, start = 0.0f, stepDelay = 0.11f, duration = 0.24f)
            val palette = resolveCinemaPalette(node.tone)
            // Sequential spotlight wave moving down the pipeline during Phase 2
            val nodeCenterT = 0.16f + (idx.toFloat() / count) * 0.56f
            val spotlight = (1f - abs(t - nodeCenterT) / 0.22f).coerceIn(0f, 1f)
            val isBottleneck = node.tone.equals("rose", ignoreCase = true)
            val isFilteredOk = node.tone.equals("emerald", ignoreCase = true)
            val animatedBadge = animateOdometerText(node.badge, scenePhase(t, nodeCenterT - 0.12f, nodeCenterT + 0.18f))

            Surface(
                shape = RoundedCornerShape(13.dp),
                color = CinemaCardBg.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = (1.1f + 1.1f * spotlight).dp,
                    color = palette.border.copy(alpha = 0.45f + 0.55f * spotlight)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = entrance
                        translationY = (1f - entrance) * 16f
                        val pop = 1f + 0.015f * spotlight
                        scaleX = pop
                        scaleY = pop
                    }
                    .drawBehind {
                        if (spotlight > 0.05f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.20f * spotlight),
                                        Color.Transparent,
                                        palette.accent.copy(alpha = 0.14f * spotlight)
                                    )
                                ),
                                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                            )
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Stage index beacon circle
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.container,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onContainerText,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = node.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.container,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = animatedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onContainerText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Neon Data-Stream Pipe between nodes
            if (idx < visibleNodes.lastIndex) {
                val pipeEntrance = scenePhase(t, 0.08f + idx * 0.14f, 0.26f + idx * 0.14f)
                val nextNode = visibleNodes[idx + 1]
                val pipeIsHeavyFlood = isBottleneck || nextNode.tone.equals("rose", ignoreCase = true)
                val pipeColor = if (pipeIsHeavyFlood) Rose400 else if (isFilteredOk) Emerald400 else palette.accent

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .padding(start = 18.dp)
                        .graphicsLayer { alpha = pipeEntrance },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(38.dp)
                            .drawBehind {
                                val cx = size.width / 2f
                                val pipeHalfW = if (pipeIsHeavyFlood) 12.dp.toPx() else 6.dp.toPx()

                                // Pipe outer casing
                                drawRoundRect(
                                    color = pipeColor.copy(alpha = 0.14f),
                                    topLeft = Offset(cx - pipeHalfW, 0f),
                                    size = Size(pipeHalfW * 2f, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                // Side guide rails
                                drawLine(
                                    color = pipeColor.copy(alpha = 0.55f),
                                    start = Offset(cx - pipeHalfW, 0f),
                                    end = Offset(cx - pipeHalfW, size.height),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                drawLine(
                                    color = pipeColor.copy(alpha = 0.55f),
                                    start = Offset(cx + pipeHalfW, 0f),
                                    end = Offset(cx + pipeHalfW, size.height),
                                    strokeWidth = 1.2.dp.toPx()
                                )

                                // Multi-particle streaming data packets!
                                // Heavy red flood = 10 crowded particles across 3 lanes; filtered = 3 sleek central packets
                                val particleCount = if (pipeIsHeavyFlood) 10 else 3
                                val speed = if (pipeIsHeavyFlood) 1.6f else 2.8f
                                for (p in 0 until particleCount) {
                                    val phaseY = ((t * speed + p.toFloat() / particleCount) % 1f)
                                    val laneOffset = if (pipeIsHeavyFlood) {
                                        ((p % 3) - 1) * (pipeHalfW * 0.52f)
                                    } else {
                                        0f
                                    }
                                    drawGlowOrb(
                                        center = Offset(cx + laneOffset, phaseY * (size.height - 4f) + 2f),
                                        radiusPx = if (pipeIsHeavyFlood) 2.6.dp.toPx() else 3.2.dp.toPx(),
                                        color = pipeColor,
                                        alpha = 0.92f
                                    )
                                }

                                // If filtered cleanly (emerald), draw a crisp horizontal laser filter gate
                                if (isFilteredOk && !pipeIsHeavyFlood) {
                                    drawLine(
                                        color = Sky400,
                                        start = Offset(cx - pipeHalfW - 4.dp.toPx(), size.height * 0.35f),
                                        end = Offset(cx + pipeHalfW + 4.dp.toPx(), size.height * 0.35f),
                                        strokeWidth = 1.6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }

                                // Directional chevron at bottom of pipe
                                drawArrowHead(
                                    tip = Offset(cx, size.height - 2.dp.toPx()),
                                    from = Offset(cx, 0f),
                                    color = pipeColor,
                                    sizePx = 6.dp.toPx(),
                                    strokePx = 1.8.dp.toPx()
                                )
                            }
                    )

                    if (!node.edgeLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (pipeIsHeavyFlood) palette.container.copy(alpha = 0.72f) else Slate800,
                            border = BorderStroke(1.dp, pipeColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = node.edgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pipeIsHeavyFlood) palette.onContainerText else TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
