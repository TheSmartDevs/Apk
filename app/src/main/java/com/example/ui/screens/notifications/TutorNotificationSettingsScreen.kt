package com.example.ui.screens.notifications

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.Teacher
import com.example.domain.UserProfile
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.MessageTemplateSet
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.domain.notifications.ReminderSlot
import com.example.domain.notifications.SchedulingMode
import com.example.domain.notifications.TutorNotificationOverride
import com.example.ui.components.AppIcons
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.TeacherAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDigits
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TutorNotificationSettingsScreen(
    teacher: Teacher,
    userProfile: UserProfile,
    globalSettings: GlobalNotificationSettings,
    existingOverride: TutorNotificationOverride?,
    onSave: (TutorNotificationOverride) -> Unit,
    onResetToGlobal: () -> Unit,
    onSendTest: (title: String, body: String) -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lang = strings.language
    val isBn = lang == AppLanguage.BANGLA
    val device24 = remember { DateFormat.is24HourFormat(context) }

    val defaultMeCfg = globalSettings.categoryConfig(NotificationCategory.MISSING_ENTRY)

    var draft by remember(teacher.id, existingOverride) {
        mutableStateOf(
            existingOverride ?: TutorNotificationOverride(
                teacherId = teacher.id,
                useCustomSettings = false,
                enabled = true,
                schedulingMode = defaultMeCfg.schedulingMode,
                customSlots = defaultMeCfg.slots,
                intervalMinutesList = defaultMeCfg.intervalMinutesList,
                firstDelayMinutes = defaultMeCfg.firstDelayMinutes,
                cutoffMinutes = defaultMeCfg.cutoffMinutes,
                maxPerDay = defaultMeCfg.maxPerDay,
                minGapMinutes = defaultMeCfg.minGapMinutes,
                maxPerMissingEntry = defaultMeCfg.maxPerMissingEntry,
                allowedDays = globalSettings.allowedDays,
                quietHoursEnabled = globalSettings.quietHours.enabled,
                quietStartMinutes = globalSettings.quietHours.startMinutes,
                quietEndMinutes = globalSettings.quietHours.endMinutes,
                languageMode = defaultMeCfg.languageMode,
                customTemplates = null,
                soundEnabled = defaultMeCfg.soundEnabled,
                soundUri = defaultMeCfg.soundUri,
                soundTitle = globalSettings.defaultSoundTitle,
                vibrationEnabled = defaultMeCfg.vibrationEnabled
            )
        )
    }

    var showAddTimePicker by remember { mutableStateOf(false) }
    var editingSlotId by remember { mutableStateOf<String?>(null) }
    var showQuietStartPicker by remember { mutableStateOf(false) }
    var showQuietEndPicker by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var testNotice by remember { mutableStateOf<String?>(null) }

    var customTitle by remember(draft.customTemplates) {
        mutableStateOf(draft.customTemplates?.firstTitle ?: "")
    }
    var customBody by remember(draft.customTemplates) {
        mutableStateOf(draft.customTemplates?.firstBody ?: "")
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = uri?.let {
                runCatching { RingtoneManager.getRingtone(context, it)?.getTitle(context) }.getOrNull()
            } ?: if (isBn) "ডিফল্ট" else "Default"
            draft = draft.copy(soundUri = uri?.toString(), soundTitle = title)
        }
    }

    val effectiveLangMode = draft.languageMode ?: defaultMeCfg.languageMode
    val resolvedLang = effectiveLangMode.resolveLanguage(lang)
    val previewTemplates = if (customTitle.isNotBlank() || customBody.isNotBlank()) {
        val base = NotificationTemplateEngine.resolveTemplateSet(defaultMeCfg, null, effectiveLangMode, lang)
        base.copy(
            firstTitle = customTitle.ifBlank { base.firstTitle },
            firstBody = customBody.ifBlank { base.firstBody }
        )
    } else {
        NotificationTemplateEngine.resolveTemplateSet(defaultMeCfg, draft.customTemplates, effectiveLangMode, lang)
    }
    val previewCtx = NotificationTemplateEngine.TemplateContext(
        tutorName = teacher.displayTitle,
        studentName = userProfile.firstName,
        date = LedgerDate.today(),
        timeText = NotificationTemplateEngine.formatMinutes(
            (draft.customSlots ?: defaultMeCfg.slots).firstOrNull { it.enabled }?.minutesOfDay ?: (19 * 60),
            globalSettings.clockFormat,
            device24,
            resolvedLang
        ),
        subject = teacher.subjects.firstOrNull().orEmpty(),
        className = userProfile.academicClass,
        missingCount = 1,
        reminderNumber = 1
    )
    val (previewTitle, previewBody) = NotificationTemplateEngine.renderSingle(
        previewTemplates, 1, draft.maxPerMissingEntry ?: 3, previewCtx, resolvedLang
    )

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("tutor_notif_settings_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = if (isBn) "শিক্ষকের রিমাইন্ডার" else "Tutor Reminders",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existingOverride != null) {
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Restore global defaults")
                        }
                    }
                }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tutor Header
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TeacherAvatar(teacher = teacher, size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(teacher.displayTitle, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = teacher.scheduleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }
                    }
                }
            }

            // Override Master Switch
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingToggleItem(
                            title = if (isBn) "কাস্টম নিয়ম ব্যবহার করুন" else "Use Custom Settings for This Tutor",
                            subtitle = if (isBn) {
                                "বন্ধ থাকলে গ্লোবাল ডিফল্ট নিয়ম অনুসরণ করবে"
                            } else {
                                "When off, follows your global Notification Control Center defaults"
                            },
                            checked = draft.useCustomSettings,
                            onCheckedChange = { draft = draft.copy(useCustomSettings = it) },
                            testTag = "tutor_override_toggle"
                        )
                        if (draft.useCustomSettings) {
                            SettingToggleItem(
                                title = if (isBn) "এই শিক্ষকের রিমাইন্ডার চালু" else "Enable Reminders for Tutor",
                                subtitle = if (isBn) "বন্ধ থাকলে এই শিক্ষকের কোনো সতর্কতা যাবে না" else "Turn off to mute alerts only for this tutor",
                                checked = draft.enabled,
                                onCheckedChange = { draft = draft.copy(enabled = it) }
                            )
                        }
                    }
                }
            }

            if (draft.useCustomSettings && draft.enabled) {
                // Live preview
                item {
                    LiveNotificationPreviewCard(
                        title = previewTitle,
                        body = previewBody,
                        timeLabel = previewCtx.timeText,
                        categoryLabel = teacher.displayTitle,
                        isBn = resolvedLang == AppLanguage.BANGLA,
                        onSendTest = {
                            val ok = onSendTest(previewTitle, previewBody)
                            testNotice = if (ok) {
                                if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!" else "Test notification sent!"
                            } else {
                                if (isBn) "নোটিফিকেশন অনুমতি প্রয়োজন।" else "Notification permission required."
                            }
                        },
                        testNotice = testNotice
                    )
                }

                // Schedule Times
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isBn) "রিমাইন্ডারের সময়সূচি" else "Custom Schedule", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SchedulingMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = (draft.schedulingMode ?: defaultMeCfg.schedulingMode) == mode,
                                        onClick = { draft = draft.copy(schedulingMode = mode) },
                                        label = { Text(if (isBn) mode.labelBn else mode.labelEn) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            val slots = draft.customSlots ?: defaultMeCfg.slots
                            slots.forEach { slot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingSlotId = slot.id }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = NotificationTemplateEngine.formatMinutes(
                                            slot.minutesOfDay, globalSettings.clockFormat, device24, lang
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = slot.enabled,
                                            onCheckedChange = { enabled ->
                                                draft = draft.copy(
                                                    customSlots = slots.map { if (it.id == slot.id) it.copy(enabled = enabled) else it }
                                                )
                                            }
                                        )
                                        IconButton(onClick = {
                                            draft = draft.copy(customSlots = slots.filterNot { it.id == slot.id })
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove time", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showAddTimePicker = true },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "নতুন সময় যোগ করুন" else "Add Reminder Time")
                            }
                        }
                    }
                }

                // Limits & Days
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isBn) "বার সংখ্যা ও দিন" else "Frequency & Days", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isBn) "প্রতিদিন সর্বোচ্চ রিমাইন্ডার" else "Max reminders per day",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 3, 4, 5, 6).forEach { n ->
                                    FilterChip(
                                        selected = (draft.maxPerDay ?: defaultMeCfg.maxPerDay) == n,
                                        onClick = { draft = draft.copy(maxPerDay = n, maxPerMissingEntry = n) },
                                        label = { Text("${n.toString().localizedDigits(lang)}×") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isBn) "ন্যূনতম বিরতি" else "Minimum gap between reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(15, 30, 60, 120, 180).forEach { m ->
                                    FilterChip(
                                        selected = (draft.minGapMinutes ?: defaultMeCfg.minGapMinutes) == m,
                                        onClick = { draft = draft.copy(minGapMinutes = m) },
                                        label = { Text(if (m >= 60) "${m / 60}h" else "${m}m") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isBn) "অনুমোদিত দিনসমূহ" else "Allowed days",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                            DayToggleStrip(
                                selectedDays = draft.allowedDays ?: globalSettings.allowedDays,
                                language = lang,
                                onToggleDay = { day ->
                                    val cur = draft.allowedDays ?: globalSettings.allowedDays
                                    val next = if (day in cur) cur - day else cur + day
                                    if (next.isNotEmpty()) draft = draft.copy(allowedDays = next)
                                }
                            )
                        }
                    }
                }

                // Quiet Hours, Language & Sound
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isBn) "নীরব সময়, ভাষা ও সাউন্ড" else "Quiet Hours, Language & Sound", style = MaterialTheme.typography.titleMedium)
                            SettingToggleItem(
                                title = if (isBn) "কাস্টম নীরব সময়" else "Custom Quiet Hours",
                                subtitle = "${NotificationTemplateEngine.formatMinutes(draft.quietStartMinutes ?: globalSettings.quietHours.startMinutes, globalSettings.clockFormat, device24, lang)} – ${NotificationTemplateEngine.formatMinutes(draft.quietEndMinutes ?: globalSettings.quietHours.endMinutes, globalSettings.clockFormat, device24, lang)}",
                                checked = draft.quietHoursEnabled ?: globalSettings.quietHours.enabled,
                                onCheckedChange = { draft = draft.copy(quietHoursEnabled = it) }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showQuietStartPicker = true },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (isBn) "শুরু" else "Start")
                                }
                                OutlinedButton(
                                    onClick = { showQuietEndPicker = true },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (isBn) "শেষ" else "End")
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                NotificationLanguageMode.entries.forEach { lm ->
                                    FilterChip(
                                        selected = (draft.languageMode ?: defaultMeCfg.languageMode) == lm,
                                        onClick = { draft = draft.copy(languageMode = lm) },
                                        label = { Text(if (isBn) lm.labelBn else lm.labelEn) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                        draft.soundUri?.let {
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                                        }
                                    }
                                    ringtoneLauncher.launch(intent)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(draft.soundTitle ?: (if (isBn) "সাউন্ড নির্বাচন করুন" else "Choose Sound"))
                            }
                            SettingToggleItem(
                                title = if (isBn) "ভাইব্রেশন" else "Vibration",
                                subtitle = if (isBn) "রিমাইন্ডার আসলে ভাইব্রেট করবে" else "Vibrate when this tutor alert arrives",
                                checked = draft.vibrationEnabled ?: true,
                                onCheckedChange = { draft = draft.copy(vibrationEnabled = it) }
                            )
                        }
                    }
                }

                // Custom Message Template Override
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isBn) "কাস্টম বার্তা (ঐচ্ছিক)" else "Custom Message (Optional)", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = customTitle,
                                onValueChange = { customTitle = it },
                                label = { Text(if (isBn) "শিরোনাম" else "Custom Title") },
                                placeholder = { Text("Class missing: {tutor_name}") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customBody,
                                onValueChange = { customBody = it },
                                label = { Text(if (isBn) "বার্তা" else "Custom Body") },
                                placeholder = { Text("{student_name}, log {subject} for {date}") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "{tutor_name} {student_name} {subject} {date} {day} {time} {reminder_number}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }
                    }
                }
            }

            // Save & Restore Global buttons
            item {
                Button(
                    onClick = {
                        val finalTemplates: MessageTemplateSet? = if (customTitle.isNotBlank() || customBody.isNotBlank()) {
                            val base = NotificationTemplateEngine.defaultEnglishTemplates(NotificationCategory.MISSING_ENTRY)
                            base.copy(
                                firstTitle = customTitle.ifBlank { base.firstTitle },
                                firstBody = customBody.ifBlank { base.firstBody },
                                secondTitle = customTitle.ifBlank { base.secondTitle },
                                secondBody = customBody.ifBlank { base.secondBody },
                                finalTitle = customTitle.ifBlank { base.finalTitle },
                                finalBody = customBody.ifBlank { base.finalBody }
                            )
                        } else null
                        onSave(draft.copy(customTemplates = finalTemplates))
                        onBack()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.coral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("save_tutor_notif_btn")
                ) {
                    Icon(AppIcons.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "সংরক্ষণ করুন" else "Save Tutor Preferences", style = MaterialTheme.typography.labelLarge)
                }
                if (existingOverride != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "গ্লোবাল ডিফল্টে ফিরিয়ে নিন" else "Restore Global Defaults")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showAddTimePicker) {
        TimePickerModalDialog(
            title = if (isBn) "সময় নির্বাচন করুন" else "Add Reminder Time",
            initialHour = 19,
            initialMinute = 0,
            is24Hour = device24,
            confirmLabel = if (isBn) "যোগ করুন" else "Add",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                val cur = draft.customSlots ?: defaultMeCfg.slots
                draft = draft.copy(
                    customSlots = cur + ReminderSlot(
                        id = "tutor_${teacher.id}_${System.currentTimeMillis()}",
                        hour = h,
                        minute = m,
                        enabled = true
                    )
                )
                showAddTimePicker = false
            },
            onDismiss = { showAddTimePicker = false }
        )
    }

    editingSlotId?.let { slotId ->
        val cur = draft.customSlots ?: defaultMeCfg.slots
        val slot = cur.firstOrNull { it.id == slotId }
        if (slot != null) {
            TimePickerModalDialog(
                title = if (isBn) "সময় পরিবর্তন করুন" else "Edit Reminder Time",
                initialHour = slot.hour,
                initialMinute = slot.minute,
                is24Hour = device24,
                confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
                cancelLabel = if (isBn) "বাতিল" else "Cancel",
                onConfirm = { h, m ->
                    draft = draft.copy(
                        customSlots = cur.map { if (it.id == slotId) it.copy(hour = h, minute = m) else it }
                    )
                    editingSlotId = null
                },
                onDismiss = { editingSlotId = null }
            )
        }
    }

    if (showQuietStartPicker) {
        val cur = draft.quietStartMinutes ?: globalSettings.quietHours.startMinutes
        TimePickerModalDialog(
            title = if (isBn) "নীরব সময় শুরু" else "Quiet Hours Start",
            initialHour = cur / 60,
            initialMinute = cur % 60,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                draft = draft.copy(quietStartMinutes = h * 60 + m)
                showQuietStartPicker = false
            },
            onDismiss = { showQuietStartPicker = false }
        )
    }

    if (showQuietEndPicker) {
        val cur = draft.quietEndMinutes ?: globalSettings.quietHours.endMinutes
        TimePickerModalDialog(
            title = if (isBn) "নীরব সময় শেষ" else "Quiet Hours End",
            initialHour = cur / 60,
            initialMinute = cur % 60,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                draft = draft.copy(quietEndMinutes = h * 60 + m)
                showQuietEndPicker = false
            },
            onDismiss = { showQuietEndPicker = false }
        )
    }

    if (showResetDialog) {
        ConfirmActionDialog(
            title = if (isBn) "গ্লোবাল ডিফল্টে ফিরবেন?" else "Restore global defaults?",
            message = if (isBn) {
                "${teacher.displayTitle}-এর কাস্টম রিমাইন্ডার মুছে গ্লোবাল সেটিংস প্রযোজ্য হবে।"
            } else {
                "Removes custom reminder overrides for ${teacher.displayTitle} and restores global settings."
            },
            confirmLabel = if (isBn) "রিসেট" else "Restore",
            isDestructive = false,
            onConfirm = {
                onResetToGlobal()
                onBack()
            },
            onDismiss = { showResetDialog = false }
        )
    }
}
