package com.example.ui.visuals

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.VisualSpec
import com.example.data.model.VisualStep
import com.example.i18n.tr
import com.example.settings.LocalAppSettings
import com.example.ui.scaling.VectorScaledViewport
import com.example.ui.scaling.ViewportScaleCalculator
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Zero-overflow vector-scaled fullscreen cinema dialog.
 *
 * Measures the exact visible fullscreen viewport (excluding system bars & cutout),
 * applies the one-time calibrated vector density + fullscreen fit guard, and strictly budgets
 * every visible element so 100% of the stage, subtitles, and controls fit on screen in both
 * vertical (portrait) and horizontal (landscape) orientations without clipping.
 */
@Composable
internal fun FullscreenTheaterDialog(
    spec: VisualSpec,
    steps: List<VisualStep>,
    step: VisualStep,
    safeIndex: Int,
    totalSteps: Int,
    sceneProgress: Float,
    isPlaying: Boolean,
    speed: PlaybackSpeed,
    voiceEnabled: Boolean,
    musicEnabled: Boolean,
    renderMode: VisualRenderMode,
    canvasAvailable: Boolean,
    showDataBreakdownTab: Boolean,
    selectedSandboxIndex: Int?,
    onSelectRenderMode: (VisualRenderMode) -> Unit,
    onCanvasUnavailable: () -> Unit,
    onSelectSandbox: (Int?) -> Unit,
    onTogglePlayPause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleMusic: () -> Unit,
    onDismiss: () -> Unit,
    onSelectScene: (Int, Boolean) -> Unit
) {
    val appSettings = LocalAppSettings.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // Re-provide the calibrated vector density + user scale inside the separate Dialog Window
        VectorScaledViewport(
            uiScaleMultiplier = appSettings.uiScaleMultiplier,
            fontScaleMultiplier = appSettings.fontScaleMultiplier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF04070E))
                    .safeDrawingPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("visual_fullscreen_dialog")
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val baseDensity = LocalDensity.current
                    val fitPlan = remember(maxWidth, maxHeight) {
                        ViewportScaleCalculator.calculateFullscreenFit(
                            availableWidthDp = maxWidth.value,
                            availableHeightDp = maxHeight.value
                        )
                    }
                    val dialogDensity = remember(baseDensity, fitPlan.extraVectorScale) {
                        Density(
                            density = baseDensity.density * fitPlan.extraVectorScale,
                            fontScale = baseDensity.fontScale
                        )
                    }

                    CompositionLocalProvider(LocalDensity provides dialogDensity) {
                        val stepPalette = resolveCinemaPalette(step.metricTone)
                        val isAtEndPaused = !isPlaying && safeIndex == steps.lastIndex &&
                            sceneProgress >= 0.98f && totalSteps > 1

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Slate950,
                            border = BorderStroke(1.2.dp, stepPalette.border.copy(alpha = 0.78f)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (fitPlan.useSplitLandscapeLayout) {
                                // HORIZONTAL (LANDSCAPE): 2-column cinema split — stage gets full height, controls stay 100% visible
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Left 60%: Scrubber + Full-Height Vector Stage
                                    Column(
                                        modifier = Modifier
                                            .weight(0.60f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (totalSteps > 1) {
                                            FullscreenScrubberBar(
                                                steps = steps,
                                                safeIndex = safeIndex,
                                                sceneProgress = sceneProgress,
                                                accentColor = stepPalette.accent,
                                                onSelectScene = onSelectScene
                                            )
                                        }
                                        FullscreenStageViewport(
                                            spec = spec,
                                            step = step,
                                            safeIndex = safeIndex,
                                            sceneProgress = sceneProgress,
                                            isPlaying = isPlaying,
                                            speed = speed,
                                            renderMode = renderMode,
                                            selectedSandboxIndex = selectedSandboxIndex,
                                            stepPalette = stepPalette,
                                            onCanvasUnavailable = onCanvasUnavailable,
                                            onSelectSandbox = onSelectSandbox,
                                            onTogglePlayPause = onTogglePlayPause,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        )
                                    }

                                    // Right 40%: Header + Modes + Adaptive Subtitle + Controls + Stepper
                                    Column(
                                        modifier = Modifier
                                            .weight(0.40f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FullscreenHeaderBar(
                                            spec = spec,
                                            safeIndex = safeIndex,
                                            totalSteps = totalSteps,
                                            isPlaying = isPlaying,
                                            renderMode = renderMode,
                                            compact = true,
                                            onClose = onDismiss
                                        )
                                        FullscreenModeSwitcher(
                                            spec = spec,
                                            renderMode = renderMode,
                                            canvasAvailable = canvasAvailable,
                                            showDataBreakdownTab = showDataBreakdownTab,
                                            onSelectRenderMode = onSelectRenderMode
                                        )
                                        // Flexible subtitle fills exact remaining vertical space (scrolls internally only if very long)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (step.caption.isNotBlank()) {
                                                FullscreenSubtitleCard(
                                                    safeIndex = safeIndex,
                                                    caption = step.caption,
                                                    sceneProgress = sceneProgress,
                                                    stepPalette = stepPalette,
                                                    compact = true,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        FullscreenControlDock(
                                            spec = spec,
                                            isPlaying = isPlaying,
                                            isAtEndPaused = isAtEndPaused,
                                            voiceEnabled = voiceEnabled,
                                            musicEnabled = musicEnabled,
                                            speed = speed,
                                            onTogglePlayPause = onTogglePlayPause,
                                            onToggleVoice = onToggleVoice,
                                            onToggleMusic = onToggleMusic,
                                            onCycleSpeed = onCycleSpeed
                                        )
                                        if (totalSteps > 1) {
                                            FullscreenSceneStepper(
                                                spec = spec,
                                                steps = steps,
                                                safeIndex = safeIndex,
                                                onSelectScene = onSelectScene
                                            )
                                        }
                                    }
                                }
                            } else {
                                // VERTICAL (PORTRAIT): Strict single-screen vertical budget — ZERO overflow!
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (totalSteps > 1) {
                                        FullscreenScrubberBar(
                                            steps = steps,
                                            safeIndex = safeIndex,
                                            sceneProgress = sceneProgress,
                                            accentColor = stepPalette.accent,
                                            onSelectScene = onSelectScene
                                        )
                                    }
                                    FullscreenHeaderBar(
                                        spec = spec,
                                        safeIndex = safeIndex,
                                        totalSteps = totalSteps,
                                        isPlaying = isPlaying,
                                        renderMode = renderMode,
                                        compact = fitPlan.isCompactVertical,
                                        onClose = onDismiss
                                    )
                                    FullscreenModeSwitcher(
                                        spec = spec,
                                        renderMode = renderMode,
                                        canvasAvailable = canvasAvailable,
                                        showDataBreakdownTab = showDataBreakdownTab,
                                        onSelectRenderMode = onSelectRenderMode
                                    )

                                    // Center Vector Stage takes 100% of remaining vertical space — never overflows!
                                    FullscreenStageViewport(
                                        spec = spec,
                                        step = step,
                                        safeIndex = safeIndex,
                                        sceneProgress = sceneProgress,
                                        isPlaying = isPlaying,
                                        speed = speed,
                                        renderMode = renderMode,
                                        selectedSandboxIndex = selectedSandboxIndex,
                                        stepPalette = stepPalette,
                                        onCanvasUnavailable = onCanvasUnavailable,
                                        onSelectSandbox = onSelectSandbox,
                                        onTogglePlayPause = onTogglePlayPause,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )

                                    // Bottom Subtitle capped cleanly so Play Dock + Stepper are ALWAYS visible
                                    if (step.caption.isNotBlank()) {
                                        FullscreenSubtitleCard(
                                            safeIndex = safeIndex,
                                            caption = step.caption,
                                            sceneProgress = sceneProgress,
                                            stepPalette = stepPalette,
                                            compact = fitPlan.isCompactVertical,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = if (fitPlan.isCompactVertical) 84.dp else 112.dp)
                                        )
                                    }

                                    FullscreenControlDock(
                                        spec = spec,
                                        isPlaying = isPlaying,
                                        isAtEndPaused = isAtEndPaused,
                                        voiceEnabled = voiceEnabled,
                                        musicEnabled = musicEnabled,
                                        speed = speed,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onToggleVoice = onToggleVoice,
                                        onToggleMusic = onToggleMusic,
                                        onCycleSpeed = onCycleSpeed
                                    )

                                    if (totalSteps > 1) {
                                        FullscreenSceneStepper(
                                            spec = spec,
                                            steps = steps,
                                            safeIndex = safeIndex,
                                            onSelectScene = onSelectScene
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
}

@Composable
private fun FullscreenScrubberBar(
    steps: List<VisualStep>,
    safeIndex: Int,
    sceneProgress: Float,
    accentColor: Color,
    onSelectScene: (Int, Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        steps.forEachIndexed { idx, _ ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onSelectScene(idx, true) }
                    .drawBehind {
                        val barH = 4.dp.toPx()
                        val topY = (size.height - barH) / 2f
                        val corner = CornerRadius(barH / 2f, barH / 2f)
                        drawRoundRect(
                            color = Slate700,
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, barH),
                            cornerRadius = corner
                        )
                        val fillRatio = when {
                            idx < safeIndex -> 1f
                            idx == safeIndex -> sceneProgress
                            else -> 0f
                        }
                        if (fillRatio > 0f) {
                            drawRoundRect(
                                color = if (idx == safeIndex) accentColor else Sky400,
                                topLeft = Offset(0f, topY),
                                size = Size(size.width * fillRatio, barH),
                                cornerRadius = corner
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun FullscreenHeaderBar(
    spec: VisualSpec,
    safeIndex: Int,
    totalSteps: Int,
    isPlaying: Boolean,
    renderMode: VisualRenderMode,
    compact: Boolean,
    onClose: () -> Unit
) {
    val engineTag = when (renderMode) {
        VisualRenderMode.INTERACTIVE_CANVAS -> tr("ПОЛОТНО", "CANVAS")
        VisualRenderMode.NATIVE_ACTOR_2D -> tr("2D-СЦЕНА", "2D STAGE")
        VisualRenderMode.DATA_BREAKDOWN -> tr("ЦИФРИ", "NUMBERS")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Emerald400 else Amber400)
                )
                Text(
                    text = "$engineTag · ${safeIndex + 1}/$totalSteps",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = spec.title,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onClose() }
                .testTag("visual_fullscreen_close_${spec.archetype}")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.CloseFullscreen,
                    contentDescription = tr("Згорнути кіно-режим", "Exit fullscreen"),
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FullscreenModeSwitcher(
    spec: VisualSpec,
    renderMode: VisualRenderMode,
    canvasAvailable: Boolean,
    showDataBreakdownTab: Boolean,
    onSelectRenderMode: (VisualRenderMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (canvasAvailable) {
            EngineModeChip(
                label = tr("Полотно", "Canvas"),
                icon = Icons.Filled.AutoAwesome,
                selected = renderMode == VisualRenderMode.INTERACTIVE_CANVAS,
                onClick = { onSelectRenderMode(VisualRenderMode.INTERACTIVE_CANVAS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("visual_fullscreen_mode_canvas_${spec.archetype}")
            )
        }
        EngineModeChip(
            label = tr("2D-Сцена", "2D Stage"),
            icon = Icons.Filled.Hub,
            selected = renderMode == VisualRenderMode.NATIVE_ACTOR_2D,
            onClick = { onSelectRenderMode(VisualRenderMode.NATIVE_ACTOR_2D) },
            modifier = Modifier
                .weight(1f)
                .testTag("visual_fullscreen_mode_2d_${spec.archetype}")
        )
        if (showDataBreakdownTab) {
            EngineModeChip(
                label = tr("Цифри", "Numbers"),
                icon = Icons.Filled.ViewAgenda,
                selected = renderMode == VisualRenderMode.DATA_BREAKDOWN,
                onClick = { onSelectRenderMode(VisualRenderMode.DATA_BREAKDOWN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("visual_fullscreen_mode_details_${spec.archetype}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullscreenStageViewport(
    spec: VisualSpec,
    step: VisualStep,
    safeIndex: Int,
    sceneProgress: Float,
    isPlaying: Boolean,
    speed: PlaybackSpeed,
    renderMode: VisualRenderMode,
    selectedSandboxIndex: Int?,
    stepPalette: CinemaPalette,
    onCanvasUnavailable: () -> Unit,
    onSelectSandbox: (Int?) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (renderMode) {
            VisualRenderMode.INTERACTIVE_CANVAS -> {
                ArtifactWebStage(
                    spec = spec,
                    activeStepIndex = safeIndex,
                    isPlaying = isPlaying,
                    speedMultiplier = 1f / speed.durationFactor,
                    stageHeight = null, // Dynamic exact viewport fit!
                    onUnavailable = onCanvasUnavailable,
                    modifier = Modifier.fillMaxSize()
                )
            }

            VisualRenderMode.NATIVE_ACTOR_2D -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTogglePlayPause() }
                        .drawBehind {
                            drawCinemaStageBackdrop(
                                accentColor = stepPalette.accent,
                                pulse = sceneProgress
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    NativeActorStage(
                        step = step,
                        t = sceneProgress,
                        sandboxModes = spec.sandboxModes,
                        selectedSandboxIndex = selectedSandboxIndex,
                        onSelectSandbox = onSelectSandbox,
                        stageHeight = null, // Dynamic exact viewport fit!
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            VisualRenderMode.DATA_BREAKDOWN -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTogglePlayPause() }
                        .drawBehind {
                            drawCinemaStageBackdrop(
                                accentColor = stepPalette.accent,
                                pulse = sceneProgress
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate850.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, Slate700)
                            ) {
                                Text(
                                    text = step.label.ifBlank { tr("Сцена ${step.stepNo}", "Scene ${step.stepNo}") },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            if (!step.metricBadge.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = stepPalette.container,
                                    border = BorderStroke(1.dp, stepPalette.border)
                                ) {
                                    Text(
                                        text = step.metricBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stepPalette.onContainerText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        when (spec.archetype) {
                            "swimlane_race" -> SwimlaneCinemaStage(lanes = step.lanes, t = sceneProgress)
                            "grid_xray" -> GridXrayCinemaStage(columns = step.columns, rows = step.rows, t = sceneProgress)
                            "pipeline_flow" -> PipelineCinemaStage(nodes = step.nodes, t = sceneProgress)
                            "bar_delta" -> BarDeltaCinemaStage(bars = step.bars, t = sceneProgress)
                            "ledger_split" -> LedgerSplitCinemaStage(buckets = step.buckets, t = sceneProgress)
                            else -> NativeActorStage(step = step, t = sceneProgress)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenSubtitleCard(
    safeIndex: Int,
    caption: String,
    sceneProgress: Float,
    stepPalette: CinemaPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = safeIndex to caption,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
        label = "fullscreen_subtitle_bar",
        modifier = modifier
    ) { (_, captionText) ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = stepPalette.container.copy(alpha = 0.38f),
            border = BorderStroke(1.dp, stepPalette.border.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Subtitles,
                        contentDescription = null,
                        tint = stepPalette.onContainerText,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = captionText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (compact) 13.sp else 14.sp,
                            lineHeight = if (compact) 18.sp else 19.5.sp
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .drawBehind {
                            drawRect(color = Slate700.copy(alpha = 0.45f))
                            drawRect(
                                color = stepPalette.accent,
                                size = Size(size.width * sceneProgress, size.height)
                            )
                        }
                )
            }
        }
    }
}

@Composable
private fun FullscreenControlDock(
    spec: VisualSpec,
    isPlaying: Boolean,
    isAtEndPaused: Boolean,
    voiceEnabled: Boolean,
    musicEnabled: Boolean,
    speed: PlaybackSpeed,
    onTogglePlayPause: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleMusic: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isPlaying) SkyContainer else EmeraldContainer,
            border = BorderStroke(
                1.dp,
                if (isPlaying) Sky400.copy(alpha = 0.75f) else Emerald400.copy(alpha = 0.75f)
            ),
            modifier = Modifier
                .weight(1.15f)
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onTogglePlayPause() }
                .testTag("visual_fullscreen_play_${spec.archetype}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = when {
                        isPlaying -> Icons.Filled.Pause
                        isAtEndPaused -> Icons.Filled.Replay
                        else -> Icons.Filled.PlayArrow
                    },
                    contentDescription = if (isPlaying) tr("Пауза", "Pause") else tr("Відтворити", "Play"),
                    tint = if (isPlaying) Sky300 else Emerald400,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        isPlaying -> tr("Пауза", "Pause")
                        isAtEndPaused -> tr("Знову", "Replay")
                        else -> tr("Грати", "Play")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPlaying) Sky300 else Emerald400,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (voiceEnabled) EmeraldContainer else Slate850,
            border = BorderStroke(
                1.dp,
                if (voiceEnabled) Emerald400.copy(alpha = 0.75f) else Slate700
            ),
            modifier = Modifier
                .weight(1.1f)
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleVoice() }
                .testTag("visual_fullscreen_tts_${spec.archetype}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (voiceEnabled) tr("Вимкнути озвучку", "Mute voiceover") else tr("Увімкнути озвучку", "Enable voiceover"),
                    tint = if (voiceEnabled) Emerald400 else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (voiceEnabled) tr("Озвучка", "Voice") else tr("Звук", "Muted"),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (voiceEnabled) Emerald400 else TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (musicEnabled) SkyContainer else Slate850,
            border = BorderStroke(1.dp, if (musicEnabled) Sky400.copy(alpha = 0.7f) else Slate700),
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleMusic() }
                .testTag("visual_fullscreen_music_${spec.archetype}")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    contentDescription = if (musicEnabled) tr("Вимкнути фонову музику", "Mute music") else tr("Увімкнути фонову музику", "Enable music"),
                    tint = if (musicEnabled) Sky300 else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Slate850,
            border = BorderStroke(1.dp, if (speed != PlaybackSpeed.NORMAL) Sky400.copy(alpha = 0.7f) else Slate700),
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onCycleSpeed() }
                .testTag("visual_fullscreen_speed_${spec.archetype}")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = speed.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (speed != PlaybackSpeed.NORMAL) Sky300 else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FullscreenSceneStepper(
    spec: VisualSpec,
    steps: List<VisualStep>,
    safeIndex: Int,
    onSelectScene: (Int, Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .clickable(enabled = safeIndex > 0) {
                    onSelectScene(safeIndex - 1, false)
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = tr("Попередня сцена", "Previous scene"),
                    tint = if (safeIndex > 0) TextPrimary else TextMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            steps.forEachIndexed { idx, s ->
                val isSelected = idx == safeIndex
                val pillPalette = resolveCinemaPalette(s.metricTone)
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) pillPalette.container else Slate850,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) pillPalette.accent else Slate500.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectScene(idx, false) }
                        .testTag("visual_fullscreen_step_${spec.archetype}_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) pillPalette.onContainerText else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(9.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .clickable(enabled = safeIndex < steps.lastIndex) {
                    onSelectScene(safeIndex + 1, false)
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = tr("Наступна сцена", "Next scene"),
                    tint = if (safeIndex < steps.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
