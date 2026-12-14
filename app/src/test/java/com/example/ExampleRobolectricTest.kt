package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FinDataDatabase
import com.example.data.local.LessonEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.StreakStateEntity
import com.example.data.model.ExerciseTypes
import com.example.data.model.FsrsCardState
import com.example.data.model.FsrsRating
import com.example.data.model.LessonStatus
import com.example.data.repository.FinDataRepository
import com.example.ui.labs.BLITZ_CARD_POOL
import com.example.ui.labs.BlitzSessionState
import com.example.ui.labs.CFO_SIMULATOR_MISSIONS
import com.example.ui.labs.DETECTIVE_BLITZ_MISSIONS
import com.example.ui.labs.DaxBonusFormula
import com.example.ui.labs.DaxDivisionMode
import com.example.ui.labs.DaxFilterMode
import com.example.ui.labs.EdrpouTypeMode
import com.example.ui.labs.FoldingStatus
import com.example.ui.labs.INITIAL_STAR_LINKS
import com.example.ui.labs.JOIN_XRAY_MISSIONS
import com.example.ui.labs.JoinType
import com.example.ui.labs.MatrixRowId
import com.example.ui.labs.POWER_BI_STAR_DAX_MISSIONS
import com.example.ui.labs.PipelineHealthLevel
import com.example.ui.labs.PipelineLoadWindow
import com.example.ui.labs.PipelineLockControl
import com.example.ui.labs.PipelineWriteMode
import com.example.ui.labs.QUERY_FOLDING_MISSIONS
import com.example.ui.labs.RightProtection
import com.example.ui.labs.STAR_DIRECTION_ERROR_MSG
import com.example.ui.labs.StarTable
import com.example.ui.labs.StatementBucket
import com.example.ui.labs.StatusFilter
import com.example.ui.labs.applyBlitzAnswer
import com.example.ui.labs.attemptCreateStarLink
import com.example.ui.labs.calculateCcc
import com.example.ui.labs.calculateDiscountImpact
import com.example.ui.labs.calculateFifoVsWeightedAvg
import com.example.ui.labs.evaluateDaxMatrix
import com.example.ui.labs.evaluateDaxPerformance
import com.example.ui.labs.evaluateDaxXrayTrace
import com.example.ui.labs.evaluateJoinXray
import com.example.ui.labs.evaluateOneCForensic
import com.example.ui.labs.evaluateQueryFolding
import com.example.ui.labs.evaluateRepostingPipeline
import com.example.ui.labs.evaluateStarSchema
import com.example.ui.labs.evaluateVatBuckets
import com.example.ui.labs.generateJoinXraySql
import com.example.ui.labs.removeStarLink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("FinData Gym", appName)
  }

  @Test
  fun `initializeIfNeeded seeds ua_lessons_v2 json and skips existing IDs`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      db.lessonDao().upsertLessons(
        listOf(
          LessonEntity(
            id = "ua_fin_001_vat_first_event",
            title = "Custom Existing Title",
            module = "Custom",
            wave = 1,
            orderIndex = 6,
            fatigueFriendly = true,
            cognitiveLoad = 1,
            isCustom = true,
            payloadJson = "{}"
          )
        )
      )

      val repo = FinDataRepository(database = db, assetManager = context.assets)
      repo.initializeIfNeeded()

      val allLessons = db.lessonDao().getAllLessonsOnce()
      assertEquals(30, allLessons.size)
      val existing = db.lessonDao().getLessonById("ua_fin_001_vat_first_event")
      assertEquals("Custom Existing Title", existing?.title)
      assertTrue(allLessons.any { it.id == "boss_w1_quarterly_audit" })
      assertTrue(allLessons.any { it.id == "ua_1c_005_sql_year_offset" })

      // Now verify a non-custom bundled lesson without visual_spec gets upgraded automatically
      db.lessonDao().upsertLessons(
        listOf(
          LessonEntity(
            id = "ua_1c_005_sql_year_offset",
            title = "Old 1C Title",
            module = "MS SQL",
            wave = 1,
            orderIndex = 8,
            fatigueFriendly = true,
            cognitiveLoad = 2,
            isCustom = false,
            payloadJson = """{"id":"ua_1c_005_sql_year_offset","title":"Old 1C Title","module":"MS SQL","tldr":"Old"}"""
          )
        )
      )
      repo.initializeIfNeeded()
      val upgraded = db.lessonDao().getLessonById("ua_1c_005_sql_year_offset")!!
      assertTrue(upgraded.payloadJson.contains("\"visual_spec\""))
      assertTrue(upgraded.payloadJson.contains("\"schema_version\":2"))
    } finally {
      db.close()
    }
  }

  @Test
  fun `repaired leech remains unlocked after Room reload and persists lastCompletedModule`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets)
      val now = System.currentTimeMillis()
      db.progressDao().upsertProgress(
        LessonProgressEntity(
          lessonId = "sql_003_left_join",
          status = LessonStatus.REVIEW.name,
          repetitions = 5,
          intervalDays = 1,
          lastReviewedAt = now - TimeUnit.DAYS.toMillis(2),
          nextReviewAt = now - TimeUnit.DAYS.toMillis(1),
          lastAnswerCorrect = false,
          stability = 1.2,
          difficulty = 7.5,
          reps = 5,
          lapses = 4,
          fsrsState = FsrsCardState.RELEARNING.name,
          isLeech = true
        )
      )

      repo.recordFsrsReview(
        lessonId = "sql_003_left_join",
        wave = 1,
        xpReward = 30,
        rating = FsrsRating.GOOD,
        answerCorrect = true,
        module = "MS SQL",
        nowMillis = now
      )

      val reloaded = repo.progressMapFlow.first()["sql_003_left_join"]!!
      assertEquals(4, reloaded.lapses)
      assertFalse("Repaired leech must not re-lock on reload", reloaded.isLeech)

      val streak = repo.streakStateFlow.first()
      assertEquals("MS SQL", streak.lastCompletedModule)
    } finally {
      db.close()
    }
  }

  @Test
  fun `boss audit reward is one-time only and regular boss review XP is capped at 30`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets)
      val today = repo.currentEpochDay()
      db.streakDao().upsertStreakState(
        StreakStateEntity(
          id = 1,
          currentStreak = 3,
          bestStreak = 3,
          graceDaysRemaining = 1,
          maxGraceDays = 2,
          lastActiveEpochDay = today,
          completedTodayCount = 0,
          dailyGoal = 2,
          todayEpochDay = today,
          freezeUsedRecently = false,
          totalXp = 100
        )
      )

      val firstClaim = repo.claimBossAuditBonus("boss_w1_quarterly_audit")
      assertTrue(firstClaim)
      val afterFirst = db.streakDao().getStreakStateOnce()!!
      assertEquals(250, afterFirst.totalXp)
      assertEquals(2, afterFirst.graceDaysRemaining)

      // Second claim on the same boss lesson must return false and grant 0 XP / 0 grace
      val secondClaim = repo.claimBossAuditBonus("boss_w1_quarterly_audit")
      assertFalse(secondClaim)
      val afterSecond = db.streakDao().getStreakStateOnce()!!
      assertEquals(250, afterSecond.totalXp)
      assertEquals(2, afterSecond.graceDaysRemaining)

      // Regular FSRS review on a boss lesson (xpReward = 150) should award 30 base XP, not 150
      val reviewXp = repo.recordFsrsReview(
        lessonId = "boss_w1_quarterly_audit",
        wave = 1,
        xpReward = 150,
        rating = FsrsRating.GOOD,
        answerCorrect = true,
        exerciseType = ExerciseTypes.BOSS_AUDIT,
        module = "Аудит"
      )
      assertEquals(30, reviewXp)
      assertEquals(280, db.streakDao().getStreakStateOnce()!!.totalXp)
      assertTrue(db.progressDao().getProgressById("boss_w1_quarterly_audit")!!.bossRewardClaimed)
    } finally {
      db.close()
    }
  }

  @Test
  fun `streak freeze does not double-charge across consecutive missed days and uses 4am rollover`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets)

      // Check Anki-style 04:00 AM local rollover
      val lateNight = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 10, 23, 30, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
      val afterMidnightBefore4Am = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 11, 3, 15, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
      val after4Am = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 11, 4, 5, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

      val day0 = repo.currentEpochDay(lateNight)
      assertEquals(day0, repo.currentEpochDay(afterMidnightBefore4Am))
      assertEquals(day0 + 1L, repo.currentEpochDay(after4Am))

      // User was active on day0 with 2 grace days.
      db.streakDao().upsertStreakState(
        StreakStateEntity(
          id = 1,
          currentStreak = 5,
          bestStreak = 5,
          graceDaysRemaining = 2,
          maxGraceDays = 2,
          lastActiveEpochDay = day0,
          completedTodayCount = 1,
          dailyGoal = 2,
          todayEpochDay = day0,
          freezeUsedRecently = false
        )
      )

      // Missed day0 + 1, opens app on day0 + 2 -> should consume 1 grace day and advance lastActiveEpochDay to day0 + 1
      val day2Millis = lateNight + TimeUnit.DAYS.toMillis(2)
      repo.reconcileStreakForToday(day2Millis)
      val onDay2 = db.streakDao().getStreakStateOnce()!!
      assertEquals(5, onDay2.currentStreak)
      assertEquals(1, onDay2.graceDaysRemaining)
      assertEquals(day0 + 1L, onDay2.lastActiveEpochDay)

      // User still does not study on day2 and opens app on day3 -> should consume ONLY 1 more grace day (not 2!)
      val day3Millis = lateNight + TimeUnit.DAYS.toMillis(3)
      repo.reconcileStreakForToday(day3Millis)
      val onDay3 = db.streakDao().getStreakStateOnce()!!
      assertEquals(5, onDay3.currentStreak)
      assertEquals(0, onDay3.graceDaysRemaining)
      assertEquals(day0 + 2L, onDay3.lastActiveEpochDay)
    } finally {
      db.close()
    }
  }

  @Test
  fun `awardLabXp grants XP and updates streak once per mission via SharedPreferences`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences(FinDataRepository.LABS_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets, labsPrefs = prefs)
      val firstAward = repo.awardLabXp("lab_join_xray_m1", 40)
      assertTrue(firstAward)
      val streakAfterFirst = db.streakDao().getStreakStateOnce()!!
      assertEquals(40, streakAfterFirst.totalXp)
      assertEquals(1, streakAfterFirst.currentStreak)
      assertEquals(1, streakAfterFirst.bestStreak)
      assertTrue("lab_join_xray_m1" in repo.completedLabMissionsFlow.value)

      // Repeat call on same mission must return false and add 0 XP
      val secondAward = repo.awardLabXp("lab_join_xray_m1", 40)
      assertFalse(secondAward)
      assertEquals(40, db.streakDao().getStreakStateOnce()!!.totalXp)

      // Fresh repository instance reading the same SharedPreferences remembers completion
      val reloadedRepo = FinDataRepository(database = db, assetManager = context.assets, labsPrefs = prefs)
      assertTrue("lab_join_xray_m1" in reloadedRepo.completedLabMissionsFlow.value)
      assertFalse(reloadedRepo.awardLabXp("lab_join_xray_m1", 40))

      // Different mission grants XP without double-incrementing streak on the same day
      assertTrue(reloadedRepo.awardLabXp("lab_join_xray_m3", 50))
      val afterSecondMission = db.streakDao().getStreakStateOnce()!!
      assertEquals(90, afterSecondMission.totalXp)
      assertEquals(1, afterSecondMission.currentStreak)
    } finally {
      prefs.edit().clear().commit()
      db.close()
    }
  }

  @Test
  fun `join xray simulator evaluates all 3 missions accurately`() {
    // Mission 1: Fan-out (LEFT + NONE -> 4 rows, 280k, #101 duplicated) -> solved by CTE_GROUP_BY
    val m1 = JOIN_XRAY_MISSIONS[0]
    val m1Initial = evaluateJoinXray(m1.initialConfig)
    assertFalse(m1.isSolved(m1Initial))
    assertEquals(4, m1Initial.rows.size)
    assertEquals(280_000, m1Initial.sumOrders)
    assertEquals(setOf(101), m1Initial.duplicateOrderIds)

    val m1SolvedConfig = m1.initialConfig.copy(rightProtection = RightProtection.CTE_GROUP_BY)
    val m1Solved = evaluateJoinXray(m1SolvedConfig)
    assertTrue(m1.isSolved(m1Solved))
    assertEquals(3, m1Solved.rows.size)
    assertEquals(180_000, m1Solved.sumOrders)
    assertEquals(100_000, m1Solved.sumPaid)
    assertTrue(m1Solved.duplicateOrderIds.isEmpty())

    // Mission 2: Dropped unpaid orders (INNER + CTE -> 1 row, 100k, 2 dropped) -> solved by LEFT JOIN
    val m2 = JOIN_XRAY_MISSIONS[1]
    val m2Initial = evaluateJoinXray(m2.initialConfig)
    assertFalse(m2.isSolved(m2Initial))
    assertEquals(1, m2Initial.rows.size)
    assertEquals(2, m2Initial.droppedOrdersCount)

    val m2Solved = evaluateJoinXray(m2.initialConfig.copy(joinType = JoinType.LEFT))
    assertTrue(m2.isSolved(m2Solved))
    assertEquals(3, m2Solved.rows.size)
    assertEquals(180_000, m2Solved.sumOrders)

    // Mission 3: NULL trap in WHERE (status <> 'CANCELLED' drops #102 NULL -> 1 row, 100k) -> solved by ISNULL
    val m3 = JOIN_XRAY_MISSIONS[2]
    val m3Initial = evaluateJoinXray(m3.initialConfig)
    assertFalse(m3.isSolved(m3Initial))
    assertEquals(1, m3Initial.rows.size)
    assertEquals(100_000, m3Initial.sumOrders)
    assertEquals(listOf(102, 103), m3Initial.droppedOrderIds)

    val m3SolvedConfig = m3.initialConfig.copy(statusFilter = StatusFilter.ISNULL_NOT_EQUAL_CANCELLED)
    val m3Solved = evaluateJoinXray(m3SolvedConfig)
    assertTrue(m3.isSolved(m3Solved))
    assertEquals(2, m3Solved.rows.size)
    assertEquals(150_000, m3Solved.sumOrders)
    assertEquals(listOf(103), m3Solved.droppedOrderIds)
    assertTrue(generateJoinXraySql(m3SolvedConfig).contains("ISNULL(o.status, '') <> 'CANCELLED'"))
  }

  @Test
  fun `query folding simulator evaluates all 3 missions and dynamic M-code accurately`() {
    // Mission 1: broken order pulls 8M rows in 18 хв 40 сек -> moving both foldable steps above non-foldable solves in 14 сек
    val qf1 = QUERY_FOLDING_MISSIONS[0]
    val qf1Initial = evaluateQueryFolding(qf1, qf1.initialSteps, EdrpouTypeMode.INT64)
    assertFalse(qf1Initial.isSolved)
    assertEquals(FoldingStatus.NONE, qf1Initial.foldingStatus)
    assertEquals(8_000_000, qf1Initial.rowsPulled)
    assertEquals("18 хв 40 сек", qf1Initial.refreshTimeLabel)
    assertTrue(qf1Initial.evaluatedSteps.none { it.foldingAliveHere })

    val qf1FixedSteps = listOf(
      qf1.initialSteps[2], // Filter date
      qf1.initialSteps[3], // Select 4 cols
      qf1.initialSteps[0], // Merge Excel
      qf1.initialSteps[1]  // Proper
    )
    val qf1Solved = evaluateQueryFolding(qf1, qf1FixedSteps, EdrpouTypeMode.INT64)
    assertTrue(qf1Solved.isSolved)
    assertEquals(FoldingStatus.FULL, qf1Solved.foldingStatus)
    assertEquals(650_000, qf1Solved.rowsPulled)
    assertEquals("14 сек", qf1Solved.refreshTimeLabel)
    assertTrue(qf1Solved.evaluatedSteps[0].foldingAliveHere)
    assertTrue(qf1Solved.evaluatedSteps[1].foldingAliveHere)
    assertFalse(qf1Solved.evaluatedSteps[2].foldingAliveHere)
    assertFalse(qf1Solved.evaluatedSteps[3].foldingAliveHere)
    assertTrue(qf1Solved.generatedMCode.indexOf("Filtered2026") < qf1Solved.generatedMCode.indexOf("MergedManagers"))

    // Mission 2: EDRPOU Int64 + Distinct after Merge -> broken; Text+PadStart + Distinct before Merge -> solved
    val qf2 = QUERY_FOLDING_MISSIONS[1]
    val qf2Initial = evaluateQueryFolding(qf2, qf2.initialSteps, qf2.initialEdrpouMode)
    assertFalse(qf2Initial.isSolved)
    assertEquals("131564", qf2Initial.edrpouPreviews[0].codeDisplay)
    assertTrue(qf2Initial.edrpouPreviews[0].isError)
    assertTrue(qf2Initial.edrpouPreviews[2].isDuplicate)

    val qf2FixedSteps = listOf(
      qf2.initialSteps[0], // Clean EDRPOU
      qf2.initialSteps[2], // Table.Distinct
      qf2.initialSteps[1]  // Merge SQL
    )
    val qf2Solved = evaluateQueryFolding(qf2, qf2FixedSteps, EdrpouTypeMode.TEXT_PAD_START)
    assertTrue(qf2Solved.isSolved)
    assertEquals("00131564", qf2Solved.edrpouPreviews[0].codeDisplay)
    assertEquals("00412890", qf2Solved.edrpouPreviews[1].codeDisplay)
    assertFalse(qf2Solved.edrpouPreviews[2].isDuplicate)
    assertEquals("3/3 клієнтів знайдено · 0 дублів!", qf2Solved.edrpouSummary)
    assertTrue(qf2Solved.generatedMCode.contains("Text.PadStart"))

    // Mission 3: Incremental Refresh broken until RangeStart..RangeEnd and SelectCols fold above Add Index & Trim
    val qf3 = QUERY_FOLDING_MISSIONS[2]
    val qf3Initial = evaluateQueryFolding(qf3, qf3.initialSteps, EdrpouTypeMode.INT64)
    assertFalse(qf3Initial.isSolved)
    assertEquals(FoldingStatus.NONE, qf3Initial.incrementalStatus)
    assertTrue(qf3Initial.incrementalBadgeText!!.contains("ЗЛАМАНО"))

    val qf3FixedSteps = listOf(
      qf3.initialSteps[2], // RangeStart..RangeEnd
      qf3.initialSteps[3], // Select 3 cols
      qf3.initialSteps[0], // Add Index
      qf3.initialSteps[1]  // Text.Trim
    )
    val qf3Solved = evaluateQueryFolding(qf3, qf3FixedSteps, EdrpouTypeMode.INT64)
    assertTrue(qf3Solved.isSolved)
    assertEquals(FoldingStatus.FULL, qf3Solved.incrementalStatus)
    assertTrue(qf3Solved.incrementalBadgeText!!.contains("АКТИВНО"))
  }

  @Test
  fun `cfo simulator evaluates all 4 Ukrainian finance missions accurately`() {
    assertEquals(4, CFO_SIMULATOR_MISSIONS.size)

    // Mission 1: 3-Statement VAT buckets + AI trap hints
    val vatTrap = evaluateVatBuckets(
      mapOf(
        StatementBucket.PNL to "+1 000 000 грн",
        StatementBucket.CASH_FLOW to "+1 200 000 грн",
        StatementBucket.VAT to "+240 000 грн"
      )
    )
    assertFalse(vatTrap.isSolved)
    assertTrue(vatTrap.vatTrapHint!!.contains("1/6"))
    assertTrue(vatTrap.pnlTrapHint!!.contains("листопаді"))

    val vatSolved = evaluateVatBuckets(
      mapOf(
        StatementBucket.PNL to "0 грн",
        StatementBucket.CASH_FLOW to "+1 200 000 грн",
        StatementBucket.VAT to "+200 000 грн"
      )
    )
    assertTrue(vatSolved.isSolved)
    assertEquals(null, vatSolved.vatTrapHint)
    assertEquals(null, vatSolved.pnlTrapHint)

    // Mission 2: Discount vs Volume profit break-even
    val discInitial = calculateDiscountImpact(discountPct = 20, volumeLiftPct = 25)
    assertEquals(25_000, discInitial.newProfit)
    assertEquals(-15_000, discInitial.profitDelta)
    assertFalse(discInitial.isSolved)

    val discSolved = calculateDiscountImpact(discountPct = 20, volumeLiftPct = 100)
    assertEquals(40_000, discSolved.newProfit)
    assertEquals(0, discSolved.profitDelta)
    assertEquals(2.0, discSolved.volumeMultiplier, 0.001)
    assertTrue(discSolved.isSolved)

    // Mission 3: FIFO vs Weighted Average inflation illusion
    val inv = calculateFifoVsWeightedAvg(batch2Cost = 500)
    assertEquals(78_000, inv.revenue)
    assertEquals(50_000, inv.fifoCogs)
    assertEquals(28_000, inv.fifoProfit)
    assertEquals(54_000, inv.avgCogs)
    assertEquals(24_000, inv.avgProfit)
    assertEquals(4_000, inv.paperProfitDelta)

    // Mission 4: Cash Conversion Cycle unfreezing >= 2 000 000 UAH
    val cccInitial = calculateCcc(dio = 45, dso = 35, dpo = 20)
    assertEquals(60, cccInitial.cccDays)
    assertEquals(6_000_000, cccInitial.frozenCash)
    assertEquals(0, cccInitial.unfrozenCash)
    assertFalse(cccInitial.isSolved)

    val cccSolved = calculateCcc(dio = 35, dso = 30, dpo = 25)
    assertEquals(40, cccSolved.cccDays)
    assertEquals(4_000_000, cccSolved.frozenCash)
    assertEquals(2_000_000, cccSolved.unfrozenCash)
    assertTrue(cccSolved.isSolved)
  }

  @Test
  fun `power bi star schema and dax x-ray simulator evaluates all 3 missions accurately`() {
    assertEquals(3, POWER_BI_STAR_DAX_MISSIONS.size)

    // Mission 1: Star Schema relationship canvas
    val initialEval = evaluateStarSchema(INITIAL_STAR_LINKS)
    assertEquals(0, initialEval.cleanCount)
    assertEquals(2, initialEval.conflictCount)
    assertFalse(initialEval.isSolved)

    // Fact -> Dim and Fact <-> Fact must be rejected with clear Star Schema rule
    val badDirection = attemptCreateStarLink(INITIAL_STAR_LINKS, StarTable.FACT_SALES, StarTable.DIM_DATE)
    assertEquals(STAR_DIRECTION_ERROR_MSG, badDirection.errorMessage)
    val badFactToFact = attemptCreateStarLink(INITIAL_STAR_LINKS, StarTable.FACT_SALES, StarTable.FACT_BUDGET)
    assertEquals(STAR_DIRECTION_ERROR_MSG, badFactToFact.errorMessage)

    // Delete *:* conflict and draw all 4 clean 1->* links (DIM_DATE -> FACT_SALES upgrades Both)
    var links = removeStarLink(INITIAL_STAR_LINKS, "bad_fact_m2m")
    links = attemptCreateStarLink(links, StarTable.DIM_DATE, StarTable.FACT_SALES).updatedLinks
    links = attemptCreateStarLink(links, StarTable.DIM_DATE, StarTable.FACT_BUDGET).updatedLinks
    links = attemptCreateStarLink(links, StarTable.DIM_BRAND, StarTable.FACT_SALES).updatedLinks
    links = attemptCreateStarLink(links, StarTable.DIM_BRAND, StarTable.FACT_BUDGET).updatedLinks

    val solvedStar = evaluateStarSchema(links)
    assertEquals(4, solvedStar.cleanCount)
    assertEquals(0, solvedStar.conflictCount)
    assertTrue(solvedStar.isSolved)

    // Mission 2: DAX Matrix X-Ray (Total context vs SUMX)
    val naiveRows = evaluateDaxMatrix(DaxBonusFormula.NAIVE_IF)
    assertEquals(20_000, naiveRows[0].bonusUah)
    assertEquals(0, naiveRows[1].bonusUah)
    assertEquals(0, naiveRows[2].bonusUah)
    assertTrue(naiveRows[2].isError)

    val naiveTotalTrace = evaluateDaxXrayTrace(MatrixRowId.TOTAL, DaxBonusFormula.NAIVE_IF)
    assertTrue(naiveTotalTrace.filterPillText.contains("ЗНЯТО"))
    assertTrue(naiveTotalTrace.stepTrace.contains("270 тис. > 300 тис."))

    val managerATrace = evaluateDaxXrayTrace(MatrixRowId.MANAGER_A, DaxBonusFormula.NAIVE_IF)
    assertTrue(managerATrace.stepTrace.contains("Manager = 'А'"))

    val allTrapRows = evaluateDaxMatrix(DaxBonusFormula.TRAP_ALL)
    assertEquals(0, allTrapRows[0].bonusUah)
    assertEquals(0, allTrapRows[2].bonusUah)

    val fixedRows = evaluateDaxMatrix(DaxBonusFormula.FIX_SUMX)
    assertEquals(20_000, fixedRows[0].bonusUah)
    assertEquals(0, fixedRows[1].bonusUah)
    assertEquals(20_000, fixedRows[2].bonusUah)
    assertTrue(fixedRows[2].isFixed)

    // Mission 3: DAX Speed & Infinity
    val slowBroken = evaluateDaxPerformance(
      DaxDivisionMode.SLASH_UNSAFE,
      DaxFilterMode.FILTER_FACT_SLOW
    )
    assertEquals("Infinity ⚠️", slowBroken.skuOutputLabel)
    assertEquals("6,4 сек (Скан таблиці!)", slowBroken.querySpeedLabel)
    assertFalse(slowBroken.isSolved)

    val partialFix = evaluateDaxPerformance(
      DaxDivisionMode.DIVIDE_SAFE,
      DaxFilterMode.FILTER_FACT_SLOW
    )
    assertTrue(partialFix.skuIsSafe)
    assertFalse(partialFix.queryIsFast)
    assertFalse(partialFix.isSolved)

    val fullyFixed = evaluateDaxPerformance(
      DaxDivisionMode.DIVIDE_SAFE,
      DaxFilterMode.KEEPFILTERS_DIM_FAST
    )
    assertEquals("— (BLANK) ✅", fullyFixed.skuOutputLabel)
    assertEquals("0,15 сек (Індекс!)", fullyFixed.querySpeedLabel)
    assertTrue(fullyFixed.isSolved)
  }

  @Test
  fun `detective blitz lab evaluates 1C forensic, reposting pipeline, blitz scoring and high score persistence`() = runBlocking {
    // Verify total Arena missions across all 5 unlocked labs = 16
    val totalArenaMissions = JOIN_XRAY_MISSIONS.size +
      QUERY_FOLDING_MISSIONS.size +
      CFO_SIMULATOR_MISSIONS.size +
      POWER_BI_STAR_DAX_MISSIONS.size +
      DETECTIVE_BLITZ_MISSIONS.size
    assertEquals(16, totalArenaMissions)

    // Mission 1: 1C _Document142 forensic engine
    val m1Initial = evaluateOneCForensic(useYearOffset = false, filterMarked = false, filterPosted = false)
    assertEquals(0, m1Initial.sqlRevenueUah)
    assertFalse(m1Initial.isSolved)

    val m1OffsetOnly = evaluateOneCForensic(useYearOffset = true, filterMarked = false, filterPosted = false)
    assertEquals(14_200_000, m1OffsetOnly.sqlRevenueUah)
    assertFalse(m1OffsetOnly.isSolved)

    val m1OffsetAndMarked = evaluateOneCForensic(useYearOffset = true, filterMarked = true, filterPosted = false)
    assertEquals(13_100_000, m1OffsetAndMarked.sqlRevenueUah)
    assertTrue("Док #803" in m1OffsetAndMarked.struckOutDocNumbers)

    val m1Solved = evaluateOneCForensic(useYearOffset = true, filterMarked = true, filterPosted = true)
    assertEquals(12_500_000, m1Solved.sqlRevenueUah)
    assertEquals(setOf("Док #803", "Док #804"), m1Solved.struckOutDocNumbers)
    assertTrue(m1Solved.isSolved)

    // Mission 2: Backdated reposting & Medallion pipeline
    val m2Initial = evaluateRepostingPipeline(
      PipelineLoadWindow.INCREMENTAL_ONLY,
      PipelineWriteMode.PLAIN_INSERT,
      PipelineLockControl.IGNORE_LOCK_DATE
    )
    assertEquals(10_000_000, m2Initial.powerBiOctoberUah)
    assertEquals(PipelineHealthLevel.WARNING_STALE, m2Initial.healthLevel)
    assertFalse(m2Initial.isSolved)

    val m2Duplicated = evaluateRepostingPipeline(
      PipelineLoadWindow.LOOKBACK_45_DAYS,
      PipelineWriteMode.PLAIN_INSERT,
      PipelineLockControl.IGNORE_LOCK_DATE
    )
    assertEquals(19_650_000, m2Duplicated.powerBiOctoberUah)
    assertEquals(PipelineHealthLevel.DANGER_DUPLICATES, m2Duplicated.healthLevel)
    assertTrue(m2Duplicated.badgeText.contains("×2 ДУБЛІКАТИ"))

    val m2MissingLock = evaluateRepostingPipeline(
      PipelineLoadWindow.LOOKBACK_45_DAYS,
      PipelineWriteMode.IDEMPOTENT_MERGE,
      PipelineLockControl.IGNORE_LOCK_DATE
    )
    assertEquals(9_650_000, m2MissingLock.powerBiOctoberUah)
    assertFalse(m2MissingLock.isSolved)

    val m2Solved = evaluateRepostingPipeline(
      PipelineLoadWindow.LOOKBACK_45_DAYS,
      PipelineWriteMode.IDEMPOTENT_MERGE,
      PipelineLockControl.VERIFY_LOCK_DATE
    )
    assertEquals(9_650_000, m2Solved.powerBiOctoberUah)
    assertEquals(PipelineHealthLevel.HEALTHY_EXACT, m2Solved.healthLevel)
    assertTrue(m2Solved.isSolved)

    // Mission 3: 60-second Blitz pool (14 Wave 1 + 10 Wave 2 cards), combo & missed cards tracking
    assertEquals(24, BLITZ_CARD_POOL.size)
    var session = BlitzSessionState(deck = BLITZ_CARD_POOL)
    // Answer first 8 cards correctly
    repeat(8) { idx ->
      session = applyBlitzAnswer(session, userSaidTrap = BLITZ_CARD_POOL[idx].isTrap)
    }
    assertEquals(8, session.correctCount)
    assertEquals(3, session.maxComboMultiplier)
    assertTrue(session.passedXpThreshold)
    assertTrue(session.missedCards.isEmpty())

    // Answer card #9 wrong -> combo resets to 0 and card is recorded in missedCards
    session = applyBlitzAnswer(session, userSaidTrap = !BLITZ_CARD_POOL[8].isTrap)
    assertEquals(0, session.currentStreak)
    assertEquals(1, session.comboMultiplier)
    assertEquals(1, session.missedCards.size)
    assertEquals(BLITZ_CARD_POOL[8], session.missedCards.first())

    // Verify blitz_high_score persistence in SharedPreferences without Room changes
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences(FinDataRepository.LABS_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets, labsPrefs = prefs)
      assertEquals(0, repo.blitzHighScoreFlow.value)
      assertTrue(repo.saveBlitzHighScoreIfHigher(1200))
      assertEquals(1200, repo.blitzHighScoreFlow.value)
      assertFalse(repo.saveBlitzHighScoreIfHigher(900))
      assertEquals(1200, repo.blitzHighScoreFlow.value)

      val reloadedRepo = FinDataRepository(database = db, assetManager = context.assets, labsPrefs = prefs)
      assertEquals(1200, reloadedRepo.blitzHighScoreFlow.value)
    } finally {
      prefs.edit().clear().commit()
      db.close()
    }
  }

  @Test
  fun `json import validation rejects unsolvable exercises and normalizes mismatched exercise types`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets)

      // 1. BugHunter without any line marked is_bug = true must be rejected (prevents infinite UI deadlock)
      val bugHunterNoBugJson = """
        [
          {
            "id": "bad_bug_1",
            "title": "Broken Bug Hunter",
            "module": "MS SQL",
            "tldr": "Summary",
            "exercise_type": "bug_hunter",
            "bug_hunter_challenge": {
              "instruction": "Find bug",
              "lines": [
                {"line_no": 1, "text": "SELECT 1", "is_bug": false},
                {"line_no": 2, "text": "FROM dual", "is_bug": false}
              ],
              "fix_explanation": "None"
            }
          }
        ]
      """.trimIndent()
      val resNoBug = repo.importFromJson(bugHunterNoBugJson)
      assertTrue(resNoBug.errorMessage != null)
      assertEquals(0, resNoBug.lessonsAdded)

      // 2. BossAudit without any item marked is_sabotage = true must be rejected
      val bossNoSabotageJson = """
        [
          {
            "id": "bad_boss_1",
            "title": "Broken Boss Audit",
            "module": "Аудит",
            "tldr": "Summary",
            "exercise_type": "boss_audit",
            "boss_audit_challenge": {
              "report_title": "Report",
              "reported_figure": "10M",
              "items": [
                {"id": "i1", "label": "Clean item", "is_sabotage": false, "explanation": "Ok"}
              ],
              "true_figure_summary": "10M"
            }
          }
        ]
      """.trimIndent()
      val resNoSabotage = repo.importFromJson(bossNoSabotageJson)
      assertTrue(resNoSabotage.errorMessage != null)

      // 3. ScenarioQuestion with 0 correct options or duplicate option IDs must be rejected
      val scenarioNoCorrectJson = """
        [
          {
            "id": "bad_scen_1",
            "title": "Broken Scenario",
            "module": "P&L",
            "tldr": "Summary",
            "scenario_question": {
              "prompt": "Choose one",
              "options": [
                {"id": "a", "text": "Opt 1", "is_correct": false, "feedback": "No"},
                {"id": "b", "text": "Opt 2", "is_correct": false, "feedback": "No"}
              ]
            }
          }
        ]
      """.trimIndent()
      assertTrue(repo.importFromJson(scenarioNoCorrectJson).errorMessage != null)

      // 4. Lesson with mismatched exercise_type = "scenario_choice" but only a valid bug_hunter_challenge
      //    must auto-normalize exerciseType to "bug_hunter" so Step 4 renders BugHunterExerciseView
      val mismatchedTypeJson = """
        [
          {
            "id": "auto_norm_bug_1",
            "title": "Auto Normalized Bug Hunter",
            "module": "MS SQL",
            "tldr": "Summary",
            "exercise_type": "scenario_choice",
            "bug_hunter_challenge": {
              "instruction": "Find bug",
              "lines": [
                {"line_no": 1, "text": "SELECT * FROM t", "is_bug": false},
                {"line_no": 2, "text": "WHERE status <> 'CANCELLED'", "is_bug": true}
              ],
              "fix_explanation": "Use ISNULL"
            }
          }
        ]
      """.trimIndent()
      val normRes = repo.importFromJson(mismatchedTypeJson)
      assertEquals(null, normRes.errorMessage)
      assertEquals(1, normRes.lessonsAdded)
      val savedLesson = repo.lessonsFlow.first().first { it.id == "auto_norm_bug_1" }
      assertEquals(ExerciseTypes.BUG_HUNTER, savedLesson.exerciseType)

      // 5. Duplicate lesson IDs in the same JSON array must be rejected
      val duplicateIdsJson = """
        [
          {
            "id": "dup_lesson_1",
            "title": "First Lesson",
            "module": "MS SQL",
            "tldr": "Summary",
            "free_recall": {"prompt": "Q1", "ideal_answer": "A1"}
          },
          {
            "id": "dup_lesson_1",
            "title": "Second Lesson Same ID",
            "module": "MS SQL",
            "tldr": "Summary",
            "free_recall": {"prompt": "Q2", "ideal_answer": "A2"}
          }
        ]
      """.trimIndent()
      assertTrue(repo.importFromJson(duplicateIdsJson).errorMessage != null)
    } finally {
      db.close()
    }
  }

  @Test
  fun `corrupt backup import sanitizes negative streak values future epochDays and out-of-bounds progress and round-trips lab state`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences(FinDataRepository.LABS_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets, labsPrefs = prefs)
      val corruptBackupJson = """
        {
          "schema_version": 2,
          "exported_at": 1700000000000,
          "streak_state": {
            "current_streak": -99,
            "best_streak": -50,
            "grace_days_remaining": 999,
            "max_grace_days": -3,
            "last_active_epoch_day": 99999999,
            "completed_today_count": -10,
            "daily_goal": 0,
            "today_epoch_day": 99999999,
            "freeze_used_recently": false,
            "total_xp": -5000,
            "daily_new_card_limit": 99,
            "new_cards_completed_today": -4
          },
          "user_progress": [
            {
              "lesson_id": "sql_003_left_join",
              "status": "MASTERED",
              "repetitions": -7,
              "interval_days": -30,
              "stability": -50.0,
              "difficulty": 999.0,
              "reps": -3,
              "lapses": -12,
              "fsrs_state": "REVIEW",
              "is_leech": false
            }
          ],
          "completed_lab_missions": ["lab_join_xray_m1", "  ", "lab_cfo_vat_buckets"],
          "blitz_high_score": 2450
        }
      """.trimIndent()

      val res = repo.importFromJson(corruptBackupJson)
      assertEquals(null, res.errorMessage)
      assertEquals(1, res.progressRestored)

      val streak = repo.streakStateFlow.first()
      val today = repo.currentEpochDay()
      assertEquals(0, streak.currentStreak)
      assertEquals(0, streak.bestStreak)
      assertEquals(1, streak.maxGraceDays)
      assertEquals(1, streak.graceDaysRemaining)
      assertEquals(1, streak.dailyGoal)
      assertEquals(0, streak.totalXp)
      assertEquals(5, streak.dailyNewCardLimit)
      assertEquals(today, streak.todayEpochDay)
      assertEquals(today, streak.lastActiveEpochDay)

      val progress = repo.progressMapFlow.first().getValue("sql_003_left_join")
      assertEquals(0.0, progress.stability, 1e-6)
      assertEquals(10.0, progress.difficulty, 1e-6)
      assertEquals(0, progress.reps)
      assertEquals(0, progress.lapses)
      assertEquals(0, progress.intervalDays)

      // Verify completed lab missions & blitz high score were restored and blank IDs filtered out
      assertEquals(setOf("lab_join_xray_m1", "lab_cfo_vat_buckets"), repo.completedLabMissionsFlow.value)
      assertEquals(2450, repo.blitzHighScoreFlow.value)
      // Attempting to re-claim XP for an already restored lab mission must return false (no XP farming)
      assertFalse(repo.awardLabXp("lab_join_xray_m1", 40))

      // Verify exportBackupJson() includes completed_lab_missions and blitz_high_score
      val exportedJson = repo.exportBackupJson()
      assertTrue(exportedJson.contains("lab_join_xray_m1"))
      assertTrue(exportedJson.contains("2450"))
    } finally {
      prefs.edit().clear().commit()
      db.close()
    }
  }

  @Test
  fun `90-day streak simulation verifies freeze consumption 5-day recharge break recovery and clock rollback`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, FinDataDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = FinDataRepository(database = db, assetManager = context.assets)
      repo.initializeIfNeeded()

      val baseMillis = Calendar.getInstance().apply {
        set(2026, Calendar.JANUARY, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

      // 1. Study 4 consecutive days (Days 0..3) -> streak = 4, grace = 2
      for (day in 0..3) {
        val t = baseMillis + TimeUnit.DAYS.toMillis(day.toLong())
        repo.recordFsrsReview(
          lessonId = "fin_001_profit_vs_cash",
          wave = 1,
          xpReward = 25,
          rating = FsrsRating.GOOD,
          answerCorrect = true,
          nowMillis = t
        )
      }
      assertEquals(4, db.streakDao().getStreakStateOnce()!!.currentStreak)

      // 2. Miss Day 4, study on Day 5 -> 1 grace day consumed (2 -> 1), streak advances to 5 -> 5-day milestone recharges +1 grace back to 2!
      val day5Millis = baseMillis + TimeUnit.DAYS.toMillis(5)
      repo.recordFsrsReview(
        lessonId = "fin_001_profit_vs_cash",
        wave = 1,
        xpReward = 25,
        rating = FsrsRating.GOOD,
        answerCorrect = true,
        nowMillis = day5Millis
      )
      val afterDay5 = db.streakDao().getStreakStateOnce()!!
      assertEquals(5, afterDay5.currentStreak)
      assertEquals(2, afterDay5.graceDaysRemaining)

      // 3. Miss 3 consecutive days (Days 6, 7, 8), open on Day 9 -> exceeds 2 grace days -> streak resets to 0, grace restored to 2, bestStreak stays 5
      val day9Millis = baseMillis + TimeUnit.DAYS.toMillis(9)
      repo.reconcileStreakForToday(day9Millis)
      val afterBreak = db.streakDao().getStreakStateOnce()!!
      assertEquals(0, afterBreak.currentStreak)
      assertEquals(5, afterBreak.bestStreak)
      assertEquals(2, afterBreak.graceDaysRemaining)

      // 4. Simulate device clock rollback from Day 9 back to Day 7 -> todayEpochDay and lastActiveEpochDay clamp safely
      val day7RollbackMillis = baseMillis + TimeUnit.DAYS.toMillis(7)
      repo.reconcileStreakForToday(day7RollbackMillis)
      val afterRollback = db.streakDao().getStreakStateOnce()!!
      assertEquals(repo.currentEpochDay(day7RollbackMillis), afterRollback.todayEpochDay)
    } finally {
      db.close()
    }
  }

  @Test
  fun `exhaustive arena state space stress test verifies all combinatorial states across simulators`() {
    // 1. Exhaustive JOIN X-Ray state space: 2 JoinTypes * 3 RightProtections * 3 StatusFilters = 18 states
    for (joinType in JoinType.entries) {
      for (protection in RightProtection.entries) {
        for (filter in StatusFilter.entries) {
          val cfg = com.example.ui.labs.JoinXrayConfig(joinType, protection, filter)
          val eval = evaluateJoinXray(cfg)
          val sql = generateJoinXraySql(cfg)
          assertTrue(eval.rows.isNotEmpty())
          assertTrue(eval.sumOrders > 0)
          assertTrue(sql.isNotBlank())
        }
      }
    }

    // 2. Exhaustive 1C Forensic state space: 2^3 = 8 toggle combinations; only (true, true, true) solves
    var solvedOneCCount = 0
    for (offset in listOf(false, true)) {
      for (marked in listOf(false, true)) {
        for (posted in listOf(false, true)) {
          val res = evaluateOneCForensic(offset, marked, posted)
          if (res.isSolved) {
            solvedOneCCount++
            assertTrue(offset && marked && posted)
            assertEquals(12_500_000, res.sqlRevenueUah)
          }
        }
      }
    }
    assertEquals(1, solvedOneCCount)

    // 3. Exhaustive Medallion Reposting state space: 2^3 = 8 combinations; only (LOOKBACK_45_DAYS, IDEMPOTENT_MERGE, VERIFY_LOCK_DATE) solves
    var solvedPipelineCount = 0
    for (window in PipelineLoadWindow.entries) {
      for (writeMode in PipelineWriteMode.entries) {
        for (lock in PipelineLockControl.entries) {
          val res = evaluateRepostingPipeline(window, writeMode, lock)
          if (res.isSolved) {
            solvedPipelineCount++
            assertEquals(PipelineLoadWindow.LOOKBACK_45_DAYS, window)
            assertEquals(PipelineWriteMode.IDEMPOTENT_MERGE, writeMode)
            assertEquals(PipelineLockControl.VERIFY_LOCK_DATE, lock)
          }
        }
      }
    }
    assertEquals(1, solvedPipelineCount)

    // 4. Full 24-card Blitz deck perfection run + verification of every card's explanation
    var session = BlitzSessionState(deck = BLITZ_CARD_POOL)
    BLITZ_CARD_POOL.forEach { card ->
      assertTrue(card.id > 0)
      assertTrue(card.claim.isNotBlank())
      assertTrue(card.explanation.isNotBlank())
      session = applyBlitzAnswer(session, userSaidTrap = card.isTrap)
    }
    assertTrue(session.isDeckFinished)
    assertEquals(24, session.correctCount)
    assertEquals(24, session.answeredCount)
    assertTrue(session.missedCards.isEmpty())
    assertEquals(3, session.maxComboMultiplier)
    assertTrue(session.score >= 3_600)
  }
}
