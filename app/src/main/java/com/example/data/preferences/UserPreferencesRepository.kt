package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AppPreferences
import com.example.domain.ThemeMode
import com.example.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tutorPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tutor_ledger_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LAST_PDF_LANGUAGE = stringPreferencesKey("last_pdf_language")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val DEFAULT_REQUIRED_DAYS = intPreferencesKey("default_required_days")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val UPCOMING_REMINDERS_ENABLED = booleanPreferencesKey("upcoming_reminders_enabled")
        val OVERDUE_REMINDERS_ENABLED = booleanPreferencesKey("overdue_reminders_enabled")
        val NOTIFICATION_PROMPT_SHOWN = booleanPreferencesKey("notification_prompt_shown")
        val DEMO_DATA_SEEDED = booleanPreferencesKey("demo_data_seeded")

        // First-time onboarding & persistent personal profile
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_FULL_NAME = stringPreferencesKey("user_full_name")
        val USER_PHONE_NUMBER = stringPreferencesKey("user_phone_number")
        val USER_ACADEMIC_CLASS = stringPreferencesKey("user_academic_class")
        val USER_DOB_EPOCH_DAY = longPreferencesKey("user_dob_epoch_day")
        val USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")
    }

    val preferencesFlow: Flow<AppPreferences> = context.tutorPrefsDataStore.data.map { prefs ->
        val profile = UserProfile(
            fullName = prefs[Keys.USER_FULL_NAME] ?: "",
            phoneNumber = prefs[Keys.USER_PHONE_NUMBER] ?: "",
            academicClass = prefs[Keys.USER_ACADEMIC_CLASS] ?: "",
            dateOfBirthEpochDay = prefs[Keys.USER_DOB_EPOCH_DAY],
            avatarPath = prefs[Keys.USER_AVATAR_PATH]?.takeIf { it.isNotBlank() }
        )
        AppPreferences(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ENGLISH.code),
            lastPdfLanguage = AppLanguage.fromCode(prefs[Keys.LAST_PDF_LANGUAGE] ?: prefs[Keys.APP_LANGUAGE] ?: AppLanguage.ENGLISH.code),
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "৳",
            defaultRequiredDays = prefs[Keys.DEFAULT_REQUIRED_DAYS] ?: 12,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            upcomingRemindersEnabled = prefs[Keys.UPCOMING_REMINDERS_ENABLED] ?: true,
            overdueRemindersEnabled = prefs[Keys.OVERDUE_REMINDERS_ENABLED] ?: true,
            notificationPromptShown = prefs[Keys.NOTIFICATION_PROMPT_SHOWN] ?: false,
            demoDataSeeded = prefs[Keys.DEMO_DATA_SEEDED] ?: false,
            onboardingCompleted = (prefs[Keys.ONBOARDING_COMPLETED] ?: false) && profile.isComplete,
            userProfile = profile
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tutorPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.tutorPrefsDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setLastPdfLanguage(language: AppLanguage) {
        context.tutorPrefsDataStore.edit { it[Keys.LAST_PDF_LANGUAGE] = language.code }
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

    suspend fun setUpcomingRemindersEnabled(enabled: Boolean) {
        context.tutorPrefsDataStore.edit { it[Keys.UPCOMING_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setOverdueRemindersEnabled(enabled: Boolean) {
        context.tutorPrefsDataStore.edit { it[Keys.OVERDUE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun markNotificationPromptShown() {
        context.tutorPrefsDataStore.edit { it[Keys.NOTIFICATION_PROMPT_SHOWN] = true }
    }

    suspend fun markDemoSeeded() {
        context.tutorPrefsDataStore.edit { it[Keys.DEMO_DATA_SEEDED] = true }
    }

    suspend fun saveUserProfile(profile: UserProfile, markOnboardingComplete: Boolean = false) {
        context.tutorPrefsDataStore.edit { prefs ->
            prefs[Keys.USER_FULL_NAME] = profile.fullName.trim()
            prefs[Keys.USER_PHONE_NUMBER] = com.example.domain.PhoneUtils.normalize(profile.phoneNumber)
            prefs[Keys.USER_ACADEMIC_CLASS] = profile.academicClass.trim()
            val dob = profile.dateOfBirthEpochDay
            if (dob != null) {
                prefs[Keys.USER_DOB_EPOCH_DAY] = dob
            } else {
                prefs.remove(Keys.USER_DOB_EPOCH_DAY)
            }
            val avatar = profile.avatarPath?.takeIf { it.isNotBlank() }
            if (avatar != null) {
                prefs[Keys.USER_AVATAR_PATH] = avatar
            } else {
                prefs.remove(Keys.USER_AVATAR_PATH)
            }
            if (markOnboardingComplete && profile.isComplete) {
                prefs[Keys.ONBOARDING_COMPLETED] = true
            }
        }
    }
}
