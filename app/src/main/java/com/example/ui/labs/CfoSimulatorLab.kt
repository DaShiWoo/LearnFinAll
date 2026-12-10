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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

const val LAB_ID_CFO_SIMULATOR = "cfo_simulator"

data class CfoMissionSpec(
    val id: String,
    val number: Int,
    val title: String,
    val xpReward: Int,
    val victoryExplanation: String
)

val CFO_SIMULATOR_MISSIONS: List<CfoMissionSpec> = listOf(
    CfoMissionSpec(
        id = "lab_cfo_m1",
        number = 1,
        title = "3 Звіти: Аванс із ПДВ 20%",
        xpReward = 40,
        victoryExplanation = "Передоплата одразу заходить у Cash Flow (+1 200 000 грн) і створює ПДВ за першою подією (+200 000 грн = 1/6), а в P&L виручка 1 000 000 грн потрапить лише після відвантаження в листопаді."
    ),
    CfoMissionSpec(
        id = "lab_cfo_m2",
        number = 2,
        title = "Пульт знижок: врятуй прибуток!",
        xpReward = 45,
        victoryExplanation = "При маржі 40% знижка 20% ріже прибуток з кожної штуки рівно вдвічі (з 400 до 200 грн), тому для збереження 40 000 грн треба продати вдвічі більше (+100% обсягу)."
    ),
    CfoMissionSpec(
        id = "lab_cfo_m3",
        number = 3,
        title = "Ілюзія FIFO при інфляції",
        xpReward = 45,
        victoryExplanation = "При інфляції FIFO списує стару дешеву партію (400 грн) і малює +4 000 грн паперового прибутку — безпечні дивіденди варто рахувати за середньозваженою (24 000 грн), щоб не проїсти оборотний капітал."
    ),
    CfoMissionSpec(
        id = "lab_cfo_m4",
        number = 4,
        title = "Пульт CCC: розморозь 2 000 000 грн",
        xpReward = 50,
        victoryExplanation = "Зменшення днів запасів (DIO) і дебіторки (DSO) разом із подовженням відстрочки постачальникам (DPO) стиснуло цикл CCC до ≤ 40 днів і повернуло в оборот понад 2 000 000 грн кешу."
    )
)

// --- Mission 1: 3-Statement VAT Bucket Model ---

enum class StatementBucket(val title: String, val expectedAmount: String) {
    PNL("P&L (Виручка жовтня)", "0 грн"),
    CASH_FLOW("Cash Flow (Гроші жовтня)", "+1 200 000 грн"),
    VAT("ПДВ зобов'язання (Перша подія)", "+200 000 грн")
}

val MISSION_1_AMOUNT_CHIPS = listOf(
    "0 грн",
    "+200 000 грн",
    "+240 000 грн",
    "+1 000 000 грн",
    "+1 200 000 грн"
)

data class VatBucketFeedback(
    val isSolved: Boolean,
    val vatTrapHint: String? = null,
    val pnlTrapHint: String? = null,
    val genericMismatchHint: String? = null
)

fun evaluateVatBuckets(assignments: Map<StatementBucket, String>): VatBucketFeedback {
    val vatVal = assignments[StatementBucket.VAT]
    val pnlVal = assignments[StatementBucket.PNL]
    val cfVal = assignments[StatementBucket.CASH_FLOW]

    val vatTrap = if (vatVal == "+240 000 грн") {
        "Пастка ШІ! 20% всередині суми — це 1/6 (1 200 000 / 6 = 200 000), а не × 0.2!"
    } else null

    val pnlTrap = if (pnlVal == "+1 000 000 грн" || pnlVal == "+1 200 000 грн") {
        "Товар ще на складі! Виручка 1 000 000 грн без ПДВ потрапить у P&L лише в листопаді."
    } else null

    val allFilled = StatementBucket.entries.all { assignments[it] != null }
    val allCorrect = pnlVal == StatementBucket.PNL.expectedAmount &&
        cfVal == StatementBucket.CASH_FLOW.expectedAmount &&
        vatVal == StatementBucket.VAT.expectedAmount

    val genericHint = if (allFilled && !allCorrect && vatTrap == null && pnlTrap == null) {
        "Баланс ще не зійшовся: згадай, що Cash Flow фіксує весь вхідний платіж, P&L — лише відвантаження, а ПДВ — 1/6 від суми з ПДВ."
    } else null

    return VatBucketFeedback(
        isSolved = allCorrect,
        vatTrapHint = vatTrap,
        pnlTrapHint = pnlTrap,
        genericMismatchHint = genericHint
    )
}

// --- Mission 2: Discount vs Volume Engine ---

data class DiscountSimulation(
    val discountPct: Int,
    val volumeLiftPct: Int,
    val baseProfit: Int,
    val newPrice: Int,
    val newQty: Int,
    val newProfit: Int,
    val profitDelta: Int,
    val volumeMultiplier: Double,
    val requiredLiftPct: Int?,
    val isSolved: Boolean
)

fun calculateDiscountImpact(discountPct: Int, volumeLiftPct: Int): DiscountSimulation {
    val baseProfit = 40_000
    val newPrice = 1000 * (100 - discountPct) / 100
    val newQty = 100 * (100 + volumeLiftPct) / 100
    val unitMargin = newPrice - 600
    val newProfit = newQty * unitMargin
    val requiredLift = if (discountPct >= 40) null else (discountPct * 100.0 / (40.0 - discountPct)).roundToInt()
    val solved = discountPct == 20 && volumeLiftPct >= 100 && newProfit >= baseProfit

    return DiscountSimulation(
        discountPct = discountPct,
        volumeLiftPct = volumeLiftPct,
        baseProfit = baseProfit,
        newPrice = newPrice,
        newQty = newQty,
        newProfit = newProfit,
        profitDelta = newProfit - baseProfit,
        volumeMultiplier = newQty / 100.0,
        requiredLiftPct = requiredLift,
        isSolved = solved
    )
}

// --- Mission 3: FIFO vs Weighted Average Engine ---

enum class InventoryMethod { FIFO, WEIGHTED_AVG }

data class InventoryComparison(
    val batch2Cost: Int,
    val revenue: Int,
    val fifoCogs: Int,
    val fifoProfit: Int,
    val fifoMarginPct: Double,
    val avgCogs: Int,
    val avgProfit: Int,
    val avgMarginPct: Double,
    val paperProfitDelta: Int,
    val paperProfitDeltaPct: Double
)

fun calculateFifoVsWeightedAvg(batch2Cost: Int): InventoryComparison {
    val revenue = 78_000 // 120 * 650
    val fifoCogs = 100 * 400 + 20 * batch2Cost
    val fifoProfit = revenue - fifoCogs
    val fifoMargin = fifoProfit * 100.0 / revenue.toDouble()

    // Weighted average unit cost = (100*400 + 100*batch2Cost) / 200 = (400 + batch2Cost) / 2
    val avgCogs = 60 * (400 + batch2Cost)
    val avgProfit = revenue - avgCogs
    val avgMargin = avgProfit * 100.0 / revenue.toDouble()

    val delta = fifoProfit - avgProfit
    val deltaPct = if (avgProfit > 0) delta * 100.0 / avgProfit.toDouble() else 0.0

    return InventoryComparison(
        batch2Cost = batch2Cost,
        revenue = revenue,
        fifoCogs = fifoCogs,
        fifoProfit = fifoProfit,
        fifoMarginPct = fifoMargin,
        avgCogs = avgCogs,
        avgProfit = avgProfit,
        avgMarginPct = avgMargin,
        paperProfitDelta = delta,
        paperProfitDeltaPct = deltaPct
    )
}

// --- Mission 4: Cash Conversion Cycle (CCC) Engine ---

data class CccSimulation(
    val dio: Int,
    val dso: Int,
    val dpo: Int,
    val cccDays: Int,
    val frozenCash: Int,
    val unfrozenCash: Int,
    val isSolved: Boolean
)

fun calculateCcc(dio: Int, dso: Int, dpo: Int): CccSimulation {
    val dailyTurnover = 100_000
    val baselineFrozen = 6_000_000
    val cccDays = dio + dso - dpo
    val frozenCash = cccDays * dailyTurnover
    val unfrozenCash = baselineFrozen - frozenCash
    return CccSimulation(
        dio = dio,
        dso = dso,
        dpo = dpo,
        cccDays = cccDays,
        frozenCash = frozenCash,
        unfrozenCash = unfrozenCash,
        isSolved = cccDays <= 40
    )
}

private fun formatUahSigned(value: Int, showPlus: Boolean = false): String {
    val sign = when {
        value < 0 -> "-"
        value > 0 && showPlus -> "+"
        else -> ""
    }
    val digits = abs(value).toString()
    val grouped = buildString {
        digits.reversed().forEachIndexed { i, c ->
            if (i > 0 && i % 3 == 0) append(' ')
            append(c)
        }
    }.reversed()
    return "$sign$grouped грн"
}

private fun formatPct1Decimal(value: Double): String {
    val roundedTenths = (value * 10.0).roundToInt()
    val whole = roundedTenths / 10
    val frac = abs(roundedTenths % 10)
    return "$whole,$frac%"
}

@Composable
fun CfoSimulatorLabScreen(
    completedLabMissions: Set<String>,
    onMissionSolved: (missionId: String, xp: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedMissionIndex by remember {
        val firstUnsolved = CFO_SIMULATOR_MISSIONS.indexOfFirst { it.id !in completedLabMissions }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }

    val currentMission = CFO_SIMULATOR_MISSIONS[selectedMissionIndex]
    val alreadyCompletedBefore = currentMission.id in completedLabMissions

    // Per-mission interactive state
    var vatAssignments by remember { mutableStateOf<Map<StatementBucket, String>>(emptyMap()) }
    var activeBucket by remember { mutableStateOf(StatementBucket.PNL) }
    var vatCheckRequested by remember { mutableStateOf(false) }

    var discountPct by remember { mutableIntStateOf(20) }
    var volumeLiftPct by remember { mutableIntStateOf(25) }

    var invMethod by remember { mutableStateOf(InventoryMethod.FIFO) }
    var batch2Cost by remember { mutableIntStateOf(500) }
    var fifoDecisionAnswer by remember { mutableStateOf<String?>(null) }

    var dioDays by remember { mutableIntStateOf(45) }
    var dsoDays by remember { mutableIntStateOf(35) }
    var dpoDays by remember { mutableIntStateOf(20) }

    val vatEval = remember(vatAssignments) { evaluateVatBuckets(vatAssignments) }
    val discountEval = remember(discountPct, volumeLiftPct) { calculateDiscountImpact(discountPct, volumeLiftPct) }
    val invEval = remember(batch2Cost) { calculateFifoVsWeightedAvg(batch2Cost) }
    val cccEval = remember(dioDays, dsoDays, dpoDays) { calculateCcc(dioDays, dsoDays, dpoDays) }

    val isCurrentMissionSolved = when (currentMission.id) {
        "lab_cfo_m1" -> vatEval.isSolved
        "lab_cfo_m2" -> discountEval.isSolved
        "lab_cfo_m3" -> fifoDecisionAnswer == "avg_24k"
        else -> cccEval.isSolved
    }

    LaunchedEffect(currentMission.id, isCurrentMissionSolved) {
        if (isCurrentMissionSolved) {
            onMissionSolved(currentMission.id, currentMission.xpReward)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Back & Lab Title Row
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
                    .testTag("cfo_back_button")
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
                    text = "Пульт CFO & 3 Звіти",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${CFO_SIMULATOR_MISSIONS.count { it.id in completedLabMissions }}/${CFO_SIMULATOR_MISSIONS.size} місій пройдено",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald400
                )
            }
        }

        // Top Mission Level Pills (1 / 2 / 3 / 4 with checkmarks)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CFO_SIMULATOR_MISSIONS.forEachIndexed { idx, mission ->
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
                        .testTag("cfo_mission_pill_${mission.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Місія ${mission.number} пройдена",
                                tint = Emerald400,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = "#${mission.number}",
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

        // Mission Header Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, if (isCurrentMissionSolved) Emerald500.copy(alpha = 0.7f) else Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cfo_mission_header")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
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
        }

        // Animated Mission Body
        AnimatedContent(
            targetState = currentMission.id,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "cfo_mission_content"
        ) { missionId ->
            when (missionId) {
                "lab_cfo_m1" -> MissionOneVatBuckets(
                    assignments = vatAssignments,
                    activeBucket = activeBucket,
                    feedback = vatEval,
                    checkRequested = vatCheckRequested,
                    onSelectBucket = { activeBucket = it },
                    onAssignChip = { chip ->
                        vatCheckRequested = false
                        val updated = vatAssignments + (activeBucket to chip)
                        vatAssignments = updated
                        val nextEmpty = StatementBucket.entries.firstOrNull { it !in updated }
                        if (nextEmpty != null) {
                            activeBucket = nextEmpty
                        }
                    },
                    onVerifyClick = { vatCheckRequested = true }
                )

                "lab_cfo_m2" -> MissionTwoDiscountPanel(
                    simulation = discountEval,
                    onDiscountChange = { discountPct = it },
                    onVolumeLiftChange = { volumeLiftPct = it }
                )

                "lab_cfo_m3" -> MissionThreeFifoPanel(
                    method = invMethod,
                    comparison = invEval,
                    selectedDecision = fifoDecisionAnswer,
                    onMethodChange = { invMethod = it },
                    onBatch2CostChange = { batch2Cost = it },
                    onDecisionSelect = { fifoDecisionAnswer = it }
                )

                else -> MissionFourCccPanel(
                    simulation = cccEval,
                    onDioChange = { dioDays = it },
                    onDsoChange = { dsoDays = it },
                    onDpoChange = { dpoDays = it }
                )
            }
        }

        // Instant Victory Banner
        AnimatedVisibility(visible = isCurrentMissionSolved) {
            CfoVictoryBanner(
                mission = currentMission,
                hasNextMission = selectedMissionIndex < CFO_SIMULATOR_MISSIONS.lastIndex,
                onNextMission = {
                    if (selectedMissionIndex < CFO_SIMULATOR_MISSIONS.lastIndex) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionOneVatBuckets(
    assignments: Map<StatementBucket, String>,
    activeBucket: StatementBucket,
    feedback: VatBucketFeedback,
    checkRequested: Boolean,
    onSelectBucket: (StatementBucket) -> Unit,
    onAssignChip: (String) -> Unit,
    onVerifyClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scenario Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "28 жовтня клієнт перерахував ТОВ передоплату 1 200 000 грн (з ПДВ 20%). Товар відвантажимо 5 листопада. Розклади суми по 3 звітах за ЖОВТЕНЬ:",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(14.dp)
            )
        }

        // 3 Target Buckets
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatementBucket.entries.forEach { bucket ->
                val value = assignments[bucket]
                val isSelected = bucket == activeBucket
                val isCorrect = value == bucket.expectedAmount
                val showError = value != null && !isCorrect && (
                    checkRequested ||
                        (bucket == StatementBucket.VAT && value == "+240 000 грн") ||
                        (bucket == StatementBucket.PNL && (value == "+1 000 000 грн" || value == "+1 200 000 грн"))
                    )

                val borderColor = when {
                    feedback.isSolved -> Emerald500
                    showError -> Rose400
                    isSelected -> Sky400
                    value != null -> Sky400.copy(alpha = 0.45f)
                    else -> Slate700
                }
                val bgColor = when {
                    feedback.isSolved -> EmeraldContainer.copy(alpha = 0.65f)
                    showError -> RoseContainer.copy(alpha = 0.7f)
                    isSelected -> SkyContainer.copy(alpha = 0.7f)
                    else -> Slate800
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectBucket(bucket) }
                        .testTag("cfo_bucket_${bucket.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bucket.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Sky300 else TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isSelected) "Вибрано — тапни суму нижче" else "Тапни, щоб змінити",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                feedback.isSolved -> EmeraldContainer
                                showError -> RoseContainer
                                value != null -> Slate850
                                else -> Slate750
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    feedback.isSolved -> Emerald400
                                    showError -> Rose400
                                    value != null -> Sky400.copy(alpha = 0.6f)
                                    else -> Slate700
                                }
                            )
                        ) {
                            Text(
                                text = value ?: "Обрати...",
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    feedback.isSolved -> Emerald400
                                    showError -> Rose400
                                    value != null -> TextPrimary
                                    else -> TextMuted
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Amount Chips Palette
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
                    text = "ОБЕРИ СУМУ ДЛЯ «${activeBucket.title.uppercase()}»",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MISSION_1_AMOUNT_CHIPS.forEachIndexed { idx, chip ->
                        val isAssignedHere = assignments[activeBucket] == chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isAssignedHere) SkyContainer else Slate850,
                            border = BorderStroke(
                                width = if (isAssignedHere) 1.5.dp else 1.dp,
                                color = if (isAssignedHere) Sky400 else Slate700
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAssignChip(chip) }
                                .testTag("cfo_amount_chip_$idx")
                        ) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAssignedHere) Sky300 else TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Smart Trap Hints
        AnimatedVisibility(visible = feedback.vatTrapHint != null) {
            feedback.vatTrapHint?.let { hint ->
                TrapHintBanner(text = hint, accent = Rose400, container = RoseContainer)
            }
        }
        AnimatedVisibility(visible = feedback.pnlTrapHint != null) {
            feedback.pnlTrapHint?.let { hint ->
                TrapHintBanner(text = hint, accent = Amber400, container = AmberContainer)
            }
        }
        AnimatedVisibility(visible = checkRequested && feedback.genericMismatchHint != null) {
            feedback.genericMismatchHint?.let { hint ->
                TrapHintBanner(text = hint, accent = Amber400, container = AmberContainer)
            }
        }

        if (!feedback.isSolved) {
            Button(
                onClick = onVerifyClick,
                enabled = assignments.size == StatementBucket.entries.size,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sky400,
                    contentColor = OnSky
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("cfo_m1_verify_button")
            ) {
                Text(
                    text = "Перевірити баланс (${assignments.size}/3)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MissionTwoDiscountPanel(
    simulation: DiscountSimulation,
    onDiscountChange: (Int) -> Unit,
    onVolumeLiftChange: (Int) -> Unit
) {
    val profitColor by animateColorAsState(
        targetValue = if (simulation.newProfit >= simulation.baseProfit) Emerald400 else Rose400,
        label = "m2_profit_color"
    )
    val maxScale = maxOf(60_000f, simulation.newProfit.toFloat().coerceAtLeast(40_000f))
    val baseFraction by animateFloatAsState(
        targetValue = (simulation.baseProfit / maxScale).coerceIn(0.05f, 1f),
        label = "m2_base_bar"
    )
    val newFraction by animateFloatAsState(
        targetValue = (simulation.newProfit.coerceAtLeast(0) / maxScale).coerceIn(0.03f, 1f),
        label = "m2_new_bar"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Відділ продажів дав знижку 20% (ціна 800 грн) і пообіцяв +25% до обсягу. Перевір, що сталося з прибутком, і знайди точку беззбитковості по обсягу при знижці 20%!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Text(
                    text = "База: 100 шт × 1 000 грн (собівартість 600 грн, маржа 40%) = 40 000 грн прибутку.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // Live Profit Gauge Comparison Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, profitColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cfo_m2_gauge_card")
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
                        text = "ПОРІВНЯННЯ ПРИБУТКУ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (simulation.profitDelta >= 0) EmeraldContainer else RoseContainer
                    ) {
                        Text(
                            text = if (simulation.profitDelta >= 0) {
                                "${formatUahSigned(simulation.profitDelta, showPlus = true)} · ${String.format("%.1f", simulation.volumeMultiplier)}× продажів (+${simulation.volumeLiftPct}%)"
                            } else {
                                "${formatUahSigned(simulation.profitDelta)} збитку до бази"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = profitColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Bar A: Base profit
                GaugeBarRow(
                    label = "Базовий прибуток (100 шт)",
                    valueText = formatUahSigned(simulation.baseProfit),
                    fraction = baseFraction,
                    barColor = Sky400
                )

                // Bar B: New profit
                GaugeBarRow(
                    label = "Новий прибуток (${simulation.newQty} шт × ${simulation.newPrice} грн)",
                    valueText = formatUahSigned(simulation.newProfit),
                    fraction = newFraction,
                    barColor = profitColor
                )

                // Formula Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Необхідний ріст = Знижка / (Маржа − Знижка)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Sky300,
                            fontWeight = FontWeight.SemiBold
                        )
                        val reqText = simulation.requiredLiftPct?.let {
                            "При знижці ${simulation.discountPct}% потрібно щонайменше +$it% обсягу (у ${String.format("%.2f", 1.0 + it / 100.0)}× більше штук)"
                        } ?: "Знижка ≥ 40% з'їдає всю маржу — прибуток 0 або мінус!"
                        Text(
                            text = reqText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Sliders Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabeledStepSlider(
                    title = "Знижка %",
                    valueText = "${simulation.discountPct}% (ціна ${simulation.newPrice} грн)",
                    value = simulation.discountPct.toFloat(),
                    valueRange = 0f..30f,
                    steps = 5,
                    accentColor = Amber400,
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 30)
                        onDiscountChange(snapped)
                    },
                    testTag = "cfo_m2_discount_slider"
                )
                LabeledStepSlider(
                    title = "Ріст обсягу (шт)",
                    valueText = "+${simulation.volumeLiftPct}% (${simulation.newQty} шт)",
                    value = simulation.volumeLiftPct.toFloat(),
                    valueRange = 0f..150f,
                    steps = 29,
                    accentColor = Emerald400,
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 150)
                        onVolumeLiftChange(snapped)
                    },
                    testTag = "cfo_m2_volume_slider"
                )
            }
        }
    }
}

@Composable
private fun MissionThreeFifoPanel(
    method: InventoryMethod,
    comparison: InventoryComparison,
    selectedDecision: String?,
    onMethodChange: (InventoryMethod) -> Unit,
    onBatch2CostChange: (Int) -> Unit,
    onDecisionSelect: (String) -> Unit
) {
    val activeCogs = if (method == InventoryMethod.FIFO) comparison.fifoCogs else comparison.avgCogs
    val activeProfit = if (method == InventoryMethod.FIFO) comparison.fifoProfit else comparison.avgProfit
    val activeMargin = if (method == InventoryMethod.FIFO) comparison.fifoMarginPct else comparison.avgMarginPct

    val cogsFraction by animateFloatAsState(
        targetValue = (activeCogs.toFloat() / comparison.revenue.toFloat()).coerceIn(0.1f, 0.9f),
        label = "m3_cogs_fraction"
    )
    val profitFraction = (1f - cogsFraction).coerceIn(0.1f, 0.9f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Setup Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Партія 1: 100 шт × 400 грн · Партія 2: 100 шт × ${comparison.batch2Cost} грн",
                    style = MaterialTheme.typography.labelLarge,
                    color = Sky300,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Продано 120 шт × 650 грн → Виручка = 78 000 грн. Перемикай метод обліку і рухай ціну нової партії!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Method Switcher & Batch 2 Cost Slider
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MethodTogglePill(
                        label = "FIFO",
                        selected = method == InventoryMethod.FIFO,
                        accent = Amber400,
                        container = AmberContainer,
                        onClick = { onMethodChange(InventoryMethod.FIFO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cfo_m3_toggle_fifo")
                    )
                    MethodTogglePill(
                        label = "Середньозважена",
                        selected = method == InventoryMethod.WEIGHTED_AVG,
                        accent = Emerald400,
                        container = EmeraldContainer,
                        onClick = { onMethodChange(InventoryMethod.WEIGHTED_AVG) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cfo_m3_toggle_avg")
                    )
                }

                LabeledStepSlider(
                    title = "Ціна нової партії (грн/шт)",
                    valueText = "${comparison.batch2Cost} грн/шт",
                    value = comparison.batch2Cost.toFloat(),
                    valueRange = 400f..550f,
                    steps = 5,
                    accentColor = Sky400,
                    onValueChange = { raw ->
                        val snapped = (400 + ((raw - 400f) / 25f).roundToInt() * 25).coerceIn(400, 550)
                        onBatch2CostChange(snapped)
                    },
                    testTag = "cfo_m3_batch2_slider"
                )
            }
        }

        // Stacked COGS vs Profit Comparison Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(
                1.dp,
                if (method == InventoryMethod.FIFO && comparison.paperProfitDelta > 0) Amber400.copy(alpha = 0.65f) else Emerald500.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cfo_m3_stacked_card")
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
                        text = if (method == InventoryMethod.FIFO) "МЕТОД FIFO" else "СЕРЕДНЬОЗВАЖЕНА",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (method == InventoryMethod.FIFO) Amber400 else Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Маржа ${formatPct1Decimal(activeMargin)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Stacked Horizontal Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(cogsFraction)
                            .fillMaxHeight()
                            .background(Slate700),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COGS ${activeCogs / 1000}k",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(profitFraction)
                            .fillMaxHeight()
                            .background(if (method == InventoryMethod.FIFO) Amber400 else Emerald500),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${activeProfit / 1000}k",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Собівартість (COGS): ${formatUahSigned(activeCogs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Прибуток: ${formatUahSigned(activeProfit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (method == InventoryMethod.FIFO) Amber400 else Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (method == InventoryMethod.FIFO && comparison.paperProfitDelta > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "+${formatUahSigned(comparison.paperProfitDelta)} (+${formatPct1Decimal(comparison.paperProfitDeltaPct)}) паперового прибутку проти середньозваженої!",
                            style = MaterialTheme.typography.labelMedium,
                            color = Amber400,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Final Decision Check
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "РІШЕННЯ CFO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Власник хоче вивести дивіденди з цього продажу при ціні нової партії 500 грн. Яку максимальну суму безпечно вивести, щоб не з'їсти оборотний капітал?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                val pickedWrong = selectedDecision == "fifo_28k"
                val pickedRight = selectedDecision == "avg_24k"

                DecisionOptionButton(
                    label = "28 000 грн (прибуток за FIFO)",
                    selected = pickedWrong,
                    accent = if (pickedWrong) Rose400 else Slate700,
                    container = if (pickedWrong) RoseContainer else Slate850,
                    onClick = { onDecisionSelect("fifo_28k") },
                    testTag = "cfo_m3_option_fifo"
                )
                DecisionOptionButton(
                    label = "24 000 грн (реалістична середньозважена)",
                    selected = pickedRight,
                    accent = if (pickedRight) Emerald500 else Slate700,
                    container = if (pickedRight) EmeraldContainer else Slate850,
                    onClick = { onDecisionSelect("avg_24k") },
                    testTag = "cfo_m3_option_avg"
                )

                AnimatedVisibility(visible = pickedWrong) {
                    TrapHintBanner(
                        text = "Пастка FIFO! 28 000 грн пораховані за старою ціною 400 грн — вивівши їх, компанії забракне 4 000 грн на закупівлю нової партії по 500 грн.",
                        accent = Rose400,
                        container = RoseContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionFourCccPanel(
    simulation: CccSimulation,
    onDioChange: (Int) -> Unit,
    onDsoChange: (Int) -> Unit,
    onDpoChange: (Int) -> Unit
) {
    val statusAccent by animateColorAsState(
        targetValue = when {
            simulation.isSolved -> Emerald400
            simulation.cccDays <= 50 -> Amber400
            else -> Rose400
        },
        label = "m4_status_accent"
    )
    val statusContainer = when {
        simulation.isSolved -> EmeraldContainer
        simulation.cccDays <= 50 -> AmberContainer
        else -> RoseContainer
    }
    val statusLabel = when {
        simulation.isSolved -> "Кеш розморожено!"
        simulation.cccDays <= 50 -> "Ще трохи до ≤ 40 дн."
        else -> "Касовий тиск!"
    }
    val frozenFraction by animateFloatAsState(
        targetValue = (simulation.frozenCash.toFloat() / 8_000_000f).coerceIn(0.15f, 1f),
        label = "m4_frozen_bar"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Equation & Unfrozen Cash KPI Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.2.dp, statusAccent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cfo_m4_ccc_card")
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
                        text = "ОБОРОТ 100 000 ГРН / ДЕНЬ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusContainer,
                        border = BorderStroke(1.dp, statusAccent)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Live Equation
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "CCC = DIO (${simulation.dio}) + DSO (${simulation.dso}) − DPO (${simulation.dpo}) = ${simulation.cccDays} дн.",
                        style = MaterialTheme.typography.titleSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("cfo_m4_equation_text")
                    )
                }

                // Big Unfrozen Cash KPI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Вивільнено кешу (ціль: +2 000 000 грн)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = formatUahSigned(simulation.unfrozenCash, showPlus = true),
                                style = MaterialTheme.typography.titleLarge,
                                color = statusAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("cfo_m4_unfrozen_kpi")
                            )
                        }
                    }
                }

                GaugeBarRow(
                    label = "Заморожено в оборотному капіталі (ціль ≤ 4 000 000 грн)",
                    valueText = formatUahSigned(simulation.frozenCash),
                    fraction = frozenFraction,
                    barColor = statusAccent
                )
            }
        }

        // 3 Working Capital Sliders
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabeledStepSlider(
                    title = "DIO (Дні запасів на складі)",
                    valueText = "${simulation.dio} дн.",
                    value = simulation.dio.toFloat(),
                    valueRange = 35f..55f,
                    steps = 19,
                    accentColor = Sky400,
                    onValueChange = { onDioChange(it.roundToInt().coerceIn(35, 55)) },
                    testTag = "cfo_m4_dio_slider"
                )
                LabeledStepSlider(
                    title = "DSO (Відстрочка клієнтам)",
                    valueText = "${simulation.dso} дн.",
                    value = simulation.dso.toFloat(),
                    valueRange = 25f..45f,
                    steps = 19,
                    accentColor = Amber400,
                    onValueChange = { onDsoChange(it.roundToInt().coerceIn(25, 45)) },
                    testTag = "cfo_m4_dso_slider"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabeledStepSlider(
                        title = "DPO (Відстрочка від постачальника)",
                        valueText = "${simulation.dpo} дн.",
                        value = simulation.dpo.toFloat(),
                        valueRange = 15f..30f,
                        steps = 14,
                        accentColor = Emerald400,
                        onValueChange = { onDpoChange(it.roundToInt().coerceIn(15, 30)) },
                        testTag = "cfo_m4_dpo_slider"
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Чим більший DPO, тим МЕНШЕ заморожених грошей!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Slate750)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun LabeledStepSlider(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Slate700
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun MethodTogglePill(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) container else Slate850,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else Slate700),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DecisionOptionButton(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun TrapHintBanner(
    text: String,
    accent: Color,
    container: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun CfoVictoryBanner(
    mission: CfoMissionSpec,
    hasNextMission: Boolean,
    onNextMission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, Emerald500),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cfo_victory_banner")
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
                    text = "Рішення CFO! Місія ${mission.number} пройдена",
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
                    .testTag("cfo_next_mission_button")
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
