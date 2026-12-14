package com.example.data.repository

import android.content.SharedPreferences
import android.content.res.AssetManager
import android.util.Log
import androidx.room.withTransaction
import com.example.data.fsrs.FsrsScheduler
import com.example.data.local.CheckedRedFlagEntity
import com.example.data.local.FinDataDatabase
import com.example.data.local.LessonEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.StreakStateEntity
import com.example.data.local.TrackExerciseProgressEntity
import com.example.data.mentor.Eli5Dto
import com.example.data.mentor.OneTapFsrsCardDto
import com.example.data.model.AiAgentAudit
import com.example.data.model.ContentPackMeta
import com.example.data.model.Eli5Block
import com.example.data.model.ExerciseTypes
import com.example.data.model.FinDataBackup
import com.example.data.model.FreeRecallChallenge
import com.example.data.model.FsrsCardState
import com.example.data.model.FsrsRating
import com.example.data.model.ImportResult
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import com.example.data.model.PacksManifest
import com.example.data.model.StreakState
import com.example.data.rag.LocalKnowledgeRag
import com.example.data.seed.SeedLessons
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class FinDataRepository(
    private val database: FinDataDatabase,
    private val assetManager: AssetManager? = null,
    private val labsPrefs: SharedPreferences? = null,
    private val packsPrefs: SharedPreferences? = null,
    private val fsrsScheduler: FsrsScheduler = FsrsScheduler()
) {
    private val lessonDao = database.lessonDao()
    private val progressDao = database.progressDao()
    private val streakDao = database.streakDao()
    private val checkedRedFlagDao = database.checkedRedFlagDao()
    private val trackProgressDao = database.trackExerciseProgressDao()
    private val mentorMessageDao = database.mentorMessageDao()
    private val localRag = LocalKnowledgeRag(database)

    // Moshi ignores unknown JSON keys by default (never failOnUnknown), preserving v1/v2 compatibility.
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val lessonAdapter = moshi.adapter(Lesson::class.java).lenient()
    private val lessonListType = Types.newParameterizedType(List::class.java, Lesson::class.java)
    private val lessonListAdapter = moshi.adapter<List<Lesson>>(lessonListType).lenient()
    private val packsManifestAdapter = moshi.adapter(PacksManifest::class.java).lenient()
    private val backupAdapter = moshi.adapter(FinDataBackup::class.java).indent("  ").lenient()

    val lessonsFlow: Flow<List<Lesson>> = lessonDao.observeAllLessons().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { lessonAdapter.fromJson(entity.payloadJson) }.getOrNull()
        }
    }

    val progressMapFlow: Flow<Map<String, LessonProgress>> = progressDao.observeAllProgress().map { items ->
        items.associate { it.lessonId to it.toDomain() }
    }

    val streakStateFlow: Flow<StreakState> = streakDao.observeStreakState().map { entity ->
        entity?.toDomain() ?: StreakState(todayEpochDay = currentEpochDay())
    }

    val checkedRedFlagsFlow: Flow<Set<String>> = checkedRedFlagDao.observeAllFlagKeys().map { it.toSet() }

    val trackProgressMapFlow: Flow<Map<String, TrackExerciseProgressEntity>> =
        trackProgressDao.observeAllProgress().map { list -> list.associateBy { it.exerciseId } }

    private val _completedLabMissionsFlow = MutableStateFlow(readCompletedLabMissions())
    val completedLabMissionsFlow: StateFlow<Set<String>> = _completedLabMissionsFlow.asStateFlow()

    private val _blitzHighScoreFlow = MutableStateFlow(readBlitzHighScore())
    val blitzHighScoreFlow: StateFlow<Int> = _blitzHighScoreFlow.asStateFlow()

    private fun readCompletedLabMissions(): Set<String> {
        return labsPrefs?.getStringSet(KEY_COMPLETED_LAB_MISSIONS, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    private fun readBlitzHighScore(): Int {
        return labsPrefs?.getInt(KEY_BLITZ_HIGH_SCORE, 0)?.coerceAtLeast(0) ?: 0
    }

    fun saveBlitzHighScoreIfHigher(score: Int): Boolean {
        val current = if (labsPrefs != null) readBlitzHighScore() else _blitzHighScoreFlow.value
        if (score > current) {
            labsPrefs?.edit()?.putInt(KEY_BLITZ_HIGH_SCORE, score)?.apply()
            _blitzHighScoreFlow.value = score
            return true
        }
        return false
    }

    fun previewFsrsIntervals(
        current: LessonProgress?,
        wave: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<FsrsRating, Int> = fsrsScheduler.previewIntervals(current, wave, nowMillis)

    suspend fun initializeIfNeeded() = withContext(Dispatchers.IO) {
        val dbInitiallyEmpty = lessonDao.countLessons() == 0
        seedCoreKotlinLessons(forceSync = dbInitiallyEmpty)
        seedBundledManifestPacks(forceSync = dbInitiallyEmpty)
        reconcileStreakForToday()

        // Ensure RAG index is populated on cold start even if all packs were cached.
        if (localRag.countPlainChunks() == 0) {
            val allLessons = lessonDao.getAllLessonsOnce().mapNotNull { entity ->
                runCatching { lessonAdapter.fromJson(entity.payloadJson) }.getOrNull()
            }
            if (allLessons.isNotEmpty()) {
                localRag.upsertLessonChunks(allLessons)
            }
        }
    }

    private suspend fun seedCoreKotlinLessons(forceSync: Boolean) {
        val seedLessons = SeedLessons.wave1Lessons.map { it.copy(isCustom = false) }
        val seedEntities = seedLessons.map { it.toEntity() }
        val seedFingerprint = sha256Hex(seedEntities.joinToString("\n") { it.payloadJson }.toByteArray(Charsets.UTF_8))
        val prefKey = "${KEY_PACK_SHA_PREFIX}seed_kotlin_core"
        val cachedSha = packsPrefs?.getString(prefKey, null)

        if (!forceSync && cachedSha == seedFingerprint) {
            return
        }

        database.withTransaction {
            seedEntities.forEach { entity ->
                lessonDao.safeUpsertSystemLesson(
                    id = entity.id,
                    title = entity.title,
                    module = entity.module,
                    wave = entity.wave,
                    orderIndex = entity.orderIndex,
                    fatigueFriendly = entity.fatigueFriendly,
                    cognitiveLoad = entity.cognitiveLoad,
                    payloadJson = entity.payloadJson
                )
            }
            localRag.upsertLessonChunksInCurrentTransaction(seedLessons)
        }
        packsPrefs?.edit()?.putString(prefKey, seedFingerprint)?.commit()
    }

    private suspend fun seedBundledManifestPacks(forceSync: Boolean) {
        val assets = assetManager ?: return
        val packs: List<ContentPackMeta> = loadManifestPacks(assets)

        for (pack in packs) {
            val rawBytes = runCatching {
                assets.open(pack.assetPath).use { it.readBytes() }
            }.onFailure { err ->
                runCatching { Log.w(TAG, "Skipping missing pack asset ${pack.assetPath}: ${err.message}") }
            }.getOrNull() ?: continue

            val runtimeSha = sha256Hex(rawBytes)
            val prefKey = "$KEY_PACK_SHA_PREFIX${pack.packId}"
            val storedSha = packsPrefs?.getString(prefKey, null)

            if (!forceSync && storedSha == runtimeSha) {
                continue
            }

            val rawJson = rawBytes.toString(Charsets.UTF_8)
            val parsedLessons = runCatching {
                lessonListAdapter.fromJson(rawJson)
            }.onFailure { err ->
                runCatching { Log.w(TAG, "Skipping malformed pack ${pack.packId}: ${err.message}") }
            }.getOrNull().orEmpty()

            if (parsedLessons.isEmpty()) continue

            val normalizedValid = parsedLessons
                .filter { lesson ->
                    lesson.id.isNotBlank() &&
                        lesson.title.isNotBlank() &&
                        lesson.module.isNotBlank() &&
                        lesson.tldr.isNotBlank()
                }
                .mapIndexed { idx, lesson ->
                    lesson.copy(
                        wave = lesson.wave.coerceIn(1, 3),
                        cognitiveLoad = lesson.cognitiveLoad.coerceIn(1, 3),
                        orderIndex = if (lesson.orderIndex == 0) 100 + idx else lesson.orderIndex,
                        xpReward = lesson.xpReward.coerceAtLeast(5),
                        exerciseType = lesson.exerciseType.ifBlank { ExerciseTypes.SCENARIO_CHOICE },
                        isCustom = false
                    )
                }

            if (normalizedValid.isEmpty()) continue

            val entities = normalizedValid.map { it.toEntity() }
            runCatching {
                database.withTransaction {
                    entities.forEach { entity ->
                        lessonDao.safeUpsertSystemLesson(
                            id = entity.id,
                            title = entity.title,
                            module = entity.module,
                            wave = entity.wave,
                            orderIndex = entity.orderIndex,
                            fatigueFriendly = entity.fatigueFriendly,
                            cognitiveLoad = entity.cognitiveLoad,
                            payloadJson = entity.payloadJson
                        )
                    }
                    localRag.upsertLessonChunksInCurrentTransaction(normalizedValid)
                }
            }.onSuccess {
                // Persist runtime SHA ONLY after the Room transaction commits cleanly.
                packsPrefs?.edit()?.putString(prefKey, runtimeSha)?.commit()
            }.onFailure { err ->
                runCatching { Log.e(TAG, "Transaction failed for pack ${pack.packId}: ${err.message}") }
            }
        }
    }

    private fun loadManifestPacks(assets: AssetManager): List<ContentPackMeta> {
        val manifestJson = runCatching {
            assets.open(PACKS_MANIFEST_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()

        val manifestPacks = manifestJson?.let { raw ->
            runCatching { packsManifestAdapter.fromJson(raw)?.packs }.getOrNull()
        }.orEmpty()

        return if (manifestPacks.isNotEmpty()) {
            manifestPacks
        } else {
            listOf(
                ContentPackMeta(
                    packId = "pack_wave1_ua",
                    assetPath = BUNDLED_UA_LESSONS_ASSET,
                    packVersion = 2,
                    schemaVersion = 21,
                    unlockPolicy = "always"
                )
            )
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = StringBuilder(digest.size * 2)
        for (b in digest) {
            hex.append(String.format("%02x", b))
        }
        return hex.toString()
    }

    suspend fun reconcileStreakForToday(nowMillis: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        val today = currentEpochDay(nowMillis)
        val existing = streakDao.getStreakStateOnce()
        if (existing == null) {
            streakDao.upsertStreakState(defaultStreakEntity(today))
            return@withContext
        }

        if (existing.todayEpochDay == today) return@withContext

        // Guard against clock rollback or future backup dates
        if (existing.todayEpochDay > today) {
            val clampedLastActive = existing.lastActiveEpochDay?.coerceAtMost(today)
            streakDao.upsertStreakState(
                existing.copy(
                    todayEpochDay = today,
                    lastActiveEpochDay = clampedLastActive
                )
            )
            return@withContext
        }

        val lastActive = existing.lastActiveEpochDay?.coerceAtMost(today)
        val updated = if (lastActive == null || existing.currentStreak == 0) {
            existing.copy(
                completedTodayCount = 0,
                newCardsCompletedToday = 0,
                todayEpochDay = today,
                freezeUsedRecently = false
            )
        } else {
            val daysGap = (today - lastActive).coerceAtLeast(0L)
            when {
                daysGap <= 1L -> existing.copy(
                    completedTodayCount = 0,
                    newCardsCompletedToday = 0,
                    todayEpochDay = today,
                    freezeUsedRecently = false
                )
                else -> {
                    val missedDays = (daysGap - 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    if (missedDays <= existing.graceDaysRemaining) {
                        existing.copy(
                            graceDaysRemaining = (existing.graceDaysRemaining - missedDays).coerceAtLeast(0),
                            lastActiveEpochDay = today - 1L,
                            completedTodayCount = 0,
                            newCardsCompletedToday = 0,
                            todayEpochDay = today,
                            freezeUsedRecently = true
                        )
                    } else {
                        existing.copy(
                            currentStreak = 0,
                            graceDaysRemaining = existing.maxGraceDays.coerceAtLeast(1),
                            completedTodayCount = 0,
                            newCardsCompletedToday = 0,
                            todayEpochDay = today,
                            freezeUsedRecently = false
                        )
                    }
                }
            }
        }
        streakDao.upsertStreakState(updated)
    }

    suspend fun recordLessonOutcome(
        lessonId: String,
        remembered: Boolean,
        answerCorrect: Boolean
    ) = withContext(Dispatchers.IO) {
        val rating = if (remembered) FsrsRating.GOOD else FsrsRating.AGAIN
        val lesson = lessonDao.getLessonById(lessonId)?.let { entity ->
            runCatching { lessonAdapter.fromJson(entity.payloadJson) }.getOrNull()
        }
        recordFsrsReview(
            lessonId = lessonId,
            wave = lesson?.wave ?: 1,
            xpReward = lesson?.xpReward ?: 25,
            rating = rating,
            answerCorrect = answerCorrect,
            exerciseType = lesson?.exerciseType ?: ExerciseTypes.SCENARIO_CHOICE,
            module = lesson?.module
        )
    }

    suspend fun recordFsrsReview(
        lessonId: String,
        wave: Int,
        xpReward: Int,
        rating: FsrsRating,
        answerCorrect: Boolean,
        exerciseType: String = ExerciseTypes.SCENARIO_CHOICE,
        module: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Int = withContext(Dispatchers.IO) {
        reconcileStreakForToday(nowMillis)
        val existingEntity = progressDao.getProgressById(lessonId)
        val existingDomain = existingEntity?.toDomain()
        val wasNewCard = existingDomain == null ||
            existingDomain.fsrsState == FsrsCardState.NEW ||
            existingDomain.status == LessonStatus.NEW

        val outcome = fsrsScheduler.schedule(
            current = existingDomain,
            rating = rating,
            wave = wave,
            nowMillis = nowMillis
        )

        progressDao.upsertProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                status = outcome.status.name,
                repetitions = outcome.reps,
                intervalDays = outcome.intervalDays,
                lastReviewedAt = nowMillis,
                nextReviewAt = outcome.nextReviewAt,
                lastAnswerCorrect = answerCorrect,
                stability = outcome.stability,
                difficulty = outcome.difficulty,
                reps = outcome.reps,
                lapses = outcome.lapses,
                fsrsState = outcome.fsrsState.name,
                isLeech = outcome.isLeech,
                bossRewardClaimed = existingEntity?.bossRewardClaimed ?: false
            )
        )

        val isBossAudit = exerciseType == ExerciseTypes.BOSS_AUDIT || xpReward >= 100
        val baseXp = if (isBossAudit) 30 else xpReward.coerceAtLeast(5)
        val earnedXp = when (rating) {
            FsrsRating.AGAIN -> 5
            FsrsRating.HARD -> (baseXp * 0.8).toInt().coerceAtLeast(10)
            FsrsRating.GOOD -> baseXp
            FsrsRating.EASY -> baseXp + 5
        }

        val today = currentEpochDay(nowMillis)
        val currentStreakEntity = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)

        val alreadyActiveToday = currentStreakEntity.lastActiveEpochDay == today
        val updatedStreak = if (alreadyActiveToday) {
            currentStreakEntity.currentStreak.coerceAtLeast(1)
        } else {
            currentStreakEntity.currentStreak + 1
        }
        val updatedBest = maxOf(currentStreakEntity.bestStreak, updatedStreak)
        val rechargedGrace = if (!alreadyActiveToday && updatedStreak > 0 && updatedStreak % 5 == 0) {
            (currentStreakEntity.graceDaysRemaining + 1).coerceAtMost(currentStreakEntity.maxGraceDays)
        } else {
            currentStreakEntity.graceDaysRemaining
        }

        streakDao.upsertStreakState(
            currentStreakEntity.copy(
                currentStreak = updatedStreak,
                bestStreak = updatedBest,
                graceDaysRemaining = rechargedGrace,
                lastActiveEpochDay = today,
                completedTodayCount = currentStreakEntity.completedTodayCount + 1,
                newCardsCompletedToday = currentStreakEntity.newCardsCompletedToday + if (wasNewCard) 1 else 0,
                totalXp = currentStreakEntity.totalXp + earnedXp,
                todayEpochDay = today,
                freezeUsedRecently = false,
                lastCompletedModule = module ?: currentStreakEntity.lastCompletedModule
            )
        )
        earnedXp
    }

    suspend fun toggleRedFlag(flagKey: String) = withContext(Dispatchers.IO) {
        if (checkedRedFlagDao.exists(flagKey)) {
            checkedRedFlagDao.deleteFlag(flagKey)
        } else {
            checkedRedFlagDao.insertFlag(CheckedRedFlagEntity(flagKey))
        }
    }

    suspend fun updateDailyNewCardLimit(limit: Int) = withContext(Dispatchers.IO) {
        reconcileStreakForToday()
        val today = currentEpochDay()
        val current = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)
        streakDao.upsertStreakState(
            current.copy(dailyNewCardLimit = limit.coerceIn(1, 5))
        )
    }

    suspend fun setBacklogModeEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        reconcileStreakForToday()
        val today = currentEpochDay()
        val current = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)
        streakDao.upsertStreakState(
            current.copy(backlogModeEnabled = enabled)
        )
    }

    suspend fun claimBossAuditBonus(lessonId: String): Boolean = withContext(Dispatchers.IO) {
        reconcileStreakForToday()
        val existingProgress = progressDao.getProgressById(lessonId)
        if (existingProgress?.bossRewardClaimed == true) {
            return@withContext false
        }

        val updatedProgress = existingProgress?.copy(bossRewardClaimed = true)
            ?: LessonProgressEntity(
                lessonId = lessonId,
                status = LessonStatus.NEW.name,
                repetitions = 0,
                intervalDays = 0,
                lastReviewedAt = null,
                nextReviewAt = null,
                lastAnswerCorrect = null,
                bossRewardClaimed = true
            )
        progressDao.upsertProgress(updatedProgress)

        val today = currentEpochDay()
        val current = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)
        val newGrace = (current.graceDaysRemaining + 1).coerceAtMost(current.maxGraceDays)
        streakDao.upsertStreakState(
            current.copy(
                totalXp = current.totalXp + 150,
                graceDaysRemaining = newGrace
            )
        )
        true
    }

    suspend fun awardLabXp(
        missionId: String,
        xp: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        val currentCompleted = if (labsPrefs != null) {
            readCompletedLabMissions()
        } else {
            _completedLabMissionsFlow.value
        }
        if (missionId in currentCompleted) {
            return@withContext false
        }

        val updatedCompleted = HashSet(currentCompleted).apply { add(missionId) }
        labsPrefs?.edit()?.putStringSet(KEY_COMPLETED_LAB_MISSIONS, updatedCompleted)?.apply()
        _completedLabMissionsFlow.value = updatedCompleted.toSet()

        reconcileStreakForToday(nowMillis)
        val today = currentEpochDay(nowMillis)
        val currentStreakEntity = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)

        val alreadyActiveToday = currentStreakEntity.lastActiveEpochDay == today
        val updatedStreak = if (alreadyActiveToday) {
            currentStreakEntity.currentStreak.coerceAtLeast(1)
        } else {
            currentStreakEntity.currentStreak + 1
        }
        val updatedBest = maxOf(currentStreakEntity.bestStreak, updatedStreak)
        val rechargedGrace = if (!alreadyActiveToday && updatedStreak > 0 && updatedStreak % 5 == 0) {
            (currentStreakEntity.graceDaysRemaining + 1).coerceAtMost(currentStreakEntity.maxGraceDays)
        } else {
            currentStreakEntity.graceDaysRemaining
        }

        streakDao.upsertStreakState(
            currentStreakEntity.copy(
                currentStreak = updatedStreak,
                bestStreak = updatedBest,
                graceDaysRemaining = rechargedGrace,
                lastActiveEpochDay = today,
                totalXp = currentStreakEntity.totalXp + xp.coerceAtLeast(0),
                todayEpochDay = today,
                freezeUsedRecently = false
            )
        )
        true
    }

    suspend fun recordTrackExerciseProgress(
        exerciseId: String,
        trackId: String,
        stage: String,
        completed: Boolean,
        attempts: Int,
        hintsUsed: Int,
        bestCode: String?,
        xpReward: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = trackProgressDao.getById(exerciseId)
        val firstCompletion = completed && existing?.completed != true
        trackProgressDao.upsertProgress(
            TrackExerciseProgressEntity(
                exerciseId = exerciseId,
                trackId = trackId,
                stage = stage,
                completed = completed || existing?.completed == true,
                attempts = (existing?.attempts ?: 0) + attempts.coerceAtLeast(1),
                hintsUsed = (existing?.hintsUsed ?: 0) + hintsUsed.coerceAtLeast(0),
                bestCode = bestCode ?: existing?.bestCode,
                completedAt = if (completed) (existing?.completedAt ?: nowMillis) else existing?.completedAt
            )
        )
        if (firstCompletion && xpReward > 0) {
            awardDirectXp(xpReward, nowMillis)
        }
        firstCompletion
    }

    suspend fun findSimilarLessonTitle(candidateTitle: String): String? = withContext(Dispatchers.IO) {
        val trimmed = candidateTitle.trim()
        if (trimmed.length < 4) return@withContext null
        val normalizedCandidate = trimmed.lowercase()
        val exactMatch = lessonDao.getAllLessonsOnce().firstOrNull { entity ->
            entity.title.trim().equals(trimmed, ignoreCase = true) ||
                entity.title.lowercase().contains(normalizedCandidate) ||
                normalizedCandidate.contains(entity.title.lowercase())
        }
        if (exactMatch != null) return@withContext exactMatch.title

        val ragHits = localRag.searchTopChunks(trimmed, limit = 1)
        val topHit = ragHits.firstOrNull() ?: return@withContext null
        // Require at least 2 shared meaningful normalized words (strips Ukrainian guillemets/punctuation)
        val wordSplit = Regex("[^\\p{L}\\p{N}]+")
        val candidateWords = normalizedCandidate.split(wordSplit).filter { it.length >= 3 }.toSet()
        val hitWords = topHit.title.lowercase().split(wordSplit).filter { it.length >= 3 }.toSet()
        if (candidateWords.intersect(hitWords).size >= 2) topHit.title else null
    }

    suspend fun saveMentorCardAsFsrsLesson(
        messageId: Long,
        card: OneTapFsrsCardDto,
        eli5: Eli5Dto,
        nowMillis: Long = System.currentTimeMillis()
    ): String = withContext(Dispatchers.IO) {
        val lessonId = "mentor_card_$nowMillis"
        val cleanKeyPoints = card.keyPoints
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(3)
            .ifEmpty { listOf("Перевірити ключову умову у джерелі даних") }

        val lesson = Lesson(
            id = lessonId,
            title = card.title.ifBlank { "Нотатка ШІ-ментора" }.take(80),
            module = card.module.ifBlank { "ШІ-Ментор" },
            wave = 1,
            orderIndex = 900,
            fatigueFriendly = true,
            cognitiveLoad = 2,
            tags = listOf("ШІ-Ментор", card.module.ifBlank { "Практика" }).distinct(),
            tldr = eli5.oneRule.ifBlank { card.idealAnswer }.take(220),
            plainExplanation = card.idealAnswer,
            numericExample = eli5.story,
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "Пастка з розбору ШІ-ментора",
                mistakeDescription = card.redFlag.ifBlank { "Звіряй контрольні підсумки після кожної трансформації." },
                redFlags = listOf(
                    card.redFlag.ifBlank { "Перевір контрольні суми до і після запиту" },
                    "Переконайся у відсутності прихованих дублікатів та NULL"
                ),
                verificationPrompt = card.verificationPrompt.ifBlank {
                    "Перевір цей розрахунок за правилом: ${eli5.oneRule}"
                }
            ),
            isCustom = true,
            eli5 = Eli5Block(
                analogyTitle = eli5.analogyTitle.ifBlank { card.title },
                story = eli5.story.ifBlank { card.idealAnswer },
                oneRule = eli5.oneRule.ifBlank { card.idealAnswer }
            ),
            xpReward = 25,
            exerciseType = ExerciseTypes.SCENARIO_CHOICE,
            freeRecall = FreeRecallChallenge(
                question = card.question.ifBlank { "Поясни головне правило теми: ${card.title}" },
                idealAnswer = card.idealAnswer.ifBlank { eli5.oneRule },
                keyPoints = cleanKeyPoints
            )
        )

        lessonDao.upsertLessons(listOf(lesson.toEntity()))
        localRag.indexLesson(lesson)
        if (messageId > 0L) {
            mentorMessageDao.updateSavedLessonId(messageId, lessonId)
        }
        awardDirectXp(10, nowMillis)
        lessonId
    }

    private suspend fun awardDirectXp(xp: Int, nowMillis: Long) {
        reconcileStreakForToday(nowMillis)
        val today = currentEpochDay(nowMillis)
        val current = streakDao.getStreakStateOnce() ?: defaultStreakEntity(today)
        streakDao.upsertStreakState(
            current.copy(
                totalXp = current.totalXp + xp.coerceAtLeast(0),
                todayEpochDay = today
            )
        )
    }

    suspend fun importFromJson(rawJson: String): ImportResult = withContext(Dispatchers.IO) {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return@withContext ImportResult(errorMessage = "Поле JSON порожнє. Встав масив уроків або вибери файл.")
        }

        // 1. Try parsing as array of Lesson (supports both v1 and v2.1 schemas; unknown keys ignored)
        if (trimmed.startsWith("[")) {
            val parsedList = runCatching { lessonListAdapter.fromJson(trimmed) }.getOrNull()
            if (parsedList != null) {
                return@withContext validateAndSaveLessons(parsedList)
            }
            return@withContext ImportResult(
                errorMessage = "Не вдалося розібрати масив уроків. Перевір синтаксис JSON та обов'язкові поля (id, title, module, tldr, ai_agent_audit)."
            )
        }

        // 2. Try parsing as FinDataBackup (v1 or v2.1)
        val parsedBackup = runCatching { backupAdapter.fromJson(trimmed) }.getOrNull()
        if (parsedBackup != null &&
            (parsedBackup.userProgress.isNotEmpty() ||
                parsedBackup.customLessons.isNotEmpty() ||
                parsedBackup.checkedRedFlags.isNotEmpty() ||
                parsedBackup.completedLabMissions.isNotEmpty() ||
                parsedBackup.blitzHighScore > 0 ||
                parsedBackup.exportedAt > 0L)
        ) {
            val customCount = if (parsedBackup.customLessons.isNotEmpty()) {
                val res = validateAndSaveLessons(parsedBackup.customLessons)
                if (res.errorMessage != null) return@withContext res
                res.lessonsAdded
            } else 0

            val validProgress = parsedBackup.userProgress.filter { it.lessonId.isNotBlank() }
            if (validProgress.isNotEmpty()) {
                progressDao.upsertAllProgress(validProgress.map { it.toEntity() })
            }
            val validFlags = parsedBackup.checkedRedFlags.filter { it.isNotBlank() }
            if (validFlags.isNotEmpty()) {
                checkedRedFlagDao.insertAllFlags(validFlags.map { CheckedRedFlagEntity(it) })
            }
            val validMissions = parsedBackup.completedLabMissions.filter { it.isNotBlank() }
            if (validMissions.isNotEmpty()) {
                val currentCompleted = if (labsPrefs != null) readCompletedLabMissions() else _completedLabMissionsFlow.value
                val mergedCompleted = (currentCompleted + validMissions).toSet()
                labsPrefs?.edit()?.putStringSet(KEY_COMPLETED_LAB_MISSIONS, mergedCompleted)?.apply()
                _completedLabMissionsFlow.value = mergedCompleted
            }
            if (parsedBackup.blitzHighScore > 0) {
                saveBlitzHighScoreIfHigher(parsedBackup.blitzHighScore.coerceAtLeast(0))
            }
            streakDao.upsertStreakState(parsedBackup.streakState.toEntity())
            reconcileStreakForToday()
            return@withContext ImportResult(
                lessonsAdded = customCount,
                progressRestored = validProgress.size
            )
        }

        // 3. Try parsing as single Lesson object
        val singleLesson = runCatching { lessonAdapter.fromJson(trimmed) }.getOrNull()
        if (singleLesson != null && singleLesson.id.isNotBlank() && singleLesson.title.isNotBlank()) {
            return@withContext validateAndSaveLessons(listOf(singleLesson))
        }

        ImportResult(
            errorMessage = "Невідомий формат JSON. Очікується масив уроків [ { ... } ], один урок або файл бекапу FinData Gym."
        )
    }

    private suspend fun validateAndSaveLessons(lessons: List<Lesson>): ImportResult {
        if (lessons.isEmpty()) {
            return ImportResult(errorMessage = "У JSON немає жодного уроку.")
        }
        val duplicateIds = lessons.groupBy { it.id.trim() }.filter { it.key.isNotEmpty() && it.value.size > 1 }.keys
        if (duplicateIds.isNotEmpty()) {
            return ImportResult(
                errorMessage = "У масиві JSON виявлено дублікати ID уроків: ${duplicateIds.joinToString(", ")}."
            )
        }
        val invalid = lessons.firstOrNull { lesson ->
            val opts = lesson.scenarioQuestion.options
            val hasValidScenario = lesson.scenarioQuestion.prompt.isNotBlank() &&
                opts.size >= 2 &&
                opts.any { it.isCorrect } &&
                opts.all { it.id.isNotBlank() && it.text.isNotBlank() } &&
                opts.map { it.id }.distinct().size == opts.size
            val hasMalformedScenario = opts.isNotEmpty() && !hasValidScenario

            val bugChallenge = lesson.bugHunterChallenge
            val hasValidBugHunter = bugChallenge != null &&
                bugChallenge.lines.isNotEmpty() &&
                bugChallenge.lines.any { it.isBug }
            val hasMalformedBugHunter = bugChallenge != null && !hasValidBugHunter

            val bossChallenge = lesson.bossAuditChallenge
            val hasValidBossAudit = bossChallenge != null &&
                bossChallenge.items.isNotEmpty() &&
                bossChallenge.items.any { it.isSabotage }
            val hasMalformedBossAudit = bossChallenge != null && !hasValidBossAudit

            val recall = lesson.freeRecall
            val hasValidFreeRecall = recall != null &&
                recall.question.isNotBlank() &&
                recall.idealAnswer.isNotBlank()
            val hasMalformedFreeRecall = recall != null && !hasValidFreeRecall

            val hasAnyValidExercise = hasValidScenario || hasValidBugHunter || hasValidBossAudit || hasValidFreeRecall

            lesson.id.isBlank() ||
                lesson.title.isBlank() ||
                lesson.module.isBlank() ||
                lesson.tldr.isBlank() ||
                hasMalformedScenario ||
                hasMalformedBugHunter ||
                hasMalformedBossAudit ||
                hasMalformedFreeRecall ||
                !hasAnyValidExercise
        }
        if (invalid != null) {
            return ImportResult(
                errorMessage = "Урок '${invalid.id.ifBlank { "без id" }}' неповний або містить некоректну вправу: потрібні id, title, module, tldr та коректно заповнена вправа (scenario_question з правильною відповіддю, bug_hunter_challenge з рядком is_bug=true, boss_audit_challenge з is_sabotage=true або free_recall)."
            )
        }
        val normalized = lessons.mapIndexed { idx, lesson ->
            val hasScenario = lesson.scenarioQuestion.options.size >= 2 && lesson.scenarioQuestion.options.any { it.isCorrect }
            val hasBug = lesson.bugHunterChallenge?.lines?.any { it.isBug } == true
            val hasBoss = lesson.bossAuditChallenge?.items?.any { it.isSabotage } == true
            val declaredType = lesson.exerciseType.ifBlank { ExerciseTypes.SCENARIO_CHOICE }
            val resolvedExerciseType = when {
                declaredType == ExerciseTypes.BUG_HUNTER && hasBug -> ExerciseTypes.BUG_HUNTER
                declaredType == ExerciseTypes.BOSS_AUDIT && hasBoss -> ExerciseTypes.BOSS_AUDIT
                (declaredType == ExerciseTypes.SCENARIO_CHOICE || declaredType == ExerciseTypes.QUICK_AUDIT_TF) && hasScenario -> declaredType
                hasBug -> ExerciseTypes.BUG_HUNTER
                hasBoss -> ExerciseTypes.BOSS_AUDIT
                hasScenario -> ExerciseTypes.SCENARIO_CHOICE
                else -> declaredType
            }

            lesson.copy(
                wave = lesson.wave.coerceIn(1, 3),
                cognitiveLoad = lesson.cognitiveLoad.coerceIn(1, 3),
                orderIndex = if (lesson.orderIndex == 0) 100 + idx else lesson.orderIndex,
                xpReward = lesson.xpReward.coerceAtLeast(5),
                exerciseType = resolvedExerciseType,
                isCustom = true
            )
        }
        lessonDao.upsertLessons(normalized.map { it.toEntity() })
        localRag.upsertLessonChunks(normalized)
        return ImportResult(lessonsAdded = normalized.size)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val allLessons = lessonDao.getAllLessonsOnce()
            .filter { it.isCustom }
            .mapNotNull { runCatching { lessonAdapter.fromJson(it.payloadJson) }.getOrNull() }
        val allProgress = progressDao.getAllProgressOnce().map { it.toDomain() }
        val streak = streakDao.getStreakStateOnce()?.toDomain()
            ?: StreakState(todayEpochDay = currentEpochDay())
        val checkedFlags = checkedRedFlagDao.getAllFlagKeysOnce()
        val completedMissions = (if (labsPrefs != null) readCompletedLabMissions() else _completedLabMissionsFlow.value).sorted()
        val highScore = if (labsPrefs != null) readBlitzHighScore() else _blitzHighScoreFlow.value

        val backup = FinDataBackup(
            schemaVersion = 2,
            exportedAt = System.currentTimeMillis(),
            streakState = streak,
            userProgress = allProgress,
            customLessons = allLessons,
            checkedRedFlags = checkedFlags,
            completedLabMissions = completedMissions,
            blitzHighScore = highScore
        )
        backupAdapter.toJson(backup)
    }

    private fun defaultStreakEntity(today: Long): StreakStateEntity = StreakStateEntity(
        id = 1,
        currentStreak = 0,
        bestStreak = 0,
        graceDaysRemaining = 2,
        maxGraceDays = 2,
        lastActiveEpochDay = null,
        completedTodayCount = 0,
        dailyGoal = 2,
        todayEpochDay = today,
        freezeUsedRecently = false,
        totalXp = 0,
        dailyNewCardLimit = 3,
        newCardsCompletedToday = 0,
        backlogModeEnabled = false,
        lastCompletedModule = null
    )

    private fun Lesson.toEntity(): LessonEntity = LessonEntity(
        id = id,
        title = title,
        module = module,
        wave = wave,
        orderIndex = orderIndex,
        fatigueFriendly = fatigueFriendly,
        cognitiveLoad = cognitiveLoad,
        isCustom = isCustom,
        payloadJson = lessonAdapter.toJson(this)
    )

    private fun LessonProgressEntity.toDomain(): LessonProgress = LessonProgress(
        lessonId = lessonId,
        status = runCatching { LessonStatus.valueOf(status) }.getOrDefault(LessonStatus.NEW),
        repetitions = maxOf(repetitions, reps).coerceAtLeast(0),
        intervalDays = intervalDays.coerceAtLeast(0),
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastAnswerCorrect = lastAnswerCorrect,
        stability = if (stability.isFinite() && stability >= 0.0) stability else 0.0,
        difficulty = if (difficulty.isFinite()) difficulty.coerceIn(0.0, 10.0) else 0.0,
        reps = maxOf(reps, repetitions).coerceAtLeast(0),
        lapses = lapses.coerceAtLeast(0),
        fsrsState = runCatching { FsrsCardState.valueOf(fsrsState) }.getOrDefault(FsrsCardState.NEW),
        isLeech = isLeech,
        bossRewardClaimed = bossRewardClaimed
    )

    private fun LessonProgress.toEntity(): LessonProgressEntity {
        val syncedReps = maxOf(reps, repetitions).coerceAtLeast(0)
        val safeStability = if (stability.isFinite() && stability >= 0.0) stability else 0.0
        val safeDifficulty = if (difficulty.isFinite()) difficulty.coerceIn(0.0, 10.0) else 0.0
        return LessonProgressEntity(
            lessonId = lessonId,
            status = status.name,
            repetitions = syncedReps,
            intervalDays = intervalDays.coerceAtLeast(0),
            lastReviewedAt = lastReviewedAt,
            nextReviewAt = nextReviewAt,
            lastAnswerCorrect = lastAnswerCorrect,
            stability = safeStability,
            difficulty = safeDifficulty,
            reps = syncedReps,
            lapses = lapses.coerceAtLeast(0),
            fsrsState = fsrsState.name,
            isLeech = isLeech,
            bossRewardClaimed = bossRewardClaimed
        )
    }

    private fun StreakStateEntity.toDomain(): StreakState = StreakState(
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        graceDaysRemaining = graceDaysRemaining,
        maxGraceDays = maxGraceDays,
        lastActiveEpochDay = lastActiveEpochDay,
        completedTodayCount = completedTodayCount,
        dailyGoal = dailyGoal,
        todayEpochDay = todayEpochDay,
        freezeUsedRecently = freezeUsedRecently,
        totalXp = totalXp,
        dailyNewCardLimit = dailyNewCardLimit,
        newCardsCompletedToday = newCardsCompletedToday,
        backlogModeEnabled = backlogModeEnabled,
        lastCompletedModule = lastCompletedModule
    )

    private fun StreakState.toEntity(): StreakStateEntity {
        val safeStreak = currentStreak.coerceAtLeast(0)
        val safeBest = maxOf(bestStreak, safeStreak).coerceAtLeast(0)
        val safeMaxGrace = maxGraceDays.coerceIn(1, 5)
        val safeGrace = graceDaysRemaining.coerceIn(0, safeMaxGrace)
        return StreakStateEntity(
            id = 1,
            currentStreak = safeStreak,
            bestStreak = safeBest,
            graceDaysRemaining = safeGrace,
            maxGraceDays = safeMaxGrace,
            lastActiveEpochDay = lastActiveEpochDay,
            completedTodayCount = completedTodayCount.coerceAtLeast(0),
            dailyGoal = dailyGoal.coerceIn(1, 20),
            todayEpochDay = todayEpochDay,
            freezeUsedRecently = freezeUsedRecently,
            totalXp = totalXp.coerceAtLeast(0),
            dailyNewCardLimit = dailyNewCardLimit.coerceIn(1, 5),
            newCardsCompletedToday = newCardsCompletedToday.coerceAtLeast(0),
            backlogModeEnabled = backlogModeEnabled,
            lastCompletedModule = lastCompletedModule
        )
    }

    internal fun currentEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val shiftedLocal = Calendar.getInstance().apply {
            timeInMillis = nowMillis - TimeUnit.HOURS.toMillis(4)
        }
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                shiftedLocal.get(Calendar.YEAR),
                shiftedLocal.get(Calendar.MONTH),
                shiftedLocal.get(Calendar.DAY_OF_MONTH)
            )
        }
        return TimeUnit.MILLISECONDS.toDays(utcMidnight.timeInMillis)
    }

    companion object {
        private const val TAG = "FinDataRepository"
        const val PACKS_MANIFEST_ASSET = "packs_manifest.json"
        const val BUNDLED_UA_LESSONS_ASSET = "ua_lessons_v2.json"
        const val PACKS_PREFS_NAME = "findata_packs_prefs"
        private const val KEY_PACK_SHA_PREFIX = "pack_sha_"
        const val LABS_PREFS_NAME = "findata_labs_prefs"
        private const val KEY_COMPLETED_LAB_MISSIONS = "completed_lab_missions"
        const val KEY_BLITZ_HIGH_SCORE = "blitz_high_score"
    }
}
