package com.example.ui.visuals

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Fullscreen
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AppSoundEffect
import com.example.audio.LocalAudioEngine
import com.example.data.model.VisualSpec
import com.example.data.model.VisualStep
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

internal val SUPPORTED_VISUAL_ARCHETYPES = setOf(
    "swimlane_race",
    "grid_xray",
    "pipeline_flow",
    "bar_delta",
    "ledger_split",
    "actor_stage",
    "artifact"
)

internal enum class VisualRenderMode {
    INTERACTIVE_CANVAS, // Engine 2: Interactive SVG/HTML5 Scribing & Live Sandbox
    NATIVE_ACTOR_2D,    // Engine 1: Native 60fps Compose 2D Actor & Bezier Packet Stage
    DATA_BREAKDOWN      // Structured step-by-step metric breakdown
}

internal enum class PlaybackSpeed(val label: String, val durationFactor: Float, val ttsRate: Float) {
    SLOW("0.75×", 1.35f, 0.86f),
    NORMAL("1×", 1.0f, 1.0f),
    FAST("1.5×", 0.68f, 1.24f);

    fun next(): PlaybackSpeed = when (this) {
        NORMAL -> FAST
        FAST -> SLOW
        SLOW -> NORMAL
    }
}

/**
 * Adaptive reading duration so a commuter on the metro has enough time to watch the motion
 * AND digest the Ukrainian explanation without feeling rushed.
 */
internal fun computeSceneDurationMs(caption: String, speedMultiplier: Float = 1f): Int {
    val base = (4400 + caption.length * 34).coerceIn(5800, 9200)
    return (base * speedMultiplier).toInt().coerceIn(3200, 12500)
}

/**
 * Lazy, lifecycle-safe Ukrainian TextToSpeech narrator (zero permissions, zero API keys).
 * Only instantiated when the user explicitly toggles Voiceover ON.
 */
private class SceneNarrator(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var pendingRate: Float = 1.0f
    private var currentLanguage: AppLanguage = AppLanguage.UK
    private var activeCompletion: CompletableDeferred<Unit>? = null

    fun setLanguage(language: AppLanguage) {
        currentLanguage = language
        if (ready) {
            applyLocale(tts)
        }
    }

    private fun applyLocale(engine: TextToSpeech?) {
        if (engine == null) return
        val locale = if (currentLanguage == AppLanguage.EN) {
            Locale.US
        } else {
            Locale.Builder().setLanguage("uk").setRegion("UA").build()
        }
        val langRes = engine.setLanguage(locale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.getDefault()
        }
    }

    fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    applyLocale(engine)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            activeCompletion?.complete(Unit)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            activeCompletion?.complete(Unit)
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            activeCompletion?.complete(Unit)
                        }
                    })
                    ready = true
                    val queued = pendingText
                    if (!queued.isNullOrBlank()) {
                        pendingText = null
                        speak(queued, pendingRate)
                    }
                }
            }
        }
    }

    fun speak(text: String, rate: Float): CompletableDeferred<Unit> {
        stop()
        val deferred = CompletableDeferred<Unit>()
        activeCompletion = deferred
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isBlank()) {
            deferred.complete(Unit)
            return deferred
        }
        if (!ready) {
            pendingText = cleaned
            pendingRate = rate
            ensureInitialized()
            return deferred
        }
        runCatching {
            tts?.setSpeechRate(rate)
            val result = tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "scene_${System.nanoTime()}")
            if (result != TextToSpeech.SUCCESS) {
                deferred.complete(Unit)
            }
        }.onFailure {
            deferred.complete(Unit)
        }
        return deferred
    }

    fun stop() {
        pendingText = null
        activeCompletion?.complete(Unit)
        activeCompletion = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw.replace("✅", "")
            .replace("❌", "")
            .replace("⚠️", "")
            .replace("🛑", "")
            .replace("⚡", "")
            .replace("`", "")
            .replace("→", ", далі ")
            .replace("↔", " і ")
            .replace("≠", " не дорівнює ")
            .replace("×", " помножити на ")
            .replace("−", " мінус ")
            .replace(Regex("\\s+"), " ")
            .trim()
}

private fun hasLegacyBreakdown(spec: VisualSpec): Boolean =
    spec.archetype in setOf("swimlane_race", "grid_xray", "pipeline_flow", "bar_delta", "ledger_split") &&
        spec.steps.any {
            it.lanes.isNotEmpty() || it.rows.isNotEmpty() || it.nodes.isNotEmpty() ||
                it.bars.isNotEmpty() || it.buckets.isNotEmpty()
        }

@Composable
fun VisualExplainerPlayer(
    spec: VisualSpec,
    isFatigueMode: Boolean,
    modifier: Modifier = Modifier
) {
    val hasCustomArtifact = !spec.artifactHtml.isNullOrBlank() || !spec.artifactAsset.isNullOrBlank()
    if (spec.steps.isEmpty() && !hasCustomArtifact) return
    if (spec.archetype !in SUPPORTED_VISUAL_ARCHETYPES && !hasCustomArtifact) return

    val context = LocalContext.current
    val effectiveSteps = remember(spec) {
        if (spec.steps.isNotEmpty()) spec.steps else listOf(
            VisualStep(stepNo = 1, label = spec.title.ifBlank { "Інтерактив" }, caption = spec.subtitle.orEmpty())
        )
    }
    val totalSteps = effectiveSteps.size
    val showDataBreakdownTab = remember(spec) { hasLegacyBreakdown(spec) }

    var activeStepIndex by remember(spec.title, spec.archetype) { mutableIntStateOf(0) }
    var isPlaying by remember(spec.title, spec.archetype) { mutableStateOf(true) }
    var autoAdvance by remember(spec.title, spec.archetype) { mutableStateOf(totalSteps > 1) }
    var speed by remember(spec.title, spec.archetype, isFatigueMode) {
        mutableStateOf(if (isFatigueMode) PlaybackSpeed.SLOW else PlaybackSpeed.NORMAL)
    }
    var voiceEnabled by remember(spec.title, spec.archetype) { mutableStateOf(false) }
    var isFullscreen by remember(spec.title, spec.archetype) { mutableStateOf(false) }
    var renderMode by remember(spec.title, spec.archetype) {
        mutableStateOf(VisualRenderMode.INTERACTIVE_CANVAS)
    }
    var canvasUnavailable by remember(spec.title, spec.archetype) { mutableStateOf(false) }
    var selectedSandboxIndex by remember(spec.title, spec.archetype) { mutableStateOf<Int?>(null) }

    var sceneRestartNonce by remember(spec.title, spec.archetype) { mutableIntStateOf(0) }
    var lastStartedSceneKey by remember(spec.title, spec.archetype) { mutableStateOf(-1 to -1) }

    val sceneProgress = remember(spec.title, spec.archetype) { Animatable(0f) }
    val narrator = remember(spec.title, spec.archetype) { SceneNarrator(context) }
    val appLanguage = LocalAppLanguage.current
    val audioEngine = LocalAudioEngine.current
    val audioSettings = audioEngine?.settings?.collectAsStateWithLifecycle()?.value
    val musicEnabled = audioSettings?.visualMusicEnabled ?: false

    LaunchedEffect(narrator, appLanguage) {
        narrator.setLanguage(appLanguage)
    }

    DisposableEffect(narrator, audioEngine) {
        onDispose {
            narrator.shutdown()
            audioEngine?.setTtsDucking(false)
            audioEngine?.setVisualMusicState(isPlaying = false, metricTone = null)
        }
    }

    LaunchedEffect(voiceEnabled, isPlaying) {
        if (!voiceEnabled || !isPlaying) {
            narrator.stop()
            audioEngine?.setTtsDucking(false)
        }
    }

    val safeIndex = activeStepIndex.coerceIn(0, effectiveSteps.lastIndex)
    val baseStep = effectiveSteps[safeIndex]
    val activeStep = if (
        renderMode == VisualRenderMode.NATIVE_ACTOR_2D &&
        selectedSandboxIndex != null &&
        selectedSandboxIndex!! in spec.sandboxModes.indices
    ) {
        spec.sandboxModes[selectedSandboxIndex!!].step
    } else {
        baseStep
    }

    // Sync adaptive lo-fi coding synth with active visual scene & semantic tone
    LaunchedEffect(audioEngine, isPlaying, activeStep.metricTone, musicEnabled) {
        audioEngine?.setVisualMusicState(
            isPlaying = isPlaying,
            metricTone = activeStep.metricTone
        )
    }

    // Play synchronized attention earcon when a scene starts or changes
    LaunchedEffect(audioEngine, spec.title, safeIndex, sceneRestartNonce, selectedSandboxIndex, isPlaying) {
        if (isPlaying) {
            audioEngine?.playSceneCueForTone(activeStep.metricTone)
        }
    }

    // Deterministic Remotion-style frame clock:
    // - Scene changes / explicit replays ALWAYS snap cleanly to frame 0f before animating!
    // - Freezing pause preserves exact sceneProgress.value; resuming continues smoothly to 1f!
    // - When Voiceover is enabled, automatically ducks background music & waits for speech!
    LaunchedEffect(
        spec.title,
        spec.archetype,
        safeIndex,
        sceneRestartNonce,
        selectedSandboxIndex,
        isPlaying,
        speed,
        voiceEnabled,
        autoAdvance
    ) {
        if (!isPlaying) return@LaunchedEffect

        val currentKey = safeIndex to sceneRestartNonce
        val startFrom = if (lastStartedSceneKey != currentKey || sceneProgress.value >= 0.99f) {
            lastStartedSceneKey = currentKey
            sceneProgress.snapTo(0f)
            0f
        } else {
            sceneProgress.value.coerceIn(0f, 0.99f)
        }

        val totalMs = computeSceneDurationMs(activeStep.caption, speed.durationFactor)
        val remainingMs = ((1f - startFrom) * totalMs).toInt().coerceAtLeast(220)

        val speechDone = if (voiceEnabled && startFrom < 0.15f) {
            audioEngine?.setTtsDucking(true)
            narrator.speak("${activeStep.label}. ${activeStep.caption}", speed.ttsRate)
        } else {
            null
        }

        sceneProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
        )

        if (speechDone != null && voiceEnabled) {
            withTimeoutOrNull(8_000L) { speechDone.await() }
            audioEngine?.setTtsDucking(false)
        }

        if (autoAdvance && selectedSandboxIndex == null && safeIndex < effectiveSteps.lastIndex) {
            activeStepIndex = safeIndex + 1
            sceneRestartNonce++
        } else {
            isPlaying = false
        }
    }

    val jumpToScene: (Int, Boolean) -> Unit = { targetIdx, keepAutoAdvance ->
        val clamped = targetIdx.coerceIn(0, effectiveSteps.lastIndex)
        narrator.stop()
        selectedSandboxIndex = null
        activeStepIndex = clamped
        autoAdvance = keepAutoAdvance && totalSteps > 1
        sceneRestartNonce++
        isPlaying = true
    }

    val togglePlayPause: () -> Unit = {
        if (isPlaying) {
            isPlaying = false
            narrator.stop()
        } else {
            val atVeryEnd = safeIndex == effectiveSteps.lastIndex && sceneProgress.value >= 0.98f
            if (atVeryEnd) {
                jumpToScene(0, true)
            } else {
                autoAdvance = totalSteps > 1
                isPlaying = true
            }
        }
    }

    val toggleVoiceover: () -> Unit = {
        val next = !voiceEnabled
        voiceEnabled = next
        if (next) {
            narrator.ensureInitialized()
            if (isPlaying) {
                narrator.speak("${activeStep.label}. ${activeStep.caption}", speed.ttsRate)
            } else {
                jumpToScene(safeIndex, autoAdvance)
            }
        } else {
            narrator.stop()
        }
    }

    val effectiveMode = if (canvasUnavailable && renderMode == VisualRenderMode.INTERACTIVE_CANVAS) {
        VisualRenderMode.NATIVE_ACTOR_2D
    } else {
        renderMode
    }

    val toggleMusic: () -> Unit = {
        audioEngine?.setVisualMusicEnabled(!musicEnabled)
    }

    VisualPlayerSurface(
        spec = spec,
        steps = effectiveSteps,
        step = activeStep,
        safeIndex = safeIndex,
        totalSteps = totalSteps,
        sceneProgress = sceneProgress.value.coerceIn(0f, 1f),
        isPlaying = isPlaying,
        speed = speed,
        voiceEnabled = voiceEnabled,
        musicEnabled = musicEnabled,
        isFullscreen = false,
        suspendInlineWebView = isFullscreen,
        renderMode = effectiveMode,
        canvasAvailable = !canvasUnavailable,
        showDataBreakdownTab = showDataBreakdownTab,
        selectedSandboxIndex = selectedSandboxIndex,
        onSelectRenderMode = { mode ->
            audioEngine?.playSfx(AppSoundEffect.TAB_SWITCH)
            renderMode = mode
            sceneRestartNonce++
        },
        onCanvasUnavailable = {
            canvasUnavailable = true
            renderMode = VisualRenderMode.NATIVE_ACTOR_2D
        },
        onSelectSandbox = { idx ->
            audioEngine?.playSfx(AppSoundEffect.UI_TAP)
            selectedSandboxIndex = idx
            sceneRestartNonce++
            isPlaying = true
        },
        onTogglePlayPause = togglePlayPause,
        onCycleSpeed = {
            audioEngine?.playSfx(AppSoundEffect.UI_TAP)
            speed = speed.next()
        },
        onToggleVoice = toggleVoiceover,
        onToggleMusic = toggleMusic,
        onToggleFullscreen = {
            audioEngine?.playSfx(AppSoundEffect.UI_TAP)
            isFullscreen = true
        },
        onSelectScene = { idx, keepAuto -> jumpToScene(idx, keepAuto) },
        modifier = modifier
    )

    if (isFullscreen) {
        FullscreenTheaterDialog(
            spec = spec,
            steps = effectiveSteps,
            step = activeStep,
            safeIndex = safeIndex,
            totalSteps = totalSteps,
            sceneProgress = sceneProgress.value.coerceIn(0f, 1f),
            isPlaying = isPlaying,
            speed = speed,
            voiceEnabled = voiceEnabled,
            musicEnabled = musicEnabled,
            renderMode = effectiveMode,
            canvasAvailable = !canvasUnavailable,
            showDataBreakdownTab = showDataBreakdownTab,
            selectedSandboxIndex = selectedSandboxIndex,
            onSelectRenderMode = { mode ->
                audioEngine?.playSfx(AppSoundEffect.TAB_SWITCH)
                renderMode = mode
                sceneRestartNonce++
            },
            onCanvasUnavailable = {
                canvasUnavailable = true
                renderMode = VisualRenderMode.NATIVE_ACTOR_2D
            },
            onSelectSandbox = { idx ->
                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                selectedSandboxIndex = idx
                sceneRestartNonce++
                isPlaying = true
            },
            onTogglePlayPause = togglePlayPause,
            onCycleSpeed = {
                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                speed = speed.next()
            },
            onToggleVoice = toggleVoiceover,
            onToggleMusic = toggleMusic,
            onDismiss = {
                audioEngine?.playSfx(AppSoundEffect.UI_TAP)
                isFullscreen = false
            },
            onSelectScene = { idx, keepAuto -> jumpToScene(idx, keepAuto) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualPlayerSurface(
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
    isFullscreen: Boolean,
    suspendInlineWebView: Boolean,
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
    onToggleFullscreen: () -> Unit,
    onSelectScene: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val stepPalette = resolveCinemaPalette(step.metricTone)
    val isAtEndPaused = !isPlaying && safeIndex == steps.lastIndex && sceneProgress >= 0.98f && totalSteps > 1
    val engineTag = when (renderMode) {
        VisualRenderMode.INTERACTIVE_CANVAS -> tr("ІНТЕРАКТИВНЕ ПОЛОТНО", "INTERACTIVE CANVAS")
        VisualRenderMode.NATIVE_ACTOR_2D -> tr("2D-СЦЕНА АКТОРІВ", "2D ACTOR STAGE")
        VisualRenderMode.DATA_BREAKDOWN -> tr("РОЗБІР ДАНИХ", "DATA BREAKDOWN")
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Slate950,
        border = BorderStroke(1.3.dp, stepPalette.border.copy(alpha = 0.78f)),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!isFullscreen) Modifier.testTag("visual_explainer_${spec.archetype}") else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Stories-style Segmented Video Timeline Scrubber
            if (totalSteps > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    steps.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSelectScene(idx, true) }
                                .drawBehind {
                                    val barH = 4.5.dp.toPx()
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
                                            color = if (idx == safeIndex) stepPalette.accent else Sky400,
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

            // 2. Cinema Title + Fullscreen Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) Emerald400 else Amber400)
                        )
                        Text(
                            text = tr("$engineTag · Сцена ${safeIndex + 1}/$totalSteps", "$engineTag · Scene ${safeIndex + 1}/$totalSteps"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = spec.title,
                        style = if (isFullscreen) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleFullscreen() }
                        .testTag("visual_fullscreen_toggle_${spec.archetype}")
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.CloseFullscreen else Icons.Filled.Fullscreen,
                            contentDescription = if (isFullscreen) tr("Згорнути кіно-режим", "Exit fullscreen") else tr("Відкрити на весь екран", "Open fullscreen"),
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3. Dual-Engine Mode Switcher: Полотно (SVG Sandbox) | 2D-Сцена (Native) | Деталі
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
                            .testTag("visual_mode_canvas_${spec.archetype}")
                    )
                }
                EngineModeChip(
                    label = tr("2D-Сцена", "2D Stage"),
                    icon = Icons.Filled.Hub,
                    selected = renderMode == VisualRenderMode.NATIVE_ACTOR_2D,
                    onClick = { onSelectRenderMode(VisualRenderMode.NATIVE_ACTOR_2D) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("visual_mode_2d_${spec.archetype}")
                )
                if (showDataBreakdownTab) {
                    EngineModeChip(
                        label = tr("Цифри", "Numbers"),
                        icon = Icons.Filled.ViewAgenda,
                        selected = renderMode == VisualRenderMode.DATA_BREAKDOWN,
                        onClick = { onSelectRenderMode(VisualRenderMode.DATA_BREAKDOWN) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("visual_mode_details_${spec.archetype}")
                    )
                }
            }

            // 4. Active Motion Viewport (Interactive SVG Whiteboard OR Native 2D Actor Stage OR Breakdown)
            when (renderMode) {
                VisualRenderMode.INTERACTIVE_CANVAS -> {
                    if (suspendInlineWebView) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(352.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(CinemaStageBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("Відкрито у повноекранному кіно-режимі", "Open in fullscreen theater mode"),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                    } else {
                        ArtifactWebStage(
                            spec = spec,
                            activeStepIndex = safeIndex,
                            isPlaying = isPlaying,
                            speedMultiplier = 1f / speed.durationFactor,
                            stageHeight = if (isFullscreen) 420.dp else 352.dp,
                            onUnavailable = onCanvasUnavailable
                        )
                    }
                }

                VisualRenderMode.NATIVE_ACTOR_2D -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onTogglePlayPause() }
                            .drawBehind {
                                drawCinemaStageBackdrop(
                                    accentColor = stepPalette.accent,
                                    pulse = sceneProgress
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NativeActorStage(
                                step = step,
                                t = sceneProgress,
                                sandboxModes = spec.sandboxModes,
                                selectedSandboxIndex = selectedSandboxIndex,
                                onSelectSandbox = onSelectSandbox,
                                stageHeight = if (isFullscreen) 330.dp else 258.dp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = if (isPlaying) {
                                        tr("Тап по сцені — пауза", "Tap stage to pause")
                                    } else if (isAtEndPaused) {
                                        tr("Фінал · тап для повтору", "Finished · tap to replay")
                                    } else {
                                        tr("На паузі · тап щоб продовжити", "Paused · tap to resume")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                VisualRenderMode.DATA_BREAKDOWN -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onTogglePlayPause() }
                            .drawBehind {
                                drawCinemaStageBackdrop(
                                    accentColor = stepPalette.accent,
                                    pulse = sceneProgress
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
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

            // 5. Theater Subtitle Narration Bar ("Субтитри розбору") with synced reading hairline
            if (step.caption.isNotBlank()) {
                AnimatedContent(
                    targetState = safeIndex to step.caption,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                    label = "cinema_subtitle_bar"
                ) { (_, captionText) ->
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = stepPalette.container.copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, stepPalette.border.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Subtitles,
                                    contentDescription = null,
                                    tint = stepPalette.onContainerText,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(17.dp)
                                )
                                Text(
                                    text = captionText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = if (isFullscreen) 15.5.sp else 14.5.sp,
                                        lineHeight = if (isFullscreen) 22.sp else 21.sp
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

            // 6. Player Control Dock: Play/Pause + Ukrainian Voiceover + Speed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPlaying) SkyContainer else EmeraldContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isPlaying) Sky400.copy(alpha = 0.75f) else Emerald400.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTogglePlayPause() }
                        .testTag("visual_play_toggle_${spec.archetype}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isPlaying -> Icons.Filled.Pause
                                isAtEndPaused -> Icons.Filled.Replay
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = if (isPlaying) tr("Пауза", "Pause") else tr("Відтворити міні-відео", "Play visual"),
                            tint = if (isPlaying) Sky300 else Emerald400,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isPlaying -> tr("Пауза", "Pause")
                                isAtEndPaused -> tr("Знову", "Replay")
                                else -> tr("Грати", "Play")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPlaying) Sky300 else Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (voiceEnabled) EmeraldContainer else Slate850,
                    border = BorderStroke(
                        1.dp,
                        if (voiceEnabled) Emerald400.copy(alpha = 0.75f) else Slate700
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleVoice() }
                        .testTag("visual_tts_toggle_${spec.archetype}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (voiceEnabled) tr("Вимкнути озвучку", "Mute voiceover") else tr("Увімкнути озвучку", "Enable voiceover"),
                            tint = if (voiceEnabled) Emerald400 else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (voiceEnabled) tr("Озвучка", "Voice") else tr("Без звуку", "Muted"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (voiceEnabled) Emerald400 else TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (musicEnabled) SkyContainer else Slate850,
                    border = BorderStroke(1.dp, if (musicEnabled) Sky400.copy(alpha = 0.7f) else Slate700),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleMusic() }
                        .testTag("visual_music_toggle_${spec.archetype}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                            contentDescription = if (musicEnabled) tr("Вимкнути фонову музику", "Mute music") else tr("Увімкнути фонову музику", "Enable music"),
                            tint = if (musicEnabled) Sky300 else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, if (speed != PlaybackSpeed.NORMAL) Sky400.copy(alpha = 0.7f) else Slate700),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCycleSpeed() }
                        .testTag("visual_speed_toggle_${spec.archetype}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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

            // 7. Thumb-Zone Scene Stepper (< Prev | 1 | 2 | 3 | 4 | Next >)
            if (totalSteps > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = safeIndex > 0) {
                                onSelectScene(safeIndex - 1, false)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = tr("Попередня сцена", "Previous scene"),
                                tint = if (safeIndex > 0) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        steps.forEachIndexed { idx, s ->
                            val isSelected = idx == safeIndex
                            val pillPalette = resolveCinemaPalette(s.metricTone)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) pillPalette.container else Slate850,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) pillPalette.accent else Slate500.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectScene(idx, false) }
                                    .testTag("visual_step_btn_${spec.archetype}_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) pillPalette.onContainerText else TextSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = safeIndex < steps.lastIndex) {
                                onSelectScene(safeIndex + 1, false)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = tr("Наступна сцена", "Next scene"),
                                tint = if (safeIndex < steps.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EngineModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SkyContainer else Slate850,
        border = BorderStroke(1.dp, if (selected) Sky400 else Slate700),
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Sky300 else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Sky300 else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
