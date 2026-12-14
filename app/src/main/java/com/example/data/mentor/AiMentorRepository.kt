package com.example.data.mentor

import android.util.Log
import com.example.data.local.FinDataDatabase
import com.example.data.local.MentorMessageEntity
import com.example.data.local.VerifiedSourceCacheEntity
import com.example.data.rag.LocalKnowledgeRag
import com.example.data.rag.RagChunkHit
import com.example.data.rag.UkQueryNormalizer
import com.example.data.sandbox.SandboxResult
import com.example.data.sandbox.SqlSandboxDatasets
import com.example.data.sandbox.SqlSandboxEngine
import com.example.settings.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "AiMentorRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_SANDBOX_SELF_CORRECTIONS = 2

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val UA_TAX_QUERY_HINTS = listOf(
    "пку", "пдв", "ндс", "нп(с)бо", "нпсбо", "єрпн", "ерпн", "фоп", "тов",
    "курсов", "декларац", "податк", "єсв", "вз", "військовий збір", "187.1"
)

private val COMPLEX_CODE_HINTS = listOf(
    "select", "with ", "join", "group by", "over(", "dax", "sumx", "calculate",
    "power query", "table.", "1с", "1c", "_document", "cte", "помилк", "дебаг", "чому"
)

data class MentorAnswerBundle(
    val messageId: Long,
    val response: MentorResponseDto,
    val citations: List<GroundingCitationDto>,
    val webSearchQueries: List<String>,
    val searchEntryPointHtml: String?,
    val sqlVerified: Boolean,
    val sandboxResult: SandboxResult?,
    val fromCache: Boolean = false
)

class AiMentorRepository(
    private val database: FinDataDatabase,
    private val localRag: LocalKnowledgeRag = LocalKnowledgeRag(database),
    private val sandboxEngine: SqlSandboxEngine = SqlSandboxEngine()
) {
    private val messageDao = database.mentorMessageDao()
    private val cacheDao = database.verifiedSourceCacheDao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val mentorResponseAdapter = moshi.adapter(MentorResponseDto::class.java).lenient()
    private val groundingCacheAdapter = moshi.adapter(GroundingMetadataCacheDto::class.java).lenient()

    private val mentorSystemInstruction = content {
        text(
            """
            Ти — FinData Gym AI Mentor, суворий український фінансовий архітектор, аудитор даних (MS SQL, 1С/BAS, Power BI/DAX, Power Query, Excel) та експерт із ПКУ / НП(С)БО.
            Мова відповіді визначається блоком [RESPONSE_LANGUAGE] у запиті користувача (за замовчуванням — українська; якщо вказано ENGLISH, відповідай виключно англійською мовою в усіх текстових полях JSON). Тон: чіткий, практичний, без води.

            АНТИ-ГАЛЮЦИНАЦІЙНІ ПРАВИЛА (ОБОВ'ЯЗКОВО):
            1. ПДВ 20% в Україні виділяється із суми з ПДВ як сума / 6 (або нетто = сума / 1.2), НІКОЛИ не 20% зверху від суми з ПДВ. Перша подія (п. 187.1 ПКУ): ПДВ нараховується за датою першої події (аванс АБО відвантаження), а дохід у P&L — лише за датою відвантаження/акту.
            2. Курсові різниці (НП(С)БО 21): передоплата (аванс) є немонетарною статтею і НЕ перераховується (КР = 0 грн); післяплата (дебіторка/кредиторка за відвантажений товар) є монетарною і перераховується.
            3. У 1С/BAS MS SQL: дати зміщені на +2000 років (_YearOffset), видалені документи мають _Marked != 0, чернетки мають _Posted = 0.
            4. Якщо користувач питає про DAX / Power BI, але НЕ вказав схему зв'язків (1->* чи Both, наявність Dim_Date), НЕ вигадуй напрямок зв'язків — встанови verification_tier = "insufficient_context" і задай уточнювальне питання в missing_context_question.
            5. Використовуй факти з блоку [VERIFIED_LOCAL_KB] та [VERIFIED_WEB_GROUNDING], якщо вони надані. Не вигадуй статті ПКУ чи неіснуючі функції SQL/DAX.
            6. Для кожного пояснення заповнюй 3 рівні глибини:
               - eli5 (проста життєва аналогія для втомленого мозку, story до 3 речень, one_rule = 1 золоте правило)
               - analyst_breakdown (кроки розбору зі статусом "ok", "warn" або "bug")
               - cfo_impact (бізнес-ризик у грошах / податках / звітності)
            7. Якщо питання стосується SQL і підходить до одного з локальних датасетів пісочниці (ua_1c_sales, orders_payments_null, inventory_fifo), заповни sandbox_dataset_id та валідний SQLite Read-Only запит (SELECT/WITH) у sandbox_verification_sql, щоб додаток автоматично виконав його і перевірив результат. У fixed_tsql дай бойовий T-SQL для MS SQL Server.
            8. Обов'язково сформуй атомарну картку one_tap_fsrs_card з рівно 3 короткими key_points, 1 red_flag і 1 verification_prompt.
            """.trimIndent()
        )
    }

    private val mentorResponseSchema = Schema.obj(
        properties = mapOf(
            "verification_tier" to Schema.enumeration(
                values = listOf(
                    VerificationTiers.VERIFIED_LOCAL_AND_SANDBOX,
                    VerificationTiers.VERIFIED_LOCAL_RAG,
                    VerificationTiers.VERIFIED_SEARCH_GROUNDED,
                    VerificationTiers.UNVERIFIED_GENERAL_KNOWLEDGE,
                    VerificationTiers.INSUFFICIENT_CONTEXT
                ),
                description = "Рівень верифікації відповіді"
            ),
            "tldr" to Schema.string(description = "Короткий висновок у 1–2 реченнях українською"),
            "eli5" to Schema.obj(
                properties = mapOf(
                    "analogy_title" to Schema.string(description = "Коротка назва життєвої аналогії"),
                    "story" to Schema.string(description = "Пояснення як 5-річному у 2–3 реченнях"),
                    "one_rule" to Schema.string(description = "Одне золоте правило замість лекції")
                )
            ),
            "analyst_breakdown" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Назва кроку або вузла розбору"),
                        "explanation" to Schema.string(description = "Чітке технічне пояснення"),
                        "status" to Schema.enumeration(listOf("ok", "warn", "bug"))
                    )
                ),
                description = "2–4 кроки аналітичного розбору"
            ),
            "cfo_impact" to Schema.string(description = "Вплив на P&L, Cash Flow, податки або рішення CFO"),
            "fixed_tsql" to Schema.string(description = "Бойовий виправлений T-SQL / DAX / M-код або порожній рядок"),
            "sandbox_dataset_id" to Schema.string(description = "ua_1c_sales, orders_payments_null, inventory_fifo або порожній рядок"),
            "sandbox_verification_sql" to Schema.string(description = "Валідний SQLite SELECT/WITH запит для перевірки в пісочниці або порожній рядок"),
            "missing_context_question" to Schema.string(description = "Уточнювальне питання, якщо не вистачає схеми/контексту, інакше порожній рядок"),
            "one_tap_fsrs_card" to Schema.obj(
                properties = mapOf(
                    "title" to Schema.string(description = "Назва картки (до 60 символів)"),
                    "module" to Schema.string(description = "MS SQL, Фінанси UA, Power BI, Power Query або Excel"),
                    "question" to Schema.string(description = "Запитання для режиму сліпого пригадування"),
                    "ideal_answer" to Schema.string(description = "Коротка еталонна відповідь"),
                    "key_points" to Schema.array(
                        items = Schema.string(),
                        description = "Рівно 3 ключові пункти перевірки"
                    ),
                    "red_flag" to Schema.string(description = "1 червоний прапорець аудиту ШІ"),
                    "verification_prompt" to Schema.string(description = "Готовий промпт для аудиту ШІ")
                )
            )
        ),
        optionalProperties = listOf(
            "fixed_tsql",
            "sandbox_dataset_id",
            "sandbox_verification_sql",
            "missing_context_question"
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = mentorSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mentorResponseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createGroundedResearchModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization so Firebase.ai is only evaluated after MainActivity configures App Check.
    private val primaryStructuredModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryGroundedModel by lazy {
        createGroundedResearchModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackGroundedModel by lazy {
        createGroundedResearchModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    fun observeSessionMessages(sessionId: String): Flow<List<MentorMessageEntity>> =
        messageDao.observeBySession(sessionId)

    suspend fun clearSession(sessionId: String) = withContext(Dispatchers.IO) {
        messageDao.clearSession(sessionId)
    }

    fun parseStructuredResponse(json: String?): MentorResponseDto? {
        if (json.isNullOrBlank()) return null
        return runCatching { mentorResponseAdapter.fromJson(json) }.getOrNull()
    }

    fun parseGroundingMetadata(json: String?): GroundingMetadataCacheDto? {
        if (json.isNullOrBlank()) return null
        return runCatching { groundingCacheAdapter.fromJson(json) }.getOrNull()
    }

    /**
     * Explicit offline fallback: searches the verified local FTS5 knowledge base
     * and returns transparent local hits labeled as OFFLINE_LOCAL_RAG (never fakes Gemini).
     */
    suspend fun searchOfflineRag(query: String): List<RagChunkHit> = withContext(Dispatchers.IO) {
        localRag.searchTopChunks(query, limit = 4)
    }

    suspend fun askMentor(
        sessionId: String,
        rawPrompt: String,
        useGoogleGrounding: Boolean,
        language: AppLanguage = AppLanguage.UK,
        onStatusUpdate: (String) -> Unit = {}
    ): MentorAnswerBundle = withContext(Dispatchers.IO) {
        val isEn = language == AppLanguage.EN
        val trimmedPrompt = rawPrompt.trim()
        require(trimmedPrompt.isNotBlank()) {
            if (isEn) "Enter a question or paste a code snippet." else "Введи запитання або встав фрагмент коду."
        }

        // Save user message immediately to Room history
        messageDao.insertMessage(
            MentorMessageEntity(
                sessionId = sessionId,
                role = "user",
                rawPrompt = trimmedPrompt
            )
        )

        // Tier 1: Local Ukrainian FTS5 RAG lookup
        onStatusUpdate(
            if (isEn) "Searching local knowledge base (FTS5)..." else "Пошук у локальній базі знань (FTS5)..."
        )
        val localHits = localRag.searchTopChunks(trimmedPrompt, limit = 4)
        val localCitations = localHits.map { hit ->
            GroundingCitationDto(
                title = if (isEn) "Local card: ${hit.title}" else "Локальна картка: ${hit.title}",
                uri = "findata://lesson/${hit.lessonId}",
                sourceType = "local_kb"
            )
        }

        // Check Room verified_source_cache if Google Grounding is active or needed
        val isTaxOrNormQuery = isUaTaxQuery(trimmedPrompt)
        val shouldAttemptGrounding = useGoogleGrounding || (isTaxOrNormQuery && localHits.isEmpty())
        val cacheKey = buildCacheHash(trimmedPrompt, shouldAttemptGrounding, language)
        val now = System.currentTimeMillis()

        cacheDao.deleteExpired(now)
        val cached = cacheDao.getValidByHash(cacheKey, now)
        if (cached != null) {
            val cachedDto = parseStructuredResponse(cached.answerJson)
            if (cachedDto != null) {
                val cachedMeta = parseGroundingMetadata(cached.groundingMetadataJson)
                val msgId = messageDao.insertMessage(
                    MentorMessageEntity(
                        sessionId = sessionId,
                        role = "mentor",
                        rawPrompt = trimmedPrompt,
                        structuredResponseJson = cached.answerJson,
                        verificationTier = cachedDto.verificationTier,
                        citationsJson = cached.groundingMetadataJson,
                        sqlVerified = cachedDto.verificationTier == VerificationTiers.VERIFIED_LOCAL_AND_SANDBOX
                    )
                )
                return@withContext MentorAnswerBundle(
                    messageId = msgId,
                    response = cachedDto,
                    citations = cachedMeta?.citations.orEmpty(),
                    webSearchQueries = cachedMeta?.webSearchQueries.orEmpty(),
                    searchEntryPointHtml = cachedMeta?.searchEntryPointHtml,
                    sqlVerified = cachedDto.verificationTier == VerificationTiers.VERIFIED_LOCAL_AND_SANDBOX,
                    sandboxResult = null,
                    fromCache = true
                )
            }
        }

        // Tier 2: Optional Google Search Grounding step (retrieves live citations & searchEntryPoint)
        var webGroundingSummary = ""
        val webCitations = mutableListOf<GroundingCitationDto>()
        val webSearchQueries = mutableListOf<String>()
        var searchEntryPointHtml: String? = null

        if (shouldAttemptGrounding) {
            onStatusUpdate(
                if (isEn) "Verifying current norms via Google Search Grounding..."
                else "Перевірка актуальних норм через Google Search Grounding..."
            )
            try {
                val groundingPrompt = if (isEn) {
                    """
                    Find and briefly verify current authoritative facts (citing official sources: Ukrainian Tax Code/zakon.rada.gov.ua, Microsoft Learn for T-SQL/DAX/Power Query, NP(S)BO) for this financial data analyst question:
                    "$trimmedPrompt"
                    Provide a concise factual summary (up to 180 words) in English.
                    """.trimIndent()
                } else {
                    """
                    Знайди та коротко підтверди актуальні факти (з посиланнями на офіційні джерела: ПКУ/zakon.rada.gov.ua, Microsoft Learn для T-SQL/DAX/Power Query, НП(С)БО) для запитання українського фінансового аналітика:
                    "$trimmedPrompt"
                    Дай стислий фактичний конспект (до 180 слів) українською.
                    """.trimIndent()
                }

                val groundedResult = runWithFallback(
                    primary = primaryGroundedModel,
                    fallback = fallbackGroundedModel
                ) { model ->
                    val sb = StringBuilder()
                    var latestMeta: com.google.firebase.ai.type.GroundingMetadata? = null
                    model.generateContentStream(groundingPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                        }
                        val meta = chunk.candidates.firstOrNull()?.groundingMetadata
                        if (meta != null) {
                            latestMeta = meta
                        }
                    }
                    sb.toString() to latestMeta
                }

                webGroundingSummary = groundedResult.first.trim()
                val metadata = groundedResult.second
                if (metadata != null) {
                    webSearchQueries.addAll(metadata.webSearchQueries.filter { it.isNotBlank() })
                    searchEntryPointHtml = metadata.searchEntryPoint?.renderedContent
                    metadata.groundingChunks.forEach { chunk ->
                        val web = chunk.web
                        val uri = web?.uri
                        if (!uri.isNullOrBlank()) {
                            webCitations += GroundingCitationDto(
                                title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                                uri = uri,
                                sourceType = "web"
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Grounding tool can be unavailable on some accounts; keep error visible in logs and proceed transparently
                Log.w(TAG, "Google Search Grounding unavailable or failed; continuing with local RAG", e)
            }
        }

        // Compose structured synthesis prompt with [VERIFIED_LOCAL_KB], [VERIFIED_WEB_GROUNDING], and Sandbox schemas
        val assembledPrompt = buildStructuredPrompt(
            userPrompt = trimmedPrompt,
            localHits = localHits,
            webSummary = webGroundingSummary,
            language = language
        )

        // Route lighter ELI5 prompts directly to flash-lite or complex code/audit to hydrogen + flash-lite failover
        val useFastDirectly = !isComplexPrompt(trimmedPrompt) && webGroundingSummary.isBlank()
        onStatusUpdate(
            if (isEn) "Generating structured Gemini response..." else "Генерація структурованої відповіді Gemini..."
        )

        var structuredJson = generateStructuredJson(
            prompt = assembledPrompt,
            preferFastModel = useFastDirectly
        )
        var parsedDto = parseStructuredResponse(structuredJson)
            ?: throw IllegalStateException(
                if (isEn) "Gemini returned an invalid JSON response." else "Gemini повернув некоректний JSON-формат відповіді."
            )

        // Tier 3: Closed-Loop SQLite Sandbox Verification (up to 2 self-correction rounds)
        var sqlVerified = false
        var sandboxResult: SandboxResult? = null
        val candidateSql = parsedDto.sandboxVerificationSql.trim()

        if (candidateSql.isNotBlank()) {
            val datasetId = parsedDto.sandboxDatasetId.ifBlank { SqlSandboxDatasets.DATASET_UA_1C_SALES }
            var currentSql = candidateSql
            var round = 0
            while (round <= MAX_SANDBOX_SELF_CORRECTIONS) {
                onStatusUpdate(
                    if (isEn) "Verifying SQL in local SQLite sandbox (attempt ${round + 1})..."
                    else "Перевірка SQL у локальній SQLite пісочниці (спроба ${round + 1})..."
                )
                val exec = sandboxEngine.executeQuery(currentSql, datasetId)
                sandboxResult = exec
                if (exec.success) {
                    sqlVerified = true
                    break
                }
                if (round == MAX_SANDBOX_SELF_CORRECTIONS) break

                // Ask Gemini to self-correct the SQLite verification query using the exact SQLite error
                val correctionPrompt = """
                    $assembledPrompt

                    [SANDBOX_EXECUTION_ERROR]
                    Твій попередній sandbox_verification_sql не виконався в SQLite:
                    SQL: $currentSql
                    Помилка SQLite: ${exec.errorMessage}
                    Датасет ($datasetId): ${SqlSandboxDatasets.findById(datasetId).schemaSummary}
                    Виправ sandbox_verification_sql під синтаксис SQLite (без T-SQL TOP/ISNULL/DATEADD/0x00, лише SELECT/WITH) і поверни оновлений повний JSON.
                """.trimIndent()

                structuredJson = generateStructuredJson(
                    prompt = correctionPrompt,
                    preferFastModel = false
                )
                val retryDto = parseStructuredResponse(structuredJson)
                if (retryDto != null) {
                    parsedDto = retryDto
                    currentSql = retryDto.sandboxVerificationSql.trim()
                    if (currentSql.isBlank()) break
                } else {
                    break
                }
                round += 1
            }
        }

        // Compute authoritative verification tier based on actual verified signals
        val finalTier = when {
            parsedDto.verificationTier == VerificationTiers.INSUFFICIENT_CONTEXT ->
                VerificationTiers.INSUFFICIENT_CONTEXT
            sqlVerified -> VerificationTiers.VERIFIED_LOCAL_AND_SANDBOX
            webCitations.isNotEmpty() -> VerificationTiers.VERIFIED_SEARCH_GROUNDED
            localHits.isNotEmpty() -> VerificationTiers.VERIFIED_LOCAL_RAG
            else -> VerificationTiers.UNVERIFIED_GENERAL_KNOWLEDGE
        }

        val finalDto = parsedDto.copy(verificationTier = finalTier)
        val finalJson = mentorResponseAdapter.toJson(finalDto)

        val allCitations = buildList {
            if (sqlVerified) {
                add(
                    GroundingCitationDto(
                        title = if (isEn) {
                            "Verified in Offline SQLite (${sandboxResult?.rowCount ?: 0} rows, ${sandboxResult?.executionMs ?: 0} ms)"
                        } else {
                            "Перевірено в Offline SQLite (${sandboxResult?.rowCount ?: 0} рядк., ${sandboxResult?.executionMs ?: 0} мс)"
                        },
                        uri = "findata://sandbox/${finalDto.sandboxDatasetId.ifBlank { SqlSandboxDatasets.DATASET_UA_1C_SALES }}",
                        sourceType = "sandbox"
                    )
                )
            }
            addAll(webCitations)
            addAll(localCitations)
        }.distinctBy { it.uri }

        val groundingMetaDto = GroundingMetadataCacheDto(
            citations = allCitations,
            webSearchQueries = webSearchQueries.distinct(),
            searchEntryPointHtml = searchEntryPointHtml
        )
        val groundingMetaJson = groundingCacheAdapter.toJson(groundingMetaDto)

        // Cache grounded / verified answers in Room verified_source_cache (7d UA tax, 30d SQL/DAX docs)
        if (webCitations.isNotEmpty() || sqlVerified || localHits.isNotEmpty()) {
            val ttlDays = if (isTaxOrNormQuery) 7L else 30L
            cacheDao.upsertCache(
                VerifiedSourceCacheEntity(
                    queryHash = cacheKey,
                    normalizedQuery = UkQueryNormalizer.normalizeForSearch(trimmedPrompt),
                    answerJson = finalJson,
                    groundingMetadataJson = groundingMetaJson,
                    fetchedAt = now,
                    expiresAt = now + TimeUnit.DAYS.toMillis(ttlDays)
                )
            )
        }

        val mentorMessageId = messageDao.insertMessage(
            MentorMessageEntity(
                sessionId = sessionId,
                role = "mentor",
                rawPrompt = trimmedPrompt,
                structuredResponseJson = finalJson,
                verificationTier = finalTier,
                citationsJson = groundingMetaJson,
                sqlVerified = sqlVerified
            )
        )

        MentorAnswerBundle(
            messageId = mentorMessageId,
            response = finalDto,
            citations = allCitations,
            webSearchQueries = webSearchQueries.distinct(),
            searchEntryPointHtml = searchEntryPointHtml,
            sqlVerified = sqlVerified,
            sandboxResult = sandboxResult,
            fromCache = false
        )
    }

    private suspend fun generateStructuredJson(
        prompt: String,
        preferFastModel: Boolean
    ): String {
        val raw = if (preferFastModel) {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamModelText(fallbackStructuredModel, prompt)
            }
        } else {
            runWithFallback(
                primary = primaryStructuredModel,
                fallback = fallbackStructuredModel
            ) { model ->
                streamModelText(model, prompt)
            }
        }
        if (raw.isBlank()) {
            throw IllegalStateException("Gemini повернув порожню відповідь.")
        }
        return raw.trim()
    }

    private suspend fun streamModelText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }

    private fun buildStructuredPrompt(
        userPrompt: String,
        localHits: List<RagChunkHit>,
        webSummary: String,
        language: AppLanguage = AppLanguage.UK
    ): String = buildString {
        appendLine("[RESPONSE_LANGUAGE]")
        if (language == AppLanguage.EN) {
            appendLine("ENGLISH — Write ALL explanatory JSON fields (tldr, eli5, analyst_breakdown, cfo_impact, missing_context_question, one_tap_fsrs_card) in clear, natural English.")
        } else {
            appendLine("UKRAINIAN — Відповідай українською мовою в усіх текстових полях JSON.")
        }
        appendLine()
        appendLine("[USER_QUESTION]")
        appendLine(userPrompt)
        appendLine()
        if (localHits.isNotEmpty()) {
            appendLine("[VERIFIED_LOCAL_KB]")
            localHits.forEachIndexed { idx, hit ->
                appendLine("${idx + 1}. [${hit.lessonId}] ${hit.title} (${hit.module}):")
                appendLine(hit.snippet.take(520))
            }
            appendLine()
        }
        if (webSummary.isNotBlank()) {
            appendLine("[VERIFIED_WEB_GROUNDING]")
            appendLine(webSummary)
            appendLine()
        }
        appendLine("[AVAILABLE_OFFLINE_SQLITE_SANDBOX_SCHEMAS]")
        SqlSandboxDatasets.allDatasets.forEach { ds ->
            appendLine("- ${ds.id}: ${ds.schemaSummary}")
        }
    }

    private fun isUaTaxQuery(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return UA_TAX_QUERY_HINTS.any { lower.contains(it) }
    }

    private fun isComplexPrompt(prompt: String): Boolean {
        if (prompt.length > 120) return true
        val lower = prompt.lowercase()
        return COMPLEX_CODE_HINTS.any { lower.contains(it) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        fun buildCacheHash(
            rawPrompt: String,
            grounded: Boolean,
            language: AppLanguage = AppLanguage.UK
        ): String {
            val normalized = UkQueryNormalizer.normalizeForSearch(rawPrompt)
            val keyMaterial = "$normalized|g=$grounded|lang=${language.code}"
            val digest = MessageDigest.getInstance("SHA-256").digest(keyMaterial.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
