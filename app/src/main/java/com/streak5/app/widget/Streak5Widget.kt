package com.streak5.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.streak5.app.MainActivity
import com.streak5.app.R
import com.streak5.app.Streak5App
import com.streak5.app.domain.StreakCalculator
import com.streak5.app.notifications.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

class Streak5Widget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = Streak5App.from(context)
        val density = context.resources.displayMetrics.density
        val initialTasks = withContext(Dispatchers.IO) {
            app.repository.getActiveSnapshots()
        }

        provideContent {
            // Live Room Flow inside provideContent so any toggle (widget, app, notification)
            // immediately recomposes and pushes fresh RemoteViews to the launcher.
            val revision = currentState(REVISION_KEY)
            val tasksFlow = remember { app.repository.taskSnapshotsFlow }
            val liveTasks by tasksFlow.collectAsState(initial = initialTasks)
            val today = remember(revision) { LocalDate.now(ZoneId.systemDefault()) }
            val widgetSize = LocalSize.current

            val pillars = liveTasks.take(5).map { task ->
                PillarTask(
                    id = task.id,
                    title = task.title,
                    doneToday = task.isCompletedOn(today),
                    streak = StreakCalculator.currentStreak(task.completedDays, today),
                    last7 = StreakCalculator.last7DaysStates(task.completedDays, today)
                )
            }

            MonolithWidgetContent(
                context = context,
                pillars = pillars,
                today = today,
                completedCount = pillars.count { it.doneToday },
                totalCount = pillars.size,
                density = density,
                widgetHeight = widgetSize.height,
                widgetWidth = widgetSize.width
            )
        }
    }

    companion object {
        val REVISION_KEY = longPreferencesKey("widget_revision")
        val TASK_ID_KEY = ActionParameters.Key<Long>("task_id")

        val COLOR_WHITE = ColorProvider(Color(0xFFFFFFFF))
        val COLOR_BLACK = ColorProvider(Color(0xFF0A0A0A))
        val COLOR_SECONDARY = ColorProvider(Color(0xFFA3A3A3))
        val COLOR_PILLAR_LABEL_PENDING = ColorProvider(Color(0xFFD4D4D4))
    }
}

private data class PillarTask(
    val id: Long,
    val title: String,
    val doneToday: Boolean,
    val streak: Int,
    val last7: List<Boolean>
)

private data class PillarMetrics(
    val isCompact: Boolean,
    val outerPadH: Float,
    val outerPadV: Float,
    val headerH: Float,
    val headerGap: Float,
    val pillarGap: Float,
    val pillarPadV: Float,
    val showStack: Boolean,
    val stackWidthDp: Float,
    val barHeightDp: Float,
    val barGapDp: Float,
    val buttonSizeDp: Float,
    val buttonGapDp: Float
)

private fun computePillarMetrics(
    widgetWidthDp: Float,
    widgetHeightDp: Float,
    pillarCount: Int
): PillarMetrics {
    val safeCount = pillarCount.coerceIn(1, 5)
    val isCompact = widgetHeightDp < 175f
    val outerPadH = if (widgetWidthDp >= 300f) 11f else 9f
    val outerPadV = if (isCompact) 8f else 10f
    val headerH = if (isCompact) 20f else 22f
    val headerGap = if (isCompact) 5f else 7f
    val pillarGap = if (widgetWidthDp >= 320f) 6f else 4f
    val pillarPadV = if (isCompact) 6f else 8f
    val counterReserveH = if (isCompact) 19f else 23f
    // Reserve full 2-line text height so wrapped labels never squeeze or clip the week bars.
    val labelReserveH = if (isCompact) 24f else 28f
    val buttonGapDp = if (isCompact) 4f else 6f
    val buttonSizeDp = if (isCompact) 18f else 21f

    val availableForStack = widgetHeightDp -
        (outerPadV * 2f) -
        headerH -
        headerGap -
        (pillarPadV * 2f) -
        counterReserveH -
        labelReserveH -
        buttonGapDp -
        buttonSizeDp -
        6f // vertical safety cushion

    val showStack = availableForStack >= 16f
    val targetStackH = availableForStack.coerceIn(16f, 44f)
    val padYDp = 2.0f
    val usable = (targetStackH - padYDp * 2f).coerceAtLeast(12f)
    val barHeightDp = (usable * 0.54f / 7f).coerceIn(1.6f, 3.3f)
    val barGapDp = ((usable - barHeightDp * 7f) / 6f).coerceIn(1.2f, 2.8f)

    val totalGap = pillarGap * (safeCount - 1)
    val pillarWidth = (widgetWidthDp - outerPadH * 2f - totalGap) / safeCount
    val stackWidthDp = (pillarWidth - 16f).coerceIn(18f, if (safeCount <= 2) 52f else 32f)

    return PillarMetrics(
        isCompact = isCompact,
        outerPadH = outerPadH,
        outerPadV = outerPadV,
        headerH = headerH,
        headerGap = headerGap,
        pillarGap = pillarGap,
        pillarPadV = pillarPadV,
        showStack = showStack,
        stackWidthDp = stackWidthDp,
        barHeightDp = barHeightDp,
        barGapDp = barGapDp,
        buttonSizeDp = buttonSizeDp,
        buttonGapDp = buttonGapDp
    )
}

@Composable
private fun MonolithWidgetContent(
    context: Context,
    pillars: List<PillarTask>,
    today: LocalDate,
    completedCount: Int,
    totalCount: Int,
    density: Float,
    widgetHeight: Dp,
    widgetWidth: Dp
) {
    val openStreaksIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_STREAKS)
    }
    val openTasksIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TASKS)
    }

    val metrics = remember(widgetWidth, widgetHeight, pillars.size) {
        computePillarMetrics(
            widgetWidthDp = widgetWidth.value,
            widgetHeightDp = widgetHeight.value,
            pillarCount = pillars.size
        )
    }

    val dateLabel = remember(today) {
        val dow = today.dayOfWeek.getDisplayName(DateTextStyle.SHORT, Locale.getDefault()).uppercase()
        val mon = today.month.getDisplayName(DateTextStyle.SHORT, Locale.getDefault()).uppercase()
        "$dow ${today.dayOfMonth} $mon"
    }
    val allDone = totalCount > 0 && completedCount == totalCount

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg))
            .padding(horizontal = metrics.outerPadH.dp, vertical = metrics.outerPadV.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Minimal Instrument Header — ONLY header opens the app
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(metrics.headerH.dp)
                    .padding(horizontal = 4.dp)
                    .clickable(actionStartActivity(openStreaksIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (allDone) "ALL DONE" else dateLabel,
                    style = TextStyle(
                        color = if (allDone) Streak5Widget.COLOR_WHITE else Streak5Widget.COLOR_SECONDARY,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .background(
                            ImageProvider(
                                if (allDone) R.drawable.widget_pillar_done_bg else R.drawable.widget_chip_bg
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (totalCount > 0) "$completedCount/$totalCount  ↗" else "OPEN  ↗",
                        style = TextStyle(
                            color = if (allDone) Streak5Widget.COLOR_BLACK else Streak5Widget.COLOR_WHITE,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(metrics.headerGap.dp))

            if (pillars.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ImageProvider(R.drawable.widget_pillar_pending_bg))
                        .clickable(actionStartActivity(openTasksIntent))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks yet. Tap to add up to 5.",
                        style = TextStyle(
                            color = Streak5Widget.COLOR_SECONDARY,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2
                    )
                }
            } else {
                // Iconic 5-Column Vertical Monolith Pillar Deck
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                ) {
                    pillars.forEachIndexed { index, task ->
                        val isLast = index == pillars.lastIndex
                        val padEnd = if (isLast) 0.dp else metrics.pillarGap.dp
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .padding(end = padEnd)
                        ) {
                            VerticalPillarCard(
                                task = task,
                                density = density,
                                metrics = metrics,
                                singleWide = pillars.size <= 2,
                                modifier = GlanceModifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalPillarCard(
    task: PillarTask,
    density: Float,
    metrics: PillarMetrics,
    singleWide: Boolean,
    modifier: GlanceModifier
) {
    val toggleAction = actionRunCallback<ToggleTaskActionCallback>(
        actionParametersOf(Streak5Widget.TASK_ID_KEY to task.id)
    )
    val bgRes = if (task.doneToday) {
        R.drawable.widget_pillar_done_bg
    } else {
        R.drawable.widget_pillar_pending_bg
    }
    val labelColor = if (task.doneToday) {
        Streak5Widget.COLOR_BLACK
    } else {
        Streak5Widget.COLOR_PILLAR_LABEL_PENDING
    }

    val counter = remember(task.streak, task.doneToday, density, metrics.isCompact) {
        WidgetBitmaps.renderStreakCounter(
            streak = task.streak,
            inverted = task.doneToday,
            density = density,
            compact = metrics.isCompact
        )
    }
    val stack = remember(
        task.last7,
        task.doneToday,
        density,
        metrics.showStack,
        metrics.stackWidthDp,
        metrics.barHeightDp,
        metrics.barGapDp
    ) {
        if (metrics.showStack) {
            WidgetBitmaps.renderVerticalDayStack(
                states = task.last7,
                inverted = task.doneToday,
                density = density,
                barWidthDp = metrics.stackWidthDp,
                barHeightDp = metrics.barHeightDp,
                gapDp = metrics.barGapDp
            )
        } else {
            null
        }
    }
    val button = remember(task.doneToday, density, metrics.buttonSizeDp) {
        WidgetBitmaps.renderPillarButton(
            done = task.doneToday,
            density = density,
            sizeDp = metrics.buttonSizeDp
        )
    }

    val shortTitle = remember(task.title, singleWide) {
        val trimmed = task.title.trim()
        if (singleWide) trimmed else trimmed.uppercase()
    }

    Column(
        modifier = modifier
            .background(ImageProvider(bgRes))
            .clickable(toggleAction)
            .padding(horizontal = 4.dp, vertical = metrics.pillarPadV.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Precision Streak Counter (exact dp box — never clips)
        Image(
            provider = ImageProvider(counter.bitmap),
            contentDescription = "${task.streak} day streak",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(width = counter.widthDp.dp, height = counter.heightDp.dp)
        )

        // 2. Vertical 7-Day Instrument Bar Stack centered in remaining flexible space
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            if (stack != null) {
                Image(
                    provider = ImageProvider(stack.bitmap),
                    contentDescription = "Last 7 days",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.size(width = stack.widthDp.dp, height = stack.heightDp.dp)
                )
            }
        }

        // 3. Compact Uppercase Habit Label (reserved 2-line budget)
        Text(
            text = shortTitle,
            style = TextStyle(
                color = labelColor,
                fontSize = if (singleWide) 11.sp else 8.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 2,
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )

        // 4. Tactile Circular Hardware Toggle Button
        Box(
            modifier = GlanceModifier.padding(top = metrics.buttonGapDp.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(button.bitmap),
                contentDescription = if (task.doneToday) "Completed" else "Mark done",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(width = button.widthDp.dp, height = button.heightDp.dp)
            )
        }
    }
}

class ToggleTaskActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[Streak5Widget.TASK_ID_KEY] ?: return
        val app = Streak5App.from(context)
        val today = LocalDate.now(ZoneId.systemDefault())
        withContext(Dispatchers.IO) {
            app.repository.toggleCompletion(taskId = taskId, date = today)
            Streak5WidgetUpdater.updateAll(context)
            NotificationScheduler.reconcileToday(context)
        }
    }
}
