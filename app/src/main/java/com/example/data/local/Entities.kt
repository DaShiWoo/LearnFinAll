package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val lastAnswerCorrect: Boolean?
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
    val freezeUsedRecently: Boolean
)
