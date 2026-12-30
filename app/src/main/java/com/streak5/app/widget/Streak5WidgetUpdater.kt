package com.streak5.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object Streak5WidgetUpdater {

    private val updateMutex = Mutex()

    suspend fun updateAll(context: Context) {
        updateMutex.withLock {
            val appContext = context.applicationContext
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(Streak5Widget::class.java)
            if (glanceIds.isEmpty()) return@withLock

            val widget = Streak5Widget()
            val revision = System.nanoTime()
            glanceIds.forEach { id ->
                runCatching {
                    updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, id) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[Streak5Widget.REVISION_KEY] = revision
                        }
                    }
                    widget.update(appContext, id)
                }
            }
        }
    }
}
