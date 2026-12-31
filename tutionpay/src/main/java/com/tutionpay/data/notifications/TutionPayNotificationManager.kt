package com.tutionpay.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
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
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PAYMENTS,
                context.getString(R.string.notification_channel_payments),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_HIGH
            )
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

    fun scheduleDailyReminders(context: Context, hour: Int, minute: Int, enabled: Boolean) {
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(DAILY_WORK_NAME)
            return
        }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val request = PeriodicWorkRequestBuilder<TuitionReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniquePeriodicWork(DAILY_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }
}

class TuitionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext).preferencesFlow.first()
        if (!prefs.notifications.enabled) return Result.success()

        val db = TutionPayDatabase.getInstance(applicationContext)
        val students = db.studentDao().getAll()
        val batches = db.batchDao().getAll()
        val obligations = db.feeObligationDao().getAll()
        val payments = db.paymentDao().getAll()
        val today = LedgerDate.today()
        val bn = prefs.language.isBengali

        val snapshots = students.map { s ->
            TuitionFinanceCalculator.deriveStudentMonthlySnapshot(
                student = s,
                batch = s.batchId?.let { id -> batches.firstOrNull { it.id == id } },
                yearMonthKey = today.yearMonthKey,
                today = today,
                obligations = obligations,
                payments = payments
            )
        }

        val overdue = snapshots.filter { it.status == PaymentStatus.OVERDUE }
        val due = snapshots.filter { it.status == PaymentStatus.UNPAID || it.status == PaymentStatus.PARTIAL }

        if (prefs.notifications.overdueAlerts && overdue.isNotEmpty()) {
            val amount = formatCurrency(overdue.sumOf { it.balanceDue }, prefs.currencySymbol, bn)
            val title = if (bn) "বিলম্বিত টিউশন ফি সতর্কতা" else "Overdue Tuition Alert"
            val body = if (bn) {
                "${LedgerDate.toBengaliDigits(overdue.size.toString())} জন শিক্ষার্থীর $amount ফি বিলম্বিত হয়েছে।"
            } else {
                "${overdue.size} student(s) have $amount overdue for ${today.monthYearLabel()}."
            }
            db.notificationLogDao().insert(NotificationLogEntity(title = title, body = body, category = "overdue"))
            TutionPayNotificationManager.postNotification(applicationContext, TutionPayNotificationManager.CHANNEL_REMINDERS, 2001, title, body)
        } else if (prefs.notifications.dueReminders && due.isNotEmpty()) {
            val amount = formatCurrency(due.sumOf { it.balanceDue }, prefs.currencySymbol, bn)
            val title = if (bn) "টিউশন ফি অনুস্মারক" else "Tuition Fee Reminder"
            val body = if (bn) {
                "${LedgerDate.toBengaliDigits(due.size.toString())} জন শিক্ষার্থীর $amount ফি বাকি আছে।"
            } else {
                "${due.size} student(s) have $amount remaining for ${today.monthYearLabel()}."
            }
            db.notificationLogDao().insert(NotificationLogEntity(title = title, body = body, category = "due"))
            TutionPayNotificationManager.postNotification(applicationContext, TutionPayNotificationManager.CHANNEL_REMINDERS, 2002, title, body)
        }

        // Check today's scheduled batches
        if (prefs.notifications.upcomingBatchAlerts) {
            val todaySlots = db.batchDao().getAllSlots().filter { it.isoDayOfWeek == today.isoDayOfWeek }
            if (todaySlots.isNotEmpty()) {
                val title = if (bn) "আজকের ক্লাস সময়সূচি" else "Today's Scheduled Classes"
                val body = if (bn) {
                    "আজ আপনার ${LedgerDate.toBengaliDigits(todaySlots.size.toString())}টি ব্যাচ নির্ধারিত আছে।"
                } else {
                    "You have ${todaySlots.size} batch session(s) scheduled today."
                }
                db.notificationLogDao().insert(NotificationLogEntity(title = title, body = body, category = "batch"))
                TutionPayNotificationManager.postNotification(applicationContext, TutionPayNotificationManager.CHANNEL_REMINDERS, 2003, title, body)
            }
        }

        // Monthly summary on the 1st day of the month
        if (prefs.notifications.monthlySummaryAlerts && today.day == 1) {
            val prevKey = LedgerDate.nextMonthKey(today.yearMonthKey, -1)
            val metrics = TuitionFinanceCalculator.computeDashboardMetrics(students, batches, obligations, payments, prevKey, today)
            val collected = formatCurrency(metrics.currentMonth.collectedTotal, prefs.currencySymbol, bn)
            val title = if (bn) "মাসিক আদায় সারসংক্ষেপ" else "Monthly Collection Summary"
            val body = if (bn) {
                "${LedgerDate.monthYearFromKey(prevKey, true)} মাসে মোট $collected আদায় হয়েছে।"
            } else {
                "Collected $collected in ${LedgerDate.monthYearFromKey(prevKey, false)} (${metrics.currentMonth.collectionPercent}%)."
            }
            db.notificationLogDao().insert(NotificationLogEntity(title = title, body = body, category = "summary"))
            TutionPayNotificationManager.postNotification(applicationContext, TutionPayNotificationManager.CHANNEL_SUMMARY, 2004, title, body)
        }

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
            TutionPayNotificationManager.scheduleDailyReminders(
                context = context,
                hour = prefs.notifications.reminderHour,
                minute = prefs.notifications.reminderMinute,
                enabled = prefs.notifications.enabled
            )
        }
    }
}
