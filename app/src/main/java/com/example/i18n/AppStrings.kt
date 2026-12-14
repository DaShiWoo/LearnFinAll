package com.example.i18n

import androidx.compose.runtime.Composable
import com.example.data.model.Lesson
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage

/**
 * Concise reactive bilingual helper: returns [en] when English is active, [uk] when Ukrainian is active.
 */
@Composable
fun tr(uk: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.EN) en else uk

/**
 * Localizes bundled Wave 1 + Wave 2 lesson titles, modules, and tags when English is active,
 * while keeping user-imported custom JSON lessons intact.
 */
object LessonLocalizer {
    val titleMapEn: Map<String, String> = mapOf(
        // Wave 1 — Core Kotlin Seed (5)
        "fin_001_profit_vs_cash" to "Profit vs. Cash Flow: Why Profitable Companies Go Bankrupt",
        "pq_002_merge_duplicates" to "Power Query Merge Fan-Out: Preventing Row Duplication",
        "sql_003_left_join" to "LEFT JOIN Fan-Out Explosion: Why SUM() Doubles Revenue",
        "pbi_004_star_schema" to "Star Schema vs. Flat Table: Avoiding Bidirectional Filter Traps",
        "fin_005_margin_vs_markup" to "Margin vs. Markup: Why a 20% Discount Eats Half Your Profit",

        // Wave 1 — Bundled UA Pack (13)
        "ua_fin_001_vat_first_event" to "VAT First-Event Rule: Prepayment vs. Shipment Trap",
        "ua_fin_002_tov_fop_consolidation" to "LLC + Sole Proprietors Consolidation: Eliminating Double Revenue",
        "ua_1c_005_sql_year_offset" to "Legacy ERP Date Offset (+2000 Years) & Safe SQL Filtering",
        "ua_pq_006_edrpou_query_folding" to "EDRPOU Leading Zeros & Preserving Power Query Folding",
        "sql_008_logical_order_and_null" to "SQL Logical Execution Order & Three-Valued NULL Traps",
        "ua_fin_003_fx_differences" to "FX Differences Under NP(S)BO 21: Monetary vs. Prepayment Items",
        "ua_fin_004_fifo_vs_avg" to "Inventory Costing: FIFO vs. Weighted Average Under Inflation",
        "pbi_007_dax_matrix_totals" to "DAX Matrix Totals Bug: Why Total ≠ Sum of Rows (SUMX Fix)",
        "arch_009_medallion_backdated" to "Medallion Architecture: Handling Backdated ERP Re-Postings",
        "econ_010_price_volume_mix_inflation" to "Price–Volume–Mix Analysis Under Inflation",
        "excel_016_weighted_avg_margin" to "Average of Averages Fallacy: Weighted Margin in Excel & BI",
        "ua_fin_017_working_capital_ccc" to "Cash Conversion Cycle (CCC): Where Working Capital Freezes",
        "boss_w1_quarterly_audit" to "Wave 1 Boss Audit: Quarterly Group CFO Report Debugging",

        // Wave 2 — Bundled Pack №2 (12)
        "pq_019_unpivot_other_columns" to "Unpivot Other Columns: Why Wide Excel Tables Break DAX",
        "pq_020_combine_files_schema_drift" to "Folder.Files & Schema Drift: Surviving Column Renames Safely",
        "pbi_021_calculate_keep_remove" to "CALCULATE: Context Override vs. KEEPFILTERS & REMOVEFILTERS",
        "pbi_022_dim_date_time_intelligence" to "Dim_Date Calendar & Time Intelligence Without Auto Date/Time",
        "pbi_023_measures_vs_calc_columns" to "Measures vs. Calculated Columns: VertiPaq RAM & Compression",
        "sql_024_window_row_number_lag" to "Window Functions: ROW_NUMBER & LAG Without Collapsing Rows",
        "sql_025_window_rows_vs_range" to "SQL Running Totals: Why ROWS vs. RANGE Jumps on Duplicate Dates",
        "ua_fin_026_cvp_breakeven_mix" to "CVP & Breakeven Point: Contribution Margin & Product Mix",
        "ua_fin_027_balance_osv_1c_audit" to "Balance Sheet & Trial Balance (OSV) Audit: Red Storno & Offset Traps",
        "ua_fin_028_unit_econ_ltv_cac_romi" to "Unit Economics: LTV/CAC, Payback & ROMI on Contribution Margin",
        "ua_fin_029_overhead_91_npbo16" to "Account 91 Production Overheads (NP(S)BO 16): Idle Capacity Trap",
        "boss_w2_model_cvp_audit" to "Wave 2 Boss Audit: Data Model, Window SQL & CVP Stress Test"
    )

    private val moduleMapEn: Map<String, String> = mapOf(
        "Фінанси" to "Finance",
        "Фінанси UA" to "Finance UA",
        "SQL" to "SQL",
        "Power Query" to "Power Query",
        "Power BI / DAX" to "Power BI / DAX",
        "Power BI" to "Power BI",
        "Excel" to "Excel",
        "Архітектура даних" to "Data Architecture",
        "Економіка" to "Economics",
        "Бос-Аудит" to "Boss Audit",
        "ШІ-Ментор" to "AI Mentor"
    )

    private val tagMapEn: Map<String, String> = mapOf(
        "Фінанси" to "Finance",
        "ПДВ" to "VAT",
        "Маржа" to "Margin",
        "Консолідація" to "Consolidation",
        "Запаси" to "Inventory",
        "Оборотний капітал" to "Working Capital",
        "Баги JOIN" to "JOIN Bugs",
        "Якість даних" to "Data Quality",
        "Аудит ШІ" to "AI Audit",
        "Оптимізація" to "Optimization",
        "Архітектура" to "Architecture",
        "Бос-файт" to "Boss Fight",
        "Модель даних" to "Data Model",
        "Схема Зірка" to "Star Schema",
        "Дрейф схеми" to "Schema Drift",
        "Беззбитковість" to "Breakeven",
        "Постійні витрати" to "Fixed Costs",
        "Запас міцності" to "Margin of Safety",
        "Баланс" to "Balance Sheet",
        "ОСВ" to "Trial Balance (OSV)",
        "Юніт-економіка" to "Unit Economics",
        "Рахунок 91" to "Account 91",
        "Собівартість" to "COGS / Costing",
        "Накладні витрати" to "Overheads",
        "Україна" to "Ukraine",
        "Агрегація" to "Aggregation",
        "Валюта" to "FX / Currency",
        "Курсові різниці" to "FX Differences",
        "Інфляція" to "Inflation",
        "ШІ-Ментор" to "AI Mentor",
        "Практика" to "Practice",
        "Віконні функції" to "Window Functions",
        "Календар" to "Calendar",
        "Наростаючий підсумок" to "Running Total"
    )

    fun localizedTitle(lesson: Lesson, language: AppLanguage): String =
        localizedTitle(lesson.id, lesson.title, language)

    fun localizedTitle(lessonId: String, fallbackTitle: String, language: AppLanguage): String {
        if (language == AppLanguage.UK) return fallbackTitle
        return titleMapEn[lessonId] ?: fallbackTitle
    }

    fun localizedModule(module: String, language: AppLanguage): String {
        if (language == AppLanguage.UK) return module
        return moduleMapEn[module] ?: module
    }

    fun localizedTag(tag: String, language: AppLanguage): String {
        if (language == AppLanguage.UK) return tag
        return tagMapEn[tag] ?: tag
    }
}
