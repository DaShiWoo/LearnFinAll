package com.example.ui.tracks

import com.example.data.sandbox.SqlSandboxDatasets

enum class TrackExerciseType {
    QUERY_DISSECTOR,
    ADAPTIVE_PARSONS,
    SQL_SANDBOX_PRIMM,
    DAX_CONTEXT_TRACER,
    PQ_FOLDING_TRACER,
    EXCEL_AUDIT_TRACER
}

data class DissectorSubgoal(
    val id: String,
    val chipLabel: String,
    val title: String,
    val explanation: String,
    val startLine: Int, // 1-indexed inclusive
    val endLine: Int,   // 1-indexed inclusive
    val rowDeltaBadge: String,
    val tableColumns: List<String>,
    val tableRows: List<List<String>>,
    val statusTone: String = "sky" // "sky" | "emerald" | "amber" | "rose"
)

data class QueryDissectorSpec(
    val codeLanguage: String,
    val fullCode: String,
    val subgoals: List<DissectorSubgoal>,
    val verificationSqlDatasetId: String? = null,
    val verificationSql: String? = null
)

data class ParsonsBlock(
    val id: String,
    val text: String,
    val expectedIndent: Int = 0, // 0, 1, or 2
    val isDistractor: Boolean = false,
    val hint: String = ""
)

data class AdaptiveParsonsSpec(
    val instruction: String,
    val language: String,
    val initialShuffledBlocks: List<ParsonsBlock>,
    val expectedOrderIds: List<String>,
    val expectedIndentById: Map<String, Int>,
    val successExplanation: String
)

data class SqlSandboxPrimmSpec(
    val datasetId: String,
    val missionTitle: String,
    val predictQuestion: String,
    val predictOptions: List<Pair<String, Boolean>>,
    val starterSql: String,
    val modifyPrompt: String,
    val expectedCheckDescription: String,
    val expectedMinRows: Int = 1,
    val expectedMustContainValue: String? = null,
    val solutionSql: String
)

data class DaxContextStep(
    val id: String,
    val label: String,
    val filterContext: List<String>,
    val rowContext: String,
    val formulaEvaluation: String,
    val resultBadge: String,
    val isBug: Boolean = false,
    val explanation: String
)

data class DaxTracerSpec(
    val measureCode: String,
    val steps: List<DaxContextStep>
)

data class PqFoldingStep(
    val id: String,
    val stepName: String,
    val mCode: String,
    val foldsToSql: Boolean,
    val rowsTransferred: String,
    val explanation: String
)

data class PqFoldingTracerSpec(
    val goal: String,
    val steps: List<PqFoldingStep>
)

data class ExcelAuditCell(
    val ref: String,
    val label: String,
    val formula: String,
    val value: String,
    val isBug: Boolean,
    val explanation: String
)

data class ExcelAuditSpec(
    val scenarioTitle: String,
    val cells: List<ExcelAuditCell>,
    val fixFormula: String
)

data class TrackExercise(
    val id: String,
    val trackId: String,
    val level: Int, // 0..4
    val levelLabel: String,
    val title: String,
    val subtitle: String,
    val xpReward: Int,
    val type: TrackExerciseType,
    val dissector: QueryDissectorSpec? = null,
    val parsons: AdaptiveParsonsSpec? = null,
    val sqlSandbox: SqlSandboxPrimmSpec? = null,
    val daxTracer: DaxTracerSpec? = null,
    val pqTracer: PqFoldingTracerSpec? = null,
    val excelTracer: ExcelAuditSpec? = null
)

data class LearningTrack(
    val id: String,
    val title: String,
    val badge: String,
    val description: String,
    val exercises: List<TrackExercise>
)

object TrackCatalog {

    const val TRACK_MSSQL_1C = "track_mssql_1c"
    const val TRACK_DAX_PBI = "track_dax_pbi"
    const val TRACK_PQ_EXCEL = "track_pq_excel"

    val allTracks: List<LearningTrack> = listOf(
        LearningTrack(
            id = TRACK_MSSQL_1C,
            title = "MS SQL + 1С/BAS: Від 0 до Віконних функцій",
            badge = "7 рівнів · Хвиля 1+2 · SQLite",
            description = "Прогресивна драбина: PRIMM читання -> 2D Parsons конструктор -> Жива пісочниця SQLite -> Хвиля 2: ROWS vs RANGE, ROW_NUMBER() і LAG().",
            exercises = listOf(
                // Level 0: PRIMM Dissector for basic 1C _Document142 filter
                TrackExercise(
                    id = "sql_lvl0_1c_dissector",
                    trackId = TRACK_MSSQL_1C,
                    level = 0,
                    levelLabel = "Рівень 0 · Читання",
                    title = "Анатомія 3-CTE запиту 1С/BAS (30 рядків)",
                    subtitle = "Натискай підцілі CTE, щоб побачити як 6 сирих рядків _Document142 стають чистою виручкою без ПДВ і ФОП-дублів.",
                    xpReward = 35,
                    type = TrackExerciseType.QUERY_DISSECTOR,
                    dissector = QueryDissectorSpec(
                        codeLanguage = "SQL (1С/BAS + SQLite Sandbox)",
                        fullCode = """
WITH clean_docs AS (
    SELECT
        d._IDRRef AS doc_id,
        date(d._Date_Time, '-2000 years') AS doc_date,
        d.client_edrpou,
        ROUND(d.gross_uah / 1.2, 2) AS net_uah
    FROM _Document142 d
    INNER JOIN dim_counterparties c
        ON d.client_edrpou = c.edrpou
    WHERE d._Marked = 0
      AND d._Posted = 1
      AND c.is_intercompany = 0
),
payments_agg AS (
    SELECT
        doc_id,
        SUM(paid_uah) AS total_paid_uah
    FROM payments
    GROUP BY doc_id
),
final_report AS (
    SELECT
        cd.doc_id,
        cd.doc_date,
        cd.net_uah,
        COALESCE(p.total_paid_uah, 0) AS paid_uah,
        SUM(cd.net_uah) OVER (ORDER BY cd.doc_date) AS running_net_uah
    FROM clean_docs cd
    LEFT JOIN payments_agg p
        ON cd.doc_id = p.doc_id
)
SELECT * FROM final_report ORDER BY doc_date;
                        """.trimIndent(),
                        verificationSqlDatasetId = SqlSandboxDatasets.DATASET_UA_1C_SALES,
                        verificationSql = """
WITH clean_docs AS (
    SELECT d._IDRRef AS doc_id, date(d._Date_Time, '-2000 years') AS doc_date, ROUND(d.gross_uah / 1.2, 2) AS net_uah
    FROM _Document142 d
    INNER JOIN dim_counterparties c ON d.client_edrpou = c.edrpou
    WHERE d._Marked = 0 AND d._Posted = 1 AND c.is_intercompany = 0
),
payments_agg AS (
    SELECT doc_id, SUM(paid_uah) AS total_paid_uah FROM payments GROUP BY doc_id
)
SELECT cd.doc_id, cd.doc_date, cd.net_uah, COALESCE(p.total_paid_uah, 0) AS paid_uah,
       SUM(cd.net_uah) OVER (ORDER BY cd.doc_date) AS running_net_uah
FROM clean_docs cd LEFT JOIN payments_agg p ON cd.doc_id = p.doc_id ORDER BY cd.doc_date;
                        """.trimIndent(),
                        subgoals = listOf(
                            DissectorSubgoal(
                                id = "sg_clean_docs",
                                chipLabel = "1. clean_docs (1С фільтр)",
                                title = "Зсув 4026 → 2026 + викидаємо чернетки та ФОП-групу",
                                explanation = "Відсікаємо видалені (_Marked=1), непроведені (_Posted=0) та внутрішній оборот ТОВ→ФОП (is_intercompany=1), а потім ділимо gross_uah на 1.2 (знімаємо 20% ПДВ).",
                                startLine = 1,
                                endLine = 13,
                                rowDeltaBadge = "6 → 3 рядки · Нетто 1,80 млн",
                                tableColumns = listOf("doc_id", "doc_date", "net_uah"),
                                tableRows = listOf(
                                    listOf("DOC_801", "2026-10-05", "1 000 000"),
                                    listOf("DOC_802", "2026-10-12", "500 000"),
                                    listOf("DOC_806", "2026-10-20", "300 000")
                                ),
                                statusTone = "emerald"
                            ),
                            DissectorSubgoal(
                                id = "sg_payments_agg",
                                chipLabel = "2. payments_agg (Анти-fanout)",
                                title = "Згортаємо 2 часткові оплати по DOC_801 до 1 рядка",
                                explanation = "Якби ми приєднали payments напряму, DOC_801 роздвоївся б і виручка 1 000 000 грн подвоїлась би до 2 000 000 грн!",
                                startLine = 14,
                                endLine = 20,
                                rowDeltaBadge = "3 → 2 рядки (1:1 ключ)",
                                tableColumns = listOf("doc_id", "total_paid_uah"),
                                tableRows = listOf(
                                    listOf("DOC_801", "1 200 000"),
                                    listOf("DOC_802", "400 000")
                                ),
                                statusTone = "amber"
                            ),
                            DissectorSubgoal(
                                id = "sg_final_report",
                                chipLabel = "3. final_report (Наростаючий)",
                                title = "LEFT JOIN + COALESCE + віконна сума OVER (ORDER BY)",
                                explanation = "LEFT JOIN зберігає неоплачений DOC_806 (COALESCE ставить 0 замість NULL), а SUM() OVER рахує накопичений підсумок без згортання рядків.",
                                startLine = 21,
                                endLine = 32,
                                rowDeltaBadge = "3 рядки · Накопич. 1,80 млн",
                                tableColumns = listOf("doc_id", "net_uah", "paid_uah", "running_net"),
                                tableRows = listOf(
                                    listOf("DOC_801", "1 000 000", "1 200 000", "1 000 000"),
                                    listOf("DOC_802", "500 000", "400 000", "1 500 000"),
                                    listOf("DOC_806", "300 000", "0", "1 800 000")
                                ),
                                statusTone = "sky"
                            )
                        )
                    )
                ),
                // Level 1: Adaptive 2D Parsons with distractors
                TrackExercise(
                    id = "sql_lvl1_parsons_cte",
                    trackId = TRACK_MSSQL_1C,
                    level = 1,
                    levelLabel = "Рівень 1 · 2D Parsons",
                    title = "Збери анти-fanout CTE для оплат (з пастками)",
                    subtitle = "Вибудуй правильний порядок і відступи блоків. Відкинь 2 блоки-дистрактори! Після 2 невдалих спроб з'явиться адаптивна допомога.",
                    xpReward = 40,
                    type = TrackExerciseType.ADAPTIVE_PARSONS,
                    parsons = AdaptiveParsonsSpec(
                        instruction = "Збери CTE payments_agg, яка згортає часткові оплати до 1 рядка на doc_id і безпечно приєднує їх до _Document142 без втрати неоплачених накладних:",
                        language = "SQL",
                        initialShuffledBlocks = listOf(
                            ParsonsBlock("b_join", "LEFT JOIN payments_agg p ON d._IDRRef = p.doc_id;", expectedIndent = 0),
                            ParsonsBlock("b_dist_distinct", "SELECT DISTINCT d._IDRRef, d.gross_uah", expectedIndent = 0, isDistractor = true, hint = "DISTINCT не рятує від fan-out при різних сумах оплат!"),
                            ParsonsBlock("b_with", "WITH payments_agg AS (", expectedIndent = 0),
                            ParsonsBlock("b_cte_body", "SELECT doc_id, SUM(paid_uah) AS total_paid FROM payments GROUP BY doc_id", expectedIndent = 1),
                            ParsonsBlock("b_close", ")", expectedIndent = 0),
                            ParsonsBlock("b_dist_inner", "INNER JOIN payments p ON d._IDRRef = p.doc_id;", expectedIndent = 0, isDistractor = true, hint = "Прямий INNER JOIN і множить рядки, і викидає неоплачені накладні!"),
                            ParsonsBlock("b_select", "SELECT d._IDRRef, d.gross_uah, COALESCE(p.total_paid, 0) AS paid", expectedIndent = 0),
                            ParsonsBlock("b_from", "FROM _Document142 d", expectedIndent = 0)
                        ),
                        expectedOrderIds = listOf("b_with", "b_cte_body", "b_close", "b_select", "b_from", "b_join"),
                        expectedIndentById = mapOf(
                            "b_with" to 0,
                            "b_cte_body" to 1,
                            "b_close" to 0,
                            "b_select" to 0,
                            "b_from" to 0,
                            "b_join" to 0
                        ),
                        successExplanation = "Ідеально! Вкладений SELECT всередині CTE має відступ, GROUP BY згортає оплати 1:1, а LEFT JOIN + COALESCE зберігає неоплачені накладні."
                    )
                ),
                // Level 2: PRIMM SQL Sandbox — NULL Trap
                TrackExercise(
                    id = "sql_lvl2_sandbox_null",
                    trackId = TRACK_MSSQL_1C,
                    level = 2,
                    levelLabel = "Рівень 2 · Пісочниця",
                    title = "Пастка NULL у статусі замовлення (Offline SQLite)",
                    subtitle = "Спочатку вгадай результат (Predict), виконай запит (Run), а потім виправ WHERE так, щоб замовлення #102 (ФОП Бойко) не зникло!",
                    xpReward = 45,
                    type = TrackExerciseType.SQL_SANDBOX_PRIMM,
                    sqlSandbox = SqlSandboxPrimmSpec(
                        datasetId = SqlSandboxDatasets.DATASET_ORDERS_PAYMENTS_NULL,
                        missionTitle = "Знайди всі не-скасовані замовлення без втрати NULL",
                        predictQuestion = "У таблиці orders є 3 замовлення: #101 ('PAID'), #102 (NULL), #103 ('CANCELLED'). Скільки рядків поверне WHERE status <> 'CANCELLED'?",
                        predictOptions = listOf(
                            "2 рядки (#101 і #102)" to false,
                            "1 рядок (лише #101 — рядок #102 із NULL тихо зникне!)" to true,
                            "3 рядки (помилка синтаксису не виникне)" to false
                        ),
                        starterSql = """
SELECT order_id, client_name, order_amount, status
FROM orders
WHERE status <> 'CANCELLED';
                        """.trimIndent(),
                        modifyPrompt = "Виправ WHERE через COALESCE(status, '') <> 'CANCELLED' (або IS NULL), щоб повернути 2 рядки включно з ФОП Бойко (50000).",
                        expectedCheckDescription = "Запит має повернути мінімум 2 рядки і містити 'ФОП Бойко'.",
                        expectedMinRows = 2,
                        expectedMustContainValue = "ФОП Бойко",
                        solutionSql = """
SELECT order_id, client_name, order_amount, status
FROM orders
WHERE COALESCE(status, '') <> 'CANCELLED';
                        """.trimIndent()
                    )
                ),
                // Level 3: PRIMM SQL Sandbox — 1C Net External Revenue
                TrackExercise(
                    id = "sql_lvl3_sandbox_1c_vat",
                    trackId = TRACK_MSSQL_1C,
                    level = 3,
                    levelLabel = "Рівень 3 · 1С Бойовий",
                    title = "Чиста зовнішня виручка 1С на 2026-10-05",
                    subtitle = "Напиши запит по _Document142 + dim_counterparties: зсунь дату -2000 років, відфільтруй _Marked=0, _Posted=1, is_intercompany=0 і зніми 20% ПДВ (/1.2).",
                    xpReward = 55,
                    type = TrackExerciseType.SQL_SANDBOX_PRIMM,
                    sqlSandbox = SqlSandboxPrimmSpec(
                        datasetId = SqlSandboxDatasets.DATASET_UA_1C_SALES,
                        missionTitle = "Отримай рівно 1000000.0 чистої зовнішньої виручки за 2026-10-05",
                        predictQuestion = "У _Document142 на дату '4026-10-05' лежать 4 документи (1.2M чистий, 1.1M _Marked=1, 0.6M _Posted=0, 0.9M ФОП-група). Яка чесна нетто-виручка без ПДВ?",
                        predictOptions = listOf(
                            "1 000 000 грн (1.2M / 1.2 — решта 3 відфільтровані)" to true,
                            "3 800 000 грн (сума всіх 4 документів)" to false,
                            "1 750 000 грн (чистий + ФОП-група без ПДВ)" to false
                        ),
                        starterSql = """
SELECT
    date(d._Date_Time, '-2000 years') AS doc_date,
    SUM(d.gross_uah) AS total_gross
FROM _Document142 d
WHERE date(d._Date_Time, '-2000 years') = '2026-10-05'
GROUP BY doc_date;
                        """.trimIndent(),
                        modifyPrompt = "Додай JOIN dim_counterparties c ON d.client_edrpou = c.edrpou, фільтри _Marked = 0, _Posted = 1, is_intercompany = 0 і поділи gross_uah / 1.2.",
                        expectedCheckDescription = "Результат має містити 1000000.0 (або 1000000) за дату 2026-10-05.",
                        expectedMinRows = 1,
                        expectedMustContainValue = "1000000",
                        solutionSql = """
SELECT
    date(d._Date_Time, '-2000 years') AS doc_date,
    ROUND(SUM(d.gross_uah) / 1.2, 1) AS net_external_uah
FROM _Document142 d
INNER JOIN dim_counterparties c ON d.client_edrpou = c.edrpou
WHERE date(d._Date_Time, '-2000 years') = '2026-10-05'
  AND d._Marked = 0
  AND d._Posted = 1
  AND c.is_intercompany = 0
GROUP BY doc_date;
                        """.trimIndent()
                    )
                ),
                // Level 4: PRIMM SQL Sandbox — FIFO vs Weighted Average
                TrackExercise(
                    id = "sql_lvl4_sandbox_fifo",
                    trackId = TRACK_MSSQL_1C,
                    level = 4,
                    levelLabel = "Рівень 4 · CFO Майстер",
                    title = "Середньозважена собівартість у SQLite",
                    subtitle = "Порахуй середньозважену ціну закупки з таблиці receipts (100×400 + 100×500) та реальний валовий прибуток на продажі 120 шт × 650 грн.",
                    xpReward = 65,
                    type = TrackExerciseType.SQL_SANDBOX_PRIMM,
                    sqlSandbox = SqlSandboxPrimmSpec(
                        datasetId = SqlSandboxDatasets.DATASET_INVENTORY_FIFO,
                        missionTitle = "Обчисли реальний валовий прибуток 24000.0 за середньозваженою",
                        predictQuestion = "Купили 100 шт по 400 грн і 100 шт по 500 грн (середня = 450 грн). Продали 120 шт по 650 грн. Який прибуток за середньозваженою?",
                        predictOptions = listOf(
                            "28 000 грн (це FIFO з паперовим прибутком)" to false,
                            "24 000 грн (120 × (650 − 450))" to true,
                            "30 000 грн" to false
                        ),
                        starterSql = """
WITH avg_cost AS (
    SELECT SUM(qty * unit_cost) / SUM(qty) AS w_cost
    FROM receipts
)
SELECT s.qty, s.unit_price, a.w_cost
FROM sales s
CROSS JOIN avg_cost a;
                        """.trimIndent(),
                        modifyPrompt = "Додай колонку ROUND(s.qty * (s.unit_price - a.w_cost), 1) AS gross_profit_avg.",
                        expectedCheckDescription = "Результат має містити 24000 (валовий прибуток за середньозваженою).",
                        expectedMinRows = 1,
                        expectedMustContainValue = "24000",
                        solutionSql = """
WITH avg_cost AS (
    SELECT SUM(qty * unit_cost) / SUM(qty) AS w_cost
    FROM receipts
)
SELECT
    s.qty,
    a.w_cost,
    ROUND(s.qty * (s.unit_price - a.w_cost), 1) AS gross_profit_avg
FROM sales s
CROSS JOIN avg_cost a;
                        """.trimIndent()
                    )
                ),
                // Level 5 (Wave 2): PRIMM SQL Sandbox — Window ROWS vs RANGE on Duplicate Dates
                TrackExercise(
                    id = "sql_lvl5_window_rows_range",
                    trackId = TRACK_MSSQL_1C,
                    level = 5,
                    levelLabel = "Хвиля 2 · Рівень 5 · Віконний SQL",
                    title = "Чому Running Total стрибає на однакових датах? (ROWS vs RANGE)",
                    subtitle = "Запусти запит на bank_ledger (2 платежі за 2026-11-05) і приборкай стрибок 500 000 через ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW.",
                    xpReward = 70,
                    type = TrackExerciseType.SQL_SANDBOX_PRIMM,
                    sqlSandbox = SqlSandboxPrimmSpec(
                        datasetId = SqlSandboxDatasets.DATASET_WINDOW_DUPLICATE_DATES,
                        missionTitle = "Порахуй плавний наростаючий підсумок (250000 на txn_id=2, а не 500000!)",
                        predictQuestion = "У bank_ledger за 2026-11-05 є 2 платежі (150к і 250к; до цього 100к). Що покаже SUM(amount_uah) OVER (ORDER BY txn_date) для першого рядка 2026-11-05?",
                        predictOptions = listOf(
                            "250 000 грн (100к + 150к)" to false,
                            "500 000 грн (бо дефолтний RANGE склеює однакові дати!)" to true,
                            "150 000 грн" to false
                        ),
                        starterSql = """
SELECT
    txn_id,
    txn_date,
    amount_uah,
    SUM(amount_uah) OVER (ORDER BY txn_date) AS running_total
FROM bank_ledger
ORDER BY txn_date, txn_id;
                        """.trimIndent(),
                        modifyPrompt = "Додай tie-breaker txn_id і явну рамку ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW, щоб txn_id=2 показав 250000.0.",
                        expectedCheckDescription = "Запит має повернути 4 рядки і містити плавне значення 250000 на txn_id=2.",
                        expectedMinRows = 4,
                        expectedMustContainValue = "250000",
                        solutionSql = """
SELECT
    txn_id,
    txn_date,
    amount_uah,
    SUM(amount_uah) OVER (
        ORDER BY txn_date, txn_id
        ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS running_total
FROM bank_ledger
ORDER BY txn_date, txn_id;
                        """.trimIndent()
                    )
                ),
                // Level 6 (Wave 2): 2D Adaptive Parsons — ROW_NUMBER Deduplication + LAG
                TrackExercise(
                    id = "sql_lvl6_parsons_row_number_lag",
                    trackId = TRACK_MSSQL_1C,
                    level = 6,
                    levelLabel = "Хвиля 2 · Рівень 6 · 2D Parsons",
                    title = "Збери дедуплікацію ROW_NUMBER() + дельту LAG()",
                    subtitle = "Вибери останній платіж кожного клієнта без згортання GROUP BY та відкинь 2 пастки-дистрактори!",
                    xpReward = 60,
                    type = TrackExerciseType.ADAPTIVE_PARSONS,
                    parsons = AdaptiveParsonsSpec(
                        instruction = "Збери CTE ranked, яка нумерує платежі кожного клієнта від найновішого, бере попередній платіж через LAG() і фільтрує rn = 1 у зовнішньому SELECT:",
                        language = "SQL",
                        initialShuffledBlocks = listOf(
                            ParsonsBlock("w2_dist_where", "WHERE ROW_NUMBER() OVER (PARTITION BY client_name ORDER BY txn_date DESC) = 1", expectedIndent = 0, isDistractor = true, hint = "Віконні функції не можна писати прямо у WHERE — потрібна CTE!"),
                            ParsonsBlock("w2_with", "WITH ranked AS (", expectedIndent = 0),
                            ParsonsBlock("w2_inner_sel", "SELECT client_name, txn_date, amount_uah,", expectedIndent = 1),
                            ParsonsBlock("w2_rn_lag", "ROW_NUMBER() OVER (PARTITION BY client_name ORDER BY txn_date DESC) AS rn, LAG(amount_uah) OVER (PARTITION BY client_name ORDER BY txn_date) AS prev_amt", expectedIndent = 1),
                            ParsonsBlock("w2_inner_from", "FROM bank_ledger", expectedIndent = 1),
                            ParsonsBlock("w2_close", ")", expectedIndent = 0),
                            ParsonsBlock("w2_dist_gb", "GROUP BY client_name, txn_date", expectedIndent = 1, isDistractor = true, hint = "GROUP BY згортає рядки, а віконна функція зберігає деталізацію!"),
                            ParsonsBlock("w2_outer", "SELECT client_name, amount_uah, prev_amt FROM ranked WHERE rn = 1;", expectedIndent = 0)
                        ),
                        expectedOrderIds = listOf("w2_with", "w2_inner_sel", "w2_rn_lag", "w2_inner_from", "w2_close", "w2_outer"),
                        expectedIndentById = mapOf(
                            "w2_with" to 0,
                            "w2_inner_sel" to 1,
                            "w2_rn_lag" to 1,
                            "w2_inner_from" to 1,
                            "w2_close" to 0,
                            "w2_outer" to 0
                        ),
                        successExplanation = "Блискуче! CTE ізолює ROW_NUMBER() + LAG(), тому зовнішній WHERE rn = 1 легально бере останній запис кожного клієнта разом із попередньою сумою."
                    )
                )
            )
        ),
        LearningTrack(
            id = TRACK_DAX_PBI,
            title = "Power BI / DAX: Трасер контексту",
            badge = "Filter vs Row Context",
            description = "Покроковий рентген того, чому рядок Total у матриці DAX рахує 0 замість 20 000 грн і як SUMX(VALUES(...)) рятує підсумок.",
            exercises = listOf(
                TrackExercise(
                    id = "dax_lvl1_context_tracer",
                    trackId = TRACK_DAX_PBI,
                    level = 1,
                    levelLabel = "Рівень 1 · DAX Tracer",
                    title = "Чому Total у матриці показує 0 замість 20 000 грн?",
                    subtitle = "Проклацай 3 контексти обчислення міри [Бонус] і побач різницю між Filter Context та Row Context ітератора SUMX.",
                    xpReward = 45,
                    type = TrackExerciseType.DAX_CONTEXT_TRACER,
                    daxTracer = DaxTracerSpec(
                        measureCode = """
-- Проблемна міра:
Бонус (Баг) = IF([Продажі] > 150000, [Продажі] * 0.10, 0)

-- Виправлена міра з ітератором по менеджерах:
Бонус (OK) =
SUMX(
    VALUES(Dim_Manager[Name]),
    IF([Продажі] > 150000, [Продажі] * 0.10, 0)
)
                        """.trimIndent(),
                        steps = listOf(
                            DaxContextStep(
                                id = "dax_s1",
                                label = "Рядок: Менеджер А",
                                filterContext = listOf("Dim_Manager[Name] = 'Менеджер А'"),
                                rowContext = "Немає (звичайна міра)",
                                formulaEvaluation = "Продажі = 200 000 > 150 000 → 200 000 × 10%",
                                resultBadge = "20 000 грн ✅",
                                isBug = false,
                                explanation = "На рівні окремого рядка фільтр-контекст звужує таблицю до одного менеджера — умова IF спрацьовує коректно."
                            ),
                            DaxContextStep(
                                id = "dax_s2",
                                label = "Рядок: Total (БАГ ❌)",
                                filterContext = listOf("Dim_Manager[Name] = ВСІ (фільтр знято!)"),
                                rowContext = "Немає — перевіряється загальна сума 270 000",
                                formulaEvaluation = "Якщо поріг 300 000 або середня маржа < порогу → Total не сумує рядки, а перераховує IF з нуля!",
                                resultBadge = "0 грн (або 27 000 замість 20 000!) ❌",
                                isBug = true,
                                explanation = "У DAX рядок Total НІКОЛИ не додає клітинки зверху — він виконує формулу ще раз без фільтра по менеджеру. Якщо Менеджер Б продав 70к (бонус 0), то на Total 270к × 10% дасть фейкові 27 000 грн замість 20 000!"
                            ),
                            DaxContextStep(
                                id = "dax_s3",
                                label = "Total із SUMX(VALUES) ✅",
                                filterContext = listOf("Dim_Manager[Name] = ВСІ"),
                                rowContext = "Ітерація по кожному менеджеру + Context Transition через [Продажі]",
                                formulaEvaluation = "Менеджер А (20 000) + Менеджер Б (0)",
                                resultBadge = "20 000 грн ✅",
                                isBug = false,
                                explanation = "VALUES(Dim_Manager[Name]) створює віртуальний список менеджерів, SUMX обходить кожного у Row Context, а виклик міри [Продажі] робить Context Transition для кожного менеджера окремо."
                            )
                        )
                    )
                ),
                // Level 2 (Wave 2): DAX CALCULATE Override vs KEEPFILTERS & REMOVEFILTERS
                TrackExercise(
                    id = "dax_lvl2_calculate_keepfilters",
                    trackId = TRACK_DAX_PBI,
                    level = 2,
                    levelLabel = "Хвиля 2 · Рівень 2 · CALCULATE",
                    title = "CALCULATE: Чому фільтр стирає зріз і як рятує KEEPFILTERS?",
                    subtitle = "Простеж, як звичайний предикат у CALCULATE перезаписує слайсер категорії, а KEEPFILTERS і REMOVEFILTERS працюють точно.",
                    xpReward = 55,
                    type = TrackExerciseType.DAX_CONTEXT_TRACER,
                    daxTracer = DaxTracerSpec(
                        measureCode = """
-- БАГ (перезаписує слайсер на всіх рядках матриці!):
VIP Продажі (Баг) = CALCULATE([Продажі], Dim_Product[Tier] = "VIP")

-- ОК (перетин зі слайсером без підміни інших категорій):
VIP Продажі (OK) = CALCULATE([Продажі], KEEPFILTERS(Dim_Product[Tier] = "VIP"))

-- Частка від загального по всіх категоріях:
Частка % = DIVIDE([Продажі], CALCULATE([Продажі], REMOVEFILTERS(Dim_Product)))
                        """.trimIndent(),
                        steps = listOf(
                            DaxContextStep(
                                id = "calc_s1",
                                label = "Рядок 'Basic' · Баг ❌",
                                filterContext = listOf("Матриця: Tier = 'Basic'", "CALCULATE робить ALL(Tier) + Tier = 'VIP'"),
                                rowContext = "Немає",
                                formulaEvaluation = "CALCULATE СТЕР 'Basic' і підставив 'VIP' → повернув продажі VIP у рядку Basic!",
                                resultBadge = "420 000 грн у рядку Basic ❌",
                                isBug = true,
                                explanation = "Предикат Col = 'VIP' всередині CALCULATE неявно викликає FILTER(ALL(Col), Col = 'VIP'), повністю перезаписуючи поточний фільтр-контекст матриці!"
                            ),
                            DaxContextStep(
                                id = "calc_s2",
                                label = "Рядок 'Basic' · KEEPFILTERS ✅",
                                filterContext = listOf("Матриця: Tier = 'Basic'", "KEEPFILTERS: Tier = 'VIP' (перетин = ∅)"),
                                rowContext = "Немає",
                                formulaEvaluation = "Перетин ('Basic' ∩ 'VIP') порожній → BLANK()",
                                resultBadge = "BLANK() (немає фейкових чисел) ✅",
                                isBug = false,
                                explanation = "KEEPFILTERS додає умову як перетин із наявним фільтром замість перезапису — рядок 'Basic' чесно порожній, а 'VIP' показує 420 000 грн."
                            ),
                            DaxContextStep(
                                id = "calc_s3",
                                label = "Частка · REMOVEFILTERS ✅",
                                filterContext = listOf("Знаменник: REMOVEFILTERS(Dim_Product) знімає фільтр категорії, але зберігає Dim_Date"),
                                rowContext = "Немає",
                                formulaEvaluation = "DIVIDE(420 000, 1 000 000) = 42,0%",
                                resultBadge = "42,0% (чистий % від Total) ✅",
                                isBug = false,
                                explanation = "REMOVEFILTERS читається прозоріше за ALL() і знімає фільтр лише з цільового довідника, не ламаючи фільтр року з Dim_Date."
                            )
                        )
                    )
                )
            )
        ),
        LearningTrack(
            id = TRACK_PQ_EXCEL,
            title = "Power Query Folding + Excel Аудит",
            badge = "M-код · Формули",
            description = "Трасер згортання запиту в SQL-сервер та інтерактивний аудит зламаної середньої маржі в Excel.",
            exercises = listOf(
                TrackExercise(
                    id = "pq_lvl1_folding_tracer",
                    trackId = TRACK_PQ_EXCEL,
                    level = 1,
                    levelLabel = "Рівень 1 · Folding Tracer",
                    title = "Де саме рветься Query Folding у M-коді?",
                    subtitle = "Пройди 3 кроки Power Query та перевір, які кроки згортаються в SQL SELECT на сервері, а де ПК починає тягнути 8 млн рядків.",
                    xpReward = 40,
                    type = TrackExerciseType.PQ_FOLDING_TRACER,
                    pqTracer = PqFoldingTracerSpec(
                        goal = "Зрозуміти правило: фільтри по даті та вибір 4 колонок завжди мають бути ДО локального Merge з Excel.",
                        steps = listOf(
                            PqFoldingStep(
                                id = "pq_1",
                                stepName = "Крок 1: Table.SelectRows (Рік = 2026)",
                                mCode = "Filtered = Table.SelectRows(SourceSql, each [DocDate] >= #date(2026,1,1))",
                                foldsToSql = true,
                                rowsTransferred = "8 000 000 → 650 000 рядків (SQL WHERE)",
                                explanation = "Поки зверху лише операції над SQL-джерелом, Power Query транслює їх у WHERE на стороні MS SQL Server."
                            ),
                            PqFoldingStep(
                                id = "pq_2",
                                stepName = "Крок 2: Table.SelectColumns (4 колонки)",
                                mCode = "Narrow = Table.SelectColumns(Filtered, {\"DocId\", \"Edrpou\", \"DocDate\", \"NetUah\"})",
                                foldsToSql = true,
                                rowsTransferred = "650 000 рядків × 4 колонки (SQL SELECT)",
                                explanation = "Відкидання 35 зайвих колонок ДО Merge зменшує обсяг мережевого трафіку в 7–10 разів."
                            ),
                            PqFoldingStep(
                                id = "pq_3",
                                stepName = "Крок 3: Table.NestedJoin (Excel-довідник ФОП)",
                                mCode = "Merged = Table.NestedJoin(Narrow, {\"Edrpou\"}, ExcelDim, {\"Edrpou\"}, \"Dim\", JoinKind.LeftOuter)",
                                foldsToSql = false,
                                rowsTransferred = "Локальний Merge вже по 650k рядках (14 сек!)",
                                explanation = "Тут Folding очікувано завершується, але це вже не страшно — бо 92% зайвих даних відрізав SQL на Кроках 1–2."
                            )
                        )
                    )
                ),
                TrackExercise(
                    id = "excel_lvl1_audit_tracer",
                    trackId = TRACK_PQ_EXCEL,
                    level = 2,
                    levelLabel = "Рівень 2 · Excel Аудит",
                    title = "Знайди клітинку, що бреше CFO про маржу (+16 п.п.)",
                    subtitle = "Тапни по клітинці Excel-таблиці, де формула =AVERAGE() створила ілюзорні 30.0% маржі замість реальних 14.0%.",
                    xpReward = 40,
                    type = TrackExerciseType.EXCEL_AUDIT_TRACER,
                    excelTracer = ExcelAuditSpec(
                        scenarioTitle = "Звіт по маржі 2 категорій у Excel",
                        cells = listOf(
                            ExcelAuditCell(
                                ref = "B2:D2",
                                label = "Категорія A (Локомотив)",
                                formula = "=(900000 - 810000) / 900000",
                                value = "Виручка 900к · Маржа 10,0%",
                                isBug = false,
                                explanation = "Розрахунок для окремої категорії коректний: 90к прибутку / 900к виручки = 10%."
                            ),
                            ExcelAuditCell(
                                ref = "B3:D3",
                                label = "Категорія B (Нішева)",
                                formula = "=(100000 - 50000) / 100000",
                                value = "Виручка 100к · Маржа 50,0%",
                                isBug = false,
                                explanation = "Для окремої нішевої категорії коректно: 50к прибутку / 100к виручки = 50%."
                            ),
                            ExcelAuditCell(
                                ref = "D4 (TOTAL)",
                                label = "Середня маржа по компанії",
                                formula = "=AVERAGE(D2:D3)",
                                value = "30,0% ❌",
                                isBug = true,
                                explanation = "Зловлено! =AVERAGE(10%; 50%) дає обом категоріям однакову вагу 50/50, хоча Категорія A дає 90% виручки! Реальна зважена маржа = (90к + 50к) / (900к + 100к) = 14,0%."
                            )
                        ),
                        fixFormula = "=SUM(C2:C3)/SUM(B2:B3)  // або =SUMPRODUCT(B2:B3, D2:D3)/SUM(B2:B3) → 14,0%"
                    )
                ),
                // Level 3 (Wave 2): Power Query Unpivot Other Columns & Schema Drift
                TrackExercise(
                    id = "pq_lvl2_unpivot_schema_drift",
                    trackId = TRACK_PQ_EXCEL,
                    level = 3,
                    levelLabel = "Хвиля 2 · Рівень 3 · Unpivot & Drift",
                    title = "Unpivot Other Columns + Захист від Schema Drift",
                    subtitle = "Побач, чому жорсткий список місяців ламає оновлення 1 січня, а Table.UnpivotOtherColumns + MissingField.UseNull працюють роками.",
                    xpReward = 50,
                    type = TrackExerciseType.PQ_FOLDING_TRACER,
                    pqTracer = PqFoldingTracerSpec(
                        goal = "Перетворити широку матрицю з колонками 'Січ 2026'..'Груд 2026' на вузьку Fact-таблицю без падіння при додаванні 'Січ 2027'.",
                        steps = listOf(
                            PqFoldingStep(
                                id = "pq_w2_1",
                                stepName = "Крок 1: Table.SelectColumns(..., MissingField.UseNull)",
                                mCode = "SafeCols = Table.SelectColumns(Raw, {\"Edrpou\", \"SKU\", \"Note\"}, MissingField.UseNull)",
                                foldsToSql = false,
                                rowsTransferred = "Захист від зниклої колонки 'Note' (не падає Refresh!)",
                                explanation = "Коли бухгалтер видалив або перейменував необов'язкову колонку в Excel-файлі з папки, MissingField.UseNull підставляє null замість червоної помилки оновлення."
                            ),
                            PqFoldingStep(
                                id = "pq_w2_2",
                                stepName = "Крок 2: Table.UnpivotOtherColumns (Анпівот інших)",
                                mCode = "LongFact = Table.UnpivotOtherColumns(WideBudget, {\"Edrpou\", \"SKU\"}, \"Month\", \"PlanUah\")",
                                foldsToSql = false,
                                rowsTransferred = "12 колонок місяців → 1 вузька колонка [Month] + [PlanUah]",
                                explanation = "Фіксуючи лише ключі {\"Edrpou\", \"SKU\"}, будь-які нові місяці ('Січ 2027', 'Лют 2027') автоматично потрапляють у модель без правок M-коду та DAX!"
                            ),
                            PqFoldingStep(
                                id = "pq_w2_3",
                                stepName = "Крок 3: Явні типи даних + зв'язок із Dim_Date",
                                mCode = "Typed = Table.TransformColumnTypes(LongFact, {{\"Edrpou\", type text}, {\"PlanUah\", Currency.Type}})",
                                foldsToSql = false,
                                rowsTransferred = "Готова Fact_Budget для схеми Зірка (1 → * з Dim_Date)",
                                explanation = "Типізація після Unpivot зберігає провідні нулі ЄДРПОУ та зменшує обсяг RAM у VertiPaq завдяки високому стисненню вузької таблиці."
                            )
                        )
                    )
                ),
                // Level 4 (Wave 2): Finance Audit — CVP, Account 91 Idle Capacity & Unit Economics LTV
                TrackExercise(
                    id = "excel_lvl2_cvp_unit_econ_audit",
                    trackId = TRACK_PQ_EXCEL,
                    level = 4,
                    levelLabel = "Хвиля 2 · Рівень 4 · CVP & 91 & LTV",
                    title = "Аудит моделі CFO: де сховали збиток LTV та простій рахунку 91?",
                    subtitle = "Знайди рядок фінансової моделі, де LTV порахували від виручки замість маржинального доходу, приховавши спалення кешу.",
                    xpReward = 55,
                    type = TrackExerciseType.EXCEL_AUDIT_TRACER,
                    excelTracer = ExcelAuditSpec(
                        scenarioTitle = "Фінмодель E-commerce & Виробництво (Хвиля 2)",
                        cells = listOf(
                            ExcelAuditCell(
                                ref = "B2",
                                label = "Точка беззбитковості (CVP)",
                                formula = "=FixedCosts / (Price - VarCost) = 600000 / (1000 - 600)",
                                value = "1 500 шт ✅",
                                isBug = false,
                                explanation = "Коректно: маржинальний дохід на одиницю = 400 грн, отже для покриття 600 000 грн постійних витрат потрібно 1 500 шт."
                            ),
                            ExcelAuditCell(
                                ref = "B3",
                                label = "Рахунок 91 (простій цеху 40% за НП(С)БО 16)",
                                formula = "=Fixed91 * (1 - ActualQty / NormalCapacity) → на 901 рахунок",
                                value = "400 000 грн на 901 ✅",
                                isBug = false,
                                explanation = "Коректно: нерозподілені постійні ЗВВ від простою списуються прямо на собівартість реалізації (901), а не ховаються в залишках на складі (26)!"
                            ),
                            ExcelAuditCell(
                                ref = "B4 (LTV / CAC)",
                                label = "Окупність реклами (LTV / CAC)",
                                formula = "=(AvgCheck * OrdersPerYear) / CAC = (2000 * 3) / 1500",
                                value = "LTV/CAC = 4.0x ❌",
                                isBug = true,
                                explanation = "Зловлено! LTV пораховано від валової виручки (6 000 грн) без урахування маржинальності 20%! Реальний маржинальний LTV = 6 000 × 20% = 1 200 грн < CAC 1 500 грн (LTV/CAC = 0.8x — кожен клієнт приносить −300 грн збитку!)."
                            )
                        ),
                        fixFormula = "LTV = (AvgCheck * Orders * ContributionMargin%)  // 6000 * 20% = 1200 грн → LTV/CAC = 0.8x (СТОП рекламі!)"
                    )
                )
            )
        )
    )
}
