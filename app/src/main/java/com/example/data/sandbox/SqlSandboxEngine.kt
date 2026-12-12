package com.example.data.sandbox

import android.database.sqlite.SQLiteDatabase
import android.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class DialectHint(
    val feature: String,
    val message: String,
    val tsqlEquivalent: String,
    val sqliteEquivalent: String
)

data class SandboxResult(
    val success: Boolean,
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val rowCount: Int = 0,
    val truncated: Boolean = false,
    val executionMs: Long = 0L,
    val errorMessage: String? = null,
    val dialectHints: List<DialectHint> = emptyList()
)

object TsqlDialectLinter {

    private val topRegex = Regex("""\bSELECT\s+(?:DISTINCT\s+)?TOP\s*\(?\s*\d+\s*\)?""", RegexOption.IGNORE_CASE)
    private val isNullRegex = Regex("""\bISNULL\s*\(""", RegexOption.IGNORE_CASE)
    private val dateAddRegex = Regex("""\bDATEADD\s*\(""", RegexOption.IGNORE_CASE)
    private val yearMonthRegex = Regex("""\b(?:YEAR|MONTH|DAY)\s*\(""", RegexOption.IGNORE_CASE)
    private val binaryFlagRegex = Regex("""\b0x0[01]\b""", RegexOption.IGNORE_CASE)
    private val applyRegex = Regex("""\b(?:CROSS|OUTER)\s+APPLY\b""", RegexOption.IGNORE_CASE)

    fun analyze(sql: String): List<DialectHint> {
        val cleaned = stripComments(sql)
        val hints = mutableListOf<DialectHint>()

        if (topRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "TOP N vs LIMIT N",
                message = "У SQLite замість SELECT TOP N використовується LIMIT N в кінці запиту.",
                tsqlEquivalent = "SELECT TOP (10) * FROM ...",
                sqliteEquivalent = "SELECT * FROM ... LIMIT 10"
            )
        }
        if (isNullRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "ISNULL vs COALESCE",
                message = "Використовуй ANSI-стандарт COALESCE(a, 0) — він однаково працює і в MS SQL, і в SQLite.",
                tsqlEquivalent = "ISNULL(p.total_paid, 0)",
                sqliteEquivalent = "COALESCE(p.total_paid, 0)"
            )
        }
        if (dateAddRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "DATEADD vs date()",
                message = "У локальній пісочниці SQLite зсув дат 1С записується через date(_Date_Time, '-2000 years').",
                tsqlEquivalent = "DATEADD(year, -2000, _Date_Time)",
                sqliteEquivalent = "date(_Date_Time, '-2000 years')"
            )
        }
        if (yearMonthRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "YEAR()/MONTH() vs STRFTIME()",
                message = "SQLite не має функцій YEAR()/MONTH() — використовуй STRFTIME('%Y', col).",
                tsqlEquivalent = "YEAR(doc_date) = 2026",
                sqliteEquivalent = "STRFTIME('%Y', doc_date) = '2026'"
            )
        }
        if (binaryFlagRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "0x00 / 0x01 (1С BINARY) vs 0 / 1",
                message = "У сирому MS SQL 1С прапорці _Marked/_Posted мають бінарний тип 0x00/0x01, а в пісочниці SQLite збережені як 0 і 1.",
                tsqlEquivalent = "WHERE _Marked = 0x00 AND _Posted = 0x01",
                sqliteEquivalent = "WHERE _Marked = 0 AND _Posted = 1"
            )
        }
        if (applyRegex.containsMatchIn(cleaned)) {
            hints += DialectHint(
                feature = "CROSS/OUTER APPLY",
                message = "APPLY — це специфіка T-SQL; у SQLite використовуй CTE із ROW_NUMBER() OVER(...).",
                tsqlEquivalent = "OUTER APPLY (SELECT TOP 1 ...)",
                sqliteEquivalent = "WITH ranked AS (SELECT ..., ROW_NUMBER() OVER(...) rn ...)"
            )
        }
        return hints
    }

    internal fun stripComments(sql: String): String {
        val withoutBlock = sql.replace(Regex("""/\*[\s\S]*?\*/"""), " ")
        return withoutBlock.replace(Regex("""--[^\r\n]*"""), " ")
    }
}

class SqlSandboxEngine(
    private val maxRows: Int = DEFAULT_MAX_ROWS,
    private val maxColumns: Int = DEFAULT_MAX_COLUMNS,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS
) {

    private val forbiddenKeywordRegex = Regex(
        """\b(PRAGMA|ATTACH|DETACH|DROP|DELETE|UPDATE|INSERT|ALTER|VACUUM|REPLACE|CREATE|LOAD_EXTENSION|REINDEX|SAVEPOINT|BEGIN|COMMIT|ROLLBACK)\b""",
        RegexOption.IGNORE_CASE
    )

    suspend fun executeQuery(
        rawSql: String,
        datasetId: String = SqlSandboxDatasets.DATASET_UA_1C_SALES
    ): SandboxResult = withContext(Dispatchers.IO) {
        val startedNs = System.nanoTime()
        val dialectHints = TsqlDialectLinter.analyze(rawSql)
        val validationError = validateReadOnlyWhitelist(rawSql)
        if (validationError != null) {
            return@withContext SandboxResult(
                success = false,
                executionMs = elapsedMs(startedNs),
                errorMessage = validationError,
                dialectHints = dialectHints
            )
        }

        val dataset = SqlSandboxDatasets.findById(datasetId)
        val cancellationSignal = CancellationSignal()
        val db = SQLiteDatabase.create(null)

        try {
            // 1. Seed isolated in-memory dataset (never touches Room findata_gym.db)
            db.beginTransaction()
            try {
                for (stmt in dataset.setupStatements) {
                    db.execSQL(stmt)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            // 2. Enforce hardware read-only mode inside SQLite engine
            db.execSQL("PRAGMA query_only = ON;")

            // 3. Execute with hard timeout + CancellationSignal cancellation
            val querySql = rawSql.trim().removeSuffix(";").trim()
            withTimeout(timeoutMs) {
                db.rawQuery(querySql, null, cancellationSignal).use { cursor ->
                    val totalCols = cursor.columnCount
                    val colCount = totalCols.coerceAtMost(maxColumns)
                    val columns = (0 until colCount).map { cursor.getColumnName(it) }
                    val rows = mutableListOf<List<String>>()
                    var truncated = totalCols > maxColumns

                    while (cursor.moveToNext()) {
                        if (rows.size >= maxRows) {
                            truncated = true
                            break
                        }
                        val row = (0 until colCount).map { colIdx ->
                            if (cursor.isNull(colIdx)) "NULL" else cursor.getString(colIdx) ?: "NULL"
                        }
                        rows += row
                    }

                    SandboxResult(
                        success = true,
                        columns = columns,
                        rows = rows,
                        rowCount = rows.size,
                        truncated = truncated,
                        executionMs = elapsedMs(startedNs),
                        dialectHints = dialectHints
                    )
                }
            }
        } catch (e: TimeoutCancellationException) {
            cancellationSignal.cancel()
            SandboxResult(
                success = false,
                executionMs = elapsedMs(startedNs),
                errorMessage = "Запит зупинено за таймаутом (${timeoutMs} мс). Перевір умови JOIN або рекурсивний CTE.",
                dialectHints = dialectHints
            )
        } catch (e: Exception) {
            SandboxResult(
                success = false,
                executionMs = elapsedMs(startedNs),
                errorMessage = e.message ?: "Помилка виконання SQL у пісочниці.",
                dialectHints = dialectHints
            )
        } finally {
            runCatching { cancellationSignal.cancel() }
            runCatching { db.close() }
        }
    }

    internal fun validateReadOnlyWhitelist(rawSql: String): String? {
        val stripped = TsqlDialectLinter.stripComments(rawSql).trim()
        if (stripped.isEmpty()) {
            return "Порожній SQL-запит. Введи SELECT або WITH (...) запит."
        }
        val withoutTrailingSemicolon = stripped.removeSuffix(";").trim()
        if (withoutTrailingSemicolon.contains(';')) {
            return "Заборонено виконувати кілька SQL-інструкцій одночасно (знайдено зайву крапку з комою ';')."
        }

        val firstToken = withoutTrailingSemicolon
            .takeWhile { it.isLetter() }
            .uppercase()
        if (firstToken != "SELECT" && firstToken != "WITH") {
            return "Пісочниця працює лише в режимі читання (Read-Only): запит має починатися з SELECT або WITH."
        }

        // Remove quoted string literals before scanning for forbidden keywords so values like 'UPDATE' don't false-trigger
        val withoutStrings = withoutTrailingSemicolon.replace(Regex("'([^']|'')*'"), "''")
        val forbiddenMatch = forbiddenKeywordRegex.find(withoutStrings)
        if (forbiddenMatch != null) {
            return "Операція '${forbiddenMatch.value.uppercase()}' заблокована захистом пісочниці (PRAGMA query_only = ON)."
        }

        return null
    }

    private fun elapsedMs(startedNs: Long): Long =
        ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)

    companion object {
        const val DEFAULT_MAX_ROWS = 100
        const val DEFAULT_MAX_COLUMNS = 16
        const val DEFAULT_TIMEOUT_MS = 1_500L
    }
}
