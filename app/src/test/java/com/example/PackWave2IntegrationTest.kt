package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FinDataDatabase
import com.example.data.local.LessonEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.model.ExerciseTypes
import com.example.data.model.Lesson
import com.example.data.model.PacksManifest
import com.example.data.rag.LocalKnowledgeRag
import com.example.data.repository.FinDataRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PackWave2IntegrationTest {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun `manifest loads all 30 bundled lessons with valid Wave 2 DAG animations and RAG ranking`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val packsPrefs = context.getSharedPreferences("test_packs_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)
        val labsPrefs = context.getSharedPreferences("test_labs_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)

        try {
            // Verify manifest parses cleanly from real assets
            val manifestJson = context.assets.open("packs_manifest.json").bufferedReader().use { it.readText() }
            val manifest = moshi.adapter(PacksManifest::class.java).lenient().fromJson(manifestJson)
            assertNotNull("packs_manifest.json must parse", manifest)
            assertEquals(2, manifest!!.packs.size)

            val repo = FinDataRepository(
                database = db,
                assetManager = context.assets,
                labsPrefs = labsPrefs,
                packsPrefs = packsPrefs
            )
            repo.initializeIfNeeded()

            val allLessons = repo.lessonsFlow.first()
            assertEquals("Expected 5 seed + 13 wave1 + 12 wave2 = 30 lessons", 30, allLessons.size)
            assertEquals("All 30 lesson IDs must be unique", 30, allLessons.map { it.id }.toSet().size)

            // Verify SHA-256 persisted for both packs in packsPrefs after commit
            manifest.packs.forEach { pack ->
                val storedSha = packsPrefs.getString("pack_sha_${pack.packId}", null)
                assertNotNull("SHA-256 must be persisted for ${pack.packId}", storedSha)
                assertEquals(64, storedSha!!.length)
            }

            // Verify complete prerequisite DAG across all 30 lessons
            val idSet = allLessons.map { it.id }.toSet()
            allLessons.forEach { lesson ->
                lesson.prerequisites.forEach { pre ->
                    assertTrue("Lesson ${lesson.id} has missing prerequisite $pre", pre in idSet)
                    assertFalse("Lesson ${lesson.id} cannot depend on itself", pre == lesson.id)
                }
            }

            val resolved = mutableSetOf<String>()
            var changed = true
            while (changed) {
                changed = false
                for (l in allLessons) {
                    if (l.id !in resolved && l.prerequisites.all { it in resolved }) {
                        resolved.add(l.id)
                        changed = true
                    }
                }
            }
            assertEquals("Full 30-lesson prerequisite graph must be an acyclic DAG", 30, resolved.size)

            // Verify all 12 Wave 2 lessons (orderIndex 19..30)
            val wave2 = allLessons.filter { it.orderIndex in 19..30 }.sortedBy { it.orderIndex }
            assertEquals(12, wave2.size)
            assertEquals((19..30).toList(), wave2.map { it.orderIndex })

            val supportedArchetypes = setOf(
                "swimlane_race",
                "grid_xray",
                "pipeline_flow",
                "bar_delta",
                "ledger_split",
                "actor_stage"
            )

            wave2.forEach { lesson ->
                assertEquals("Wave 2 lesson ${lesson.id} must have wave == 2", 2, lesson.wave)
                assertNotNull("Missing eli5 on ${lesson.id}", lesson.eli5)
                assertNotNull("Missing free_recall on ${lesson.id}", lesson.freeRecall)
                assertEquals(
                    "Wave 2 lesson ${lesson.id} must have 3 free_recall key_points",
                    3,
                    lesson.freeRecall!!.keyPoints.size
                )

                val spec = lesson.visualSpec
                assertNotNull("Missing visual_spec on ${lesson.id}", spec)
                assertTrue("Title too long (${spec!!.title.length}) on ${lesson.id}", spec.title.length <= 44)
                assertTrue("Unsupported archetype ${spec.archetype} on ${lesson.id}", spec.archetype in supportedArchetypes)
                assertTrue("Need >= 2 animated steps on ${lesson.id}", spec.steps.size >= 2)
                spec.steps.forEachIndexed { idx, step ->
                    assertTrue(
                        "Caption too long (${step.caption.length}) in step $idx of ${lesson.id}",
                        step.caption.length <= 110
                    )
                    assertTrue(
                        "Expected animated actors in step $idx of ${lesson.id}",
                        step.actors.isNotEmpty()
                    )
                    assertTrue(
                        "Expected animated edges in step $idx of ${lesson.id}",
                        step.edges.isNotEmpty()
                    )
                    step.actors.forEach { actor ->
                        assertTrue("Actor x out of bounds in ${lesson.id}", actor.x in 0f..1f)
                        assertTrue("Actor y out of bounds in ${lesson.id}", actor.y in 0f..1f)
                    }
                }
            }

            // Boss Wave 2 invariants
            val bossW2 = wave2.first { it.id == "boss_w2_model_cvp_audit" }
            assertEquals(ExerciseTypes.BOSS_AUDIT, bossW2.exerciseType)
            assertEquals(5, bossW2.bossAuditChallenge?.items?.size)
            assertEquals(3, bossW2.bossAuditChallenge?.items?.count { it.isSabotage })

            // Verify Wave 2 FTS5 RAG ranking with UkQueryNormalizer synonyms
            val rag = LocalKnowledgeRag(db)
            val unpivotHits = rag.searchTopChunks("Як зробити анпівот широких місяців?", limit = 4)
            assertTrue("Expected non-empty RAG hits for unpivot query", unpivotHits.isNotEmpty())
            assertEquals(
                "Expected #1 = pq_019_unpivot_other_columns, got ${unpivotHits.map { it.lessonId }}",
                "pq_019_unpivot_other_columns",
                unpivotHits.first().lessonId
            )

            val rangeHits = rag.searchTopChunks("Кумулятивна сума стрибає на однакових датах", limit = 4)
            assertTrue("Expected non-empty RAG hits for ROWS vs RANGE query", rangeHits.isNotEmpty())
            assertEquals(
                "Expected #1 = sql_025_window_rows_vs_range, got ${rangeHits.map { it.lessonId }}",
                "sql_025_window_rows_vs_range",
                rangeHits.first().lessonId
            )

            val overheadHits = rag.searchTopChunks("Куди списувати 91 рахунок при простої цеху?", limit = 4)
            assertTrue("Expected non-empty RAG hits for Account 91 query", overheadHits.isNotEmpty())
            assertEquals(
                "Expected #1 = ua_fin_029_overhead_91_npbo16, got ${overheadHits.map { it.lessonId }}",
                "ua_fin_029_overhead_91_npbo16",
                overheadHits.first().lessonId
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun `safeUpsertSystemLesson preserves FSRS progress never overwrites custom cards and skips unchanged SHA`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val packsPrefs = context.getSharedPreferences("test_upsert_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)
        val labsPrefs = context.getSharedPreferences("test_upsert_labs_${System.nanoTime()}", Context.MODE_PRIVATE)

        try {
            val repo = FinDataRepository(
                database = db,
                assetManager = context.assets,
                labsPrefs = labsPrefs,
                packsPrefs = packsPrefs
            )
            repo.initializeIfNeeded()

            // 1. Seed FSRS progress on a Wave 2 system lesson
            val targetId = "pq_019_unpivot_other_columns"
            db.progressDao().upsertProgress(
                LessonProgressEntity(
                    lessonId = targetId,
                    status = "MASTERED",
                    repetitions = 5,
                    intervalDays = 21,
                    lastReviewedAt = 1_700_000_000_000L,
                    nextReviewAt = 1_701_814_400_000L,
                    lastAnswerCorrect = true,
                    stability = 19.75,
                    difficulty = 3.8,
                    reps = 5,
                    lapses = 1,
                    fsrsState = "REVIEW",
                    isLeech = false,
                    bossRewardClaimed = false
                )
            )

            // 2. Seed a custom card whose ID collides with another Wave 2 lesson
            val customCollideId = "sql_024_window_row_number_lag"
            db.lessonDao().upsertLessons(
                listOf(
                    LessonEntity(
                        id = customCollideId,
                        title = "Моя кастомна картка SQL",
                        module = "MS SQL",
                        wave = 2,
                        orderIndex = 24,
                        fatigueFriendly = true,
                        cognitiveLoad = 1,
                        isCustom = true,
                        payloadJson = """{"id":"$customCollideId","title":"Моя кастомна картка SQL","module":"MS SQL","tldr":"Custom"}"""
                    )
                )
            )

            // 3. Force a re-sync of pack_wave2_ua by changing its stored SHA-256
            val shaBefore = packsPrefs.getString("pack_sha_pack_wave2_ua", null)
            assertNotNull(shaBefore)
            packsPrefs.edit().putString("pack_sha_pack_wave2_ua", "outdated_sha_0000").commit()

            repo.initializeIfNeeded()

            // SHA-256 must be restored to current hash after re-sync
            assertEquals(shaBefore, packsPrefs.getString("pack_sha_pack_wave2_ua", null))

            // FSRS progress must be 100% preserved
            val preservedProgress = db.progressDao().getProgressById(targetId)
            assertNotNull("FSRS progress must never be wiped by system pack UPSERT", preservedProgress)
            assertEquals(19.75, preservedProgress!!.stability, 1e-6)
            assertEquals(5, preservedProgress.reps)
            assertEquals(1, preservedProgress.lapses)
            assertEquals("MASTERED", preservedProgress.status)

            // Custom card (isCustom = true) must NEVER be overwritten by safeUpsertSystemLesson
            val preservedCustom = db.lessonDao().getLessonById(customCollideId)
            assertNotNull(preservedCustom)
            assertTrue("Custom flag must remain true", preservedCustom!!.isCustom)
            assertEquals("Моя кастомна картка SQL", preservedCustom.title)

            // 4. Subsequent initializeIfNeeded() with matching SHA-256 must be a clean no-op
            val countBefore = db.lessonDao().countLessons()
            repo.initializeIfNeeded()
            assertEquals(countBefore, db.lessonDao().countLessons())
        } finally {
            db.close()
        }
    }

    @Test
    fun `wave 2 arena lab evaluators blitz pool coding tracks and rows vs range sql sandbox work`() = runBlocking {
        // 1. Arena Lab #6 evaluators
        val (rangeRows, rangeSolved) = com.example.ui.labs.evaluateWave2WindowFrame(
            useRowsFrame = false,
            includeTieBreakerId = false
        )
        assertFalse(rangeSolved)
        assertEquals(listOf(100_000, 500_000, 500_000, 800_000), rangeRows.map { it.runningTotal })

        val (rowsFixed, rowsSolved) = com.example.ui.labs.evaluateWave2WindowFrame(
            useRowsFrame = true,
            includeTieBreakerId = true
        )
        assertTrue(rowsSolved)
        assertEquals(listOf(100_000, 250_000, 500_000, 800_000), rowsFixed.map { it.runningTotal })

        val idleTrap = com.example.ui.labs.evaluateWave2Account91AndCvp(
            utilizationPct = 60,
            splitIdleTo901 = false,
            useContributionMarginForCvp = false
        )
        assertFalse(idleTrap.isSolved)
        assertEquals(0, idleTrap.expensedIdle901)
        assertEquals(400_000, idleTrap.paperProfitInflation)

        val idleFixed = com.example.ui.labs.evaluateWave2Account91AndCvp(
            utilizationPct = 60,
            splitIdleTo901 = true,
            useContributionMarginForCvp = true
        )
        assertTrue(idleFixed.isSolved)
        assertEquals(400_000, idleFixed.expensedIdle901)
        assertEquals(600_000, idleFixed.allocatedToInventory23)
        assertEquals(1_500, idleFixed.breakevenUnits)

        val (_, _, auditFail) = com.example.ui.labs.evaluateWave2ModelAudit(
            ltvUsesContributionMargin = false,
            daxUsesKeepFilters = true,
            pqUsesUnpivotOtherColumns = true
        )
        assertFalse(auditFail)
        val (ratioOk, verdictOk, auditOk) = com.example.ui.labs.evaluateWave2ModelAudit(
            ltvUsesContributionMargin = true,
            daxUsesKeepFilters = true,
            pqUsesUnpivotOtherColumns = true
        )
        assertTrue(auditOk)
        assertEquals("AUDIT_PASS", verdictOk)
        assertEquals(0.8, ratioOk, 1e-6)

        // 2. Arena Blitz Pool & Coding Tracks expanded for Wave 2
        assertEquals(24, com.example.ui.labs.BLITZ_CARD_POOL.size)
        assertEquals(3, com.example.ui.labs.WAVE2_MASTER_MISSIONS.size)
        val allTrackExercises = com.example.ui.tracks.TrackCatalog.allTracks.flatMap { it.exercises }
        assertEquals(13, allTrackExercises.size)
        val wave2TrackIds = setOf(
            "sql_lvl5_window_rows_range",
            "sql_lvl6_parsons_row_number_lag",
            "dax_lvl2_calculate_keepfilters",
            "pq_lvl2_unpivot_schema_drift",
            "excel_lvl2_cvp_unit_econ_audit"
        )
        val allIds = allTrackExercises.map { it.id }.toSet()
        wave2TrackIds.forEach { id ->
            assertTrue("Expected Wave 2 track exercise $id in TrackCatalog", id in allIds)
        }

        // 3. Live SQLite Sandbox execution on DATASET_WINDOW_DUPLICATE_DATES
        val dataset = com.example.data.sandbox.SqlSandboxDatasets.findById(
            com.example.data.sandbox.SqlSandboxDatasets.DATASET_WINDOW_DUPLICATE_DATES
        )
        assertEquals("window_duplicate_dates", dataset.id)
        val engine = com.example.data.sandbox.SqlSandboxEngine()
        val result = engine.executeQuery(
            rawSql = """
                SELECT txn_id, txn_date, amount_uah,
                       SUM(amount_uah) OVER (
                           ORDER BY txn_date, txn_id
                           ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
                       ) AS running_total
                FROM bank_ledger
                ORDER BY txn_date, txn_id;
            """.trimIndent(),
            datasetId = dataset.id
        )
        assertTrue(
            "Expected SQL Sandbox ROWS query to succeed, got error=${result.errorMessage}",
            result.success && result.errorMessage == null
        )
        assertEquals(4, result.rowCount)
        assertEquals(listOf("100000", "250000", "500000", "800000"), result.rows.map { it.last().substringBefore(".") })
    }
}

