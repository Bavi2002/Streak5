package com.streak5.app

import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.domain.TaskSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class NotificationSchedulePlannerTest {

    private val today = LocalDate.of(2026, 12, 30)

    @Test
    fun computeDailySlots_defaultWindowProduces5EvenSlots() {
        val slots = NotificationSchedulePlanner.computeDailySlots(
            startMinutes = 510,  // 08:30
            endMinutes = 1320    // 22:00
        )
        assertEquals(5, slots.size)
        assertEquals(LocalTime.of(8, 30), slots[0])
        assertEquals(LocalTime.of(11, 52), slots[1])
        assertEquals(LocalTime.of(15, 15), slots[2])
        assertEquals(LocalTime.of(18, 37), slots[3])
        assertEquals(LocalTime.of(22, 0), slots[4])
    }

    @Test
    fun futureSlots_skipsPastAndExactCurrentSlots() {
        val slots = NotificationSchedulePlanner.computeDailySlots(510, 1320)
        val future = NotificationSchedulePlanner.futureSlots(slots, LocalTime.of(15, 15))
        assertEquals(2, future.size)
        assertEquals(4, future[0].slotNumber)
        assertEquals(LocalTime.of(18, 37), future[0].time)
        assertEquals(5, future[1].slotNumber)
        assertEquals(LocalTime.of(22, 0), future[1].time)
    }

    @Test
    fun selectNudge_returnsNullWhenNoTasksOrAllDone() {
        assertNull(NotificationSchedulePlanner.selectNudge(emptyList(), today, slotNumber = 1))

        val completedTasks = listOf(
            TaskSnapshot(1, "Run", 0, today.minusDays(5), true, setOf(today)),
            TaskSnapshot(2, "Read", 1, today.minusDays(5), true, setOf(today))
        )
        assertNull(NotificationSchedulePlanner.selectNudge(completedTasks, today, slotNumber = 4))
    }

    @Test
    fun selectNudge_neverMentionsCompletedTasksAndPicksHighestStreakIncomplete() {
        val tasks = listOf(
            TaskSnapshot(
                id = 1,
                title = "Stretch",
                sortOrder = 0,
                createdAt = today.minusDays(20),
                isActive = true,
                // Highest streak overall (10d), BUT already done today!
                completedDays = (0L..9L).map { today.minusDays(it) }.toSet()
            ),
            TaskSnapshot(
                id = 2,
                title = "Journal",
                sortOrder = 1,
                createdAt = today.minusDays(20),
                isActive = true,
                // Incomplete today, 2-day active streak from yesterday
                completedDays = setOf(today.minusDays(1), today.minusDays(2))
            ),
            TaskSnapshot(
                id = 3,
                title = "Code 1h",
                sortOrder = 2,
                createdAt = today.minusDays(20),
                isActive = true,
                // Incomplete today, 5-day active streak from yesterday -> MUST be picked
                completedDays = (1L..5L).map { today.minusDays(it) }.toSet()
            )
        )

        val plan = NotificationSchedulePlanner.selectNudge(tasks, today, slotNumber = 4)
        assertNotNull(plan)
        plan!!
        assertEquals(3L, plan.taskId)
        assertEquals("Code 1h", plan.taskTitle)
        assertEquals(5, plan.currentStreak)
        assertEquals(2, plan.remainingCount)
        assertFalse(plan.message.contains("Stretch"))
        assertTrue(plan.message.contains("Code 1h"))
        assertTrue(plan.message.contains("2 left today"))
    }

    @Test
    fun selectNudge_tieBreaksBySortOrder() {
        val tasks = listOf(
            TaskSnapshot(10, "Second", 1, today, true, emptySet()),
            TaskSnapshot(20, "First", 0, today, true, emptySet())
        )
        val plan = NotificationSchedulePlanner.selectNudge(tasks, today, slotNumber = 1)
        assertNotNull(plan)
        assertEquals(20L, plan!!.taskId)
        assertEquals("First", plan.taskTitle)
    }

    @Test
    fun selectNudge_slot5ZeroStreakUsesHonestZeroDayTone() {
        val tasks = listOf(
            TaskSnapshot(1, "Walk", 0, today, true, emptySet())
        )
        val plan = NotificationSchedulePlanner.selectNudge(tasks, today, slotNumber = 5)
        assertNotNull(plan)
        assertEquals("Final Call", plan!!.title)
        assertTrue(plan.message.contains("Walk"))
        assertTrue(plan.message.contains("Last chance"))
    }
}
