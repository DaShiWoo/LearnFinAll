package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.model.Lesson
import com.example.data.model.ScenarioOption
import com.example.ui.FinDataUiState
import com.example.ui.components.AiRedFlagCard
import com.example.ui.components.CodeSnippetBox
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate750
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodayScreen(
    uiState: FinDataUiState,
    onSelectEnergyMode: (EnergyMode) -> Unit,
    onSetCardStep: (Int) -> Unit,
    onSelectOption: (String) -> Unit,
    onCompleteLesson: (remembered: Boolean) -> Unit,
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
                                contentDescription = "Повернутися до черги",
                                tint = Sky400,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Відкрито з бази · Повернутись до черги дня",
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
                        onReviewAgain = onStartQuickReview,
                        onOpenLibrary = onOpenLibraryTab
                    )
                } else {
                    LessonCardContainer(
                        lesson = activeLesson,
                        energyMode = uiState.energyMode,
                        isDueReview = uiState.activeLessonIsDueReview,
                        cardStep = uiState.cardStep,
                        selectedOptionId = uiState.selectedOptionId,
                        checkedRedFlags = uiState.checkedRedFlags,
                        onSetCardStep = onSetCardStep,
                        onSelectOption = onSelectOption,
                        onCompleteLesson = onCompleteLesson,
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
                label = "Голова квадратна",
                subLabel = "2 хв",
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
                label = "Норм",
                subLabel = "5 хв",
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
                label = "Перевірка задачі",
                subLabel = "ШІ-аудит",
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

@Composable
private fun LessonCardContainer(
    lesson: Lesson,
    energyMode: EnergyMode,
    isDueReview: Boolean,
    cardStep: Int,
    selectedOptionId: String?,
    checkedRedFlags: Set<String>,
    onSetCardStep: (Int) -> Unit,
    onSelectOption: (String) -> Unit,
    onCompleteLesson: (Boolean) -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onToggleRedFlag: (String) -> Unit
) {
    val isFatigue = energyMode == EnergyMode.FATIGUE
    val totalSteps = if (isFatigue) 2 else 3
    val safeStep = cardStep.coerceIn(1, totalSteps)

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
                            text = lesson.module,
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
                            text = if (isDueReview) "Повторення" else "Хвиля ${lesson.wave}",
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
                        text = if (isFatigue) "2 хв" else "5 хв",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            // Title
            Text(
                text = lesson.title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // Step Progress Pills
            val stepLabels = if (isFatigue) {
                listOf("1 · Суть і ШІ", "2 · Перевірка")
            } else {
                listOf("1 · Суть", "2 · Аудит ШІ", "3 · Перевірка")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepLabels.forEachIndexed { idx, stepLabel ->
                    val stepNumber = idx + 1
                    val isActive = safeStep == stepNumber
                    val isPassed = safeStep > stepNumber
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
                            .clickable { onSetCardStep(stepNumber) }
                            .testTag("card_step_pill_$stepNumber")
                    ) {
                        Text(
                            text = stepLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isActive -> Sky300
                                isPassed -> Emerald400
                                else -> TextMuted
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }

            // Animated Step Body
            AnimatedContent(
                targetState = Pair(lesson.id, safeStep),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "lesson_step_content"
            ) { (_, currentStep) ->
                if (isFatigue) {
                    when (currentStep) {
                        1 -> FatigueStepOne(
                            lesson = lesson,
                            checkedRedFlags = checkedRedFlags,
                            onCopyPrompt = onCopyPrompt,
                            onNext = { onSetCardStep(2) }
                        )
                        else -> ScenarioStep(
                            lesson = lesson,
                            selectedOptionId = selectedOptionId,
                            onSelectOption = onSelectOption,
                            onCompleteLesson = onCompleteLesson
                        )
                    }
                } else {
                    when (currentStep) {
                        1 -> StandardStepOne(
                            lesson = lesson,
                            onCopyCode = onCopyCode,
                            onNext = { onSetCardStep(2) }
                        )
                        2 -> StandardStepTwo(
                            lesson = lesson,
                            checkedRedFlags = checkedRedFlags,
                            onToggleRedFlag = onToggleRedFlag,
                            onCopyPrompt = onCopyPrompt,
                            onNext = { onSetCardStep(3) }
                        )
                        else -> ScenarioStep(
                            lesson = lesson,
                            selectedOptionId = selectedOptionId,
                            onSelectOption = onSelectOption,
                            onCompleteLesson = onCompleteLesson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FatigueStepOne(
    lesson: Lesson,
    checkedRedFlags: Set<String>,
    onCopyPrompt: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1-Sentence TL;DR box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "СУТЬ В ОДНОМУ РЕЧЕННІ (TL;DR)",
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

        // Compact AI Agent Red Flag box
        AiRedFlagCard(
            lessonId = lesson.id,
            audit = lesson.aiAgentAudit,
            checkedFlags = checkedRedFlags,
            onToggleFlag = null,
            onCopyPrompt = onCopyPrompt,
            compactMode = true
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
                .testTag("step_next_to_quiz")
        ) {
            Text(
                text = "Швидка перевірка (1 питання)",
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
private fun StandardStepOne(
    lesson: Lesson,
    onCopyCode: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Plain Explanation
        Text(
            text = lesson.plainExplanation,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )

        // Concrete Numeric Example
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.35f)),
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
                        text = "ПРИКЛАД У ЦИФРАХ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = lesson.numericExample,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        if (!lesson.codeSnippet.isNullOrBlank()) {
            CodeSnippetBox(
                code = lesson.codeSnippet,
                language = lesson.codeLanguage,
                onCopyClick = onCopyCode
            )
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
                .testTag("step_next_to_audit")
        ) {
            Text(
                text = "Далі: де часто лажає ШІ",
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
private fun StandardStepTwo(
    lesson: Lesson,
    checkedRedFlags: Set<String>,
    onToggleRedFlag: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AiRedFlagCard(
            lessonId = lesson.id,
            audit = lesson.aiAgentAudit,
            checkedFlags = checkedRedFlags,
            onToggleFlag = onToggleRedFlag,
            onCopyPrompt = onCopyPrompt,
            compactMode = false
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
                .testTag("step_next_to_quiz")
        ) {
            Text(
                text = "Далі: практичне питання",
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
private fun ScenarioStep(
    lesson: Lesson,
    selectedOptionId: String?,
    onSelectOption: (String) -> Unit,
    onCompleteLesson: (remembered: Boolean) -> Unit
) {
    val question = lesson.scenarioQuestion
    val selectedOption = question.options.firstOrNull { it.id == selectedOptionId }
    val hasAnswered = selectedOption != null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "РОБОЧА СИТУАЦІЯ",
            style = MaterialTheme.typography.labelSmall,
            color = Sky300,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = question.prompt,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEach { option ->
                ScenarioOptionCard(
                    option = option,
                    isSelected = option.id == selectedOptionId,
                    revealResult = hasAnswered,
                    onClick = { onSelectOption(option.id) }
                )
            }
        }

        AnimatedVisibility(visible = selectedOption != null) {
            if (selectedOption != null) {
                val isCorrect = selectedOption.isCorrect
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCorrect) EmeraldContainer else RoseContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isCorrect) Emerald500.copy(alpha = 0.7f) else Rose400.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scenario_feedback_box")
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
                                imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (isCorrect) Emerald400 else Rose400,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isCorrect) "Правильно!" else "Є підводний камінь",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCorrect) Emerald400 else Rose400
                            )
                        }
                        Text(
                            text = selectedOption.feedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = hasAnswered) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onCompleteLesson(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = OnEmerald
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("action_remembered_button")
                ) {
                    Text(
                        text = "Запам'ятав (далі)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedButton(
                    onClick = { onCompleteLesson(false) },
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Amber400
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("action_confused_button")
                ) {
                    Text(
                        text = "Плутаюсь (повторити завтра)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenarioOptionCard(
    option: ScenarioOption,
    isSelected: Boolean,
    revealResult: Boolean,
    onClick: () -> Unit
) {
    val containerColor = when {
        revealResult && option.isCorrect -> EmeraldContainer.copy(alpha = 0.8f)
        revealResult && isSelected && !option.isCorrect -> RoseContainer.copy(alpha = 0.85f)
        isSelected -> SkyContainer
        else -> Slate850
    }
    val borderColor = when {
        revealResult && option.isCorrect -> Emerald500
        revealResult && isSelected && !option.isCorrect -> Rose400
        isSelected -> Sky400
        else -> Slate700
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("scenario_option_${option.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Slate750
            ) {
                Text(
                    text = option.id.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (revealResult && option.isCorrect) Emerald400 else TextPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Text(
                text = option.text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EveningCompleteState(
    completedToday: Int,
    isFatigueMode: Boolean,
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
                    contentDescription = "Вечірнє навчання завершено",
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
                    text = if (isFatigueMode) {
                        "Усі легкі картки на сьогодні пройдено!"
                    } else {
                        "На сьогодні все — мозок вільний!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = if (completedToday > 0) {
                        "Сьогодні пройдено карток: $completedToday. Краще зупинитися вчасно, ніж вигоріти — завтра черга повторень оновиться автоматично."
                    } else {
                        "Усі доступні уроки вже заплановані на наступні повторення. Можеш переключити режим або імпортувати нові уроки у базі."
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
                    Text("Повторити картку ще раз", style = MaterialTheme.typography.titleSmall)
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
                    Text("Відкрити Базу / Імпорт JSON", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
