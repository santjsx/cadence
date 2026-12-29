package com.tracker2027.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tracker2027.core.domain.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tracker_2027_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val reminderHour: Int = 22,
    val reminderMinute: Int = 0,
    val graceCutoff2Am: Boolean = true,
    val soundEffects: Boolean = true,
    val matiksShortcut: Boolean = true,
    val onboardingCompleted: Boolean = true,
    val simulatedTodayIso: String? = "2027-01-19"
) {
    val reminderFormatted: String
        get() = "%02d:%02d".format(reminderHour, reminderMinute)
}

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val GRACE_CUTOFF = booleanPreferencesKey("grace_cutoff_2am")
        val SOUND_FX = booleanPreferencesKey("sound_fx")
        val MATIKS = booleanPreferencesKey("matiks_shortcut")
        val ONBOARDED = booleanPreferencesKey("onboarding_completed")
        val SIM_TODAY = stringPreferencesKey("simulated_today_iso")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK
        val sim = prefs[Keys.SIM_TODAY]
        UserPreferences(
            themeMode = theme,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 22,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            graceCutoff2Am = prefs[Keys.GRACE_CUTOFF] ?: true,
            soundEffects = prefs[Keys.SOUND_FX] ?: true,
            matiksShortcut = prefs[Keys.MATIKS] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDED] ?: false,
            simulatedTodayIso = if (sim.isNullOrBlank()) null else sim
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setGraceCutoff2Am(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GRACE_CUTOFF] = enabled }
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_FX] = enabled }
    }

    suspend fun setMatiksShortcut(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MATIKS] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = completed }
    }

    suspend fun setSimulatedTodayIso(iso: String?) {
        context.dataStore.edit {
            if (iso == null) it.remove(Keys.SIM_TODAY)
            else it[Keys.SIM_TODAY] = iso
        }
    }
}
