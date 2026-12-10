package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AiAgentAudit(
    @Json(name = "mistake_title") val mistakeTitle: String,
    @Json(name = "mistake_description") val mistakeDescription: String,
    @Json(name = "red_flags") val redFlags: List<String> = emptyList(),
    @Json(name = "verification_prompt") val verificationPrompt: String
)

@JsonClass(generateAdapter = true)
data class ScenarioOption(
    @Json(name = "id") val id: String,
    @Json(name = "text") val text: String,
    @Json(name = "is_correct") val isCorrect: Boolean,
    @Json(name = "feedback") val feedback: String
)

@JsonClass(generateAdapter = true)
data class ScenarioQuestion(
    @Json(name = "prompt") val prompt: String,
    @Json(name = "options") val options: List<ScenarioOption>
)

@JsonClass(generateAdapter = true)
data class Lesson(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "module") val module: String,
    @Json(name = "wave") val wave: Int = 1,
    @Json(name = "order_index") val orderIndex: Int = 100,
    @Json(name = "fatigue_friendly") val fatigueFriendly: Boolean = true,
    @Json(name = "cognitive_load") val cognitiveLoad: Int = 2,
    @Json(name = "prerequisites") val prerequisites: List<String> = emptyList(),
    @Json(name = "tags") val tags: List<String> = emptyList(),
    @Json(name = "tldr") val tldr: String,
    @Json(name = "plain_explanation") val plainExplanation: String,
    @Json(name = "numeric_example") val numericExample: String,
    @Json(name = "code_snippet") val codeSnippet: String? = null,
    @Json(name = "code_language") val codeLanguage: String? = null,
    @Json(name = "ai_agent_audit") val aiAgentAudit: AiAgentAudit,
    @Json(name = "scenario_question") val scenarioQuestion: ScenarioQuestion,
    @Json(name = "is_custom") val isCustom: Boolean = false
)

enum class LessonStatus {
    NEW,
    REVIEW,
    MASTERED
}

@JsonClass(generateAdapter = true)
data class LessonProgress(
    @Json(name = "lesson_id") val lessonId: String,
    @Json(name = "status") val status: LessonStatus = LessonStatus.NEW,
    @Json(name = "repetitions") val repetitions: Int = 0,
    @Json(name = "interval_days") val intervalDays: Int = 0,
    @Json(name = "last_reviewed_at") val lastReviewedAt: Long? = null,
    @Json(name = "next_review_at") val nextReviewAt: Long? = null,
    @Json(name = "last_answer_correct") val lastAnswerCorrect: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class StreakState(
    @Json(name = "current_streak") val currentStreak: Int = 0,
    @Json(name = "best_streak") val bestStreak: Int = 0,
    @Json(name = "grace_days_remaining") val graceDaysRemaining: Int = 2,
    @Json(name = "max_grace_days") val maxGraceDays: Int = 2,
    @Json(name = "last_active_epoch_day") val lastActiveEpochDay: Long? = null,
    @Json(name = "completed_today_count") val completedTodayCount: Int = 0,
    @Json(name = "daily_goal") val dailyGoal: Int = 2,
    @Json(name = "today_epoch_day") val todayEpochDay: Long = 0L,
    @Json(name = "freeze_used_recently") val freezeUsedRecently: Boolean = false
)

@JsonClass(generateAdapter = true)
data class FinDataBackup(
    @Json(name = "schema_version") val schemaVersion: Int = 1,
    @Json(name = "exported_at") val exportedAt: Long,
    @Json(name = "streak_state") val streakState: StreakState,
    @Json(name = "user_progress") val userProgress: List<LessonProgress>,
    @Json(name = "custom_lessons") val customLessons: List<Lesson>
)

enum class EnergyMode {
    FATIGUE,
    STANDARD,
    AUDIT
}

enum class AppTab {
    TODAY,
    AUDIT,
    LIBRARY
}

data class ImportResult(
    val lessonsAdded: Int = 0,
    val progressRestored: Int = 0,
    val errorMessage: String? = null
)
