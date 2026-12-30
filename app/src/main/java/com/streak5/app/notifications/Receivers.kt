package com.streak5.app.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.streak5.app.Streak5App
import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.widget.Streak5WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pendingResult.finish()
        }
    }
}

class NudgeAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slotNumber = intent.getIntExtra(NotificationHelper.EXTRA_SLOT_NUMBER, 1)
        val appContext = context.applicationContext
        runAsync {
            val app = Streak5App.from(appContext)
            val settings = app.settingsStore.getSettings()
            if (!settings.nudgesEnabled) {
                NotificationHelper.cancelActiveNudge(appContext)
                return@runAsync
            }

            val today = LocalDate.now(ZoneId.systemDefault())
            val tasks = app.repository.getActiveSnapshots()
            val plan = NotificationSchedulePlanner.selectNudge(tasks, today, slotNumber)
            if (plan == null) {
                NotificationScheduler.cancelTodaySlotAlarms(appContext)
                NotificationHelper.cancelActiveNudge(appContext)
                return@runAsync
            }

            NotificationHelper.postNudge(appContext, plan, today)
            // Keep remaining future alarms + midnight rollover fresh.
            NotificationScheduler.reconcileToday(appContext)
        }
    }
}

class MarkDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationHelper.ACTION_MARK_DONE) return
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val todayFallback = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val epochDay = intent.getLongExtra(NotificationHelper.EXTRA_EPOCH_DAY, todayFallback)
        val targetDate = LocalDate.ofEpochDay(epochDay)
        val appContext = context.applicationContext

        runAsync {
            val app = Streak5App.from(appContext)
            app.repository.markCompleted(taskId = taskId, date = targetDate)
            NotificationHelper.cancelActiveNudge(appContext)
            Streak5WidgetUpdater.updateAll(appContext)
            NotificationScheduler.reconcileToday(appContext)
        }
    }
}

class MidnightRolloverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        runAsync {
            NotificationHelper.cancelActiveNudge(appContext)
            Streak5WidgetUpdater.updateAll(appContext)
            NotificationScheduler.reconcileToday(appContext)
        }
    }
}

class SystemStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in supported) return
        val appContext = context.applicationContext
        runAsync {
            Streak5WidgetUpdater.updateAll(appContext)
            NotificationScheduler.reconcileToday(appContext)
        }
    }
}
