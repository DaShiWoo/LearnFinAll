package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY wave ASC, orderIndex ASC, id ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY wave ASC, orderIndex ASC, id ASC")
    suspend fun getAllLessonsOnce(): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonById(lessonId: String): LessonEntity?

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun countLessons(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeedLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessons(lessons: List<LessonEntity>)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun observeAllProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress")
    suspend fun getAllProgressOnce(): List<LessonProgressEntity>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getProgressById(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LessonProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProgress(items: List<LessonProgressEntity>)
}

@Dao
interface StreakDao {
    @Query("SELECT * FROM streak_state WHERE id = 1 LIMIT 1")
    fun observeStreakState(): Flow<StreakStateEntity?>

    @Query("SELECT * FROM streak_state WHERE id = 1 LIMIT 1")
    suspend fun getStreakStateOnce(): StreakStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreakState(state: StreakStateEntity)
}

@Dao
interface CheckedRedFlagDao {
    @Query("SELECT flagKey FROM checked_red_flags")
    fun observeAllFlagKeys(): Flow<List<String>>

    @Query("SELECT flagKey FROM checked_red_flags")
    suspend fun getAllFlagKeysOnce(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM checked_red_flags WHERE flagKey = :flagKey)")
    suspend fun exists(flagKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlag(entity: CheckedRedFlagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllFlags(entities: List<CheckedRedFlagEntity>)

    @Query("DELETE FROM checked_red_flags WHERE flagKey = :flagKey")
    suspend fun deleteFlag(flagKey: String)
}
