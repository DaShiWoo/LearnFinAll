package com.example.ui.labs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate750
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

const val LAB_ID_QUERY_FOLDING = "query_folding"

enum class FoldingStatus { FULL, PARTIAL, NONE }

enum class EdrpouTypeMode { INT64, TEXT_PAD_START }

data class QueryFoldingStep(
    val id: String,
    val title: String,
    val hint: String,
    val isFoldableOnSql: Boolean,
    val hasEdrpouToggle: Boolean = false,
    val mCodeLine: (prevVar: String, edrpouMode: EdrpouTypeMode) -> Pair<String, String>
)

data class EvaluatedFoldingStep(
    val step: QueryFoldingStep,
    val foldingAliveHere: Boolean,
    val isFirstBreak: Boolean
)

data class EdrpouClientPreview(
    val codeDisplay: String,
    val companyName: String,
    val badgeText: String,
    val isError: Boolean,
    val isDuplicate: Boolean
)

data class QueryFoldingMission(
    val id: String,
    val number: Int,
    val title: String,
    val xpReward: Int,
    val sourceHeader: String,
    val goalDescription: String,
    val victoryExplanation: String,
    val initialSteps: List<QueryFoldingStep>,
    val initialEdrpouMode: EdrpouTypeMode = EdrpouTypeMode.INT64
)

data class QueryFoldingEvaluation(
    val evaluatedSteps: List<EvaluatedFoldingStep>,
    val foldingStatus: FoldingStatus,
    val rowsPulled: Int,
    val refreshTimeLabel: String,
    val isSolved: Boolean,
    val edrpouPreviews: List<EdrpouClientPreview> = emptyList(),
    val edrpouSummary: String? = null,
    val incrementalBadgeText: String? = null,
    val incrementalStatus: FoldingStatus? = null,
    val generatedMCode: String
)

val QUERY_FOLDING_MISSIONS: List<QueryFoldingMission> = listOf(
    QueryFoldingMission(
        id = "lab_qf_m1",
        number = 1,
        title = "Врятуй оновлення: з 18 хв до 14 сек",
        xpReward = 40,
        sourceHeader = "SQL Fact_Sales · 8 000 000 рядків · 32 колонки",
        goalDescription = "Підніми кроки, що згортаються в SQL, вище за локальні операції, щоб зрізати 8 млн рядків і 32 колонки ще на сервері.",
        victoryExplanation = "Фільтр дати та вибір 4 колонок виконались на SQL Server до Merge з Excel і Text.Proper — замість 8 млн рядків Power Query викачав лише 650 тис. за 14 сек.",
        initialSteps = listOf(
            QueryFoldingStep(
                id = "m1_merge_excel",
                title = "Merge з Excel (Менеджери)",
                hint = "Крос-джерельний Merge із файлом Excel обриває SQL-згортання.",
                isFoldableOnSql = false,
                mCodeLine = { prev, _ ->
                    "MergedManagers" to "Table.NestedJoin($prev, {\"manager_id\"}, Excel_Managers, {\"manager_id\"}, \"Mgr\", JoinKind.LeftOuter)"
                }
            ),
            QueryFoldingStep(
                id = "m1_proper",
                title = "Capitalize Each Word (Назва клієнта)",
                hint = "Text.Proper не має еквівалента в T-SQL — змушує ПК тягнути всі рядки.",
                isFoldableOnSql = false,
                mCodeLine = { prev, _ ->
                    "CapitalizedNames" to "Table.TransformColumns($prev, {{\"client_name\", Text.Proper, type text}})"
                }
            ),
            QueryFoldingStep(
                id = "m1_filter_date",
                title = "Фільтр: Дата >= 2026-01-01",
                hint = "Зрізає 8 000 000 → 650 000 рядків прямо в SQL WHERE, якщо стоїть до розриву.",
                isFoldableOnSql = true,
                mCodeLine = { prev, _ ->
                    "Filtered2026" to "Table.SelectRows($prev, each [doc_date] >= #date(2026, 1, 1))"
                }
            ),
            QueryFoldingStep(
                id = "m1_select_cols",
                title = "Вибір 4 потрібних колонок",
                hint = "Відсікає 28 зайвих колонок (32 → 4) ще на стороні SQL SELECT.",
                isFoldableOnSql = true,
                mCodeLine = { prev, _ ->
                    "SelectedCols" to "Table.SelectColumns($prev, {\"doc_date\", \"manager_id\", \"client_name\", \"net_uah\"})"
                }
            )
        )
    ),
    QueryFoldingMission(
        id = "lab_qf_m2",
        number = 2,
        title = "Пастка ЄДРПОУ: куди зникли 40 клієнтів?",
        xpReward = 45,
        sourceHeader = "CSV Контрагенти → SQL Продажі · ЄДРПОУ (8 цифр)",
        goalDescription = "Збережи провідні нулі ЄДРПОУ (Text + PadStart) і постав очищення та видалення дублів ДО Merge з SQL Продажами.",
        victoryExplanation = "Text + PadStart(8, \"0\") врятував провідні нулі (00131564, 00412890), а Table.Distinct до Merge прибрав дубль ТОВ «Обрій» ще до з'єднання.",
        initialSteps = listOf(
            QueryFoldingStep(
                id = "m2_clean_edrpou",
                title = "Очищення типу ЄДРПОУ",
                hint = "Перемкни тип коду з числа (Int64) на 8-значний текст із провідними нулями.",
                isFoldableOnSql = true,
                hasEdrpouToggle = true,
                mCodeLine = { prev, mode ->
                    if (mode == EdrpouTypeMode.INT64) {
                        "TypedEdrpou" to "Table.TransformColumnTypes($prev, {{\"edrpou\", Int64.Type}})"
                    } else {
                        "NormalizedEdrpou" to "Table.TransformColumns($prev, {{\"edrpou\", each Text.PadStart(Text.Trim(Text.From(_)), 8, \"0\"), type text}})"
                    }
                }
            ),
            QueryFoldingStep(
                id = "m2_merge_sql",
                title = "Merge з SQL Продажами",
                hint = "З'єднує CSV-довідник із таблицею продажів по ключу ЄДРПОУ (локальний крок).",
                isFoldableOnSql = false,
                mCodeLine = { prev, _ ->
                    "MergedSales" to "Table.NestedJoin($prev, {\"edrpou\"}, SQL_Sales, {\"edrpou\"}, \"Sales\", JoinKind.LeftOuter)"
                }
            ),
            QueryFoldingStep(
                id = "m2_distinct",
                title = "Table.Distinct(ЄДРПОУ)",
                hint = "Дедуплікує контрагентів по ЄДРПОУ, щоб Merge не роздував суми продажів.",
                isFoldableOnSql = true,
                mCodeLine = { prev, _ ->
                    "UniqueClients" to "Table.Distinct($prev, {\"edrpou\"})"
                }
            )
        ),
        initialEdrpouMode = EdrpouTypeMode.INT64
    ),
    QueryFoldingMission(
        id = "lab_qf_m3",
        number = 3,
        title = "Інкрементальне оновлення Power BI",
        xpReward = 50,
        sourceHeader = "SQL Fact_Ledger · 5 років · 18 000 000 рядків",
        goalDescription = "Для Power BI Incremental Refresh фільтр RangeStart..RangeEnd і вибір колонок мають згортатися на SQL Server до всіх локальних кроків.",
        victoryExplanation = "Фільтр RangeStart..RangeEnd і вибір 3 колонок тепер згортаються в SQL WHERE до Add Index і Text.Trim — щоночі тягнеться лише 45 днів замість 5 років.",
        initialSteps = listOf(
            QueryFoldingStep(
                id = "m3_index",
                title = "Add Index Column (1, 2, 3...)",
                hint = "Додавання індексу в Power Query миттєво зупиняє Query Folding.",
                isFoldableOnSql = false,
                mCodeLine = { prev, _ ->
                    "AddedIndex" to "Table.AddIndexColumn($prev, \"row_no\", 1, 1, Int64.Type)"
                }
            ),
            QueryFoldingStep(
                id = "m3_trim",
                title = "Text.Trim + Очистка коментарів",
                hint = "Локальна чистка тексту ламає згортання для всіх наступних кроків.",
                isFoldableOnSql = false,
                mCodeLine = { prev, _ ->
                    "CleanedComments" to "Table.TransformColumns($prev, {{\"comment\", each Text.Clean(Text.Trim(_)), type text}})"
                }
            ),
            QueryFoldingStep(
                id = "m3_range_filter",
                title = "Фільтр дати (RangeStart..RangeEnd)",
                hint = "КРИТИЧНО для Incremental Refresh: має згортатися в SQL WHERE.",
                isFoldableOnSql = true,
                mCodeLine = { prev, _ ->
                    "IncrementalWindow" to "Table.SelectRows($prev, each [doc_date] >= RangeStart and [doc_date] < RangeEnd)"
                }
            ),
            QueryFoldingStep(
                id = "m3_select_cols",
                title = "Вибір колонок (doc_date, edrpou, net_uah)",
                hint = "Забирає з SQL лише 3 потрібні колонки для швидкого нічного оновлення.",
                isFoldableOnSql = true,
                mCodeLine = { prev, _ ->
                    "SelectedLedgerCols" to "Table.SelectColumns($prev, {\"doc_date\", \"edrpou\", \"net_uah\"})"
                }
            )
        )
    )
)

fun evaluateQueryFolding(
    mission: QueryFoldingMission,
    steps: List<QueryFoldingStep>,
    edrpouMode: EdrpouTypeMode
): QueryFoldingEvaluation {
    var foldingAlive = true
    var breakRecorded = false
    val evaluated = steps.map { step ->
        val aliveHere = foldingAlive && step.isFoldableOnSql
        val isFirstBreak = if (!aliveHere && !breakRecorded) {
            breakRecorded = true
            true
        } else {
            false
        }
        if (!aliveHere) {
            foldingAlive = false
        }
        EvaluatedFoldingStep(
            step = step,
            foldingAliveHere = aliveHere,
            isFirstBreak = isFirstBreak
        )
    }

    val mCode = buildDynamicMCode(mission, steps, edrpouMode)

    return when (mission.id) {
        "lab_qf_m1" -> {
            val filterFolds = evaluated.firstOrNull { it.step.id == "m1_filter_date" }?.foldingAliveHere == true
            val colsFolds = evaluated.firstOrNull { it.step.id == "m1_select_cols" }?.foldingAliveHere == true
            val bothFold = filterFolds && colsFolds
            val status = when {
                bothFold -> FoldingStatus.FULL
                filterFolds || colsFolds -> FoldingStatus.PARTIAL
                else -> FoldingStatus.NONE
            }
            val rowsPulled = if (filterFolds) 650_000 else 8_000_000
            val refreshTime = when {
                bothFold -> "14 сек"
                filterFolds -> "2 хв 15 сек"
                colsFolds -> "6 хв 40 сек"
                else -> "18 хв 40 сек"
            }
            QueryFoldingEvaluation(
                evaluatedSteps = evaluated,
                foldingStatus = status,
                rowsPulled = rowsPulled,
                refreshTimeLabel = refreshTime,
                isSolved = bothFold,
                generatedMCode = mCode
            )
        }

        "lab_qf_m2" -> {
            val cleanIdx = steps.indexOfFirst { it.id == "m2_clean_edrpou" }
            val distinctIdx = steps.indexOfFirst { it.id == "m2_distinct" }
            val mergeIdx = steps.indexOfFirst { it.id == "m2_merge_sql" }
            val cleanBeforeMerge = cleanIdx in 0 until mergeIdx
            val distinctBeforeMerge = distinctIdx in 0 until mergeIdx
            val zerosPreserved = edrpouMode == EdrpouTypeMode.TEXT_PAD_START && cleanBeforeMerge
            val solved = zerosPreserved && distinctBeforeMerge

            val previews = listOf(
                EdrpouClientPreview(
                    codeDisplay = if (zerosPreserved) "00131564" else "131564",
                    companyName = "ТОВ «Світанок»",
                    badgeText = if (zerosPreserved) "OK · Знайдено" else "Зрізало 00 → NULL у Merge!",
                    isError = !zerosPreserved,
                    isDuplicate = false
                ),
                EdrpouClientPreview(
                    codeDisplay = if (zerosPreserved) "00412890" else "412890",
                    companyName = "ТОВ «Промпостач»",
                    badgeText = if (zerosPreserved) "OK · Знайдено" else "Зрізало 00 → NULL у Merge!",
                    isError = !zerosPreserved,
                    isDuplicate = false
                ),
                EdrpouClientPreview(
                    codeDisplay = "32541098",
                    companyName = "ТОВ «Обрій»",
                    badgeText = if (distinctBeforeMerge) "OK · Унікальний" else "×2 ДУБЛЬ!",
                    isError = false,
                    isDuplicate = !distinctBeforeMerge
                )
            )

            val summary = when {
                solved -> "3/3 клієнтів знайдено · 0 дублів!"
                !zerosPreserved && !distinctBeforeMerge -> "1/3 знайдено · ×2 дубль у Merge"
                !zerosPreserved -> "1/3 знайдено · зрізало провідні 00"
                else -> "3/3 знайдено · ×2 ДУБЛЬ (Distinct після Merge!)"
            }

            val status = when {
                solved -> FoldingStatus.FULL
                cleanBeforeMerge || distinctBeforeMerge -> FoldingStatus.PARTIAL
                else -> FoldingStatus.NONE
            }

            QueryFoldingEvaluation(
                evaluatedSteps = evaluated,
                foldingStatus = status,
                rowsPulled = if (distinctBeforeMerge) 120_000 else 164_500,
                refreshTimeLabel = when {
                    solved -> "9 сек"
                    distinctBeforeMerge -> "19 сек"
                    else -> "46 сек"
                },
                isSolved = solved,
                edrpouPreviews = previews,
                edrpouSummary = summary,
                generatedMCode = mCode
            )
        }

        else -> {
            val rangeFolds = evaluated.firstOrNull { it.step.id == "m3_range_filter" }?.foldingAliveHere == true
            val colsFolds = evaluated.firstOrNull { it.step.id == "m3_select_cols" }?.foldingAliveHere == true
            val bothFold = rangeFolds && colsFolds
            val status = when {
                bothFold -> FoldingStatus.FULL
                rangeFolds || colsFolds -> FoldingStatus.PARTIAL
                else -> FoldingStatus.NONE
            }
            val incText = when {
                bothFold -> "Інкрементальне оновлення: АКТИВНО (тягне лише 45 днів)"
                rangeFolds -> "Інкрементальне оновлення: ЧАСТКОВО (підніми ще Вибір колонок)"
                else -> "Інкрементальне оновлення: ЗЛАМАНО (тягне 5 років)"
            }
            val incStatus = when {
                bothFold -> FoldingStatus.FULL
                rangeFolds -> FoldingStatus.PARTIAL
                else -> FoldingStatus.NONE
            }
            QueryFoldingEvaluation(
                evaluatedSteps = evaluated,
                foldingStatus = status,
                rowsPulled = if (rangeFolds) 440_000 else 18_000_000,
                refreshTimeLabel = when {
                    bothFold -> "11 сек"
                    rangeFolds -> "1 хв 25 сек"
                    colsFolds -> "12 хв 15 сек"
                    else -> "34 хв 20 сек"
                },
                isSolved = bothFold,
                incrementalBadgeText = incText,
                incrementalStatus = incStatus,
                generatedMCode = mCode
            )
        }
    }
}

private fun buildDynamicMCode(
    mission: QueryFoldingMission,
    steps: List<QueryFoldingStep>,
    edrpouMode: EdrpouTypeMode
): String {
    val sourceLine = when (mission.id) {
        "lab_qf_m1" -> "    Source = Sql.Database(\"erp-sql\", \"FinanceDWH\"){[Schema=\"dbo\", Item=\"Fact_Sales\"]}[Data],"
        "lab_qf_m2" -> "    Source = Csv.Document(File.Contents(\"clients_ua.csv\"), [Delimiter=\";\", Encoding=65001]),"
        else -> "    Source = Sql.Database(\"erp-sql\", \"FinanceDWH\"){[Schema=\"dbo\", Item=\"Fact_Ledger\"]}[Data],"
    }

    var prevVar = "Source"
    val stepLines = steps.mapIndexed { idx, step ->
        val (varName, expr) = step.mCodeLine(prevVar, edrpouMode)
        prevVar = varName
        val suffix = if (idx < steps.lastIndex) "," else ""
        "    $varName = $expr$suffix"
    }

    return buildString {
        appendLine("let")
        appendLine(sourceLine)
        stepLines.forEach { appendLine(it) }
        appendLine("in")
        append("    $prevVar")
    }
}

private fun formatIntGrouped(value: Int): String {
    val digits = value.toString()
    return buildString {
        digits.reversed().forEachIndexed { idx, ch ->
            if (idx > 0 && idx % 3 == 0) append(' ')
            append(ch)
        }
    }.reversed()
}

@Composable
fun QueryFoldingLabScreen(
    completedLabMissions: Set<String>,
    onMissionSolved: (missionId: String, xp: Int) -> Unit,
    onCopyCode: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedMissionIndex by remember {
        val firstUnsolved = QUERY_FOLDING_MISSIONS.indexOfFirst { it.id !in completedLabMissions }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }

    val currentMission = QUERY_FOLDING_MISSIONS[selectedMissionIndex]
    var orderedSteps by remember(currentMission.id) { mutableStateOf(currentMission.initialSteps) }
    var edrpouMode by remember(currentMission.id) { mutableStateOf(currentMission.initialEdrpouMode) }
    var mCodeExpanded by remember { mutableStateOf(false) }

    val evaluation = remember(currentMission.id, orderedSteps, edrpouMode) {
        evaluateQueryFolding(currentMission, orderedSteps, edrpouMode)
    }
    val alreadyCompletedBefore = currentMission.id in completedLabMissions

    LaunchedEffect(currentMission.id, evaluation.isSolved) {
        if (evaluation.isSolved) {
            onMissionSolved(currentMission.id, currentMission.xpReward)
        }
    }

    fun moveStep(index: Int, delta: Int) {
        val target = index + delta
        if (target !in orderedSteps.indices) return
        val mutable = orderedSteps.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        orderedSteps = mutable
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Back & Lab Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack)
                    .testTag("qf_back_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Повернутися на Арену",
                        tint = Sky400,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Арена",
                        style = MaterialTheme.typography.labelLarge,
                        color = Sky300
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Труба Query Folding",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${QUERY_FOLDING_MISSIONS.count { it.id in completedLabMissions }}/${QUERY_FOLDING_MISSIONS.size} місій пройдено",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald400
                )
            }
        }

        // Top Mission Level Pills (1 / 2 / 3 with checkmarks)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUERY_FOLDING_MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIndex
                val isDone = mission.id in completedLabMissions
                val borderColor = when {
                    isSelected -> Sky400
                    isDone -> Emerald500.copy(alpha = 0.6f)
                    else -> Slate700
                }
                val bgColor = when {
                    isSelected -> SkyContainer
                    isDone -> EmeraldContainer.copy(alpha = 0.6f)
                    else -> Slate800
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedMissionIndex = idx }
                        .testTag("qf_mission_pill_${mission.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Місія ${mission.number} пройдена",
                                tint = Emerald400,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "Місія ${mission.number}",
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isSelected -> Sky300
                                isDone -> Emerald400
                                else -> TextSecondary
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Active Mission Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, if (evaluation.isSolved) Emerald500.copy(alpha = 0.7f) else Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qf_mission_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Місія ${currentMission.number}: ${currentMission.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (alreadyCompletedBefore) EmeraldContainer else AmberContainer
                    ) {
                        Text(
                            text = if (alreadyCompletedBefore) "Пройдено" else "+${currentMission.xpReward} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyCompletedBefore) Emerald400 else Amber400,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = currentMission.goalDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Live Pipeline Telemetry Header
        PipelineTelemetryHeader(
            sourceHeader = currentMission.sourceHeader,
            evaluation = evaluation
        )

        // Mission 2: Live EDRPOU Mini-Table Preview
        if (evaluation.edrpouPreviews.isNotEmpty()) {
            EdrpouPreviewCard(
                rows = evaluation.edrpouPreviews,
                summary = evaluation.edrpouSummary.orEmpty(),
                isSolved = evaluation.isSolved
            )
        }

        // Mission 3: Prominent Incremental Refresh Status Banner
        if (evaluation.incrementalBadgeText != null && evaluation.incrementalStatus != null) {
            IncrementalRefreshBanner(
                text = evaluation.incrementalBadgeText,
                status = evaluation.incrementalStatus
            )
        }

        // Interactive Vertical Applied Steps Pipe
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qf_pipe_container")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APPLIED STEPS · ПОРЯДОК КРОКІВ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Рухай ↑ / ↓",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                // Source Node at top of pipe
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.width(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Emerald400)
                        )
                    }
                    Text(
                        text = "Джерело: ${currentMission.sourceHeader}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Emerald400,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                evaluation.evaluatedSteps.forEachIndexed { index, evalStep ->
                    PipeStepRow(
                        index = index,
                        totalSteps = evaluation.evaluatedSteps.size,
                        evalStep = evalStep,
                        edrpouMode = edrpouMode,
                        onMoveUp = { moveStep(index, -1) },
                        onMoveDown = { moveStep(index, +1) },
                        onSelectEdrpouMode = { edrpouMode = it }
                    )
                }
            }
        }

        // Instant Victory Banner
        AnimatedVisibility(visible = evaluation.isSolved) {
            QueryFoldingVictoryBanner(
                mission = currentMission,
                hasNextMission = selectedMissionIndex < QUERY_FOLDING_MISSIONS.lastIndex,
                onNextMission = {
                    if (selectedMissionIndex < QUERY_FOLDING_MISSIONS.lastIndex) {
                        selectedMissionIndex += 1
                    } else {
                        onBack()
                    }
                }
            )
        }

        // Collapsible Dynamic M-Code Preview
        CollapsibleMCodeCard(
            mCode = evaluation.generatedMCode,
            expanded = mCodeExpanded,
            onToggleExpand = { mCodeExpanded = !mCodeExpanded },
            onCopyCode = { onCopyCode(evaluation.generatedMCode) }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PipelineTelemetryHeader(
    sourceHeader: String,
    evaluation: QueryFoldingEvaluation
) {
    val targetAccent = when (evaluation.foldingStatus) {
        FoldingStatus.FULL -> Emerald400
        FoldingStatus.PARTIAL -> Amber400
        FoldingStatus.NONE -> Rose400
    }
    val targetContainer = when (evaluation.foldingStatus) {
        FoldingStatus.FULL -> EmeraldContainer
        FoldingStatus.PARTIAL -> AmberContainer
        FoldingStatus.NONE -> RoseContainer
    }
    val animatedAccent by animateColorAsState(targetValue = targetAccent, label = "qf_status_accent")
    val animatedContainer by animateColorAsState(targetValue = targetContainer, label = "qf_status_container")

    val statusText = when (evaluation.foldingStatus) {
        FoldingStatus.FULL -> "Full Folding"
        FoldingStatus.PARTIAL -> "Partial Folding"
        FoldingStatus.NONE -> "No Folding"
    }

    val metricColor = if (evaluation.isSolved) {
        Emerald400
    } else if (evaluation.foldingStatus == FoldingStatus.PARTIAL) {
        Amber400
    } else {
        Rose400
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate850,
        border = BorderStroke(1.2.dp, animatedAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qf_telemetry_header")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ТЕЛЕМЕТРІЯ ПОТОКУ",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = animatedContainer,
                    border = BorderStroke(1.dp, animatedAccent),
                    modifier = Modifier.testTag("qf_folding_status_badge")
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = animatedAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = metricColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Викачано з SQL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "${formatIntGrouped(evaluation.rowsPulled)} ряд.",
                                style = MaterialTheme.typography.labelLarge,
                                color = metricColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("qf_rows_pulled_text")
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = metricColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Час оновлення",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = evaluation.refreshTimeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = metricColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("qf_refresh_time_text")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EdrpouPreviewCard(
    rows: List<EdrpouClientPreview>,
    summary: String,
    isSolved: Boolean
) {
    val accent = if (isSolved) Emerald400 else Rose400
    val container = if (isSolved) EmeraldContainer.copy(alpha = 0.7f) else Slate800

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qf_edrpou_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ПОПЕРЕДНІЙ ПЕРЕГЛЯД ЄДРПОУ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("qf_edrpou_summary")
                )
            }

            rows.forEach { row ->
                val rowAccent = when {
                    row.isError -> Rose400
                    row.isDuplicate -> Amber400
                    else -> Emerald400
                }
                val rowBg = when {
                    row.isError -> RoseContainer.copy(alpha = 0.8f)
                    row.isDuplicate -> AmberContainer.copy(alpha = 0.8f)
                    else -> Slate850
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rowBg,
                    border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${row.codeDisplay} · ${row.companyName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = rowAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = row.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = rowAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncrementalRefreshBanner(
    text: String,
    status: FoldingStatus
) {
    val accent = when (status) {
        FoldingStatus.FULL -> Emerald400
        FoldingStatus.PARTIAL -> Amber400
        FoldingStatus.NONE -> Rose400
    }
    val bg = when (status) {
        FoldingStatus.FULL -> EmeraldContainer
        FoldingStatus.PARTIAL -> AmberContainer
        FoldingStatus.NONE -> RoseContainer
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qf_incremental_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (status == FoldingStatus.FULL) Icons.Filled.Sync else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PipeStepRow(
    index: Int,
    totalSteps: Int,
    evalStep: EvaluatedFoldingStep,
    edrpouMode: EdrpouTypeMode,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSelectEdrpouMode: (EdrpouTypeMode) -> Unit
) {
    val step = evalStep.step
    val pipeTargetColor = when {
        evalStep.foldingAliveHere -> Emerald400
        evalStep.isFirstBreak -> Rose400
        else -> Amber400
    }
    val pipeColor by animateColorAsState(targetValue = pipeTargetColor, label = "pipe_color_${step.id}")
    val chipBg = when {
        evalStep.foldingAliveHere -> EmeraldContainer
        evalStep.isFirstBreak -> RoseContainer
        else -> AmberContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 3.dp)
            .testTag("qf_step_card_${step.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Vertical glowing pipe column on the left
        Column(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(10.dp)
                    .background(pipeColor.copy(alpha = 0.85f))
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(pipeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate950,
                    fontWeight = FontWeight.Bold
                )
            }
            if (index < totalSteps - 1) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .weight(1f)
                        .background(pipeColor.copy(alpha = 0.75f))
                )
            }
        }

        // Step Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, pipeColor.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, pipeColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (evalStep.foldingAliveHere) {
                                    "View Native Query: ON (SQL Server)"
                                } else {
                                    "View Native Query: OFF (Локальний ПК)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = pipeColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = step.hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    // Reorder Up / Down controls
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = index > 0,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("qf_move_up_${step.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = "Підняти крок ${step.title} вище",
                                tint = if (index > 0) Sky400 else Slate700,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = index < totalSteps - 1,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("qf_move_down_${step.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = "Опустити крок ${step.title} нижче",
                                tint = if (index < totalSteps - 1) Sky400 else Slate700,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Inline EDRPOU Type Toggle for Mission 2
                if (step.hasEdrpouToggle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EdrpouModeChip(
                            label = "Int64 (Число)",
                            selected = edrpouMode == EdrpouTypeMode.INT64,
                            accent = Rose400,
                            container = RoseContainer,
                            onClick = { onSelectEdrpouMode(EdrpouTypeMode.INT64) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qf_edrpou_int64_chip")
                        )
                        EdrpouModeChip(
                            label = "Text + PadStart(8,\"0\")",
                            selected = edrpouMode == EdrpouTypeMode.TEXT_PAD_START,
                            accent = Emerald400,
                            container = EmeraldContainer,
                            onClick = { onSelectEdrpouMode(EdrpouTypeMode.TEXT_PAD_START) },
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("qf_edrpou_text_pad_chip")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EdrpouModeChip(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) container else Slate800,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Slate700
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QueryFoldingVictoryBanner(
    mission: QueryFoldingMission,
    hasNextMission: Boolean,
    onNextMission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, Emerald500),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qf_victory_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Місію виконано",
                    tint = Emerald400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Потік зелений! Місія ${mission.number} пройдена",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald400,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = mission.victoryExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Button(
                onClick = onNextMission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = OnEmerald
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("qf_next_mission_button")
            ) {
                Text(
                    text = if (hasNextMission) "Наступна місія" else "Повернутись на Арену",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun CollapsibleMCodeCard(
    mCode: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyCode: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qf_m_code_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Показати M-код",
                        style = MaterialTheme.typography.labelLarge,
                        color = Sky300
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SkyContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopyCode)
                            .testTag("qf_copy_mcode_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Копіювати M-код",
                                tint = Sky400,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Копіювати",
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky400
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Згорнути M-код" else "Розгорнути M-код",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = mCode,
                        style = CodeTextStyle,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
