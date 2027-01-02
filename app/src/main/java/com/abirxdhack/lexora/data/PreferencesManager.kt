package com.abirxdhack.lexora.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "lexora_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val READING_SIZE = stringPreferencesKey("reading_size")
        val AUDIO_ACCENT = stringPreferencesKey("audio_accent")
        val AUTO_PRONUNCIATION = booleanPreferencesKey("auto_pronunciation")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SEARCH_SUGGESTIONS = booleanPreferencesKey("search_suggestions")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val EXAMPLE_HIGHLIGHTING = booleanPreferencesKey("example_highlighting")
        val DAILY_VOCABULARY = booleanPreferencesKey("daily_vocabulary")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val STUDY_TIME_SECONDS = longPreferencesKey("study_time_seconds")
    }

    val themeMode: Flow<ThemeMode> = context.lexoraDataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val readingSize: Flow<ReadingSize> = context.lexoraDataStore.data.map { prefs ->
        ReadingSize.fromKey(prefs[Keys.READING_SIZE])
    }

    val audioAccent: Flow<AudioAccent> = context.lexoraDataStore.data.map { prefs ->
        AudioAccent.fromKey(prefs[Keys.AUDIO_ACCENT])
    }

    val autoPronunciation: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.AUTO_PRONUNCIATION] ?: false
    }

    val hapticFeedback: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.HAPTIC_FEEDBACK] ?: true
    }

    val searchSuggestions: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.SEARCH_SUGGESTIONS] ?: true
    }

    val keepScreenAwake: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.KEEP_SCREEN_AWAKE] ?: false
    }

    val exampleHighlighting: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.EXAMPLE_HIGHLIGHTING] ?: true
    }

    val dailyVocabulary: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.DAILY_VOCABULARY] ?: true
    }

    val notificationsEnabled: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: false
    }

    val dailyReminderEnabled: Flow<Boolean> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.DAILY_REMINDER_ENABLED] ?: false
    }

    val studyTimeSeconds: Flow<Long> = context.lexoraDataStore.data.map { prefs ->
        prefs[Keys.STUDY_TIME_SECONDS] ?: 0L
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setReadingSize(size: ReadingSize) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.READING_SIZE] = size.key }
    }

    suspend fun setAudioAccent(accent: AudioAccent) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.AUDIO_ACCENT] = accent.key }
    }

    suspend fun setAutoPronunciation(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.AUTO_PRONUNCIATION] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setSearchSuggestions(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.SEARCH_SUGGESTIONS] = enabled }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun setExampleHighlighting(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.EXAMPLE_HIGHLIGHTING] = enabled }
    }

    suspend fun setDailyVocabulary(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.DAILY_VOCABULARY] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.DAILY_REMINDER_ENABLED] = enabled }
    }

    suspend fun addStudySeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.lexoraDataStore.edit { prefs ->
            prefs[Keys.STUDY_TIME_SECONDS] = (prefs[Keys.STUDY_TIME_SECONDS] ?: 0L) + deltaSeconds
        }
    }

    suspend fun resetStudyTime() {
        context.lexoraDataStore.edit { prefs -> prefs[Keys.STUDY_TIME_SECONDS] = 0L }
    }
}
