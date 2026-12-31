package com.tutionpay

import android.app.Application
import com.tutionpay.data.notifications.TutionPayNotificationManager
import com.tutionpay.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TutionPayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        TutionPayNotificationManager.createChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = PreferencesRepository(this@TutionPayApp).preferencesFlow.first()
            TutionPayNotificationManager.scheduleDailyReminders(
                this@TutionPayApp,
                prefs.notifications.reminderHour,
                prefs.notifications.reminderMinute,
                prefs.notifications.enabled
            )
        }
    }
}
