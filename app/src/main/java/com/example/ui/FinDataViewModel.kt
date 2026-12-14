package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FinDataDatabase
import com.example.data.local.TrackExerciseProgressEntity
import com.example.data.model.AppTab
import com.example.data.model.EnergyMode
import com.example.data.model.ExerciseTypes
import com.example.data.model.FsrsRating
import com.example.data.model.ImportResult
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import com.example.data.model.StreakState
import com.example.data.repository.FinDataRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinDataUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.TODAY,
    val energyMode: EnergyMode = EnergyMode.STANDARD,
    val lessons: List<Lesson> = emptyList(),
    val progressMap: Map<String, LessonProgress> = emptyMap(),
    val streakState: StreakState = StreakState(),
    val activeLesson: Lesson? = null,
    val activeLessonProgress: LessonProgress? = null,
    val activeLessonIsPinned: Boolean = false,
    val activeLessonIsDueReview: Boolean = false,
    val dueReviewsCount: Int = 0,
    val totalDueReviewsCount: Int = 0,
    val remainingNewCardsToday: Int = 3,
    val isNewCardCapReached: Boolean = false,
    val showBacklogRecoveryOption: Boolean = false,
    val backlogModeEnabled: Boolean = false,
    val fsrsIntervalPreviews: Map<FsrsRating, Int> = emptyMap(),
    val bossAuditRewardClaimedForLessonId: String? = null,
    val cardStep: Int = 1,
    val selectedOptionId: String? = null,
    val auditSearchQuery: String = "",
    val selectedAuditTag: String? = null,
    val checkedRedFlags: Set<String> = emptySet(),
    val availableAuditTags: List<String> = emptyList(),
    val filteredAuditLessons: List<Lesson> = emptyList(),
    val showStreakDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val lastImportResult: ImportResult? = null,
    val completedLabMissions: Set<String> = emptySet(),
    val blitzHighScore: Int = 0,
    val activeLabId: String? = null,
    val trackProgressMap: Map<String, TrackExerciseProgressEntity> = emptyMap(),
    val pendingMentorPrompt: String? = null,
    val isWave2AutoUnlocked: Boolean = false
)

private data class LocalInteractionState(
    val selectedTab: AppTab = AppTab.TODAY,
    val energyMode: EnergyMode = EnergyMode.STANDARD,
    val pinnedLessonId: String? = null,
    val lastCompletedModule: String? = null,
    val bossAuditRewardClaimedForLessonId: String? = null,
    val cardStep: Int = 1,
    val selectedOptionId: String? = null,
    val auditSearchQuery: String = "",
    val selectedAuditTag: String? = null,
    val showStreakDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val lastImportResult: ImportResult? = null,
    val activeLabId: String? = null,
    val pendingMentorPrompt: String? = null
)

private data class PersistedSnapshot(
    val isReady: Boolean,
    val lessons: List<Lesson>,
    val progressMap: Map<String, LessonProgress>,
    val streakState: StreakState,
    val checkedRedFlags: Set<String>
)

class FinDataViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FinDataRepository(
        database = FinDataDatabase.getInstance(application),
        assetManager = application.assets,
        labsPrefs = application.getSharedPreferences(FinDataRepository.LABS_PREFS_NAME, Context.MODE_PRIVATE),
        packsPrefs = application.getSharedPreferences(FinDataRepository.PACKS_PREFS_NAME, Context.MODE_PRIVATE)
    )
    private val interactionState = MutableStateFlow(LocalInteractionState())
    private val initialized = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.initializeIfNeeded()
            initialized.value = true
        }
    }

    private val persistedSnapshot = combine(
        initialized,
        repository.lessonsFlow,
        repository.progressMapFlow,
        repository.streakStateFlow,
        repository.checkedRedFlagsFlow
    ) { isReady, lessons, progressMap, streakState, checkedFlags ->
        PersistedSnapshot(
            isReady = isReady,
            lessons = lessons,
            progressMap = progressMap,
            streakState = streakState,
            checkedRedFlags = checkedFlags
        )
    }

    val uiState: StateFlow<FinDataUiState> = combine(
        persistedSnapshot,
        repository.completedLabMissionsFlow,
        repository.blitzHighScoreFlow,
        repository.trackProgressMapFlow,
        interactionState
    ) { persisted, completedLabMissions, blitzHighScore, trackProgressMap, local ->
        val now = System.currentTimeMillis()
        val lessons = persisted.lessons
        val progressMap = persisted.progressMap
        val streakState = persisted.streakState

        val allDueReviews = lessons.filter { lesson ->
            val p = progressMap[lesson.id]
            p?.nextReviewAt != null && p.nextReviewAt <= now
        }
        val totalDueReviewsCount = allDueReviews.size

        val eligibleForMode = when (local.energyMode) {
            EnergyMode.FATIGUE -> lessons.filter { it.fatigueFriendly && it.cognitiveLoad <= 2 }
            EnergyMode.STANDARD, EnergyMode.AUDIT -> lessons
        }

        val modeDueReviews = eligibleForMode.filter { lesson ->
            val p = progressMap[lesson.id]
            p?.nextReviewAt != null && p.nextReviewAt <= now
        }

        // Interleave due FSRS reviews across different modules to avoid back-to-back same-module cards.
        val interleavedDueReviews = interleaveReviewsByModule(
            dueLessons = modeDueReviews,
            progressMap = progressMap,
            lastCompletedModule = local.lastCompletedModule ?: streakState.lastCompletedModule
        )

        val pinnedLesson = local.pinnedLessonId?.let { id -> lessons.firstOrNull { it.id == id } }

        val remainingNewCardsToday = (streakState.dailyNewCardLimit - streakState.newCardsCompletedToday)
            .coerceAtLeast(0)
        val isNewCardCapReached = remainingNewCardsToday == 0
        val showBacklogRecoveryOption = totalDueReviewsCount > BACKLOG_THRESHOLD || streakState.backlogModeEnabled
        val allowNewCards = !streakState.backlogModeEnabled && !isNewCardCapReached

        val wave1NonBossLessons = lessons.filter {
            it.wave == 1 && it.orderIndex <= 18 && it.exerciseType != ExerciseTypes.BOSS_AUDIT
        }
        val isWave2AutoUnlocked = (progressMap[BOSS_W1_ID]?.reps ?: 0) >= 1 ||
            (wave1NonBossLessons.isNotEmpty() && wave1NonBossLessons.all { lesson ->
                val status = progressMap[lesson.id]?.status
                status == LessonStatus.REVIEW || status == LessonStatus.MASTERED
            })

        val eligibleIds = eligibleForMode.mapTo(HashSet()) { it.id }
        val nextUncompleted = if (allowNewCards) {
            val uncompletedForMode = eligibleForMode.filter { lesson ->
                val p = progressMap[lesson.id]
                val isNew = p == null || p.status == LessonStatus.NEW
                if (!isNew) return@filter false

                // Staged Wave 2 Auto-Queue Gate: orderIndex 19..30 stays in Library until Wave 1 Boss is cleared
                if (lesson.orderIndex in 19..30 && !isWave2AutoUnlocked) {
                    return@filter false
                }

                // Boss Readiness Buffer: Boss audits require reps >= 2 on ALL prerequisites before auto-queueing
                if (lesson.exerciseType == ExerciseTypes.BOSS_AUDIT) {
                    val readyForBoss = lesson.prerequisites
                        .filter { it in eligibleIds }
                        .all { preId -> (progressMap[preId]?.reps ?: 0) >= 2 }
                    if (!readyForBoss) return@filter false
                }

                true
            }
            val strictCandidates = uncompletedForMode.filter { lesson ->
                lesson.prerequisites
                    .filter { it in eligibleIds }
                    .all { preId ->
                        val preStatus = progressMap[preId]?.status
                        preStatus == LessonStatus.MASTERED || preStatus == LessonStatus.REVIEW
                    }
            }
            (strictCandidates.ifEmpty { uncompletedForMode })
                .sortedWith(compareBy<Lesson> { it.wave }.thenBy { it.orderIndex })
                .firstOrNull()
        } else {
            null
        }

        val activeLesson = pinnedLesson ?: interleavedDueReviews.firstOrNull() ?: nextUncompleted
        val isDue = activeLesson != null && modeDueReviews.any { it.id == activeLesson.id }
        val fsrsPreviews = if (activeLesson != null) {
            repository.previewFsrsIntervals(
                current = progressMap[activeLesson.id],
                wave = activeLesson.wave,
                nowMillis = now
            )
        } else {
            emptyMap()
        }

        val preferredTagOrder = listOf(
            "SQL", "JOIN", "DAX", "Power Query", "P&L", "Cash Flow", "Маржа", "Power BI",
            "Модель даних", "Беззбитковість", "Баланс", "Юніт-економіка"
        )
        val allTags = lessons.flatMap { it.tags }.distinct()
        val orderedTags = preferredTagOrder.filter { it in allTags } +
            allTags.filterNot { it in preferredTagOrder }.sorted()

        val query = local.auditSearchQuery.trim().lowercase()
        val filteredAudit = lessons.filter { lesson ->
            val matchesTag = local.selectedAuditTag == null ||
                lesson.tags.any { it.equals(local.selectedAuditTag, ignoreCase = true) } ||
                lesson.module.equals(local.selectedAuditTag, ignoreCase = true)

            val matchesQuery = query.isEmpty() ||
                lesson.title.lowercase().contains(query) ||
                lesson.module.lowercase().contains(query) ||
                lesson.tags.any { it.lowercase().contains(query) } ||
                lesson.aiAgentAudit.mistakeTitle.lowercase().contains(query) ||
                lesson.aiAgentAudit.mistakeDescription.lowercase().contains(query) ||
                lesson.aiAgentAudit.verificationPrompt.lowercase().contains(query) ||
                lesson.aiAgentAudit.redFlags.any { it.lowercase().contains(query) }

            matchesTag && matchesQuery
        }

        FinDataUiState(
            isLoading = !persisted.isReady,
            selectedTab = local.selectedTab,
            energyMode = local.energyMode,
            lessons = lessons,
            progressMap = progressMap,
            streakState = streakState,
            activeLesson = activeLesson,
            activeLessonProgress = activeLesson?.let { progressMap[it.id] },
            activeLessonIsPinned = pinnedLesson != null,
            activeLessonIsDueReview = isDue,
            dueReviewsCount = interleavedDueReviews.size,
            totalDueReviewsCount = totalDueReviewsCount,
            remainingNewCardsToday = remainingNewCardsToday,
            isNewCardCapReached = isNewCardCapReached,
            showBacklogRecoveryOption = showBacklogRecoveryOption,
            backlogModeEnabled = streakState.backlogModeEnabled,
            fsrsIntervalPreviews = fsrsPreviews,
            bossAuditRewardClaimedForLessonId = local.bossAuditRewardClaimedForLessonId,
            cardStep = local.cardStep,
            selectedOptionId = local.selectedOptionId,
            auditSearchQuery = local.auditSearchQuery,
            selectedAuditTag = local.selectedAuditTag,
            checkedRedFlags = persisted.checkedRedFlags,
            availableAuditTags = orderedTags,
            filteredAuditLessons = filteredAudit,
            showStreakDialog = local.showStreakDialog,
            showImportDialog = local.showImportDialog,
            lastImportResult = local.lastImportResult,
            completedLabMissions = completedLabMissions,
            blitzHighScore = blitzHighScore,
            activeLabId = local.activeLabId,
            trackProgressMap = trackProgressMap,
            pendingMentorPrompt = local.pendingMentorPrompt,
            isWave2AutoUnlocked = isWave2AutoUnlocked
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinDataUiState()
    )

    fun selectTab(tab: AppTab) {
        interactionState.update { state ->
            val updatedMode = if (tab == AppTab.TODAY && state.energyMode == EnergyMode.AUDIT) {
                EnergyMode.STANDARD
            } else {
                state.energyMode
            }
            state.copy(
                selectedTab = tab,
                energyMode = updatedMode,
                activeLabId = if (tab != AppTab.ARENA) null else state.activeLabId
            )
        }
    }

    fun openLab(labId: String) {
        interactionState.update {
            it.copy(
                selectedTab = AppTab.ARENA,
                activeLabId = labId
            )
        }
    }

    fun closeLab() {
        interactionState.update { it.copy(activeLabId = null) }
    }

    fun awardLabXp(missionId: String, xp: Int, onResult: (awarded: Boolean) -> Unit) {
        viewModelScope.launch {
            val awarded = repository.awardLabXp(missionId, xp)
            onResult(awarded)
        }
    }

    fun updateBlitzHighScore(score: Int): Boolean {
        return repository.saveBlitzHighScoreIfHigher(score)
    }

    fun recordTrackExerciseCompletion(
        exerciseId: String,
        trackId: String,
        stage: String,
        attempts: Int,
        hintsUsed: Int,
        bestCode: String?,
        xpReward: Int,
        onResult: (firstCompletion: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val firstCompletion = repository.recordTrackExerciseProgress(
                exerciseId = exerciseId,
                trackId = trackId,
                stage = stage,
                completed = true,
                attempts = attempts,
                hintsUsed = hintsUsed,
                bestCode = bestCode,
                xpReward = xpReward
            )
            onResult(firstCompletion)
        }
    }

    fun askMentorWithFragment(codeFragment: String, contextTitle: String) {
        val prefill = "Поясни простими словами і розбери можливі підводні камені в цьому фрагменті ($contextTitle):\n\n$codeFragment"
        interactionState.update {
            it.copy(
                selectedTab = AppTab.MENTOR,
                pendingMentorPrompt = prefill
            )
        }
    }

    fun consumePendingMentorPrompt() {
        interactionState.update { it.copy(pendingMentorPrompt = null) }
    }

    fun selectEnergyMode(mode: EnergyMode) {
        interactionState.update { state ->
            // Preserve pinnedLessonId when switching between FATIGUE, STANDARD, and AUDIT modes.
            // In FATIGUE mode, Step 2 (Український кейс) is auto-skipped to Step 3 (Де косячить ШІ).
            val adjustedStep = when {
                mode == EnergyMode.FATIGUE && state.cardStep == 2 -> 3
                else -> state.cardStep.coerceIn(1, 4)
            }
            state.copy(
                energyMode = mode,
                cardStep = adjustedStep
            )
        }
    }

    fun openLessonFromLibrary(lessonId: String) {
        interactionState.update { state ->
            val targetMode = if (state.energyMode == EnergyMode.AUDIT) EnergyMode.STANDARD else state.energyMode
            state.copy(
                selectedTab = AppTab.TODAY,
                energyMode = targetMode,
                pinnedLessonId = lessonId,
                cardStep = 1,
                selectedOptionId = null
            )
        }
    }

    fun clearPinnedLesson() {
        interactionState.update {
            it.copy(
                pinnedLessonId = null,
                cardStep = 1,
                selectedOptionId = null
            )
        }
    }

    fun setCardStep(step: Int) {
        interactionState.update { it.copy(cardStep = step) }
    }

    fun selectScenarioOption(optionId: String) {
        interactionState.update { it.copy(selectedOptionId = optionId) }
    }

    fun completeCurrentLesson(remembered: Boolean) {
        rateCurrentLesson(if (remembered) FsrsRating.GOOD else FsrsRating.AGAIN)
    }

    fun rateCurrentLesson(rating: FsrsRating, answerCorrectOverride: Boolean? = null) {
        val current = uiState.value
        val lesson = current.activeLesson ?: return
        val selectedOption = lesson.scenarioQuestion.options.firstOrNull { it.id == current.selectedOptionId }
        val wasCorrect = answerCorrectOverride ?: (selectedOption?.isCorrect ?: (rating != FsrsRating.AGAIN))

        viewModelScope.launch {
            repository.recordFsrsReview(
                lessonId = lesson.id,
                wave = lesson.wave,
                xpReward = lesson.xpReward,
                rating = rating,
                answerCorrect = wasCorrect,
                exerciseType = lesson.exerciseType,
                module = lesson.module
            )
            interactionState.update {
                it.copy(
                    pinnedLessonId = null,
                    lastCompletedModule = lesson.module,
                    bossAuditRewardClaimedForLessonId = null,
                    cardStep = 1,
                    selectedOptionId = null
                )
            }
        }
    }

    fun claimBossAuditReward(lessonId: String, onRewardGranted: (granted: Boolean) -> Unit) {
        if (interactionState.value.bossAuditRewardClaimedForLessonId == lessonId ||
            uiState.value.progressMap[lessonId]?.bossRewardClaimed == true
        ) {
            onRewardGranted(false)
            return
        }
        interactionState.update { it.copy(bossAuditRewardClaimedForLessonId = lessonId) }
        viewModelScope.launch {
            val granted = repository.claimBossAuditBonus(lessonId)
            onRewardGranted(granted)
        }
    }

    fun setDailyNewCardLimit(limit: Int) {
        viewModelScope.launch {
            repository.updateDailyNewCardLimit(limit)
        }
    }

    fun setBacklogModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBacklogModeEnabled(enabled)
        }
    }

    fun startQuickReviewAnyCard() {
        val state = uiState.value
        val currentPinnedId = interactionState.value.pinnedLessonId ?: state.activeLesson?.id
        val basePool = if (state.energyMode == EnergyMode.FATIGUE) {
            state.lessons.filter { it.fatigueFriendly && it.cognitiveLoad <= 2 }
        } else {
            state.lessons
        }
        val pool = basePool.filter { it.id != currentPinnedId }.ifEmpty { basePool }
        val reviewedInPool = pool.filter { state.progressMap[it.id]?.lastReviewedAt != null }
        val targetLesson = reviewedInPool.minByOrNull { state.progressMap[it.id]?.lastReviewedAt ?: Long.MAX_VALUE }
            ?: pool.sortedWith(compareBy<Lesson> { it.wave }.thenBy { it.orderIndex }).firstOrNull()
            ?: state.lessons.firstOrNull()
            ?: return

        interactionState.update {
            it.copy(
                pinnedLessonId = targetLesson.id,
                cardStep = 1,
                selectedOptionId = null
            )
        }
    }

    fun updateAuditSearchQuery(query: String) {
        interactionState.update { it.copy(auditSearchQuery = query) }
    }

    fun selectAuditTag(tag: String?) {
        interactionState.update { state ->
            val nextTag = if (state.selectedAuditTag == tag) null else tag
            state.copy(selectedAuditTag = nextTag)
        }
    }

    fun toggleRedFlagCheck(flagKey: String) {
        viewModelScope.launch {
            repository.toggleRedFlag(flagKey)
        }
    }

    fun setShowStreakDialog(show: Boolean) {
        interactionState.update { it.copy(showStreakDialog = show) }
    }

    fun setShowImportDialog(show: Boolean) {
        interactionState.update {
            it.copy(
                showImportDialog = show,
                lastImportResult = if (show) null else it.lastImportResult
            )
        }
    }

    fun importLessonsJson(rawJson: String, onSuccess: (ImportResult) -> Unit) {
        viewModelScope.launch {
            val result = repository.importFromJson(rawJson)
            interactionState.update { it.copy(lastImportResult = result) }
            if (result.errorMessage == null) {
                interactionState.update { it.copy(showImportDialog = false) }
                onSuccess(result)
            }
        }
    }

    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportBackupJson()
            onReady(json)
        }
    }

    private fun interleaveReviewsByModule(
        dueLessons: List<Lesson>,
        progressMap: Map<String, LessonProgress>,
        lastCompletedModule: String?
    ): List<Lesson> {
        if (dueLessons.size <= 1) return dueLessons

        val buckets = dueLessons
            .groupBy { it.module }
            .mapValues { (_, moduleLessons) ->
                ArrayDeque(
                    moduleLessons.sortedWith(
                        compareBy<Lesson> { progressMap[it.id]?.nextReviewAt ?: Long.MAX_VALUE }
                            .thenBy { it.wave }
                            .thenBy { it.orderIndex }
                    )
                )
            }

        val moduleOrder = buckets.entries
            .sortedBy { (_, queue) ->
                progressMap[queue.first().id]?.nextReviewAt ?: Long.MAX_VALUE
            }
            .map { it.key }
            .toMutableList()

        // Avoid serving the exact same module back-to-back when another module has due reviews.
        if (lastCompletedModule != null && moduleOrder.size > 1 && moduleOrder.first() == lastCompletedModule) {
            moduleOrder.removeAt(0)
            moduleOrder.add(lastCompletedModule)
        }

        val result = mutableListOf<Lesson>()
        var remaining = true
        while (remaining) {
            remaining = false
            for (moduleName in moduleOrder) {
                val queue = buckets[moduleName]
                if (queue != null && queue.isNotEmpty()) {
                    result.add(queue.removeFirst())
                    if (queue.isNotEmpty()) remaining = true
                }
            }
        }
        return result
    }

    companion object {
        const val BACKLOG_THRESHOLD = 25
        const val BOSS_W1_ID = "boss_w1_quarterly_audit"
    }
}
