package com.streak5.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streak5.app.ui.theme.Streak5Colors

@Composable
fun MainScreen(
    uiState: AppUiState,
    onSelectTab: (AppTab) -> Unit,
    onToggleToday: (Long) -> Unit,
    onAddTask: (String, () -> Unit) -> Unit,
    onRenameTask: (Long, String) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onSetWindow: (Int, Int) -> Unit,
    onSetNudgesEnabled: (Boolean) -> Unit,
    onSendTestNudge: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Streak5Colors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Swiss Top Bar with 2 Tabs: STREAKS | TASKS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "STREAK5",
                style = MaterialTheme.typography.labelMedium,
                color = Streak5Colors.Secondary,
                letterSpacing = 1.8.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TabButton(
                    label = "STREAKS",
                    selected = uiState.selectedTab == AppTab.STREAKS,
                    onClick = { onSelectTab(AppTab.STREAKS) }
                )
                TabButton(
                    label = "TASKS",
                    selected = uiState.selectedTab == AppTab.TASKS,
                    onClick = { onSelectTab(AppTab.TASKS) }
                )
            }
        }
        HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)

        when (uiState.selectedTab) {
            AppTab.STREAKS -> StreaksTab(
                uiState = uiState,
                onToggleToday = onToggleToday
            )
            AppTab.TASKS -> TasksTab(
                uiState = uiState,
                onAddTask = onAddTask,
                onRenameTask = onRenameTask,
                onDeleteTask = onDeleteTask,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onSetWindow = onSetWindow,
                onSetNudgesEnabled = onSetNudgesEnabled,
                onSendTestNudge = onSendTestNudge,
                onRefreshStatus = onRefreshStatus
            )
        }
    }
}

@Composable
private fun TabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Streak5Colors.Primary else Streak5Colors.Muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(2.dp)
                .background(if (selected) Streak5Colors.Primary else Streak5Colors.Background)
        )
    }
}
