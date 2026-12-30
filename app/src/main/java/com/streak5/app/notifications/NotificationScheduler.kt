package com.streak5.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.streak5.app.Streak5App
import com.streak5.app.domain.NotificationSchedulePlanner
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object NotificationScheduler {

    private const val REQUEST_CODE_SLOT_BASE = 2000 // 2001..2005
    private const val REQUEST_CODE_MIDNIGHT = 2100
    private const val INEXACT_WINDOW_MILLIS = 600_000L // 10 min fallback window

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Reconciles all today's nudge alarms and the 00:01 midnight rollover alarm.
     * - Cancels existing slot alarms first for idempotency.
     * - If nudges disabled, 0 active tasks, or all active tasks completed today:
     *   cancels remaining slot alarms and clears the active nudge notification.
     */
    suspend fun reconcileToday(context: Context) {
        val appContext = context.applicationContext
        val app = Streak5App.from(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = LocalTime.now(zone)

        scheduleMidnightRollover(appContext, alarmManager, today, zone)
        cancelTodaySlotAlarms(appContext)

        val settings = app.settingsStore.getSettings()
        if (!settings.nudgesEnabled) {
            NotificationHelper.cancelActiveNudge(appContext)
            return
        }

        val tasks = app.repository.getActiveSnapshots()
        if (tasks.isEmpty()) {
            NotificationHelper.cancelActiveNudge(appContext)
            return
        }

        val allDone = tasks.all { it.isCompletedOn(today) }
        if (allDone) {
            NotificationHelper.cancelActiveNudge(appContext)
            return
        }

        val slots = NotificationSchedulePlanner.computeDailySlots(
            startMinutes = settings.activeStartMinutes,
            endMinutes = settings.activeEndMinutes
        )
        val upcoming = NotificationSchedulePlanner.futureSlots(slots, now)

        upcoming.forEach { indexedSlot ->
            val triggerAtMillis = today
                .atTime(indexedSlot.time)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            val pendingIntent = buildSlotPendingIntent(appContext, indexedSlot.slotNumber)
            scheduleSafe(appContext, alarmManager, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelTodaySlotAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (slotNumber in 1..NotificationSchedulePlanner.SLOT_COUNT) {
            val pi = buildSlotPendingIntent(context, slotNumber)
            alarmManager.cancel(pi)
        }
    }

    private fun scheduleMidnightRollover(
        context: Context,
        alarmManager: AlarmManager,
        today: LocalDate,
        zone: ZoneId
    ) {
        val rolloverMillis = today
            .plusDays(1)
            .atTime(0, 1)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val intent = Intent(context, MidnightRolloverReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafe(context, alarmManager, rolloverMillis, pi)
    }

    private fun scheduleSafe(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back gracefully to inexact window below.
            }
        }
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            INEXACT_WINDOW_MILLIS,
            pendingIntent
        )
    }

    private fun buildSlotPendingIntent(context: Context, slotNumber: Int): PendingIntent {
        val intent = Intent(context, NudgeAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_SLOT_NUMBER, slotNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SLOT_BASE + slotNumber,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
