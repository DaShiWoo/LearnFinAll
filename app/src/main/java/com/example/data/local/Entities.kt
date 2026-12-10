package com.example.data.local

import androidx.room.Entity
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
