package com.tutionpay.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tutionpay.MainActivity
import com.tutionpay.R
import com.tutionpay.data.db.NotificationLogEntity
import com.tutionpay.data.db.TutionPayDatabase
import com.tutionpay.data.prefs.PreferencesRepository
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationPreferences
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

object TutionPayNotificationManager {
    const val CHANNEL_PAYMENTS = "tp_payments"
    const val CHANNEL_REMINDERS = "tp_reminders"
    const val CHANNEL_SUMMARY = "tp_summary"
    private const val DAILY_WORK_NAME = "tution_pay_daily_reminders"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PAYMENTS,
                context.getString(R.string.notification_channel_payments),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                setSound(defaultSound, attrs)
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(defaultSound, attrs)
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SUMMARY,
                context.getString(R.string.notification_channel_summary),
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun scheduleDailyReminders(context: Context, prefs: NotificationPreferences) {
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!prefs.enabled) {
            wm.cancelUniqueWork(DAILY_WORK_NAME)
            return
        }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, prefs.reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, prefs.reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val intervalHours = (prefs.frequency.daysInterval.coerceAtLeast(1) * 24L)
        val request = PeriodicWorkRequestBuilder<TuitionReminderWorker>(intervalHours, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniquePeriodicWork(DAILY_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ): Boolean {
        createChannels(context)
        if (!hasNotificationPermission(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(if (soundEnabled) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_LOW)

        if (!soundEnabled && !vibrationEnabled) {
            builder.setSilent(true)
        } else {
            if (!soundEnabled) builder.setSound(null)
            if (!vibrationEnabled) builder.setVibrate(longArrayOf(0L))
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }

    /**
     * Evaluates real DB state once per dedup window and posts/logs fresh alerts while respecting quiet hours.
     */
    suspend fun runSmartEvaluation(context: Context, ignoreQuietHours: Boolean = false): Int {
        val prefsRepo = PreferencesRepository(context)
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.notifications.enabled) return 0

        val now = Calendar.getInstance()
        if (!ignoreQuietHours && SmartReminderEngine.isInQuietHours(
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                prefs.notifications
            )
        ) {
            return 0
        }

        val db = TutionPayDatabase.getInstance(context)
        val sentKeys = prefsRepo.getSentNotificationKeys()
        val alerts = SmartReminderEngine.evaluate(
            students = db.studentDao().getAll(),
            batches = db.batchDao().getAll(),
            slots = db.batchDao().getAllSlots(),
            obligations = db.feeObligationDao().getAll(),
            payments = db.paymentDao().getAll(),
            attendance = db.attendanceDao().getAll(),
            prefs = prefs.notifications,
            appLanguage = prefs.language,
            currencySymbol = prefs.currencySymbol,
            today = LedgerDate.today(),
            sentKeys = sentKeys
        )

        alerts.forEach { alert ->
            db.notificationLogDao().insert(
                NotificationLogEntity(title = alert.title, body = alert.body, category = alert.category)
            )
            postNotification(
                context = context,
                channelId = alert.channelId,
                notificationId = alert.notificationId,
                title = alert.title,
                body = alert.body,
                soundEnabled = prefs.notifications.soundEnabled,
                vibrationEnabled = prefs.notifications.vibrationEnabled
            )
            prefsRepo.recordSentNotificationKey(alert.dedupKey)
        }
        return alerts.size
    }
}

class TuitionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        runCatching { TutionPayNotificationManager.runSmartEvaluation(applicationContext) }
        return Result.success()
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Reserved for future quick notification actions
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = kotlinx.coroutines.runBlocking {
                PreferencesRepository(context).preferencesFlow.first()
            }
            TutionPayNotificationManager.scheduleDailyReminders(context, prefs.notifications)
        }
    }
}
