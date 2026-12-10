package com.example.data.fsrs

import com.example.data.model.FsrsCardState
import com.example.data.model.FsrsRating
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import java.util.concurrent.TimeUnit
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Standalone FSRS-6 (Free Spaced Repetition Scheduler v6) DSR implementation.
 *
 * Uses official FSRS-6 21 default weights (w0..w20) with trainable decay w20,
 * linear damping + mean reversion for Difficulty, same-day short-term stability,
 * and wave-specific desired retention (0.90 for Wave 1, 0.87 for Waves 2-3).
 */
class FsrsScheduler(
    private val w: DoubleArray = DEFAULT_WEIGHTS,
    private val maximumIntervalDays: Int = 36_500
) {
    init {
        require(w.size == 21) { "FSRS-6 requires exactly 21 parameters" }
    }

    private val decay: Double = -w[20]
    private val factor: Double = 0.9.pow(1.0 / decay) - 1.0

    data class FsrsScheduleOutcome(
        val stability: Double,
        val difficulty: Double,
        val reps: Int,
        val lapses: Int,
        val fsrsState: FsrsCardState,
        val status: LessonStatus,
        val intervalDays: Int,
        val nextReviewAt: Long,
        val isLeech: Boolean,
        val retrievabilityAtReview: Double
    )

    fun desiredRetentionForWave(wave: Int): Double = if (wave <= 1) 0.90 else 0.87

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (!stability.isFinite() || stability <= 0.0) return 0.0
        val safeElapsed = if (elapsedDays.isFinite()) elapsedDays.coerceAtLeast(0.0) else 0.0
        val raw = (1.0 + factor * safeElapsed / stability).pow(decay)
        return if (raw.isFinite()) raw.coerceIn(0.0, 1.0) else 0.0
    }

    fun nextIntervalDays(stability: Double, desiredRetention: Double): Int {
        val safeS = if (stability.isFinite()) stability.coerceAtLeast(0.1) else 0.1
        val safeRetention = if (desiredRetention.isFinite()) desiredRetention.coerceIn(0.70, 0.99) else 0.90
        val rawInterval = (safeS / factor) * (safeRetention.pow(1.0 / decay) - 1.0)
        if (!rawInterval.isFinite()) return 1
        return rawInterval.roundToInt().coerceIn(1, maximumIntervalDays)
    }

    fun previewIntervals(
        current: LessonProgress?,
        wave: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<FsrsRating, Int> {
        return FsrsRating.entries.associateWith { rating ->
            schedule(current, rating, wave, nowMillis).intervalDays
        }
    }

    fun schedule(
        current: LessonProgress?,
        rating: FsrsRating,
        wave: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): FsrsScheduleOutcome {
        val desiredRetention = desiredRetentionForWave(wave)
        val isNewCard = current == null ||
            current.fsrsState == FsrsCardState.NEW ||
            !current.stability.isFinite() ||
            current.stability <= 0.0

        if (isNewCard) {
            val initS = initStability(rating)
            val initD = initDifficulty(rating)
            val newReps = (current?.reps?.coerceAtLeast(0) ?: 0) + 1
            val existingLapses = current?.lapses?.coerceAtLeast(0) ?: 0
            val isLeech = when (rating) {
                FsrsRating.GOOD, FsrsRating.EASY -> false
                FsrsRating.HARD -> current?.isLeech == true
                FsrsRating.AGAIN -> existingLapses >= LEECH_LAPSE_THRESHOLD
            }

            val goodInitInterval = nextIntervalDays(initStability(FsrsRating.GOOD), desiredRetention).coerceAtLeast(1)
            val (nextState, nextStatus, intervalDays) = when (rating) {
                FsrsRating.AGAIN -> Triple(
                    FsrsCardState.LEARNING,
                    LessonStatus.REVIEW,
                    1
                )
                FsrsRating.HARD -> Triple(
                    FsrsCardState.LEARNING,
                    LessonStatus.MASTERED,
                    nextIntervalDays(initS, desiredRetention).coerceAtLeast(1)
                )
                FsrsRating.GOOD -> Triple(
                    FsrsCardState.REVIEW,
                    LessonStatus.MASTERED,
                    goodInitInterval
                )
                FsrsRating.EASY -> Triple(
                    FsrsCardState.REVIEW,
                    LessonStatus.MASTERED,
                    max(goodInitInterval + 1, nextIntervalDays(initS, desiredRetention)).coerceAtMost(maximumIntervalDays)
                )
            }

            return FsrsScheduleOutcome(
                stability = initS,
                difficulty = initD,
                reps = newReps,
                lapses = existingLapses,
                fsrsState = nextState,
                status = nextStatus,
                intervalDays = intervalDays,
                nextReviewAt = nowMillis + TimeUnit.DAYS.toMillis(intervalDays.toLong()),
                isLeech = isLeech,
                retrievabilityAtReview = 1.0
            )
        }

        val lastReviewedAt = current.lastReviewedAt ?: nowMillis
        val elapsedMillis = (nowMillis - lastReviewedAt).coerceAtLeast(0L)
        val elapsedDays = elapsedMillis.toDouble() / DAY_MILLIS.toDouble()
        val isSameDayReview = elapsedDays < 1.0

        val currentS = if (current.stability.isFinite()) current.stability.coerceAtLeast(0.1) else 0.1
        val currentD = if (current.difficulty.isFinite()) current.difficulty.coerceIn(1.0, 10.0) else 5.0
        val currentR = retrievability(elapsedDays, currentS)

        val newD = nextDifficulty(currentD, rating)
        val newS = when {
            isSameDayReview -> shortTermStability(currentS, rating)
            rating == FsrsRating.AGAIN -> nextForgetStability(newD, currentS, currentR)
            else -> nextRecallStability(newD, currentS, currentR, rating)
        }

        val safeReps = current.reps.coerceAtLeast(0)
        val safeLapses = current.lapses.coerceAtLeast(0)
        val newReps = safeReps + 1
        val newLapses = if (rating == FsrsRating.AGAIN) safeLapses + 1 else safeLapses
        val isLeech = when (rating) {
            FsrsRating.GOOD, FsrsRating.EASY -> false
            FsrsRating.HARD -> current.isLeech
            FsrsRating.AGAIN -> newLapses >= LEECH_LAPSE_THRESHOLD
        }

        val nextState = when (rating) {
            FsrsRating.AGAIN -> FsrsCardState.RELEARNING
            FsrsRating.HARD, FsrsRating.GOOD, FsrsRating.EASY -> FsrsCardState.REVIEW
        }
        val nextStatus = when (rating) {
            FsrsRating.AGAIN -> LessonStatus.REVIEW
            FsrsRating.HARD, FsrsRating.GOOD, FsrsRating.EASY -> LessonStatus.MASTERED
        }

        val rawInterval = nextIntervalDays(newS, desiredRetention)
        val goodReferenceS = if (isSameDayReview) {
            shortTermStability(currentS, FsrsRating.GOOD)
        } else {
            nextRecallStability(nextDifficulty(currentD, FsrsRating.GOOD), currentS, currentR, FsrsRating.GOOD)
        }
        val goodInterval = nextIntervalDays(goodReferenceS, desiredRetention).coerceAtLeast(1)

        val intervalDays = when (rating) {
            FsrsRating.AGAIN -> 1
            FsrsRating.HARD -> rawInterval.coerceIn(1, goodInterval)
            FsrsRating.GOOD -> goodInterval
            FsrsRating.EASY -> max(rawInterval, goodInterval + 1).coerceAtMost(maximumIntervalDays)
        }

        return FsrsScheduleOutcome(
            stability = newS,
            difficulty = newD,
            reps = newReps,
            lapses = newLapses,
            fsrsState = nextState,
            status = nextStatus,
            intervalDays = intervalDays,
            nextReviewAt = nowMillis + TimeUnit.DAYS.toMillis(intervalDays.toLong()),
            isLeech = isLeech,
            retrievabilityAtReview = currentR
        )
    }

    private fun initStability(rating: FsrsRating): Double {
        return w[rating.grade - 1].coerceAtLeast(0.1)
    }

    private fun initDifficulty(rating: FsrsRating): Double {
        val raw = w[4] - exp(w[5] * (rating.grade - 1)) + 1.0
        return raw.coerceIn(1.0, 10.0)
    }

    private fun nextDifficulty(currentD: Double, rating: FsrsRating): Double {
        val deltaD = -w[6] * (rating.grade - 3)
        val dampedD = currentD + deltaD * (10.0 - currentD) / 9.0
        val meanReverted = w[7] * initDifficulty(FsrsRating.EASY) + (1.0 - w[7]) * dampedD
        return meanReverted.coerceIn(1.0, 10.0)
    }

    private fun shortTermStability(currentS: Double, rating: FsrsRating): Double {
        val safeS = currentS.coerceAtLeast(0.1)
        var inc = exp(w[17] * (rating.grade - 3 + w[18])) * safeS.pow(-w[19])
        if (rating.grade >= FsrsRating.GOOD.grade) {
            inc = max(inc, 1.0)
        }
        return (safeS * inc).coerceAtLeast(0.1)
    }

    private fun nextRecallStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        rating: FsrsRating
    ): Double {
        val hardPenalty = if (rating == FsrsRating.HARD) w[15] else 1.0
        val easyBonus = if (rating == FsrsRating.EASY) w[16] else 1.0
        val growthFactor = exp(w[8]) *
            (11.0 - difficulty) *
            stability.pow(-w[9]) *
            (exp(w[10] * (1.0 - retrievability)) - 1.0) *
            hardPenalty *
            easyBonus
        return (stability * (1.0 + growthFactor)).coerceAtLeast(0.1)
    }

    private fun nextForgetStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double
    ): Double {
        val sForget = w[11] *
            difficulty.pow(-w[12]) *
            ((stability + 1.0).pow(w[13]) - 1.0) *
            exp(w[14] * (1.0 - retrievability))
        val sMin = stability / exp(w[17] * w[18])
        return min(sForget, sMin).coerceAtLeast(0.1)
    }

    companion object {
        const val LEECH_LAPSE_THRESHOLD = 4
        private val DAY_MILLIS = TimeUnit.DAYS.toMillis(1)

        // Official FSRS-6 default parameters (21 weights: w0..w20)
        val DEFAULT_WEIGHTS = doubleArrayOf(
            0.212, 1.2931, 2.3065, 8.2956,
            6.4133, 0.8334, 3.0194, 0.001,
            1.8722, 0.1666, 0.796, 1.4835,
            0.0614, 0.2629, 1.6483, 0.6014,
            1.8729, 0.5425, 0.0912, 0.0658,
            0.1542
        )
    }
}
