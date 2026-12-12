package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualBarItem
import com.example.data.model.VisualBucketItem
import com.example.data.model.VisualGridRow
import com.example.data.model.VisualLane
import com.example.data.model.VisualPipeNode
import com.example.data.model.VisualSpec
import com.example.data.model.VisualStep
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
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val KNOWN_ARCHETYPES = setOf(
    "swimlane_race",
    "grid_xray",
    "pipeline_flow",
    "bar_delta",
    "ledger_split"
)

private data class SemanticPalette(
    val container: Color,
    val accent: Color,
    val onContainerText: Color,
    val border: Color
)

private fun resolveTonePalette(tone: String?): SemanticPalette = when (tone?.lowercase()) {
    "emerald", "ok" -> SemanticPalette(
        container = EmeraldContainer,
        accent = Emerald400,
        onContainerText = Emerald400,
        border = Emerald400.copy(alpha = 0.65f)
    )
    "amber", "warn" -> SemanticPalette(
        container = AmberContainer,
        accent = Amber400,
        onContainerText = Amber400,
        border = Amber400.copy(alpha = 0.65f)
    )
    "rose", "blocked", "alert", "error" -> SemanticPalette(
        container = RoseContainer,
        accent = Rose400,
        // WCAG 2.1 AA compliant: Rose300 (#FDA4AF) on RoseContainer (#881337) = 5.06:1 (>= 4.5:1)
        onContainerText = Rose300,
        border = Rose400.copy(alpha = 0.72f)
    )
    "muted", "neutral" -> SemanticPalette(
        container = Slate850,
        accent = Slate500,
        onContainerText = TextSecondary,
        border = Slate500.copy(alpha = 0.55f)
    )
    else -> SemanticPalette(
        container = SkyContainer,
        accent = Sky400,
        onContainerText = Sky300,
        border = Sky400.copy(alpha = 0.65f)
    )
}

@Composable
fun VisualExplainerCard(
    spec: VisualSpec,
    isFatigueMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (spec.steps.isEmpty() || spec.archetype !in KNOWN_ARCHETYPES) return

    val defaultIdx = if (isFatigueMode) {
        spec.fatigueDefaultStep.coerceIn(0, spec.steps.lastIndex)
    } else {
        0
    }
    var activeStepIndex by remember(spec.title, spec.archetype, isFatigueMode) {
        mutableIntStateOf(defaultIdx)
    }
    val step = spec.steps[activeStepIndex.coerceIn(0, spec.steps.lastIndex)]

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate500.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_explainer_${spec.archetype}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val spacingPx = 16.dp.toPx()
                    val radiusPx = 1.dp.toPx()
                    val dotColor = Slate700.copy(alpha = 0.55f)
                    onDrawBehind {
                        var y = spacingPx / 2f
                        while (y < size.height) {
                            var x = spacingPx / 2f
                            while (x < size.width) {
                                drawCircle(
                                    color = dotColor,
                                    radius = radiusPx,
                                    center = Offset(x, y)
                                )
                                x += spacingPx
                            }
                            y += spacingPx
                        }
                    }
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Title + optional subtitle + animated metric badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!spec.subtitle.isNullOrBlank()) {
                        Text(
                            text = spec.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!step.metricBadge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val palette = resolveTonePalette(step.metricTone)
                    AnimatedContent(
                        targetState = step.metricBadge to palette,
                        transitionSpec = {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                        },
                        label = "visual_metric_badge"
                    ) { (badgeText, badgePalette) ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgePalette.container,
                            border = BorderStroke(1.dp, badgePalette.border)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgePalette.onContainerText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Main diagram viewport
            when (spec.archetype) {
                "swimlane_race" -> SwimlaneRaceBody(lanes = step.lanes)
                "grid_xray" -> GridXrayBody(columns = step.columns, rows = step.rows)
                "pipeline_flow" -> PipelineFlowBody(nodes = step.nodes)
                "bar_delta" -> BarDeltaBody(bars = step.bars)
                "ledger_split" -> LedgerSplitBody(buckets = step.buckets)
            }

            // Concise step caption right above thumb controls
            if (step.caption.isNotBlank()) {
                Text(
                    text = step.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom thumb-zone step selector (only when 2+ steps)
            if (spec.steps.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    spec.steps.forEachIndexed { idx, s ->
                        val isSelected = idx == activeStepIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SkyContainer else Slate850,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Sky400 else Slate500.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { activeStepIndex = idx }
                                .testTag("visual_step_btn_${spec.archetype}_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.label.ifBlank { "Крок ${s.stepNo}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Sky300 else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwimlaneRaceBody(lanes: List<VisualLane>) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        lanes.take(3).forEach { lane ->
            val lanePalette = resolveTonePalette(lane.state)
            val primaryToken = lane.tokens.firstOrNull()
            val tokenPalette = resolveTonePalette(primaryToken?.tone ?: lane.state)
            val targetPos = (primaryToken?.pos ?: 0.5f).coerceIn(0.05f, 0.92f)
            val animPos by animateFloatAsState(
                targetValue = targetPos,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "swimlane_pos_${lane.id}"
            )
            val isBlocked = lane.state.equals("blocked", ignoreCase = true) ||
                primaryToken?.status.equals("blocked", ignoreCase = true)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = lane.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(84.dp)
                )

                // Track rail + animated token (read deferred inside graphicsLayer & drawWithCache)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .drawWithCache {
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            val railStroke = 2.dp.toPx()
                            val barrierStroke = 2.dp.toPx()
                            onDrawBehind {
                                val midY = size.height / 2f
                                drawLine(
                                    color = Slate500,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = railStroke,
                                    cap = StrokeCap.Round
                                )
                                if (isBlocked) {
                                    val barrierX = size.width * 0.62f
                                    drawLine(
                                        color = Rose400,
                                        start = Offset(barrierX, 4f),
                                        end = Offset(barrierX, size.height - 4f),
                                        strokeWidth = barrierStroke,
                                        pathEffect = dashEffect,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val trackWidthPx = with(density) { maxWidth.toPx() }
                    val tokenMaxWidthDp = 96.dp
                    val approxTokenPx = with(density) { tokenMaxWidthDp.toPx() }
                    val maxTravelPx = (trackWidthPx - approxTokenPx).coerceAtLeast(0f)

                    if (primaryToken != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokenPalette.container,
                            border = BorderStroke(1.dp, tokenPalette.border),
                            modifier = Modifier
                                .graphicsLayer {
                                    // Deferred state read in Draw/Layout layer -> 0 recompositions per frame
                                    translationX = maxTravelPx * animPos
                                }
                        ) {
                            Text(
                                text = primaryToken.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokenPalette.onContainerText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Right status badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = lanePalette.container,
                    border = BorderStroke(1.dp, lanePalette.border)
                ) {
                    Text(
                        text = lane.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = lanePalette.onContainerText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GridXrayBody(
    columns: List<String>,
    rows: List<VisualGridRow>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (columns.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate850, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                columns.forEach { col ->
                    Text(
                        text = col,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(62.dp))
            }
        }

        AnimatedContent(
            targetState = rows,
            transitionSpec = {
                fadeIn(tween(340)) togetherWith fadeOut(tween(220))
            },
            label = "grid_xray_rows"
        ) { currentRows ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                currentRows.take(5).forEach { row ->
                    val palette = resolveTonePalette(row.tone)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.container.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.cells.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (!row.tag.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.container,
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Text(
                                        text = row.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onContainerText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(62.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineFlowBody(nodes: List<VisualPipeNode>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        nodes.take(4).forEachIndexed { idx, node ->
            val palette = resolveTonePalette(node.tone)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Slate850,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idx + 1}. ${node.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.container,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = node.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onContainerText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (idx < nodes.take(4).lastIndex) {
                val arrowColor = palette.accent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .padding(start = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(26.dp)
                            .drawWithCache {
                                val strokePx = 2.dp.toPx()
                                val arrowPath = Path()
                                onDrawBehind {
                                    val cx = size.width / 2f
                                    drawLine(
                                        color = arrowColor,
                                        start = Offset(cx, 0f),
                                        end = Offset(cx, size.height - 4f),
                                        strokeWidth = strokePx,
                                        cap = StrokeCap.Round
                                    )
                                    arrowPath.reset()
                                    arrowPath.moveTo(cx - 5f, size.height - 9f)
                                    arrowPath.lineTo(cx, size.height - 2f)
                                    arrowPath.lineTo(cx + 5f, size.height - 9f)
                                    drawPath(
                                        path = arrowPath,
                                        color = arrowColor,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                    )
                    if (!node.edgeLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Slate800,
                            border = BorderStroke(1.dp, Slate500.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = node.edgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarDeltaBody(bars: List<VisualBarItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        bars.take(3).forEachIndexed { idx, bar ->
            val palette = resolveTonePalette(bar.tone)
            val safeMax = if (bar.maxValue > 0f) bar.maxValue else 1f
            val targetRatio = (bar.value / safeMax).coerceIn(0.05f, 1f)
            val animatedRatio by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                label = "bar_delta_ratio_$idx"
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${bar.label} · ${bar.display}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!bar.deltaTag.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.container,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text(
                                text = bar.deltaTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onContainerText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Draw-phase animated bar (0 recompositions per frame)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .drawBehind {
                            val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                            drawRoundRect(
                                color = Slate800,
                                size = size,
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = palette.accent,
                                size = Size(width = size.width * animatedRatio, height = size.height),
                                cornerRadius = corner
                            )
                        }
                )
            }
        }
    }
}

@Composable
private fun LedgerSplitBody(buckets: List<VisualBucketItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        buckets.take(3).forEachIndexed { idx, bucket ->
            val palette = resolveTonePalette(bucket.tone)
            val isEliminated = bucket.tone.equals("muted", ignoreCase = true) || bucket.share <= 0.001f
            val animatedShare by animateFloatAsState(
                targetValue = bucket.share.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                label = "ledger_split_share_$idx"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isEliminated) Slate850.copy(alpha = 0.65f) else palette.container.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (isEliminated) Slate500.copy(alpha = 0.6f) else palette.border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bucket.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isEliminated) TextMuted else TextPrimary,
                            textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bucket.amount,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isEliminated) TextMuted else palette.onContainerText,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (!bucket.tag.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.container,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Text(
                                    text = bucket.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onContainerText,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Proportional animated share track (Draw phase)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .drawBehind {
                                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                drawRoundRect(
                                    color = Slate800,
                                    size = size,
                                    cornerRadius = corner
                                )
                                if (animatedShare > 0.005f) {
                                    drawRoundRect(
                                        color = palette.accent,
                                        size = Size(width = size.width * animatedShare, height = size.height),
                                        cornerRadius = corner
                                    )
                                }
                            }
                    )
                }
            }
        }
    }
}
