package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppPreferences
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tutorPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tutor_ledger_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val DEFAULT_REQUIRED_DAYS = intPreferencesKey("default_required_days")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val DEMO_DATA_SEEDED = booleanPreferencesKey("demo_data_seeded")
    }

    val preferencesFlow: Flow<AppPreferences> = context.tutorPrefsDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "৳",
            defaultRequiredDays = prefs[Keys.DEFAULT_REQUIRED_DAYS] ?: 12,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            demoDataSeeded = prefs[Keys.DEMO_DATA_SEEDED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tutorPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.tutorPrefsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setDefaultRequiredDays(days: Int) {
        context.tutorPrefsDataStore.edit { it[Keys.DEFAULT_REQUIRED_DAYS] = days.coerceIn(1, 60) }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.tutorPrefsDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun markDemoSeeded() {
        context.tutorPrefsDataStore.edit { it[Keys.DEMO_DATA_SEEDED] = true }
    }
}
