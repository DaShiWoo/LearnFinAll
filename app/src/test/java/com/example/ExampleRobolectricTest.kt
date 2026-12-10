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
import com.example.ui.labs.EdrpouTypeMode
import com.example.ui.labs.FoldingStatus
import com.example.ui.labs.JOIN_XRAY_MISSIONS
import com.example.ui.labs.JoinType
import com.example.ui.labs.QUERY_FOLDING_MISSIONS
import com.example.ui.labs.RightProtection
import com.example.ui.labs.StatusFilter
import com.example.ui.labs.evaluateJoinXray
import com.example.ui.labs.evaluateQueryFolding
import com.example.ui.labs.generateJoinXraySql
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
      assertEquals(18, allLessons.size)
      val existing = db.lessonDao().getLessonById("ua_fin_001_vat_first_event")
      assertEquals("Custom Existing Title", existing?.title)
      assertTrue(allLessons.any { it.id == "boss_w1_quarterly_audit" })
      assertTrue(allLessons.any { it.id == "ua_1c_005_sql_year_offset" })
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
}
