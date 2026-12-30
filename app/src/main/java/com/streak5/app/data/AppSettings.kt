package com.streak5.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "streak5_settings")

data class AppSettings(
    val activeStartMinutes: Int = DEFAULT_START_MINUTES,
    val activeEndMinutes: Int = DEFAULT_END_MINUTES,
    val nudgesEnabled: Boolean = true,
    val onboardingDone: Boolean = false
) {
    companion object {
        const val DEFAULT_START_MINUTES = 510  // 08:30
        const val DEFAULT_END_MINUTES = 1320   // 22:00
    }
}

class AppSettingsStore(private val context: Context) {

    private object Keys {
        val ACTIVE_START_MINUTES = intPreferencesKey("active_start_minutes")
        val ACTIVE_END_MINUTES = intPreferencesKey("active_end_minutes")
        val NUDGES_ENABLED = booleanPreferencesKey("nudges_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            AppSettings(
                activeStartMinutes = (prefs[Keys.ACTIVE_START_MINUTES] ?: AppSettings.DEFAULT_START_MINUTES)
                    .coerceIn(0, 1439),
                activeEndMinutes = (prefs[Keys.ACTIVE_END_MINUTES] ?: AppSettings.DEFAULT_END_MINUTES)
                    .coerceIn(0, 1439),
                nudgesEnabled = prefs[Keys.NUDGES_ENABLED] ?: true,
                onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false
            )
        }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setActiveWindow(startMinutes: Int, endMinutes: Int) {
        val safeStart = startMinutes.coerceIn(0, 1439 - 60)
        val safeEnd = endMinutes.coerceIn(safeStart + 60, 1439)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_START_MINUTES] = safeStart
            prefs[Keys.ACTIVE_END_MINUTES] = safeEnd
        }
    }

    suspend fun setNudgesEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NUDGES_ENABLED] = enabled
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = done
        }
    }
}
