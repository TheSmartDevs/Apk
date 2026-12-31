package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.TeacherFinancialSummary
import com.example.ui.i18n.formatLocalizedDays
import com.example.ui.i18n.formatLocalizedMoney
import com.example.ui.i18n.localizedDigits
import java.util.Calendar

enum class ReminderKind(val idOffset: Int) {
    UPCOMING(1),
    OVERDUE(2),
    PAID(3),
    TEST(9)
}

data class ReminderCandidate(
    val teacherId: Long,
    val kind: ReminderKind,
    val dedupKey: String,
    val title: String,
    val body: String,
    val deepLinkRoute: String
)

object PaymentReminderManager {

    const val ACTION_CHECK_REMINDERS = "com.example.action.CHECK_PAYMENT_REMINDERS"
    const val EXTRA_OPEN_ROUTE = "extra_open_route"

    const val CHANNEL_UPCOMING = "tutor_pay_upcoming"
    const val CHANNEL_OVERDUE = "tutor_pay_overdue"
    const val CHANNEL_PAYMENTS = "tutor_pay_payments"

    private const val PREFS_NAME = "tutor_pay_notif_state"
    private const val KEY_SENT_PREFIX = "sent_"
    private const val ALARM_REQUEST_CODE = 42001
    private const val TEST_NOTIF_ID = 99009

    fun ensureChannels(context: Context, language: AppLanguage = AppLanguage.ENGLISH) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isBn = language == AppLanguage.BANGLA

        val upcoming = NotificationChannel(
            CHANNEL_UPCOMING,
            if (isBn) "আসন্ন বেতন চক্র" else "Upcoming Cycle Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = if (isBn) "চক্র শেষ হতে ১–২ দিন বাকি থাকলে সতর্কতা" else "Alerts when 1–2 classes remain in a salary cycle"
        }

        val overdue = NotificationChannel(
            CHANNEL_OVERDUE,
            if (isBn) "বকেয়া বেতন রিমাইন্ডার" else "Overdue Payment Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = if (isBn) "সম্পন্ন বেতন চক্রের বকেয়া পরিশোধের স্মারক" else "Reminders when completed cycles have a payable balance"
        }

        val payments = NotificationChannel(
            CHANNEL_PAYMENTS,
            if (isBn) "পেমেন্ট নিশ্চিতকরণ" else "Payment Confirmations",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = if (isBn) "পেমেন্ট সংরক্ষণের পর নিশ্চিতকরণ বার্তা" else "Quiet confirmation when a payment is recorded"
        }

        nm.createNotificationChannel(upcoming)
        nm.createNotificationChannel(overdue)
        nm.createNotificationChannel(payments)
    }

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
     * Pure deterministic evaluator — also easy to unit test directly!
     */
    fun buildReminderCandidates(
        summaries: List<TeacherFinancialSummary>,
        currencySymbol: String,
        language: AppLanguage,
        upcomingEnabled: Boolean,
        overdueEnabled: Boolean,
        today: LedgerDate = LedgerDate.today()
    ): List<ReminderCandidate> {
        val isBn = language == AppLanguage.BANGLA
        val out = mutableListOf<ReminderCandidate>()

        for (s in summaries) {
            val teacher = s.teacher
            if (!teacher.isActive) continue

            if (overdueEnabled && s.hasPayableDue && s.remainingPayableBalance > 0.0) {
                val amt = formatLocalizedMoney(s.remainingPayableBalance, currencySymbol, language)
                val key = "overdue_${teacher.id}_${s.completedCycles}_${today.epochDay}"
                val title = if (isBn) {
                    "বকেয়া বেতন: ${teacher.displayTitle}"
                } else {
                    "Payment Due: ${teacher.displayTitle}"
                }
                val body = if (isBn) {
                    "সম্পন্ন চক্রের জন্য $amt পরিশোধ বাকি আছে। বিস্তারিত দেখতে ট্যাপ করুন।"
                } else {
                    "$amt is payable for completed cycle(s). Tap to review or pay."
                }
                out += ReminderCandidate(
                    teacherId = teacher.id,
                    kind = ReminderKind.OVERDUE,
                    dedupKey = key,
                    title = title,
                    body = body,
                    deepLinkRoute = "teacher_detail/${teacher.id}"
                )
            } else if (upcomingEnabled && s.remainingDaysForNextCycle in 0.5..2.0 && teacher.salaryPerCycle > 0.0) {
                val daysTxt = formatLocalizedDays(s.remainingDaysForNextCycle, language)
                val key = "upcoming_${teacher.id}_${s.completedCycles}_${s.carryForwardDays}_${today.epochDay}"
                val title = if (isBn) {
                    "চক্র শেষের পথে: ${teacher.displayTitle}"
                } else {
                    "Cycle Almost Complete: ${teacher.displayTitle}"
                }
                val body = if (isBn) {
                    "পরবর্তী বেতন চক্র পূর্ণ হতে মাত্র $daysTxt দিন বাকি আছে।"
                } else {
                    "Only $daysTxt class day(s) left before the next salary cycle unlocks."
                }
                out += ReminderCandidate(
                    teacherId = teacher.id,
                    kind = ReminderKind.UPCOMING,
                    dedupKey = key,
                    title = title,
                    body = body,
                    deepLinkRoute = "teacher_detail/${teacher.id}"
                )
            }
        }
        return out
    }

    fun dispatchDueReminders(
        context: Context,
        summaries: List<TeacherFinancialSummary>,
        currencySymbol: String,
        language: AppLanguage,
        remindersEnabled: Boolean,
        upcomingEnabled: Boolean,
        overdueEnabled: Boolean
    ) {
        if (!remindersEnabled || !hasNotificationPermission(context)) return
        ensureChannels(context, language)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val candidates = buildReminderCandidates(
            summaries = summaries,
            currencySymbol = currencySymbol,
            language = language,
            upcomingEnabled = upcomingEnabled,
            overdueEnabled = overdueEnabled
        )

        for (c in candidates) {
            val sentKey = KEY_SENT_PREFIX + c.dedupKey
            if (prefs.getBoolean(sentKey, false)) continue

            val channelId = if (c.kind == ReminderKind.OVERDUE) CHANNEL_OVERDUE else CHANNEL_UPCOMING
            val notifId = ((c.teacherId.coerceAtLeast(1L) * 10L) + c.kind.idOffset).toInt()
            postNotification(context, notifId, channelId, c.title, c.body, c.deepLinkRoute)
            prefs.edit().putBoolean(sentKey, true).apply()
        }
    }

    fun cancelOverdueForTeacher(context: Context, teacherId: Long) {
        val nm = NotificationManagerCompat.from(context)
        nm.cancel(((teacherId.coerceAtLeast(1L) * 10L) + ReminderKind.OVERDUE.idOffset).toInt())
        nm.cancel(((teacherId.coerceAtLeast(1L) * 10L) + ReminderKind.UPCOMING.idOffset).toInt())
    }

    fun sendPaymentRecordedNotification(
        context: Context,
        teacherId: Long,
        teacherTitle: String,
        amountFormatted: String,
        language: AppLanguage,
        remindersEnabled: Boolean
    ) {
        cancelOverdueForTeacher(context, teacherId)
        if (!remindersEnabled || !hasNotificationPermission(context)) return
        ensureChannels(context, language)
        val isBn = language == AppLanguage.BANGLA
        val title = if (isBn) "পেমেন্ট সম্পন্ন হয়েছে" else "Payment Recorded"
        val body = if (isBn) {
            "$teacherTitle এর জন্য $amountFormatted সংরক্ষণ করা হয়েছে।"
        } else {
            "Saved $amountFormatted for $teacherTitle."
        }
        val notifId = ((teacherId.coerceAtLeast(1L) * 10L) + ReminderKind.PAID.idOffset).toInt()
        postNotification(context, notifId, CHANNEL_PAYMENTS, title, body, "teacher_detail/$teacherId")
    }

    fun sendTestNotification(context: Context, language: AppLanguage): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context, language)
        val isBn = language == AppLanguage.BANGLA
        val title = if (isBn) "টিউটর পে রিমাইন্ডার সক্রিয়" else "Tutor Pay Reminders Active"
        val body = if (isBn) {
            "আসন্ন বেতন চক্র এবং বকেয়া পেমেন্টের সময় আপনাকে জানানো হবে (${"9:00".localizedDigits(language)} সকাল)।"
        } else {
            "You'll receive timely alerts for upcoming salary cycles and due payments."
        }
        postNotification(context, TEST_NOTIF_ID, CHANNEL_UPCOMING, title, body, "dashboard")
        return true
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        route: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, route)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nav_home)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(
                if (channelId == CHANNEL_OVERDUE) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    /**
     * Schedules a Play-Policy-compliant daily inexact repeating alarm around 9:00 AM local time.
     */
    fun scheduleDailyReminderCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun cancelDailyReminderCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
