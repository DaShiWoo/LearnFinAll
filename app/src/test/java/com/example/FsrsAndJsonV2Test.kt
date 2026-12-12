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

    @Test
    fun `curriculum audit verifies DAG prerequisites playable exercises and Ukrainian domain math across all 19 lessons`() {
        val assetFile = java.io.File("src/main/assets/ua_lessons_v2.json")
        val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, Lesson::class.java)
        val listAdapter = moshi.adapter<List<Lesson>>(listType).lenient()
        val bundledLessons = listAdapter.fromJson(assetFile.readText(Charsets.UTF_8))!!
        val sampleLessons = listAdapter.fromJson(SeedLessons.sampleImportJson)!!

        val core18 = SeedLessons.wave1Lessons + bundledLessons
        assertEquals(18, core18.size)
        val all19 = core18 + sampleLessons
        assertEquals(19, all19.size)

        // 1. Unique IDs across all 19 lessons
        val uniqueIds = all19.map { it.id }.toSet()
        assertEquals("Lesson IDs must be globally unique", 19, uniqueIds.size)

        // 2. Prerequisite DAG check: every prerequisite ID in core18 exists and graph is acyclic
        val coreIdSet = core18.map { it.id }.toSet()
        core18.forEach { lesson ->
            lesson.prerequisites.forEach { preId ->
                assertTrue(
                    "Lesson ${lesson.id} references unknown prerequisite $preId",
                    preId in coreIdSet
                )
                assertFalse("Lesson ${lesson.id} cannot depend on itself", preId == lesson.id)
            }
        }

        // Verify topological reachability (no cycles in prerequisite graph)
        val resolved = mutableSetOf<String>()
        var progressMade = true
        while (progressMade) {
            progressMade = false
            for (lesson in core18) {
                if (lesson.id !in resolved && lesson.prerequisites.all { it in resolved }) {
                    resolved.add(lesson.id)
                    progressMade = true
                }
            }
        }
        assertEquals("Prerequisite graph must be a valid DAG with all 18 lessons reachable", 18, resolved.size)

        // 3. Content & Exercise structural integrity for all 19 lessons
        all19.forEach { lesson ->
            assertTrue("Blank title in ${lesson.id}", lesson.title.isNotBlank())
            assertTrue("Blank module in ${lesson.id}", lesson.module.isNotBlank())
            assertTrue("Blank tldr in ${lesson.id}", lesson.tldr.isNotBlank())
            assertTrue("Blank plainExplanation in ${lesson.id}", lesson.plainExplanation.isNotBlank())
            assertTrue("Blank numericExample in ${lesson.id}", lesson.numericExample.isNotBlank())
            assertTrue("Wave out of bounds in ${lesson.id}", lesson.wave in 1..3)
            assertTrue("CognitiveLoad out of bounds in ${lesson.id}", lesson.cognitiveLoad in 1..3)
            assertTrue("Invalid xpReward in ${lesson.id}", lesson.xpReward >= 25)

            // AI Agent Audit check
            assertTrue("Blank mistakeTitle in ${lesson.id}", lesson.aiAgentAudit.mistakeTitle.isNotBlank())
            assertTrue("Blank mistakeDescription in ${lesson.id}", lesson.aiAgentAudit.mistakeDescription.isNotBlank())
            assertTrue("Blank verificationPrompt in ${lesson.id}", lesson.aiAgentAudit.verificationPrompt.isNotBlank())
            assertTrue("Need >= 2 red flags in ${lesson.id}", lesson.aiAgentAudit.redFlags.size >= 2)

            // Scenario Question invariants when options exist
            if (lesson.scenarioQuestion.options.isNotEmpty()) {
                val opts = lesson.scenarioQuestion.options
                assertTrue("Scenario prompt blank in ${lesson.id}", lesson.scenarioQuestion.prompt.isNotBlank())
                assertTrue("Scenario needs >= 2 options in ${lesson.id}", opts.size >= 2)
                assertEquals(
                    "Scenario option IDs must be unique in ${lesson.id}",
                    opts.size,
                    opts.map { it.id }.distinct().size
                )
                assertEquals(
                    "Scenario must have exactly 1 correct option in ${lesson.id}",
                    1,
                    opts.count { it.isCorrect }
                )
                assertTrue(
                    "Scenario options must have non-blank text and feedback in ${lesson.id}",
                    opts.all { it.text.isNotBlank() && it.feedback.isNotBlank() }
                )
            }

            // Bug Hunter invariants when present
            lesson.bugHunterChallenge?.let { bug ->
                assertTrue("BugHunter instruction blank in ${lesson.id}", bug.instruction.isNotBlank())
                assertTrue("BugHunter fixExplanation blank in ${lesson.id}", bug.fixExplanation.isNotBlank())
                assertTrue("BugHunter needs >= 3 lines in ${lesson.id}", bug.lines.size >= 3)
                assertEquals(
                    "BugHunter line numbers must be 1..N in ${lesson.id}",
                    (1..bug.lines.size).toList(),
                    bug.lines.map { it.lineNo }
                )
                assertTrue("BugHunter must have at least 1 bug line in ${lesson.id}", bug.lines.any { it.isBug })
            }

            // Boss Audit invariants when present
            lesson.bossAuditChallenge?.let { boss ->
                assertTrue("BossAudit title blank in ${lesson.id}", boss.reportTitle.isNotBlank())
                assertTrue("BossAudit items empty in ${lesson.id}", boss.items.size >= 4)
                assertTrue("BossAudit needs sabotage items in ${lesson.id}", boss.items.any { it.isSabotage })
                assertTrue("BossAudit needs clean distractor items in ${lesson.id}", boss.items.any { !it.isSabotage })
            }
        }

        // 4. Verify pedagogical & mathematical truth across key Ukrainian finance/data lessons
        val byId = core18.associateBy { it.id }

        // VAT 20% First Event: 1 200 000 gross -> 200 000 VAT (1/6) & 1 000 000 net (/1.2)
        val vatLesson = byId.getValue("ua_fin_001_vat_first_event")
        assertTrue(vatLesson.numericExample.contains("200 000"))
        assertTrue(vatLesson.numericExample.contains("1 000 000"))
        assertTrue(vatLesson.plainExplanation.contains("187.1"))
        assertTrue(vatLesson.uaContextNote!!.contains("ЄРПН"))

        // TOV + FOP Consolidation: 780k external revenue - 420k true group COGS = 360k profit (120k unrealized profit in 40% stock)
        val consolLesson = byId.getValue("ua_fin_002_tov_fop_consolidation")
        assertTrue(consolLesson.numericExample.contains("360 000"))
        assertTrue(consolLesson.numericExample.contains("120 000"))

        // Boss W1 Quarterly Audit: 18.0M - 2.0M (VAT) - 3.0M (Intercompany TOV->FOP) - 1.5M (LEFT JOIN fan-out) = 11.5M
        val bossLesson = byId.getValue("boss_w1_quarterly_audit")
        val bossChallenge = bossLesson.bossAuditChallenge!!
        val sabotageIds = bossChallenge.items.filter { it.isSabotage }.map { it.id }.toSet()
        assertEquals(setOf("b1", "b3", "b4"), sabotageIds)
        assertEquals(18_000_000 - 2_000_000 - 3_000_000 - 1_500_000, 11_500_000)
        assertTrue(bossChallenge.trueFigureSummary.contains("11 500 000"))

        // FIFO vs Weighted Average: FIFO profit 28 000 vs Avg profit 24 000 (4 000 paper profit delta)
        val fifoLesson = byId.getValue("ua_fin_004_fifo_vs_avg")
        assertTrue(fifoLesson.numericExample.contains("28 000"))
        assertTrue(fifoLesson.numericExample.contains("24 000"))

        // Price-Volume-Mix: Volume −50 000 + Price +90 000 = +40 000
        val pvmLesson = byId.getValue("econ_010_price_volume_mix_inflation")
        assertTrue(pvmLesson.numericExample.contains("50 000"))
        assertTrue(pvmLesson.numericExample.contains("+90 000"))
        assertTrue(pvmLesson.numericExample.contains("+40 000"))

        // Weighted Average Margin: 14.0% true weighted margin vs 30.0% naive AVERAGE()
        val excelMarginLesson = byId.getValue("excel_016_weighted_avg_margin")
        assertTrue(excelMarginLesson.numericExample.contains("14,0%"))
        assertTrue(excelMarginLesson.numericExample.contains("30,0%"))

        // Cash Conversion Cycle: 45 + 35 - 20 = 60 days -> 6 000 000 UAH frozen at 100 000 UAH/day
        val cccLesson = byId.getValue("ua_fin_017_working_capital_ccc")
        assertTrue(cccLesson.numericExample.contains("60 днів"))
        assertTrue(cccLesson.numericExample.contains("6 000 000"))
    }

    @Test
    fun `fsrs6 stress test 2000 randomized reviews and NaN infinity fuzzing maintains strict invariants`() {
        val rng = java.util.Random(42L)
        var now = 1_700_000_000_000L
        var progress: LessonProgress? = null
        val ratings = FsrsRating.entries

        repeat(2_000) { step ->
            val wave = (step % 3) + 1
            val previews = scheduler.previewIntervals(progress, wave, now)
            val againInt = previews.getValue(FsrsRating.AGAIN)
            val hardInt = previews.getValue(FsrsRating.HARD)
            val goodInt = previews.getValue(FsrsRating.GOOD)
            val easyInt = previews.getValue(FsrsRating.EASY)

            assertEquals("AGAIN interval must always be 1 day at step $step", 1, againInt)
            assertTrue("HARD ($hardInt) must be <= GOOD ($goodInt) at step $step", hardInt in 1..goodInt)
            assertTrue("EASY ($easyInt) must be > GOOD ($goodInt) at step $step", easyInt > goodInt)
            assertTrue("Intervals must not exceed 36500 days at step $step", easyInt <= 36_500)

            val rating = ratings[rng.nextInt(ratings.size)]
            val outcome = scheduler.schedule(progress, rating, wave, now)

            assertTrue("Stability must be finite and >= 0.1 at step $step", outcome.stability.isFinite() && outcome.stability >= 0.1)
            assertTrue("Difficulty must be finite and in 1..10 at step $step", outcome.difficulty.isFinite() && outcome.difficulty in 1.0..10.0)
            assertTrue("Retrievability must be finite and in 0..1 at step $step", outcome.retrievabilityAtReview.isFinite() && outcome.retrievabilityAtReview in 0.0..1.0)
            assertTrue("Interval must be in 1..36500 at step $step", outcome.intervalDays in 1..36_500)
            assertTrue("nextReviewAt must be > now at step $step", outcome.nextReviewAt > now)

            progress = LessonProgress(
                lessonId = "stress_card",
                status = outcome.status,
                repetitions = outcome.reps,
                intervalDays = outcome.intervalDays,
                lastReviewedAt = now,
                nextReviewAt = outcome.nextReviewAt,
                stability = outcome.stability,
                difficulty = outcome.difficulty,
                reps = outcome.reps,
                lapses = outcome.lapses,
                fsrsState = outcome.fsrsState,
                isLeech = outcome.isLeech
            )

            // Mix same-day reviews (20% chance) and multi-day intervals (80% chance)
            val advanceHours = if (rng.nextInt(5) == 0) {
                rng.nextInt(12).toLong()
            } else {
                TimeUnit.DAYS.toHours(outcome.intervalDays.toLong().coerceAtMost(90L))
            }
            now += TimeUnit.HOURS.toMillis(advanceHours)
        }

        // Fuzzing with corrupt NaN / Infinity / negative / clock-skewed LessonProgress
        val corruptInputs = listOf(
            LessonProgress(
                lessonId = "nan_card",
                stability = Double.NaN,
                difficulty = Double.NaN,
                reps = -10,
                lapses = -5,
                fsrsState = FsrsCardState.REVIEW,
                lastReviewedAt = now + TimeUnit.DAYS.toMillis(365) // future timestamp
            ),
            LessonProgress(
                lessonId = "inf_card",
                stability = Double.POSITIVE_INFINITY,
                difficulty = Double.NEGATIVE_INFINITY,
                reps = Int.MAX_VALUE / 2,
                lapses = 3,
                fsrsState = FsrsCardState.REVIEW,
                lastReviewedAt = now - TimeUnit.DAYS.toMillis(10_000)
            )
        )

        corruptInputs.forEach { corrupt ->
            ratings.forEach { rating ->
                val out = scheduler.schedule(corrupt, rating, wave = 1, nowMillis = now)
                assertTrue(out.stability.isFinite() && out.stability >= 0.1)
                assertTrue(out.difficulty.isFinite() && out.difficulty in 1.0..10.0)
                assertTrue(out.intervalDays in 1..36_500)
                assertTrue(out.reps >= 1)
                assertTrue(out.lapses >= 0)
            }
        }
    }

    @Test
    fun `web preview index html and readme exist and contain all core modules and assets`() {
        val rootDir = if (java.io.File("index.html").exists()) java.io.File(".") else java.io.File("..")
        val indexFile = java.io.File(rootDir, "index.html")
        val readmeFile = java.io.File(rootDir, "README.md")
        assertTrue("index.html must exist in repository root", indexFile.exists())
        assertTrue("README.md must exist in repository root", readmeFile.exists())

        val html = indexFile.readText()
        assertTrue(html.contains("./app/src/main/assets/ua_lessons_v2.json"))
        SeedLessons.wave1Lessons.forEach { lesson ->
            assertTrue("index.html must embed seed lesson ${lesson.id}", html.contains(lesson.id))
        }
        assertTrue(html.contains("renderJoinXrayArena"))
        assertTrue(html.contains("renderQueryFoldingArena"))
        assertTrue(html.contains("renderCfoArena"))
        assertTrue(html.contains("renderDaxArena"))
        assertTrue(html.contains("renderOneCDetectiveArena"))
        assertTrue(html.contains("fsrsPreviewIntervals"))

        val readme = readmeFile.readText()
        assertTrue(readme.contains("FinData Gym"))
        assertTrue(readme.contains("FSRS-6"))
        assertTrue(readme.contains("index.html"))
    }

    @Test
    fun `visual_spec v2_2 parses all 5 validated archetypes cleanly across seed and bundled lessons`() {
        val assetFile = java.io.File("src/main/assets/ua_lessons_v2.json")
        val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, Lesson::class.java)
        val listAdapter = moshi.adapter<List<Lesson>>(listType).lenient()
        val allLessons = (SeedLessons.wave1Lessons + listAdapter.fromJson(assetFile.readText(Charsets.UTF_8))!!)
            .associateBy { it.id }

        val sqlJoin = allLessons.getValue("sql_003_left_join").visualSpec
        assertNotNull(sqlJoin)
        assertEquals("grid_xray", sqlJoin!!.archetype)
        assertEquals(2, sqlJoin.steps.size)
        assertEquals(1, sqlJoin.fatigueDefaultStep)
        assertTrue(sqlJoin.steps[0].rows.isNotEmpty())

        val vat = allLessons.getValue("ua_fin_001_vat_first_event").visualSpec
        assertNotNull(vat)
        assertEquals("swimlane_race", vat!!.archetype)
        assertEquals(2, vat.steps.size)
        assertEquals(3, vat.steps[0].lanes.size)

        val consolidation = allLessons.getValue("ua_fin_002_tov_fop_consolidation").visualSpec
        assertNotNull(consolidation)
        assertEquals("ledger_split", consolidation!!.archetype)
        assertEquals(2, consolidation.steps.size)
        assertTrue(consolidation.steps[0].buckets.isNotEmpty())

        val folding = allLessons.getValue("ua_pq_006_edrpou_query_folding").visualSpec
        assertNotNull(folding)
        assertEquals("pipeline_flow", folding!!.archetype)
        assertEquals(2, folding.steps.size)
        assertEquals(3, folding.steps[0].nodes.size)

        val fifo = allLessons.getValue("ua_fin_004_fifo_vs_avg").visualSpec
        assertNotNull(fifo)
        assertEquals("bar_delta", fifo!!.archetype)
        assertEquals(1, fifo.steps.size)
        assertEquals(2, fifo.steps[0].bars.size)
        assertEquals(28000f, fifo.steps[0].bars[0].value, 0.01f)
        assertEquals(24000f, fifo.steps[0].bars[1].value, 0.01f)
    }

    @Test
    fun `visual_spec omits cleanly on legacy json and tolerates unknown future archetype and extra keys`() {
        val legacyJson = """
        {
          "id": "legacy_no_visual",
          "title": "Legacy lesson",
          "module": "MS SQL",
          "tldr": "Short summary"
        }
        """.trimIndent()
        val legacyLesson = lessonAdapter.fromJson(legacyJson)
        assertNotNull(legacyLesson)
        assertNull(legacyLesson!!.visualSpec)

        val futureJson = """
        {
          "id": "future_visual_lesson",
          "title": "Future Visual Lesson",
          "module": "Power BI",
          "tldr": "Short summary",
          "visual_spec": {
            "schema_version": 2,
            "archetype": "future_3d_cube",
            "title": "Future Hologram",
            "unknown_top_flag": true,
            "steps": [
              {
                "step_no": 1,
                "label": "Step 1",
                "caption": "Graceful fallback caption",
                "unknown_nested": [1, 2, 3]
              }
            ]
          }
        }
        """.trimIndent()
        val futureLesson = lessonAdapter.fromJson(futureJson)
        assertNotNull(futureLesson)
        assertNotNull(futureLesson!!.visualSpec)
        assertEquals("future_3d_cube", futureLesson.visualSpec!!.archetype)
        assertEquals(1, futureLesson.visualSpec!!.steps.size)
    }
}

