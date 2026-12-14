package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class AudioSettings(
    val uiSfxEnabled: Boolean = true,
    val lessonCuesEnabled: Boolean = true,
    val visualMusicEnabled: Boolean = true
)

val LocalAudioEngine = staticCompositionLocalOf<FinDataAudioEngine?> { null }

/**
 * 3-layer offline audio engine for FinData Gym:
 * 1. Tactile UI & gamification SFX (pre-synthesized static PCM, <15ms latency)
 * 2. Visual lesson attention cues synced with scene transitions & tones
 * 3. Adaptive procedural coding lo-fi background music with smooth TTS auto-ducking,
 *    AudioFocus compliance, and automatic pause on backgrounding.
 */
class FinDataAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val sfxCache = ConcurrentHashMap<AppSoundEffect, ShortArray>()
    private val ambientGenerator = ProceduralAmbientGenerator()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AudioSettings> = _settings.asStateFlow()

    @Volatile private var appInForeground = true
    @Volatile private var visualPlayerActive = false
    @Volatile private var ttsSpeaking = false
    @Volatile private var focusDuckedBySystem = false
    @Volatile private var hasAudioFocus = false
    @Volatile private var released = false

    private val musicRunning = AtomicBoolean(false)
    private var musicThread: Thread? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                focusDuckedBySystem = false
                stopMusicLoop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                stopMusicLoop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusDuckedBySystem = true
                updateAmbientGain()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                focusDuckedBySystem = false
                updateAmbientGain()
                ensureMusicState()
            }
        }
    }

    init {
        // Warm up pre-synthesized PCM SFX buffers asynchronously off the main thread
        scope.launch {
            AppSoundEffect.entries.forEach { effect ->
                if (!released) {
                    sfxCache[effect] = ProceduralSoundSynth.synthesizeEffect(effect)
                }
            }
        }
    }

    fun setUiSfxEnabled(enabled: Boolean) {
        updateSettings(_settings.value.copy(uiSfxEnabled = enabled))
        if (enabled) playSfx(AppSoundEffect.UI_TAP)
    }

    fun setLessonCuesEnabled(enabled: Boolean) {
        updateSettings(_settings.value.copy(lessonCuesEnabled = enabled))
        if (enabled) playSfx(AppSoundEffect.ATTENTION_PING)
    }

    fun setVisualMusicEnabled(enabled: Boolean) {
        updateSettings(_settings.value.copy(visualMusicEnabled = enabled))
        ensureMusicState()
    }

    /**
     * Triggers a short UI feedback sound or visual-lesson attention cue.
     * Respects individual channel toggles and device silent mode for UI clicks.
     */
    fun playSfx(effect: AppSoundEffect) {
        if (released || !appInForeground) return
        val current = _settings.value
        if (effect.isLessonCue && !current.lessonCuesEnabled) return
        if (!effect.isLessonCue && !current.uiSfxEnabled) return

        // Respect device silent/vibrate ringer mode for subtle UI clicks
        if (!effect.isLessonCue && audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            return
        }

        scope.launch {
            val pcm = sfxCache[effect] ?: ProceduralSoundSynth.synthesizeEffect(effect).also {
                sfxCache[effect] = it
            }
            playStaticPcm(pcm, isLessonCue = effect.isLessonCue)
        }
    }

    /**
     * Plays the matching visual attention cue for a scene's semantic tone (`rose`, `emerald`, `amber`, default).
     */
    fun playSceneCueForTone(metricTone: String?) {
        val cue = when (metricTone?.lowercase()) {
            "rose" -> AppSoundEffect.ALERT_PULSE
            "emerald" -> AppSoundEffect.INSIGHT_CHORD
            "amber" -> AppSoundEffect.ATTENTION_PING
            else -> AppSoundEffect.SCENE_SWOOSH
        }
        playSfx(cue)
    }

    /**
     * Controls the adaptive lo-fi coding synth behind animated visual explanations.
     */
    fun setVisualMusicState(isPlaying: Boolean, metricTone: String?) {
        visualPlayerActive = isPlaying
        ambientGenerator.mood = when (metricTone?.lowercase()) {
            "rose" -> MusicMood.TENSION_ALERT
            "emerald" -> MusicMood.INSIGHT_RESOLVED
            else -> MusicMood.CALM_FLOW
        }
        ensureMusicState()
    }

    /**
     * Smoothly ducks background visual music down to ~22% while Ukrainian TTS speaks.
     */
    fun setTtsDucking(speaking: Boolean) {
        ttsSpeaking = speaking
        updateAmbientGain()
    }

    fun onAppForegrounded() {
        appInForeground = true
        ensureMusicState()
    }

    fun onAppBackgrounded() {
        appInForeground = false
        stopMusicLoop()
        abandonAudioFocus()
    }

    fun release() {
        released = true
        stopMusicLoop()
        abandonAudioFocus()
        scope.cancel()
        sfxCache.clear()
    }

    internal fun computeTargetAmbientGain(): Float {
        if (!appInForeground || !visualPlayerActive || !_settings.value.visualMusicEnabled) {
            return 0f
        }
        return when {
            ttsSpeaking -> AMBIENT_DUCKED_GAIN
            focusDuckedBySystem -> AMBIENT_DUCKED_GAIN
            else -> AMBIENT_NORMAL_GAIN
        }
    }

    private fun updateAmbientGain() {
        ambientGenerator.targetGain = computeTargetAmbientGain()
    }

    private fun ensureMusicState() {
        val shouldPlay = !released &&
            appInForeground &&
            visualPlayerActive &&
            _settings.value.visualMusicEnabled

        updateAmbientGain()
        if (shouldPlay) {
            if (!musicRunning.get()) {
                if (requestMusicAudioFocus()) {
                    startMusicLoop()
                }
            }
        } else {
            stopMusicLoop()
            abandonAudioFocus()
        }
    }

    private fun requestMusicAudioFocus(): Boolean {
        val am = audioManager ?: return true
        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .setWillPauseWhenDucked(false)
                    .build()
                activeFocusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)
        hasAudioFocus = granted
        return granted
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
        hasAudioFocus = false
    }

    private fun startMusicLoop() {
        if (!musicRunning.compareAndSet(false, true)) return
        val thread = Thread({
            runCatching {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            }
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    ProceduralSoundSynth.SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(ProceduralSoundSynth.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) return@Thread
                track.play()

                val chunk = ShortArray(1024) // ~42ms low-latency reusable chunk (zero GC)
                while (musicRunning.get() && !released) {
                    ambientGenerator.fillBuffer(chunk)
                    val written = track.write(chunk, 0, chunk.size)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Gracefully degrade on headless/test devices without audio hardware
            } finally {
                musicRunning.set(false)
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
            }
        }, "FinData-AmbientSynth")
        thread.isDaemon = true
        musicThread = thread
        thread.start()
    }

    private fun stopMusicLoop() {
        ambientGenerator.targetGain = 0f
        musicRunning.set(false)
        musicThread = null
    }

    private fun playStaticPcm(pcm: ShortArray, isLessonCue: Boolean) {
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
            val usage = if (isLessonCue) {
                AudioAttributes.USAGE_MEDIA
            } else {
                AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
            }
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(ProceduralSoundSynth.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(512))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) return
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size * 1000L) / ProceduralSoundSynth.SAMPLE_RATE + 45L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Safe no-op on emulators/devices where AudioTrack cannot initialize
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun loadSettings(): AudioSettings = AudioSettings(
        uiSfxEnabled = prefs.getBoolean(KEY_UI_SFX, true),
        lessonCuesEnabled = prefs.getBoolean(KEY_LESSON_CUES, true),
        visualMusicEnabled = prefs.getBoolean(KEY_VISUAL_MUSIC, true)
    )

    private fun updateSettings(updated: AudioSettings) {
        _settings.value = updated
        prefs.edit()
            .putBoolean(KEY_UI_SFX, updated.uiSfxEnabled)
            .putBoolean(KEY_LESSON_CUES, updated.lessonCuesEnabled)
            .putBoolean(KEY_VISUAL_MUSIC, updated.visualMusicEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "findata_audio_prefs"
        private const val KEY_UI_SFX = "ui_sfx_enabled"
        private const val KEY_LESSON_CUES = "lesson_cues_enabled"
        private const val KEY_VISUAL_MUSIC = "visual_music_enabled"

        const val AMBIENT_NORMAL_GAIN = 0.28f
        const val AMBIENT_DUCKED_GAIN = 0.07f
    }
}
