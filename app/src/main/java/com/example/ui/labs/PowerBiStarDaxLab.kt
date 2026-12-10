package com.example.ui.labs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

const val LAB_ID_POWER_BI_STAR_DAX = "star_schema_dax"

data class PowerBiMissionSpec(
    val id: String,
    val number: Int,
    val title: String,
    val xpReward: Int,
    val victoryExplanation: String
)

val POWER_BI_STAR_DAX_MISSIONS: List<PowerBiMissionSpec> = listOf(
    PowerBiMissionSpec(
        id = "lab_pbi_m1",
        number = 1,
        title = "Збери Схему 'Зірка'",
        xpReward = 45,
        victoryExplanation = "Однонаправлені зв'язки 1 → * від довідників до обох фактів усувають неоднозначні шляхи фільтрації, щоб План і Факт коректно різалися за датою й брендом."
    ),
    PowerBiMissionSpec(
        id = "lab_pbi_m2",
        number = 2,
        title = "Окуляри DAX: Чому Total бреше?",
        xpReward = 50,
        victoryExplanation = "У рядку Total фільтр за менеджерами знятий, тому SUMX(VALUES(Dim_Manager[ID]), [Бонус]) рахує бонус по кожному менеджеру окремо і чесно складає 20 000 грн."
    ),
    PowerBiMissionSpec(
        id = "lab_pbi_m3",
        number = 3,
        title = "Вбивця гальм та Infinity",
        xpReward = 50,
        victoryExplanation = "DIVIDE безпечно повертає BLANK замість Infinity при діленні на нуль, а фільтрація колонки довідника через KEEPFILTERS замість FILTER(Fact_Sales, ...) прискорює DAX у 10–40 разів."
    )
)

// ============================================================================
// Mission 1: Star Schema Engine (Pure & Unit-Testable)
// ============================================================================

enum class StarTable(
    val tableName: String,
    val badgeText: String,
    val isDim: Boolean,
    val columns: List<String>
) {
    DIM_DATE(
        tableName = "Dim_Date",
        badgeText = "Довідник (1)",
        isDim = true,
        columns = listOf("🔑 DateKey", "Month / Year")
    ),
    DIM_BRAND(
        tableName = "Dim_Brand",
        badgeText = "Довідник (1)",
        isDim = true,
        columns = listOf("🔑 BrandID", "BrandName")
    ),
    FACT_SALES(
        tableName = "Fact_Sales",
        badgeText = "Факт (*)",
        isDim = false,
        columns = listOf("DateKey · BrandID", "SalesAmount")
    ),
    FACT_BUDGET(
        tableName = "Fact_Budget",
        badgeText = "Факт (*)",
        isDim = false,
        columns = listOf("DateKey · BrandID", "BudgetAmount")
    )
}

enum class StarLinkKind {
    CLEAN_ONE_TO_MANY,
    BAD_MANY_TO_MANY,
    BAD_BIDIRECTIONAL
}

data class StarLink(
    val id: String,
    val from: StarTable,
    val to: StarTable,
    val kind: StarLinkKind
)

val INITIAL_STAR_LINKS: List<StarLink> = listOf(
    StarLink(
        id = "bad_fact_m2m",
        from = StarTable.FACT_SALES,
        to = StarTable.FACT_BUDGET,
        kind = StarLinkKind.BAD_MANY_TO_MANY
    ),
    StarLink(
        id = "bad_date_sales_both",
        from = StarTable.DIM_DATE,
        to = StarTable.FACT_SALES,
        kind = StarLinkKind.BAD_BIDIRECTIONAL
    )
)

private val REQUIRED_CLEAN_PAIRS: Set<Pair<StarTable, StarTable>> = setOf(
    StarTable.DIM_DATE to StarTable.FACT_SALES,
    StarTable.DIM_DATE to StarTable.FACT_BUDGET,
    StarTable.DIM_BRAND to StarTable.FACT_SALES,
    StarTable.DIM_BRAND to StarTable.FACT_BUDGET
)

const val STAR_DIRECTION_ERROR_MSG =
    "Фільтр у 'Зірці' завжди йде зверху вниз: Довідник (1) → Факт (*)"

data class StarLinkAttemptResult(
    val updatedLinks: List<StarLink>,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

fun attemptCreateStarLink(
    currentLinks: List<StarLink>,
    source: StarTable,
    target: StarTable
): StarLinkAttemptResult {
    if (source == target) {
        return StarLinkAttemptResult(updatedLinks = currentLinks)
    }

    if (!source.isDim || target.isDim) {
        return StarLinkAttemptResult(
            updatedLinks = currentLinks,
            errorMessage = STAR_DIRECTION_ERROR_MSG
        )
    }

    val alreadyClean = currentLinks.any {
        it.from == source && it.to == target && it.kind == StarLinkKind.CLEAN_ONE_TO_MANY
    }
    if (alreadyClean) {
        return StarLinkAttemptResult(
            updatedLinks = currentLinks,
            infoMessage = "Зв'язок ${source.tableName} 1 → * ${target.tableName} уже активний"
        )
    }

    val hadBadOnPair = currentLinks.any {
        (it.from == source && it.to == target) || (it.from == target && it.to == source)
    }

    val cleaned = currentLinks.filterNot {
        (it.from == source && it.to == target) || (it.from == target && it.to == source)
    }
    val newLink = StarLink(
        id = "clean_${source.name}_${target.name}",
        from = source,
        to = target,
        kind = StarLinkKind.CLEAN_ONE_TO_MANY
    )

    return StarLinkAttemptResult(
        updatedLinks = cleaned + newLink,
        infoMessage = if (hadBadOnPair) {
            "Виправлено Both → чистий 1 → * (${source.tableName} → ${target.tableName})"
        } else {
            "Додано зв'язок 1 → * (${source.tableName} → ${target.tableName})"
        }
    )
}

fun removeStarLink(currentLinks: List<StarLink>, linkId: String): List<StarLink> {
    return currentLinks.filterNot { it.id == linkId }
}

data class StarSchemaEvaluation(
    val cleanCount: Int,
    val totalRequired: Int,
    val conflictCount: Int,
    val isSolved: Boolean
)

fun evaluateStarSchema(links: List<StarLink>): StarSchemaEvaluation {
    val cleanPairs = links
        .filter { it.kind == StarLinkKind.CLEAN_ONE_TO_MANY }
        .map { it.from to it.to }
        .toSet()
    val cleanMatched = REQUIRED_CLEAN_PAIRS.count { it in cleanPairs }
    val conflicts = links.count { it.kind != StarLinkKind.CLEAN_ONE_TO_MANY }
    return StarSchemaEvaluation(
        cleanCount = cleanMatched,
        totalRequired = REQUIRED_CLEAN_PAIRS.size,
        conflictCount = conflicts,
        isSolved = cleanMatched == REQUIRED_CLEAN_PAIRS.size && conflicts == 0
    )
}

// ============================================================================
// Mission 2: DAX Matrix X-Ray Engine (Pure & Unit-Testable)
// ============================================================================

enum class DaxBonusFormula(
    val title: String,
    val code: String,
    val shortBadge: String
) {
    NAIVE_IF(
        title = "Наївна міра з IF (початкова)",
        code = "IF([Факт] > [План], [Факт] - [План], 0)",
        shortBadge = "Total = 0 грн"
    ),
    TRAP_ALL(
        title = "Спроба через ALL (пастка!)",
        code = "CALCULATE([Бонус], ALL(Dim_Manager))",
        shortBadge = "Ламає всі рядки"
    ),
    FIX_SUMX(
        title = "Ітератор SUMX + VALUES",
        code = "SUMX(VALUES(Dim_Manager[ID]), [Бонус])",
        shortBadge = "Total = 20 000 грн"
    )
}

enum class MatrixRowId {
    MANAGER_A,
    MANAGER_B,
    TOTAL
}

data class MatrixRowState(
    val id: MatrixRowId,
    val managerLabel: String,
    val planDisplay: String,
    val factDisplay: String,
    val bonusUah: Int,
    val isTotal: Boolean,
    val isError: Boolean,
    val isFixed: Boolean
)

data class DaxXrayTrace(
    val filterPillText: String,
    val isFilterRemoved: Boolean,
    val stepTrace: String,
    val isCorrectContext: Boolean
)

fun evaluateDaxMatrix(formula: DaxBonusFormula): List<MatrixRowState> {
    val bonusA = when (formula) {
        DaxBonusFormula.NAIVE_IF -> 20_000
        DaxBonusFormula.TRAP_ALL -> 0
        DaxBonusFormula.FIX_SUMX -> 20_000
    }
    val bonusB = 0
    val bonusTotal = when (formula) {
        DaxBonusFormula.NAIVE_IF -> 0
        DaxBonusFormula.TRAP_ALL -> 0
        DaxBonusFormula.FIX_SUMX -> 20_000
    }

    return listOf(
        MatrixRowState(
            id = MatrixRowId.MANAGER_A,
            managerLabel = "Менеджер А",
            planDisplay = "100 тис.",
            factDisplay = "120 тис.",
            bonusUah = bonusA,
            isTotal = false,
            isError = formula == DaxBonusFormula.TRAP_ALL,
            isFixed = formula == DaxBonusFormula.FIX_SUMX
        ),
        MatrixRowState(
            id = MatrixRowId.MANAGER_B,
            managerLabel = "Менеджер Б",
            planDisplay = "200 тис.",
            factDisplay = "150 тис.",
            bonusUah = bonusB,
            isTotal = false,
            isError = false,
            isFixed = false
        ),
        MatrixRowState(
            id = MatrixRowId.TOTAL,
            managerLabel = "Разом (Total)",
            planDisplay = "300 тис.",
            factDisplay = "270 тис.",
            bonusUah = bonusTotal,
            isTotal = true,
            isError = formula != DaxBonusFormula.FIX_SUMX,
            isFixed = formula == DaxBonusFormula.FIX_SUMX
        )
    )
}

fun evaluateDaxXrayTrace(rowId: MatrixRowId, formula: DaxBonusFormula): DaxXrayTrace {
    return when (rowId) {
        MatrixRowId.TOTAL -> when (formula) {
            DaxBonusFormula.NAIVE_IF -> DaxXrayTrace(
                filterPillText = "Фільтр по менеджерах: ЗНЯТО (бачить усіх)",
                isFilterRemoved = true,
                stepTrace = "270 тис. > 300 тис.? → НІ → 0 грн! Power BI не складає рядки вище, а запускає IF на загальних підсумках.",
                isCorrectContext = false
            )
            DaxBonusFormula.TRAP_ALL -> DaxXrayTrace(
                filterPillText = "Фільтр по менеджерах: ЗНЯТО (ALL знімає скрізь!)",
                isFilterRemoved = true,
                stepTrace = "ALL(Dim_Manager) примусово прибирає фільтр у кожному рядку → скрізь порівнюється 270 тис. > 300 тис. → 0 грн скрізь!",
                isCorrectContext = false
            )
            DaxBonusFormula.FIX_SUMX -> DaxXrayTrace(
                filterPillText = "Фільтр по менеджерах: ЗНЯТО → SUMX пробігає VALUES()",
                isFilterRemoved = false,
                stepTrace = "Пробіг по А (+20 тис.) + Б (0) = 20 000 грн! Ітератор обчислює бонус для кожного менеджера і підсумовує.",
                isCorrectContext = true
            )
        }

        MatrixRowId.MANAGER_A -> when (formula) {
            DaxBonusFormula.NAIVE_IF -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'А'",
                isFilterRemoved = false,
                stepTrace = "Фільтр: Manager = 'А' → 120 тис. > 100 тис. → +20 000 грн",
                isCorrectContext = true
            )
            DaxBonusFormula.TRAP_ALL -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'А' → СКИНУТО через ALL()!",
                isFilterRemoved = true,
                stepTrace = "ALL(Dim_Manager) знищив фільтр 'А'! Замість 120 тис. проти 100 тис. рахується 270 тис. проти 300 тис. → 0 грн!",
                isCorrectContext = false
            )
            DaxBonusFormula.FIX_SUMX -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'А'",
                isFilterRemoved = false,
                stepTrace = "VALUES(Dim_Manager[ID]) = {'А'} → 120 тис. > 100 тис. → +20 000 грн",
                isCorrectContext = true
            )
        }

        MatrixRowId.MANAGER_B -> when (formula) {
            DaxBonusFormula.NAIVE_IF -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'Б'",
                isFilterRemoved = false,
                stepTrace = "Фільтр: Manager = 'Б' → 150 тис. > 200 тис.? → НІ → 0 грн",
                isCorrectContext = true
            )
            DaxBonusFormula.TRAP_ALL -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'Б' → СКИНУТО через ALL()!",
                isFilterRemoved = true,
                stepTrace = "ALL(Dim_Manager) скинув контекст 'Б' і підставив загальні 270 тис. проти 300 тис. → 0 грн (зламавши рядок А!).",
                isCorrectContext = false
            )
            DaxBonusFormula.FIX_SUMX -> DaxXrayTrace(
                filterPillText = "Фільтр: Manager = 'Б'",
                isFilterRemoved = false,
                stepTrace = "VALUES(Dim_Manager[ID]) = {'Б'} → 150 тис. > 200 тис.? → НІ → 0 грн",
                isCorrectContext = true
            )
        }
    }
}

// ============================================================================
// Mission 3: DAX Speed & Infinity Lab Engine (Pure & Unit-Testable)
// ============================================================================

enum class DaxDivisionMode(
    val code: String,
    val tag: String,
    val isSafe: Boolean
) {
    SLASH_UNSAFE(
        code = "[Факт] / [План]",
        tag = "Небезпечно",
        isSafe = false
    ),
    DIVIDE_SAFE(
        code = "DIVIDE([Факт], [План], BLANK())",
        tag = "Безпечно",
        isSafe = true
    )
}

enum class DaxFilterMode(
    val code: String,
    val tag: String,
    val isFast: Boolean
) {
    FILTER_FACT_SLOW(
        code = "CALCULATE([Виручка], FILTER(Fact_Sales, Fact_Sales[Region] = \"Київ\"))",
        tag = "Скан 5 млн рядків",
        isFast = false
    ),
    KEEPFILTERS_DIM_FAST(
        code = "CALCULATE([Виручка], KEEPFILTERS(Dim_Region[Region] = \"Київ\"))",
        tag = "Індекс 'Зірки'",
        isFast = true
    )
}

data class DaxPerformanceEvaluation(
    val skuOutputLabel: String,
    val skuIsSafe: Boolean,
    val queryTimeSeconds: Float,
    val querySpeedLabel: String,
    val queryBarFraction: Float,
    val queryIsFast: Boolean,
    val isSolved: Boolean
)

fun evaluateDaxPerformance(
    divisionMode: DaxDivisionMode,
    filterMode: DaxFilterMode
): DaxPerformanceEvaluation {
    val skuSafe = divisionMode.isSafe
    val queryFast = filterMode.isFast
    return DaxPerformanceEvaluation(
        skuOutputLabel = if (skuSafe) "— (BLANK) ✅" else "Infinity ⚠️",
        skuIsSafe = skuSafe,
        queryTimeSeconds = if (queryFast) 0.15f else 6.4f,
        querySpeedLabel = if (queryFast) "0,15 сек (Індекс!)" else "6,4 сек (Скан таблиці!)",
        queryBarFraction = if (queryFast) 0.08f else 0.94f,
        queryIsFast = queryFast,
        isSolved = skuSafe && queryFast
    )
}

private fun formatBonusUah(amount: Int): String {
    if (amount == 0) return "0 грн"
    val digits = amount.toString()
    val formatted = buildString {
        digits.forEachIndexed { idx, ch ->
            if (idx > 0 && (digits.length - idx) % 3 == 0) append(' ')
            append(ch)
        }
    }
    return "$formatted грн"
}

// ============================================================================
// Main Screen: PowerBiStarDaxLabScreen
// ============================================================================

@Composable
fun PowerBiStarDaxLabScreen(
    completedLabMissions: Set<String>,
    onMissionSolved: (missionId: String, xp: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedMissionIndex by remember { mutableIntStateOf(0) }
    val activeMission = POWER_BI_STAR_DAX_MISSIONS[selectedMissionIndex]

    // Mission 1 state
    var starLinks by remember { mutableStateOf(INITIAL_STAR_LINKS) }
    var selectedSourceTable by remember { mutableStateOf<StarTable?>(null) }
    var starDiagnosticError by remember { mutableStateOf<String?>(null) }
    var starDiagnosticInfo by remember { mutableStateOf<String?>(null) }
    val starEval = remember(starLinks) { evaluateStarSchema(starLinks) }

    // Mission 2 state
    var selectedMatrixRow by remember { mutableStateOf(MatrixRowId.TOTAL) }
    var selectedFormula by remember { mutableStateOf(DaxBonusFormula.NAIVE_IF) }
    val matrixRows = remember(selectedFormula) { evaluateDaxMatrix(selectedFormula) }
    val xrayTrace = remember(selectedMatrixRow, selectedFormula) {
        evaluateDaxXrayTrace(selectedMatrixRow, selectedFormula)
    }
    val m2Solved = selectedFormula == DaxBonusFormula.FIX_SUMX

    // Mission 3 state
    var divisionMode by remember { mutableStateOf(DaxDivisionMode.SLASH_UNSAFE) }
    var filterMode by remember { mutableStateOf(DaxFilterMode.FILTER_FACT_SLOW) }
    val perfEval = remember(divisionMode, filterMode) {
        evaluateDaxPerformance(divisionMode, filterMode)
    }

    val isCurrentSolved = when (selectedMissionIndex) {
        0 -> starEval.isSolved
        1 -> m2Solved
        else -> perfEval.isSolved
    }

    var locallySolvedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(activeMission.id, isCurrentSolved) {
        if (isCurrentSolved) {
            locallySolvedIds = locallySolvedIds + activeMission.id
            onMissionSolved(activeMission.id, activeMission.xpReward)
        }
    }

    val solvedIds = completedLabMissions + locallySolvedIds

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Back Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack)
                    .testTag("pbi_lab_back_button")
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Назад до Арени",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ЛАБ #4 · POWER BI & DAX",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky400,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Зірка + Окуляри DAX",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (solvedIds.count { id -> POWER_BI_STAR_DAX_MISSIONS.any { it.id == id } } == 3) {
                    EmeraldContainer
                } else {
                    Slate800
                },
                border = BorderStroke(1.dp, Slate700)
            ) {
                val count = POWER_BI_STAR_DAX_MISSIONS.count { it.id in solvedIds }
                Text(
                    text = "$count/3 місій",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (count == 3) Emerald400 else Sky300,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Top Mission Selector Pills (1, 2, 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            POWER_BI_STAR_DAX_MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIndex
                val isDone = mission.id in solvedIds
                val pillBg by animateColorAsState(
                    targetValue = when {
                        isSelected -> SkyContainer
                        isDone -> EmeraldContainer.copy(alpha = 0.65f)
                        else -> Slate800
                    },
                    label = "pbi_pill_bg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = when {
                        isSelected -> Sky400
                        isDone -> Emerald500.copy(alpha = 0.65f)
                        else -> Slate700
                    },
                    label = "pbi_pill_border"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = pillBg,
                    border = BorderStroke(1.5.dp, pillBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedMissionIndex = idx }
                        .testTag("pbi_mission_pill_${mission.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Місію пройдено",
                                tint = Emerald400,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = "Місія ${mission.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isSelected -> Sky300
                                isDone -> Emerald400
                                else -> TextSecondary
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Mission Title Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "МІСІЯ ${activeMission.number} З ${POWER_BI_STAR_DAX_MISSIONS.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeMission.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AmberContainer,
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "+${activeMission.xpReward} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = Amber400,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Active Mission Content
        AnimatedContent(
            targetState = selectedMissionIndex,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pbi_mission_body"
        ) { missionIdx ->
            when (missionIdx) {
                0 -> MissionOneStarSchemaPanel(
                    links = starLinks,
                    selectedSource = selectedSourceTable,
                    evaluation = starEval,
                    diagnosticError = starDiagnosticError,
                    diagnosticInfo = starDiagnosticInfo,
                    onTapTable = { tapped ->
                        val currentSrc = selectedSourceTable
                        if (currentSrc == null) {
                            selectedSourceTable = tapped
                            starDiagnosticError = null
                            starDiagnosticInfo = if (tapped.isDim) {
                                "Обрано ${tapped.tableName} (1). Тепер тапни по таблиці Фактів (*)."
                            } else {
                                "Обрано ${tapped.tableName} (*). Обери ціль, щоб перевірити напрямок фільтра."
                            }
                        } else if (currentSrc == tapped) {
                            selectedSourceTable = null
                            starDiagnosticInfo = null
                        } else {
                            val result = attemptCreateStarLink(starLinks, currentSrc, tapped)
                            starLinks = result.updatedLinks
                            starDiagnosticError = result.errorMessage
                            starDiagnosticInfo = result.infoMessage
                            selectedSourceTable = null
                        }
                    },
                    onRemoveLink = { linkId ->
                        starLinks = removeStarLink(starLinks, linkId)
                        starDiagnosticError = null
                        starDiagnosticInfo = "Зв'язок видалено"
                    },
                    onReset = {
                        starLinks = INITIAL_STAR_LINKS
                        selectedSourceTable = null
                        starDiagnosticError = null
                        starDiagnosticInfo = null
                    }
                )

                1 -> MissionTwoDaxMatrixPanel(
                    rows = matrixRows,
                    selectedRow = selectedMatrixRow,
                    selectedFormula = selectedFormula,
                    xrayTrace = xrayTrace,
                    onSelectRow = { selectedMatrixRow = it },
                    onSelectFormula = { selectedFormula = it }
                )

                else -> MissionThreeDaxSpeedPanel(
                    divisionMode = divisionMode,
                    filterMode = filterMode,
                    evaluation = perfEval,
                    onSelectDivision = { divisionMode = it },
                    onSelectFilter = { filterMode = it }
                )
            }
        }

        // Instant Victory Banner
        AnimatedVisibility(visible = isCurrentSolved) {
            PowerBiVictoryBanner(
                mission = activeMission,
                hasNextMission = selectedMissionIndex < POWER_BI_STAR_DAX_MISSIONS.lastIndex,
                onNextMission = {
                    if (selectedMissionIndex < POWER_BI_STAR_DAX_MISSIONS.lastIndex) {
                        selectedMissionIndex += 1
                    } else {
                        onBack()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ============================================================================
// Mission 1 UI: Interactive Star Schema Canvas
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionOneStarSchemaPanel(
    links: List<StarLink>,
    selectedSource: StarTable?,
    evaluation: StarSchemaEvaluation,
    diagnosticError: String?,
    diagnosticInfo: String?,
    onTapTable: (StarTable) -> Unit,
    onRemoveLink: (String) -> Unit,
    onReset: () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    var boardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val cardBounds = remember { mutableStateMapOf<StarTable, Rect>() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scenario Prompt
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Полагодь модель даних Power BI: прибери конфлікти (*:* та Both) і проведи всі 4 чисті стрілки 1 → * від довідників до фактів.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Підказка: тапни Довідник зверху → тапни Факт знизу. Поганий зв'язок можна видалити одним тапом по чіпу нижче.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        // Live Model Health Bar
        val healthBorderColor by animateColorAsState(
            targetValue = when {
                evaluation.isSolved -> Emerald500
                evaluation.conflictCount > 0 -> Rose400.copy(alpha = 0.7f)
                else -> Sky400.copy(alpha = 0.6f)
            },
            label = "star_health_border"
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate800,
            border = BorderStroke(1.dp, healthBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("star_health_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (evaluation.cleanCount == 4) EmeraldContainer else SkyContainer
                    ) {
                        Text(
                            text = "Зв'язки 1→*: ${evaluation.cleanCount}/${evaluation.totalRequired}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (evaluation.cleanCount == 4) Emerald400 else Sky300,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (evaluation.conflictCount == 0) EmeraldContainer else RoseContainer
                    ) {
                        Text(
                            text = "Конфлікти (Both / *:*): ${evaluation.conflictCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (evaluation.conflictCount == 0) Emerald400 else Rose400,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReset)
                        .testTag("star_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Скинути схему",
                        tint = TextSecondary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
            }
        }

        // Interactive Diagram Board (Canvas behind 2x2 Table Cards)
        val boardBorder by animateColorAsState(
            targetValue = if (evaluation.isSolved) Emerald500 else Slate700,
            label = "star_board_border"
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, boardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("star_schema_board")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        boardCoordinates = coords
                    }
            ) {
                // Background Grid & Directional Relationship Arrows
                Canvas(
                    modifier = Modifier.matchParentSize()
                ) {
                    drawBlueprintDotGrid()
                    drawStarRelationships(
                        links = links,
                        bounds = cardBounds,
                        allSolved = evaluation.isSolved,
                        textMeasurer = textMeasurer
                    )
                }

                // 2x2 Table Card Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    // Top Row: Dimensions (Sky400 header)
                    Text(
                        text = "ДОВІДНИКИ (ФІЛЬТРУЮТЬ ЗВЕРХУ — СТОРОНА 1)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        StarTableCard(
                            table = StarTable.DIM_DATE,
                            isSelected = selectedSource == StarTable.DIM_DATE,
                            isSolved = evaluation.isSolved,
                            onBoundsChanged = { rect -> cardBounds[StarTable.DIM_DATE] = rect },
                            boardCoordinates = boardCoordinates,
                            onClick = { onTapTable(StarTable.DIM_DATE) },
                            modifier = Modifier.weight(1f)
                        )
                        StarTableCard(
                            table = StarTable.DIM_BRAND,
                            isSelected = selectedSource == StarTable.DIM_BRAND,
                            isSolved = evaluation.isSolved,
                            onBoundsChanged = { rect -> cardBounds[StarTable.DIM_BRAND] = rect },
                            boardCoordinates = boardCoordinates,
                            onClick = { onTapTable(StarTable.DIM_BRAND) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Generous corridor for crossing 1 -> * arrows and badges
                    Spacer(modifier = Modifier.height(92.dp))

                    // Bottom Row: Facts (Amber400 header)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        StarTableCard(
                            table = StarTable.FACT_SALES,
                            isSelected = selectedSource == StarTable.FACT_SALES,
                            isSolved = evaluation.isSolved,
                            onBoundsChanged = { rect -> cardBounds[StarTable.FACT_SALES] = rect },
                            boardCoordinates = boardCoordinates,
                            onClick = { onTapTable(StarTable.FACT_SALES) },
                            modifier = Modifier.weight(1f)
                        )
                        StarTableCard(
                            table = StarTable.FACT_BUDGET,
                            isSelected = selectedSource == StarTable.FACT_BUDGET,
                            isSolved = evaluation.isSolved,
                            onBoundsChanged = { rect -> cardBounds[StarTable.FACT_BUDGET] = rect },
                            boardCoordinates = boardCoordinates,
                            onClick = { onTapTable(StarTable.FACT_BUDGET) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(34.dp))
                    Text(
                        text = "ТАБЛИЦІ ФАКТІВ (ПРИЙМАЮТЬ ФІЛЬТР — СТОРОНА *)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber400,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Instant Diagnostic Banner (Error or Selection Guidance)
        AnimatedVisibility(visible = diagnosticError != null) {
            diagnosticError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseContainer,
                    border = BorderStroke(1.dp, Rose400),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("star_direction_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Помилка напрямку фільтра",
                            tint = Rose400,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose400,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = diagnosticError == null && diagnosticInfo != null) {
            diagnosticInfo?.let { info ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkyContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Sky400.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Hub,
                            contentDescription = null,
                            tint = Sky300,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = info,
                            style = MaterialTheme.typography.bodySmall,
                            color = Sky300,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Compact Removable Link Pills Below Canvas
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "АКТИВНІ ЗВ'ЯЗКИ (тапни, щоб видалити)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                if (links.isEmpty()) {
                    Text(
                        text = "Зв'язків немає. Тапни Dim_Date або Dim_Brand, а потім — таблицю фактів.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        links.forEach { link ->
                            StarLinkPill(
                                link = link,
                                allSolved = evaluation.isSolved,
                                onClick = { onRemoveLink(link.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarTableCard(
    table: StarTable,
    isSelected: Boolean,
    isSolved: Boolean,
    boardCoordinates: LayoutCoordinates?,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headerBg = if (table.isDim) SkyContainer else AmberContainer
    val headerText = if (table.isDim) Sky300 else Amber400
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> Sky400
            isSolved -> Emerald500.copy(alpha = 0.8f)
            table.isDim -> Sky400.copy(alpha = 0.45f)
            else -> Amber400.copy(alpha = 0.45f)
        },
        label = "table_card_border"
    )
    val borderWidth = if (isSelected) 2.5.dp else 1.2.dp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate800,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .onGloballyPositioned { coords ->
                val board = boardCoordinates
                if (board != null && board.isAttached && coords.isAttached) {
                    val topLeft = board.localPositionOf(coords, Offset.Zero)
                    val size = coords.size
                    onBoundsChanged(
                        Rect(
                            left = topLeft.x,
                            top = topLeft.y,
                            right = topLeft.x + size.width,
                            bottom = topLeft.y + size.height
                        )
                    )
                }
            }
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("star_table_${table.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) Sky400 else headerBg)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = table.tableName,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) OnSky else headerText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            // Table Columns
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = table.badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (table.isDim) Sky400 else Amber400,
                    fontWeight = FontWeight.SemiBold
                )
                table.columns.forEach { col ->
                    Text(
                        text = col,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StarLinkPill(
    link: StarLink,
    allSolved: Boolean,
    onClick: () -> Unit
) {
    val isBad = link.kind != StarLinkKind.CLEAN_ONE_TO_MANY
    val accent = when (link.kind) {
        StarLinkKind.BAD_MANY_TO_MANY -> Rose400
        StarLinkKind.BAD_BIDIRECTIONAL -> Amber400
        StarLinkKind.CLEAN_ONE_TO_MANY -> if (allSolved) Emerald400 else Sky300
    }
    val container = when (link.kind) {
        StarLinkKind.BAD_MANY_TO_MANY -> RoseContainer
        StarLinkKind.BAD_BIDIRECTIONAL -> AmberContainer
        StarLinkKind.CLEAN_ONE_TO_MANY -> if (allSolved) EmeraldContainer else SkyContainer
    }
    val label = when (link.kind) {
        StarLinkKind.BAD_MANY_TO_MANY -> "${link.from.tableName} *:* ${link.to.tableName}"
        StarLinkKind.BAD_BIDIRECTIONAL -> "${link.from.tableName} ↔ Both ${link.to.tableName}"
        StarLinkKind.CLEAN_ONE_TO_MANY -> "${link.from.tableName} 1→* ${link.to.tableName}"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("star_link_pill_${link.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isBad) Icons.Filled.Close else Icons.Filled.CheckCircle,
                contentDescription = if (isBad) "Видалити проблемний зв'язок" else "Активний зв'язок",
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun DrawScope.drawBlueprintDotGrid() {
    val step = 18.dp.toPx()
    val dotColor = Slate750.copy(alpha = 0.55f)
    var x = step
    while (x < size.width) {
        var y = step
        while (y < size.height) {
            drawCircle(color = dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
            y += step
        }
        x += step
    }
}

private fun DrawScope.drawStarRelationships(
    links: List<StarLink>,
    bounds: Map<StarTable, Rect>,
    allSolved: Boolean,
    textMeasurer: TextMeasurer
) {
    links.forEach { link ->
        val fromRect = bounds[link.from] ?: return@forEach
        val toRect = bounds[link.to] ?: return@forEach

        when (link.kind) {
            StarLinkKind.BAD_MANY_TO_MANY -> {
                // Curved dashed Rose400 arc connecting bottom edges of Fact_Sales <-> Fact_Budget
                val start = Offset(fromRect.center.x + fromRect.width * 0.16f, fromRect.bottom)
                val end = Offset(toRect.center.x - toRect.width * 0.16f, toRect.bottom)
                val controlY = maxOf(fromRect.bottom, toRect.bottom) + 28.dp.toPx()
                val midX = (start.x + end.x) / 2f
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(midX, controlY, end.x, end.y)
                }
                drawPath(
                    path = path,
                    color = Rose400,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
                drawArrowHead(
                    tip = start,
                    from = Offset(midX, controlY),
                    color = Rose400
                )
                drawArrowHead(
                    tip = end,
                    from = Offset(midX, controlY),
                    color = Rose400
                )
                drawCanvasBadge(
                    textMeasurer = textMeasurer,
                    text = "*:* (Конфлікт!)",
                    center = Offset(midX, (start.y + controlY) / 2f + 3.dp.toPx()),
                    textColor = Rose400,
                    bgColor = RoseContainer,
                    borderColor = Rose400
                )
            }

            StarLinkKind.BAD_BIDIRECTIONAL -> {
                val start = Offset(fromRect.center.x - 10.dp.toPx(), fromRect.bottom)
                val end = Offset(toRect.center.x - 10.dp.toPx(), toRect.top)
                drawLine(
                    color = Amber400,
                    start = start,
                    end = end,
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawArrowHead(tip = end, from = start, color = Amber400)
                drawArrowHead(tip = start, from = end, color = Amber400)
                drawCanvasBadge(
                    textMeasurer = textMeasurer,
                    text = "Both (Небезпечно)",
                    center = Offset((start.x + end.x) / 2f + 16.dp.toPx(), (start.y + end.y) / 2f),
                    textColor = Amber400,
                    bgColor = AmberContainer,
                    borderColor = Amber400
                )
            }

            StarLinkKind.CLEAN_ONE_TO_MANY -> {
                val lineColor = if (allSolved) Emerald400 else Sky400
                val badgeBg = if (allSolved) EmeraldContainer else SkyContainer
                val isVertical = (link.from == StarTable.DIM_DATE && link.to == StarTable.FACT_SALES) ||
                    (link.from == StarTable.DIM_BRAND && link.to == StarTable.FACT_BUDGET)

                val startX = when {
                    link.from == StarTable.DIM_DATE && link.to == StarTable.FACT_SALES ->
                        fromRect.center.x - fromRect.width * 0.14f
                    link.from == StarTable.DIM_DATE && link.to == StarTable.FACT_BUDGET ->
                        fromRect.center.x + fromRect.width * 0.16f
                    link.from == StarTable.DIM_BRAND && link.to == StarTable.FACT_BUDGET ->
                        fromRect.center.x + fromRect.width * 0.14f
                    else ->
                        fromRect.center.x - fromRect.width * 0.16f
                }
                val endX = when {
                    link.from == StarTable.DIM_DATE && link.to == StarTable.FACT_SALES ->
                        toRect.center.x - toRect.width * 0.14f
                    link.from == StarTable.DIM_DATE && link.to == StarTable.FACT_BUDGET ->
                        toRect.center.x - toRect.width * 0.16f
                    link.from == StarTable.DIM_BRAND && link.to == StarTable.FACT_BUDGET ->
                        toRect.center.x + toRect.width * 0.14f
                    else ->
                        toRect.center.x + toRect.width * 0.16f
                }

                val start = Offset(startX, fromRect.bottom)
                val end = Offset(endX, toRect.top)

                if (isVertical) {
                    if (allSolved) {
                        drawLine(
                            color = Emerald400.copy(alpha = 0.25f),
                            start = start,
                            end = end,
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawLine(
                        color = lineColor,
                        start = start,
                        end = end,
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawArrowHead(tip = end, from = start, color = lineColor)
                    drawCanvasBadge(
                        textMeasurer = textMeasurer,
                        text = "1 → *",
                        center = Offset(start.x, (start.y + end.y) / 2f),
                        textColor = lineColor,
                        bgColor = badgeBg,
                        borderColor = lineColor
                    )
                } else {
                    val midY = (start.y + end.y) / 2f
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        cubicTo(start.x, midY, end.x, midY, end.x, end.y)
                    }
                    if (allSolved) {
                        drawPath(
                            path = path,
                            color = Emerald400.copy(alpha = 0.22f),
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArrowHead(tip = end, from = Offset(end.x, midY), color = lineColor)
                    val labelCenter = Offset(
                        x = start.x + (end.x - start.x) * 0.28f,
                        y = start.y + (end.y - start.y) * 0.30f
                    )
                    drawCanvasBadge(
                        textMeasurer = textMeasurer,
                        text = "1→*",
                        center = labelCenter,
                        textColor = lineColor,
                        bgColor = badgeBg,
                        borderColor = lineColor
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    from: Offset,
    color: Color
) {
    val angle = atan2((tip.y - from.y).toDouble(), (tip.x - from.x).toDouble())
    val arrowLen = 9.dp.toPx()
    val spread = Math.toRadians(28.0)
    val left = Offset(
        x = (tip.x - arrowLen * cos(angle - spread)).toFloat(),
        y = (tip.y - arrowLen * sin(angle - spread)).toFloat()
    )
    val right = Offset(
        x = (tip.x - arrowLen * cos(angle + spread)).toFloat(),
        y = (tip.y - arrowLen * sin(angle + spread)).toFloat()
    )
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawCanvasBadge(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    val style = TextStyle(
        color = textColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
    )
    val layout = textMeasurer.measure(text = text, style = style)
    val padH = 6.dp.toPx()
    val padV = 3.dp.toPx()
    val boxW = layout.size.width + padH * 2
    val boxH = layout.size.height + padV * 2
    val topLeft = Offset(
        x = (center.x - boxW / 2f).coerceIn(4f, (size.width - boxW - 4f).coerceAtLeast(4f)),
        y = (center.y - boxH / 2f).coerceIn(4f, (size.height - boxH - 4f).coerceAtLeast(4f))
    )
    drawRoundRect(
        color = bgColor,
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = borderColor.copy(alpha = 0.8f),
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(topLeft.x + padH, topLeft.y + padV)
    )
}

// ============================================================================
// Mission 2 UI: DAX Matrix X-Ray Inspector
// ============================================================================

@Composable
private fun MissionTwoDaxMatrixPanel(
    rows: List<MatrixRowState>,
    selectedRow: MatrixRowId,
    selectedFormula: DaxBonusFormula,
    xrayTrace: DaxXrayTrace,
    onSelectRow: (MatrixRowId) -> Unit,
    onSelectFormula: (DaxBonusFormula) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scenario Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Менеджер отримує бонус, якщо Факт > Плану. Тапни на рядок 'Разом (Total)', щоб побачити очима контекст фільтрів Power BI, а потім виправ міру!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Interactive 3-Row Matrix Table
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dax_matrix_table")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate850)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Менеджер",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.35f)
                    )
                    Text(
                        text = "План",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = "Факт",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = "Бонус",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.05f)
                    )
                }

                // Data + Total Rows
                rows.forEach { row ->
                    val isSelected = row.id == selectedRow
                    val rowBg by animateColorAsState(
                        targetValue = when {
                            isSelected && row.isTotal && row.isFixed -> EmeraldContainer.copy(alpha = 0.7f)
                            isSelected && row.isError -> RoseContainer.copy(alpha = 0.55f)
                            isSelected -> SkyContainer.copy(alpha = 0.65f)
                            row.isTotal -> Slate850.copy(alpha = 0.85f)
                            else -> Color.Transparent
                        },
                        label = "matrix_row_bg"
                    )
                    val bonusColor by animateColorAsState(
                        targetValue = when {
                            row.isFixed && row.isTotal -> Emerald400
                            row.isError -> Rose400
                            row.bonusUah > 0 -> Emerald400
                            else -> TextSecondary
                        },
                        label = "matrix_bonus_color"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectRow(row.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("dax_matrix_row_${row.id.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1.35f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "Обраний рядок",
                                    tint = if (row.isError) Rose400 else if (row.isFixed) Emerald400 else Sky400,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = row.managerLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (row.isTotal) TextPrimary else TextSecondary,
                                fontWeight = if (row.isTotal || isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Text(
                            text = row.planDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontWeight = if (row.isTotal) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.85f)
                        )
                        Text(
                            text = row.factDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontWeight = if (row.isTotal) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.85f)
                        )
                        AnimatedContent(
                            targetState = row.bonusUah,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "bonus_cell_anim",
                            modifier = Modifier.weight(1.05f)
                        ) { bonusVal ->
                            Text(
                                text = formatBonusUah(bonusVal),
                                style = MaterialTheme.typography.bodyMedium,
                                color = bonusColor,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Live "DAX-окуляри (Контекст фільтрів)" X-Ray Inspector Card
        val inspectorBorder by animateColorAsState(
            targetValue = when {
                selectedFormula == DaxBonusFormula.FIX_SUMX -> Emerald500
                xrayTrace.isFilterRemoved -> Rose400
                else -> Sky400
            },
            label = "xray_border"
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate850,
            border = BorderStroke(1.5.dp, inspectorBorder.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dax_xray_inspector")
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
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = inspectorBorder,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "DAX-ОКУЛЯРИ (КОНТЕКСТ ФІЛЬТРІВ)",
                        style = MaterialTheme.typography.labelSmall,
                        color = inspectorBorder,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Active Filter Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        selectedFormula == DaxBonusFormula.FIX_SUMX -> EmeraldContainer
                        xrayTrace.isFilterRemoved -> RoseContainer
                        else -> SkyContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            selectedFormula == DaxBonusFormula.FIX_SUMX -> Emerald500
                            xrayTrace.isFilterRemoved -> Rose400
                            else -> Sky400
                        }
                    )
                ) {
                    Text(
                        text = xrayTrace.filterPillText,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            selectedFormula == DaxBonusFormula.FIX_SUMX -> Emerald400
                            xrayTrace.isFilterRemoved -> Rose400
                            else -> Sky300
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Step-by-Step Trace
                AnimatedContent(
                    targetState = xrayTrace.stepTrace,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "xray_trace_text"
                ) { trace ->
                    Text(
                        text = trace,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        // 3 Tappable DAX Formula Cards
        Text(
            text = "ОБЕРИ ФОРМУЛУ МІРИ [Бонус Разом]:",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontWeight = FontWeight.Bold
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DaxBonusFormula.entries.forEach { formula ->
                val isSelected = formula == selectedFormula
                val isCorrect = formula == DaxBonusFormula.FIX_SUMX
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isSelected && isCorrect -> Emerald500
                        isSelected -> Rose400
                        else -> Slate700
                    },
                    label = "formula_card_border"
                )
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isSelected && isCorrect -> EmeraldContainer.copy(alpha = 0.55f)
                        isSelected -> RoseContainer.copy(alpha = 0.4f)
                        else -> Slate800
                    },
                    label = "formula_card_bg"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectFormula(formula) }
                        .testTag("dax_formula_${formula.name.lowercase()}")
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
                                text = formula.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (isSelected) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCorrect) EmeraldContainer else RoseContainer
                                ) {
                                    Text(
                                        text = if (isCorrect) "Виправлено ✅" else "${formula.shortBadge} ❌",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCorrect) Emerald400 else Rose400,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate900,
                            border = BorderStroke(1.dp, Slate750),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formula.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected && isCorrect) Emerald400 else Sky300,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Mission 3 UI: DAX Speed & Infinity Lab
// ============================================================================

@Composable
private fun MissionThreeDaxSpeedPanel(
    divisionMode: DaxDivisionMode,
    filterMode: DaxFilterMode,
    evaluation: DaxPerformanceEvaluation,
    onSelectDivision: (DaxDivisionMode) -> Unit,
    onSelectFilter: (DaxFilterMode) -> Unit
) {
    val animatedBarFraction by animateFloatAsState(
        targetValue = evaluation.queryBarFraction,
        label = "dax_speed_bar"
    )
    val skuAccent by animateColorAsState(
        targetValue = if (evaluation.skuIsSafe) Emerald400 else Rose400,
        label = "sku_accent"
    )
    val skuBg by animateColorAsState(
        targetValue = if (evaluation.skuIsSafe) EmeraldContainer.copy(alpha = 0.6f) else RoseContainer.copy(alpha = 0.55f),
        label = "sku_bg"
    )
    val speedAccent by animateColorAsState(
        targetValue = if (evaluation.queryIsFast) Emerald400 else Rose400,
        label = "speed_accent"
    )
    val speedBg by animateColorAsState(
        targetValue = if (evaluation.queryIsFast) EmeraldContainer.copy(alpha = 0.6f) else RoseContainer.copy(alpha = 0.55f),
        label = "speed_bg"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scenario Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Дашборд грузиться 6,4 сек, а на новому SKU без плану вилізло 'Infinity'. Оптимізуй обидві формули ШІ!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Dual Live Telemetry Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card A: New SKU Division Telemetry
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = skuBg,
                border = BorderStroke(1.2.dp, skuAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dax_telemetry_sku")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = skuAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "НОВИЙ SKU",
                            style = MaterialTheme.typography.labelSmall,
                            color = skuAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "План = 0 · Факт = 50 тис.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    AnimatedContent(
                        targetState = evaluation.skuOutputLabel,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "sku_output_anim"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = skuAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Card B: Query Speed Telemetry
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = speedBg,
                border = BorderStroke(1.2.dp, speedAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dax_telemetry_speed")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = speedAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "5 МЛН РЯДКІВ",
                            style = MaterialTheme.typography.labelSmall,
                            color = speedAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    AnimatedContent(
                        targetState = evaluation.querySpeedLabel,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "speed_label_anim"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            color = speedAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    // Animated Latency Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Slate900)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedBarFraction)
                                .clip(RoundedCornerShape(999.dp))
                                .background(speedAccent)
                        )
                    }
                }
            }
        }

        // Fix 1: Plan Execution Measure
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ВИПРАВЛЕННЯ 1 · Міра виконання плану",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                DaxDivisionMode.entries.forEach { mode ->
                    val selected = mode == divisionMode
                    val accent = if (mode.isSafe) Emerald400 else Rose400
                    val container = if (mode.isSafe) EmeraldContainer else RoseContainer
                    DaxOptionToggleCard(
                        code = mode.code,
                        statusTag = mode.tag,
                        selected = selected,
                        accent = accent,
                        container = container,
                        testTag = "dax_div_${mode.name.lowercase()}",
                        onClick = { onSelectDivision(mode) }
                    )
                }
            }
        }

        // Fix 2: Kyiv Revenue in CALCULATE
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ВИПРАВЛЕННЯ 2 · Виручка по Києву в CALCULATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                DaxFilterMode.entries.forEach { mode ->
                    val selected = mode == filterMode
                    val accent = if (mode.isFast) Emerald400 else Rose400
                    val container = if (mode.isFast) EmeraldContainer else RoseContainer
                    DaxOptionToggleCard(
                        code = mode.code,
                        statusTag = mode.tag,
                        selected = selected,
                        accent = accent,
                        container = container,
                        testTag = "dax_filter_${mode.name.lowercase()}",
                        onClick = { onSelectFilter(mode) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DaxOptionToggleCard(
    code: String,
    statusTag: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) container.copy(alpha = 0.55f) else Slate850,
        label = "dax_toggle_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) accent else Slate700,
        label = "dax_toggle_border"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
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
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) container else Slate800
                ) {
                    Text(
                        text = statusTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) accent else TextMuted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (selected) {
                    Text(
                        text = "АКТИВНО",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                ),
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

// ============================================================================
// Victory Banner
// ============================================================================

@Composable
private fun PowerBiVictoryBanner(
    mission: PowerBiMissionSpec,
    hasNextMission: Boolean,
    onNextMission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, Emerald500),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pbi_victory_banner_${mission.number}")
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
                    contentDescription = "Місію пройдено",
                    tint = Emerald400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Місію пройдено! +${mission.xpReward} XP",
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("pbi_next_mission_button")
            ) {
                Text(
                    text = if (hasNextMission) "Наступна місія →" else "Повернутися на Арену",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
