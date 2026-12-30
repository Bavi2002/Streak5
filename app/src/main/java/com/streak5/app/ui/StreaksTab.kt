package com.streak5.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.ui.theme.Streak5Colors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StreaksTab(
    uiState: AppUiState,
    onToggleToday: (Long) -> Unit
) {
    var displayedMonth by remember { mutableStateOf(YearMonth.from(uiState.today)) }
    var selectedTaskId by remember { mutableStateOf<Long?>(null) }

    // Clear filter if the selected task was deleted.
    val activeFilterId = selectedTaskId?.takeIf { id -> uiState.tasks.any { it.snapshot.id == id } }
    val selectedTask = activeFilterId?.let { id -> uiState.tasks.firstOrNull { it.snapshot.id == id } }

    val total = uiState.tasks.size
    val done = uiState.completedTodayCount
    val progress = if (total == 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            // Today completion headline + thin white linear progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$done / $total TODAY",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Streak5Colors.Primary
                )
                Text(
                    text = uiState.today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        .uppercase() + " · " +
                        uiState.today.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            .uppercase() + " " + uiState.today.dayOfMonth,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Streak5Colors.Secondary,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Streak5Colors.Border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(Streak5Colors.Primary)
                )
            }
        }

        // Monthly Calendar View
        item {
            Surface(
                color = Streak5Colors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Streak5Colors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "‹ PREV",
                            style = MaterialTheme.typography.labelSmall,
                            color = Streak5Colors.Secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { displayedMonth = displayedMonth.minusMonths(1) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                        Text(
                            text = displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                                .uppercase() + " ${displayedMonth.year}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Streak5Colors.Primary
                        )
                        Text(
                            text = "NEXT ›",
                            style = MaterialTheme.typography.labelSmall,
                            color = Streak5Colors.Secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { displayedMonth = displayedMonth.plusMonths(1) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Horizontal pill filter: ALL + each task title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterPill(
                            label = "ALL",
                            selected = activeFilterId == null,
                            onClick = { selectedTaskId = null }
                        )
                        uiState.tasks.forEach { item ->
                            FilterPill(
                                label = item.snapshot.title,
                                selected = activeFilterId == item.snapshot.id,
                                onClick = { selectedTaskId = item.snapshot.id }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Day-of-week header (Mon–Sun)
                    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Streak5Colors.Muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Calendar cells
                    val firstOfMonth = displayedMonth.atDay(1)
                    val leadingEmpty = firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = leadingEmpty + daysInMonth
                    val weekCount = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (week in 0 until weekCount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (dow in 0 until 7) {
                                    val cellIndex = week * 7 + dow
                                    val dayNumber = cellIndex - leadingEmpty + 1
                                    if (dayNumber !in 1..daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val date = displayedMonth.atDay(dayNumber)
                                        val isToday = date == uiState.today
                                        val isFuture = date.isAfter(uiState.today)
                                        val (bg, fg) = if (selectedTask != null) {
                                            val doneOnDay = selectedTask.snapshot.isCompletedOn(date)
                                            if (doneOnDay) {
                                                Streak5Colors.Primary to Streak5Colors.OnWhite
                                            } else {
                                                Streak5Colors.Surface to if (isFuture) Streak5Colors.Muted else Streak5Colors.Secondary
                                            }
                                        } else {
                                            val frac = if (uiState.tasks.isEmpty() || isFuture) {
                                                0f
                                            } else {
                                                val doneOnDay = uiState.tasks.count {
                                                    it.snapshot.isCompletedOn(date)
                                                }
                                                doneOnDay.toFloat() / uiState.tasks.size.toFloat()
                                            }
                                            val shade = Streak5Colors.shadeForFraction(frac)
                                            val textColor = when {
                                                frac >= 0.75f -> Streak5Colors.OnWhite
                                                isFuture -> Streak5Colors.Muted
                                                else -> Streak5Colors.Primary
                                            }
                                            shade to textColor
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(bg)
                                                .border(
                                                    width = if (isToday) 1.5.dp else 1.dp,
                                                    color = if (isToday) Streak5Colors.Primary else Streak5Colors.Border,
                                                    shape = RoundedCornerShape(6.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNumber",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Minimal grayscale legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("0%", style = MaterialTheme.typography.labelSmall, color = Streak5Colors.Muted)
                        Spacer(modifier = Modifier.width(6.dp))
                        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Streak5Colors.shadeForFraction(f))
                                    .border(0.5.dp, Streak5Colors.Border, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("100%", style = MaterialTheme.typography.labelSmall, color = Streak5Colors.Muted)
                    }
                }
            }
        }

        item {
            Text(
                text = "TASK STREAKS",
                style = MaterialTheme.typography.labelMedium,
                color = Streak5Colors.Secondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(uiState.tasks, key = { it.snapshot.id }) { item ->
            TaskStreakCard(
                item = item,
                onToggleToday = { onToggleToday(item.snapshot.id) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Streak5Colors.Primary else Streak5Colors.Background)
            .border(
                width = 1.dp,
                color = if (selected) Streak5Colors.Primary else Streak5Colors.Border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Streak5Colors.OnWhite else Streak5Colors.Secondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TaskStreakCard(
    item: TaskStatItem,
    onToggleToday: () -> Unit
) {
    val ratePct = NotificationSchedulePlanner.percentInt(item.rate30Days)

    Surface(
        color = Streak5Colors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Streak5Colors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.snapshot.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (item.doneToday) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.doneToday) Streak5Colors.DoneText else Streak5Colors.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // 7-day monochrome mini strip
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.last7States.forEachIndexed { idx, done ->
                            val isToday = idx == item.last7States.lastIndex
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (done) Streak5Colors.Primary else Streak5Colors.Border)
                                    .then(
                                        if (isToday && !done) {
                                            Modifier.border(1.2.dp, Streak5Colors.Primary, RoundedCornerShape(2.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Current streak prominent tabular numeral
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${item.currentStreak}d",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (item.currentStreak > 0) Streak5Colors.Primary else Streak5Colors.Muted
                    )
                    Text(
                        text = "CURRENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Streak5Colors.Secondary
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Monochrome checkbox toggle (syncs with widget & alarms)
                MonochromeCheckbox(
                    checked = item.doneToday,
                    onClick = onToggleToday
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatCell(label = "LONGEST", value = "${item.longestStreak}d")
                StatCell(label = "TOTAL DONE", value = "${item.totalCompletions}")
                StatCell(label = "30-DAY RATE", value = "$ratePct%")
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Streak5Colors.Primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Streak5Colors.Secondary
        )
    }
}

@Composable
fun MonochromeCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (checked) Streak5Colors.Primary else Streak5Colors.Background)
                .border(
                    width = 1.5.dp,
                    color = if (checked) Streak5Colors.Primary else Streak5Colors.Secondary,
                    shape = RoundedCornerShape(5.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Canvas(modifier = Modifier.size(13.dp)) {
                    drawLine(
                        color = Streak5Colors.OnWhite,
                        start = Offset(size.width * 0.16f, size.height * 0.52f),
                        end = Offset(size.width * 0.42f, size.height * 0.78f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Streak5Colors.OnWhite,
                        start = Offset(size.width * 0.42f, size.height * 0.78f),
                        end = Offset(size.width * 0.86f, size.height * 0.24f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
