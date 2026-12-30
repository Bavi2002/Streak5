package com.streak5.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.streak5.app.Streak5App
import com.streak5.app.data.AddTaskResult
import com.streak5.app.data.AppSettings
import com.streak5.app.data.StreakRepository
import com.streak5.app.domain.NotificationSchedulePlanner
import com.streak5.app.domain.StreakCalculator
import com.streak5.app.domain.TaskSnapshot
import com.streak5.app.notifications.NotificationHelper
import com.streak5.app.notifications.NotificationScheduler
import com.streak5.app.widget.Streak5WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class AppTab {
    STREAKS,
    TASKS
}

data class TaskStatItem(
    val snapshot: TaskSnapshot,
    val doneToday: Boolean,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalCompletions: Int,
    val rate30Days: Float,
    val last7States: List<Boolean>
)

data class AppUiState(
    val loaded: Boolean = false,
    val tasks: List<TaskStatItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
    val selectedTab: AppTab = AppTab.STREAKS,
    val reliability: ReliabilityStatus = ReliabilityStatus(),
    val statusMessage: String? = null
) {
    val showOnboarding: Boolean
        get() = loaded && (!settings.onboardingDone || tasks.isEmpty())

    val completedTodayCount: Int
        get() = tasks.count { it.doneToday }

    val dailySlots: List<LocalTime>
        get() = NotificationSchedulePlanner.computeDailySlots(
            startMinutes = settings.activeStartMinutes,
            endMinutes = settings.activeEndMinutes
        )
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as Streak5App
    private val selectedTab = MutableStateFlow(AppTab.STREAKS)
    private val reliability = MutableStateFlow(ReliabilityHelper.checkStatus(application))
    private val statusMessage = MutableStateFlow<String?>(null)
    private val todayFlow = MutableStateFlow(LocalDate.now(ZoneId.systemDefault()))

    val uiState: StateFlow<AppUiState> = combine(
        app.repository.taskSnapshotsFlow,
        app.settingsStore.settingsFlow,
        selectedTab,
        reliability,
        combine(todayFlow, statusMessage) { t, m -> t to m }
    ) { snapshots, settings, tab, rel, (today, msg) ->
        val items = snapshots.map { snap ->
            TaskStatItem(
                snapshot = snap,
                doneToday = snap.isCompletedOn(today),
                currentStreak = StreakCalculator.currentStreak(snap.completedDays, today),
                longestStreak = StreakCalculator.longestStreak(snap.completedDays),
                totalCompletions = StreakCalculator.totalCompletions(snap.completedDays),
                rate30Days = StreakCalculator.completionRateLast30Days(snap.completedDays, today, snap.createdAt),
                last7States = StreakCalculator.last7DaysStates(snap.completedDays, today)
            )
        }
        AppUiState(
            loaded = true,
            tasks = items,
            settings = settings,
            today = today,
            selectedTab = tab,
            reliability = rel,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState()
    )

    fun refreshRuntimeStatus() {
        todayFlow.value = LocalDate.now(ZoneId.systemDefault())
        reliability.value = ReliabilityHelper.checkStatus(app)
        viewModelScope.launch(Dispatchers.IO) {
            Streak5WidgetUpdater.updateAll(app)
            NotificationScheduler.reconcileToday(app)
        }
    }

    fun selectTab(tab: AppTab) {
        selectedTab.value = tab
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun addTask(title: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val today = LocalDate.now(ZoneId.systemDefault())
            val result = withContext(Dispatchers.IO) {
                app.repository.addTask(title, today)
            }
            when (result) {
                is AddTaskResult.Added -> {
                    syncWidgetAndAlarms()
                    onSuccess()
                }
                AddTaskResult.BlankTitle -> statusMessage.value = "Enter a task name."
                AddTaskResult.LimitReached -> statusMessage.value = "Max ${StreakRepository.MAX_ACTIVE_TASKS} daily tasks reached."
            }
        }
    }

    fun renameTask(taskId: Long, newTitle: String) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                app.repository.renameTask(taskId, newTitle)
            }
            if (ok) {
                syncWidgetAndAlarms()
            } else {
                statusMessage.value = "Task name cannot be blank."
            }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                app.repository.deleteTask(taskId)
            }
            syncWidgetAndAlarms()
        }
    }

    fun moveTaskUp(taskId: Long) {
        viewModelScope.launch {
            val changed = withContext(Dispatchers.IO) {
                app.repository.moveTaskUp(taskId)
            }
            if (changed) syncWidgetAndAlarms()
        }
    }

    fun moveTaskDown(taskId: Long) {
        viewModelScope.launch {
            val changed = withContext(Dispatchers.IO) {
                app.repository.moveTaskDown(taskId)
            }
            if (changed) syncWidgetAndAlarms()
        }
    }

    fun toggleToday(taskId: Long) {
        viewModelScope.launch {
            val today = LocalDate.now(ZoneId.systemDefault())
            todayFlow.value = today
            withContext(Dispatchers.IO) {
                app.repository.toggleCompletion(taskId, today)
            }
            syncWidgetAndAlarms()
        }
    }

    fun setActiveWindow(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                app.settingsStore.setActiveWindow(startMinutes, endMinutes)
                NotificationScheduler.reconcileToday(app)
            }
        }
    }

    fun setNudgesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                app.settingsStore.setNudgesEnabled(enabled)
                NotificationScheduler.reconcileToday(app)
            }
        }
    }

    fun finishOnboarding() {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { app.repository.getActiveTaskCount() }
            if (count == 0) {
                statusMessage.value = "Add at least 1 daily task to continue."
                return@launch
            }
            withContext(Dispatchers.IO) {
                app.settingsStore.setOnboardingDone(true)
            }
            selectedTab.value = AppTab.STREAKS
            syncWidgetAndAlarms()
        }
    }

    fun sendTestNudge() {
        viewModelScope.launch {
            val sent = withContext(Dispatchers.IO) {
                NotificationHelper.sendTestNudge(app)
            }
            statusMessage.value = if (sent) {
                "Test nudge sent."
            } else {
                "Grant notification permission first."
            }
        }
    }

    fun showMessage(message: String) {
        statusMessage.value = message
    }

    private fun syncWidgetAndAlarms() {
        viewModelScope.launch(Dispatchers.IO) {
            Streak5WidgetUpdater.updateAll(app)
            NotificationScheduler.reconcileToday(app)
        }
    }
}
