package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.preferences.NotificationSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules and re-evaluates smart reminders cleanly after device reboot,
 * timezone change, clock adjustment, app update, or legacy alarm broadcast.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appCtx = context.applicationContext
                val db = AppDatabase.getInstance(appCtx)
                val notifRepo = NotificationSettingsRepository(appCtx, db)
                val settings = notifRepo.getSettingsOnce()

                if (!settings.masterEnabled) {
                    SmartNotificationEngine.cancelBackgroundChecks(appCtx)
                    return@launch
                }

                when (action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_TIME_CHANGED -> {
                        SmartNotificationEngine.scheduleBackgroundChecks(appCtx, 5L)
                    }
                    PaymentReminderManager.ACTION_CHECK_REMINDERS -> {
                        SmartNotificationEngine.runEvaluationAndPost(appCtx)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
