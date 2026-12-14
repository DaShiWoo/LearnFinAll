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

    @Query(
        """
        INSERT INTO lessons (
            id, title, module, wave, orderIndex,
            fatigueFriendly, cognitiveLoad, isCustom, payloadJson
        ) VALUES (
            :id, :title, :module, :wave, :orderIndex,
            :fatigueFriendly, :cognitiveLoad, 0, :payloadJson
        )
        ON CONFLICT(id) DO UPDATE SET
            title = excluded.title,
            module = excluded.module,
            wave = excluded.wave,
            orderIndex = excluded.orderIndex,
            fatigueFriendly = excluded.fatigueFriendly,
            cognitiveLoad = excluded.cognitiveLoad,
            payloadJson = excluded.payloadJson
        WHERE lessons.isCustom = 0
        """
    )
    suspend fun safeUpsertSystemLesson(
        id: String,
        title: String,
        module: String,
        wave: Int,
        orderIndex: Int,
        fatigueFriendly: Boolean,
        cognitiveLoad: Int,
        payloadJson: String
    )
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

@Dao
interface TrackExerciseProgressDao {
    @Query("SELECT * FROM track_exercise_progress")
    fun observeAllProgress(): Flow<List<TrackExerciseProgressEntity>>

    @Query("SELECT * FROM track_exercise_progress")
    suspend fun getAllProgressOnce(): List<TrackExerciseProgressEntity>

    @Query("SELECT * FROM track_exercise_progress WHERE exerciseId = :exerciseId LIMIT 1")
    suspend fun getById(exerciseId: String): TrackExerciseProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: TrackExerciseProgressEntity)
}

@Dao
interface MentorMessageDao {
    @Query("SELECT * FROM mentor_messages ORDER BY createdAt ASC, id ASC")
    fun observeAllMessages(): Flow<List<MentorMessageEntity>>

    @Query("SELECT * FROM mentor_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeBySession(sessionId: String): Flow<List<MentorMessageEntity>>

    @Query("SELECT * FROM mentor_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MentorMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: MentorMessageEntity): Long

    @Query("UPDATE mentor_messages SET savedLessonId = :lessonId WHERE id = :messageId")
    suspend fun updateSavedLessonId(messageId: Long, lessonId: String)

    @Query("DELETE FROM mentor_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String)

    @Query("DELETE FROM mentor_messages")
    suspend fun clearAll()
}

@Dao
interface VerifiedSourceCacheDao {
    @Query("SELECT * FROM verified_source_cache WHERE queryHash = :queryHash AND expiresAt > :nowMillis LIMIT 1")
    suspend fun getValidByHash(queryHash: String, nowMillis: Long): VerifiedSourceCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCache(entity: VerifiedSourceCacheEntity)

    @Query("DELETE FROM verified_source_cache WHERE expiresAt <= :nowMillis")
    suspend fun deleteExpired(nowMillis: Long)
}
