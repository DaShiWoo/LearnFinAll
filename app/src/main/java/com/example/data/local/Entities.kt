package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.FsrsCardState

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val title: String,
    val module: String,
    val wave: Int,
    val orderIndex: Int,
    val fatigueFriendly: Boolean,
    val cognitiveLoad: Int,
    val isCustom: Boolean,
    val payloadJson: String
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val status: String,
    val repetitions: Int,
    val intervalDays: Int,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?,
    val lastAnswerCorrect: Boolean?,
    // FSRS-6 fields
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val fsrsState: String = FsrsCardState.NEW.name,
    val isLeech: Boolean = false,
    val bossRewardClaimed: Boolean = false
)

@Entity(tableName = "streak_state")
data class StreakStateEntity(
    @PrimaryKey val id: Int = 1,
    val currentStreak: Int,
    val bestStreak: Int,
    val graceDaysRemaining: Int,
    val maxGraceDays: Int,
    val lastActiveEpochDay: Long?,
    val completedTodayCount: Int,
    val dailyGoal: Int,
    val todayEpochDay: Long,
    val freezeUsedRecently: Boolean,
    // RPG stats & queue settings
    val totalXp: Int = 0,
    val dailyNewCardLimit: Int = 3,
    val newCardsCompletedToday: Int = 0,
    val backlogModeEnabled: Boolean = false,
    val lastCompletedModule: String? = null
)

@Entity(tableName = "checked_red_flags")
data class CheckedRedFlagEntity(
    @PrimaryKey val flagKey: String
)

@Entity(tableName = "track_exercise_progress")
data class TrackExerciseProgressEntity(
    @PrimaryKey val exerciseId: String,
    val trackId: String,
    val stage: String,
    val completed: Boolean = false,
    val attempts: Int = 0,
    val hintsUsed: Int = 0,
    val bestCode: String? = null,
    val completedAt: Long? = null
)

@Entity(
    tableName = "mentor_messages",
    indices = [Index(value = ["sessionId"])]
)
data class MentorMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val role: String, // "user" | "mentor"
    val rawPrompt: String,
    val structuredResponseJson: String? = null,
    val verificationTier: String? = null,
    val citationsJson: String? = null,
    val sqlVerified: Boolean = false,
    val savedLessonId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "verified_source_cache")
data class VerifiedSourceCacheEntity(
    @PrimaryKey val queryHash: String,
    val normalizedQuery: String,
    val answerJson: String,
    val groundingMetadataJson: String? = null,
    val fetchedAt: Long,
    val expiresAt: Long
)
