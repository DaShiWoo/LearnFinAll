package com.example

import com.example.data.fsrs.FsrsScheduler
import com.example.data.model.ExerciseTypes
import com.example.data.model.FsrsCardState
import com.example.data.model.FsrsRating
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.seed.SeedLessons
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class FsrsAndJsonV2Test {

    private val scheduler = FsrsScheduler()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val lessonAdapter = moshi.adapter(Lesson::class.java).lenient()

    @Test
    fun `fsrs6 wave 1 retention is 0_90 and wave 2_3 is 0_87 with longer intervals`() {
        assertEquals(0.90, scheduler.desiredRetentionForWave(1), 1e-6)
        assertEquals(0.87, scheduler.desiredRetentionForWave(2), 1e-6)
        assertEquals(0.87, scheduler.desiredRetentionForWave(3), 1e-6)

        val intervalWave1 = scheduler.nextIntervalDays(stability = 10.0, desiredRetention = 0.90)
        val intervalWave2 = scheduler.nextIntervalDays(stability = 10.0, desiredRetention = 0.87)
        assertEquals(10, intervalWave1)
        assertTrue(intervalWave2 > intervalWave1)
    }

    @Test
    fun `fsrs6 marks leech when lapses reach 4`() {
        val baseTime = 1_700_000_000_000L
        val first = scheduler.schedule(null, FsrsRating.GOOD, wave = 1, nowMillis = baseTime)
        var progress = LessonProgress(
            lessonId = "test",
            stability = first.stability,
            difficulty = first.difficulty,
            reps = first.reps,
            lapses = first.lapses,
            fsrsState = first.fsrsState,
            lastReviewedAt = baseTime,
            nextReviewAt = first.nextReviewAt,
            isLeech = first.isLeech
        )
        assertFalse(progress.isLeech)

        var t = baseTime
        repeat(4) { idx ->
            t += TimeUnit.DAYS.toMillis(2)
            val res = scheduler.schedule(progress, FsrsRating.AGAIN, wave = 1, nowMillis = t)
            progress = progress.copy(
                stability = res.stability,
                difficulty = res.difficulty,
                reps = res.reps,
                lapses = res.lapses,
                fsrsState = res.fsrsState,
                lastReviewedAt = t,
                nextReviewAt = res.nextReviewAt,
                isLeech = res.isLeech
            )
            if (idx < 3) assertFalse(progress.isLeech) else assertTrue(progress.isLeech)
        }
        assertEquals(4, progress.lapses)
        assertEquals(FsrsCardState.RELEARNING, progress.fsrsState)

        // HARD preserves isLeech
        t += TimeUnit.DAYS.toMillis(1)
        val hardRes = scheduler.schedule(progress, FsrsRating.HARD, wave = 1, nowMillis = t)
        assertTrue(hardRes.isLeech)

        // GOOD repairs and clears isLeech even though lapses remain 4
        t += TimeUnit.DAYS.toMillis(1)
        val goodRes = scheduler.schedule(progress, FsrsRating.GOOD, wave = 1, nowMillis = t)
        assertFalse(goodRes.isLeech)
        assertEquals(4, goodRes.lapses)

        // EASY also clears isLeech
        val easyRes = scheduler.schedule(progress, FsrsRating.EASY, wave = 1, nowMillis = t)
        assertFalse(easyRes.isLeech)
    }

    @Test
    fun `all 5 built-in wave1 seed lessons include eli5 and free_recall`() {
        assertEquals(5, SeedLessons.wave1Lessons.size)
        SeedLessons.wave1Lessons.forEach { lesson ->
            assertNotNull("Missing eli5 for ${lesson.id}", lesson.eli5)
            assertTrue(lesson.eli5!!.analogyTitle.isNotBlank())
            assertTrue(lesson.eli5!!.story.isNotBlank())
            assertTrue(lesson.eli5!!.oneRule.isNotBlank())
            assertNotNull("Missing freeRecall for ${lesson.id}", lesson.freeRecall)
            assertTrue(lesson.freeRecall!!.question.isNotBlank())
            assertTrue(lesson.freeRecall!!.idealAnswer.isNotBlank())
            assertTrue(lesson.freeRecall!!.keyPoints.isNotEmpty())
        }
    }

    @Test
    fun `v1 json with unknown keys parses cleanly with v2 defaults`() {
        val v1Json = """
        {
          "id": "sql_legacy",
          "title": "Legacy SQL",
          "module": "MS SQL",
          "tldr": "Short summary",
          "plain_explanation": "Plain text",
          "unknown_future_field": "should be ignored",
          "ai_agent_audit": {
            "mistake_title": "Mistake",
            "mistake_description": "Desc",
            "verification_prompt": "Prompt"
          },
          "scenario_question": {
            "prompt": "Q?",
            "options": [
              {"id": "a", "text": "A", "is_correct": true, "feedback": "Ok"},
              {"id": "b", "text": "B", "is_correct": false, "feedback": "No"}
            ]
          }
        }
        """.trimIndent()

        val lesson = lessonAdapter.fromJson(v1Json)
        assertNotNull(lesson)
        assertEquals(25, lesson!!.xpReward)
        assertEquals(ExerciseTypes.SCENARIO_CHOICE, lesson.exerciseType)
        assertNull(lesson.eli5)
        assertNull(lesson.uaContextNote)
        assertNull(lesson.bugHunterChallenge)
        assertNull(lesson.bossAuditChallenge)
        assertNull(lesson.freeRecall)
    }

    @Test
    fun `v2 json with eli5 bug_hunter boss_audit and free_recall parses cleanly`() {
        val v2Json = """
        {
          "id": "sql_v2",
          "title": "V2 SQL",
          "module": "MS SQL",
          "wave": 2,
          "tldr": "Short",
          "plain_explanation": "Full",
          "xp_reward": 40,
          "exercise_type": "bug_hunter",
          "ua_context_note": "Враховуй ПДВ 20%",
          "eli5": {
            "analogy_title": "Каса",
            "story": "Проста історія",
            "one_rule": "Звіряй суму"
          },
          "bug_hunter_challenge": {
            "instruction": "Знайди баг",
            "lines": [
              {"line_no": 1, "text": "SELECT SUM(a)", "is_bug": false},
              {"line_no": 2, "text": "LEFT JOIN payments", "is_bug": true}
            ],
            "fix_explanation": "Агрегуй у CTE"
          },
          "boss_audit_challenge": {
            "report_title": "P&L Q3",
            "reported_figure": "+1.2M грн",
            "items": [
              {"id": "i1", "label": "Подвоєна виручка", "is_sabotage": true, "explanation": "Fan-out"}
            ],
            "true_figure_summary": "+600k грн"
          },
          "free_recall": {
            "question": "Чому росте SUM?",
            "ideal_answer": "Через дублікати",
            "key_points": ["CTE", "GROUP BY"]
          },
          "ai_agent_audit": {
            "mistake_title": "M",
            "mistake_description": "D",
            "verification_prompt": "P"
          }
        }
        """.trimIndent()

        val lesson = lessonAdapter.fromJson(v2Json)
        assertNotNull(lesson)
        assertEquals(40, lesson!!.xpReward)
        assertEquals(ExerciseTypes.BUG_HUNTER, lesson.exerciseType)
        assertEquals("Враховуй ПДВ 20%", lesson.uaContextNote)
        assertEquals("Каса", lesson.eli5?.analogyTitle)
        assertEquals(2, lesson.bugHunterChallenge?.lines?.size)
        assertEquals(true, lesson.bugHunterChallenge?.lines?.get(1)?.isBug)
        assertEquals("+600k грн", lesson.bossAuditChallenge?.trueFigureSummary)
        assertEquals(listOf("CTE", "GROUP BY"), lesson.freeRecall?.keyPoints)
    }

    @Test
    fun `bundled ua_lessons_v2 asset parses all 13 lessons cleanly`() {
        val assetFile = java.io.File("src/main/assets/ua_lessons_v2.json")
        assertTrue("Expected ua_lessons_v2.json asset to exist", assetFile.exists())
        val rawJson = assetFile.readText(Charsets.UTF_8)
        val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, Lesson::class.java)
        val listAdapter = moshi.adapter<List<Lesson>>(listType).lenient()
        val lessons = listAdapter.fromJson(rawJson)
        assertNotNull(lessons)
        assertEquals(13, lessons!!.size)
        assertTrue(lessons.all { it.id.isNotBlank() && it.eli5 != null && it.freeRecall != null })
        val boss = lessons.firstOrNull { it.id == "boss_w1_quarterly_audit" }
        assertNotNull(boss)
        assertEquals(ExerciseTypes.BOSS_AUDIT, boss!!.exerciseType)
        assertEquals(150, boss.xpReward)
        assertEquals(5, boss.bossAuditChallenge?.items?.size)
    }
}
