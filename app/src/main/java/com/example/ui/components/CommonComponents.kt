package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiAgentAudit
import com.example.data.model.StreakState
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

@Composable
fun FinDataTopHeader(
    streakState: StreakState,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goalReached = streakState.completedTodayCount >= streakState.dailyGoal
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FinData Gym",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Вечірнє мікро-навчання без води",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Поточна серія днів",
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
                            contentDescription = "Заморозка серії",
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (goalReached) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Денну ціль виконано",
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
                            text = "${streakState.completedTodayCount}/${streakState.dailyGoal} сьог.",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (goalReached) Emerald400 else TextPrimary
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
                    text = language ?: "Код / Формула",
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
                        contentDescription = "Копіювати код",
                        tint = Sky400,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Копіювати",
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
                        contentDescription = "Попередження аудиту ШІ",
                        tint = Amber400,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "ДЕ ЧАСТО ЛАЖАЄ ШІ",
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
                        text = "Чекліст перед відправкою звіту:",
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
                                contentDescription = if (isChecked) "Перевірено" else "Не перевірено",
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
                            text = "Промпт для перевірки ШІ",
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
                                    contentDescription = "Копіювати промпт",
                                    tint = Sky400,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Копіювати промпт",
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
    onDismiss: () -> Unit
) {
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
                    text = "Заморозка серії",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "У тебе є ${streakState.graceDaysRemaining} із ${streakState.maxGraceDays} днів заморозки. Якщо пропустиш вечір через завал на роботі — серія не згорить у нуль.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Поточна серія", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${streakState.currentStreak} дн.", style = MaterialTheme.typography.titleMedium, color = Amber400)
                        }
                        Column {
                            Text("Рекорд", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${streakState.bestStreak} дн.", style = MaterialTheme.typography.titleMedium, color = Emerald400)
                        }
                        Column {
                            Text("Заморозка", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${streakState.graceDaysRemaining}/${streakState.maxGraceDays}", style = MaterialTheme.typography.titleMedium, color = Sky400)
                        }
                    }
                }
                Text(
                    text = "Порада: за кожні 5 днів стабільних занять відновлюється +1 день заморозки (максимум 2).",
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
                Text("Зрозуміло")
            }
        }
    )
}
