package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FinDataDatabase
import com.example.data.model.AppTab
import com.example.data.model.EnergyMode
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
    val activeLessonIsPinned: Boolean = false,
    val activeLessonIsDueReview: Boolean = false,
    val dueReviewsCount: Int = 0,
    val cardStep: Int = 1,
    val selectedOptionId: String? = null,
    val auditSearchQuery: String = "",
    val selectedAuditTag: String? = null,
    val checkedRedFlags: Set<String> = emptySet(),
    val availableAuditTags: List<String> = emptyList(),
    val filteredAuditLessons: List<Lesson> = emptyList(),
    val showStreakDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val lastImportResult: ImportResult? = null
)

private data class LocalInteractionState(
    val selectedTab: AppTab = AppTab.TODAY,
    val energyMode: EnergyMode = EnergyMode.STANDARD,
    val pinnedLessonId: String? = null,
    val cardStep: Int = 1,
    val selectedOptionId: String? = null,
    val auditSearchQuery: String = "",
    val selectedAuditTag: String? = null,
    val checkedRedFlags: Set<String> = emptySet(),
    val showStreakDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val lastImportResult: ImportResult? = null
)

class FinDataViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FinDataRepository(FinDataDatabase.getInstance(application))
    private val interactionState = MutableStateFlow(LocalInteractionState())
    private val initialized = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.initializeIfNeeded()
            initialized.value = true
        }
    }

    val uiState: StateFlow<FinDataUiState> = combine(
        initialized,
        repository.lessonsFlow,
        repository.progressMapFlow,
        repository.streakStateFlow,
        interactionState
    ) { isReady, lessons, progressMap, streakState, local ->
        val now = System.currentTimeMillis()

        val eligibleForMode = when (local.energyMode) {
            EnergyMode.FATIGUE -> lessons.filter { it.fatigueFriendly && it.cognitiveLoad <= 2 }
            EnergyMode.STANDARD, EnergyMode.AUDIT -> lessons
        }

        val dueReviews = eligibleForMode
            .filter { lesson ->
                val p = progressMap[lesson.id]
                p?.nextReviewAt != null && p.nextReviewAt <= now
            }
            .sortedBy { progressMap[it.id]?.nextReviewAt ?: Long.MAX_VALUE }

        val pinnedLesson = local.pinnedLessonId?.let { id -> lessons.firstOrNull { it.id == id } }

        val nextUncompleted = eligibleForMode
            .filter { lesson ->
                val p = progressMap[lesson.id]
                val isUncompleted = p == null || p.status == LessonStatus.NEW
                val prereqsMet = lesson.prerequisites.all { preId ->
                    val preStatus = progressMap[preId]?.status
                    preStatus == LessonStatus.MASTERED || preStatus == LessonStatus.REVIEW
                }
                isUncompleted && prereqsMet
            }
            .sortedWith(compareBy<Lesson> { it.wave }.thenBy { it.orderIndex })
            .firstOrNull()

        val activeLesson = pinnedLesson ?: dueReviews.firstOrNull() ?: nextUncompleted
        val isDue = activeLesson != null && dueReviews.any { it.id == activeLesson.id }

        val preferredTagOrder = listOf(
            "SQL", "JOIN", "DAX", "Power Query", "P&L", "Cash Flow", "Маржа", "Power BI", "Модель даних"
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
            isLoading = !isReady,
            selectedTab = local.selectedTab,
            energyMode = local.energyMode,
            lessons = lessons,
            progressMap = progressMap,
            streakState = streakState,
            activeLesson = activeLesson,
            activeLessonIsPinned = pinnedLesson != null,
            activeLessonIsDueReview = isDue,
            dueReviewsCount = dueReviews.size,
            cardStep = local.cardStep,
            selectedOptionId = local.selectedOptionId,
            auditSearchQuery = local.auditSearchQuery,
            selectedAuditTag = local.selectedAuditTag,
            checkedRedFlags = local.checkedRedFlags,
            availableAuditTags = orderedTags,
            filteredAuditLessons = filteredAudit,
            showStreakDialog = local.showStreakDialog,
            showImportDialog = local.showImportDialog,
            lastImportResult = local.lastImportResult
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
            state.copy(selectedTab = tab, energyMode = updatedMode)
        }
    }

    fun selectEnergyMode(mode: EnergyMode) {
        interactionState.update { state ->
            state.copy(
                energyMode = mode,
                pinnedLessonId = if (mode == EnergyMode.AUDIT) state.pinnedLessonId else null,
                cardStep = 1,
                selectedOptionId = null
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
        val current = uiState.value
        val lesson = current.activeLesson ?: return
        val selectedOption = lesson.scenarioQuestion.options.firstOrNull { it.id == current.selectedOptionId }
        val wasCorrect = selectedOption?.isCorrect == true

        viewModelScope.launch {
            repository.recordLessonOutcome(
                lessonId = lesson.id,
                remembered = remembered,
                answerCorrect = wasCorrect
            )
            interactionState.update {
                it.copy(
                    pinnedLessonId = null,
                    cardStep = 1,
                    selectedOptionId = null
                )
            }
        }
    }

    fun startQuickReviewAnyCard() {
        val state = uiState.value
        val pool = if (state.energyMode == EnergyMode.FATIGUE) {
            state.lessons.filter { it.fatigueFriendly && it.cognitiveLoad <= 2 }
        } else {
            state.lessons
        }
        val oldestReviewed = pool.minByOrNull { state.progressMap[it.id]?.lastReviewedAt ?: 0L }
            ?: state.lessons.firstOrNull()
            ?: return

        interactionState.update {
            it.copy(
                pinnedLessonId = oldestReviewed.id,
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
        interactionState.update { state ->
            val updated = if (flagKey in state.checkedRedFlags) {
                state.checkedRedFlags - flagKey
            } else {
                state.checkedRedFlags + flagKey
            }
            state.copy(checkedRedFlags = updated)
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
}
