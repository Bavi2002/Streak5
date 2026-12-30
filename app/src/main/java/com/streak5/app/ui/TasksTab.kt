package com.streak5.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streak5.app.data.StreakRepository
import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.ui.theme.Streak5Colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksTab(
    uiState: AppUiState,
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
    val context = LocalContext.current
    var newTaskText by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<TaskStatItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<TaskStatItem?>(null) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshStatus()
    }

    val count = uiState.tasks.size
    val canAdd = count < StreakRepository.MAX_ACTIVE_TASKS

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Task Manager Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAILY TASKS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Streak5Colors.Secondary
                )
                Text(
                    text = "$count/${StreakRepository.MAX_ACTIVE_TASKS}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = Streak5Colors.Primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { if (it.length <= StreakRepository.MAX_TITLE_LENGTH) newTaskText = it },
                    enabled = canAdd,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (canAdd) "Add task (≤22 chars best)" else "5/5 tasks active",
                            color = Streak5Colors.Muted
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canAdd && newTaskText.isNotBlank()) {
                                onAddTask(newTaskText) { newTaskText = "" }
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Streak5Colors.Primary,
                        unfocusedBorderColor = Streak5Colors.Border,
                        disabledBorderColor = Streak5Colors.Border,
                        focusedTextColor = Streak5Colors.Primary,
                        unfocusedTextColor = Streak5Colors.Primary,
                        disabledTextColor = Streak5Colors.Muted,
                        cursorColor = Streak5Colors.Primary,
                        focusedContainerColor = Streak5Colors.Surface,
                        unfocusedContainerColor = Streak5Colors.Surface,
                        disabledContainerColor = Streak5Colors.Surface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onAddTask(newTaskText) { newTaskText = "" } },
                    enabled = canAdd && newTaskText.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Streak5Colors.Primary,
                        contentColor = Streak5Colors.OnWhite,
                        disabledContainerColor = Streak5Colors.Border,
                        disabledContentColor = Streak5Colors.Muted
                    ),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text(text = "ADD", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = Streak5Colors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Streak5Colors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    uiState.tasks.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = Streak5Colors.Muted,
                                modifier = Modifier.width(18.dp)
                            )
                            Text(
                                text = item.snapshot.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Streak5Colors.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        renameTarget = item
                                        renameText = item.snapshot.title
                                    }
                                    .padding(vertical = 4.dp)
                            )
                            IconTextAction(
                                text = "↑",
                                enabled = index > 0,
                                onClick = { onMoveUp(item.snapshot.id) }
                            )
                            IconTextAction(
                                text = "↓",
                                enabled = index < uiState.tasks.lastIndex,
                                onClick = { onMoveDown(item.snapshot.id) }
                            )
                            IconTextAction(
                                text = "EDIT",
                                enabled = true,
                                small = true,
                                onClick = {
                                    renameTarget = item
                                    renameText = item.snapshot.title
                                }
                            )
                            IconTextAction(
                                text = "×",
                                enabled = true,
                                onClick = { deleteTarget = item }
                            )
                        }
                        if (index < uiState.tasks.lastIndex) {
                            HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        // 2. Minimal Notifications & Timing Block
        item {
            Text(
                text = "NOTIFICATIONS & TIMING",
                style = MaterialTheme.typography.labelMedium,
                color = Streak5Colors.Secondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = Streak5Colors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Streak5Colors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Nudges",
                                style = MaterialTheme.typography.titleMedium,
                                color = Streak5Colors.Primary
                            )
                            Text(
                                text = "5 dynamic checkpoints; stops once all tasks are done",
                                style = MaterialTheme.typography.bodySmall,
                                color = Streak5Colors.Secondary
                            )
                        }
                        Switch(
                            checked = uiState.settings.nudgesEnabled,
                            onCheckedChange = onSetNudgesEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Streak5Colors.OnWhite,
                                checkedTrackColor = Streak5Colors.Primary,
                                checkedBorderColor = Streak5Colors.Primary,
                                uncheckedThumbColor = Streak5Colors.Secondary,
                                uncheckedTrackColor = Streak5Colors.Background,
                                uncheckedBorderColor = Streak5Colors.Border
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WindowTimeButton(
                            label = "START",
                            value = NotificationSchedulePlanner.formatMinutes(uiState.settings.activeStartMinutes),
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f)
                        )
                        WindowTimeButton(
                            label = "END",
                            value = NotificationSchedulePlanner.formatMinutes(uiState.settings.activeEndMinutes),
                            onClick = { pickingEnd = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "SLOTS: " + uiState.dailySlots.joinToString(" · ") {
                            NotificationSchedulePlanner.formatTime(it)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Streak5Colors.Secondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSendTestNudge,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Streak5Colors.Primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Streak5Colors.Primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SEND TEST NUDGE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Samsung Galaxy A17 / One UI Reliability Card
        item {
            Text(
                text = "SAMSUNG ONE UI RELIABILITY",
                style = MaterialTheme.typography.labelMedium,
                color = Streak5Colors.Secondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = Streak5Colors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Streak5Colors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Live Status Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusChip(
                            label = "NOTIFS",
                            ok = uiState.reliability.notificationsGranted,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !uiState.reliability.notificationsGranted
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReliabilityHelper.openNotificationSettings(context)
                                }
                            }
                        )
                        StatusChip(
                            label = "EXACT",
                            ok = uiState.reliability.exactAlarmsGranted,
                            modifier = Modifier.weight(1f),
                            onClick = { ReliabilityHelper.openExactAlarmSettings(context) }
                        )
                        StatusChip(
                            label = "BATTERY",
                            ok = uiState.reliability.batteryUnrestricted,
                            modifier = Modifier.weight(1f),
                            onClick = { ReliabilityHelper.requestIgnoreBatteryOptimizations(context) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "GALAXY A17 / ONE UI CHECKLIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = Streak5Colors.Primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BulletItem("Settings → Battery → Background usage limits → Never sleeping apps → Add Streak5")
                    BulletItem("Settings → Apps → Streak5 → Battery → Unrestricted")
                    BulletItem("Turn off \"Remove permissions if app is unused\"")
                    BulletItem("Settings → Device care → Memory → Excluded apps → Add Streak5")

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { ReliabilityHelper.requestIgnoreBatteryOptimizations(context) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Streak5Colors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Streak5Colors.Primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("BATTERY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { ReliabilityHelper.openNotificationSettings(context) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Streak5Colors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Streak5Colors.Primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("NOTIF SETTINGS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Streak5Colors.Surface,
            titleContentColor = Streak5Colors.Primary,
            textContentColor = Streak5Colors.Secondary,
            title = { Text("Rename task", style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { if (it.length <= StreakRepository.MAX_TITLE_LENGTH) renameText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Streak5Colors.Primary,
                        unfocusedBorderColor = Streak5Colors.Border,
                        focusedTextColor = Streak5Colors.Primary,
                        unfocusedTextColor = Streak5Colors.Primary,
                        cursorColor = Streak5Colors.Primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameTask(target.snapshot.id, renameText)
                        renameTarget = null
                    }
                ) {
                    Text("SAVE", color = Streak5Colors.Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("CANCEL", color = Streak5Colors.Secondary)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Streak5Colors.Surface,
            titleContentColor = Streak5Colors.Primary,
            textContentColor = Streak5Colors.Secondary,
            title = { Text("Delete task?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "Remove \"${target.snapshot.title}\" and all its streak history? This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(target.snapshot.id)
                        deleteTarget = null
                    }
                ) {
                    Text("DELETE", color = Streak5Colors.Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("CANCEL", color = Streak5Colors.Secondary)
                }
            }
        )
    }

    // Start Time Picker Dialog
    if (pickingStart) {
        MonochromeTimePickerDialog(
            title = "Active Window Start",
            initialMinutes = uiState.settings.activeStartMinutes,
            onDismiss = { pickingStart = false },
            onConfirm = { mins ->
                val end = uiState.settings.activeEndMinutes.coerceAtLeast((mins + 60).coerceAtMost(1439))
                onSetWindow(mins, end)
                pickingStart = false
            }
        )
    }

    // End Time Picker Dialog
    if (pickingEnd) {
        MonochromeTimePickerDialog(
            title = "Active Window End",
            initialMinutes = uiState.settings.activeEndMinutes,
            onDismiss = { pickingEnd = false },
            onConfirm = { mins ->
                val start = uiState.settings.activeStartMinutes.coerceAtMost((mins - 60).coerceAtLeast(0))
                onSetWindow(start, mins)
                pickingEnd = false
            }
        )
    }
}

@Composable
private fun IconTextAction(
    text: String,
    enabled: Boolean,
    small: Boolean = false,
    onClick: () -> Unit
) {
    Text(
        text = text,
        style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleMedium,
        color = if (enabled) Streak5Colors.Secondary else Streak5Colors.Border,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    )
}

@Composable
private fun WindowTimeButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Streak5Colors.Background)
            .border(1.dp, Streak5Colors.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Streak5Colors.Secondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 20.sp,
                fontFeatureSettings = "tnum"
            ),
            color = Streak5Colors.Primary
        )
    }
}

@Composable
private fun StatusChip(
    label: String,
    ok: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (ok) Streak5Colors.Primary else Streak5Colors.Background)
            .border(1.dp, if (ok) Streak5Colors.Primary else Streak5Colors.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) Streak5Colors.OnWhite else Streak5Colors.Secondary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (ok) "OK" else "FIX",
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) Streak5Colors.OnWhite else Streak5Colors.Muted
        )
    }
}

@Composable
private fun BulletItem(text: String) {
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(
            text = "—",
            style = MaterialTheme.typography.bodySmall,
            color = Streak5Colors.Muted,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Streak5Colors.Secondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonochromeTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Streak5Colors.Surface,
        titleContentColor = Streak5Colors.Primary,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Streak5Colors.Background,
                        clockDialSelectedContentColor = Streak5Colors.OnWhite,
                        clockDialUnselectedContentColor = Streak5Colors.Secondary,
                        selectorColor = Streak5Colors.Primary,
                        containerColor = Streak5Colors.Surface,
                        timeSelectorSelectedContainerColor = Streak5Colors.Primary,
                        timeSelectorSelectedContentColor = Streak5Colors.OnWhite,
                        timeSelectorUnselectedContainerColor = Streak5Colors.Background,
                        timeSelectorUnselectedContentColor = Streak5Colors.Primary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("SET", color = Streak5Colors.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Streak5Colors.Secondary)
            }
        }
    )
}
