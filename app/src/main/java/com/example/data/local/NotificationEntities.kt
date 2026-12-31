package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.preferences.NotificationJsonCodec
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationHistoryEntry
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.domain.notifications.ReminderDispatchState
import com.example.domain.notifications.SchedulingMode
import com.example.domain.notifications.TutorNotificationOverride
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "notification_history",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["category"]),
        Index(value = ["teacherId"]),
        Index(value = ["isRead"])
    ]
)
data class NotificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val teacherId: Long?,
    val teacherName: String,
    val category: String,
    val title: String,
    val body: String,
    val reminderNumber: Int,
    val epochDay: Long,
    val timestampMillis: Long,
    val isRead: Boolean,
    val deepLinkRoute: String,
    val dedupKey: String
) {
    fun toDomain(): NotificationHistoryEntry = NotificationHistoryEntry(
        id = id,
        teacherId = teacherId,
        teacherName = teacherName,
        category = NotificationCategory.fromName(category),
        title = title,
        body = body,
        reminderNumber = reminderNumber,
        epochDay = epochDay,
        timestampMillis = timestampMillis,
        isRead = isRead,
        deepLinkRoute = deepLinkRoute,
        dedupKey = dedupKey
    )

    companion object {
        fun fromDomain(entry: NotificationHistoryEntry): NotificationHistoryEntity = NotificationHistoryEntity(
            id = entry.id,
            teacherId = entry.teacherId,
            teacherName = entry.teacherName,
            category = entry.category.name,
            title = entry.title,
            body = entry.body,
            reminderNumber = entry.reminderNumber,
            epochDay = entry.epochDay,
            timestampMillis = entry.timestampMillis,
            isRead = entry.isRead,
            deepLinkRoute = entry.deepLinkRoute,
            dedupKey = entry.dedupKey
        )
    }
}

@Entity(
    tableName = "reminder_dispatch_state",
    indices = [
        Index(value = ["teacherId", "epochDay"]),
        Index(value = ["entryKey"]),
        Index(value = ["resolved"])
    ]
)
data class ReminderDispatchStateEntity(
    @PrimaryKey val dedupKey: String,
    val teacherId: Long,
    val epochDay: Long,
    val category: String,
    val entryKey: String,
    val reminderCount: Int,
    val lastSentMillis: Long,
    val resolved: Boolean,
    val postponedUntilMillis: Long?
) {
    fun toDomain(): ReminderDispatchState = ReminderDispatchState(
        dedupKey = dedupKey,
        teacherId = teacherId,
        epochDay = epochDay,
        category = NotificationCategory.fromName(category),
        entryKey = entryKey,
        reminderCount = reminderCount,
        lastSentMillis = lastSentMillis,
        resolved = resolved,
        postponedUntilMillis = postponedUntilMillis
    )

    companion object {
        fun fromDomain(s: ReminderDispatchState): ReminderDispatchStateEntity = ReminderDispatchStateEntity(
            dedupKey = s.dedupKey,
            teacherId = s.teacherId,
            epochDay = s.epochDay,
            category = s.category.name,
            entryKey = s.entryKey,
            reminderCount = s.reminderCount,
            lastSentMillis = s.lastSentMillis,
            resolved = s.resolved,
            postponedUntilMillis = s.postponedUntilMillis
        )
    }
}

@Entity(
    tableName = "tutor_notification_overrides",
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TutorNotificationOverrideEntity(
    @PrimaryKey val teacherId: Long,
    val useCustomSettings: Boolean,
    val enabled: Boolean,
    val schedulingMode: String?,
    val customSlotsJson: String?,
    val intervalMinutesCsv: String?,
    val firstDelayMinutes: Int?,
    val cutoffMinutes: Int?,
    val maxPerDay: Int?,
    val minGapMinutes: Int?,
    val maxPerMissingEntry: Int?,
    val allowedDaysCsv: String?,
    val quietHoursEnabled: Boolean?,
    val quietStartMinutes: Int?,
    val quietEndMinutes: Int?,
    val languageMode: String?,
    val customTemplatesJson: String?,
    val soundEnabled: Boolean?,
    val soundUri: String?,
    val soundTitle: String?,
    val vibrationEnabled: Boolean?
) {
    fun toDomain(): TutorNotificationOverride = TutorNotificationOverride(
        teacherId = teacherId,
        useCustomSettings = useCustomSettings,
        enabled = enabled,
        schedulingMode = schedulingMode?.let { SchedulingMode.fromName(it) },
        customSlots = customSlotsJson?.let { raw ->
            runCatching { NotificationJsonCodec.decodeSlots(JSONArray(raw)) }.getOrNull()
        },
        intervalMinutesList = intervalMinutesCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.filter { it > 0 },
        firstDelayMinutes = firstDelayMinutes,
        cutoffMinutes = cutoffMinutes,
        maxPerDay = maxPerDay,
        minGapMinutes = minGapMinutes,
        maxPerMissingEntry = maxPerMissingEntry,
        allowedDays = allowedDaysCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.filter { it in 1..7 }?.toSet(),
        quietHoursEnabled = quietHoursEnabled,
        quietStartMinutes = quietStartMinutes,
        quietEndMinutes = quietEndMinutes,
        languageMode = languageMode?.let { NotificationLanguageMode.fromName(it) },
        customTemplates = customTemplatesJson?.let { raw ->
            runCatching {
                NotificationJsonCodec.decodeTemplates(
                    JSONObject(raw),
                    NotificationTemplateEngine.defaultEnglishTemplates(NotificationCategory.MISSING_ENTRY)
                )
            }.getOrNull()
        },
        soundEnabled = soundEnabled,
        soundUri = soundUri,
        soundTitle = soundTitle,
        vibrationEnabled = vibrationEnabled
    )

    companion object {
        fun fromDomain(o: TutorNotificationOverride): TutorNotificationOverrideEntity = TutorNotificationOverrideEntity(
            teacherId = o.teacherId,
            useCustomSettings = o.useCustomSettings,
            enabled = o.enabled,
            schedulingMode = o.schedulingMode?.name,
            customSlotsJson = o.customSlots?.let { NotificationJsonCodec.encodeSlots(it).toString() },
            intervalMinutesCsv = o.intervalMinutesList?.filter { it > 0 }?.joinToString(","),
            firstDelayMinutes = o.firstDelayMinutes,
            cutoffMinutes = o.cutoffMinutes,
            maxPerDay = o.maxPerDay,
            minGapMinutes = o.minGapMinutes,
            maxPerMissingEntry = o.maxPerMissingEntry,
            allowedDaysCsv = o.allowedDays?.sorted()?.joinToString(","),
            quietHoursEnabled = o.quietHoursEnabled,
            quietStartMinutes = o.quietStartMinutes,
            quietEndMinutes = o.quietEndMinutes,
            languageMode = o.languageMode?.name,
            customTemplatesJson = o.customTemplates?.let { NotificationJsonCodec.encodeTemplates(it).toString() },
            soundEnabled = o.soundEnabled,
            soundUri = o.soundUri,
            soundTitle = o.soundTitle,
            vibrationEnabled = o.vibrationEnabled
        )
    }
}
