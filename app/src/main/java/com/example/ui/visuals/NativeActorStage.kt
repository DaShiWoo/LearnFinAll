package com.example.ui.visuals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VisualActor
import com.example.data.model.VisualCallout
import com.example.data.model.VisualEdge
import com.example.data.model.VisualSandboxMode
import com.example.data.model.VisualStep
import com.example.i18n.tr
import com.example.ui.theme.Rose400
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class CompiledActorScene(
    val actors: List<VisualActor>,
    val edges: List<VisualEdge>,
    val callouts: List<VisualCallout>
)

/**
 * Compiles any [VisualStep] — either explicit v3 `actors`/`edges` OR legacy v2 `lanes`/`nodes`/
 * `rows`/`bars`/`buckets` — into a spatial 2D animated actor graph so every single lesson renders
 * as a lively 60fps Compose motion stage with flying packets and callouts.
 */
internal fun compileStepToActorScene(step: VisualStep): CompiledActorScene {
    if (step.actors.isNotEmpty()) {
        return CompiledActorScene(
            actors = step.actors,
            edges = step.edges,
            callouts = step.callouts
        )
    }

    val actors = mutableListOf<VisualActor>()
    val edges = mutableListOf<VisualEdge>()
    val callouts = mutableListOf<VisualCallout>()

    when {
        step.nodes.isNotEmpty() -> {
            val nodes = step.nodes.take(4)
            nodes.forEachIndexed { idx, node ->
                val x = if (nodes.size == 1) 0.5f else 0.19f + idx * (0.62f / (nodes.size - 1))
                val y = if (idx % 2 == 0) 0.34f else 0.67f
                val kind = when {
                    idx == 0 -> "server"
                    node.tone.equals("rose", ignoreCase = true) -> "alert"
                    idx == nodes.lastIndex -> "report"
                    else -> "filter"
                }
                actors += VisualActor(
                    id = node.id.ifBlank { "node_$idx" },
                    kind = kind,
                    label = node.title,
                    value = node.badge,
                    x = x,
                    y = y,
                    tone = node.tone,
                    pulse = node.tone.equals("rose", ignoreCase = true) || idx == nodes.lastIndex
                )
                if (idx > 0) {
                    val prev = nodes[idx - 1]
                    edges += VisualEdge(
                        fromId = prev.id.ifBlank { "node_${idx - 1}" },
                        toId = node.id.ifBlank { "node_$idx" },
                        label = prev.edgeLabel.orEmpty(),
                        tone = node.tone,
                        style = if (node.tone.equals("rose", ignoreCase = true)) "blocked" else "flow",
                        packetCount = if (node.tone.equals("rose", ignoreCase = true)) 4 else 2,
                        curved = if (idx % 2 == 0) 0.25f else -0.25f
                    )
                }
            }
        }

        step.lanes.isNotEmpty() -> {
            val lanes = step.lanes.take(3)
            lanes.forEachIndexed { idx, lane ->
                val y = if (lanes.size == 1) 0.52f else 0.28f + idx * (0.48f / (lanes.size - 1))
                val isBlocked = lane.state.equals("blocked", ignoreCase = true)
                val token = lane.tokens.firstOrNull()
                val srcTone = if (isBlocked) "rose" else (token?.tone ?: "sky")
                val srcId = "lane_src_$idx"
                val dstId = "lane_dst_$idx"
                actors += VisualActor(
                    id = srcId,
                    kind = if (idx == 0) "bank" else "truck",
                    label = lane.title,
                    value = lane.badge,
                    x = 0.21f,
                    y = y,
                    tone = srcTone
                )
                actors += VisualActor(
                    id = dstId,
                    kind = if (isBlocked) "alert" else "shield",
                    label = token?.text?.ifBlank { lane.badge } ?: lane.badge,
                    value = if (isBlocked) "БЛОК" else "ВИКОНАНО",
                    x = 0.79f,
                    y = y,
                    tone = if (isBlocked) "rose" else "emerald",
                    pulse = isBlocked
                )
                edges += VisualEdge(
                    fromId = srcId,
                    toId = dstId,
                    label = token?.text.orEmpty(),
                    tone = srcTone,
                    style = if (isBlocked) "blocked" else "flow",
                    packetCount = 2,
                    curved = if (idx == 0) -0.18f else 0.18f
                )
            }
        }

        step.rows.isNotEmpty() -> {
            val rows = step.rows.take(3)
            val rootTitle = step.columns.firstOrNull().orEmpty().ifBlank { "Таблиця" }
            actors += VisualActor(
                id = "grid_root",
                kind = "table",
                label = rootTitle,
                value = "${step.rows.size} рядків",
                x = 0.20f,
                y = 0.52f,
                tone = "sky"
            )
            rows.forEachIndexed { idx, row ->
                val y = if (rows.size == 1) 0.52f else 0.24f + idx * (0.56f / (rows.size - 1))
                val isAlert = row.tone.equals("rose", ignoreCase = true)
                val rowId = "grid_row_$idx"
                actors += VisualActor(
                    id = rowId,
                    kind = if (isAlert) "alert" else "invoice",
                    label = row.cells.take(2).joinToString(" · "),
                    value = row.tag ?: row.cells.getOrNull(2).orEmpty(),
                    x = 0.77f,
                    y = y,
                    tone = row.tone,
                    pulse = isAlert
                )
                edges += VisualEdge(
                    fromId = "grid_root",
                    toId = rowId,
                    tone = row.tone,
                    style = if (isAlert) "split" else "flow",
                    packetCount = if (isAlert) 3 else 1,
                    curved = (idx - 1) * 0.16f
                )
            }
        }

        step.bars.isNotEmpty() -> {
            val bars = step.bars.take(3)
            bars.forEachIndexed { idx, bar ->
                val x = if (bars.size == 1) 0.5f else 0.20f + idx * (0.60f / (bars.size - 1))
                val ratio = (bar.value / bar.maxValue.coerceAtLeast(0.01f)).coerceIn(0.15f, 1f)
                val y = 0.76f - ratio * 0.42f
                actors += VisualActor(
                    id = "bar_$idx",
                    kind = if (bar.tone.equals("rose", ignoreCase = true)) "alert" else "report",
                    label = bar.label,
                    value = bar.display,
                    x = x,
                    y = y,
                    tone = bar.tone,
                    badge = bar.deltaTag,
                    pulse = bar.tone.equals("rose", ignoreCase = true)
                )
                if (idx > 0) {
                    edges += VisualEdge(
                        fromId = "bar_${idx - 1}",
                        toId = "bar_$idx",
                        label = bar.deltaTag.orEmpty(),
                        tone = bar.tone,
                        style = "flow",
                        packetCount = 2,
                        curved = -0.2f
                    )
                }
            }
        }

        step.buckets.isNotEmpty() -> {
            val buckets = step.buckets.take(3)
            actors += VisualActor(
                id = "ledger_pool",
                kind = "money",
                label = "Сума звіту",
                value = step.metricBadge ?: "100%",
                x = 0.20f,
                y = 0.52f,
                tone = "sky"
            )
            buckets.forEachIndexed { idx, bucket ->
                val y = if (buckets.size == 1) 0.52f else 0.24f + idx * (0.56f / (buckets.size - 1))
                val isElim = bucket.tone.equals("rose", ignoreCase = true)
                val bId = "bucket_$idx"
                actors += VisualActor(
                    id = bId,
                    kind = if (isElim) "alert" else "company",
                    label = bucket.title,
                    value = bucket.amount,
                    x = 0.78f,
                    y = y,
                    tone = bucket.tone,
                    crossedOut = isElim,
                    badge = bucket.tag,
                    pulse = isElim
                )
                edges += VisualEdge(
                    fromId = "ledger_pool",
                    toId = bId,
                    tone = bucket.tone,
                    style = if (isElim) "blocked" else "flow",
                    packetCount = 2,
                    curved = (idx - 1) * 0.16f
                )
            }
        }
    }

    if (!step.metricBadge.isNullOrBlank()) {
        callouts += VisualCallout(
            text = step.metricBadge,
            x = 0.5f,
            y = 0.08f,
            tone = step.metricTone ?: "sky"
        )
    }

    return CompiledActorScene(actors = actors, edges = edges, callouts = callouts)
}

private fun resolveActorIcon(kind: String): ImageVector = when (kind.lowercase()) {
    "client", "group" -> Icons.Filled.Groups
    "company", "tov" -> Icons.Filled.Business
    "bank", "tax", "dps" -> Icons.Filled.AccountBalance
    "warehouse", "stock" -> Icons.Filled.Inventory2
    "truck", "shipment" -> Icons.Filled.LocalShipping
    "invoice", "doc" -> Icons.AutoMirrored.Filled.ReceiptLong
    "money", "cash" -> Icons.Filled.MonetizationOn
    "table", "row" -> Icons.Filled.TableChart
    "filter" -> Icons.Filled.FilterAlt
    "fop", "person" -> Icons.Filled.Person
    "report", "chart" -> Icons.Filled.Assessment
    "clock", "time" -> Icons.Filled.Schedule
    "shield", "ok" -> Icons.Filled.Verified
    "server", "sql" -> Icons.Filled.Storage
    "alert", "bug" -> Icons.Filled.Warning
    else -> Icons.Filled.Assessment
}

/**
 * Native 60fps Compose 2D Spatial Actor & Packet-Flight Motion Stage.
 * Renders animated quadratic Bezier connections, flying coin/data packets, blocked shockwave
 * barriers, spring-pop actor nodes with live rolling odometer values, on-stage callouts, and
 * optional interactive sandbox mode toggles.
 */
@Composable
internal fun NativeActorStage(
    step: VisualStep,
    t: Float,
    sandboxModes: List<VisualSandboxMode> = emptyList(),
    selectedSandboxIndex: Int? = null,
    onSelectSandbox: (Int?) -> Unit = {},
    stageHeight: Dp? = 258.dp,
    modifier: Modifier = Modifier
) {
    val activeStep = if (selectedSandboxIndex != null && selectedSandboxIndex in sandboxModes.indices) {
        sandboxModes[selectedSandboxIndex].step
    } else {
        step
    }
    val scene = remember(activeStep) { compileStepToActorScene(activeStep) }
    val actorMap = remember(scene) { scene.actors.associateBy { it.id } }

    Column(
        modifier = modifier
            .then(if (stageHeight == null) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("visual_native_actor_stage"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val stageBoxModifier = if (stageHeight != null) {
            Modifier
                .fillMaxWidth()
                .height(stageHeight)
        } else {
            Modifier
                .fillMaxWidth()
                .weight(1f)
        }
        BoxWithConstraints(modifier = stageBoxModifier) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val nodeScale = min(maxWidth.value / 340f, maxHeight.value / 240f).coerceIn(0.76f, 1.16f)
            val cardW = (118f * nodeScale).dp
            val cardH = (56f * nodeScale).dp
            val padX = with(density) { (cardW / 2f + 6.dp).toPx() }
            val padTop = with(density) { (36f * nodeScale).dp.toPx() }
            val padBottom = with(density) { (32f * nodeScale).dp.toPx() }

            fun actorCenter(a: VisualActor): Offset {
                val usableW = (widthPx - padX * 2f).coerceAtLeast(24f)
                val usableH = (heightPx - padTop - padBottom).coerceAtLeast(24f)
                return Offset(
                    x = padX + a.x.coerceIn(0f, 1f) * usableW,
                    y = padTop + a.y.coerceIn(0f, 1f) * usableH
                )
            }

            // 1. Canvas Layer: Animated Quadratic Bezier Flows, Flying Packets & Collision Shockwaves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val drawPhase = easeOutCubic(scenePhase(t, 0.08f, 0.42f))
                val flowPhase = scenePhase(t, 0.14f, 0.96f)

                scene.edges.forEachIndexed { edgeIdx, edge ->
                    val from = actorMap[edge.fromId] ?: return@forEachIndexed
                    val to = actorMap[edge.toId] ?: return@forEachIndexed
                    val p0 = actorCenter(from)
                    val p2 = actorCenter(to)
                    val mid = Offset((p0.x + p2.x) / 2f, (p0.y + p2.y) / 2f)
                    val archPx = (edge.curved * 90f).coerceIn(-68f, 68f) + if (edge.curved == 0f) -26f else 0f
                    val p1 = Offset(mid.x, mid.y + archPx)
                    val palette = resolveCinemaPalette(edge.tone)

                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        quadraticTo(p1.x, p1.y, p2.x, p2.y)
                    }

                    // Soft neon underglow along Bezier curve
                    drawPath(
                        path = path,
                        color = palette.accent.copy(alpha = 0.20f * drawPhase),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Main animated dashed vector stroke
                    drawPath(
                        path = path,
                        color = palette.accent.copy(alpha = 0.85f * drawPhase),
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(12f, 8f),
                                phase = -t * 140f
                            )
                        )
                    )

                    val isBlocked = edge.style.equals("blocked", ignoreCase = true)
                    val count = edge.packetCount.coerceIn(1, 5)
                    for (k in 0 until count) {
                        val rawU = (flowPhase * 1.45f + k.toFloat() / count + edgeIdx * 0.11f) % 1f
                        val u = if (isBlocked) {
                            if (rawU < 0.65f) (rawU / 0.65f) * 0.56f
                            else 0.56f - ((rawU - 0.65f) / 0.35f) * 0.24f
                        } else {
                            rawU
                        }
                        val pos = evalQuadBezier(p0, p1, p2, u)
                        drawGlowOrb(
                            center = pos,
                            radiusPx = if (edge.style == "split") 5.2.dp.toPx() else 4.6.dp.toPx(),
                            color = palette.accent
                        )
                    }

                    // Blocked crimson barrier + expanding collision shockwave at curve midpoint
                    if (isBlocked && drawPhase > 0.3f) {
                        val wallCenter = evalQuadBezier(p0, p1, p2, 0.56f)
                        val pulse = 0.65f + 0.35f * sin(t * 2f * PI.toFloat() * 3f)
                        drawLine(
                            color = Rose400.copy(alpha = 0.9f),
                            start = Offset(wallCenter.x, wallCenter.y - 16.dp.toPx()),
                            end = Offset(wallCenter.x, wallCenter.y + 16.dp.toPx()),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Rose400.copy(alpha = 0.35f * pulse),
                            radius = (11f + 9f * pulse).dp.toPx(),
                            center = wallCenter,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }

            // 2. Floating On-Stage Callouts (positioned directly on the canvas)
            scene.callouts.forEachIndexed { idx, callout ->
                val reveal = easeOutBack(scenePhase(t, 0.08f + idx * 0.10f, 0.34f + idx * 0.10f), 1.15f)
                val palette = resolveCinemaPalette(callout.tone)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp, start = 8.dp, end = 8.dp)
                        .graphicsLayer {
                            scaleX = 0.86f + 0.14f * reveal
                            scaleY = 0.86f + 0.14f * reveal
                            alpha = reveal.coerceIn(0f, 1f)
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.container,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = callout.text,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onContainerText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 3. Vector Actor Nodes positioned spatially at (x, y)
            scene.actors.forEachIndexed { idx, actor ->
                val center = actorCenter(actor)
                val enter = staggerPhase(t, idx, start = 0.02f, stepDelay = 0.07f, duration = 0.24f)
                val popScale = 0.84f + 0.16f * easeOutBack(enter, overshoot = 1.25f)
                val pulseBoost = if (actor.pulse) 1f + 0.028f * sin(t * 2f * PI.toFloat() * 2.5f) else 1f
                val palette = resolveCinemaPalette(actor.tone)
                val halfW = with(density) { (cardW / 2f).toPx() }
                val halfH = with(density) { (cardH / 2f).toPx() }
                val valueOdometer = animateOdometerText(actor.value, scenePhase(t, 0.14f + idx * 0.06f, 0.68f))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (actor.crossedOut) palette.container.copy(alpha = 0.55f) else CinemaCardBg,
                    border = BorderStroke(
                        width = if (actor.pulse) 1.7.dp else 1.2.dp,
                        color = palette.border
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (center.x - halfW).roundToInt().coerceIn(0, (widthPx - halfW * 2).roundToInt().coerceAtLeast(0)),
                                y = (center.y - halfH).roundToInt().coerceIn(0, (heightPx - halfH * 2).roundToInt().coerceAtLeast(0))
                            )
                        }
                        .widthIn(min = (96f * nodeScale).dp, max = (132f * nodeScale).dp)
                        .graphicsLayer {
                            scaleX = popScale * pulseBoost * actor.scale.coerceIn(0.8f, 1.2f)
                            scaleY = popScale * pulseBoost * actor.scale.coerceIn(0.8f, 1.2f)
                        }
                        .alpha(if (actor.crossedOut) 0.72f * enter else enter)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = resolveActorIcon(actor.kind),
                                contentDescription = actor.label,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = actor.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (actor.crossedOut) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                        if (valueOdometer.isNotBlank()) {
                            Text(
                                text = valueOdometer,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = palette.onContainerText,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (actor.crossedOut) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                        if (!actor.badge.isNullOrBlank()) {
                            Text(
                                text = actor.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Optional Native Sandbox Mode Toggles (when defined on the lesson!)
        if (sandboxModes.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selectedSandboxIndex == null) SkyContainer else Slate850,
                    border = BorderStroke(1.dp, if (selectedSandboxIndex == null) Sky400 else Slate700),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectSandbox(null) }
                ) {
                    Text(
                        text = tr("Сюжет", "Story"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedSandboxIndex == null) Sky300 else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                sandboxModes.forEachIndexed { idx, mode ->
                    val active = selectedSandboxIndex == idx
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) SkyContainer else Slate850,
                        border = BorderStroke(1.dp, if (active) Sky400 else Slate700),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectSandbox(idx) }
                            .testTag("visual_sandbox_mode_$idx")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Sky300 else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun evalQuadBezier(p0: Offset, p1: Offset, p2: Offset, u: Float): Offset {
    val k = 1f - u
    return Offset(
        x = k * k * p0.x + 2f * k * u * p1.x + u * u * p2.x,
        y = k * k * p0.y + 2f * k * u * p1.y + u * u * p2.y
    )
}
