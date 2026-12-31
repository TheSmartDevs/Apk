package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationHistoryDao {
    @Query("SELECT * FROM notification_history ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<NotificationHistoryEntity>>

    @Query("SELECT COUNT(*) FROM notification_history WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationHistoryEntity): Long

    @Query("UPDATE notification_history SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notification_history SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE notification_history SET isRead = :isRead WHERE id = :id")
    suspend fun setRead(id: Long, isRead: Boolean)

    @Query("DELETE FROM notification_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notification_history")
    suspend fun clearAll()
}

@Dao
interface ReminderDispatchDao {
    @Query("SELECT * FROM reminder_dispatch_state WHERE epochDay >= :minEpochDay")
    suspend fun getRecentStates(minEpochDay: Long): List<ReminderDispatchStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ReminderDispatchStateEntity>)

    @Query("UPDATE reminder_dispatch_state SET resolved = 1, postponedUntilMillis = NULL WHERE teacherId = :teacherId AND epochDay = :epochDay AND category = :category")
    suspend fun markResolved(teacherId: Long, epochDay: Long, category: String)

    @Query("UPDATE reminder_dispatch_state SET resolved = 1, postponedUntilMillis = NULL WHERE teacherId = :teacherId AND category = :category")
    suspend fun markResolvedAllDays(teacherId: Long, category: String)

    @Query("DELETE FROM reminder_dispatch_state WHERE epochDay < :minEpochDay")
    suspend fun pruneOlderThan(minEpochDay: Long)

    @Query("DELETE FROM reminder_dispatch_state")
    suspend fun clearAll()
}

@Dao
interface TutorNotificationOverrideDao {
    @Query("SELECT * FROM tutor_notification_overrides")
    fun observeAll(): Flow<List<TutorNotificationOverrideEntity>>

    @Query("SELECT * FROM tutor_notification_overrides")
    suspend fun getAllOnce(): List<TutorNotificationOverrideEntity>

    @Query("SELECT * FROM tutor_notification_overrides WHERE teacherId = :teacherId LIMIT 1")
    suspend fun getByTeacherId(teacherId: Long): TutorNotificationOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TutorNotificationOverrideEntity)

    @Query("DELETE FROM tutor_notification_overrides WHERE teacherId = :teacherId")
    suspend fun deleteByTeacherId(teacherId: Long)

    @Query("DELETE FROM tutor_notification_overrides")
    suspend fun clearAll()
}
