package com.streak5.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object StreakCalculator {

    fun currentStreak(completedDays: Set<LocalDate>, today: LocalDate): Int {
        val start = when {
            today in completedDays -> today
            today.minusDays(1) in completedDays -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        var cursor = start
        while (cursor in completedDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun longestStreak(completedDays: Set<LocalDate>): Int {
        if (completedDays.isEmpty()) return 0
        val sorted = completedDays.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                run++
                if (run > best) best = run
            } else if (sorted[i] != sorted[i - 1]) {
                run = 1
            }
        }
        return best
    }

    /**
     * Returns 7 booleans ordered `[today - 6 .. today]`.
     */
    fun last7DaysStates(completedDays: Set<LocalDate>, today: LocalDate): List<Boolean> {
        return (6 downTo 0).map { offset ->
            today.minusDays(offset.toLong()) in completedDays
        }
    }

    /**
     * Returns completion rate in `[0f, 1f]` over the last 30 days inclusive of `today`,
     * clamping the denominator to days since `createdAt` (minimum 1, maximum 30).
     */
    fun completionRateLast30Days(
        completedDays: Set<LocalDate>,
        today: LocalDate,
        createdAt: LocalDate
    ): Float {
        val daysSinceCreation = (ChronoUnit.DAYS.between(createdAt, today) + 1L)
            .coerceIn(1L, 30L)
        val windowStart = today.minusDays(daysSinceCreation - 1L)
        val completedInWindow = completedDays.count { day ->
            !day.isBefore(windowStart) && !day.isAfter(today)
        }
        return (completedInWindow.toFloat() / daysSinceCreation.toFloat()).coerceIn(0f, 1f)
    }

    fun totalCompletions(completedDays: Set<LocalDate>): Int = completedDays.size
}
