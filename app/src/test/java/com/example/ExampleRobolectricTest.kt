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
}
