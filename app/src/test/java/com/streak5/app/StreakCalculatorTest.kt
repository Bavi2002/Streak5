package com.streak5.app

import com.streak5.app.domain.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 12, 30)

    @Test
    fun emptyHistory_returnsZerosAndAllFalseLast7() {
        val empty = emptySet<LocalDate>()
        assertEquals(0, StreakCalculator.currentStreak(empty, today))
        assertEquals(0, StreakCalculator.longestStreak(empty))
        assertEquals(List(7) { false }, StreakCalculator.last7DaysStates(empty, today))
        assertEquals(0f, StreakCalculator.completionRateLast30Days(empty, today, today.minusDays(10)), 0.0001f)
    }

    @Test
    fun todayDone_countsConsecutiveBackwardFromToday() {
        val days = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(3, StreakCalculator.currentStreak(days, today))
    }

    @Test
    fun onlyYesterdayDone_preservesActiveStreakBeforeMidnight() {
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, StreakCalculator.currentStreak(days, today))
    }

    @Test
    fun brokenGap_resetsCurrentStreakToZero() {
        val days = setOf(today.minusDays(2), today.minusDays(3), today.minusDays(4))
        assertEquals(0, StreakCalculator.currentStreak(days, today))
        assertEquals(3, StreakCalculator.longestStreak(days))
    }

    @Test
    fun longestStreak_findsBestAcrossMultipleRuns() {
        val days = setOf(
            today.minusDays(30),
            today.minusDays(29),
            // 5-day run
            today.minusDays(20),
            today.minusDays(19),
            today.minusDays(18),
            today.minusDays(17),
            today.minusDays(16),
            // 3-day run
            today.minusDays(2),
            today.minusDays(1),
            today
        )
        assertEquals(5, StreakCalculator.longestStreak(days))
        assertEquals(3, StreakCalculator.currentStreak(days, today))
        assertEquals(10, StreakCalculator.totalCompletions(days))
    }

    @Test
    fun last7DaysStates_orderedFromTodayMinus6ToToday() {
        val days = setOf(today.minusDays(6), today.minusDays(3), today)
        val expected = listOf(true, false, false, true, false, false, true)
        assertEquals(expected, StreakCalculator.last7DaysStates(days, today))
    }

    @Test
    fun completionRateLast30Days_clampsDenominatorSinceCreation() {
        val createdAt = today.minusDays(3) // 4 days inclusive: today-3..today
        val days = setOf(today.minusDays(3), today.minusDays(1), today)
        val rate = StreakCalculator.completionRateLast30Days(days, today, createdAt)
        assertEquals(0.75f, rate, 0.0001f)
    }

    @Test
    fun completionRateLast30Days_clampsDenominatorTo30ForOldTasks() {
        val createdAt = today.minusDays(90)
        val days = (0L until 15L).map { today.minusDays(it) }.toSet() + setOf(today.minusDays(45))
        val rate = StreakCalculator.completionRateLast30Days(days, today, createdAt)
        // Only the 15 days inside the last 30 count
        assertEquals(0.5f, rate, 0.0001f)
    }
}
