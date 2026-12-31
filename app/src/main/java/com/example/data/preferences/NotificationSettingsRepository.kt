package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationHistoryEntity
import com.example.data.local.ReminderDispatchStateEntity
import com.example.data.local.TutorNotificationOverrideEntity
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationHistoryEntry
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.domain.notifications.ReminderDispatchState
import com.example.domain.notifications.TutorNotificationOverride
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.smartNotifDataStore: DataStore<Preferences> by preferencesDataStore(name = "tutor_pay_smart_notifications")

class NotificationSettingsRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private object Keys {
        val SETTINGS_JSON = stringPreferencesKey("smart_notification_settings_json")
    }

    private val historyDao = database.notificationHistoryDao()
    private val dispatchDao = database.reminderDispatchDao()
    private val overrideDao = database.tutorNotificationOverrideDao()

    val settingsFlow: Flow<GlobalNotificationSettings> = context.smartNotifDataStore.data.map { prefs ->
        NotificationJsonCodec.decodeSettings(prefs[Keys.SETTINGS_JSON])
    }

    val historyFlow: Flow<List<NotificationHistoryEntry>> = historyDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val unreadCountFlow: Flow<Int> = historyDao.observeUnreadCount()

    val overridesFlow: Flow<Map<Long, TutorNotificationOverride>> = overrideDao.observeAll().map { list ->
        list.associate { it.teacherId to it.toDomain() }
    }

    suspend fun getSettingsOnce(): GlobalNotificationSettings = settingsFlow.first()

    suspend fun saveSettings(settings: GlobalNotificationSettings) {
        val encoded = NotificationJsonCodec.encodeSettings(settings)
        context.smartNotifDataStore.edit { it[Keys.SETTINGS_JSON] = encoded }
    }

    suspend fun updateSettings(transform: (GlobalNotificationSettings) -> GlobalNotificationSettings): GlobalNotificationSettings {
        var next = GlobalNotificationSettings()
        context.smartNotifDataStore.edit { prefs ->
            val current = NotificationJsonCodec.decodeSettings(prefs[Keys.SETTINGS_JSON])
            next = transform(current)
            prefs[Keys.SETTINGS_JSON] = NotificationJsonCodec.encodeSettings(next)
        }
        return next
    }

    // --- Tutor Overrides ---
    suspend fun getOverridesOnce(): Map<Long, TutorNotificationOverride> =
        overrideDao.getAllOnce().associate { it.teacherId to it.toDomain() }

    suspend fun saveTutorOverride(override: TutorNotificationOverride) {
        overrideDao.upsert(TutorNotificationOverrideEntity.fromDomain(override))
    }

    suspend fun resetTutorOverride(teacherId: Long) {
        overrideDao.deleteByTeacherId(teacherId)
    }

    // --- History ---
    suspend fun addHistoryEntry(entry: NotificationHistoryEntry): Long =
        historyDao.insert(NotificationHistoryEntity.fromDomain(entry))

    suspend fun markHistoryRead(id: Long) = historyDao.markRead(id)

    suspend fun setHistoryRead(id: Long, isRead: Boolean) = historyDao.setRead(id, isRead)

    suspend fun markAllHistoryRead() = historyDao.markAllRead()

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistory() = historyDao.clearAll()

    // --- Dispatch Deduplication State ---
    suspend fun getRecentDispatchStates(minEpochDay: Long): List<ReminderDispatchState> =
        dispatchDao.getRecentStates(minEpochDay).map { it.toDomain() }

    suspend fun upsertDispatchStates(states: List<ReminderDispatchState>) {
        if (states.isEmpty()) return
        dispatchDao.upsertAll(states.map { ReminderDispatchStateEntity.fromDomain(it) })
    }

    suspend fun markEntryResolved(teacherId: Long, epochDay: Long, category: NotificationCategory) {
        dispatchDao.markResolved(teacherId, epochDay, category.name)
    }

    suspend fun markCategoryResolvedForTeacher(teacherId: Long, category: NotificationCategory) {
        dispatchDao.markResolvedAllDays(teacherId, category.name)
    }

    suspend fun pruneDispatchStates(minEpochDay: Long) {
        dispatchDao.pruneOlderThan(minEpochDay)
    }

    // --- Granular Resets (NEVER touches tutors, attendance, payments, snapshots, or user profile!) ---
    suspend fun resetSchedulesOnly() {
        updateSettings { current ->
            val defaults = GlobalNotificationSettings()
            val updatedCats = current.categories.mapValues { (cat, cfg) ->
                val defCfg = defaults.categoryConfig(cat)
                cfg.copy(
                    schedulingMode = defCfg.schedulingMode,
                    slots = defCfg.slots,
                    intervalMinutesList = defCfg.intervalMinutesList,
                    firstDelayMinutes = defCfg.firstDelayMinutes,
                    cutoffMinutes = defCfg.cutoffMinutes,
                    stopAfterCutoff = defCfg.stopAfterCutoff,
                    maxPerDay = defCfg.maxPerDay,
                    maxPerMissingEntry = defCfg.maxPerMissingEntry,
                    minGapMinutes = defCfg.minGapMinutes,
                    repeatNextDay = defCfg.repeatNextDay,
                    rescheduleMissed = defCfg.rescheduleMissed
                )
            }
            current.copy(
                allowedDays = defaults.allowedDays,
                selectedDaysOnly = defaults.selectedDaysOnly,
                dayOverrides = emptyMap(),
                quietHours = defaults.quietHours,
                categories = updatedCats
            )
        }
    }

    suspend fun resetMessagesOnly() {
        updateSettings { current ->
            val updatedCats = current.categories.mapValues { (cat, cfg) ->
                cfg.copy(
                    englishTemplates = NotificationTemplateEngine.defaultEnglishTemplates(cat),
                    banglaTemplates = NotificationTemplateEngine.defaultBanglaTemplates(cat),
                    customTemplates = null
                )
            }
            current.copy(categories = updatedCats)
        }
    }

    suspend fun resetAllNotificationSettings() {
        saveSettings(GlobalNotificationSettings())
        overrideDao.clearAll()
        dispatchDao.clearAll()
    }
}
