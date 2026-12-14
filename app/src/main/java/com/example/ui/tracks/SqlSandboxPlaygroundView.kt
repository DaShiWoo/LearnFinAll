package com.example.ui.tracks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.sandbox.SandboxResult
import com.example.data.sandbox.SqlSandboxDatasets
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

private val CORE_SQL_TOKENS = listOf(
    "SELECT ", "FROM ", "LEFT JOIN ", "INNER JOIN ", "WHERE ", "GROUP BY ",
    "WITH ", "OVER (", "COALESCE(", "ROUND(", "_Marked = 0", "_Posted = 1"
)

@Composable
fun SqlSandboxPlaygroundView(
    spec: SqlSandboxPrimmSpec,
    onAskMentor: (codeFragment: String, contextTitle: String) -> Unit,
    onCompleted: (attempts: Int, sql: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dataset = remember(spec.datasetId) { SqlSandboxDatasets.findById(spec.datasetId) }
    val engine = remember { SqlSandboxEngine() }
    val scope = rememberCoroutineScope()

    var selectedPredictIdx by remember(spec.missionTitle) { mutableIntStateOf(-1) }
    var sqlText by remember(spec.starterSql) { mutableStateOf(spec.starterSql) }
    var result by remember(spec.starterSql) { mutableStateOf<SandboxResult?>(null) }
    var isExecuting by remember { mutableStateOf(false) }
    var runCount by remember(spec.missionTitle) { mutableIntStateOf(0) }
    var missionPassed by remember(spec.missionTitle) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Step 1: PRIMM Predict mini-check
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr("КРОК 1 · PREDICT (Вгадай ДО запуску)", "STEP 1 · PREDICT (Guess BEFORE running)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber400,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = spec.predictQuestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                spec.predictOptions.forEachIndexed { idx, (label, isCorrect) ->
                    val picked = selectedPredictIdx == idx
                    val bg = when {
                        picked && isCorrect -> EmeraldContainer
                        picked && !isCorrect -> RoseContainer
                        else -> Slate850
                    }
                    val border = when {
                        picked && isCorrect -> Emerald400
                        picked && !isCorrect -> Rose300
                        else -> Slate500.copy(alpha = 0.55f)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedPredictIdx = idx }
                            .testTag("sandbox_predict_opt_$idx")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (picked && !isCorrect) Rose300 else TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Schema cheat-sheet
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tr("Схема локальної SQLite (${dataset.title})", "Local SQLite Schema (${dataset.title})"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dataset.schemaSummary,
                    style = CodeTextStyle,
                    color = TextSecondary
                )
            }
        }

        // Modify task description
        Text(
            text = "${tr("КРОК 2 · RUN & MODIFY", "STEP 2 · RUN & MODIFY")}: ${spec.modifyPrompt}",
            style = MaterialTheme.typography.bodySmall,
            color = Emerald400,
            fontWeight = FontWeight.Medium
        )

        // Quick-insert SQL token chips above keyboard (mobile ergonomic bar)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CORE_SQL_TOKENS.forEach { token ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SkyContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                sqlText = if (sqlText.endsWith(" ") || sqlText.endsWith("\n") || sqlText.isEmpty()) {
                                    sqlText + token
                                } else {
                                    "$sqlText $token"
                                }
                            }
                    ) {
                        Text(
                            text = token.trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dataset.quickColumns.forEach { col ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate500.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                sqlText = if (sqlText.endsWith(" ") || sqlText.endsWith("\n") || sqlText.isEmpty()) {
                                    sqlText + col
                                } else {
                                    "$sqlText $col"
                                }
                            }
                    ) {
                        Text(
                            text = col,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // SQL Code Editor
        OutlinedTextField(
            value = sqlText,
            onValueChange = { sqlText = it },
            textStyle = CodeTextStyle.copy(color = TextPrimary),
            minLines = 5,
            maxLines = 10,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Slate950,
                unfocusedContainerColor = Slate950,
                focusedBorderColor = Sky400,
                unfocusedBorderColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sandbox_sql_editor")
        )

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    isExecuting = true
                    runCount += 1
                    scope.launch {
                        val execRes = engine.executeQuery(sqlText, spec.datasetId)
                        result = execRes
                        isExecuting = false
                        if (execRes.success && !missionPassed) {
                            val rowsOk = execRes.rowCount >= spec.expectedMinRows
                            val valueOk = spec.expectedMustContainValue == null ||
                                execRes.rows.any { row ->
                                    row.any { cell -> cell.contains(spec.expectedMustContainValue, ignoreCase = true) }
                                }
                            if (rowsOk && valueOk) {
                                missionPassed = true
                                onCompleted(runCount, sqlText)
                            }
                        }
                    }
                },
                enabled = !isExecuting,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald400, contentColor = OnSky),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("sandbox_run_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = tr("Виконати SQL", "Run SQL"),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isExecuting) tr("Виконую...", "Running...") else tr("Виконати (Offline)", "Run (Offline)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { sqlText = spec.solutionSql },
                border = BorderStroke(1.dp, Amber400.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("sandbox_show_solution_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = tr("Еталон", "Solution"),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Еталон", "Solution"), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Results / Error / T-SQL Linter Hints
        result?.let { res ->
            if (res.dialectHints.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr("ПІДКАЗКА ДІАЛЕКТУ T-SQL ↔ SQLITE", "T-SQL ↔ SQLITE DIALECT HINT"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber400,
                            fontWeight = FontWeight.Bold
                        )
                        res.dialectHints.forEach { hint ->
                            Text(
                                text = "• ${hint.feature}: ${hint.message}\n  T-SQL: ${hint.tsqlEquivalent} | SQLite: ${hint.sqliteEquivalent}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (res.success) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate950,
                    border = BorderStroke(
                        1.dp,
                        if (missionPassed) Emerald400 else Slate500.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sandbox_result_table")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(
                                    "Результат: ${res.rowCount} рядк. · ${res.executionMs} мс",
                                    "Result: ${res.rowCount} rows · ${res.executionMs} ms"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (missionPassed) Emerald400 else Sky300,
                                fontWeight = FontWeight.Bold
                            )
                            if (missionPassed) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = tr("Місію виконано", "Mission completed"),
                                        tint = Emerald400,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("Місію виконано!", "Mission complete!"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald400,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Scrollable table
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Slate850, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                res.columns.forEach { col ->
                                    Text(
                                        text = col,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Sky300,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(96.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            res.rows.forEach { row ->
                                Row(
                                    modifier = Modifier
                                        .background(Slate800.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = cell,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            modifier = Modifier.width(96.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseContainer,
                    border = BorderStroke(1.dp, Rose300.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = res.errorMessage ?: tr("Помилка виконання SQL", "SQL execution error"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose300,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Ask Mentor about current SQL
        OutlinedButton(
            onClick = { onAskMentor(sqlText, spec.missionTitle) },
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky300),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("sandbox_ask_mentor_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = tr("Розібрати з ШІ-ментором", "Debug with AI Mentor"),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(tr("Розібрати мій SQL у ШІ-ментора", "Review my SQL with AI Mentor"))
        }
    }
}
