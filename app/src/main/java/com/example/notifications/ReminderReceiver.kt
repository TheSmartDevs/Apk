package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.SalaryCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsRepo = UserPreferencesRepository(context.applicationContext)
                val prefs = prefsRepo.preferencesFlow.first()

                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    if (prefs.remindersEnabled) {
                        PaymentReminderManager.scheduleDailyReminderCheck(context.applicationContext)
                    }
                    return@launch
                }

                if (action == PaymentReminderManager.ACTION_CHECK_REMINDERS && prefs.remindersEnabled) {
                    val db = AppDatabase.getInstance(context.applicationContext)
                    val teachers = db.teacherDao().getAllOnce().map { it.toDomain() }
                    val attendance = db.attendanceDao().getAllOnce().map { it.toDomain() }
                    val payments = db.paymentDao().getAllOnce().map { it.toDomain() }
                    val summaries = teachers.map { t ->
                        SalaryCalculator.calculateTeacherSummary(t, attendance, payments)
                    }
                    PaymentReminderManager.dispatchDueReminders(
                        context = context.applicationContext,
                        summaries = summaries,
                        currencySymbol = prefs.currencySymbol,
                        language = prefs.appLanguage,
                        remindersEnabled = prefs.remindersEnabled,
                        upcomingEnabled = prefs.upcomingRemindersEnabled,
                        overdueEnabled = prefs.overdueRemindersEnabled
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
