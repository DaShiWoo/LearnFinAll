package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

object ExerciseTypes {
    const val SCENARIO_CHOICE = "scenario_choice"
    const val BUG_HUNTER = "bug_hunter"
    const val QUICK_AUDIT_TF = "quick_audit_tf"
    const val BOSS_AUDIT = "boss_audit"
}

@JsonClass(generateAdapter = true)
data class Eli5Block(
    @Json(name = "analogy_title") val analogyTitle: String,
    @Json(name = "story") val story: String,
    @Json(name = "one_rule") val oneRule: String
)

@JsonClass(generateAdapter = true)
data class BugHunterLine(
    @Json(name = "line_no") val lineNo: Int,
    @Json(name = "text") val text: String,
    @Json(name = "is_bug") val isBug: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BugHunterChallenge(
    @Json(name = "instruction") val instruction: String,
    @Json(name = "lines") val lines: List<BugHunterLine> = emptyList(),
    @Json(name = "fix_explanation") val fixExplanation: String
)

@JsonClass(generateAdapter = true)
data class BossAuditItem(
    @Json(name = "id") val id: String,
    @Json(name = "label") val label: String,
    @Json(name = "is_sabotage") val isSabotage: Boolean = false,
    @Json(name = "explanation") val explanation: String
)

@JsonClass(generateAdapter = true)
data class BossAuditChallenge(
    @Json(name = "report_title") val reportTitle: String,
    @Json(name = "reported_figure") val reportedFigure: String,
    @Json(name = "items") val items: List<BossAuditItem> = emptyList(),
    @Json(name = "true_figure_summary") val trueFigureSummary: String
)

@JsonClass(generateAdapter = true)
data class FreeRecallChallenge(
    @Json(name = "question") val question: String,
    @Json(name = "ideal_answer") val idealAnswer: String,
    @Json(name = "key_points") val keyPoints: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AiAgentAudit(
    @Json(name = "mistake_title") val mistakeTitle: String = "",
    @Json(name = "mistake_description") val mistakeDescription: String = "",
    @Json(name = "red_flags") val redFlags: List<String> = emptyList(),
    @Json(name = "verification_prompt") val verificationPrompt: String = ""
)

@JsonClass(generateAdapter = true)
data class ScenarioOption(
    @Json(name = "id") val id: String,
    @Json(name = "text") val text: String,
    @Json(name = "is_correct") val isCorrect: Boolean,
    @Json(name = "feedback") val feedback: String = ""
)

@JsonClass(generateAdapter = true)
data class ScenarioQuestion(
    @Json(name = "prompt") val prompt: String = "",
    @Json(name = "options") val options: List<ScenarioOption> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VisualToken(
    @Json(name = "id") val id: String = "",
    @Json(name = "text") val text: String = "",
    @Json(name = "pos") val pos: Float = 0f,
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "status") val status: String = "active"
)

@JsonClass(generateAdapter = true)
data class VisualLane(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "badge") val badge: String = "",
    @Json(name = "state") val state: String = "neutral",
    @Json(name = "tokens") val tokens: List<VisualToken> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VisualGridRow(
    @Json(name = "cells") val cells: List<String> = emptyList(),
    @Json(name = "tone") val tone: String = "muted",
    @Json(name = "tag") val tag: String? = null
)

@JsonClass(generateAdapter = true)
data class VisualPipeNode(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "badge") val badge: String = "",
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "edge_label") val edgeLabel: String? = null
)

@JsonClass(generateAdapter = true)
data class VisualBarItem(
    @Json(name = "label") val label: String = "",
    @Json(name = "value") val value: Float = 0f,
    @Json(name = "max_value") val maxValue: Float = 1f,
    @Json(name = "display") val display: String = "",
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "delta_tag") val deltaTag: String? = null
)

@JsonClass(generateAdapter = true)
data class VisualBucketItem(
    @Json(name = "title") val title: String = "",
    @Json(name = "amount") val amount: String = "",
    @Json(name = "share") val share: Float = 0f,
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "tag") val tag: String? = null
)

@JsonClass(generateAdapter = true)
data class VisualActor(
    @Json(name = "id") val id: String = "",
    @Json(name = "kind") val kind: String = "box",
    @Json(name = "label") val label: String = "",
    @Json(name = "value") val value: String = "",
    @Json(name = "x") val x: Float = 0.5f,
    @Json(name = "y") val y: Float = 0.5f,
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "scale") val scale: Float = 1f,
    @Json(name = "crossed_out") val crossedOut: Boolean = false,
    @Json(name = "badge") val badge: String? = null,
    @Json(name = "pulse") val pulse: Boolean = false
)

@JsonClass(generateAdapter = true)
data class VisualEdge(
    @Json(name = "from_id") val fromId: String = "",
    @Json(name = "to_id") val toId: String = "",
    @Json(name = "label") val label: String = "",
    @Json(name = "packet_text") val packetText: String = "",
    @Json(name = "tone") val tone: String = "sky",
    @Json(name = "style") val style: String = "flow",
    @Json(name = "packet_count") val packetCount: Int = 2,
    @Json(name = "curved") val curved: Float = 0f
)

@JsonClass(generateAdapter = true)
data class VisualCallout(
    @Json(name = "text") val text: String = "",
    @Json(name = "x") val x: Float = 0.5f,
    @Json(name = "y") val y: Float = 0.16f,
    @Json(name = "tone") val tone: String = "amber"
)

@JsonClass(generateAdapter = true)
data class VisualStep(
    @Json(name = "step_no") val stepNo: Int = 1,
    @Json(name = "label") val label: String = "",
    @Json(name = "caption") val caption: String = "",
    @Json(name = "metric_badge") val metricBadge: String? = null,
    @Json(name = "metric_tone") val metricTone: String? = null,
    @Json(name = "lanes") val lanes: List<VisualLane> = emptyList(),
    @Json(name = "columns") val columns: List<String> = emptyList(),
    @Json(name = "rows") val rows: List<VisualGridRow> = emptyList(),
    @Json(name = "nodes") val nodes: List<VisualPipeNode> = emptyList(),
    @Json(name = "bars") val bars: List<VisualBarItem> = emptyList(),
    @Json(name = "buckets") val buckets: List<VisualBucketItem> = emptyList(),
    // v3 Native 2D Actor Stage choreography fields (optional, backwards-compatible)
    @Json(name = "actors") val actors: List<VisualActor> = emptyList(),
    @Json(name = "edges") val edges: List<VisualEdge> = emptyList(),
    @Json(name = "callouts") val callouts: List<VisualCallout> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VisualSandboxMode(
    @Json(name = "id") val id: String = "",
    @Json(name = "label") val label: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "step") val step: VisualStep = VisualStep()
)

@JsonClass(generateAdapter = true)
data class VisualSpec(
    @Json(name = "schema_version") val schemaVersion: Int = 1,
    @Json(name = "archetype") val archetype: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "subtitle") val subtitle: String? = null,
    @Json(name = "fatigue_default_step") val fatigueDefaultStep: Int = 0,
    @Json(name = "steps") val steps: List<VisualStep> = emptyList(),
    // v3 Dual-Engine Visual Studio fields (offline bundled or JSON-imported SVG/HTML + native sandbox)
    @Json(name = "artifact_asset") val artifactAsset: String? = null,
    @Json(name = "artifact_html") val artifactHtml: String? = null,
    @Json(name = "sandbox_modes") val sandboxModes: List<VisualSandboxMode> = emptyList()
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
    @Json(name = "plain_explanation") val plainExplanation: String = "",
    @Json(name = "numeric_example") val numericExample: String = "",
    @Json(name = "code_snippet") val codeSnippet: String? = null,
    @Json(name = "code_language") val codeLanguage: String? = null,
    @Json(name = "ai_agent_audit") val aiAgentAudit: AiAgentAudit = AiAgentAudit(),
    @Json(name = "scenario_question") val scenarioQuestion: ScenarioQuestion = ScenarioQuestion(),
    @Json(name = "is_custom") val isCustom: Boolean = false,
    // v2.1 optional fields with safe defaults for full v1 JSON compatibility
    @Json(name = "eli5") val eli5: Eli5Block? = null,
    @Json(name = "ua_context_note") val uaContextNote: String? = null,
    @Json(name = "xp_reward") val xpReward: Int = 25,
    @Json(name = "exercise_type") val exerciseType: String = ExerciseTypes.SCENARIO_CHOICE,
    @Json(name = "bug_hunter_challenge") val bugHunterChallenge: BugHunterChallenge? = null,
    @Json(name = "boss_audit_challenge") val bossAuditChallenge: BossAuditChallenge? = null,
    @Json(name = "free_recall") val freeRecall: FreeRecallChallenge? = null,
    // v2.2 optional micro-visualization spec stored inside payloadJson
    @Json(name = "visual_spec") val visualSpec: VisualSpec? = null
)

enum class LessonStatus {
    NEW,
    REVIEW,
    MASTERED
}

enum class FsrsRating(val grade: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(3),
    EASY(4)
}

enum class FsrsCardState {
    NEW,
    LEARNING,
    REVIEW,
    RELEARNING
}

@JsonClass(generateAdapter = true)
data class LessonProgress(
    @Json(name = "lesson_id") val lessonId: String,
    @Json(name = "status") val status: LessonStatus = LessonStatus.NEW,
    @Json(name = "repetitions") val repetitions: Int = 0,
    @Json(name = "interval_days") val intervalDays: Int = 0,
    @Json(name = "last_reviewed_at") val lastReviewedAt: Long? = null,
    @Json(name = "next_review_at") val nextReviewAt: Long? = null,
    @Json(name = "last_answer_correct") val lastAnswerCorrect: Boolean? = null,
    // FSRS-6 DSR fields
    @Json(name = "stability") val stability: Double = 0.0,
    @Json(name = "difficulty") val difficulty: Double = 0.0,
    @Json(name = "reps") val reps: Int = 0,
    @Json(name = "lapses") val lapses: Int = 0,
    @Json(name = "fsrs_state") val fsrsState: FsrsCardState = FsrsCardState.NEW,
    @Json(name = "is_leech") val isLeech: Boolean = false,
    @Json(name = "boss_reward_claimed") val bossRewardClaimed: Boolean = false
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
    @Json(name = "freeze_used_recently") val freezeUsedRecently: Boolean = false,
    // v2.1 RPG stats & queue settings
    @Json(name = "total_xp") val totalXp: Int = 0,
    @Json(name = "daily_new_card_limit") val dailyNewCardLimit: Int = 3,
    @Json(name = "new_cards_completed_today") val newCardsCompletedToday: Int = 0,
    @Json(name = "backlog_mode_enabled") val backlogModeEnabled: Boolean = false,
    @Json(name = "last_completed_module") val lastCompletedModule: String? = null
)

@JsonClass(generateAdapter = true)
data class FinDataBackup(
    @Json(name = "schema_version") val schemaVersion: Int = 2,
    @Json(name = "exported_at") val exportedAt: Long = 0L,
    @Json(name = "streak_state") val streakState: StreakState = StreakState(),
    @Json(name = "user_progress") val userProgress: List<LessonProgress> = emptyList(),
    @Json(name = "custom_lessons") val customLessons: List<Lesson> = emptyList(),
    @Json(name = "checked_red_flags") val checkedRedFlags: List<String> = emptyList(),
    @Json(name = "completed_lab_missions") val completedLabMissions: List<String> = emptyList(),
    @Json(name = "blitz_high_score") val blitzHighScore: Int = 0
)

enum class EnergyMode {
    FATIGUE,
    STANDARD,
    AUDIT
}

enum class AppTab {
    TODAY,
    TRACKS,
    MENTOR,
    AUDIT,
    LIBRARY,
    ARENA,
    SETTINGS
}

data class ImportResult(
    val lessonsAdded: Int = 0,
    val progressRestored: Int = 0,
    val errorMessage: String? = null
)
