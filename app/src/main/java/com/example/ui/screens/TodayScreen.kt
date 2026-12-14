package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EnergyMode
import com.example.data.model.ExerciseTypes
import com.example.data.model.FsrsCardState
import com.example.data.model.FsrsRating
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import com.example.i18n.LessonLocalizer
import com.example.i18n.tr
import com.example.settings.LocalAppLanguage
import com.example.ui.FinDataUiState
import com.example.ui.components.AiRedFlagCard
import com.example.ui.components.BossAuditExerciseView
import com.example.ui.components.BugHunterExerciseView
import com.example.ui.components.CodeSnippetBox
import com.example.ui.components.FreeRecallBlindTestView
import com.example.ui.components.FsrsRatingBar
import com.example.ui.components.ScenarioChoiceExerciseView
import com.example.ui.components.VisualExplainerCard
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnSky
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodayScreen(
    uiState: FinDataUiState,
    onSelectEnergyMode: (EnergyMode) -> Unit,
    onSetCardStep: (Int) -> Unit,
    onSelectOption: (String) -> Unit,
    onRateLesson: (FsrsRating, Boolean?) -> Unit,
    onClaimBossAuditReward: (String) -> Unit,
    onToggleBacklogMode: (Boolean) -> Unit,
    onClearPinnedLesson: () -> Unit,
    onStartQuickReview: () -> Unit,
    onOpenLibraryTab: () -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onAuditSearchChange: (String) -> Unit,
    onAuditTagSelect: (String?) -> Unit,
    onToggleRedFlag: (String) -> Unit,
    onOpenLessonFromAudit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.activeLessonIsPinned) {
        BackHandler(onBack = onClearPinnedLesson)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Non-judgmental Backlog Recovery Banner when dueReviewsCount > 25 (or active)
        if (uiState.dueReviewsCount > 25 || uiState.totalDueReviewsCount > 25 || uiState.backlogModeEnabled) {
            BacklogRecoveryBanner(
                dueCount = maxOf(uiState.dueReviewsCount, uiState.totalDueReviewsCount),
                backlogModeEnabled = uiState.backlogModeEnabled,
                onToggle = onToggleBacklogMode,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
            )
        }

        // Prominent Energy / Fatigue State Switcher
        EnergyModeSwitcher(
            selectedMode = uiState.energyMode,
            onSelectMode = onSelectEnergyMode,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.energyMode == EnergyMode.AUDIT) {
            AiAuditContent(
                searchQuery = uiState.auditSearchQuery,
                selectedTag = uiState.selectedAuditTag,
                availableTags = uiState.availableAuditTags,
                filteredLessons = uiState.filteredAuditLessons,
                checkedRedFlags = uiState.checkedRedFlags,
                onSearchQueryChange = onAuditSearchChange,
                onSelectTag = onAuditTagSelect,
                onToggleRedFlag = onToggleRedFlag,
                onCopyPrompt = onCopyPrompt,
                onOpenLesson = onOpenLessonFromAudit,
                showHeaderBanner = false
            )
        } else {
            val activeLesson = uiState.activeLesson
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.activeLessonIsPinned) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkyContainer,
                        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClearPinnedLesson)
                            .testTag("pinned_lesson_back_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Повернутися до черги", "Back to daily queue"),
                                tint = Sky400,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(
                                    "Відкрито з бази · Повернутись до черги дня",
                                    "Opened from Library · Back to daily queue"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = Sky300
                            )
                        }
                    }
                }

                if (activeLesson == null) {
                    EveningCompleteState(
                        completedToday = uiState.streakState.completedTodayCount,
                        isFatigueMode = uiState.energyMode == EnergyMode.FATIGUE,
                        isNewCardCapReached = uiState.isNewCardCapReached,
                        dailyNewLimit = uiState.streakState.dailyNewCardLimit,
                        onReviewAgain = onStartQuickReview,
                        onOpenLibrary = onOpenLibraryTab
                    )
                } else {
                    LessonCardContainer(
                        lesson = activeLesson,
                        progress = uiState.activeLessonProgress,
                        energyMode = uiState.energyMode,
                        isDueReview = uiState.activeLessonIsDueReview,
                        cardStep = uiState.cardStep,
                        selectedOptionId = uiState.selectedOptionId,
                        checkedRedFlags = uiState.checkedRedFlags,
                        intervalPreviews = uiState.fsrsIntervalPreviews,
                        bossAuditRewardClaimed = (uiState.activeLessonProgress?.bossRewardClaimed == true) ||
                            (uiState.bossAuditRewardClaimedForLessonId == activeLesson.id),
                        onSetCardStep = onSetCardStep,
                        onSelectOption = onSelectOption,
                        onRateLesson = onRateLesson,
                        onClaimBossAuditReward = { onClaimBossAuditReward(activeLesson.id) },
                        onCopyCode = onCopyCode,
                        onCopyPrompt = onCopyPrompt,
                        onToggleRedFlag = onToggleRedFlag
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BacklogRecoveryBanner(
    dueCount: Int,
    backlogModeEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SkyContainer.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backlog_recovery_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Spa,
                contentDescription = null,
                tint = Emerald400,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr(
                        "Режим розгрібання завалу (0 нових карток)",
                        "Backlog Catch-Up Mode (0 new cards)"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = tr(
                        "Накопичилось $dueCount повторень — без стресу, спокійно розберемо по кілька карток за вечір.",
                        "$dueCount reviews piled up — no stress, let's calmly clear a few cards each evening."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = backlogModeEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnSky,
                    checkedTrackColor = Emerald400,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Slate700
                ),
                modifier = Modifier.testTag("backlog_recovery_switch")
            )
        }
    }
}

@Composable
private fun EnergyModeSwitcher(
    selectedMode: EnergyMode,
    onSelectMode: (EnergyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EnergyModePill(
                label = tr("Голова квадратна", "Low Energy"),
                subLabel = tr("2 хв", "2 min"),
                icon = Icons.Filled.Bedtime,
                selected = selectedMode == EnergyMode.FATIGUE,
                accentColor = Emerald400,
                selectedContainer = EmeraldContainer,
                onClick = { onSelectMode(EnergyMode.FATIGUE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("energy_mode_fatigue")
            )
            EnergyModePill(
                label = tr("Норм", "Standard"),
                subLabel = tr("5 хв", "5 min"),
                icon = Icons.Filled.Bolt,
                selected = selectedMode == EnergyMode.STANDARD,
                accentColor = Sky400,
                selectedContainer = SkyContainer,
                onClick = { onSelectMode(EnergyMode.STANDARD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("energy_mode_standard")
            )
            EnergyModePill(
                label = tr("Перевірка задачі", "Task Check"),
                subLabel = tr("ШІ-аудит", "AI Audit"),
                icon = Icons.Filled.FactCheck,
                selected = selectedMode == EnergyMode.AUDIT,
                accentColor = Amber400,
                selectedContainer = AmberContainer,
                onClick = { onSelectMode(EnergyMode.AUDIT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("energy_mode_audit")
            )
        }
    }
}

@Composable
private fun EnergyModePill(
    label: String,
    subLabel: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    selectedContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedContainer else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)) else null,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor else TextMuted,
                maxLines = 1
            )
        }
    }
}

private data class StepSpec(
    val stepId: Int,
    val shortLabel: String
)

@Composable
private fun LessonCardContainer(
    lesson: Lesson,
    progress: LessonProgress?,
    energyMode: EnergyMode,
    isDueReview: Boolean,
    cardStep: Int,
    selectedOptionId: String?,
    checkedRedFlags: Set<String>,
    intervalPreviews: Map<FsrsRating, Int>,
    bossAuditRewardClaimed: Boolean,
    onSetCardStep: (Int) -> Unit,
    onSelectOption: (String) -> Unit,
    onRateLesson: (FsrsRating, Boolean?) -> Unit,
    onClaimBossAuditReward: () -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onToggleRedFlag: (String) -> Unit
) {
    val isFatigue = energyMode == EnergyMode.FATIGUE
    val isLeech = progress?.isLeech == true
    val isBlindTestEligible = (progress?.reps ?: 0) >= 3 &&
        progress?.fsrsState == FsrsCardState.REVIEW &&
        progress?.status == LessonStatus.MASTERED &&
        (progress?.stability ?: 0.0) >= 4.0 &&
        lesson.freeRecall?.question?.isNotBlank() == true &&
        lesson.freeRecall.idealAnswer.isNotBlank()

    // When a card is a leech, force Step 1 (ELI5) before the user can proceed or retry.
    var leechStep1Acknowledged by remember(lesson.id) { mutableStateOf(false) }
    val leechLockedOnStep1 = isLeech && !leechStep1Acknowledged

    LaunchedEffect(lesson.id, leechLockedOnStep1) {
        if (leechLockedOnStep1 && cardStep != 1) {
            onSetCardStep(1)
        }
    }

    val lang = LocalAppLanguage.current
    val visibleSteps = if (isFatigue) {
        listOf(
            StepSpec(1, tr("1 · Простими", "1 · Simple")),
            StepSpec(3, tr("2 · ШІ-пастка", "2 · AI Trap")),
            StepSpec(4, tr("3 · Практика", "3 · Practice"))
        )
    } else {
        listOf(
            StepSpec(1, tr("1 · Простими", "1 · Simple")),
            StepSpec(2, tr("2 · Кейс UA", "2 · Case")),
            StepSpec(3, tr("3 · ШІ", "3 · AI")),
            StepSpec(4, tr("4 · Гра", "4 · Game"))
        )
    }

    val effectiveStep = when {
        leechLockedOnStep1 -> 1
        isFatigue && cardStep == 2 -> 3
        else -> cardStep.coerceIn(1, 4)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_card_${lesson.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Metadata Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SkyContainer
                    ) {
                        Text(
                            text = LessonLocalizer.localizedModule(lesson.module, lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = Sky300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDueReview) AmberContainer else EmeraldContainer
                    ) {
                        Text(
                            text = if (isDueReview) {
                                tr("FSRS Повторення", "FSRS Review")
                            } else {
                                tr("Хвиля ${lesson.wave}", "Wave ${lesson.wave}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDueReview) Amber400 else Emerald400,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isFatigue) tr("2 хв", "2 min") else tr("5 хв", "5 min"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            // Warm Leech Banner ("Ремонт розуміння")
            if (isLeech) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leech_repair_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = tr("Ремонт розуміння", "Concept Repair"),
                            tint = Amber400,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = tr("Ремонт розуміння", "Concept Repair"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Amber400
                            )
                            Text(
                                text = tr(
                                    "Ця картка вже ${progress?.lapses ?: 4} рази збивала з пантелику — це нормально! Почнемо спокійно з простої аналогії (Крок 1).",
                                    "This card tripped you up ${progress?.lapses ?: 4} times — totally normal! Let's start calmly from the simple analogy (Step 1)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Title
            Text(
                text = LessonLocalizer.localizedTitle(lesson, lang),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // If reps >= 3 and free_recall != null (and not forced on Leech Step 1), show 3 AM Blind Test directly!
            if (isBlindTestEligible && !leechLockedOnStep1) {
                FreeRecallBlindTestView(
                    lessonId = lesson.id,
                    freeRecall = lesson.freeRecall!!,
                    intervalPreviews = intervalPreviews,
                    onRate = { rating, correct -> onRateLesson(rating, correct) },
                    visualSpec = lesson.visualSpec,
                    isFatigueMode = isFatigue
                )
            } else {
                // 4-Step (or 3-Step in Fatigue) Progress Stepper
                val activeStepIndex = visibleSteps.indexOfFirst { it.stepId == effectiveStep }.coerceAtLeast(0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleSteps.forEachIndexed { idx, spec ->
                        val isActive = spec.stepId == effectiveStep
                        val isPassed = idx < activeStepIndex
                        val canTap = !leechLockedOnStep1 || spec.stepId == 1

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isActive -> SkyContainer
                                isPassed -> EmeraldContainer.copy(alpha = 0.7f)
                                else -> Slate850
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isActive -> Sky400
                                    isPassed -> Emerald500.copy(alpha = 0.5f)
                                    else -> Slate700
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = canTap) { onSetCardStep(spec.stepId) }
                                .testTag("card_step_pill_${spec.stepId}")
                        ) {
                            Text(
                                text = spec.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isActive -> Sky300
                                    isPassed -> Emerald400
                                    !canTap -> TextMuted.copy(alpha = 0.45f)
                                    else -> TextMuted
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                // Animated Step Content
                AnimatedContent(
                    targetState = Pair(lesson.id, effectiveStep),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "lesson_v2_step_content"
                ) { (_, currentStep) ->
                    when (currentStep) {
                        1 -> StepOneEli5(
                            lesson = lesson,
                            isFatigue = isFatigue,
                            isLeechLocked = leechLockedOnStep1,
                            onNext = {
                                if (leechLockedOnStep1) {
                                    leechStep1Acknowledged = true
                                }
                                onSetCardStep(if (isFatigue) 3 else 2)
                            }
                        )
                        2 -> StepTwoUkrainianCase(
                            lesson = lesson,
                            onNext = { onSetCardStep(3) }
                        )
                        3 -> StepThreeAiAudit(
                            lesson = lesson,
                            isFatigue = isFatigue,
                            checkedRedFlags = checkedRedFlags,
                            onToggleRedFlag = onToggleRedFlag,
                            onCopyCode = onCopyCode,
                            onCopyPrompt = onCopyPrompt,
                            onNext = { onSetCardStep(4) }
                        )
                        else -> StepFourMiniGame(
                            lesson = lesson,
                            selectedOptionId = selectedOptionId,
                            intervalPreviews = intervalPreviews,
                            bossAuditRewardClaimed = bossAuditRewardClaimed,
                            onSelectOption = onSelectOption,
                            onClaimBossAuditReward = onClaimBossAuditReward,
                            onRate = onRateLesson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepOneEli5(
    lesson: Lesson,
    isFatigue: Boolean,
    isLeechLocked: Boolean,
    onNext: () -> Unit
) {
    val eli5 = lesson.eli5
    var showFullStoryText by remember(lesson.id, isFatigue) {
        mutableStateOf(lesson.visualSpec == null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (lesson.visualSpec != null) {
            VisualExplainerCard(
                spec = lesson.visualSpec,
                isFatigueMode = isFatigue
            )
        }

        if (eli5 != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eli5_one_rule_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = Emerald400,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("ОДНЕ ПРАВИЛО ЗАМІСТЬ ЛЕКЦІЇ", "ONE RULE INSTEAD OF A LECTURE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = eli5.oneRule,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Full text analogy stays accessible on tap without cluttering the phone screen on launch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate850,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showFullStoryText = !showFullStoryText }
                    .testTag("eli5_story_toggle")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("ТЕКСТОВА АНАЛОГІЯ (ДЛЯ ЧИТАННЯ)", "TEXT ANALOGY (OPTIONAL READ)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky300,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = eli5.analogyTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = if (showFullStoryText) tr("Згорнути ▲", "Hide ▲") else tr("Читати ▼", "Read ▼"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Sky400,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (showFullStoryText) {
                        Text(
                            text = eli5.story,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            // Safe fallback to TL;DR for v1 imported lessons without ELI5 block
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eli5_tldr_fallback")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tr("СУТЬ В ОДНОМУ РЕЧЕННІ (TL;DR)", "KEY TAKEAWAY (TL;DR)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lesson.tldr,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
            }
            if (!isFatigue && lesson.plainExplanation.isNotBlank()) {
                Text(
                    text = lesson.plainExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky400,
                contentColor = OnSky
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("step_1_next_button")
        ) {
            Text(
                text = when {
                    isLeechLocked -> tr("Суть зрозуміла — йдемо далі", "Got the core idea — continue")
                    isFatigue -> tr("Далі: де косячить ШІ", "Next: Where AI slips up")
                    else -> tr("Далі: український кейс", "Next: Practical Case")
                },
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepTwoUkrainianCase(
    lesson: Lesson,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = tr("УКРАЇНСЬКИЙ КЕЙС У ЦИФРАХ", "PRACTICAL CASE IN NUMBERS"),
            style = MaterialTheme.typography.labelSmall,
            color = Sky300,
            fontWeight = FontWeight.Bold
        )

        if (lesson.plainExplanation.isNotBlank()) {
            Text(
                text = lesson.plainExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        if (lesson.numericExample.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate850,
                border = BorderStroke(1.dp, Sky400.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            tint = Sky400,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("ПРИКЛАД У ЦИФРАХ", "NUMERIC EXAMPLE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = lesson.numericExample,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        if (!lesson.uaContextNote.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SkyContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Sky400.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ua_context_note_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = Sky400,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tr("РЕАЛІЇ УКРАЇНСЬКОГО БІЗНЕСУ", "BUSINESS REALITIES (UA)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = lesson.uaContextNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky400,
                contentColor = OnSky
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("step_2_next_button")
        ) {
            Text(
                text = tr("Далі: де косячить ШІ", "Next: Where AI slips up"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepThreeAiAudit(
    lesson: Lesson,
    isFatigue: Boolean,
    checkedRedFlags: Set<String>,
    onToggleRedFlag: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!lesson.codeSnippet.isNullOrBlank()) {
            CodeSnippetBox(
                code = lesson.codeSnippet,
                language = lesson.codeLanguage,
                onCopyClick = onCopyCode
            )
        }

        AiRedFlagCard(
            lessonId = lesson.id,
            audit = lesson.aiAgentAudit,
            checkedFlags = checkedRedFlags,
            onToggleFlag = onToggleRedFlag,
            onCopyPrompt = onCopyPrompt,
            compactMode = isFatigue
        )

        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky400,
                contentColor = OnSky
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("step_3_next_button")
        ) {
            Text(
                text = when (lesson.exerciseType) {
                    ExerciseTypes.BUG_HUNTER -> tr("Далі: зловити баг", "Next: Catch the Bug")
                    ExerciseTypes.BOSS_AUDIT -> tr("Далі: Boss-аудит (+150 XP)", "Next: Boss Audit (+150 XP)")
                    ExerciseTypes.QUICK_AUDIT_TF -> tr("Далі: швидкий аудит", "Next: Quick Audit")
                    else -> tr("Далі: практичне питання", "Next: Practice Question")
                },
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepFourMiniGame(
    lesson: Lesson,
    selectedOptionId: String?,
    intervalPreviews: Map<FsrsRating, Int>,
    bossAuditRewardClaimed: Boolean,
    onSelectOption: (String) -> Unit,
    onClaimBossAuditReward: () -> Unit,
    onRate: (FsrsRating, Boolean?) -> Unit
) {
    val hasValidBugHunter = lesson.bugHunterChallenge?.lines?.any { it.isBug } == true
    val hasValidBossAudit = lesson.bossAuditChallenge?.items?.any { it.isSabotage } == true
    val hasValidScenario = lesson.scenarioQuestion.options.size >= 2

    when {
        lesson.exerciseType == ExerciseTypes.BUG_HUNTER && hasValidBugHunter -> {
            BugHunterExerciseView(
                lessonId = lesson.id,
                challenge = lesson.bugHunterChallenge!!,
                intervalPreviews = intervalPreviews,
                onRate = { rating, correct -> onRate(rating, correct) }
            )
        }
        lesson.exerciseType == ExerciseTypes.BOSS_AUDIT && hasValidBossAudit -> {
            BossAuditExerciseView(
                lessonId = lesson.id,
                challenge = lesson.bossAuditChallenge!!,
                rewardAlreadyClaimed = bossAuditRewardClaimed,
                intervalPreviews = intervalPreviews,
                onAllSabotagesFound = onClaimBossAuditReward,
                onRate = { rating, correct -> onRate(rating, correct) }
            )
        }
        hasValidScenario -> {
            ScenarioChoiceExerciseView(
                question = lesson.scenarioQuestion,
                selectedOptionId = selectedOptionId,
                intervalPreviews = intervalPreviews,
                onSelectOption = onSelectOption,
                onRate = { rating, correct -> onRate(rating, correct) },
                isQuickAudit = lesson.exerciseType == ExerciseTypes.QUICK_AUDIT_TF
            )
        }
        hasValidBugHunter -> {
            BugHunterExerciseView(
                lessonId = lesson.id,
                challenge = lesson.bugHunterChallenge!!,
                intervalPreviews = intervalPreviews,
                onRate = { rating, correct -> onRate(rating, correct) }
            )
        }
        hasValidBossAudit -> {
            BossAuditExerciseView(
                lessonId = lesson.id,
                challenge = lesson.bossAuditChallenge!!,
                rewardAlreadyClaimed = bossAuditRewardClaimed,
                intervalPreviews = intervalPreviews,
                onAllSabotagesFound = onClaimBossAuditReward,
                onRate = { rating, correct -> onRate(rating, correct) }
            )
        }
        lesson.freeRecall != null -> {
            FreeRecallBlindTestView(
                lessonId = lesson.id,
                freeRecall = lesson.freeRecall,
                intervalPreviews = intervalPreviews,
                onRate = { rating, correct -> onRate(rating, correct) }
            )
        }
        else -> {
            FsrsRatingBar(
                intervalPreviews = intervalPreviews,
                onRate = { rating -> onRate(rating, rating != FsrsRating.AGAIN) }
            )
        }
    }
}

@Composable
private fun EveningCompleteState(
    completedToday: Int,
    isFatigueMode: Boolean,
    isNewCardCapReached: Boolean,
    dailyNewLimit: Int,
    onReviewAgain: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("evening_complete_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_evening_complete_1796888026022),
                    contentDescription = tr("Вечірнє навчання завершено", "Evening session complete"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Slate800)
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isNewCardCapReached -> tr(
                            "Денний ліміт нових карток ($dailyNewLimit) виконано!",
                            "Daily new card limit ($dailyNewLimit) reached!"
                        )
                        isFatigueMode -> tr(
                            "Усі легкі картки на сьогодні пройдено!",
                            "All low-energy cards for today are done!"
                        )
                        else -> tr(
                            "На сьогодні все — мозок вільний!",
                            "All done for today — mind free!"
                        )
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = if (completedToday > 0) {
                        tr(
                            "Сьогодні пройдено карток: $completedToday. Краще зупинитися вчасно, ніж вигоріти — FSRS автоматично підготує наступну чергу повторень.",
                            "Cards completed today: $completedToday. Stopping on time beats burnout — FSRS will prepare your next review queue automatically."
                        )
                    } else {
                        tr(
                            "Усі доступні уроки вже заплановані на наступні повторення. Можеш переключити режим або імпортувати нові уроки у базі.",
                            "All available lessons are already scheduled for upcoming reviews. Switch modes or open the Library to pick any lesson."
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Button(
                    onClick = onReviewAgain,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sky400,
                        contentColor = OnSky
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("review_another_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Повторити картку ще раз", "Review Another Card"), style = MaterialTheme.typography.titleSmall)
                }

                OutlinedButton(
                    onClick = onOpenLibrary,
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_library_from_complete_button")
                ) {
                    Text(tr("Відкрити Базу / Імпорт JSON", "Open Library / Import JSON"), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
