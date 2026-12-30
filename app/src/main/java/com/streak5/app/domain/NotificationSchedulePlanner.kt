package com.streak5.app.domain

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

data class IndexedSlot(
    val slotNumber: Int, // 1..5
    val time: LocalTime
)

data class NudgePlan(
    val slotNumber: Int,
    val taskId: Long,
    val taskTitle: String,
    val currentStreak: Int,
    val remainingCount: Int,
    val title: String,
    val message: String
)

object NotificationSchedulePlanner {

    const val SLOT_COUNT = 5
    private const val MIN_WINDOW_MINUTES = 60

    /**
     * Evenly divides `[startMinutes, endMinutes]` into 5 spaced daily checkpoints.
     * Defaults `510..1320` (`08:30..22:00`) yield `08:30, 11:53, 15:15, 18:38, 22:00`
     * (or floor/rounded consistently). Using integer division matches `08:30, 11:52, 15:15, 18:37, 22:00`.
     */
    fun computeDailySlots(startMinutes: Int, endMinutes: Int): List<LocalTime> {
        val safeStart = startMinutes.coerceIn(0, 1439 - MIN_WINDOW_MINUTES)
        val safeEnd = endMinutes.coerceIn(safeStart + MIN_WINDOW_MINUTES, 1439)
        val span = safeEnd - safeStart
        return (0 until SLOT_COUNT).map { index ->
            val minuteOfDay = if (index == SLOT_COUNT - 1) {
                safeEnd
            } else {
                safeStart + (span * index) / (SLOT_COUNT - 1)
            }
            LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
        }
    }

    /**
     * Returns only slots strictly after `now`, preserving their 1-based slot number (1..5).
     */
    fun futureSlots(slots: List<LocalTime>, now: LocalTime): List<IndexedSlot> {
        return slots.mapIndexedNotNull { idx, time ->
            if (time.isAfter(now)) IndexedSlot(slotNumber = idx + 1, time = time) else null
        }
    }

    /**
     * Selects a single crisp escalating nudge for the given slot.
     * Returns `null` when there are no active tasks or all tasks are already completed today.
     * Never mentions any already-completed task.
     */
    fun selectNudge(
        tasks: List<TaskSnapshot>,
        today: LocalDate,
        slotNumber: Int
    ): NudgePlan? {
        val activeTasks = tasks.filter { it.isActive }
        if (activeTasks.isEmpty()) return null

        val incomplete = activeTasks.filter { !it.isCompletedOn(today) }
        if (incomplete.isEmpty()) return null

        val target = incomplete.sortedWith(
            compareByDescending<TaskSnapshot> { StreakCalculator.currentStreak(it.completedDays, today) }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        ).firstOrNull() ?: return null

        val streak = StreakCalculator.currentStreak(target.completedDays, today)
        val remaining = incomplete.size
        val extraCount = remaining - 1
        val clampedSlot = slotNumber.coerceIn(1, SLOT_COUNT)
        val variant = today.dayOfYear % 2

        val (notifTitle, baseMessage) = buildCopy(
            slotNumber = clampedSlot,
            taskTitle = target.title,
            streak = streak,
            remaining = remaining,
            variant = variant
        )

        val message = if (extraCount > 0 && !baseMessage.contains("left today")) {
            "$baseMessage +$extraCount more left today."
        } else {
            baseMessage
        }

        return NudgePlan(
            slotNumber = clampedSlot,
            taskId = target.id,
            taskTitle = target.title,
            currentStreak = streak,
            remainingCount = remaining,
            title = notifTitle,
            message = message
        )
    }

    private fun buildCopy(
        slotNumber: Int,
        taskTitle: String,
        streak: Int,
        remaining: Int,
        variant: Int
    ): Pair<String, String> {
        return when (slotNumber) {
            1 -> {
                val msg = if (streak > 0) {
                    if (variant == 0) {
                        "Day starts now. '$taskTitle' (${streak}d streak) is waiting."
                    } else {
                        "Clean slate. Lock in '$taskTitle' (${streak}d streak) early."
                    }
                } else {
                    if (variant == 0) {
                        "Day starts now. Start '$taskTitle' today."
                    } else {
                        "Zero streak on '$taskTitle'. Good morning to fix that."
                    }
                }
                "Morning Check" to msg
            }

            2 -> {
                val msg = if (variant == 0) {
                    "Half the day is gone. '$taskTitle' still isn't done."
                } else {
                    "Midday check: '$taskTitle' is still open."
                }
                "Midday" to msg
            }

            3 -> {
                val msg = if (variant == 0) {
                    "You opened your phone again. You still haven't done '$taskTitle'."
                } else {
                    "Afternoon drift. '$taskTitle' is still sitting unchecked."
                }
                "Still Open" to msg
            }

            4 -> {
                val msg = if (streak > 0) {
                    "Don't throw away $streak days on '$taskTitle'. $remaining left today."
                } else {
                    "Another zero day? Do '$taskTitle' before midnight. $remaining left today."
                }
                "Streak at Risk" to msg
            }

            else -> {
                val msg = if (streak > 0) {
                    "Last chance tonight. '$taskTitle' breaks your $streak-day streak at midnight."
                } else {
                    "Last chance tonight. Finish '$taskTitle' before midnight or take another zero."
                }
                "Final Call" to msg
            }
        }
    }

    fun formatMinutes(minutesOfDay: Int): String {
        val clamped = minutesOfDay.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatTime(time: LocalTime): String {
        return "%02d:%02d".format(time.hour, time.minute)
    }

    fun percentInt(rate: Float): Int = (rate.coerceIn(0f, 1f) * 100f).roundToInt()
}
