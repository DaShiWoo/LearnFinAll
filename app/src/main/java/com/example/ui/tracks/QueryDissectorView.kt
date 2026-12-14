package com.example.ui.tracks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.sandbox.SandboxResult
import com.example.data.sandbox.SqlSandboxEngine
import com.example.i18n.tr
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose300
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun QueryDissectorView(
    spec: QueryDissectorSpec,
    alreadyCompleted: Boolean,
    onAskMentor: (codeFragment: String, contextTitle: String) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(spec.fullCode) { mutableIntStateOf(0) }
    var visitedIndices by remember(spec.fullCode) { mutableStateOf(setOf(0)) }
    var liveSandboxResult by remember(spec.fullCode) { mutableStateOf<SandboxResult?>(null) }
    var isRunningLive by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sandboxEngine = remember { SqlSandboxEngine() }

    val lines = remember(spec.fullCode) { spec.fullCode.lines() }
    val activeSubgoal = spec.subgoals.getOrNull(selectedIdx) ?: return
    val selectedFragment = remember(lines, activeSubgoal) {
        lines.subList(
            (activeSubgoal.startLine - 1).coerceIn(0, lines.lastIndex),
            activeSubgoal.endLine.coerceIn(1, lines.size)
        ).joinToString("\n")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subgoal selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            spec.subgoals.forEachIndexed { idx, sg ->
                val isSelected = idx == selectedIdx
                val visited = idx in visitedIndices
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isSelected -> SkyContainer
                        visited -> EmeraldContainer.copy(alpha = 0.65f)
                        else -> Slate850
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected -> Sky400
                            visited -> Emerald400.copy(alpha = 0.55f)
                            else -> Slate500.copy(alpha = 0.55f)
                        }
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedIdx = idx
                            val nextVisited = visitedIndices + idx
                            visitedIndices = nextVisited
                            if (nextVisited.size == spec.subgoals.size && !alreadyCompleted) {
                                onCompleted()
                            }
                        }
                        .testTag("dissector_subgoal_chip_$idx")
                ) {
                    Text(
                        text = sg.chipLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) Sky300 else TextPrimary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Code block on Slate950 with active subgoal highlight & muted surrounding lines
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate950,
            border = BorderStroke(1.dp, Slate500.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate850)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = spec.codeLanguage,
                        style = MaterialTheme.typography.labelMedium,
                        color = Sky300
                    )
                    Text(
                        text = tr("Рядки ${activeSubgoal.startLine}–${activeSubgoal.endLine}", "Lines ${activeSubgoal.startLine}–${activeSubgoal.endLine}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    lines.forEachIndexed { i, lineText ->
                        val lineNo = i + 1
                        val inRange = lineNo in activeSubgoal.startLine..activeSubgoal.endLine
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (inRange) SkyContainer.copy(alpha = 0.42f) else Color.Transparent
                                )
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lineNo.toString().padStart(2, ' '),
                                style = CodeTextStyle,
                                color = if (inRange) Sky400 else TextMuted.copy(alpha = 0.45f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = lineText,
                                style = CodeTextStyle,
                                color = if (inRange) TextPrimary else TextMuted.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }

        // Intermediate table inspection card
        val (badgeBg, badgeTextColor) = when (activeSubgoal.statusTone) {
            "emerald" -> EmeraldContainer to Emerald400
            "amber" -> AmberContainer to Amber400
            "rose" -> RoseContainer to Rose300
            else -> SkyContainer to Sky300
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeSubgoal.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = activeSubgoal.rowDeltaBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTextColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = activeSubgoal.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                // Compact intermediate table preview
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate950,
                    border = BorderStroke(1.dp, Slate700)
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            activeSubgoal.tableColumns.forEach { col ->
                                Text(
                                    text = col,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Sky300,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        activeSubgoal.tableRows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate850.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional real SQLite verification run
                if (!spec.verificationSql.isNullOrBlank() && !spec.verificationSqlDatasetId.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            isRunningLive = true
                            scope.launch {
                                liveSandboxResult = sandboxEngine.executeQuery(
                                    rawSql = spec.verificationSql,
                                    datasetId = spec.verificationSqlDatasetId
                                )
                                isRunningLive = false
                            }
                        },
                        enabled = !isRunningLive,
                        border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("dissector_run_live_sqlite_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = tr("Виконати в SQLite", "Run in SQLite"),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunningLive) {
                                tr("Виконується...", "Running...")
                            } else {
                                tr("Перевірити весь CTE у локальній SQLite (Offline)", "Verify full CTE in local SQLite (Offline)")
                            }
                        )
                    }

                    liveSandboxResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (res.success) EmeraldContainer.copy(alpha = 0.6f) else RoseContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (res.success) {
                                    tr(
                                        "SQLite підтвердила: ${res.rowCount} рядків за ${res.executionMs} мс · ",
                                        "SQLite verified: ${res.rowCount} rows in ${res.executionMs} ms · "
                                    ) + res.rows.joinToString(" | ") { it.joinToString(" / ") }
                                } else {
                                    res.errorMessage ?: tr("Помилка SQLite", "SQLite error")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (res.success) Emerald400 else Rose300,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Direct handoff to Gemini AI Mentor with the selected code fragment
                Button(
                    onClick = { onAskMentor(selectedFragment, activeSubgoal.title) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sky400,
                        contentColor = OnSky
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("dissector_ask_mentor_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = tr("Пояснити у ШІ-ментора", "Explain with AI Mentor"),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Пояснити цей шматок у ШІ-ментора", "Explain this snippet with AI Mentor"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (alreadyCompleted || visitedIndices.size == spec.subgoals.size) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = tr("Розібрано", "Dissected"),
                            tint = Emerald400,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("Усі підцілі CTE розібрано!", "All CTE subgoals dissected!"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Emerald400
                        )
                    }
                }
            }
        }
    }
}
