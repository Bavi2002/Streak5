package com.streak5.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streak5.app.ui.AppTab
import com.streak5.app.ui.MainScreen
import com.streak5.app.ui.MainViewModel
import com.streak5.app.ui.OnboardingScreen
import com.streak5.app.ui.theme.Streak5Colors
import com.streak5.app.ui.theme.Streak5Theme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0A0A")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0A0A"))
        )
        handleTabIntent(intent)

        setContent {
            Streak5Theme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.statusMessage) {
                    val msg = uiState.statusMessage ?: return@LaunchedEffect
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearStatusMessage()
                }

                when {
                    !uiState.loaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Streak5Colors.Background)
                        )
                    }
                    uiState.showOnboarding -> {
                        OnboardingScreen(
                            uiState = uiState,
                            onAddTask = viewModel::addTask,
                            onDeleteTask = viewModel::deleteTask,
                            onRefreshStatus = viewModel::refreshRuntimeStatus,
                            onMessage = viewModel::showMessage,
                            onFinish = viewModel::finishOnboarding
                        )
                    }
                    else -> {
                        MainScreen(
                            uiState = uiState,
                            onSelectTab = viewModel::selectTab,
                            onToggleToday = viewModel::toggleToday,
                            onAddTask = viewModel::addTask,
                            onRenameTask = viewModel::renameTask,
                            onDeleteTask = viewModel::deleteTask,
                            onMoveUp = viewModel::moveTaskUp,
                            onMoveDown = viewModel::moveTaskDown,
                            onSetWindow = viewModel::setActiveWindow,
                            onSetNudgesEnabled = viewModel::setNudgesEnabled,
                            onSendTestNudge = viewModel::sendTestNudge,
                            onRefreshStatus = viewModel::refreshRuntimeStatus
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTabIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshRuntimeStatus()
    }

    private fun handleTabIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_OPEN_TAB)) {
            TAB_TASKS -> viewModel.selectTab(AppTab.TASKS)
            TAB_STREAKS -> viewModel.selectTab(AppTab.STREAKS)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_STREAKS = "streaks"
        const val TAB_TASKS = "tasks"
    }
}
