package com.streak5.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.streak5.app.MainActivity
import com.streak5.app.R
import com.streak5.app.Streak5App
import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.domain.NudgePlan
import java.time.LocalDate
import java.time.ZoneId

object NotificationHelper {

    const val CHANNEL_ID = "streak5_nudges"
    const val NUDGE_NOTIFICATION_ID = 5001

    const val ACTION_MARK_DONE = "com.streak5.app.ACTION_MARK_DONE"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_SLOT_NUMBER = "extra_slot_number"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily Streak Nudges",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Escalating accountability reminders for incomplete daily tasks"
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNudge(context: Context, plan: NudgePlan, today: LocalDate) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_STREAKS)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NUDGE_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, MarkDoneReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_TASK_ID, plan.taskId)
            putExtra(EXTRA_EPOCH_DAY, today.toEpochDay())
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            NUDGE_NOTIFICATION_ID + 1,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_streak5)
            .setColor(0xFF0A0A0A.toInt())
            .setContentTitle(plan.title)
            .setContentText(plan.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(plan.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)

        if (plan.taskId > 0L) {
            builder.addAction(0, "Mark Done", markDonePendingIntent)
        }

        try {
            NotificationManagerCompat.from(context).notify(NUDGE_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and notify; fail safely.
        }
    }

    suspend fun sendTestNudge(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        val app = Streak5App.from(context)
        val today = LocalDate.now(ZoneId.systemDefault())
        val tasks = app.repository.getActiveSnapshots()
        val plan = NotificationSchedulePlanner.selectNudge(tasks, today, slotNumber = 3)
            ?: NudgePlan(
                slotNumber = 3,
                taskId = -1L,
                taskTitle = "All tasks done",
                currentStreak = 0,
                remainingCount = 0,
                title = "Streak5 Test",
                message = "Notifications are working. Zero tasks left today — nothing to guilt you about."
            )
        postNudge(context, plan, today)
        return true
    }

    fun cancelActiveNudge(context: Context) {
        NotificationManagerCompat.from(context).cancel(NUDGE_NOTIFICATION_ID)
    }
}
