package com.example.ui.labs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.audio.AppSoundEffect
import com.example.audio.LocalAudioEngine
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
import kotlin.math.roundToInt

const val LAB_ID_WAVE2_MASTER = "wave2_master_lab"

data class Wave2LabMissionSpec(
    val id: String,
    val number: Int,
    val titleUk: String,
    val titleEn: String,
    val xpReward: Int
)

val WAVE2_MASTER_MISSIONS: List<Wave2LabMissionSpec> = listOf(
    Wave2LabMissionSpec(
        id = "lab_w2_m1_rows_vs_range",
        number = 1,
        titleUk = "1 · Вікна SQL: ROWS vs RANGE",
        titleEn = "1 · SQL Windows: ROWS vs RANGE",
        xpReward = 55
    ),
    Wave2LabMissionSpec(
        id = "lab_w2_m2_cvp_91",
        number = 2,
        titleUk = "2 · CVP і Рахунок 91 (НП(С)БО 16)",
        titleEn = "2 · CVP & Account 91 Idle Cost",
        xpReward = 55
    ),
    Wave2LabMissionSpec(
        id = "lab_w2_m3_unit_econ_dax",
        number = 3,
        titleUk = "3 · LTV/CAC + KEEPFILTERS + Unpivot",
        titleEn = "3 · LTV/CAC + KEEPFILTERS + Unpivot",
        xpReward = 55
    )
)

// Pure unit-testable evaluators for Wave 2 Master Lab

data class WindowLedgerRowResult(
    val txnId: Int,
    val date: String,
    val amount: Int,
    val runningTotal: Int,
    val hasJumpBug: Boolean
)

fun evaluateWave2WindowFrame(
    useRowsFrame: Boolean,
    includeTieBreakerId: Boolean
): Pair<List<WindowLedgerRowResult>, Boolean> {
    val rows = listOf(
        Triple(1, "2026-11-01", 100_000),
        Triple(2, "2026-11-05", 150_000),
        Triple(3, "2026-11-05", 250_000),
        Triple(4, "2026-11-10", 300_000)
    )
    val evaluated = if (!useRowsFrame) {
        // Default RANGE collapses duplicate dates into peers -> both 2026-11-05 rows show 500_000!
        listOf(
            WindowLedgerRowResult(1, "2026-11-01", 100_000, 100_000, false),
            WindowLedgerRowResult(2, "2026-11-05", 150_000, 500_000, true),
            WindowLedgerRowResult(3, "2026-11-05", 250_000, 500_000, false),
            WindowLedgerRowResult(4, "2026-11-10", 300_000, 800_000, false)
        )
    } else {
        var acc = 0
        rows.map { (id, dt, amt) ->
            acc += amt
            WindowLedgerRowResult(id, dt, amt, acc, hasJumpBug = !includeTieBreakerId && dt == "2026-11-05")
        }
    }
    return evaluated to (useRowsFrame && includeTieBreakerId)
}

data class Account91CvpResult(
    val utilizationPct: Int,
    val allocatedToInventory23: Int,
    val expensedIdle901: Int,
    val paperProfitInflation: Int,
    val breakevenUnits: Int,
    val isSolved: Boolean
)

fun evaluateWave2Account91AndCvp(
    utilizationPct: Int,
    splitIdleTo901: Boolean,
    useContributionMarginForCvp: Boolean
): Account91CvpResult {
    val fixedOverhead91 = 1_000_000
    val util = utilizationPct.coerceIn(40, 100)
    val trueAllocated23 = (fixedOverhead91 * util) / 100
    val trueIdle901 = fixedOverhead91 - trueAllocated23
    val allocated23 = if (splitIdleTo901) trueAllocated23 else fixedOverhead91
    val expensed901 = if (splitIdleTo901) trueIdle901 else 0
    val paperInflation = if (splitIdleTo901) 0 else trueIdle901
    // Price 1000, Variable Cost 600 -> CM = 400; Fixed = 600_000 -> BEP = 1500 units (vs wrong 600 if divided by Price)
    val breakeven = if (useContributionMarginForCvp) 1_500 else 600
    val solved = splitIdleTo901 && useContributionMarginForCvp && util <= 70
    return Account91CvpResult(
        utilizationPct = util,
        allocatedToInventory23 = allocated23,
        expensedIdle901 = expensed901,
        paperProfitInflation = paperInflation,
        breakevenUnits = breakeven,
        isSolved = solved
    )
}

fun evaluateWave2ModelAudit(
    ltvUsesContributionMargin: Boolean,
    daxUsesKeepFilters: Boolean,
    pqUsesUnpivotOtherColumns: Boolean
): Triple<Double, String, Boolean> {
    // Revenue LTV = 6000, CM = 20% -> True LTV = 1200, CAC = 1500 -> True ratio = 0.8x (vs fake 4.0x)
    val ratio = if (ltvUsesContributionMargin) 0.8 else 4.0
    val solved = ltvUsesContributionMargin && daxUsesKeepFilters && pqUsesUnpivotOtherColumns
    val verdict = if (solved) "AUDIT_PASS" else "AUDIT_TRAP"
    return Triple(ratio, verdict, solved)
}

@Composable
fun Wave2MasterLabScreen(
    completedLabMissions: Set<String>,
    onMissionSolved: (missionId: String, xpReward: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val audio = LocalAudioEngine.current
    var selectedMissionIdx by remember {
        val firstUnsolved = WAVE2_MASTER_MISSIONS.indexOfFirst { it.id !in completedLabMissions }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }
    var localSolved by remember(completedLabMissions) { mutableStateOf(completedLabMissions) }

    val activeMission = WAVE2_MASTER_MISSIONS[selectedMissionIdx]
    val solvedCount = WAVE2_MASTER_MISSIONS.count { it.id in localSolved }

    fun markSolved(mission: Wave2LabMissionSpec) {
        if (mission.id !in localSolved) {
            localSolved = localSolved + mission.id
            audio?.playSfx(AppSoundEffect.STREAK_FANFARE)
            onMissionSolved(mission.id, mission.xpReward)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Back & Header Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onBack)
                .testTag("wave2_lab_back_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Назад до Арени", "Back to Arena"),
                        tint = Sky400,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("ЛАБ #6 · Про-Пульт Хвилі 2", "LAB #6 · Wave 2 Pro Desk"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$solvedCount/${WAVE2_MASTER_MISSIONS.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (solvedCount == WAVE2_MASTER_MISSIONS.size) Emerald400 else Sky300,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Mission Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WAVE2_MASTER_MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIdx
                val isDone = mission.id in localSolved
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isSelected -> SkyContainer
                        isDone -> EmeraldContainer.copy(alpha = 0.65f)
                        else -> Slate850
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected -> Sky400
                            isDone -> Emerald400.copy(alpha = 0.6f)
                            else -> Slate700
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            audio?.playSfx(AppSoundEffect.UI_TAP)
                            selectedMissionIdx = idx
                        }
                        .testTag("wave2_lab_tab_$idx")
                ) {
                    Text(
                        text = tr("М${mission.number}", "M${mission.number}") + if (isDone) " ✅" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) Sky300 else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        Text(
            text = tr(activeMission.titleUk, activeMission.titleEn),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        when (selectedMissionIdx) {
            0 -> Mission1RowsVsRange(
                alreadySolved = activeMission.id in localSolved,
                onSolved = { markSolved(activeMission) }
            )
            1 -> Mission2CvpAccount91(
                alreadySolved = activeMission.id in localSolved,
                onSolved = { markSolved(activeMission) }
            )
            else -> Mission3UnitEconDaxPq(
                alreadySolved = activeMission.id in localSolved,
                onSolved = { markSolved(activeMission) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun Mission1RowsVsRange(
    alreadySolved: Boolean,
    onSolved: () -> Unit
) {
    val audio = LocalAudioEngine.current
    var useRowsFrame by remember { mutableStateOf(false) }
    var includeTieBreaker by remember { mutableStateOf(false) }
    val (rows, isSolved) = remember(useRowsFrame, includeTieBreaker) {
        evaluateWave2WindowFrame(useRowsFrame, includeTieBreaker)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = tr(
                "2 платежі прийшли 2026-11-05. Перемкни віконну рамку та tie-breaker так, щоб рядок #2 чесно показав 250 000 замість стрибка 500 000!",
                "2 payments landed on 2026-11-05. Switch the window frame and tie-breaker so row #2 shows 250,000 instead of jumping to 500,000!"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        // Live SQL Preview
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Slate950,
            border = BorderStroke(1.dp, if (isSolved) Emerald400 else Amber400.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val orderClause = if (includeTieBreaker) "ORDER BY txn_date, txn_id" else "ORDER BY txn_date"
            val frameClause = if (useRowsFrame) "ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW" else "RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW -- (default!)"
            Text(
                text = "SUM(amount_uah) OVER (\n  $orderClause\n  $frameClause\n)",
                style = CodeTextStyle,
                color = if (isSolved) Emerald400 else Sky300,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Toggle Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TogglePill(
                label = if (useRowsFrame) "Frame: ROWS ✅" else "Frame: RANGE ❌",
                active = useRowsFrame,
                testTag = "w2_m1_toggle_rows",
                modifier = Modifier.weight(1f),
                onClick = {
                    audio?.playSfx(AppSoundEffect.UI_TAP)
                    useRowsFrame = !useRowsFrame
                }
            )
            TogglePill(
                label = if (includeTieBreaker) "Tie-breaker: +txn_id ✅" else tr("Без txn_id ⚠️", "No txn_id ⚠️"),
                active = includeTieBreaker,
                testTag = "w2_m1_toggle_tiebreaker",
                modifier = Modifier.weight(1f),
                onClick = {
                    audio?.playSfx(AppSoundEffect.UI_TAP)
                    includeTieBreaker = !includeTieBreaker
                }
            )
        }

        // Live Ledger Table
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (r.hasJumpBug) RoseContainer.copy(alpha = 0.7f) else Slate850,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${r.txnId} · ${r.date}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("+${r.amount / 1000}k", style = MaterialTheme.typography.labelSmall, color = Sky300)
                        Text(
                            text = "Σ ${r.runningTotal / 1000}k" + if (r.hasJumpBug) " ❌" else " ✅",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (r.hasJumpBug) Rose300 else Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        MissionSubmitStrip(
            isSolved = isSolved,
            alreadySolved = alreadySolved,
            xpReward = 55,
            hintText = tr(
                "Увімкни ROWS + tie-breaker txn_id для детермінованого наростаючого підсумку.",
                "Enable ROWS + txn_id tie-breaker for a deterministic running total."
            ),
            buttonTag = "w2_m1_claim_btn",
            onClaim = onSolved
        )
    }
}

@Composable
private fun Mission2CvpAccount91(
    alreadySolved: Boolean,
    onSolved: () -> Unit
) {
    val audio = LocalAudioEngine.current
    var utilization by remember { mutableFloatStateOf(60f) }
    var splitIdleTo901 by remember { mutableStateOf(false) }
    var useCmForCvp by remember { mutableStateOf(false) }

    val eval = remember(utilization.roundToInt(), splitIdleTo901, useCmForCvp) {
        evaluateWave2Account91AndCvp(utilization.roundToInt(), splitIdleTo901, useCmForCvp)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = tr(
                "Цех працює на ${eval.utilizationPct}% нормальної потужності (постійний 91 рахунок = 1 000 000 грн). Налаштуй розподіл за НП(С)БО 16 та коректний CVP при завантаженні ≤ 70%!",
                "Plant runs at ${eval.utilizationPct}% of normal capacity (fixed Account 91 = 1,000,000 UAH). Configure NP(S)BO 16 idle-capacity split and accurate CVP at ≤ 70% utilization!"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = tr("Завантаження цеху: ${eval.utilizationPct}%", "Plant Capacity Utilization: ${eval.utilizationPct}%"),
                    style = MaterialTheme.typography.labelLarge,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = utilization,
                    onValueChange = { utilization = it },
                    valueRange = 40f..100f,
                    steps = 5,
                    colors = SliderDefaults.colors(thumbColor = Sky400, activeTrackColor = Sky400)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("На склад (23/26): ${eval.allocatedToInventory23 / 1000}к", "To Inventory (23/26): ${eval.allocatedToInventory23 / 1000}k"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Sky300
                    )
                    Text(
                        text = tr("Простій (901): ${eval.expensedIdle901 / 1000}к", "Idle Cost (901): ${eval.expensedIdle901 / 1000}k"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (splitIdleTo901) Emerald400 else Rose300,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (eval.paperProfitInflation > 0) {
                        tr(
                            "⚠️ У запасах на складі сховано +${eval.paperProfitInflation / 1000}к «паперового прибутку»!",
                            "⚠️ +${eval.paperProfitInflation / 1000}k of paper profit is hidden inside Inventory!"
                        )
                    } else {
                        tr(
                            "✅ Нуль роздуття залишків: простій чесно пішов у P&L (901) · BEP = ${eval.breakevenUnits} шт.",
                            "✅ Zero inventory bloat: idle cost expensed to P&L (901) · BEP = ${eval.breakevenUnits} units."
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (eval.paperProfitInflation > 0) Rose300 else Emerald400
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TogglePill(
                label = if (splitIdleTo901) tr("Простій → 901 ✅", "Idle → 901 ✅") else tr("Все в 23/26 ❌", "All to 23/26 ❌"),
                active = splitIdleTo901,
                testTag = "w2_m2_toggle_901",
                modifier = Modifier.weight(1f),
                onClick = {
                    audio?.playSfx(AppSoundEffect.UI_TAP)
                    splitIdleTo901 = !splitIdleTo901
                }
            )
            TogglePill(
                label = if (useCmForCvp) tr("CVP: Маржа (1500) ✅", "CVP: CM (1500) ✅") else tr("CVP: Ціна (600) ❌", "CVP: Price (600) ❌"),
                active = useCmForCvp,
                testTag = "w2_m2_toggle_cvp",
                modifier = Modifier.weight(1f),
                onClick = {
                    audio?.playSfx(AppSoundEffect.UI_TAP)
                    useCmForCvp = !useCmForCvp
                }
            )
        }

        MissionSubmitStrip(
            isSolved = eval.isSolved,
            alreadySolved = alreadySolved,
            xpReward = 55,
            hintText = tr(
                "Тримай завантаження ≤ 70%, спиши простій на 901 і перемкни CVP на маржинальний дохід.",
                "Keep utilization ≤ 70%, expense idle overhead to 901, and switch CVP to Contribution Margin."
            ),
            buttonTag = "w2_m2_claim_btn",
            onClaim = onSolved
        )
    }
}

@Composable
private fun Mission3UnitEconDaxPq(
    alreadySolved: Boolean,
    onSolved: () -> Unit
) {
    val audio = LocalAudioEngine.current
    var ltvOnCm by remember { mutableStateOf(false) }
    var daxKeepFilters by remember { mutableStateOf(false) }
    var pqUnpivotOther by remember { mutableStateOf(false) }

    val (ratio, _, isSolved) = remember(ltvOnCm, daxKeepFilters, pqUnpivotOther) {
        evaluateWave2ModelAudit(ltvOnCm, daxKeepFilters, pqUnpivotOther)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = tr(
                "Фінальний аудит Хвилі 2: знешкодь 3 тихі пастки в одному звіті — LTV на виручці, перезапис фільтра в CALCULATE та жорсткі місяці в Power Query!",
                "Final Wave 2 Audit: disarm 3 silent traps in one CFO model — Revenue LTV, CALCULATE filter overwrite, and hardcoded Power Query month columns!"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSolved) EmeraldContainer.copy(alpha = 0.55f) else RoseContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, if (isSolved) Emerald400 else Rose300.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isSolved) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (isSolved) Emerald400 else Rose300
                )
                Column {
                    Text(
                        text = tr(
                            "LTV / CAC = ${"%.1f".format(ratio)}x " + if (ltvOnCm) "(Реальність: збиток!)" else "(Ілюзія 4.0x ❌)",
                            "LTV / CAC = ${"%.1f".format(ratio)}x " + if (ltvOnCm) "(Reality: unprofitable!)" else "(Illusion 4.0x ❌)"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSolved) {
                            tr("Усі 3 вузли моделі очищено!", "All 3 model bottlenecks fixed!")
                        } else {
                            tr("Перемкни всі 3 перемикачі нижче на безпечний режим.", "Switch all 3 toggles below to safe mode.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        TogglePill(
            label = if (ltvOnCm) tr("1. LTV = Маржинальний дохід (0.8x) ✅", "1. LTV = Contribution Margin (0.8x) ✅")
            else tr("1. LTV = Валова виручка (фейк 4.0x) ❌", "1. LTV = Gross Revenue (fake 4.0x) ❌"),
            active = ltvOnCm,
            testTag = "w2_m3_toggle_ltv",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                audio?.playSfx(AppSoundEffect.UI_TAP)
                ltvOnCm = !ltvOnCm
            }
        )
        TogglePill(
            label = if (daxKeepFilters) tr("2. DAX: KEEPFILTERS(Tier=\"VIP\") ✅", "2. DAX: KEEPFILTERS(Tier=\"VIP\") ✅")
            else tr("2. DAX: CALCULATE(..., Tier=\"VIP\") перезапис ❌", "2. DAX: CALCULATE(..., Tier=\"VIP\") overwrite ❌"),
            active = daxKeepFilters,
            testTag = "w2_m3_toggle_dax",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                audio?.playSfx(AppSoundEffect.UI_TAP)
                daxKeepFilters = !daxKeepFilters
            }
        )
        TogglePill(
            label = if (pqUnpivotOther) tr("3. PQ: Table.UnpivotOtherColumns ✅", "3. PQ: Table.UnpivotOtherColumns ✅")
            else tr("3. PQ: Жорсткі колонки Січ..Груд ❌", "3. PQ: Hardcoded Jan..Dec columns ❌"),
            active = pqUnpivotOther,
            testTag = "w2_m3_toggle_pq",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                audio?.playSfx(AppSoundEffect.UI_TAP)
                pqUnpivotOther = !pqUnpivotOther
            }
        )

        MissionSubmitStrip(
            isSolved = isSolved,
            alreadySolved = alreadySolved,
            xpReward = 55,
            hintText = tr("Увімкни всі 3 безпечні режими аудиту Хвилі 2.", "Enable all 3 safe Wave 2 audit modes."),
            buttonTag = "w2_m3_claim_btn",
            onClaim = onSolved
        )
    }
}

@Composable
private fun TogglePill(
    label: String,
    active: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) EmeraldContainer else Slate850,
        border = BorderStroke(1.dp, if (active) Emerald400 else Slate500),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) Emerald400 else TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun MissionSubmitStrip(
    isSolved: Boolean,
    alreadySolved: Boolean,
    xpReward: Int,
    hintText: String,
    buttonTag: String,
    onClaim: () -> Unit
) {
    if (alreadySolved) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldContainer,
            border = BorderStroke(1.dp, Emerald400),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald400)
                Text(
                    text = tr("Місію Хвилі 2 пройдено (+$xpReward XP)!", "Wave 2 Mission Cleared (+$xpReward XP)!"),
                    style = MaterialTheme.typography.labelLarge,
                    color = Emerald400,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else if (isSolved) {
        Button(
            onClick = onClaim,
            colors = ButtonDefaults.buttonColors(containerColor = Emerald400, contentColor = OnSky),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag(buttonTag)
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr("Зарахувати місію (+$xpReward XP)", "Claim Mission (+$xpReward XP)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AmberContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, Amber400.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = Amber400,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}
