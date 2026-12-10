package com.example.data.repository

import com.example.data.local.FinDataDatabase
import com.example.data.local.LessonEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.StreakStateEntity
import com.example.data.model.FinDataBackup
import com.example.data.model.ImportResult
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import com.example.data.model.StreakState
import com.example.data.seed.SeedLessons
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class FinDataRepository(
    private val database: FinDataDatabase
) {
    private val lessonDao = database.lessonDao()
    private val progressDao = database.progressDao()
    private val streakDao = database.streakDao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val lessonAdapter = moshi.adapter(Lesson::class.java)
    private val lessonListType = Types.newParameterizedType(List::class.java, Lesson::class.java)
    private val lessonListAdapter = moshi.adapter<List<Lesson>>(lessonListType)
    private val backupAdapter = moshi.adapter(FinDataBackup::class.java).indent("  ")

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

    suspend fun initializeIfNeeded() = withContext(Dispatchers.IO) {
        val seedEntities = SeedLessons.wave1Lessons.map { it.toEntity() }
        lessonDao.insertSeedLessons(seedEntities)
        reconcileStreakForToday()
    }

    suspend fun reconcileStreakForToday() = withContext(Dispatchers.IO) {
        val today = currentEpochDay()
        val existing = streakDao.getStreakStateOnce()
        if (existing == null) {
            streakDao.upsertStreakState(
                StreakStateEntity(
                    id = 1,
                    currentStreak = 0,
                    bestStreak = 0,
                    graceDaysRemaining = 2,
                    maxGraceDays = 2,
                    lastActiveEpochDay = null,
                    completedTodayCount = 0,
                    dailyGoal = 2,
                    todayEpochDay = today,
                    freezeUsedRecently = false
                )
            )
            return@withContext
        }

        if (existing.todayEpochDay == today) return@withContext

        val lastActive = existing.lastActiveEpochDay
        val updated = if (lastActive == null || existing.currentStreak == 0) {
            existing.copy(
                completedTodayCount = 0,
                todayEpochDay = today,
                freezeUsedRecently = false
            )
        } else {
            val daysGap = (today - lastActive).coerceAtLeast(0L)
            when {
                daysGap <= 1L -> existing.copy(
                    completedTodayCount = 0,
                    todayEpochDay = today,
                    freezeUsedRecently = false
                )
                else -> {
                    val missedDays = (daysGap - 1L).toInt()
                    if (missedDays <= existing.graceDaysRemaining) {
                        existing.copy(
                            graceDaysRemaining = (existing.graceDaysRemaining - missedDays).coerceAtLeast(0),
                            completedTodayCount = 0,
                            todayEpochDay = today,
                            freezeUsedRecently = true
                        )
                    } else {
                        existing.copy(
                            currentStreak = 0,
                            graceDaysRemaining = existing.maxGraceDays,
                            completedTodayCount = 0,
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
        reconcileStreakForToday()
        val now = System.currentTimeMillis()
        val existing = progressDao.getProgressById(lessonId)
        val newRepetitions: Int
        val newIntervalDays: Int
        val newStatus: LessonStatus

        if (remembered) {
            newRepetitions = (existing?.repetitions ?: 0) + 1
            newIntervalDays = when (newRepetitions) {
                1 -> 3
                2 -> 7
                else -> 14
            }
            newStatus = LessonStatus.MASTERED
        } else {
            newRepetitions = 0
            newIntervalDays = 1
            newStatus = LessonStatus.REVIEW
        }

        val nextReviewAt = now + TimeUnit.DAYS.toMillis(newIntervalDays.toLong())
        progressDao.upsertProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                status = newStatus.name,
                repetitions = newRepetitions,
                intervalDays = newIntervalDays,
                lastReviewedAt = now,
                nextReviewAt = nextReviewAt,
                lastAnswerCorrect = answerCorrect
            )
        )

        val today = currentEpochDay()
        val currentStreakEntity = streakDao.getStreakStateOnce()
            ?: StreakStateEntity(
                id = 1,
                currentStreak = 0,
                bestStreak = 0,
                graceDaysRemaining = 2,
                maxGraceDays = 2,
                lastActiveEpochDay = null,
                completedTodayCount = 0,
                dailyGoal = 2,
                todayEpochDay = today,
                freezeUsedRecently = false
            )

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
                todayEpochDay = today,
                freezeUsedRecently = false
            )
        )
    }

    suspend fun importFromJson(rawJson: String): ImportResult = withContext(Dispatchers.IO) {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return@withContext ImportResult(errorMessage = "Поле JSON порожнє. Встав масив уроків або вибери файл.")
        }

        // 1. Try parsing as array of Lesson
        if (trimmed.startsWith("[")) {
            val parsedList = runCatching { lessonListAdapter.fromJson(trimmed) }.getOrNull()
            if (parsedList != null) {
                return@withContext validateAndSaveLessons(parsedList)
            }
            return@withContext ImportResult(
                errorMessage = "Не вдалося розібрати масив уроків. Перевір синтаксис JSON та обов'язкові поля (id, title, module, tldr, ai_agent_audit, scenario_question)."
            )
        }

        // 2. Try parsing as FinDataBackup
        val parsedBackup = runCatching { backupAdapter.fromJson(trimmed) }.getOrNull()
        if (parsedBackup != null && (parsedBackup.userProgress.isNotEmpty() || parsedBackup.customLessons.isNotEmpty() || parsedBackup.exportedAt > 0L)) {
            val customCount = if (parsedBackup.customLessons.isNotEmpty()) {
                val res = validateAndSaveLessons(parsedBackup.customLessons)
                if (res.errorMessage != null) return@withContext res
                res.lessonsAdded
            } else 0

            if (parsedBackup.userProgress.isNotEmpty()) {
                progressDao.upsertAllProgress(parsedBackup.userProgress.map { it.toEntity() })
            }
            streakDao.upsertStreakState(parsedBackup.streakState.toEntity())
            return@withContext ImportResult(
                lessonsAdded = customCount,
                progressRestored = parsedBackup.userProgress.size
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
        val invalid = lessons.firstOrNull {
            it.id.isBlank() || it.title.isBlank() || it.module.isBlank() ||
                it.tldr.isBlank() || it.scenarioQuestion.options.size < 2
        }
        if (invalid != null) {
            return ImportResult(
                errorMessage = "Урок '${invalid.id.ifBlank { "без id" }}' неповний: потрібні id, title, module, tldr та щонайменше 2 варіанти відповіді."
            )
        }
        val normalized = lessons.mapIndexed { idx, lesson ->
            lesson.copy(
                wave = lesson.wave.coerceIn(1, 3),
                cognitiveLoad = lesson.cognitiveLoad.coerceIn(1, 3),
                orderIndex = if (lesson.orderIndex == 0) 100 + idx else lesson.orderIndex,
                isCustom = true
            )
        }
        lessonDao.upsertLessons(normalized.map { it.toEntity() })
        return ImportResult(lessonsAdded = normalized.size)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val allLessons = lessonDao.getAllLessonsOnce()
            .filter { it.isCustom }
            .mapNotNull { runCatching { lessonAdapter.fromJson(it.payloadJson) }.getOrNull() }
        val allProgress = progressDao.getAllProgressOnce().map { it.toDomain() }
        val streak = streakDao.getStreakStateOnce()?.toDomain()
            ?: StreakState(todayEpochDay = currentEpochDay())

        val backup = FinDataBackup(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            streakState = streak,
            userProgress = allProgress,
            customLessons = allLessons
        )
        backupAdapter.toJson(backup)
    }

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
        repetitions = repetitions,
        intervalDays = intervalDays,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastAnswerCorrect = lastAnswerCorrect
    )

    private fun LessonProgress.toEntity(): LessonProgressEntity = LessonProgressEntity(
        lessonId = lessonId,
        status = status.name,
        repetitions = repetitions,
        intervalDays = intervalDays,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastAnswerCorrect = lastAnswerCorrect
    )

    private fun StreakStateEntity.toDomain(): StreakState = StreakState(
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        graceDaysRemaining = graceDaysRemaining,
        maxGraceDays = maxGraceDays,
        lastActiveEpochDay = lastActiveEpochDay,
        completedTodayCount = completedTodayCount,
        dailyGoal = dailyGoal,
        todayEpochDay = todayEpochDay,
        freezeUsedRecently = freezeUsedRecently
    )

    private fun StreakState.toEntity(): StreakStateEntity = StreakStateEntity(
        id = 1,
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        graceDaysRemaining = graceDaysRemaining,
        maxGraceDays = maxGraceDays,
        lastActiveEpochDay = lastActiveEpochDay,
        completedTodayCount = completedTodayCount,
        dailyGoal = dailyGoal,
        todayEpochDay = todayEpochDay,
        freezeUsedRecently = freezeUsedRecently
    )

    private fun currentEpochDay(): Long {
        return TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
    }
}
