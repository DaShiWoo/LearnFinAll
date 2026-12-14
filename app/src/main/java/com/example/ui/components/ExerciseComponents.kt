package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BossAuditChallenge
import com.example.data.model.BugHunterChallenge
import com.example.data.model.FreeRecallChallenge
import com.example.data.model.FsrsRating
import com.example.data.model.ScenarioOption
import com.example.data.model.ScenarioQuestion
import com.example.data.model.VisualSpec
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate750
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun formatFsrsIntervalUkrainian(days: Int): String {
    return when {
        days <= 1 -> "1 день"
        days in 2..4 -> "$days дні"
        days < 14 -> "$days днів"
        days < 30 -> "${days / 7} тиж."
        days < 365 -> "${(days / 30).coerceAtLeast(1)} міс."
        else -> "${(days / 365).coerceAtLeast(1)} р."
    }
}

fun formatFsrsInterval(days: Int, language: AppLanguage): String {
    if (language == AppLanguage.UK) return formatFsrsIntervalUkrainian(days)
    return when {
        days <= 1 -> "1 day"
        days < 14 -> "$days days"
        days < 30 -> "${days / 7}w"
        days < 365 -> "${(days / 30).coerceAtLeast(1)}mo"
        else -> "${(days / 365).coerceAtLeast(1)}y"
    }
}

@Composable
fun FsrsRatingBar(
    intervalPreviews: Map<FsrsRating, Int>,
    onRate: (FsrsRating) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = tr("ЯК ЗАЙШЛА ЦЯ ТЕМА? (FSRS-ПОВТОРЕННЯ)", "HOW WELL DID IT CLICK? (FSRS REVIEW)"),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FsrsRatingButton(
                title = tr("Знову", "Again"),
                intervalText = formatFsrsInterval(intervalPreviews[FsrsRating.AGAIN] ?: 1, lang),
                accentColor = Rose300,
                containerColor = RoseContainer,
                onClick = { onRate(FsrsRating.AGAIN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fsrs_rate_again")
            )
            FsrsRatingButton(
                title = tr("Важко", "Hard"),
                intervalText = formatFsrsInterval(intervalPreviews[FsrsRating.HARD] ?: 1, lang),
                accentColor = Amber400,
                containerColor = AmberContainer,
                onClick = { onRate(FsrsRating.HARD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fsrs_rate_hard")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FsrsRatingButton(
                title = tr("Добре", "Good"),
                intervalText = formatFsrsInterval(intervalPreviews[FsrsRating.GOOD] ?: 3, lang),
                accentColor = Sky400,
                containerColor = SkyContainer,
                onClick = { onRate(FsrsRating.GOOD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fsrs_rate_good")
            )
            FsrsRatingButton(
                title = tr("Легко", "Easy"),
                intervalText = formatFsrsInterval(intervalPreviews[FsrsRating.EASY] ?: 7, lang),
                accentColor = Emerald400,
                containerColor = EmeraldContainer,
                onClick = { onRate(FsrsRating.EASY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fsrs_rate_easy")
            )
        }
    }
}

@Composable
private fun FsrsRatingButton(
    title: String,
    intervalText: String,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = intervalText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}

@Composable
fun BugHunterExerciseView(
    lessonId: String,
    challenge: BugHunterChallenge,
    intervalPreviews: Map<FsrsRating, Int>,
    onRate: (FsrsRating, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var tappedLineNo by remember(lessonId) { mutableStateOf<Int?>(null) }
    var bugFound by remember(lessonId) { mutableStateOf(false) }
    var wrongAttempts by remember(lessonId) { mutableStateOf(0) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.BugReport,
                contentDescription = null,
                tint = Amber400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tr("ПОЛЮВАННЯ НА БАГ (BUG HUNTER)", "BUG HUNTER CHALLENGE"),
                style = MaterialTheme.typography.labelSmall,
                color = Amber400,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = challenge.instruction,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate950,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                challenge.lines.forEach { line ->
                    val isSelected = tappedLineNo == line.lineNo
                    val showBugHighlight = (bugFound && line.isBug) || (isSelected && line.isBug)
                    val showMissHighlight = isSelected && !line.isBug && !bugFound

                    val rowBg = when {
                        showBugHighlight -> EmeraldContainer.copy(alpha = 0.85f)
                        showMissHighlight -> RoseContainer.copy(alpha = 0.75f)
                        else -> Color.Transparent
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable(enabled = !bugFound) {
                                tappedLineNo = line.lineNo
                                if (line.isBug) {
                                    bugFound = true
                                } else {
                                    wrongAttempts += 1
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("bug_hunter_line_${line.lineNo}"),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = line.lineNo.toString().padStart(2, ' '),
                            style = CodeTextStyle,
                            color = if (showBugHighlight) Emerald400 else TextMuted
                        )
                        Text(
                            text = line.text,
                            style = CodeTextStyle,
                            color = when {
                                showBugHighlight -> Emerald400
                                showMissHighlight -> Rose400
                                else -> TextPrimary
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (showBugHighlight) {
                            Icon(
                                imageVector = Icons.Filled.BugReport,
                                contentDescription = tr("Баг знайдено", "Bug found"),
                                tint = Emerald400,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = tappedLineNo != null && !bugFound) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoseContainer,
                border = BorderStroke(1.dp, Rose400.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        "Рядок #$tappedLineNo виглядає безпечно — придивись уважніше до логіки з'єднання чи формули.",
                        "Line #$tappedLineNo looks safe — check the join, filter, or formula logic closer."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Rose300,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        AnimatedVisibility(visible = bugFound) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bug_hunter_explanation")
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
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Emerald400,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr("Баг спіймано!", "Bug caught!"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Emerald400
                            )
                        }
                        Text(
                            text = challenge.fixExplanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }

                FsrsRatingBar(
                    intervalPreviews = intervalPreviews,
                    onRate = { rating -> onRate(rating, wrongAttempts == 0) }
                )
            }
        }
    }
}

@Composable
fun BossAuditExerciseView(
    lessonId: String,
    challenge: BossAuditChallenge,
    rewardAlreadyClaimed: Boolean,
    intervalPreviews: Map<FsrsRating, Int>,
    onAllSabotagesFound: () -> Unit,
    onRate: (FsrsRating, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIds by remember(lessonId) { mutableStateOf(setOf<String>()) }
    var submitted by remember(lessonId) { mutableStateOf(false) }
    var rewardClaimedDuringAttempt by remember(lessonId) { mutableStateOf(false) }

    val sabotageIds = remember(challenge) {
        challenge.items.filter { it.isSabotage }.map { it.id }.toSet()
    }
    val foundAllSabotagesCleanly = submitted && selectedIds == sabotageIds

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = Rose400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (rewardAlreadyClaimed && !rewardClaimedDuringAttempt) {
                    tr("BOSS-АУДИТ (НАГОРОДУ ВЖЕ ОТРИМАНО)", "BOSS AUDIT (REWARD CLAIMED)")
                } else {
                    tr("BOSS-АУДИТ (+150 XP ТА +1 ЗАМОРОЗКА)", "BOSS AUDIT (+150 XP & +1 FREEZE)")
                },
                style = MaterialTheme.typography.labelSmall,
                color = Rose400,
                fontWeight = FontWeight.Bold
            )
        }

        // Reported headline box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Amber400.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = challenge.reportTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = challenge.reportedFigure,
                    style = MaterialTheme.typography.titleLarge,
                    color = Amber400
                )
                Text(
                    text = tr(
                        "Познач усі пункти, де ШІ або звіт спотворив цифри:",
                        "Check every line where AI or the report distorted the numbers:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            challenge.items.forEach { item ->
                val isSelected = item.id in selectedIds
                val borderColor = when {
                    submitted && item.isSabotage && isSelected -> Emerald500
                    submitted && item.isSabotage && !isSelected -> Amber400
                    submitted && !item.isSabotage && isSelected -> Rose400
                    isSelected -> Sky400
                    else -> Slate700
                }
                val bgColor = when {
                    submitted && item.isSabotage && isSelected -> EmeraldContainer.copy(alpha = 0.75f)
                    submitted && item.isSabotage && !isSelected -> AmberContainer.copy(alpha = 0.75f)
                    submitted && !item.isSabotage && isSelected -> RoseContainer.copy(alpha = 0.75f)
                    isSelected -> SkyContainer.copy(alpha = 0.75f)
                    else -> Slate850
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !submitted) {
                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                        }
                        .testTag("boss_audit_item_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = if (isSelected) "Позначено як саботаж" else "Не позначено",
                                tint = if (isSelected) Sky400 else TextMuted,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (submitted) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 30.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isSabotage) Icons.Filled.GppBad else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (item.isSabotage) Amber400 else Emerald400,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = item.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!submitted) {
            Button(
                onClick = {
                    submitted = true
                    if (selectedIds == sabotageIds && !rewardAlreadyClaimed) {
                        rewardClaimedDuringAttempt = true
                        onAllSabotagesFound()
                    }
                },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sky400,
                    contentColor = OnSky
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("boss_audit_submit_button")
            ) {
                Text(
                    text = tr(
                        "Перевірити аудит (${selectedIds.size} обрано)",
                        "Verify Audit (${selectedIds.size} selected)"
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (foundAllSabotagesCleanly) EmeraldContainer else AmberContainer,
                border = BorderStroke(
                    1.dp,
                    if (foundAllSabotagesCleanly) Emerald500.copy(alpha = 0.7f) else Amber400.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boss_audit_summary_box")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when {
                            foundAllSabotagesCleanly && rewardClaimedDuringAttempt ->
                                tr(
                                    "Ідеальний аудит! +150 XP та +1 Заморозка серії",
                                    "Flawless audit! +150 XP & +1 Streak Freeze"
                                )
                            foundAllSabotagesCleanly ->
                                tr(
                                    "Ідеальний аудит! (Бонус +150 XP за цього боса вже отримано раніше)",
                                    "Flawless audit! (+150 XP bonus for this boss was already claimed)"
                                )
                            else ->
                                tr(
                                    "Частину пасток пропущено — дивись розбір вище",
                                    "Some traps were missed — review the breakdown above"
                                )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (foundAllSabotagesCleanly) Emerald400 else Amber400
                    )
                    Text(
                        text = challenge.trueFigureSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            if (!foundAllSabotagesCleanly) {
                OutlinedButton(
                    onClick = {
                        selectedIds = emptySet()
                        submitted = false
                    },
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("boss_audit_retry_button")
                ) {
                    Text(tr("Пройти аудит ще раз", "Retry Audit"), style = MaterialTheme.typography.titleSmall)
                }
            }

            FsrsRatingBar(
                intervalPreviews = intervalPreviews,
                onRate = { rating -> onRate(rating, foundAllSabotagesCleanly) }
            )
        }
    }
}

@Composable
fun ScenarioChoiceExerciseView(
    question: ScenarioQuestion,
    selectedOptionId: String?,
    intervalPreviews: Map<FsrsRating, Int>,
    onSelectOption: (String) -> Unit,
    onRate: (FsrsRating, Boolean) -> Unit,
    isQuickAudit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val selectedOption = question.options.firstOrNull { it.id == selectedOptionId }
    val hasAnswered = selectedOption != null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isQuickAudit) {
                tr("ШВИДКИЙ АУДИТ: ПРАВДА ЧИ ПАСТКА?", "QUICK AUDIT: TRUTH OR TRAP?")
            } else {
                tr("РОБОЧА СИТУАЦІЯ", "REAL-WORLD SCENARIO")
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isQuickAudit) Amber400 else Sky300,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = question.prompt,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEach { option ->
                ScenarioOptionItem(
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
                                text = if (isCorrect) tr("Правильно!", "Correct!") else tr("Є підводний камінь", "Watch out for the trap"),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCorrect) Emerald400 else Rose300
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
            FsrsRatingBar(
                intervalPreviews = intervalPreviews,
                onRate = { rating -> onRate(rating, selectedOption?.isCorrect == true) }
            )
        }
    }
}

@Composable
private fun ScenarioOptionItem(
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
fun FreeRecallBlindTestView(
    lessonId: String,
    freeRecall: FreeRecallChallenge,
    intervalPreviews: Map<FsrsRating, Int>,
    onRate: (FsrsRating, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    visualSpec: VisualSpec? = null,
    isFatigueMode: Boolean = false
) {
    var revealed by remember(lessonId) { mutableStateOf(false) }
    var checkedPoints by remember(lessonId) { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SkyContainer,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("free_recall_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NightlightRound,
                    contentDescription = null,
                    tint = Sky400,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = tr("Режим 3-ї ночі (Сліпий тест)", "3 AM Recall Mode (Blind Test)"),
                        style = MaterialTheme.typography.titleSmall,
                        color = Sky300
                    )
                    Text(
                        text = tr(
                            "Ти вже знаєш цю тему (3+ повторень) — згадай відповідь без підказок.",
                            "You already know this topic (3+ reps) — recall the answer without hints."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr("ЗАПИТАННЯ НА ПРИГАДУВАННЯ", "FREE RECALL QUESTION"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = freeRecall.question,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
            }
        }

        if (!revealed) {
            Button(
                onClick = { revealed = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sky400,
                    contentColor = OnSky
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("free_recall_reveal_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Показати еталон", "Reveal Reference Answer"),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("free_recall_ideal_answer")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("ЕТАЛОННА ВІДПОВІДЬ", "REFERENCE ANSWER"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = freeRecall.idealAnswer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )

                    if (freeRecall.keyPoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tr("Відміть, що вдалося згадати:", "Check off what you recalled:"),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        freeRecall.keyPoints.forEachIndexed { idx, point ->
                            val isChecked = idx in checkedPoints
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        checkedPoints = if (isChecked) checkedPoints - idx else checkedPoints + idx
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (isChecked) Emerald400 else TextMuted,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(19.dp)
                                )
                                Text(
                                    text = point,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (visualSpec != null) {
                VisualExplainerCard(
                    spec = visualSpec,
                    isFatigueMode = isFatigueMode
                )
            }

            FsrsRatingBar(
                intervalPreviews = intervalPreviews,
                onRate = { rating -> onRate(rating, rating != FsrsRating.AGAIN) }
            )
        }
    }
}
