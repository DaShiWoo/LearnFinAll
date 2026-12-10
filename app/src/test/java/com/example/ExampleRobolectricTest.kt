package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FinDataDatabase
import com.example.data.local.LessonEntity
import com.example.data.repository.FinDataRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
      // Pre-insert one ID from ua_lessons_v2.json to confirm existing IDs are skipped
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
      // 5 built-in SeedLessons + 13 from ua_lessons_v2.json (1 pre-existing + 12 newly seeded) = 18
      assertEquals(18, allLessons.size)
      val existing = db.lessonDao().getLessonById("ua_fin_001_vat_first_event")
      assertEquals("Custom Existing Title", existing?.title)
      assertTrue(allLessons.any { it.id == "boss_w1_quarterly_audit" })
      assertTrue(allLessons.any { it.id == "ua_1c_005_sql_year_offset" })
    } finally {
      db.close()
    }
  }
}
