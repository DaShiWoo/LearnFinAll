package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiAgentAudit
import com.example.data.model.StreakState
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.Rose400
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class RpgRankInfo(
    val title: String,
    val minXp: Int,
    val nextRankTitle: String?,
    val nextRankXp: Int?,
    val progressToNext: Float
)

fun resolveRpgRank(totalXp: Int, language: AppLanguage = AppLanguage.UK): RpgRankInfo {
    val xp = totalXp.coerceAtLeast(0)
    return when {
        xp >= 1500 -> RpgRankInfo(
            title = language.pick("CFO-Архітектор", "CFO Architect"),
            minXp = 1500,
            nextRankTitle = null,
            nextRankXp = null,
            progressToNext = 1f
        )
        xp >= 800 -> RpgRankInfo(
            title = language.pick("Аудитор ШІ", "AI Auditor"),
            minXp = 800,
            nextRankTitle = language.pick("CFO-Архітектор", "CFO Architect"),
            nextRankXp = 1500,
            progressToNext = ((xp - 800f) / 700f).coerceIn(0f, 1f)
        )
        xp >= 400 -> RpgRankInfo(
            title = language.pick("Мисливець на баги", "Bug Hunter"),
            minXp = 400,
            nextRankTitle = language.pick("Аудитор ШІ", "AI Auditor"),
            nextRankXp = 800,
            progressToNext = ((xp - 400f) / 400f).coerceIn(0f, 1f)
        )
        xp >= 150 -> RpgRankInfo(
            title = language.pick("Молодший аналітик", "Junior Analyst"),
            minXp = 150,
            nextRankTitle = language.pick("Мисливець на баги", "Bug Hunter"),
            nextRankXp = 400,
            progressToNext = ((xp - 150f) / 250f).coerceIn(0f, 1f)
        )
        else -> RpgRankInfo(
            title = language.pick("Стажер", "Trainee"),
            minXp = 0,
            nextRankTitle = language.pick("Молодший аналітик", "Junior Analyst"),
            nextRankXp = 150,
            progressToNext = (xp / 150f).coerceIn(0f, 1f)
        )
    }
}

@Composable
fun FinDataTopHeader(
    streakState: StreakState,
    onStreakClick: () -> Unit,
    onOpenLibraryClick: (() -> Unit)? = null,
    isLibraryActive: Boolean = false,
    onOpenAudioClick: (() -> Unit)? = null,
    isAnyAudioEnabled: Boolean = true,
    onOpenSettingsClick: (() -> Unit)? = null,
    isSettingsActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val goalReached = streakState.completedTodayCount >= streakState.dailyGoal
    val rankInfo = resolveRpgRank(streakState.totalXp, language)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FinData Gym",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Streak + Grace Freeze Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Slate800,
                        border = BorderStroke(
                            1.dp,
                            if (streakState.freezeUsedRecently) Sky400.copy(alpha = 0.7f) else Slate700
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onStreakClick)
                            .testTag("streak_freeze_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = tr("Поточна серія днів", "Current streak"),
                                tint = if (streakState.currentStreak > 0) Amber400 else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${streakState.currentStreak}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate700
                            )
                            Icon(
                                imageVector = Icons.Filled.AcUnit,
                                contentDescription = tr("Заморозка серії", "Streak freeze"),
                                tint = Sky400,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${streakState.graceDaysRemaining}/${streakState.maxGraceDays}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Sky300
                            )
                        }
                    }

                    // Daily Progress Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (goalReached) EmeraldContainer else Slate800,
                        border = BorderStroke(
                            1.dp,
                            if (goalReached) Emerald500.copy(alpha = 0.7f) else Slate700
                        ),
                        modifier = Modifier.testTag("daily_progress_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (goalReached) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = tr("Денну ціль виконано", "Daily goal reached"),
                                    tint = Emerald400,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Sky400)
                                )
                            }
                            Text(
                                text = "${streakState.completedTodayCount}/${streakState.dailyGoal} ${tr("сьог.", "today")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (goalReached) Emerald400 else TextPrimary
                            )
                        }
                    }

                    if (onOpenAudioClick != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAnyAudioEnabled) Slate800 else Slate850,
                            border = BorderStroke(
                                1.dp,
                                if (isAnyAudioEnabled) Sky400.copy(alpha = 0.55f) else Slate700
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenAudioClick)
                                .testTag("header_audio_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isAnyAudioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = tr("Налаштування звуку та музики", "Sound & music controls"),
                                    tint = if (isAnyAudioEnabled) Sky400 else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (onOpenLibraryClick != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isLibraryActive) SkyContainer else Slate800,
                            border = BorderStroke(
                                1.dp,
                                if (isLibraryActive) Sky400 else Slate700
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenLibraryClick)
                                .testTag("header_library_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LibraryBooks,
                                    contentDescription = tr("База уроків та JSON", "Lesson Library & JSON"),
                                    tint = if (isLibraryActive) Sky400 else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (onOpenSettingsClick != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSettingsActive) SkyContainer else Slate800,
                            border = BorderStroke(
                                1.dp,
                                if (isSettingsActive) Sky400 else Slate700
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenSettingsClick)
                                .testTag("header_settings_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = tr("Налаштування", "Settings"),
                                    tint = if (isSettingsActive) Sky400 else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // RPG Rank & XP Progress Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rpg_rank_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MilitaryTech,
                        contentDescription = tr("Поточний ранг", "Current rank"),
                        tint = Emerald400,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rankInfo.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (rankInfo.nextRankXp != null) {
                                    "${streakState.totalXp} / ${rankInfo.nextRankXp} XP"
                                } else {
                                    "${streakState.totalXp} XP · ${tr("Макс.", "Max")}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald400,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("rpg_total_xp_text")
                            )
                        }
                        LinearProgressIndicator(
                            progress = { rankInfo.progressToNext },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = Emerald500,
                            trackColor = Slate700,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CodeSnippetBox(
    code: String,
    language: String?,
    onCopyClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate700),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate850)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = language ?: tr("Код / Формула", "Code / Formula"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky300
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCopyClick(code) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("copy_code_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = tr("Копіювати код", "Copy code"),
                        tint = Sky400,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tr("Копіювати", "Copy"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Sky400
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(
                    text = code,
                    style = CodeTextStyle,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
fun AiRedFlagCard(
    lessonId: String,
    audit: AiAgentAudit,
    checkedFlags: Set<String>,
    onToggleFlag: ((String) -> Unit)?,
    onCopyPrompt: (String) -> Unit,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AmberContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AmberContainer.copy(alpha = 0.65f),
                            Slate850.copy(alpha = 0.95f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Amber400.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = tr("Попередження аудиту ШІ", "AI audit warning"),
                        tint = Amber400,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = tr("ДЕ ЧАСТО ЛАЖАЄ ШІ", "WHERE AI COMMONLY FAILS"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = audit.mistakeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
            }

            Text(
                text = audit.mistakeDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            if (!compactMode && audit.redFlags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("Чекліст перед відправкою звіту:", "Pre-report checklist:"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    audit.redFlags.forEachIndexed { index, flag ->
                        val key = "${lessonId}_$index"
                        val isChecked = key in checkedFlags
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (onToggleFlag != null) {
                                        Modifier.clickable { onToggleFlag(key) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isChecked) {
                                    Icons.Outlined.CheckBox
                                } else {
                                    Icons.Outlined.CheckBoxOutlineBlank
                                },
                                contentDescription = if (isChecked) tr("Перевірено", "Checked") else tr("Не перевірено", "Unchecked"),
                                tint = if (isChecked) Emerald400 else Rose400,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = flag,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isChecked) TextMuted else TextPrimary,
                                textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }

            // Copyable verification prompt box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate950,
                border = BorderStroke(1.dp, Slate700)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tr("Промпт для перевірки ШІ", "AI Verification Prompt"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Sky300
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SkyContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCopyPrompt(audit.verificationPrompt) }
                                .testTag("copy_prompt_${lessonId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = tr("Копіювати промпт", "Copy prompt"),
                                    tint = Sky400,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr("Копіювати промпт", "Copy prompt"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Sky400
                                )
                            }
                        }
                    }
                    Text(
                        text = audit.verificationPrompt,
                        style = CodeTextStyle,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun StreakFreezeDialog(
    streakState: StreakState,
    onUpdateDailyNewCardLimit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val rankInfo = resolveRpgRank(streakState.totalXp, language)
    val clampedLimit = streakState.dailyNewCardLimit.coerceIn(1, 5)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate800,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AcUnit,
                    contentDescription = null,
                    tint = Sky400
                )
                Text(
                    text = tr("Серія, ранг і заморозка", "Streak, Rank & Freeze"),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "У тебе є ${streakState.graceDaysRemaining} із ${streakState.maxGraceDays} днів заморозки. Якщо пропустиш вечір через завал на роботі — серія не згорить у нуль.",
                        "You have ${streakState.graceDaysRemaining} of ${streakState.maxGraceDays} freeze days left. If you miss an evening during a busy workday, your streak stays safe."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(tr("Ранг", "Rank"), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(rankInfo.title, style = MaterialTheme.typography.titleMedium, color = Emerald400)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(tr("Досвід", "XP"), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${streakState.totalXp} XP", style = MaterialTheme.typography.titleMedium, color = Sky400)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(tr("Поточна серія", "Current Streak"), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${streakState.currentStreak} ${tr("дн.", "d")}", style = MaterialTheme.typography.titleMedium, color = Amber400)
                            }
                            Column {
                                Text(tr("Рекорд", "Best"), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${streakState.bestStreak} ${tr("дн.", "d")}", style = MaterialTheme.typography.titleMedium, color = Emerald400)
                            }
                            Column {
                                Text(tr("Заморозка", "Freezes"), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${streakState.graceDaysRemaining}/${streakState.maxGraceDays}", style = MaterialTheme.typography.titleMedium, color = Sky400)
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Ліміт нових карток на день", "Daily New Card Limit"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = tr("Від 1 до 5, щоб не перевантажувати вечір", "1 to 5 cards so evenings stay light"),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateDailyNewCardLimit((clampedLimit - 1).coerceAtLeast(1)) },
                                enabled = clampedLimit > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("daily_new_limit_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = tr("Зменшити ліміт нових карток", "Decrease daily limit"),
                                    tint = if (clampedLimit > 1) Sky400 else TextMuted
                                )
                            }
                            Text(
                                text = "$clampedLimit",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("daily_new_limit_value")
                            )
                            IconButton(
                                onClick = { onUpdateDailyNewCardLimit((clampedLimit + 1).coerceAtMost(5)) },
                                enabled = clampedLimit < 5,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("daily_new_limit_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = tr("Збільшити ліміт нових карток", "Increase daily limit"),
                                    tint = if (clampedLimit < 5) Sky400 else TextMuted
                                )
                            }
                        }
                    }
                }
                Text(
                    text = tr(
                        "Порада: +1 день заморозки нараховується за кожні 5 днів серії або за бездоганне проходження Boss-аудиту (максимум 2).",
                        "Tip: +1 freeze day is earned every 5 streak days or for acing a Boss Audit (max 2)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Sky400),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("streak_dialog_close")
            ) {
                Text(tr("Зрозуміло", "Got it"))
            }
        }
    )
}
