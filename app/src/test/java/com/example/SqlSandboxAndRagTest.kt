package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FinDataDatabase
import com.example.data.mentor.AiMentorRepository
import com.example.data.mentor.Eli5Dto
import com.example.data.mentor.OneTapFsrsCardDto
import com.example.data.rag.LocalKnowledgeRag
import com.example.data.rag.UkQueryNormalizer
import com.example.data.repository.FinDataRepository
import com.example.data.sandbox.SqlSandboxDatasets
import com.example.data.sandbox.SqlSandboxEngine
import com.example.data.sandbox.TsqlDialectLinter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SqlSandboxAndRagTest {

    @Test
    fun `room v3 to v4 non-destructive migration preserves existing tables and adds v4 tables`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_3_4_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create authentic Room v3 schema manually and seed 1 lesson + 1 progress + 1 streak row
        val rawV3 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            rawV3.execSQL(
                """
                CREATE TABLE `lessons` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `module` TEXT NOT NULL,
                    `wave` INTEGER NOT NULL,
                    `orderIndex` INTEGER NOT NULL,
                    `fatigueFriendly` INTEGER NOT NULL,
                    `cognitiveLoad` INTEGER NOT NULL,
                    `isCustom` INTEGER NOT NULL,
                    `payloadJson` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            rawV3.execSQL(
                """
                CREATE TABLE `lesson_progress` (
                    `lessonId` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `repetitions` INTEGER NOT NULL,
                    `intervalDays` INTEGER NOT NULL,
                    `lastReviewedAt` INTEGER,
                    `nextReviewAt` INTEGER,
                    `lastAnswerCorrect` INTEGER,
                    `stability` REAL NOT NULL,
                    `difficulty` REAL NOT NULL,
                    `reps` INTEGER NOT NULL,
                    `lapses` INTEGER NOT NULL,
                    `fsrsState` TEXT NOT NULL,
                    `isLeech` INTEGER NOT NULL,
                    `bossRewardClaimed` INTEGER NOT NULL,
                    PRIMARY KEY(`lessonId`)
                )
                """.trimIndent()
            )
            rawV3.execSQL(
                """
                CREATE TABLE `streak_state` (
                    `id` INTEGER NOT NULL,
                    `currentStreak` INTEGER NOT NULL,
                    `bestStreak` INTEGER NOT NULL,
                    `graceDaysRemaining` INTEGER NOT NULL,
                    `maxGraceDays` INTEGER NOT NULL,
                    `lastActiveEpochDay` INTEGER,
                    `completedTodayCount` INTEGER NOT NULL,
                    `dailyGoal` INTEGER NOT NULL,
                    `todayEpochDay` INTEGER NOT NULL,
                    `freezeUsedRecently` INTEGER NOT NULL,
                    `totalXp` INTEGER NOT NULL,
                    `dailyNewCardLimit` INTEGER NOT NULL,
                    `newCardsCompletedToday` INTEGER NOT NULL,
                    `backlogModeEnabled` INTEGER NOT NULL,
                    `lastCompletedModule` TEXT,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            rawV3.execSQL(
                """
                CREATE TABLE `checked_red_flags` (
                    `flagKey` TEXT NOT NULL,
                    PRIMARY KEY(`flagKey`)
                )
                """.trimIndent()
            )

            rawV3.execSQL(
                """
                INSERT INTO lessons VALUES (
                    'custom_v3_lesson', 'Збережений урок v3', 'MS SQL', 1, 1, 1, 1, 1,
                    '{"id":"custom_v3_lesson","title":"Збережений урок v3","module":"MS SQL","tldr":"v3"}'
                )
                """.trimIndent()
            )
            rawV3.execSQL(
                """
                INSERT INTO lesson_progress VALUES (
                    'custom_v3_lesson', 'MASTERED', 4, 15, 1700000000000, 1701296000000, 1,
                    14.5, 4.2, 4, 0, 'REVIEW', 0, 0
                )
                """.trimIndent()
            )
            rawV3.execSQL(
                """
                INSERT INTO streak_state VALUES (
                    1, 12, 18, 2, 2, 20000, 2, 2, 20000, 0, 1450, 3, 1, 0, 'MS SQL'
                )
                """.trimIndent()
            )
            rawV3.version = 3
        } finally {
            rawV3.close()
        }

        // Open with Room v4 + MIGRATION_3_4 (no destructive fallback)
        val migratedDb = Room.databaseBuilder(context, FinDataDatabase::class.java, dbName)
            .addMigrations(FinDataDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val preservedLesson = migratedDb.lessonDao().getLessonById("custom_v3_lesson")
            assertNotNull("Custom v3 lesson must survive MIGRATION_3_4", preservedLesson)
            assertEquals("Збережений урок v3", preservedLesson!!.title)

            val preservedProgress = migratedDb.progressDao().getProgressById("custom_v3_lesson")
            assertNotNull("v3 progress must survive MIGRATION_3_4", preservedProgress)
            assertEquals(14.5, preservedProgress!!.stability, 1e-6)

            val preservedStreak = migratedDb.streakDao().getStreakStateOnce()
            assertNotNull("v3 streak must survive MIGRATION_3_4", preservedStreak)
            assertEquals(12, preservedStreak!!.currentStreak)
            assertEquals(1450, preservedStreak.totalXp)

            // Verify all new v4 tables work cleanly
            assertTrue(migratedDb.trackExerciseProgressDao().getAllProgressOnce().isEmpty())
            assertTrue(migratedDb.mentorMessageDao().observeBySession("s1").first().isEmpty())
            assertNull(migratedDb.verifiedSourceCacheDao().getValidByHash("missing", System.currentTimeMillis()))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `offline Ukrainian Local RAG matches surzhyk VAT and latin 1c 4026 queries accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinDataRepository(database = db, assetManager = context.assets)
            repo.initializeIfNeeded()

            val rag = LocalKnowledgeRag(db)
            // Surzhyk "НДС" should expand to ПДВ and hit ua_fin_001_vat_first_event
            val vatHits = rag.searchTopChunks("Чому НДС не сходиться?", limit = 4)
            assertTrue("Expected non-empty RAG hits for НДС query", vatHits.isNotEmpty())
            assertTrue(
                "Expected ua_fin_001_vat_first_event in top hits, got ${vatHits.map { it.sourceLessonId }}",
                vatHits.any { it.sourceLessonId == "ua_fin_001_vat_first_event" }
            )

            // Latin "1c" + "4026" should hit ua_1c_005_sql_year_offset
            val oneCHits = rag.searchTopChunks("Дати в 1c 4026", limit = 4)
            assertTrue("Expected non-empty RAG hits for 1c 4026 query", oneCHits.isNotEmpty())
            assertTrue(
                "Expected ua_1c_005_sql_year_offset in top hits, got ${oneCHits.map { it.sourceLessonId }}",
                oneCHits.any { it.sourceLessonId == "ua_1c_005_sql_year_offset" }
            )

            // Normalization strips apostrophes & FTS5 special operators safely
            val safeQuery = UkQueryNormalizer.toFts5Query("Об'єкт \"SELECT\" * 1c: ндс?")
            assertTrue(safeQuery.isNotBlank())
            assertFalse(safeQuery.contains("\""))
        } finally {
            db.close()
        }
    }

    @Test
    fun `sql sandbox enforces strict read-only guard executes 3-CTE window query and lints T-SQL`() = runBlocking {
        val sandbox = SqlSandboxEngine()

        // 1. Forbidden write / DDL / PRAGMA / multi-statement queries must be blocked before SQLite runs
        val deleteRes = sandbox.executeQuery("DELETE FROM _Document142;")
        assertFalse(deleteRes.success)
        assertNotNull(deleteRes.errorMessage)

        val multiStmtRes = sandbox.executeQuery("SELECT 1; DROP TABLE _Document142;")
        assertFalse(multiStmtRes.success)
        assertNotNull(multiStmtRes.errorMessage)

        val pragmaRes = sandbox.executeQuery("PRAGMA query_only = OFF;")
        assertFalse(pragmaRes.success)

        // 2. Authentic 3-CTE + Window Function query on ua_1c_sales returns exact net revenue = 1000000.0 on 2026-10-05
        val threeCteSql = """
            WITH clean_docs AS (
                SELECT
                    d._IDRRef AS doc_id,
                    date(d._Date_Time, '-2000 years') AS real_date,
                    d.client_edrpou,
                    ROUND(d.gross_uah / 1.2, 2) AS net_uah
                FROM _Document142 d
                LEFT JOIN dim_counterparties c
                    ON d.client_edrpou = c.edrpou
                WHERE d._Marked = 0
                  AND d._Posted = 1
                  AND COALESCE(c.is_intercompany, 0) = 0
            ),
            daily_rev AS (
                SELECT real_date, SUM(net_uah) AS day_net_uah
                FROM clean_docs
                GROUP BY real_date
            ),
            running_totals AS (
                SELECT
                    real_date,
                    day_net_uah,
                    SUM(day_net_uah) OVER (ORDER BY real_date) AS mtd_net_uah
                FROM daily_rev
            )
            SELECT real_date, day_net_uah, mtd_net_uah
            FROM running_totals
            ORDER BY real_date;
        """.trimIndent()

        val exec = sandbox.executeQuery(threeCteSql, SqlSandboxDatasets.DATASET_UA_1C_SALES)
        assertTrue("Expected 3-CTE query to succeed: ${exec.errorMessage}", exec.success)
        assertEquals(listOf("real_date", "day_net_uah", "mtd_net_uah"), exec.columns)
        val oct5Row = exec.rows.firstOrNull { it.firstOrNull() == "2026-10-05" }
        assertNotNull("Expected 2026-10-05 row in ${exec.rows}", oct5Row)
        assertEquals(1_000_000.0, oct5Row!![1].toDouble(), 0.01)

        // 3. T-SQL dialect linter detects TOP, ISNULL, DATEADD, YEAR, 0x00
        val tsqlSample = """
            SELECT TOP 10
                DATEADD(year, -2000, _Date_Time) AS dt,
                ISNULL(_Fld1234, 0) AS amt
            FROM _Document142
            WHERE _Marked = 0x00 AND YEAR(_Date_Time) = 4026
        """.trimIndent()
        val hints = TsqlDialectLinter.analyze(tsqlSample)
        val features = hints.map { it.feature }
        assertTrue(features.any { it.contains("TOP") })
        assertTrue(features.any { it.contains("ISNULL") })
        assertTrue(features.any { it.contains("DATEADD") })
        assertTrue(features.any { it.contains("YEAR") })
        assertTrue(features.any { it.contains("0x00") })
    }

    @Test
    fun `mentor cache hash is deterministic and 1-tap FSRS card saver awards 10 XP indexes RAG and detects duplicates`() = runBlocking {
        // Cache hash determinism & grounding separation
        val h1 = AiMentorRepository.buildCacheHash("Чому ПДВ = сума / 6?", grounded = true)
        val h2 = AiMentorRepository.buildCacheHash("чому  ПДВ = сума / 6?!", grounded = true)
        val h3 = AiMentorRepository.buildCacheHash("Чому ПДВ = сума / 6?", grounded = false)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinDataRepository(database = db, assetManager = context.assets)
            repo.initializeIfNeeded()

            // Duplicate check against bundled lessons
            val dupTitle = repo.findSimilarLessonTitle("ПДВ 20% і правило першої події")
            assertNotNull("Should detect existing similar VAT lesson", dupTitle)

            val xpBefore = db.streakDao().getStreakStateOnce()?.totalXp ?: 0
            val savedId = repo.saveMentorCardAsFsrsLesson(
                messageId = 0L,
                card = OneTapFsrsCardDto(
                    title = "Віконна функція SUM OVER для кумулятивного Cash Flow",
                    module = "MS SQL",
                    question = "Як порахувати накопичувальний підсумок по датах без втрати деталізації рядків?",
                    idealAnswer = "Використати SUM(amount) OVER (ORDER BY doc_date ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW).",
                    keyPoints = listOf("OVER (ORDER BY ...)", "Не згортає рядки як GROUP BY", "Спершу агрегуй у CTE"),
                    redFlag = "Накопичувальний підсумок без ORDER BY рахує загальну суму",
                    verificationPrompt = "Перевір віконну функцію OVER() на коректний ORDER BY та PARTITION BY."
                ),
                eli5 = Eli5Dto(
                    analogyTitle = "Лічильник кроків на кожному кілометрі",
                    story = "Замість того щоб стерти окремі дні, ти дописуєш поруч біжучу суму від початку місяця.",
                    oneRule = "Віконна функція рахує підсумок, зберігаючи кожен рядок таблиці."
                )
            )

            assertTrue(savedId.startsWith("mentor_card_"))
            val savedEntity = db.lessonDao().getLessonById(savedId)
            assertNotNull(savedEntity)
            assertTrue(savedEntity!!.isCustom)

            val xpAfter = db.streakDao().getStreakStateOnce()!!.totalXp
            assertEquals("1-tap FSRS card save must award +10 XP", xpBefore + 10, xpAfter)

            // Newly saved card must immediately be searchable in Local RAG
            val rag = LocalKnowledgeRag(db)
            val hits = rag.searchTopChunks("кумулятивного Cash Flow віконна функція", limit = 4)
            assertTrue(
                "Expected newly saved mentor card in RAG hits, got ${hits.map { it.sourceLessonId }}",
                hits.any { it.sourceLessonId == savedId }
            )
        } finally {
            db.close()
        }
    }
}
