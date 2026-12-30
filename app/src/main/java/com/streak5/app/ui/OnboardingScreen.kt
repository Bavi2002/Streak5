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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.streak5.app.data.StreakRepository
import com.streak5.app.ui.theme.Streak5Colors
import com.streak5.app.widget.Streak5WidgetReceiver
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    uiState: AppUiState,
    onAddTask: (String, () -> Unit) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRefreshStatus: () -> Unit,
    onMessage: (String) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    val count = uiState.tasks.size
    val canAdd = count < StreakRepository.MAX_ACTIVE_TASKS

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshStatus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Streak5Colors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Text(
            text = "STREAK5",
            style = MaterialTheme.typography.labelMedium,
            color = Streak5Colors.Secondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Add up to 5 daily habits.",
            style = MaterialTheme.typography.headlineMedium,
            color = Streak5Colors.Primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Keep titles short (~22 chars max) so they fit cleanly inside the 4×2 home screen widget.",
            style = MaterialTheme.typography.bodySmall,
            color = Streak5Colors.Secondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Task Input + Add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= StreakRepository.MAX_TITLE_LENGTH) input = it },
                enabled = canAdd,
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (canAdd) "e.g. 20 min run" else "5/5 limit reached",
                        color = Streak5Colors.Muted
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canAdd && input.isNotBlank()) {
                            onAddTask(input) { input = "" }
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
                onClick = { onAddTask(input) { input = "" } },
                enabled = canAdd && input.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Streak5Colors.Primary,
                    contentColor = Streak5Colors.OnWhite,
                    disabledContainerColor = Streak5Colors.Border,
                    disabledContentColor = Streak5Colors.Muted
                ),
                modifier = Modifier.height(54.dp)
            ) {
                Text(text = "ADD", fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Counter chips 1/5..5/5
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (slot in 1..StreakRepository.MAX_ACTIVE_TASKS) {
                val filled = slot <= count
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (filled) Streak5Colors.Primary else Streak5Colors.Surface)
                        .border(
                            width = 1.dp,
                            color = if (filled) Streak5Colors.Primary else Streak5Colors.Border,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$slot/5",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (filled) Streak5Colors.OnWhite else Streak5Colors.Muted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (uiState.tasks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = Streak5Colors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Streak5Colors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    uiState.tasks.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = Streak5Colors.Secondary,
                                modifier = Modifier.width(22.dp)
                            )
                            Text(
                                text = item.snapshot.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Streak5Colors.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "×",
                                fontSize = 18.sp,
                                color = Streak5Colors.Secondary,
                                modifier = Modifier
                                    .clickable { onDeleteTask(item.snapshot.id) }
                                    .padding(horizontal = 6.dp)
                            )
                        }
                        if (index < uiState.tasks.lastIndex) {
                            HorizontalDivider(color = Streak5Colors.Border, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "SETUP",
            style = MaterialTheme.typography.labelMedium,
            color = Streak5Colors.Secondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        SetupActionRow(
            title = "Enable Notifications",
            subtitle = "Whole-day dynamic accountability nudges",
            granted = uiState.reliability.notificationsGranted,
            buttonText = if (uiState.reliability.notificationsGranted) "GRANTED" else "ENABLE",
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

        Spacer(modifier = Modifier.height(8.dp))

        SetupActionRow(
            title = "Allow Exact Timing",
            subtitle = "Optional — fires nudges on the minute",
            granted = uiState.reliability.exactAlarmsGranted,
            buttonText = if (uiState.reliability.exactAlarmsGranted) "GRANTED" else "ALLOW",
            onClick = { ReliabilityHelper.openExactAlarmSettings(context) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        SetupActionRow(
            title = "Pin 4×2 Widget",
            subtitle = "Your primary daily check-off surface",
            granted = false,
            buttonText = "PIN",
            onClick = {
                scope.launch {
                    val requested = runCatching {
                        GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                            receiver = Streak5WidgetReceiver::class.java
                        )
                    }.getOrDefault(false)
                    if (!requested) {
                        onMessage("Long-press home screen → Widgets → Streak5 (4×2).")
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Concise Samsung One UI reliability checklist
        Surface(
            color = Streak5Colors.Surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Streak5Colors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "SAMSUNG ONE UI CHECKLIST",
                    style = MaterialTheme.typography.labelSmall,
                    color = Streak5Colors.Secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChecklistLine("Battery → Background usage limits → Never sleeping apps → Add Streak5")
                ChecklistLine("Apps → Streak5 → Battery → Unrestricted")
                ChecklistLine("Turn off \"Remove permissions if app is unused\"")
                ChecklistLine("Device care → Memory → Excluded apps → Add Streak5")
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onFinish,
            enabled = count > 0,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Streak5Colors.Primary,
                contentColor = Streak5Colors.OnWhite,
                disabledContainerColor = Streak5Colors.Border,
                disabledContentColor = Streak5Colors.Muted
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "FINISH",
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun SetupActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Surface(
        color = Streak5Colors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Streak5Colors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Streak5Colors.Primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Streak5Colors.Secondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (granted) Streak5Colors.Border else Streak5Colors.Primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (granted) Streak5Colors.Background else Streak5Colors.Primary,
                    contentColor = if (granted) Streak5Colors.Secondary else Streak5Colors.OnWhite
                )
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ChecklistLine(text: String) {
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
