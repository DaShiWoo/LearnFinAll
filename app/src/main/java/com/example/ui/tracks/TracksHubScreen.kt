package com.example.ui.tracks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackExerciseProgressEntity
import com.example.i18n.tr
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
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

@Composable
fun TracksHubScreen(
    trackProgressMap: Map<String, TrackExerciseProgressEntity>,
    onExerciseCompleted: (
        exerciseId: String,
        trackId: String,
        stage: String,
        attempts: Int,
        hintsUsed: Int,
        bestCode: String?,
        xpReward: Int
    ) -> Unit,
    onAskMentor: (codeFragment: String, contextTitle: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeExercise by remember { mutableStateOf<TrackExercise?>(null) }

    if (activeExercise != null) {
        BackHandler { activeExercise = null }
        val exercise = activeExercise!!
        val alreadyDone = trackProgressMap[exercise.id]?.completed == true

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Back bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { activeExercise = null }
                    .testTag("track_exercise_back_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Назад до треків", "Back to tracks"),
                        tint = Sky400,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${exercise.levelLabel} · ${tr("Назад до треків", "Back to tracks")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Sky300
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = exercise.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = exercise.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            when (exercise.type) {
                TrackExerciseType.QUERY_DISSECTOR -> exercise.dissector?.let { spec ->
                    QueryDissectorView(
                        spec = spec,
                        alreadyCompleted = alreadyDone,
                        onAskMentor = onAskMentor,
                        onCompleted = {
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                1,
                                0,
                                null,
                                exercise.xpReward
                            )
                        }
                    )
                }

                TrackExerciseType.ADAPTIVE_PARSONS -> exercise.parsons?.let { spec ->
                    AdaptiveParsonsView(
                        spec = spec,
                        onCompleted = { attempts, hints ->
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                attempts,
                                hints,
                                null,
                                exercise.xpReward
                            )
                        }
                    )
                }

                TrackExerciseType.SQL_SANDBOX_PRIMM -> exercise.sqlSandbox?.let { spec ->
                    SqlSandboxPlaygroundView(
                        spec = spec,
                        onAskMentor = onAskMentor,
                        onCompleted = { attempts, sql ->
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                attempts,
                                0,
                                sql,
                                exercise.xpReward
                            )
                        }
                    )
                }

                TrackExerciseType.DAX_CONTEXT_TRACER -> exercise.daxTracer?.let { spec ->
                    DaxContextTracerView(
                        spec = spec,
                        alreadyCompleted = alreadyDone,
                        onAskMentor = onAskMentor,
                        onCompleted = {
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                1,
                                0,
                                null,
                                exercise.xpReward
                            )
                        }
                    )
                }

                TrackExerciseType.PQ_FOLDING_TRACER -> exercise.pqTracer?.let { spec ->
                    PqFoldingTracerView(
                        spec = spec,
                        alreadyCompleted = alreadyDone,
                        onCompleted = {
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                1,
                                0,
                                null,
                                exercise.xpReward
                            )
                        }
                    )
                }

                TrackExerciseType.EXCEL_AUDIT_TRACER -> exercise.excelTracer?.let { spec ->
                    ExcelAuditTracerView(
                        spec = spec,
                        alreadyCompleted = alreadyDone,
                        onCompleted = {
                            onExerciseCompleted(
                                exercise.id,
                                exercise.trackId,
                                exercise.levelLabel,
                                1,
                                0,
                                null,
                                exercise.xpReward
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
        return
    }

    // Tracks Overview Hub
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SkyContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Terminal,
                    contentDescription = tr("Треки кодування", "Coding tracks"),
                    tint = Sky400,
                    modifier = Modifier.size(28.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tr("Прогресивні треки кодування", "Progressive Coding Tracks"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "Від читання 30-рядкового CTE 1С та 2D Parsons-блоків до живої офлайн SQLite-пісочниці, DAX і Power Query.",
                            "From reading 30-line 1C CTEs and 2D Parsons blocks to live offline SQLite sandbox, DAX, and Power Query."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        TrackCatalog.allTracks.forEach { track ->
            val completedCount = track.exercises.count { trackProgressMap[it.id]?.completed == true }
            Surface(
                shape = RoundedCornerShape(18.dp),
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
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (completedCount == track.exercises.size) EmeraldContainer else Slate850
                        ) {
                            Text(
                                text = "$completedCount / ${track.exercises.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (completedCount == track.exercises.size) Emerald400 else Sky300,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = track.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    track.exercises.forEach { ex ->
                        val isDone = trackProgressMap[ex.id]?.completed == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Slate850,
                            border = BorderStroke(
                                1.dp,
                                if (isDone) Emerald400.copy(alpha = 0.6f) else Slate500.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeExercise = ex }
                                .testTag("track_exercise_card_${ex.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.Code,
                                    contentDescription = if (isDone) tr("Виконано", "Completed") else tr("Вправа", "Exercise"),
                                    tint = if (isDone) Emerald400 else Sky400,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${ex.levelLabel} · +${ex.xpReward} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDone) Emerald400 else Amber400,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = ex.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DaxContextTracerView(
    spec: DaxTracerSpec,
    alreadyCompleted: Boolean,
    onAskMentor: (String, String) -> Unit,
    onCompleted: () -> Unit
) {
    var activeIdx by remember { mutableIntStateOf(0) }
    var visited by remember { mutableStateOf(setOf(0)) }
    val step = spec.steps[activeIdx]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Slate950,
            border = BorderStroke(1.dp, Slate500.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = spec.measureCode,
                style = CodeTextStyle,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            spec.steps.forEachIndexed { idx, s ->
                val selected = idx == activeIdx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SkyContainer else Slate850,
                    border = BorderStroke(1.dp, if (selected) Sky400 else Slate500.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeIdx = idx
                            val next = visited + idx
                            visited = next
                            if (next.size == spec.steps.size && !alreadyCompleted) onCompleted()
                        }
                        .testTag("dax_tracer_step_$idx")
                ) {
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Sky300 else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (step.isBug) RoseContainer.copy(alpha = 0.72f) else Slate800,
            border = BorderStroke(1.dp, if (step.isBug) Rose300.copy(alpha = 0.65f) else Emerald400.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filter Context: ${step.filterContext.joinToString()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky300
                )
                Text(
                    text = "Row Context: ${step.rowContext}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber400
                )
                Text(
                    text = "${tr("Обчислення", "Evaluation")}: ${step.formulaEvaluation}",
                    style = CodeTextStyle,
                    color = TextPrimary
                )
                Text(
                    text = "${tr("Результат", "Result")}: ${step.resultBadge}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (step.isBug) Rose300 else Emerald400,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = step.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        OutlinedButton(
            onClick = { onAskMentor(spec.measureCode, "DAX Filter vs Row Context (SUMX + VALUES)") },
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky300),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("dax_ask_mentor_btn")
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(tr("Запитати ШІ-ментора про Context Transition", "Ask AI Mentor about Context Transition"))
        }
    }
}

@Composable
private fun PqFoldingTracerView(
    spec: PqFoldingTracerSpec,
    alreadyCompleted: Boolean,
    onCompleted: () -> Unit
) {
    var inspected by remember { mutableStateOf(setOf<String>()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = spec.goal, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        spec.steps.forEach { step ->
            val opened = step.id in inspected
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate800,
                border = BorderStroke(
                    1.dp,
                    if (step.foldsToSql) Emerald400.copy(alpha = 0.6f) else Amber400.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val next = inspected + step.id
                        inspected = next
                        if (next.size == spec.steps.size && !alreadyCompleted) onCompleted()
                    }
                    .testTag("pq_tracer_${step.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = step.stepName,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (step.foldsToSql) EmeraldContainer else AmberContainer
                        ) {
                            Text(
                                text = if (step.foldsToSql) "SQL Fold ✅" else tr("Локально ⚡", "Local ⚡"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step.foldsToSql) Emerald400 else Amber400,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(text = step.mCode, style = CodeTextStyle, color = Sky300)
                    Text(text = step.rowsTransferred, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (opened) {
                        Text(text = step.explanation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        Text(
                            text = tr("Тапни, щоб розкрити пояснення кроку", "Tap to reveal step explanation"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky400
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExcelAuditTracerView(
    spec: ExcelAuditSpec,
    alreadyCompleted: Boolean,
    onCompleted: () -> Unit
) {
    var selectedCellRef by remember { mutableStateOf<String?>(null) }
    var solved by remember { mutableStateOf(alreadyCompleted) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = spec.scenarioTitle,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        spec.cells.forEach { cell ->
            val picked = selectedCellRef == cell.ref
            val bg = when {
                picked && cell.isBug -> EmeraldContainer
                picked && !cell.isBug -> RoseContainer
                else -> Slate800
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(
                    1.dp,
                    when {
                        picked && cell.isBug -> Emerald400
                        picked && !cell.isBug -> Rose300
                        else -> Slate700
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        selectedCellRef = cell.ref
                        if (cell.isBug && !solved) {
                            solved = true
                            onCompleted()
                        }
                    }
                    .testTag("excel_audit_cell_${cell.ref}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${cell.ref} · ${cell.label}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(cell.value, style = MaterialTheme.typography.labelLarge, color = Amber400, fontWeight = FontWeight.Bold)
                    }
                    Text(cell.formula, style = CodeTextStyle, color = Sky300)
                    if (picked) {
                        Text(
                            text = cell.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cell.isBug) Emerald400 else Rose300
                        )
                    }
                }
            }
        }
        if (solved) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate950,
                border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        tr("Правильна формула Excel:", "Correct Excel formula:"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(spec.fixFormula, style = CodeTextStyle, color = TextPrimary)
                }
            }
        }
    }
}
