package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lexoraDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setReadingSize(size: ReadingSize) {
        context.lexoraDataStore.edit { prefs ->
            prefs[Keys.READING_SIZE] = size.key
        }
    }

    suspend fun setAudioAccent(accent: AudioAccent) {
        context.lexoraDataStore.edit { prefs ->
            prefs[Keys.AUDIO_ACCENT] = accent.key
        }
    }
}
