package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * All tactile UI sounds and visual-lesson attention cues in FinData Gym.
 */
enum class AppSoundEffect(val isLessonCue: Boolean) {
    // App UI & Gamification SFX
    UI_TAP(isLessonCue = false),
    TAB_SWITCH(isLessonCue = false),
    SUCCESS_XP(isLessonCue = false),
    ERROR_SOFT(isLessonCue = false),
    STREAK_FANFARE(isLessonCue = false),

    // Visual Explainer Attention Cues (Earcons)
    SCENE_SWOOSH(isLessonCue = true),
    ATTENTION_PING(isLessonCue = true),
    ALERT_PULSE(isLessonCue = true),
    INSIGHT_CHORD(isLessonCue = true)
}

/**
 * Harmonic mood for the adaptive procedural "Python / Lo-Fi Coding" background synth
 * playing softly behind visual explainers.
 */
enum class MusicMood {
    CALM_FLOW,        // Neutral / sky: chill D minor 9 / C major 9 pentatonic focus
    TENSION_ALERT,    // Rose bug/anomaly scene: subtle harmonic tension pulse
    INSIGHT_RESOLVED  // Emerald solution scene: warm resolved uplifting chords
}

/**
 * Pure deterministic 16-bit mono PCM synthesizer (zero external audio files, zero permissions).
 * Uses smooth attack/decay envelopes on every note so there are never digital clicks or pops.
 */
object ProceduralSoundSynth {
    const val SAMPLE_RATE = 24_000 // Warm, crisp, lightweight CPU & memory footprint
    private const val TWO_PI = 2.0 * PI

    /**
     * Synthesizes a short 16-bit PCM waveform for the requested [effect].
     */
    fun synthesizeEffect(effect: AppSoundEffect): ShortArray = when (effect) {
        AppSoundEffect.UI_TAP -> renderNotes(
            durationMs = 48,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 45, freqHz = 560.0, amp = 0.28, harmonic2 = 0.20, waveform = Waveform.SINE)
            )
        )

        AppSoundEffect.TAB_SWITCH -> renderNotes(
            durationMs = 68,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 34, freqHz = 440.0, amp = 0.20, harmonic2 = 0.12, waveform = Waveform.SINE),
                SynthNote(startMs = 24, durationMs = 42, freqHz = 587.33, amp = 0.22, harmonic2 = 0.15, waveform = Waveform.SINE)
            )
        )

        AppSoundEffect.SUCCESS_XP -> renderNotes(
            durationMs = 290,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 110, freqHz = 523.25, amp = 0.28, harmonic2 = 0.22, waveform = Waveform.TRIANGLE), // C5
                SynthNote(startMs = 75, durationMs = 130, freqHz = 659.25, amp = 0.30, harmonic2 = 0.22, waveform = Waveform.TRIANGLE), // E5
                SynthNote(startMs = 150, durationMs = 140, freqHz = 783.99, amp = 0.34, harmonic2 = 0.18, waveform = Waveform.SINE)     // G5
            )
        )

        AppSoundEffect.ERROR_SOFT -> renderNotes(
            durationMs = 210,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 100, freqHz = 277.18, amp = 0.28, harmonic2 = 0.10, waveform = Waveform.SINE),
                SynthNote(startMs = 80, durationMs = 125, freqHz = 207.65, amp = 0.30, harmonic2 = 0.08, waveform = Waveform.SINE)
            )
        )

        AppSoundEffect.STREAK_FANFARE -> renderNotes(
            durationMs = 470,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 130, freqHz = 523.25, amp = 0.24, harmonic2 = 0.20, waveform = Waveform.TRIANGLE),   // C5
                SynthNote(startMs = 70, durationMs = 140, freqHz = 659.25, amp = 0.26, harmonic2 = 0.20, waveform = Waveform.TRIANGLE),  // E5
                SynthNote(startMs = 140, durationMs = 150, freqHz = 783.99, amp = 0.28, harmonic2 = 0.22, waveform = Waveform.TRIANGLE), // G5
                SynthNote(startMs = 210, durationMs = 250, freqHz = 1046.50, amp = 0.32, harmonic2 = 0.15, waveform = Waveform.SINE)     // C6
            )
        )

        AppSoundEffect.SCENE_SWOOSH -> renderGlide(
            durationMs = 115,
            startFreqHz = 310.0,
            endFreqHz = 520.0,
            amp = 0.20
        )

        AppSoundEffect.ATTENTION_PING -> renderNotes(
            durationMs = 210,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 190, freqHz = 880.0, amp = 0.24, harmonic2 = 0.16, waveform = Waveform.SINE),      // A5
                SynthNote(startMs = 35, durationMs = 165, freqHz = 1318.51, amp = 0.14, harmonic2 = 0.05, waveform = Waveform.SINE)   // E6
            )
        )

        AppSoundEffect.ALERT_PULSE -> renderNotes(
            durationMs = 250,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 105, freqHz = 246.94, amp = 0.26, harmonic2 = 0.18, waveform = Waveform.TRIANGLE), // B3
                SynthNote(startMs = 0, durationMs = 105, freqHz = 349.23, amp = 0.18, harmonic2 = 0.10, waveform = Waveform.SINE),      // F4
                SynthNote(startMs = 115, durationMs = 130, freqHz = 233.08, amp = 0.28, harmonic2 = 0.16, waveform = Waveform.TRIANGLE) // Bb3
            )
        )

        AppSoundEffect.INSIGHT_CHORD -> renderNotes(
            durationMs = 340,
            notes = listOf(
                SynthNote(startMs = 0, durationMs = 320, freqHz = 349.23, amp = 0.18, harmonic2 = 0.10, waveform = Waveform.SINE),     // F4
                SynthNote(startMs = 35, durationMs = 290, freqHz = 440.00, amp = 0.18, harmonic2 = 0.10, waveform = Waveform.SINE),    // A4
                SynthNote(startMs = 70, durationMs = 260, freqHz = 523.25, amp = 0.20, harmonic2 = 0.12, waveform = Waveform.SINE),    // C5
                SynthNote(startMs = 105, durationMs = 225, freqHz = 659.25, amp = 0.22, harmonic2 = 0.10, waveform = Waveform.TRIANGLE) // E5
            )
        )
    }

    private enum class Waveform { SINE, TRIANGLE }

    private data class SynthNote(
        val startMs: Int,
        val durationMs: Int,
        val freqHz: Double,
        val amp: Double,
        val harmonic2: Double = 0.0,
        val waveform: Waveform = Waveform.SINE
    )

    private fun renderNotes(durationMs: Int, notes: List<SynthNote>): ShortArray {
        val totalSamples = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = ((SAMPLE_RATE * note.startMs) / 1000).coerceIn(0, totalSamples - 1)
            val len = ((SAMPLE_RATE * note.durationMs) / 1000).coerceAtLeast(1)
            val endIdx = (startIdx + len).coerceAtMost(totalSamples)
            val attackSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(1) // 6ms click-free attack

            for (i in startIdx until endIdx) {
                val local = i - startIdx
                val tSec = local.toDouble() / SAMPLE_RATE
                val norm = local.toDouble() / len.toDouble()

                val attack = if (local < attackSamples) local.toDouble() / attackSamples else 1.0
                val decay = exp(-4.2 * norm) * (1.0 - norm.pow(3.0))
                val env = attack * decay

                val basePhase = TWO_PI * note.freqHz * tSec
                val fund = when (note.waveform) {
                    Waveform.SINE -> sin(basePhase)
                    Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(basePhase))
                }
                val overtone = if (note.harmonic2 > 0.0) note.harmonic2 * sin(basePhase * 2.0) else 0.0
                mix[i] += (fund + overtone) * note.amp * env
            }
        }

        return floatMixToPcm16(mix)
    }

    private fun renderGlide(
        durationMs: Int,
        startFreqHz: Double,
        endFreqHz: Double,
        amp: Double
    ): ShortArray {
        val totalSamples = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        var phase = 0.0

        for (i in 0 until totalSamples) {
            val norm = i.toDouble() / totalSamples.toDouble()
            val freq = startFreqHz + (endFreqHz - startFreqHz) * norm
            phase += TWO_PI * freq / SAMPLE_RATE
            val env = sin(PI * norm).pow(1.4) // Smooth bell envelope: exact 0 at start & end
            mix[i] = (sin(phase) + 0.15 * sin(phase * 2.0)) * amp * env
        }
        return floatMixToPcm16(mix)
    }

    private fun floatMixToPcm16(mix: DoubleArray): ShortArray {
        val out = ShortArray(mix.size)
        for (i in mix.indices) {
            // Soft tanh limiter prevents digital clipping on overlapping chords
            val limited = kotlin.math.tanh(mix[i])
            out[i] = (limited * Short.MAX_VALUE * 0.92).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }
}

/**
 * Continuous zero-allocation procedural "Python / Coding Lo-Fi" ambient synth generator.
 * Produces warm pentatonic chords, soft sub-bass, and gentle Rhodes-like pluck arpeggios
 * (~84 BPM) that dynamically adapt to [MusicMood] and duck smoothly when Ukrainian TTS speaks.
 */
class ProceduralAmbientGenerator(
    private val sampleRate: Int = ProceduralSoundSynth.SAMPLE_RATE
) {
    private val twoPi = 2.0 * PI
    private var sampleClock: Long = 0L

    // Continuous phase accumulators prevent clicks across buffer boundaries
    private var bassPhase = 0.0
    private var padPhase1 = 0.0
    private var padPhase2 = 0.0
    private var padPhase3 = 0.0
    private var arpPhase = 0.0

    @Volatile
    var mood: MusicMood = MusicMood.CALM_FLOW

    @Volatile
    var targetGain: Float = 0.0f

    private var currentGain: Float = 0.0f

    // 84 BPM -> eighth note = ~357ms -> 1 bar (8 eighth notes) = ~2.857s
    private val eighthNoteSamples = (sampleRate * 60.0 / 84.0 / 2.0).toLong().coerceAtLeast(1L)

    // 4-bar progressions per mood: Triple(bassHz, padChordHz, arpScaleHz)
    private val calmBars = arrayOf(
        BarVoicing(146.83, doubleArrayOf(293.66, 349.23, 440.00), doubleArrayOf(587.33, 659.25, 698.46, 880.00, 698.46, 659.25, 587.33, 523.25)), // Dm9
        BarVoicing(130.81, doubleArrayOf(261.63, 329.63, 392.00), doubleArrayOf(523.25, 587.33, 659.25, 783.99, 659.25, 587.33, 523.25, 440.00)), // Cmaj9
        BarVoicing(174.61, doubleArrayOf(349.23, 440.00, 523.25), doubleArrayOf(659.25, 698.46, 880.00, 783.99, 698.46, 659.25, 587.33, 523.25)), // Fmaj7
        BarVoicing(110.00, doubleArrayOf(220.00, 261.63, 329.63), doubleArrayOf(440.00, 523.25, 587.33, 659.25, 587.33, 523.25, 440.00, 392.00))  // Am7
    )

    private val tensionBars = arrayOf(
        BarVoicing(146.83, doubleArrayOf(293.66, 349.23, 440.00), doubleArrayOf(587.33, 523.25, 440.00, 587.33, 659.25, 587.33, 440.00, 523.25)), // Dm
        BarVoicing(116.54, doubleArrayOf(233.08, 293.66, 349.23), doubleArrayOf(466.16, 523.25, 587.33, 523.25, 466.16, 440.00, 392.00, 440.00)), // Bbmaj7
        BarVoicing(98.00,  doubleArrayOf(246.94, 293.66, 349.23), doubleArrayOf(392.00, 466.16, 523.25, 587.33, 523.25, 466.16, 440.00, 392.00)), // Gm7
        BarVoicing(110.00, doubleArrayOf(220.00, 293.66, 329.63), doubleArrayOf(440.00, 523.25, 587.33, 659.25, 587.33, 523.25, 440.00, 440.00))  // A7sus4
    )

    private val insightBars = arrayOf(
        BarVoicing(174.61, doubleArrayOf(349.23, 440.00, 523.25), doubleArrayOf(659.25, 783.99, 880.00, 1046.50, 880.00, 783.99, 659.25, 587.33)), // Fmaj9
        BarVoicing(130.81, doubleArrayOf(261.63, 329.63, 392.00), doubleArrayOf(523.25, 659.25, 783.99, 987.77, 783.99, 659.25, 587.33, 523.25)),  // Cmaj9
        BarVoicing(196.00, doubleArrayOf(293.66, 392.00, 493.88), doubleArrayOf(587.33, 783.99, 880.00, 987.77, 880.00, 783.99, 659.25, 587.33)),  // G6
        BarVoicing(110.00, doubleArrayOf(261.63, 329.63, 440.00), doubleArrayOf(523.25, 659.25, 783.99, 880.00, 783.99, 659.25, 523.25, 440.00))   // Am9
    )

    private class BarVoicing(
        val bassHz: Double,
        val padHz: DoubleArray,
        val arpHz: DoubleArray
    )

    /**
     * Fills [output] with the next seamless block of 16-bit PCM ambient synth audio.
     */
    fun fillBuffer(output: ShortArray) {
        val bars = when (mood) {
            MusicMood.CALM_FLOW -> calmBars
            MusicMood.TENSION_ALERT -> tensionBars
            MusicMood.INSIGHT_RESOLVED -> insightBars
        }
        val gainStep = 0.00045f // ~90ms smooth fade/ducking glide

        for (i in output.indices) {
            val tgt = targetGain
            currentGain += (tgt - currentGain) * gainStep

            val stepIndex = (sampleClock / eighthNoteSamples)
            val barIdx = ((stepIndex / 8L) % bars.size).toInt()
            val arpIdx = (stepIndex % 8L).toInt()
            val posInStep = (sampleClock % eighthNoteSamples).toDouble() / eighthNoteSamples.toDouble()
            val posInBar = ((sampleClock % (eighthNoteSamples * 8L)).toDouble()) / (eighthNoteSamples * 8L).toDouble()

            val bar = bars[barIdx]

            // Advance continuous oscillators
            bassPhase = wrapPhase(bassPhase + twoPi * bar.bassHz / sampleRate)
            padPhase1 = wrapPhase(padPhase1 + twoPi * bar.padHz[0] / sampleRate)
            padPhase2 = wrapPhase(padPhase2 + twoPi * bar.padHz[1] / sampleRate)
            padPhase3 = wrapPhase(padPhase3 + twoPi * bar.padHz[2] / sampleRate)
            arpPhase = wrapPhase(arpPhase + twoPi * bar.arpHz[arpIdx] / sampleRate)

            // Warm soft sub-bass pulse on beats 1 & 5
            val beatPos = (sampleClock % (eighthNoteSamples * 4L)).toDouble() / (eighthNoteSamples * 4L).toDouble()
            val bassEnv = sin(PI * beatPos.coerceIn(0.0, 1.0)).pow(0.6) * exp(-1.6 * beatPos)
            val bass = sin(bassPhase) * 0.22 * bassEnv

            // Lush mellow lo-fi chord pad (slow breath across each bar)
            val padBreath = 0.55 + 0.45 * sin(PI * posInBar)
            val pad = (sin(padPhase1) + 0.85 * sin(padPhase2) + 0.70 * sin(padPhase3)) * 0.085 * padBreath

            // Gentle Rhodes-like pentatonic pluck arpeggio (soft attack, smooth tail)
            val arpPlayable = (arpIdx != 3 && arpIdx != 7) || mood == MusicMood.TENSION_ALERT
            val arpEnv = if (arpPlayable) {
                val atk = (posInStep / 0.06).coerceAtMost(1.0)
                atk * exp(-3.4 * posInStep)
            } else {
                0.0
            }
            val arp = (sin(arpPhase) + 0.16 * sin(arpPhase * 2.0)) * 0.13 * arpEnv

            val sample = kotlin.math.tanh((bass + pad + arp) * currentGain.toDouble())
            output[i] = (sample * Short.MAX_VALUE * 0.85).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

            sampleClock++
        }
    }

    private fun wrapPhase(p: Double): Double = if (p >= twoPi) p - twoPi else p
}
