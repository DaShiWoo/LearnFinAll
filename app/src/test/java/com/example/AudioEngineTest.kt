package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AppSoundEffect
import com.example.audio.FinDataAudioEngine
import com.example.audio.MusicMood
import com.example.audio.ProceduralAmbientGenerator
import com.example.audio.ProceduralSoundSynth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioEngineTest {

    @Test
    fun allSoundEffectsSynthesizeClickFreeNonEmptyPcm() {
        for (effect in AppSoundEffect.entries) {
            val pcm = ProceduralSoundSynth.synthesizeEffect(effect)
            assertTrue("PCM for $effect must be non-empty", pcm.size >= 500)

            var maxPeak = 0
            for (s in pcm) {
                val a = abs(s.toInt())
                if (a > maxPeak) maxPeak = a
            }
            assertTrue("PCM for $effect must contain audible signal", maxPeak > 1000)
            assertTrue("PCM for $effect must not hard-clip", maxPeak <= Short.MAX_VALUE)

            // Smooth attack & release envelopes prevent digital clicks at edges
            assertTrue("Start sample for $effect should be near zero", abs(pcm.first().toInt()) < 400)
            assertTrue("End sample for $effect should be near zero", abs(pcm.last().toInt()) < 400)
        }
    }

    @Test
    fun ambientGeneratorAdaptsMoodsAndFadesCleanly() {
        val gen = ProceduralAmbientGenerator()
        val buf = ShortArray(2048)

        for (mood in MusicMood.entries) {
            gen.mood = mood
            gen.targetGain = FinDataAudioEngine.AMBIENT_NORMAL_GAIN
            // Warm up smooth gain ramp
            repeat(5) { gen.fillBuffer(buf) }
            val peak = buf.maxOf { abs(it.toInt()) }
            assertTrue("Ambient mood $mood should output warm audio", peak > 400)
        }

        // Fade smoothly to silence when targetGain is zeroed
        gen.targetGain = 0f
        repeat(16) { gen.fillBuffer(buf) }
        val tailPeak = buf.maxOf { abs(it.toInt()) }
        assertTrue("Ambient music must fade to near-silence when stopped", tailPeak < 120)
    }

    @Test
    fun audioEnginePersistsSettingsAndDucksUnderTtsAndBackground() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine1 = FinDataAudioEngine(context)

        try {
            engine1.setUiSfxEnabled(false)
            engine1.setLessonCuesEnabled(true)
            engine1.setVisualMusicEnabled(true)
            engine1.setVisualMusicState(isPlaying = true, metricTone = "rose")

            assertEquals(
                FinDataAudioEngine.AMBIENT_NORMAL_GAIN,
                engine1.computeTargetAmbientGain(),
                0.0001f
            )

            // When Ukrainian TTS speaks -> ambient music ducks smoothly
            engine1.setTtsDucking(true)
            assertEquals(
                FinDataAudioEngine.AMBIENT_DUCKED_GAIN,
                engine1.computeTargetAmbientGain(),
                0.0001f
            )
            assertTrue(FinDataAudioEngine.AMBIENT_DUCKED_GAIN < FinDataAudioEngine.AMBIENT_NORMAL_GAIN)

            // When TTS stops -> returns to normal gain
            engine1.setTtsDucking(false)
            assertEquals(
                FinDataAudioEngine.AMBIENT_NORMAL_GAIN,
                engine1.computeTargetAmbientGain(),
                0.0001f
            )

            // When app goes to background -> gain drops to 0 immediately
            engine1.onAppBackgrounded()
            assertEquals(0f, engine1.computeTargetAmbientGain(), 0.0001f)
        } finally {
            engine1.release()
        }

        // Settings survive cold restart
        val engine2 = FinDataAudioEngine(context)
        try {
            assertFalse(engine2.settings.value.uiSfxEnabled)
            assertTrue(engine2.settings.value.lessonCuesEnabled)
            assertTrue(engine2.settings.value.visualMusicEnabled)
        } finally {
            engine2.release()
        }
    }
}
