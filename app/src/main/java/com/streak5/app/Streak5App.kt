package com.streak5.app

import android.app.Application
import android.content.Context
import com.streak5.app.data.AppSettingsStore
import com.streak5.app.data.Streak5Database
import com.streak5.app.data.StreakRepository
import com.streak5.app.notifications.NotificationHelper
import com.streak5.app.notifications.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class Streak5App : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: Streak5Database by lazy {
        Streak5Database.getInstance(this)
    }

    val repository: StreakRepository by lazy {
        StreakRepository(database.dao())
    }

    val settingsStore: AppSettingsStore by lazy {
        AppSettingsStore(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        applicationScope.launch {
            NotificationScheduler.reconcileToday(this@Streak5App)
        }
    }

    companion object {
        fun from(context: Context): Streak5App = context.applicationContext as Streak5App
    }
}
