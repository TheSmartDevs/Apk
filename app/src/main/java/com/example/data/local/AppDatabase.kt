package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TeacherEntity::class,
        AttendanceRecordEntity::class,
        PaymentTransactionEntity::class,
        CalculationSnapshotEntity::class,
        NotificationHistoryEntity::class,
        ReminderDispatchStateEntity::class,
        TutorNotificationOverrideEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun teacherDao(): TeacherDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun paymentDao(): PaymentDao
    abstract fun snapshotDao(): SnapshotDao
    abstract fun notificationHistoryDao(): NotificationHistoryDao
    abstract fun reminderDispatchDao(): ReminderDispatchDao
    abstract fun tutorNotificationOverrideDao(): TutorNotificationOverrideDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Non-destructive migration from v1 to v2.
         * Preserves all existing teachers, attendance records, payments, and calculation snapshots.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notification_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `teacherId` INTEGER,
                        `teacherName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `reminderNumber` INTEGER NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `isRead` INTEGER NOT NULL,
                        `deepLinkRoute` TEXT NOT NULL,
                        `dedupKey` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_history_timestampMillis` ON `notification_history` (`timestampMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_history_category` ON `notification_history` (`category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_history_teacherId` ON `notification_history` (`teacherId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_history_isRead` ON `notification_history` (`isRead`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_dispatch_state` (
                        `dedupKey` TEXT PRIMARY KEY NOT NULL,
                        `teacherId` INTEGER NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `entryKey` TEXT NOT NULL,
                        `reminderCount` INTEGER NOT NULL,
                        `lastSentMillis` INTEGER NOT NULL,
                        `resolved` INTEGER NOT NULL,
                        `postponedUntilMillis` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_dispatch_state_teacherId_epochDay` ON `reminder_dispatch_state` (`teacherId`, `epochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_dispatch_state_entryKey` ON `reminder_dispatch_state` (`entryKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_dispatch_state_resolved` ON `reminder_dispatch_state` (`resolved`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tutor_notification_overrides` (
                        `teacherId` INTEGER PRIMARY KEY NOT NULL,
                        `useCustomSettings` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `schedulingMode` TEXT,
                        `customSlotsJson` TEXT,
                        `intervalMinutesCsv` TEXT,
                        `firstDelayMinutes` INTEGER,
                        `cutoffMinutes` INTEGER,
                        `maxPerDay` INTEGER,
                        `minGapMinutes` INTEGER,
                        `maxPerMissingEntry` INTEGER,
                        `allowedDaysCsv` TEXT,
                        `quietHoursEnabled` INTEGER,
                        `quietStartMinutes` INTEGER,
                        `quietEndMinutes` INTEGER,
                        `languageMode` TEXT,
                        `customTemplatesJson` TEXT,
                        `soundEnabled` INTEGER,
                        `soundUri` TEXT,
                        `soundTitle` TEXT,
                        `vibrationEnabled` INTEGER,
                        FOREIGN KEY(`teacherId`) REFERENCES `teachers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tutor_ledger.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
