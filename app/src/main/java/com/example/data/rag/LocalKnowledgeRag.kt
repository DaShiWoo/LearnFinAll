package com.example.data.rag

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.FinDataDatabase
import com.example.data.model.Lesson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.ln

data class RagChunkHit(
    val chunkId: String,
    val sourceLessonId: String,
    val title: String,
    val body: String,
    val tags: String,
    val score: Double
) {
    val lessonId: String get() = sourceLessonId
    val snippet: String get() = body
    val module: String get() = tags.split(" ").firstOrNull { it.isNotBlank() } ?: "База знань"
}

object UkQueryNormalizer {

    private val latinToCyrillicMap = mapOf(
        'a' to 'а',
        'c' to 'с',
        'e' to 'е',
        'i' to 'і',
        'o' to 'о',
        'p' to 'р',
        'x' to 'х',
        'y' to 'у',
        'k' to 'к',
        'm' to 'м',
        't' to 'т',
        'h' to 'н'
    )

    private val domainSynonyms: Map<String, List<String>> = mapOf(
        "ндс" to listOf("пдв", "єрпн", "перш*"),
        "пдв" to listOf("пдв", "єрпн", "перш*"),
        "vat" to listOf("пдв", "єрпн", "187"),
        "1с" to listOf("1с", "bas", "yearoffset", "4026", "marked", "posted"),
        "1c" to listOf("1с", "bas", "yearoffset", "4026", "marked", "posted"),
        "бас" to listOf("1с", "bas", "yearoffset", "marked"),
        "фоп" to listOf("фоп*", "тов", "консолідац*", "елімінац*", "intercompany"),
        "тов" to listOf("тов", "фоп*", "консолідац*", "елімінац*"),
        "джоін" to listOf("join", "fanout", "cte", "дубл*", "агрегац*"),
        "джоин" to listOf("join", "fanout", "cte", "дубл*", "агрегац*"),
        "join" to listOf("join", "fanout", "cte", "дубл*"),
        "дакс" to listOf("dax", "sumx", "total", "контекст*", "divide"),
        "dax" to listOf("dax", "sumx", "total", "контекст*", "divide"),
        "тотал" to listOf("total", "sumx", "матриц*", "values", "dax"),
        "єдрпоу" to listOf("єдрпоу", "edrpou", "folding", "padstart", "нул*"),
        "едрпоу" to listOf("єдрпоу", "edrpou", "folding", "padstart", "нул*"),
        "фолдінг" to listOf("folding", "native", "query", "merge"),
        "фолдинг" to listOf("folding", "native", "query", "merge"),
        "фіфо" to listOf("fifo", "середньозваж*", "запас*", "інфляц*"),
        "фифо" to listOf("fifo", "середньозваж*", "запас*", "інфляц*"),
        "fifo" to listOf("fifo", "середньозваж*", "запас*"),
        "маржа" to listOf("маржа", "націнк*", "знижк*", "margin"),
        "знижка" to listOf("знижк*", "маржа", "націнк*"),
        "кеш" to listOf("cash", "кеш", "грош*", "дебітор*", "ccc"),
        "гроші" to listOf("cash", "кеш", "грош*", "прибут*"),
        "прибуток" to listOf("прибут*", "cash", "дебітор*", "fifo"),
        "курсові" to listOf("курсов*", "нпсбо", "валют*", "аванс*"),
        "валюта" to listOf("валют*", "курсов*", "нпсбо", "аванс*"),
        "нуль" to listOf("null", "isnull", "coalesce", "невідом*"),
        "null" to listOf("null", "isnull", "coalesce"),
        "зірка" to listOf("зірк*", "star", "both", "довідник*", "факт*"),
        "звезда" to listOf("зірк*", "star", "both", "довідник*"),
        "перепроведення" to listOf("перепроведен*", "medallion", "lookback", "задн*"),
        "ексель" to listOf("excel", "average", "xlookup", "sumifs"),
        "ccc" to listOf("ccc", "dio", "dso", "dpo", "оборотн*")
    )

    private val stopWords = setOf(
        "чому", "як", "що", "це", "та", "і", "в", "у", "на", "до", "з", "із", "зі", "по",
        "для", "про", "від", "не", "чи", "або", "але", "мене", "мій", "моя", "тут", "там",
        "коли", "де", "який", "яка", "які", "є", "буде", "треба", "поясни", "розбери",
        "перевір", "будь", "ласка", "мені", "простими", "словами", "the", "and", "for", "with"
    )

    fun normalizeText(raw: String): String {
        val lower = raw.lowercase(Locale.ROOT)
        // Strip apostrophes inside Ukrainian words so "об'єкт" -> "обєкт", sanitize FTS5 operators
        val cleaned = lower
            .replace("'", "")
            .replace("’", "")
            .replace("`", "")
            .replace(Regex("""["*^:;(){}\[\]<>!=,+/?\\|~@#$%&]+"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        return cleaned.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { fixMixedScriptToken(it) }
    }

    fun normalizeForSearch(raw: String): String = normalizeText(raw)

    fun extractSearchTerms(raw: String): List<String> {
        val normalized = normalizeText(raw)
        if (normalized.isBlank()) return emptyList()
        val tokens = normalized.split(" ")
            .map { it.trim() }
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()
        return tokens.ifEmpty {
            normalized.split(" ").filter { it.length >= 2 }.distinct()
        }
    }

    fun toFts5Query(raw: String): String {
        val terms = extractSearchTerms(raw)
        if (terms.isEmpty()) return ""

        val clauses = terms.take(8).mapNotNull { token ->
            val safe = sanitizeFtsToken(token)
            if (safe.isBlank()) return@mapNotNull null

            val synonymExpanded = domainSynonyms[safe]
            if (synonymExpanded != null) {
                val allVariants = (listOf(safe) + synonymExpanded).distinct()
                "(${allVariants.joinToString(" OR ") { formatFtsTerm(it) }})"
            } else {
                val variants = mutableListOf(formatFtsTerm(safe))
                if (hasCyrillic(safe)) {
                    when {
                        safe.length >= 7 -> variants += "${safe.dropLast(2)}*"
                        safe.length in 5..6 -> variants += "${safe.dropLast(1)}*"
                    }
                } else if (safe.length >= 4 && safe.all { it.isLetterOrDigit() }) {
                    variants += "$safe*"
                }
                val unique = variants.distinct()
                if (unique.size == 1) unique.first() else "(${unique.joinToString(" OR ")})"
            }
        }
        // Use OR between top-level clauses so BM25 naturally ranks documents matching MORE clauses highest
        // without returning 0 rows when a long user question includes casual words.
        return clauses.joinToString(" OR ")
    }

    internal fun expandAllMatchPrefixes(raw: String): List<String> {
        val terms = extractSearchTerms(raw)
        val expanded = mutableListOf<String>()
        for (token in terms) {
            val safe = sanitizeFtsToken(token)
            if (safe.isBlank()) continue
            expanded += safe
            domainSynonyms[safe]?.forEach { syn ->
                expanded += syn.removeSuffix("*")
            }
            if (hasCyrillic(safe)) {
                when {
                    safe.length >= 7 -> expanded += safe.dropLast(2)
                    safe.length in 5..6 -> expanded += safe.dropLast(1)
                }
            }
        }
        return expanded.filter { it.length >= 2 }.distinct()
    }

    private fun fixMixedScriptToken(token: String): String {
        if (token == "1c") return "1с"
        val hasCyr = hasCyrillic(token)
        val hasLat = token.any { it in 'a'..'z' }
        if (!hasCyr || !hasLat) return token
        // Replace Latin homoglyphs inside Cyrillic words
        return buildString(token.length) {
            for (ch in token) {
                append(latinToCyrillicMap[ch] ?: ch)
            }
        }
    }

    private fun hasCyrillic(s: String): Boolean = s.any { it in '\u0400'..'\u04FF' }

    private fun sanitizeFtsToken(token: String): String =
        token.filter { it.isLetterOrDigit() || it == '_' }

    private fun formatFtsTerm(term: String): String {
        val isPrefix = term.endsWith("*")
        val core = sanitizeFtsToken(term.removeSuffix("*"))
        if (core.isBlank()) return ""
        return if (isPrefix) "$core*" else core
    }
}

class LocalKnowledgeRag(
    private val database: FinDataDatabase
) {
    private val db: SupportSQLiteDatabase
        get() = database.openHelper.writableDatabase

    private fun isFts5Available(): Boolean {
        FinDataDatabase.ensureRagTables(db)
        return FinDataDatabase.hasFts5Table(db)
    }

    suspend fun rebuildIndex(lessons: List<Lesson>) = withContext(Dispatchers.IO) {
        val ftsAvailable = isFts5Available()
        db.beginTransaction()
        try {
            if (ftsAvailable) {
                db.execSQL("DELETE FROM kb_chunks_fts")
            }
            db.execSQL("DELETE FROM kb_chunks_plain")
            for (lesson in lessons) {
                insertLessonChunksInternal(lesson, ftsAvailable)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun indexLesson(lesson: Lesson) = withContext(Dispatchers.IO) {
        val ftsAvailable = isFts5Available()
        db.beginTransaction()
        try {
            if (ftsAvailable) {
                db.execSQL("DELETE FROM kb_chunks_fts WHERE sourceLessonId = ?", arrayOf(lesson.id))
            }
            db.execSQL("DELETE FROM kb_chunks_plain WHERE sourceLessonId = ?", arrayOf(lesson.id))
            insertLessonChunksInternal(lesson, ftsAvailable)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun insertLessonChunksInternal(lesson: Lesson, ftsAvailable: Boolean) {
        val chunkId = "lesson_${lesson.id}"
        val body = buildString {
            appendLine(lesson.tldr)
            if (lesson.plainExplanation.isNotBlank()) appendLine(lesson.plainExplanation)
            lesson.eli5?.let {
                appendLine("${it.analogyTitle}: ${it.story} ${it.oneRule}")
            }
            if (lesson.numericExample.isNotBlank()) appendLine(lesson.numericExample)
            lesson.uaContextNote?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
            if (lesson.aiAgentAudit.mistakeTitle.isNotBlank()) {
                appendLine("${lesson.aiAgentAudit.mistakeTitle}: ${lesson.aiAgentAudit.mistakeDescription}")
            }
            if (lesson.aiAgentAudit.redFlags.isNotEmpty()) {
                appendLine(lesson.aiAgentAudit.redFlags.joinToString("; "))
            }
            lesson.codeSnippet?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
        }.trim()

        val tags = (lesson.tags + listOf(lesson.module, lesson.id))
            .distinct()
            .joinToString(" ")

        // Normalize apostrophes slightly inside indexed copy for smooth Ukrainian matching
        val indexableTitle = lesson.title.replace("'", "").replace("’", "")
        val indexableBody = body.replace("'", "").replace("’", "")
        val indexableTags = tags.replace("'", "").replace("’", "")

        if (ftsAvailable) {
            db.execSQL(
                "INSERT INTO kb_chunks_fts(chunkId, sourceLessonId, title, body, tags) VALUES (?, ?, ?, ?, ?)",
                arrayOf(chunkId, lesson.id, indexableTitle, indexableBody, indexableTags)
            )
        }
        db.execSQL(
            "INSERT OR REPLACE INTO kb_chunks_plain(chunkId, sourceLessonId, title, body, tags) VALUES (?, ?, ?, ?, ?)",
            arrayOf(chunkId, lesson.id, lesson.title, body, tags)
        )
    }

    suspend fun searchTopChunks(rawQuery: String, limit: Int = 4): List<RagChunkHit> = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(1, 10)
        val ftsQuery = UkQueryNormalizer.toFts5Query(rawQuery)
        if (ftsQuery.isBlank()) return@withContext emptyList()

        if (isFts5Available()) {
            val ftsHits = runCatching {
                queryFts5(ftsQuery, safeLimit)
            }.getOrNull()
            if (!ftsHits.isNullOrEmpty()) {
                return@withContext ftsHits
            }
        }
        return@withContext queryPlainBm25Fallback(rawQuery, safeLimit)
    }

    private fun queryFts5(ftsQuery: String, limit: Int): List<RagChunkHit> {
        val sql = """
            SELECT chunkId, sourceLessonId, title, body, tags,
                   bm25(kb_chunks_fts, 0.0, 0.0, 3.0, 1.0, 2.0) AS rank_score
            FROM kb_chunks_fts
            WHERE kb_chunks_fts MATCH ?
            ORDER BY rank_score ASC
            LIMIT ?
        """.trimIndent()

        val results = mutableListOf<RagChunkHit>()
        db.query(SimpleSQLiteQuery(sql, arrayOf<Any>(ftsQuery, limit))).use { cursor ->
            while (cursor.moveToNext()) {
                results += RagChunkHit(
                    chunkId = cursor.getString(0),
                    sourceLessonId = cursor.getString(1),
                    title = cursor.getString(2),
                    body = cursor.getString(3),
                    tags = cursor.getString(4),
                    score = cursor.getDouble(5)
                )
            }
        }
        return results
    }

    private fun queryPlainBm25Fallback(rawQuery: String, limit: Int): List<RagChunkHit> {
        val prefixes = UkQueryNormalizer.expandAllMatchPrefixes(rawQuery)
        if (prefixes.isEmpty()) return emptyList()

        val rows = mutableListOf<RagChunkHit>()
        db.query("SELECT chunkId, sourceLessonId, title, body, tags FROM kb_chunks_plain").use { cursor ->
            while (cursor.moveToNext()) {
                rows += RagChunkHit(
                    chunkId = cursor.getString(0),
                    sourceLessonId = cursor.getString(1),
                    title = cursor.getString(2),
                    body = cursor.getString(3),
                    tags = cursor.getString(4),
                    score = 0.0
                )
            }
        }
        if (rows.isEmpty()) return emptyList()

        val n = rows.size.toDouble()
        val scored = rows.mapNotNull { row ->
            val titleNorm = UkQueryNormalizer.normalizeText(row.title)
            val bodyNorm = UkQueryNormalizer.normalizeText(row.body)
            val tagsNorm = UkQueryNormalizer.normalizeText(row.tags)
            var totalScore = 0.0
            for (prefix in prefixes) {
                val titleMatches = countPrefixHits(titleNorm, prefix)
                val tagsMatches = countPrefixHits(tagsNorm, prefix)
                val bodyMatches = countPrefixHits(bodyNorm, prefix)
                val weightedTf = titleMatches * 3.0 + tagsMatches * 2.0 + bodyMatches * 1.0
                if (weightedTf > 0.0) {
                    val df = rows.count {
                        UkQueryNormalizer.normalizeText("${it.title} ${it.tags} ${it.body}").contains(prefix)
                    }.coerceAtLeast(1)
                    val idf = ln((n - df + 0.5) / (df + 0.5) + 1.0)
                    totalScore += idf * (weightedTf / (weightedTf + 1.2))
                }
            }
            if (totalScore > 0.0) row.copy(score = -totalScore) else null
        }
        return scored.sortedBy { it.score }.take(limit)
    }

    private fun countPrefixHits(normalizedText: String, prefix: String): Int {
        if (prefix.isBlank() || normalizedText.isBlank()) return 0
        return normalizedText.split(" ").count { token ->
            token == prefix || (prefix.length >= 3 && token.startsWith(prefix))
        }
    }
}
