package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.preferences.NotificationSettingsRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationHistoryEntry
import com.example.domain.notifications.PlannedNotification
import com.example.domain.notifications.SmartReminderEvaluator
import com.example.domain.notifications.VibrationPattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.concurrent.TimeUnit

object SmartNotificationEngine {

    const val EXTRA_OPEN_ROUTE = "extra_open_route"
    private const val PERIODIC_WORK_NAME = "tutor_pay_smart_periodic_check"
    private const val ONESHOT_WORK_NAME = "tutor_pay_smart_next_check"
    private const val TEST_NOTIF_ID = 990_099

    // Prevents duplicate overlapping worker executions from racing on the same dedup keys
    private val evalMutex = Mutex()

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Generates a stable channel ID per category and optional custom sound/vibration config.
     * Note: On Android 8.0+ (Oreo+), channel sound/vibration are immutable once created;
     * using a config-hash suffix enables custom ringtone selection cleanly without root.
     */
    fun resolveChannelId(
        category: NotificationCategory,
        soundEnabled: Boolean,
        soundUri: String?,
        vibrationEnabled: Boolean,
        vibrationPattern: VibrationPattern
    ): String {
        if (!soundEnabled && !vibrationEnabled && soundUri.isNullOrBlank()) {
            return "${category.channelBaseId}_silent"
        }
        if (soundUri.isNullOrBlank() && soundEnabled && vibrationEnabled && vibrationPattern == VibrationPattern.DEFAULT) {
            return category.channelBaseId
        }
        val sig = "${if (soundEnabled) 1 else 0}_${soundUri.orEmpty().hashCode()}_${if (vibrationEnabled) 1 else 0}_${vibrationPattern.name}"
        return "${category.channelBaseId}_${sig.hashCode().toUInt().toString(16)}"
    }

    fun ensureBaseChannels(context: Context, language: AppLanguage = AppLanguage.ENGLISH) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isBn = language == AppLanguage.BANGLA

        NotificationCategory.entries.forEach { cat ->
            val importance = when (cat) {
                NotificationCategory.MISSING_ENTRY, NotificationCategory.PAYMENT -> NotificationManager.IMPORTANCE_HIGH
                NotificationCategory.SALARY_CYCLE, NotificationCategory.GENERAL -> NotificationManager.IMPORTANCE_DEFAULT
                NotificationCategory.SYSTEM -> NotificationManager.IMPORTANCE_LOW
            }
            val channel = NotificationChannel(
                cat.channelBaseId,
                if (isBn) cat.labelBn else cat.labelEn,
                importance
            ).apply {
                description = if (isBn) cat.descriptionBn else cat.descriptionEn
                enableVibration(cat != NotificationCategory.SYSTEM)
                vibrationPattern = VibrationPattern.DEFAULT.timings
                setShowBadge(cat != NotificationCategory.SYSTEM)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun ensureChannelForNotification(
        context: Context,
        category: NotificationCategory,
        language: AppLanguage,
        soundEnabled: Boolean,
        soundUri: String?,
        vibrationEnabled: Boolean,
        vibrationPattern: VibrationPattern,
        badgeEnabled: Boolean
    ): String {
        val channelId = resolveChannelId(category, soundEnabled, soundUri, vibrationEnabled, vibrationPattern)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return channelId

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(channelId) != null) return channelId

        val isBn = language == AppLanguage.BANGLA
        val baseImportance = when (category) {
            NotificationCategory.MISSING_ENTRY, NotificationCategory.PAYMENT -> NotificationManager.IMPORTANCE_HIGH
            NotificationCategory.SALARY_CYCLE, NotificationCategory.GENERAL -> NotificationManager.IMPORTANCE_DEFAULT
            NotificationCategory.SYSTEM -> NotificationManager.IMPORTANCE_LOW
        }
        val importance = if (!soundEnabled && !vibrationEnabled) NotificationManager.IMPORTANCE_LOW else baseImportance
        val channel = NotificationChannel(
            channelId,
            if (isBn) category.labelBn else category.labelEn,
            importance
        ).apply {
            description = if (isBn) category.descriptionBn else category.descriptionEn
            setShowBadge(badgeEnabled)
            enableVibration(vibrationEnabled)
            if (vibrationEnabled) {
                this.vibrationPattern = vibrationPattern.timings
            }
            if (!soundEnabled) {
                setSound(null, null)
            } else if (!soundUri.isNullOrBlank()) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                setSound(Uri.parse(soundUri), attrs)
            }
        }
        nm.createNotificationChannel(channel)
        return channelId
    }

    /**
     * Schedules both a reliable periodic WorkManager sweep (15-60 min) and a targeted one-shot check.
     * Requires NO `SCHEDULE_EXACT_ALARM` permission (Google Play Policy compliant).
     */
    fun scheduleBackgroundChecks(context: Context, nextDelayMinutes: Long = 30L) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val periodic = PeriodicWorkRequestBuilder<ReminderWorker>(30, TimeUnit.MINUTES)
            .setInitialDelay(15, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
        scheduleNextTargetedCheck(context, nextDelayMinutes)
    }

    fun scheduleNextTargetedCheck(context: Context, delayMinutes: Long) {
        val clamped = delayMinutes.coerceIn(5L, 24L * 60L)
        val wm = WorkManager.getInstance(context.applicationContext)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(clamped, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniqueWork(
            ONESHOT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            req
        )
    }

    fun cancelBackgroundChecks(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(PERIODIC_WORK_NAME)
        wm.cancelUniqueWork(ONESHOT_WORK_NAME)
    }

    /**
     * Runs a full DB-backed evaluation pass under mutex protection.
     * Posts due notifications, cancels stale/resolved notifications, persists dispatch state & history,
     * and schedules the next smart wakeup.
     */
    suspend fun runEvaluationAndPost(context: Context): Int = evalMutex.withLock {
        val appCtx = context.applicationContext
        val db = AppDatabase.getInstance(appCtx)
        val prefsRepo = UserPreferencesRepository(appCtx)
        val notifRepo = NotificationSettingsRepository(appCtx, db)

        val prefs = prefsRepo.preferencesFlow.first()
        val settings = notifRepo.getSettingsOnce()
        val overrides = notifRepo.getOverridesOnce()

        val today = LedgerDate.today()
        val cal = Calendar.getInstance()
        val nowMillis = cal.timeInMillis
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val device24 = DateFormat.is24HourFormat(appCtx)

        val teachers = db.teacherDao().getAllOnce().map { it.toDomain() }
        val attendance = db.attendanceDao().getAllOnce().map { it.toDomain() }
        val payments = db.paymentDao().getAllOnce().map { it.toDomain() }
        val summaries = teachers.map { SalaryCalculator.calculateTeacherSummary(it, attendance, payments) }

        val minKeepDay = today.epochDay - 30L
        notifRepo.pruneDispatchStates(minKeepDay)
        val recentStates = notifRepo.getRecentDispatchStates(today.epochDay - 2L)

        val result = SmartReminderEvaluator.evaluate(
            teachers = teachers,
            summaries = summaries,
            attendanceRecords = attendance,
            settings = settings,
            overridesByTeacherId = overrides,
            existingStates = recentStates,
            userProfile = prefs.userProfile,
            appLanguage = prefs.appLanguage,
            currencySymbol = prefs.currencySymbol,
            nowMillis = nowMillis,
            today = today,
            nowMinutesOfDay = nowMinutes,
            deviceIs24Hour = device24
        )

        val nm = NotificationManagerCompat.from(appCtx)
        result.notificationIdsToCancel.forEach { nm.cancel(it) }

        if (!settings.masterEnabled || !hasNotificationPermission(appCtx)) {
            notifRepo.upsertDispatchStates(result.statesToUpsert)
            return 0
        }

        ensureBaseChannels(appCtx, prefs.appLanguage)

        var posted = 0
        for (plan in result.notificationsToPost) {
            postPlannedNotification(appCtx, plan, prefs.appLanguage)
            notifRepo.addHistoryEntry(
                NotificationHistoryEntry(
                    teacherId = plan.teacherId,
                    teacherName = plan.teacherName,
                    category = plan.category,
                    title = plan.title,
                    body = plan.body,
                    reminderNumber = plan.reminderNumber,
                    epochDay = plan.epochDay,
                    timestampMillis = nowMillis,
                    isRead = false,
                    deepLinkRoute = plan.deepLinkRoute,
                    dedupKey = plan.dedupKey
                )
            )
            posted++
        }

        notifRepo.upsertDispatchStates(result.statesToUpsert)
        if (settings.masterEnabled) {
            scheduleNextTargetedCheck(appCtx, result.nextSuggestedDelayMinutes)
        }
        return posted
    }

    /**
     * Immediately cancels resolved notifications when attendance or payment changes,
     * and refreshes grouped alerts if needed.
     */
    suspend fun reconcileAfterDataChange(context: Context, teacherId: Long, attendanceDateEpochDay: Long? = null) {
        val appCtx = context.applicationContext
        val db = AppDatabase.getInstance(appCtx)
        val notifRepo = NotificationSettingsRepository(appCtx, db)
        val nm = NotificationManagerCompat.from(appCtx)
        if (attendanceDateEpochDay != null) {
            notifRepo.markEntryResolved(teacherId, attendanceDateEpochDay, NotificationCategory.MISSING_ENTRY)
            nm.cancel(SmartReminderEvaluator.singleNotificationId(teacherId, NotificationCategory.MISSING_ENTRY))
        }
        // Check if grouped notification still has remaining entries
        val prefs = UserPreferencesRepository(appCtx).preferencesFlow.first()
        val settings = notifRepo.getSettingsOnce()
        val overrides = notifRepo.getOverridesOnce()
        val today = LedgerDate.today()
        val teachers = db.teacherDao().getAllOnce().map { it.toDomain() }
        val attendance = db.attendanceDao().getAllOnce().map { it.toDomain() }
        val payments = db.paymentDao().getAllOnce().map { it.toDomain() }
        val summaries = teachers.map { SalaryCalculator.calculateTeacherSummary(it, attendance, payments) }
        val states = notifRepo.getRecentDispatchStates(today.epochDay - 1L)

        val missing = SmartReminderEvaluator.detectMissingEntries(
            teachers, attendance, today, settings, overrides, states
        )
        if (missing.isEmpty()) {
            nm.cancel(SmartReminderEvaluator.GROUPED_MISSING_NOTIF_ID)
        }
        val summary = summaries.firstOrNull { it.teacher.id == teacherId }
        if (summary != null && (!summary.hasPayableDue || summary.remainingPayableBalance <= 0.0)) {
            notifRepo.markCategoryResolvedForTeacher(teacherId, NotificationCategory.PAYMENT)
            nm.cancel(SmartReminderEvaluator.singleNotificationId(teacherId, NotificationCategory.PAYMENT))
        }
        if (summary != null && summary.remainingDaysForNextCycle !in 0.5..2.0) {
            notifRepo.markCategoryResolvedForTeacher(teacherId, NotificationCategory.SALARY_CYCLE)
            nm.cancel(SmartReminderEvaluator.singleNotificationId(teacherId, NotificationCategory.SALARY_CYCLE))
        }
        // Also cancel legacy IDs for cleanliness
        PaymentReminderManager.cancelOverdueForTeacher(appCtx, teacherId)
    }

    /**
     * Posts a payment confirmation in the SYSTEM channel and records it in history.
     */
    suspend fun sendPaymentRecordedAlert(
        context: Context,
        teacherId: Long,
        teacherTitle: String,
        amountFormatted: String,
        appLanguage: AppLanguage
    ) {
        val appCtx = context.applicationContext
        reconcileAfterDataChange(appCtx, teacherId)
        val db = AppDatabase.getInstance(appCtx)
        val notifRepo = NotificationSettingsRepository(appCtx, db)
        val settings = notifRepo.getSettingsOnce()
        val sysCfg = settings.categoryConfig(NotificationCategory.SYSTEM)
        if (!settings.masterEnabled || !sysCfg.enabled || !hasNotificationPermission(appCtx)) return

        val lang = if (sysCfg.languageMode != com.example.domain.notifications.NotificationLanguageMode.FOLLOW_APP) {
            sysCfg.languageMode.resolveLanguage(appLanguage)
        } else {
            settings.globalLanguageMode.resolveLanguage(appLanguage)
        }
        val isBn = lang == AppLanguage.BANGLA
        val title = if (isBn) "পেমেন্ট সম্পন্ন হয়েছে" else "Payment Recorded"
        val body = if (isBn) "$teacherTitle-এর জন্য $amountFormatted সংরক্ষণ করা হয়েছে।" else "Saved $amountFormatted for $teacherTitle."
        val plan = PlannedNotification(
            notificationId = SmartReminderEvaluator.singleNotificationId(teacherId, NotificationCategory.SYSTEM),
            dedupKey = "pay_confirm_${teacherId}_${System.currentTimeMillis()}",
            entryKey = "pay_confirm_$teacherId",
            teacherId = teacherId,
            teacherName = teacherTitle,
            category = NotificationCategory.SYSTEM,
            title = title,
            body = body,
            reminderNumber = 1,
            epochDay = LedgerDate.today().epochDay,
            deepLinkRoute = "teacher_detail/$teacherId",
            soundEnabled = settings.defaultSoundEnabled && sysCfg.soundEnabled,
            soundUri = sysCfg.soundUri ?: settings.defaultSoundUri,
            vibrationEnabled = settings.defaultVibrationEnabled && sysCfg.vibrationEnabled,
            vibrationPattern = sysCfg.vibrationPattern,
            badgeEnabled = settings.defaultBadgeEnabled && sysCfg.badgeEnabled
        )
        postPlannedNotification(appCtx, plan, lang)
        notifRepo.addHistoryEntry(
            NotificationHistoryEntry(
                teacherId = teacherId,
                teacherName = teacherTitle,
                category = NotificationCategory.SYSTEM,
                title = title,
                body = body,
                reminderNumber = 1,
                epochDay = plan.epochDay,
                timestampMillis = System.currentTimeMillis(),
                isRead = false,
                deepLinkRoute = plan.deepLinkRoute,
                dedupKey = plan.dedupKey
            )
        )
    }

    /**
     * Posts a live test notification using exact preview content.
     * NEVER modifies real attendance, payments, salary, or reminder dispatch state!
     */
    fun sendTestNotification(
        context: Context,
        title: String,
        body: String,
        category: NotificationCategory,
        settings: GlobalNotificationSettings,
        appLanguage: AppLanguage
    ): Boolean {
        val appCtx = context.applicationContext
        if (!hasNotificationPermission(appCtx)) return false
        val cfg = settings.categoryConfig(category)
        val plan = PlannedNotification(
            notificationId = TEST_NOTIF_ID,
            dedupKey = "test_preview_only",
            entryKey = "test_preview",
            teacherId = null,
            teacherName = "Preview",
            category = category,
            title = title.ifBlank { "Tutor Pay Test Alert" },
            body = body.ifBlank { "Smart notifications are configured and working." },
            reminderNumber = 1,
            epochDay = LedgerDate.today().epochDay,
            deepLinkRoute = "notification_center",
            soundEnabled = settings.defaultSoundEnabled && cfg.soundEnabled,
            soundUri = cfg.soundUri ?: settings.defaultSoundUri,
            vibrationEnabled = settings.defaultVibrationEnabled && cfg.vibrationEnabled,
            vibrationPattern = cfg.vibrationPattern,
            badgeEnabled = false
        )
        postPlannedNotification(appCtx, plan, appLanguage)
        return true
    }

    fun openSystemNotificationSettings(context: Context, channelId: String? = null) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !channelId.isNullOrBlank()) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun postPlannedNotification(
        context: Context,
        plan: PlannedNotification,
        language: AppLanguage
    ) {
        val channelId = ensureChannelForNotification(
            context = context,
            category = plan.category,
            language = language,
            soundEnabled = plan.soundEnabled,
            soundUri = plan.soundUri,
            vibrationEnabled = plan.vibrationEnabled,
            vibrationPattern = plan.vibrationPattern,
            badgeEnabled = plan.badgeEnabled
        )
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, plan.deepLinkRoute)
        }
        val pi = PendingIntent.getActivity(
            context,
            plan.notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (plan.category) {
            NotificationCategory.MISSING_ENTRY, NotificationCategory.PAYMENT -> NotificationCompat.PRIORITY_HIGH
            NotificationCategory.SALARY_CYCLE, NotificationCategory.GENERAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationCategory.SYSTEM -> NotificationCompat.PRIORITY_LOW
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nav_home)
            .setContentTitle(plan.title)
            .setContentText(plan.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(plan.body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(priority)
            .setNumber(if (plan.badgeEnabled) plan.groupedCount.coerceAtLeast(1) else 0)

        if (!plan.soundEnabled) {
            builder.setSilent(true)
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && !plan.soundUri.isNullOrBlank()) {
            builder.setSound(Uri.parse(plan.soundUri))
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && plan.vibrationEnabled) {
            builder.setVibrate(plan.vibrationPattern.timings)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(plan.notificationId, builder.build())
        }
    }
}
