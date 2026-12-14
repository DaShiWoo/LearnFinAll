package com.example.ui.labs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

const val LAB_ID_DETECTIVE_BLITZ = "date_detective_1c"
const val MISSION_ID_BLITZ_60S = "lab5_blitz_60s"
const val BLITZ_PASS_CORRECT_THRESHOLD = 8
const val BLITZ_DURATION_SECONDS = 60

data class DetectiveMissionSpec(
    val id: String,
    val number: Int,
    val pillLabel: String,
    val title: String,
    val xpReward: Int,
    val victoryExplanation: String
)

val DETECTIVE_BLITZ_MISSIONS: List<DetectiveMissionSpec> = listOf(
    DetectiveMissionSpec(
        id = "lab_detective_m1",
        number = 1,
        pillLabel = "1 · Справа 1С",
        title = "Справа №1: Куди зникли 1,7 млн у 1С?",
        xpReward = 45,
        victoryExplanation = "У сирій базі 1С дати зміщені на +2000 років (_YearOffset), а реальні продажі — це лише _Marked = 0x00 і _Posted = 0x01, тому правильний SELECT дає точні 12 500 000 грн без жодних правок бази."
    ),
    DetectiveMissionSpec(
        id = "lab_detective_m2",
        number = 2,
        pillLabel = "2 · Перепроведення",
        title = "Справа №2: Привид закриття місяця",
        xpReward = 45,
        victoryExplanation = "Lookback Window 45 днів ловить ретроспективні перепроведення в 1С, транзакція DELETE + INSERT / MERGE захищає від дублів, а звірка з датою заборони змін гарантує 0 грн розбіжності."
    ),
    DetectiveMissionSpec(
        id = MISSION_ID_BLITZ_60S,
        number = 3,
        pillLabel = "3 · 60-сек Бліц",
        title = "60-сек Свайп-Бліц: Радар пасток ШІ",
        xpReward = 60,
        victoryExplanation = "Ти натренував миттєвий рефлекс аудитора: за секунди бачиш пастки ПДВ, NULL, Query Folding, DAX та 1С до того, як вони потраплять у звіт керівництву."
    )
)

// ============================================================================
// Mission 1: 1C/BAS SQL Forensic Detective Engine (Pure & Unit-Testable)
// ============================================================================

data class OneCDocRow(
    val docNumber: String,
    val rawDate: String,
    val markedHex: String,
    val postedHex: String,
    val amountUah: Int,
    val note: String,
    val isMarkedDeleted: Boolean,
    val isUnpostedDraft: Boolean
)

val ONE_C_DOCUMENT142_ROWS: List<OneCDocRow> = listOf(
    OneCDocRow(
        docNumber = "Док #801",
        rawDate = "4026-10-05",
        markedHex = "0x00",
        postedHex = "0x01",
        amountUah = 7_500_000,
        note = "Реальний продаж",
        isMarkedDeleted = false,
        isUnpostedDraft = false
    ),
    OneCDocRow(
        docNumber = "Док #802",
        rawDate = "4026-10-14",
        markedHex = "0x00",
        postedHex = "0x01",
        amountUah = 5_000_000,
        note = "Реальний продаж",
        isMarkedDeleted = false,
        isUnpostedDraft = false
    ),
    OneCDocRow(
        docNumber = "Док #803",
        rawDate = "4026-10-19",
        markedHex = "0x01",
        postedHex = "0x01",
        amountUah = 1_100_000,
        note = "Помічений на видалення!",
        isMarkedDeleted = true,
        isUnpostedDraft = false
    ),
    OneCDocRow(
        docNumber = "Док #804",
        rawDate = "4026-10-24",
        markedHex = "0x00",
        postedHex = "0x00",
        amountUah = 600_000,
        note = "Чернетка без проведення!",
        isMarkedDeleted = false,
        isUnpostedDraft = true
    )
)

const val ONE_C_REFERENCE_REVENUE_UAH = 12_500_000
const val ONE_C_UPDATE_TRAP_WARNING =
    "СТОП! Ніколи не запускай UPDATE напряму в базі 1С — ти зламаєш платформу!"

data class OneCForensicEvaluation(
    val sqlRevenueUah: Int,
    val deltaFromReferenceUah: Int,
    val includedDocNumbers: Set<String>,
    val struckOutDocNumbers: Set<String>,
    val statusBadge: String,
    val isSolved: Boolean
)

fun evaluateOneCForensic(
    useYearOffset: Boolean,
    filterMarked: Boolean,
    filterPosted: Boolean
): OneCForensicEvaluation {
    val struckOut = mutableSetOf<String>()
    val included = mutableSetOf<String>()

    ONE_C_DOCUMENT142_ROWS.forEach { row ->
        val filteredByMarked = filterMarked && row.isMarkedDeleted
        val filteredByPosted = filterPosted && row.isUnpostedDraft
        if (filteredByMarked || filteredByPosted) {
            struckOut += row.docNumber
        }
        if (useYearOffset && !filteredByMarked && !filteredByPosted) {
            included += row.docNumber
        }
    }

    val sum = ONE_C_DOCUMENT142_ROWS
        .filter { it.docNumber in included }
        .sumOf { it.amountUah }

    val delta = sum - ONE_C_REFERENCE_REVENUE_UAH
    val solved = useYearOffset && filterMarked && filterPosted && sum == ONE_C_REFERENCE_REVENUE_UAH
    val badge = when {
        !useYearOffset -> "WHERE 2026 не бачить дати 4026! (0 рядків)"
        solved -> "Точний збіг із 1С: 12 500 000 грн!"
        else -> "Завищено на +${formatUah(delta)} грн (зайві документи в сумі)"
    }

    return OneCForensicEvaluation(
        sqlRevenueUah = sum,
        deltaFromReferenceUah = delta,
        includedDocNumbers = included,
        struckOutDocNumbers = struckOut,
        statusBadge = badge,
        isSolved = solved
    )
}

// ============================================================================
// Mission 2: Backdated Reposting & Medallion Pipeline Engine (Pure & Testable)
// ============================================================================

enum class PipelineLoadWindow(val label: String, val isSafe: Boolean) {
    INCREMENTAL_ONLY("Лише doc_date > MAX", false),
    LOOKBACK_45_DAYS("Lookback Window 45 днів", true)
}

enum class PipelineWriteMode(val label: String, val isSafe: Boolean) {
    PLAIN_INSERT("Звичайний INSERT", false),
    IDEMPOTENT_MERGE("Транзакція DELETE + INSERT / MERGE", true)
}

enum class PipelineLockControl(val label: String, val isSafe: Boolean) {
    IGNORE_LOCK_DATE("Ігнорувати дату заборони", false),
    VERIFY_LOCK_DATE("Звірка з датою заборони змін 1С", true)
}

enum class PipelineHealthLevel {
    DANGER_DUPLICATES,
    WARNING_STALE,
    WARNING_LOCK_MISSING,
    HEALTHY_EXACT
}

data class RepostingPipelineEvaluation(
    val powerBiOctoberUah: Int,
    val oneCOctoberUah: Int,
    val badgeText: String,
    val healthLevel: PipelineHealthLevel,
    val isSolved: Boolean
)

fun evaluateRepostingPipeline(
    loadWindow: PipelineLoadWindow,
    writeMode: PipelineWriteMode,
    lockControl: PipelineLockControl
): RepostingPipelineEvaluation {
    val oneCExact = 9_650_000
    val staleOct = 10_000_000
    val duplicatedOct = staleOct + oneCExact // 19 650 000

    return when {
        !loadWindow.isSafe -> RepostingPipelineEvaluation(
            powerBiOctoberUah = staleOct,
            oneCOctoberUah = oneCExact,
            badgeText = "Пропущено правку 29 жовтня (-350 тис.)!",
            healthLevel = PipelineHealthLevel.WARNING_STALE,
            isSolved = false
        )

        loadWindow.isSafe && !writeMode.isSafe -> RepostingPipelineEvaluation(
            powerBiOctoberUah = duplicatedOct,
            oneCOctoberUah = oneCExact,
            badgeText = "×2 ДУБЛІКАТИ! Повторний INSERT подвоїв жовтень!",
            healthLevel = PipelineHealthLevel.DANGER_DUPLICATES,
            isSolved = false
        )

        loadWindow.isSafe && writeMode.isSafe && !lockControl.isSafe -> RepostingPipelineEvaluation(
            powerBiOctoberUah = oneCExact,
            oneCOctoberUah = oneCExact,
            badgeText = "Сума 9 650 000 грн, але увімкни звірку з датою заборони змін 1С!",
            healthLevel = PipelineHealthLevel.WARNING_LOCK_MISSING,
            isSolved = false
        )

        else -> RepostingPipelineEvaluation(
            powerBiOctoberUah = oneCExact,
            oneCOctoberUah = oneCExact,
            badgeText = "0 грн розбіжності з 1С!",
            healthLevel = PipelineHealthLevel.HEALTHY_EXACT,
            isSolved = true
        )
    }
}

// ============================================================================
// Mission 3: 60-Second Swipe Blitz Engine (Pure & Unit-Testable)
// ============================================================================

data class BlitzCard(
    val id: Int,
    val claim: String,
    val isTrap: Boolean,
    val explanation: String
)

val BLITZ_CARD_POOL: List<BlitzCard> = listOf(
    BlitzCard(
        id = 1,
        claim = "gross_uah * 0.80 щоб прибрати ПДВ 20%",
        isTrap = true,
        explanation = "ПДВ 20% всередині = 1/6, чиста база = сума / 1.2!"
    ),
    BlitzCard(
        id = 2,
        claim = "DIVIDE([Факт], [План], BLANK()) у DAX",
        isTrap = false,
        explanation = "Безпечно захищає візуали від Infinity."
    ),
    BlitzCard(
        id = 3,
        claim = "WHERE status <> 'CANCELLED' без ISNULL",
        isTrap = true,
        explanation = "Тихо викидає всі рядки, де status IS NULL!"
    ),
    BlitzCard(
        id = 4,
        claim = "Передоплата $50 000 дає курсову різницю на кінець кварталу",
        isTrap = true,
        explanation = "Аванс — немонетарна стаття (НП(С)БО 21), КР = 0!"
    ),
    BlitzCard(
        id = 5,
        claim = "SUMX(VALUES(Dim_Manager[ID]), [Бонус]) для Total у матриці",
        isTrap = false,
        explanation = "Чесно підсумовує міру по кожному менеджеру."
    ),
    BlitzCard(
        id = 6,
        claim = "=AVERAGE(D2:D50) по колонці «Маржа %» в Excel",
        isTrap = true,
        explanation = "Середнє від відсотків бреше — потрібна зважена!"
    ),
    BlitzCard(
        id = 7,
        claim = "WHERE _Date_Time >= '4026-01-01' у 1С із _YearOffset = 2000",
        isTrap = false,
        explanation = "Зберігає індекс і враховує зміщення +2000 років."
    ),
    BlitzCard(
        id = 8,
        claim = "UNION ALL продажів ТОВ і ФОП без елімінації",
        isTrap = true,
        explanation = "Подвоює виручку внутрішніми відвантаженнями!"
    ),
    BlitzCard(
        id = 9,
        claim = "CCC = DIO + DSO + DPO",
        isTrap = true,
        explanation = "Кредиторку DPO треба віднімати: DIO + DSO − DPO!"
    ),
    BlitzCard(
        id = 10,
        claim = "Text.PadStart(Text.From(_), 8, \"0\") для ЄДРПОУ в Power Query",
        isTrap = false,
        explanation = "Зберігає провідні нулі (00131564) для Merge."
    ),
    BlitzCard(
        id = 11,
        claim = "У ТОВ-єдинника від'ємна КР зменшує податок",
        isTrap = true,
        explanation = "Податкова враховує лише додатні КР, від'ємні — ні!"
    ),
    BlitzCard(
        id = 12,
        claim = "Merge з локальним Excel ДО фільтра дат у Power Query",
        isTrap = true,
        explanation = "Ламає Query Folding і тягне мільйони рядків!"
    ),
    BlitzCard(
        id = 13,
        claim = "CTE з GROUP BY по оплатах до LEFT JOIN із замовленнями",
        isTrap = false,
        explanation = "Знешкоджує fan-out і подвоєння сум."
    ),
    BlitzCard(
        id = 14,
        claim = "При маржі 40% знижка 20% вимагає +100% обсягу (×2)",
        isTrap = false,
        explanation = "20% / (40% − 20%) = +100% до обсягу продажів."
    ),
    // Wave 2 Rapid-Fire Audit Cards (15..24)
    BlitzCard(
        id = 15,
        claim = "Table.UnpivotOtherColumns фіксує ключі і сам підхоплює нові місяці",
        isTrap = false,
        explanation = "При появі «Січ 2027» оновлення не впаде — колонка автоматично піде у рядки."
    ),
    BlitzCard(
        id = 16,
        claim = "Auto Date/Time у Power BI економить RAM на 5 колонках дат",
        isTrap = true,
        explanation = "Auto Date/Time створює 5 прихованих таблиць календарів і роздуває RAM — потрібен єдиний Dim_Date!"
    ),
    BlitzCard(
        id = 17,
        claim = "CALCULATE([Продажі], Dim_Product[Tier] = \"VIP\") зберігає фільтр слайсера",
        isTrap = true,
        explanation = "Без KEEPFILTERS простий предикат у CALCULATE стирає і перезаписує поточний фільтр!"
    ),
    BlitzCard(
        id = 18,
        claim = "SUM(amt) OVER (ORDER BY doc_date) без ROWS стрибає на однакових датах",
        isTrap = false,
        explanation = "Дефолтний RANGE склеює однакові дати — завжди пиши ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW!"
    ),
    BlitzCard(
        id = 19,
        claim = "WHERE ROW_NUMBER() OVER (PARTITION BY id ORDER BY dt DESC) = 1",
        isTrap = true,
        explanation = "Віконні функції виконуються ПІСЛЯ WHERE — фільтрація rn = 1 працює лише через CTE!"
    ),
    BlitzCard(
        id = 20,
        claim = "Рахувати LTV = Середній чек × Покупки без множення на маржу %",
        isTrap = true,
        explanation = "LTV від валової виручки завищує окупність реклами в 3–5 разів — рахуй від маржинального доходу!"
    ),
    BlitzCard(
        id = 21,
        claim = "Нерозподілені постійні ЗВВ (91 рах.) при простої йдуть на 901 (НП(С)БО 16)",
        isTrap = false,
        explanation = "Простій цеху не можна ховати у залишках складу (26) — він списується прямо в собівартість реалізації (901)."
    ),
    BlitzCard(
        id = 22,
        claim = "Згортати дебіторку (361) і аванси (681) різних клієнтів у сальдо Балансу",
        isTrap = true,
        explanation = "Згортання активних і пасивних залишків різних контрагентів заборонене і спотворює ліквідність!"
    ),
    BlitzCard(
        id = 23,
        claim = "Відсоток маржі у Power BI краще зберігати як Calculated Column, а не Measure",
        isTrap = true,
        explanation = "Calculated Column роздуває RAM і дає хибну суму відсотків — відсотки та коефіцієнти завжди мають бути Measure!"
    ),
    BlitzCard(
        id = 24,
        claim = "MissingField.UseNull у Table.SelectColumns рятує Power Query від Schema Drift",
        isTrap = false,
        explanation = "Якщо у новому Excel-файлі зникла необов'язкова колонка, запит підставить null замість збою."
    )
)

enum class BlitzPhase {
    PRE_START,
    PLAYING,
    SUMMARY
}

data class BlitzFeedback(
    val wasCorrect: Boolean,
    val explanation: String
)

data class BlitzSessionState(
    val deck: List<BlitzCard> = BLITZ_CARD_POOL,
    val currentIndex: Int = 0,
    val score: Int = 0,
    val currentStreak: Int = 0,
    val maxComboMultiplier: Int = 1,
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
    val missedCards: List<BlitzCard> = emptyList(),
    val lastFeedback: BlitzFeedback? = null
) {
    val comboMultiplier: Int
        get() = computeBlitzComboMultiplier(currentStreak)

    val accuracyPct: Int
        get() = if (answeredCount == 0) 0 else ((correctCount * 100.0) / answeredCount).roundToInt()

    val isDeckFinished: Boolean
        get() = currentIndex >= deck.size

    val passedXpThreshold: Boolean
        get() = correctCount >= BLITZ_PASS_CORRECT_THRESHOLD
}

fun computeBlitzComboMultiplier(consecutiveCorrect: Int): Int = when {
    consecutiveCorrect >= 4 -> 3
    consecutiveCorrect >= 2 -> 2
    else -> 1
}

fun applyBlitzAnswer(
    state: BlitzSessionState,
    userSaidTrap: Boolean
): BlitzSessionState {
    val card = state.deck.getOrNull(state.currentIndex) ?: return state
    val isCorrect = (userSaidTrap == card.isTrap)
    val nextStreak = if (isCorrect) state.currentStreak + 1 else 0
    val awardedMultiplier = if (isCorrect) computeBlitzComboMultiplier(nextStreak) else 1
    val pointsGained = if (isCorrect) 100 * awardedMultiplier else 0

    return state.copy(
        currentIndex = state.currentIndex + 1,
        score = state.score + pointsGained,
        currentStreak = nextStreak,
        maxComboMultiplier = maxOf(state.maxComboMultiplier, awardedMultiplier),
        correctCount = state.correctCount + if (isCorrect) 1 else 0,
        answeredCount = state.answeredCount + 1,
        missedCards = if (isCorrect) state.missedCards else state.missedCards + card,
        lastFeedback = BlitzFeedback(
            wasCorrect = isCorrect,
            explanation = card.explanation
        )
    )
}

private fun formatUah(amount: Int): String {
    val neg = amount < 0
    val digits = abs(amount).toString()
    val grouped = buildString {
        digits.forEachIndexed { idx, ch ->
            if (idx > 0 && (digits.length - idx) % 3 == 0) append(' ')
            append(ch)
        }
    }
    return if (neg) "−$grouped" else grouped
}

// ============================================================================
// Main Screen: DetectiveBlitzLabScreen
// ============================================================================

@Composable
fun DetectiveBlitzLabScreen(
    completedLabMissions: Set<String>,
    blitzHighScore: Int,
    onSaveBlitzHighScore: (Int) -> Boolean,
    onMissionSolved: (missionId: String, xp: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedMissionIndex by remember { mutableIntStateOf(0) }
    val activeMission = DETECTIVE_BLITZ_MISSIONS[selectedMissionIndex]

    // Mission 1 state
    var useYearOffset by remember { mutableStateOf(false) }
    var filterMarked by remember { mutableStateOf(false) }
    var filterPosted by remember { mutableStateOf(false) }
    var showUpdateTrapWarning by remember { mutableStateOf(false) }
    val m1Eval = remember(useYearOffset, filterMarked, filterPosted) {
        evaluateOneCForensic(useYearOffset, filterMarked, filterPosted)
    }

    // Mission 2 state
    var loadWindow by remember { mutableStateOf(PipelineLoadWindow.INCREMENTAL_ONLY) }
    var writeMode by remember { mutableStateOf(PipelineWriteMode.PLAIN_INSERT) }
    var lockControl by remember { mutableStateOf(PipelineLockControl.IGNORE_LOCK_DATE) }
    val m2Eval = remember(loadWindow, writeMode, lockControl) {
        evaluateRepostingPipeline(loadWindow, writeMode, lockControl)
    }

    // Mission 3 (60s Blitz) state
    var blitzPhase by remember { mutableStateOf(BlitzPhase.PRE_START) }
    var blitzRoundNonce by remember { mutableIntStateOf(0) }
    var blitzSecondsLeft by remember { mutableIntStateOf(BLITZ_DURATION_SECONDS) }
    var blitzState by remember { mutableStateOf(BlitzSessionState()) }
    var blitzIsNewRecord by remember { mutableStateOf(false) }
    var blitzSummaryHandledNonce by remember { mutableIntStateOf(-1) }

    var locallySolvedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Mission 1 & 2 auto-award XP once solved
    LaunchedEffect(m1Eval.isSolved) {
        if (m1Eval.isSolved) {
            val m1 = DETECTIVE_BLITZ_MISSIONS[0]
            locallySolvedIds = locallySolvedIds + m1.id
            onMissionSolved(m1.id, m1.xpReward)
        }
    }

    LaunchedEffect(m2Eval.isSolved) {
        if (m2Eval.isSolved) {
            val m2 = DETECTIVE_BLITZ_MISSIONS[1]
            locallySolvedIds = locallySolvedIds + m2.id
            onMissionSolved(m2.id, m2.xpReward)
        }
    }

    // Blitz 60s countdown timer (pauses/cancels when leaving PLAYING phase or switching mission tab)
    LaunchedEffect(blitzPhase, blitzRoundNonce, selectedMissionIndex) {
        if (blitzPhase == BlitzPhase.PLAYING && selectedMissionIndex == 2) {
            while (blitzSecondsLeft > 0) {
                delay(1_000L)
                blitzSecondsLeft -= 1
            }
            if (blitzPhase == BlitzPhase.PLAYING) {
                blitzPhase = BlitzPhase.SUMMARY
            }
        }
    }

    // Finalize Blitz summary: persist high score and award +60 XP if >= 8 correct
    LaunchedEffect(blitzPhase, blitzRoundNonce) {
        if (blitzPhase == BlitzPhase.SUMMARY && blitzSummaryHandledNonce != blitzRoundNonce) {
            blitzSummaryHandledNonce = blitzRoundNonce
            blitzIsNewRecord = onSaveBlitzHighScore(blitzState.score)
            if (blitzState.passedXpThreshold) {
                locallySolvedIds = locallySolvedIds + MISSION_ID_BLITZ_60S
                onMissionSolved(MISSION_ID_BLITZ_60S, 60)
            }
        }
    }

    fun startNewBlitzRound() {
        blitzState = BlitzSessionState(deck = BLITZ_CARD_POOL.shuffled())
        blitzSecondsLeft = BLITZ_DURATION_SECONDS
        blitzIsNewRecord = false
        blitzRoundNonce += 1
        blitzPhase = BlitzPhase.PLAYING
    }

    fun submitBlitzAnswer(userSaidTrap: Boolean) {
        if (blitzPhase != BlitzPhase.PLAYING) return
        val next = applyBlitzAnswer(blitzState, userSaidTrap)
        blitzState = next
        if (next.isDeckFinished) {
            blitzPhase = BlitzPhase.SUMMARY
        }
    }

    val solvedIds = completedLabMissions + locallySolvedIds
    val lab5SolvedCount = DETECTIVE_BLITZ_MISSIONS.count { it.id in solvedIds }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Back Button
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
                    .testTag("detective_lab_back_button")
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
                    text = "ЛАБ #5 · 1С / BAS & АУДИТ ШІ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky400,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Дата-Детектив 1С & Бліц",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (lab5SolvedCount == 3) EmeraldContainer else Slate800,
                border = BorderStroke(1.dp, if (lab5SolvedCount == 3) Emerald500 else Slate700)
            ) {
                Text(
                    text = "$lab5SolvedCount/3 місій",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (lab5SolvedCount == 3) Emerald400 else Sky300,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Top Mission Selector Pills: 1 · Справа 1С, 2 · Перепроведення, 3 · 60-сек Бліц
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DETECTIVE_BLITZ_MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIndex
                val isDone = mission.id in solvedIds
                val pillBg by animateColorAsState(
                    targetValue = when {
                        isSelected -> SkyContainer
                        isDone -> EmeraldContainer.copy(alpha = 0.65f)
                        else -> Slate800
                    },
                    label = "det_pill_bg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = when {
                        isSelected -> Sky400
                        isDone -> Emerald500.copy(alpha = 0.65f)
                        else -> Slate700
                    },
                    label = "det_pill_border"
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
                        .testTag("detective_mission_pill_${mission.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Пройдено",
                                tint = Emerald400,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = mission.pillLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isSelected -> Sky300
                                isDone -> Emerald400
                                else -> TextSecondary
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Mission Header Banner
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
                        text = "МІСІЯ ${activeMission.number} З ${DETECTIVE_BLITZ_MISSIONS.size}",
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
            label = "detective_mission_content"
        ) { idx ->
            when (idx) {
                0 -> MissionOneForensicPanel(
                    useYearOffset = useYearOffset,
                    filterMarked = filterMarked,
                    filterPosted = filterPosted,
                    showUpdateTrapWarning = showUpdateTrapWarning,
                    evaluation = m1Eval,
                    onToggleYearOffset = {
                        useYearOffset = !useYearOffset
                        showUpdateTrapWarning = false
                    },
                    onToggleMarked = {
                        filterMarked = !filterMarked
                        showUpdateTrapWarning = false
                    },
                    onTogglePosted = {
                        filterPosted = !filterPosted
                        showUpdateTrapWarning = false
                    },
                    onTriggerUpdateTrap = { showUpdateTrapWarning = true }
                )

                1 -> MissionTwoRepostingPanel(
                    loadWindow = loadWindow,
                    writeMode = writeMode,
                    lockControl = lockControl,
                    evaluation = m2Eval,
                    onSelectLoadWindow = { loadWindow = it },
                    onSelectWriteMode = { writeMode = it },
                    onSelectLockControl = { lockControl = it }
                )

                else -> MissionThreeBlitzPanel(
                    phase = blitzPhase,
                    secondsLeft = blitzSecondsLeft,
                    sessionState = blitzState,
                    savedHighScore = blitzHighScore,
                    isNewRecord = blitzIsNewRecord,
                    onStart = { startNewBlitzRound() },
                    onAnswer = { isTrap -> submitBlitzAnswer(isTrap) }
                )
            }
        }

        // Victory Banners for Mission 1 & Mission 2
        val showStaticMissionVictory = (selectedMissionIndex == 0 && m1Eval.isSolved) ||
            (selectedMissionIndex == 1 && m2Eval.isSolved)

        AnimatedVisibility(visible = showStaticMissionVictory) {
            DetectiveVictoryBanner(
                mission = activeMission,
                hasNextMission = selectedMissionIndex < DETECTIVE_BLITZ_MISSIONS.lastIndex,
                onNextMission = { selectedMissionIndex += 1 }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ============================================================================
// Mission 1 UI: 1C/BAS SQL Forensic Detective
// ============================================================================

@Composable
private fun MissionOneForensicPanel(
    useYearOffset: Boolean,
    filterMarked: Boolean,
    filterPosted: Boolean,
    showUpdateTrapWarning: Boolean,
    evaluation: OneCForensicEvaluation,
    onToggleYearOffset: () -> Unit,
    onToggleMarked: () -> Unit,
    onTogglePosted: () -> Unit,
    onTriggerUpdateTrap: () -> Unit
) {
    val sqlAccent by animateColorAsState(
        targetValue = when {
            evaluation.isSolved -> Emerald400
            !useYearOffset -> Rose400
            else -> Amber400
        },
        label = "m1_sql_accent"
    )
    val sqlContainer by animateColorAsState(
        targetValue = when {
            evaluation.isSolved -> EmeraldContainer
            !useYearOffset -> RoseContainer
            else -> AmberContainer
        },
        label = "m1_sql_container"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Case Briefing
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "У звіті 1С за жовтень 2026 продажі = 12 500 000 грн. Запит Claude до таблиці _Document142 у MS SQL повернув 0 грн (а після ручного фіксу року — завищені 14 200 000 грн). Застосуй інструменти слідчого!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Live KPI Telemetry Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.5.dp, sqlAccent.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detective_m1_kpi_bar")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "ЕТАЛОН 1С",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "12 500 000 грн",
                                style = MaterialTheme.typography.titleMedium,
                                color = Sky300,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = sqlContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, sqlAccent.copy(alpha = 0.75f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "ТВІЙ SQL",
                                style = MaterialTheme.typography.labelSmall,
                                color = sqlAccent,
                                fontWeight = FontWeight.Bold
                            )
                            AnimatedContent(
                                targetState = evaluation.sqlRevenueUah,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "m1_sql_sum_anim"
                            ) { sum ->
                                Text(
                                    text = "${formatUah(sum)} грн",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = sqlAccent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = sqlContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = evaluation.statusBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = sqlAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Live Evidence Table (_Document142)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detective_m1_evidence_table")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate850)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ДОКАЗИ: dbo._Document142 (MS SQL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (useYearOffset) "4026 → 2026 ON" else "Рік не збігається",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (useYearOffset) Emerald400 else Rose400,
                        fontWeight = FontWeight.Bold
                    )
                }

                ONE_C_DOCUMENT142_ROWS.forEach { row ->
                    val isStruck = row.docNumber in evaluation.struckOutDocNumbers
                    val isIncluded = row.docNumber in evaluation.includedDocNumbers
                    val isBadRow = row.isMarkedDeleted || row.isUnpostedDraft
                    val rowAlpha by animateFloatAsState(
                        targetValue = when {
                            isStruck -> 0.38f
                            !useYearOffset -> 0.55f
                            else -> 1f
                        },
                        label = "doc_row_alpha"
                    )
                    val rowBg by animateColorAsState(
                        targetValue = when {
                            isStruck -> Slate900.copy(alpha = 0.7f)
                            isIncluded && isBadRow -> AmberContainer.copy(alpha = 0.35f)
                            isIncluded -> EmeraldContainer.copy(alpha = 0.25f)
                            else -> Color.Transparent
                        },
                        label = "doc_row_bg"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .alpha(rowAlpha)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${row.docNumber} · ${row.rawDate}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (useYearOffset) TextPrimary else Rose400,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${formatUah(row.amountUah)} грн",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = when {
                                    isStruck -> TextMuted
                                    isIncluded && isBadRow -> Amber400
                                    isIncluded -> Emerald400
                                    else -> TextSecondary
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "_Marked=${row.markedHex} · _Posted=${row.postedHex}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = if (isBadRow && !isStruck) Amber400 else TextMuted
                            )
                            Text(
                                text = row.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isStruck -> Emerald400
                                    isBadRow -> Rose400
                                    else -> TextSecondary
                                }
                            )
                        }
                    }
                }
            }
        }

        // Instant Trap Warning Banner
        AnimatedVisibility(visible = showUpdateTrapWarning) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoseContainer,
                border = BorderStroke(1.5.dp, Rose400),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detective_m1_update_trap_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dangerous,
                        contentDescription = "Небезпечна операція",
                        tint = Rose400,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ONE_C_UPDATE_TRAP_WARNING,
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose400,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4 Tappable Detective Tools
        Text(
            text = "ІНСТРУМЕНТИ СЛІДЧОГО (увімкни потрібні фільтри):",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontWeight = FontWeight.Bold
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DetectiveToolToggleCard(
                title = "Перевірити _YearOffset (+2000 у WHERE)",
                subtitle = "Розблоковує рядки 4026-10-... без втрати індексу SQL",
                active = useYearOffset,
                testTag = "detective_tool_year_offset",
                onClick = onToggleYearOffset
            )
            DetectiveToolToggleCard(
                title = "Фільтр видалених (_Marked = 0x00)",
                subtitle = "Прибирає помічені на видалення документи (Док #803: −1 100 000 грн)",
                active = filterMarked,
                testTag = "detective_tool_marked",
                onClick = onToggleMarked
            )
            DetectiveToolToggleCard(
                title = "Фільтр чернеток (_Posted = 0x01)",
                subtitle = "Відсікає непроведені чернетки (Док #804: −600 000 грн)",
                active = filterPosted,
                testTag = "detective_tool_posted",
                onClick = onTogglePosted
            )

            // Trap Tool Button (never toggles on)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoseContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, Rose400.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTriggerUpdateTrap)
                    .testTag("detective_tool_update_trap")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = Rose400,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UPDATE _Date_Time -2000 прямо в 1С",
                            style = MaterialTheme.typography.labelLarge,
                            color = Rose400,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Переписати дати безпосередньо у таблиці _Document142",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectiveToolToggleCard(
    title: String,
    subtitle: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) EmeraldContainer.copy(alpha = 0.55f) else Slate800,
        label = "tool_bg"
    )
    val border by animateColorAsState(
        targetValue = if (active) Emerald500 else Slate700,
        label = "tool_border"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.Search,
                contentDescription = null,
                tint = if (active) Emerald400 else Sky400,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) Emerald400 else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (active) Emerald500 else Slate850
            ) {
                Text(
                    text = if (active) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) OnEmerald else TextMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ============================================================================
// Mission 2 UI: Backdated Reposting & Medallion Pipeline
// ============================================================================

@Composable
private fun MissionTwoRepostingPanel(
    loadWindow: PipelineLoadWindow,
    writeMode: PipelineWriteMode,
    lockControl: PipelineLockControl,
    evaluation: RepostingPipelineEvaluation,
    onSelectLoadWindow: (PipelineLoadWindow) -> Unit,
    onSelectWriteMode: (PipelineWriteMode) -> Unit,
    onSelectLockControl: (PipelineLockControl) -> Unit
) {
    val accentColor by animateColorAsState(
        targetValue = when (evaluation.healthLevel) {
            PipelineHealthLevel.DANGER_DUPLICATES -> Rose400
            PipelineHealthLevel.WARNING_STALE, PipelineHealthLevel.WARNING_LOCK_MISSING -> Amber400
            PipelineHealthLevel.HEALTHY_EXACT -> Emerald400
        },
        label = "m2_accent"
    )
    val containerColor by animateColorAsState(
        targetValue = when (evaluation.healthLevel) {
            PipelineHealthLevel.DANGER_DUPLICATES -> RoseContainer
            PipelineHealthLevel.WARNING_STALE, PipelineHealthLevel.WARNING_LOCK_MISSING -> AmberContainer
            PipelineHealthLevel.HEALTHY_EXACT -> EmeraldContainer
        },
        label = "m2_container"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Case Briefing
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate850,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "12 листопада головбух провів групове перепроведення жовтня в 1С (додав повернення −350 000 грн датою 29 жовтня) і поставив дату заборони змін. У 1С жовтень = 9 650 000 грн, а в Power BI досі 10 000 000 грн.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Visual Medallion Pipeline Strip (1C Bronze -> Silver ETL -> Power BI Gold)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Slate800,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detective_m2_pipeline_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MedallionStageBox(
                        title = "1С Bronze",
                        value = "9 650 000",
                        accent = Sky300,
                        container = SkyContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    MedallionStageBox(
                        title = "Silver ETL",
                        value = if (writeMode.isSafe) "MERGE" else "INSERT",
                        accent = if (writeMode.isSafe && loadWindow.isSafe) Emerald400 else accentColor,
                        container = Slate850,
                        modifier = Modifier.weight(0.9f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    MedallionStageBox(
                        title = "Power BI Gold",
                        value = formatUah(evaluation.powerBiOctoberUah),
                        accent = accentColor,
                        container = containerColor.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1.1f)
                    )
                }

                // Live Power BI October Revenue Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Power BI · Виручка жовтня:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            AnimatedContent(
                                targetState = evaluation.powerBiOctoberUah,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "m2_pbi_rev_anim"
                            ) { rev ->
                                Text(
                                    text = "${formatUah(rev)} грн",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Text(
                            text = evaluation.badgeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3 Tappable Pipeline Toggle Cards
        PipelineOptionSection(
            stepTitle = "1. Вікно завантаження",
            leftLabel = PipelineLoadWindow.INCREMENTAL_ONLY.label,
            rightLabel = PipelineLoadWindow.LOOKBACK_45_DAYS.label,
            rightSelected = loadWindow == PipelineLoadWindow.LOOKBACK_45_DAYS,
            leftTestTag = "pipeline_load_incremental",
            rightTestTag = "pipeline_load_lookback",
            onSelectLeft = { onSelectLoadWindow(PipelineLoadWindow.INCREMENTAL_ONLY) },
            onSelectRight = { onSelectLoadWindow(PipelineLoadWindow.LOOKBACK_45_DAYS) }
        )

        PipelineOptionSection(
            stepTitle = "2. Запис у Silver",
            leftLabel = PipelineWriteMode.PLAIN_INSERT.label,
            rightLabel = PipelineWriteMode.IDEMPOTENT_MERGE.label,
            rightSelected = writeMode == PipelineWriteMode.IDEMPOTENT_MERGE,
            leftTestTag = "pipeline_write_insert",
            rightTestTag = "pipeline_write_merge",
            onSelectLeft = { onSelectWriteMode(PipelineWriteMode.PLAIN_INSERT) },
            onSelectRight = { onSelectWriteMode(PipelineWriteMode.IDEMPOTENT_MERGE) }
        )

        PipelineOptionSection(
            stepTitle = "3. Контроль закриття",
            leftLabel = PipelineLockControl.IGNORE_LOCK_DATE.label,
            rightLabel = PipelineLockControl.VERIFY_LOCK_DATE.label,
            rightSelected = lockControl == PipelineLockControl.VERIFY_LOCK_DATE,
            leftTestTag = "pipeline_lock_ignore",
            rightTestTag = "pipeline_lock_verify",
            onSelectLeft = { onSelectLockControl(PipelineLockControl.IGNORE_LOCK_DATE) },
            onSelectRight = { onSelectLockControl(PipelineLockControl.VERIFY_LOCK_DATE) }
        )
    }
}

@Composable
private fun MedallionStageBox(
    title: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PipelineOptionSection(
    stepTitle: String,
    leftLabel: String,
    rightLabel: String,
    rightSelected: Boolean,
    leftTestTag: String,
    rightTestTag: String,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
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
                text = stepTitle,
                style = MaterialTheme.typography.labelMedium,
                color = Sky300,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!rightSelected) AmberContainer.copy(alpha = 0.55f) else Slate850,
                    border = BorderStroke(
                        if (!rightSelected) 1.5.dp else 1.dp,
                        if (!rightSelected) Amber400 else Slate700
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSelectLeft)
                        .testTag(leftTestTag)
                ) {
                    Text(
                        text = leftLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!rightSelected) Amber400 else TextSecondary,
                        fontWeight = if (!rightSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (rightSelected) EmeraldContainer.copy(alpha = 0.65f) else Slate850,
                    border = BorderStroke(
                        if (rightSelected) 1.5.dp else 1.dp,
                        if (rightSelected) Emerald500 else Slate700
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSelectRight)
                        .testTag(rightTestTag)
                ) {
                    Text(
                        text = rightLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (rightSelected) Emerald400 else TextSecondary,
                        fontWeight = if (rightSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// Mission 3 UI: 60-Second Swipe Blitz Game
// ============================================================================

@Composable
private fun MissionThreeBlitzPanel(
    phase: BlitzPhase,
    secondsLeft: Int,
    sessionState: BlitzSessionState,
    savedHighScore: Int,
    isNewRecord: Boolean,
    onStart: () -> Unit,
    onAnswer: (userSaidTrap: Boolean) -> Unit
) {
    when (phase) {
        BlitzPhase.PRE_START -> BlitzPreStartCard(
            savedHighScore = savedHighScore,
            onStart = onStart
        )

        BlitzPhase.PLAYING -> BlitzActiveGamePanel(
            secondsLeft = secondsLeft,
            sessionState = sessionState,
            onAnswer = onAnswer
        )

        BlitzPhase.SUMMARY -> BlitzSummaryPanel(
            sessionState = sessionState,
            savedHighScore = savedHighScore,
            isNewRecord = isNewRecord,
            onPlayAgain = onStart
        )
    }
}

@Composable
private fun BlitzPreStartCard(
    savedHighScore: Int,
    onStart: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Slate800,
        border = BorderStroke(1.5.dp, Sky400.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("blitz_prestart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SkyContainer,
                border = BorderStroke(1.dp, Sky400.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = "Радар пасток ШІ",
                    tint = Sky400,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(34.dp)
                )
            }

            Text(
                text = "Радар пасток ШІ · 60 секунд",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Свайпай картку ВЛІВО (Пастка ШІ) або ВПРАВО (Чисто!), або тисни кнопки великим пальцем. 14 кейсів із ПДВ, SQL, DAX, Power Query та 1С. Набери від 8 правильних для +60 XP!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AmberContainer,
                border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("blitz_high_score_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = Amber400,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Рекорд: $savedHighScore очок",
                        style = MaterialTheme.typography.titleSmall,
                        color = Amber400,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sky400,
                    contentColor = OnSky
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("blitz_start_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Старт 60 сек!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun BlitzActiveGamePanel(
    secondsLeft: Int,
    sessionState: BlitzSessionState,
    onAnswer: (userSaidTrap: Boolean) -> Unit
) {
    val currentCard = sessionState.deck.getOrNull(sessionState.currentIndex) ?: return
    val timerFraction by animateFloatAsState(
        targetValue = (secondsLeft.toFloat() / BLITZ_DURATION_SECONDS.toFloat()).coerceIn(0f, 1f),
        label = "blitz_timer_bar"
    )
    val timerColor by animateColorAsState(
        targetValue = when {
            secondsLeft <= 10 -> Rose400
            secondsLeft <= 20 -> Amber400
            else -> Sky400
        },
        label = "blitz_timer_color"
    )
    val comboAccent = when (sessionState.comboMultiplier) {
        3 -> Emerald400
        2 -> Amber400
        else -> Sky300
    }
    val comboContainer = when (sessionState.comboMultiplier) {
        3 -> EmeraldContainer
        2 -> AmberContainer
        else -> SkyContainer
    }

    val scope = rememberCoroutineScope()
    val dragOffsetX = remember(currentCard.id) { Animatable(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Top HUD: Timer, Score, Combo, Card Counter
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("blitz_hud")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Таймер",
                            tint = timerColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${secondsLeft}с",
                            style = MaterialTheme.typography.titleMedium,
                            color = timerColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = "Рахунок: ${sessionState.score}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = comboContainer,
                        border = BorderStroke(1.dp, comboAccent.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Комбо",
                                tint = comboAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "×${sessionState.comboMultiplier}",
                                style = MaterialTheme.typography.labelMedium,
                                color = comboAccent,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text(
                        text = "Картка ${sessionState.currentIndex + 1}/${sessionState.deck.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Color-shifting Timer Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Slate900)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(timerFraction)
                            .clip(RoundedCornerShape(999.dp))
                            .background(timerColor)
                    )
                }
            }
        }

        // Draggable / Swipeable Blitz Card
        val offsetVal = dragOffsetX.value
        val dragRatio = (offsetVal / 160f).coerceIn(-1f, 1f)
        val swipeOverlayColor = when {
            offsetVal < -12f -> Rose400.copy(alpha = (abs(dragRatio) * 0.28f).coerceAtMost(0.32f))
            offsetVal > 12f -> Emerald400.copy(alpha = (abs(dragRatio) * 0.28f).coerceAtMost(0.32f))
            else -> Color.Transparent
        }
        val swipeBorderColor = when {
            offsetVal < -20f -> Rose400
            offsetVal > 20f -> Emerald400
            else -> Sky400.copy(alpha = 0.55f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Slate800,
                border = BorderStroke(2.dp, swipeBorderColor),
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                    .graphicsLayer {
                        rotationZ = (dragOffsetX.value / 24f).coerceIn(-14f, 14f)
                    }
                    .pointerInput(currentCard.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val currentOffset = dragOffsetX.value
                                when {
                                    currentOffset <= -110f -> onAnswer(true)
                                    currentOffset >= 110f -> onAnswer(false)
                                    else -> scope.launch {
                                        dragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { dragOffsetX.animateTo(0f) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    dragOffsetX.snapTo(dragOffsetX.value + dragAmount)
                                }
                            }
                        )
                    }
                    .testTag("blitz_swipe_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(swipeOverlayColor)
                        .padding(18.dp)
                ) {
                    // Subtle Swipe Direction Hint at Top
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "← ПАСТКА ШІ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (offsetVal < -20f) Rose400 else TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ЧИСТО! →",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (offsetVal > 20f) Emerald400 else TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Main Claim / Code Snippet
                    Text(
                        text = currentCard.claim,
                        style = MaterialTheme.typography.titleMedium.copy(
                            lineHeight = 25.sp
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 6.dp)
                    )

                    Text(
                        text = "Свайпни картку або натисни кнопку нижче",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Non-blocking Instant 1-Line Feedback Strip
        val feedback = sessionState.lastFeedback
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = when {
                feedback == null -> Slate850
                feedback.wasCorrect -> EmeraldContainer.copy(alpha = 0.65f)
                else -> RoseContainer.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                1.dp,
                when {
                    feedback == null -> Slate700
                    feedback.wasCorrect -> Emerald500
                    else -> Rose400
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("blitz_feedback_strip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        feedback == null -> Icons.Filled.VerifiedUser
                        feedback.wasCorrect -> Icons.Filled.CheckCircle
                        else -> Icons.Filled.Close
                    },
                    contentDescription = null,
                    tint = when {
                        feedback == null -> Sky300
                        feedback.wasCorrect -> Emerald400
                        else -> Rose400
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when {
                        feedback == null -> "Визнач: у цьому твердженні є пастка ШІ чи воно чисте?"
                        feedback.wasCorrect -> "Точно! ${feedback.explanation}"
                        else -> "Промах! ${feedback.explanation}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        feedback == null -> TextSecondary
                        feedback.wasCorrect -> Emerald400
                        else -> Rose400
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
            }
        }

        // Two Large Thumb-Friendly Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onAnswer(true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoseContainer,
                    contentColor = Rose400
                ),
                border = BorderStroke(1.5.dp, Rose400),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("blitz_btn_trap")
            ) {
                Text(
                    text = "← ПАСТКА ШІ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Button(
                onClick = { onAnswer(false) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldContainer,
                    contentColor = Emerald400
                ),
                border = BorderStroke(1.5.dp, Emerald500),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("blitz_btn_clean")
            ) {
                Text(
                    text = "ЧИСТО! →",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun BlitzSummaryPanel(
    sessionState: BlitzSessionState,
    savedHighScore: Int,
    isNewRecord: Boolean,
    onPlayAgain: () -> Unit
) {
    val passed = sessionState.passedXpThreshold
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("blitz_summary_panel")
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (passed) EmeraldContainer.copy(alpha = 0.7f) else Slate800,
            border = BorderStroke(1.5.dp, if (passed) Emerald500 else Amber400),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isNewRecord && sessionState.score > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, Amber400)
                    ) {
                        Text(
                            text = "🏆 Новий рекорд!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Amber400,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = if (passed) "Раунд пройдено! +60 XP" else "Раунд завершено",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (passed) Emerald400 else TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = "${sessionState.score} очок",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Sky300,
                    fontWeight = FontWeight.ExtraBold
                )

                // Stats Strip: Accuracy %, Max Combo, High Score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlitzStatPill(
                        label = "Точність",
                        value = "${sessionState.accuracyPct}% (${sessionState.correctCount}/${sessionState.answeredCount})",
                        modifier = Modifier.weight(1.2f)
                    )
                    BlitzStatPill(
                        label = "Макс. комбо",
                        value = "×${sessionState.maxComboMultiplier}",
                        modifier = Modifier.weight(0.9f)
                    )
                    BlitzStatPill(
                        label = "Рекорд",
                        value = "$savedHighScore",
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (!passed) {
                    Text(
                        text = "Для нагороди +60 XP потрібно щонайменше $BLITZ_PASS_CORRECT_THRESHOLD правильних відповідей — спробуй ще раз!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Amber400,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Missed Cards Learning Review
        if (sessionState.missedCards.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Rose400.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "РОЗБІР ПОМИЛОК (${sessionState.missedCards.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Rose400,
                        fontWeight = FontWeight.Bold
                    )
                    sessionState.missedCards.forEach { card ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Slate850,
                            border = BorderStroke(1.dp, Slate700),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (card.isTrap) "ПАСТКА ШІ" else "ЧИСТО",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (card.isTrap) Rose400 else Emerald400,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = card.claim,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = card.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Sky300
                                )
                            }
                        }
                    }
                }
            }
        }

        // Big Replay Button
        Button(
            onClick = onPlayAgain,
            colors = ButtonDefaults.buttonColors(
                containerColor = Sky400,
                contentColor = OnSky
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("blitz_play_again_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Зіграти ще раз",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun BlitzStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Slate850,
        border = BorderStroke(1.dp, Slate700),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

// ============================================================================
// Victory Banner for Missions 1 & 2
// ============================================================================

@Composable
private fun DetectiveVictoryBanner(
    mission: DetectiveMissionSpec,
    hasNextMission: Boolean,
    onNextMission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, Emerald500),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detective_victory_banner_${mission.number}")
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
                    text = "Справу розкрито! +${mission.xpReward} XP",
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

            if (hasNextMission) {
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
                        .testTag("detective_next_mission_button")
                ) {
                    Text(
                        text = "Наступна місія →",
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
}
