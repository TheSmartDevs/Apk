package com.tutionpay.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutionpay.data.notifications.SmartReminderEngine
import com.tutionpay.data.notifications.TutionPayNotificationManager
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationLanguageMode
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.ReminderFrequency
import com.tutionpay.domain.SummaryCadence
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.RichTintedCard
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.Tution12HourTimePickerDialog
import com.tutionpay.ui.components.TutionDialogShell
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.theme.TutionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: TutionUiState,
    onBack: () -> Unit,
    onSavePrefs: (NotificationPreferences) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    val c = TutionTheme.colors
    val bn = state.preferences.language.isBengali
    val emAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    var prefs by remember(state.preferences.notifications) { mutableStateOf(state.preferences.notifications) }
    var hasPermission by remember { mutableStateOf(TutionPayNotificationManager.hasNotificationPermission(context)) }
    var showRationale by remember { mutableStateOf(false) }
    var testNotice by remember { mutableStateOf<String?>(null) }
    var activeTimePicker by remember { mutableStateOf<Triple<String, BatchTimeValue, (Int, Int) -> Unit>?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) {
            testNotice = if (bn) "অনুমতি প্রত্যাখ্যাত হয়েছে। অ্যাপ স্বাভাবিকভাবে চলবে।" else "Permission denied. Tution Pay continues working normally."
        }
    }

    fun updatePrefs(next: NotificationPreferences) {
        prefs = next
        onSavePrefs(next)
    }

    fun openTimePicker(title: String, initialHour: Int, initialMinute: Int, onPicked: (Int, Int) -> Unit) {
        activeTimePicker = Triple(
            title,
            BatchTimeValue(initialHour.coerceIn(0, 23), initialMinute.coerceIn(0, 59)),
            onPicked
        )
    }

    // Live DB-backed preview message in the independently selected notification language
    val previewBn = prefs.languageMode.resolve(state.preferences.language).isBengali
    val pendingCount = state.snapshots.count {
        it.student.lifecycleStatus == "active" &&
            (it.status == PaymentStatus.UNPAID || it.status == PaymentStatus.OVERDUE || it.status == PaymentStatus.PARTIAL)
    }
    val previewTitle = when {
        state.students.isEmpty() -> if (previewBn) "Tution Pay স্মার্ট অনুস্মারক" else "Tution Pay Smart Reminder"
        pendingCount > 0 -> if (previewBn) "মাসিক টিউশন ফি অনুস্মারক" else "Monthly Tuition Reminder"
        else -> if (previewBn) "মাসিক আদায় সম্পন্ন!" else "Collection Complete!"
    }
    val previewBody = when {
        state.students.isEmpty() -> if (previewBn) "শিক্ষার্থী যোগ করার পর এখানে আপনার আসল টিউশন রিমাইন্ডার দেখাবে।"
        else "Once you add students, real fee & batch reminders will appear here."
        pendingCount > 0 -> if (previewBn) {
            "মনে করিয়ে দিচ্ছি: এই মাসে এখনও ${LedgerDate.toBengaliDigits(pendingCount.toString())} জন শিক্ষার্থীর টিউশন ফি বাকি আছে।"
        } else {
            "Reminder: $pendingCount student${if (pendingCount == 1) "" else "s"} still have unpaid tuition fees this month."
        }
        else -> {
            val monthOnly = LedgerDate.monthNameOnly(LedgerDate.today().month, previewBn)
            if (previewBn) "অভিনন্দন! আপনার $monthOnly মাসের সব টিউশন ফি আদায় সম্পন্ন হয়েছে!"
            else "Your $monthOnly collection is complete!"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (bn) "স্মার্ট নোটিফিকেশন" else "Smart Notifications",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = if (bn) "${LedgerDate.toBengaliDigits(prefs.activeCategoryCount.toString())}/৯ বিভাগ সক্রিয়"
                            else "${prefs.activeCategoryCount}/9 categories active",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.mutedText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_btn")) {
                        Icon(TutionIcons.ArrowLeft, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.notifications.isNotEmpty()) {
                        IconButton(onClick = onClearAll, modifier = Modifier.testTag("notif_clear_btn")) {
                            Icon(TutionIcons.Trash, contentDescription = "Clear history", tint = c.due)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(p),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Permission Status & Rationale Card (if Android 13+ permission missing)
            if (!hasPermission) {
                item {
                    RichTintedCard(accent = c.due, tintAlpha = if (c.isDark) 0.16f else 0.08f, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PremiumIconBadge(TutionIcons.Bell, c.due, c.dueSoft, size = 40.dp, cornerRadius = 12.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (bn) "নোটিফিকেশন অনুমতি প্রয়োজন" else "Notification Permission Needed",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        if (bn) "টিউশন ফি ও ক্লাসের সময়সূচি মনে করিয়ে দিতে অনুমতি দিন। বন্ধ থাকলেও অ্যাপ স্বাভাবিকভাবে কাজ করবে।"
                                        else "Allow notifications so fee & batch reminders appear on time. The app still works fully if denied.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.mutedText
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GradientPrimaryButton(
                                    text = if (bn) "অনুমতি দিন" else "Allow Alerts",
                                    height = 46.dp,
                                    cornerRadius = 14.dp,
                                    onClick = { showRationale = true },
                                    modifier = Modifier.weight(1f)
                                )
                                TutionOutlineButton(
                                    text = if (bn) "সেটিংস" else "Settings",
                                    height = 46.dp,
                                    onClick = { TutionPayNotificationManager.openSystemNotificationSettings(context) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Live Notification Preview Card (Emerald + Gold)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.heroBrush)
                        .border(1.2.dp, c.gold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrandLogoImage(size = 28.dp)
                                Text(
                                    if (bn) "লাইভ প্রিভিউ" else "LIVE PREVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.gold
                                )
                            }
                            Text(
                                SmartReminderEngine.formatTime(prefs.reminderHour, prefs.reminderMinute, bn),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(previewTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text(previewBody, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.86f))
                            }
                        }
                        GradientPrimaryButton(
                            text = if (bn) "টেস্ট নোটিফিকেশন পাঠান" else "Send Test Notification",
                            leadingIcon = TutionIcons.Bell,
                            useGold = true,
                            height = 48.dp,
                            cornerRadius = 15.dp,
                            onClick = {
                                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    showRationale = true
                                } else {
                                    val ok = TutionPayNotificationManager.postNotification(
                                        context = context,
                                        channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                                        notificationId = 2999,
                                        title = previewTitle,
                                        body = previewBody,
                                        soundEnabled = prefs.soundEnabled,
                                        vibrationEnabled = prefs.vibrationEnabled
                                    )
                                    testNotice = if (ok) {
                                        if (bn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে (কোনো ডেটা পরিবর্তিত হয়নি)।"
                                        else "Test notification sent! No student records were modified."
                                    } else {
                                        if (bn) "অনুমতি না থাকায় পাঠানো যায়নি।"
                                        else "Enable notification permission in Settings first."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("notif_send_test_btn")
                        )
                        testNotice?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = c.gold)
                        }
                    }
                }
            }

            // Master Switch + All 9 Notification Categories
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (bn) "নোটিফিকেশন বিভাগসমূহ (৯টি)" else "Notification Categories (9)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = emAccent
                        )
                        NotifCategoryToggle(
                            TutionIcons.Bell, emAccent, c.emeraldContainer,
                            if (bn) "সব অনুস্মারক চালু" else "Master Reminders",
                            if (bn) "সব স্মার্ট নোটিফিকেশন একসাথে নিয়ন্ত্রণ করুন" else "Enable or pause all smart reminders",
                            prefs.enabled
                        ) { enabled ->
                            if (enabled && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                showRationale = true
                            }
                            updatePrefs(prefs.copy(enabled = enabled))
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.hairline))

                        NotifCategoryToggle(
                            TutionIcons.Calendar, c.upcoming, c.upcomingSoft,
                            if (bn) "মাসিক টিউশন ফি অনুস্মারক" else "Monthly Tuition Reminders",
                            if (bn) "চলতি মাসে কতজনের ফি বাকি আছে জানাবে" else "Reminds how many students have unpaid monthly fees",
                            prefs.monthlyTuitionReminders, prefs.enabled
                        ) { updatePrefs(prefs.copy(monthlyTuitionReminders = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Clock, c.partial, c.partialSoft,
                            if (bn) "আসন্ন পরিশোধের তারিখ" else "Upcoming Due Reminders",
                            if (bn) "পরিশোধের আগের দিন বকেয়া শিক্ষার্থীর জন্য সতর্কতা" else "Alerts the day before a student's fee due date",
                            prefs.dueReminders, prefs.enabled
                        ) { updatePrefs(prefs.copy(dueReminders = it)) }

                        NotifCategoryToggle(
                            TutionIcons.AlertTriangle, c.due, c.dueSoft,
                            if (bn) "বিলম্বিত ফি সতর্কতা" else "Overdue Payment Alerts",
                            if (bn) "নির্ধারিত তারিখ পেরিয়ে যাওয়া বকেয়া ফি" else "Notifies when student tuition fees pass their due date",
                            prefs.overdueAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(overdueAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Banknote, c.goldText, c.goldContainer,
                            if (bn) "আংশিক পেমেন্ট অনুস্মারক" else "Partial Payment Reminders",
                            if (bn) "যারা আংশিক ফি দিয়েছেন তাদের অবশিষ্ট হিসাব" else "Tracks students who paid only part of their tuition",
                            prefs.partialPaymentAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(partialPaymentAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.GraduationCap, emAccent, c.emeraldContainer,
                            if (bn) "আসন্ন ব্যাচ অনুস্মারক" else "Upcoming Batch Reminders",
                            if (bn) "আজকের নির্ধারিত ব্যাচগুলোর নাম মনে করাবে" else "Lists your scheduled batches for today",
                            prefs.upcomingBatchAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(upcomingBatchAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.CalendarCheck, c.teal, c.tealSoft,
                            if (bn) "ক্লাস সময়সূচি অনুস্মারক" else "Class Schedule Reminders",
                            if (bn) "আজকের মোট ক্লাস ও সময় দেখাবে" else "Shows today's class session count and first time slot",
                            prefs.classScheduleAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(classScheduleAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Checklist, c.upcoming, c.upcomingSoft,
                            if (bn) "উপস্থিতি অনুস্মারক" else "Attendance Reminders",
                            if (bn) "আজকের ব্যাচে হাজিরা বাকি থাকলে জানাবে" else "Alerts if today's batch attendance is still unmarked",
                            prefs.attendanceAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(attendanceAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Analytics, c.violet, c.violetSoft,
                            if (bn) "মাসিক আদায় সারসংক্ষেপ" else "Collection Summaries",
                            if (bn) "আপনার পছন্দের বিরতিতে আদায়ের রিপোর্ট" else "Delivers collected totals on your chosen cadence",
                            prefs.monthlySummaryAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(monthlySummaryAlerts = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Info, c.paid, c.paidSoft,
                            if (bn) "গুরুত্বপূর্ণ অ্যাপ বিজ্ঞপ্তি" else "Important App Notifications",
                            if (bn) "পেমেন্ট রসিদ, ব্যাকআপ ও সিস্টেম তথ্য" else "Payment confirmations, backup & important updates",
                            prefs.importantAppAlerts, prefs.enabled
                        ) { updatePrefs(prefs.copy(importantAppAlerts = it)) }
                    }
                }
            }

            // Customization: Time, Frequency, Summary Cadence, Language
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (bn) "সময়সূচি ও পছন্দসমূহ" else "Timing & Customization",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = emAccent
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(if (bn) "দৈনিক অনুস্মারকের সময়" else "Reminder Time", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(SmartReminderEngine.formatTime(prefs.reminderHour, prefs.reminderMinute, bn), style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                            }
                            TutionOutlineButton(
                                text = if (bn) "সময় বদলান" else "Pick Time",
                                height = 44.dp,
                                leadingIcon = TutionIcons.Clock,
                                onClick = {
                                    openTimePicker(
                                        if (bn) "দৈনিক অনুস্মারকের সময়" else "Daily Reminder Time",
                                        prefs.reminderHour,
                                        prefs.reminderMinute
                                    ) { h, m ->
                                        updatePrefs(prefs.copy(reminderHour = h, reminderMinute = m))
                                    }
                                }
                            )
                        }

                        Text(if (bn) "অনুস্মারকের বিরতি" else "Reminder Frequency", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReminderFrequency.entries.forEach { freq ->
                                TutionFilterChip(freq.label(bn), prefs.frequency == freq, { updatePrefs(prefs.copy(frequency = freq)) })
                            }
                        }

                        Text(if (bn) "সারসংক্ষেপ প্রেরণ" else "Summary Cadence", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SummaryCadence.entries.forEach { sc ->
                                TutionFilterChip(sc.label(bn), prefs.summaryCadence == sc, { updatePrefs(prefs.copy(summaryCadence = sc)) })
                            }
                        }

                        Text(if (bn) "নোটিফিকেশন ভাষা" else "Notification Language", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NotificationLanguageMode.entries.forEach { lm ->
                                TutionFilterChip(lm.label(bn), prefs.languageMode == lm, { updatePrefs(prefs.copy(languageMode = lm)) })
                            }
                        }
                    }
                }
            }

            // Sound, Vibration & Quiet Hours
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (bn) "সাউন্ড, ভাইব্রেশন ও নীরব সময়" else "Sound, Vibration & Quiet Hours",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = emAccent
                        )
                        NotifCategoryToggle(
                            TutionIcons.Bell, c.goldText, c.goldContainer,
                            if (bn) "নোটিফিকেশন সাউন্ড" else "Sound",
                            if (bn) "অনুস্মারকের সাথে শব্দ বাজবে" else "Play alert tone when reminders arrive",
                            prefs.soundEnabled
                        ) { updatePrefs(prefs.copy(soundEnabled = it)) }

                        NotifCategoryToggle(
                            TutionIcons.SparkleCheck, c.violet, c.violetSoft,
                            if (bn) "ভাইব্রেশন" else "Vibration",
                            if (bn) "অনুস্মারকের সাথে ভাইব্রেট হবে" else "Vibrate device for important fee reminders",
                            prefs.vibrationEnabled
                        ) { updatePrefs(prefs.copy(vibrationEnabled = it)) }

                        NotifCategoryToggle(
                            TutionIcons.Moon, c.upcoming, c.upcomingSoft,
                            if (bn) "নীরব সময় (Quiet Hours)" else "Quiet Hours",
                            if (bn) "এই সময়ে কোনো নোটিফিকেশন পাঠানো হবে না" else "Automatically silence alerts during rest hours",
                            prefs.quietHoursEnabled
                        ) { updatePrefs(prefs.copy(quietHoursEnabled = it)) }

                        if (prefs.quietHoursEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                TutionOutlineButton(
                                    text = "${if (bn) "শুরু" else "Start"}: ${SmartReminderEngine.formatTime(prefs.quietStartHour, prefs.quietStartMinute, bn)}",
                                    height = 46.dp,
                                    onClick = {
                                        openTimePicker(
                                            if (bn) "নীরব সময় শুরু" else "Quiet Hours Start",
                                            prefs.quietStartHour,
                                            prefs.quietStartMinute
                                        ) { h, m ->
                                            updatePrefs(prefs.copy(quietStartHour = h, quietStartMinute = m))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TutionOutlineButton(
                                    text = "${if (bn) "শেষ" else "End"}: ${SmartReminderEngine.formatTime(prefs.quietEndHour, prefs.quietEndMinute, bn)}",
                                    height = 46.dp,
                                    onClick = {
                                        openTimePicker(
                                            if (bn) "নীরব সময় শেষ" else "Quiet Hours End",
                                            prefs.quietEndHour,
                                            prefs.quietEndMinute
                                        ) { h, m ->
                                            updatePrefs(prefs.copy(quietEndHour = h, quietEndMinute = m))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Real Notification History Log
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (bn) "নোটিফিকেশন ইতিহাস" else "Notification History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    if (state.unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) {
                            Text(if (bn) "সব পঠিত করুন" else "Mark All Read", color = emAccent)
                        }
                    }
                }
            }
            if (state.notifications.isEmpty()) {
                item {
                    RichTintedCard(accent = c.mutedText, tintAlpha = if (c.isDark) 0.08f else 0.04f, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PremiumIconBadge(TutionIcons.Bell, c.mutedText, c.sandSurface, size = 40.dp, cornerRadius = 12.dp)
                            Text(
                                if (bn) "এখনও কোনো নোটিফিকেশন ইতিহাস নেই।" else "No notifications logged yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.mutedText
                            )
                        }
                    }
                }
            } else {
                items(state.notifications, key = { it.id }) { log ->
                    RichTintedCard(
                        accent = if (log.isRead) c.mutedText else emAccent,
                        tintAlpha = if (log.isRead) (if (c.isDark) 0.06f else 0.03f) else (if (c.isDark) 0.14f else 0.07f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PremiumIconBadge(
                                icon = if (log.category == "overdue") TutionIcons.AlertTriangle else TutionIcons.Bell,
                                tint = if (log.category == "overdue") c.due else emAccent,
                                containerStart = if (log.category == "overdue") c.dueSoft else c.emeraldContainer,
                                size = 38.dp,
                                cornerRadius = 12.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(log.body, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showRationale) {
        TutionDialogShell(onDismissRequest = { showRationale = false }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumIconBadge(TutionIcons.Bell, c.gold, c.heroStart, c.heroEnd, size = 46.dp, cornerRadius = 14.dp)
                Text(
                    if (bn) "নোটিফিকেশন কেন প্রয়োজন?" else "Why Enable Notifications?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            Text(
                if (bn) "Tution Pay আপনার ডিভাইসেই অফলাইন টিউশন ফি, বকেয়া, আসন্ন ব্যাচ ও উপস্থিতির সময়মতো রিমাইন্ডার পাঠাতে এই অনুমতি ব্যবহার করে। আমরা কোনো ব্যক্তিগত তথ্য বাইরে পাঠাই না।"
                else "Tution Pay uses notification permission solely to send on-device reminders for unpaid tuition fees, upcoming due dates, scheduled batches, and attendance. You can customize or mute everything anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedText
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showRationale = false }) {
                    Text(if (bn) "এখন নয়" else "Not Now", color = c.mutedText)
                }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "চালু করুন" else "Continue",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        showRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            hasPermission = true
                        }
                    }
                )
            }
        }
    }

    activeTimePicker?.let { (title, initial, onPicked) ->
        Tution12HourTimePickerDialog(
            title = title,
            initial = initial,
            bn = bn,
            onDismiss = { activeTimePicker = null },
            onConfirm = { picked ->
                onPicked(picked.hour24, picked.minute)
                activeTimePicker = null
            }
        )
    }
}

@Composable
private fun NotifCategoryToggle(
    icon: ImageVector,
    tint: Color,
    softBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PremiumIconBadge(icon = icon, tint = tint, containerStart = softBg, size = 38.dp, cornerRadius = 12.dp, iconSize = 18.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else TutionTheme.colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TutionTheme.colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
