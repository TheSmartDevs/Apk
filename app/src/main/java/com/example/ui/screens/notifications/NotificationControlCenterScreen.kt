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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.Teacher
import com.example.domain.UserProfile
import com.example.domain.notifications.ClockFormatMode
import com.example.domain.notifications.DayPreset
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.GroupingMode
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.domain.notifications.QuietHoursPolicy
import com.example.domain.notifications.ReminderSlot
import com.example.domain.notifications.SchedulingMode
import com.example.domain.notifications.TutorNotificationOverride
import com.example.domain.notifications.VibrationPattern
import com.example.notifications.SmartNotificationEngine
import com.example.ui.components.AppIcons
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.TeacherAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDigits
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationControlCenterScreen(
    settings: GlobalNotificationSettings,
    teachers: List<Teacher>,
    overridesByTeacherId: Map<Long, TutorNotificationOverride>,
    unreadHistoryCount: Int,
    missingEntriesCount: Int,
    userProfile: UserProfile,
    onUpdateSettings: ((GlobalNotificationSettings) -> GlobalNotificationSettings) -> Unit,
    onOpenTutorOverride: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMissingEntries: () -> Unit,
    onSendTest: (title: String, body: String, category: NotificationCategory) -> Boolean,
    onRequestPermission: () -> Unit,
    onResetSchedules: () -> Unit,
    onResetMessages: () -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lang = strings.language
    val isBn = lang == AppLanguage.BANGLA
    val device24 = remember { DateFormat.is24HourFormat(context) }
    val hasPermission = SmartNotificationEngine.hasNotificationPermission(context)

    var expandedSection by remember { mutableStateOf("schedule") }
    var activeCategory by remember { mutableStateOf(NotificationCategory.MISSING_ENTRY) }
    var previewStage by remember { mutableIntStateOf(1) } // 1=first, 2=second, 3=final, 0=grouped
    var testNotice by remember { mutableStateOf<String?>(null) }

    var showAddSlotPicker by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<ReminderSlot?>(null) }
    var labelEditingSlot by remember { mutableStateOf<ReminderSlot?>(null) }
    var showCutoffPicker by remember { mutableStateOf(false) }
    var showQuietStartPicker by remember { mutableStateOf(false) }
    var showQuietEndPicker by remember { mutableStateOf(false) }
    var resetDialogType by remember { mutableStateOf<String?>(null) }

    val activeCatCfg = settings.categoryConfig(activeCategory)
    val effectiveLangMode = if (activeCatCfg.languageMode != NotificationLanguageMode.FOLLOW_APP) {
        activeCatCfg.languageMode
    } else {
        settings.globalLanguageMode
    }
    val resolvedPreviewLang = effectiveLangMode.resolveLanguage(lang)
    val previewTemplates = NotificationTemplateEngine.resolveTemplateSet(
        config = activeCatCfg,
        overrideTemplates = null,
        effectiveLangMode = effectiveLangMode,
        appLanguage = lang
    )
    val previewCtx = NotificationTemplateEngine.TemplateContext(
        tutorName = teachers.firstOrNull()?.displayTitle ?: if (isBn) "রাহুল স্যার" else "Rahim Sir",
        studentName = userProfile.firstName.ifBlank { if (isBn) "আবির" else "Abir" },
        date = LedgerDate.today(),
        timeText = NotificationTemplateEngine.formatMinutes(
            activeCatCfg.slots.firstOrNull { it.enabled }?.minutesOfDay ?: (19 * 60),
            settings.clockFormat,
            device24,
            resolvedPreviewLang
        ),
        subject = teachers.firstOrNull()?.subjects?.firstOrNull() ?: if (isBn) "গণিত" else "Mathematics",
        className = userProfile.academicClass.ifBlank { "Class 10" },
        missingCount = maxOf(missingEntriesCount, 2),
        reminderNumber = previewStage.coerceAtLeast(1)
    )
    val (previewTitle, previewBody) = if (previewStage == 0) {
        NotificationTemplateEngine.renderGrouped(previewTemplates, previewCtx, resolvedPreviewLang)
    } else {
        NotificationTemplateEngine.renderSingle(previewTemplates, previewStage, 3, previewCtx, resolvedPreviewLang)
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
            onUpdateSettings { cur ->
                cur.copy(defaultSoundUri = uri?.toString(), defaultSoundTitle = title)
            }
        }
    }

    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) "" else key
    }

    fun updateActiveCat(transform: (com.example.domain.notifications.CategoryNotificationConfig) -> com.example.domain.notifications.CategoryNotificationConfig) {
        onUpdateSettings { cur ->
            val updated = transform(cur.categoryConfig(activeCategory))
            cur.copy(categories = cur.categories + (activeCategory to updated))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("notification_control_center"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = if (isBn) "স্মার্ট নোটিফিকেশন" else "Smart Notifications",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_center_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory, modifier = Modifier.testTag("notif_center_history_btn")) {
                        Icon(Icons.Rounded.History, contentDescription = "Notification history")
                    }
                }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permission Warning Banner (if denied)
            if (!hasPermission) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    text = if (isBn) "নোটিফিকেশন অনুমতি বন্ধ আছে" else "Notifications Are Blocked",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                text = if (isBn) {
                                    "রিমাইন্ডার পেতে অ্যাপের নোটিফিকেশন অনুমতি চালু করুন।"
                                } else {
                                    "Grant permission or enable notifications in Android settings so reminders can appear."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onRequestPermission, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(if (isBn) "অনুমতি দিন" else "Allow")
                                }
                                OutlinedButton(
                                    onClick = { SmartNotificationEngine.openSystemNotificationSettings(context) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "সেটিংস" else "System Settings")
                                }
                            }
                        }
                    }
                }
            }

            // Live Interactive Notification Preview Card
            item {
                LiveNotificationPreviewCard(
                    title = previewTitle,
                    body = previewBody,
                    timeLabel = previewCtx.timeText,
                    categoryLabel = if (isBn) activeCategory.labelBn else activeCategory.labelEn,
                    isBn = resolvedPreviewLang == AppLanguage.BANGLA,
                    onSendTest = {
                        val ok = onSendTest(previewTitle, previewBody, activeCategory)
                        testNotice = if (ok) {
                            if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে (কোনো হিসাব পরিবর্তিত হয়নি)।" else "Test sent! No tutor records or salary data touched."
                        } else {
                            if (isBn) "অনুমতি না থাকায় পাঠানো যায়নি।" else "Permission required to show test alert."
                        }
                    },
                    testNotice = testNotice
                )
            }

            // Category selector strip (controls sections B, C, F, and preview!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "কনফিগার করার বিভাগ নির্বাচন করুন" else "Editing Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = LedgerTheme.colors.mutedText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotificationCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = activeCategory == cat,
                                onClick = { activeCategory = cat },
                                label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // A — MAIN CONTROLS
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Bell,
                    title = if (isBn) "প্রধান নিয়ন্ত্রণ" else "Main Controls",
                    subtitle = if (settings.masterEnabled) {
                        if (isBn) "স্মার্ট রিমাইন্ডার সক্রিয়" else "Master notifications enabled"
                    } else {
                        if (isBn) "সব রিমাইন্ডার বন্ধ" else "All reminders paused"
                    },
                    expanded = expandedSection == "main",
                    onToggle = { toggleSection("main") },
                    badgeText = if (settings.masterEnabled) "ON" else "OFF",
                    testTag = "section_main_controls"
                ) {
                    SettingToggleItem(
                        title = if (isBn) "মাস্টার নোটিফিকেশন সুইচ" else "Master Notifications",
                        subtitle = if (isBn) "সব বিভাগের রিমাইন্ডার একসাথে চালু বা বন্ধ করুন" else "Globally enable or pause all Tutor Pay alerts",
                        checked = settings.masterEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(masterEnabled = on) } },
                        testTag = "master_notif_switch"
                    )
                    NotificationCategory.entries.forEach { cat ->
                        val c = settings.categoryConfig(cat)
                        SettingToggleItem(
                            title = if (isBn) cat.labelBn else cat.labelEn,
                            subtitle = if (isBn) cat.descriptionBn else cat.descriptionEn,
                            checked = c.enabled,
                            onCheckedChange = { on ->
                                onUpdateSettings { cur ->
                                    cur.copy(categories = cur.categories + (cat to cur.categoryConfig(cat).copy(enabled = on)))
                                }
                            }
                        )
                    }
                }
            }

            // B — REMINDER SCHEDULE (Unlimited custom times + add/edit/duplicate/reorder/delete)
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Clock,
                    title = if (isBn) "কাস্টম সময়সূচি" else "Reminder Schedule",
                    subtitle = if (isBn) {
                        "${activeCatCfg.slots.count { it.enabled }.toString().localizedDigits(lang)}টি সময় সক্রিয়"
                    } else {
                        "${activeCatCfg.slots.count { it.enabled }} active time(s) • Unlimited slots"
                    },
                    expanded = expandedSection == "schedule",
                    onToggle = { toggleSection("schedule") },
                    badgeText = "${activeCatCfg.slots.size}",
                    testTag = "section_schedule"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SchedulingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = activeCatCfg.schedulingMode == mode,
                                onClick = { updateActiveCat { it.copy(schedulingMode = mode) } },
                                label = { Text(if (isBn) mode.labelBn else mode.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isBn) "সময় প্রদর্শনের ফরম্যাট" else "Clock Format",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClockFormatMode.entries.forEach { cf ->
                            FilterChip(
                                selected = settings.clockFormat == cf,
                                onClick = { onUpdateSettings { it.copy(clockFormat = cf) } },
                                label = { Text(if (isBn) cf.labelBn else cf.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    if (activeCatCfg.schedulingMode == SchedulingMode.EXACT_TIMES) {
                        activeCatCfg.slots.forEachIndexed { idx, slot ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { editingSlot = slot }
                                        ) {
                                            Text(
                                                text = NotificationTemplateEngine.formatMinutes(
                                                    slot.minutesOfDay, settings.clockFormat, device24, lang
                                                ),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            if (slot.label.isNotBlank()) {
                                                Text(
                                                    text = slot.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = LedgerTheme.colors.mutedText
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = slot.enabled,
                                            onCheckedChange = { on ->
                                                updateActiveCat { c ->
                                                    c.copy(slots = c.slots.map { if (it.id == slot.id) it.copy(enabled = on) else it })
                                                }
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = { labelEditingSlot = slot }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Rename slot", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            updateActiveCat { c ->
                                                val copy = slot.copy(id = "slot_${System.currentTimeMillis()}_${idx}")
                                                c.copy(slots = c.slots + copy)
                                            }
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate slot", modifier = Modifier.size(18.dp))
                                        }
                                        if (idx > 0) {
                                            IconButton(onClick = {
                                                updateActiveCat { c ->
                                                    val m = c.slots.toMutableList()
                                                    val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                                    c.copy(slots = m)
                                                }
                                            }) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (idx < activeCatCfg.slots.lastIndex) {
                                            IconButton(onClick = {
                                                updateActiveCat { c ->
                                                    val m = c.slots.toMutableList()
                                                    val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                                    c.copy(slots = m)
                                                }
                                            }) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(onClick = {
                                            updateActiveCat { c -> c.copy(slots = c.slots.filterNot { it.id == slot.id }) }
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete slot", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showAddSlotPicker = true },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_reminder_slot_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "নতুন রিমাইন্ডার সময় যোগ করুন" else "Add Reminder Time")
                        }
                    } else {
                        Text(
                            text = if (isBn) {
                                "ক্লাসের নির্ধারিত সময়ের পর প্রথম বিরতি (মিনিট)"
                            } else {
                                "First delay after class deadline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 30, 45, 60, 90, 120).forEach { m ->
                                FilterChip(
                                    selected = activeCatCfg.firstDelayMinutes == m,
                                    onClick = { updateActiveCat { it.copy(firstDelayMinutes = m) } },
                                    label = { Text("${m}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isBn) "পরবর্তী ফলো-আপ বিরতিসমূহ" else "Follow-up intervals after first alert",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30, 60, 120, 180, 240, 360).forEach { m ->
                                val selected = m in activeCatCfg.intervalMinutesList
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        updateActiveCat { c ->
                                            val next = if (selected) c.intervalMinutesList - m else (c.intervalMinutesList + m).sorted()
                                            c.copy(intervalMinutesList = next.ifEmpty { listOf(60) })
                                        }
                                    },
                                    label = { Text(if (m >= 60) "${m / 60}h" else "${m}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            // C — FREQUENCY & INTERVAL LIMITS
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Repeat,
                    title = if (isBn) "বার সংখ্যা ও বিরতি" else "Frequency & Limits",
                    subtitle = if (isBn) {
                        "সর্বোচ্চ ${activeCatCfg.maxPerDay} বার/দিন • বিরতি ${activeCatCfg.minGapMinutes} মি."
                    } else {
                        "Max ${activeCatCfg.maxPerDay}/day • Min gap ${activeCatCfg.minGapMinutes}m"
                    },
                    expanded = expandedSection == "frequency",
                    onToggle = { toggleSection("frequency") },
                    testTag = "section_frequency"
                ) {
                    Text(if (isBn) "দিনে সর্বোচ্চ রিমাইন্ডার" else "Maximum reminders per day", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 4, 5, 6, 8, 10).forEach { n ->
                            FilterChip(
                                selected = activeCatCfg.maxPerDay == n,
                                onClick = { updateActiveCat { it.copy(maxPerDay = n) } },
                                label = { Text("${n.toString().localizedDigits(lang)}×") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(if (isBn) "প্রতি বাদ পড়া এন্ট্রিতে সর্বোচ্চ" else "Max reminders per missing entry", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 4, 5).forEach { n ->
                            FilterChip(
                                selected = activeCatCfg.maxPerMissingEntry == n,
                                onClick = { updateActiveCat { it.copy(maxPerMissingEntry = n) } },
                                label = { Text("${n.toString().localizedDigits(lang)}×") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(if (isBn) "দুটি রিমাইন্ডারের ন্যূনতম বিরতি" else "Minimum gap between reminders", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 60, 90, 120, 180, 240).forEach { m ->
                            FilterChip(
                                selected = activeCatCfg.minGapMinutes == m,
                                onClick = { updateActiveCat { it.copy(minGapMinutes = m) } },
                                label = { Text(if (m >= 60) "${m / 60}h" else "${m}m") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    SettingToggleItem(
                        title = if (isBn) "নির্দিষ্ট সময়ের পর বন্ধ" else "Stop After Cutoff Time",
                        subtitle = NotificationTemplateEngine.formatMinutes(activeCatCfg.cutoffMinutes, settings.clockFormat, device24, lang),
                        checked = activeCatCfg.stopAfterCutoff,
                        onCheckedChange = { on -> updateActiveCat { it.copy(stopAfterCutoff = on) } }
                    )
                    if (activeCatCfg.stopAfterCutoff) {
                        OutlinedButton(
                            onClick = { showCutoffPicker = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (isBn) "কাট-অফ সময় পরিবর্তন করুন" else "Set Cutoff Time")
                        }
                    }
                    SettingToggleItem(
                        title = if (isBn) "পরের দিন আবার মনে করাবে" else "Repeat Next Day If Unresolved",
                        subtitle = if (isBn) "এন্ট্রি না দিলে পরবর্তী নির্ধারিত দিনে জানাবে" else "Follow up again on the next allowed day",
                        checked = activeCatCfg.repeatNextDay,
                        onCheckedChange = { on -> updateActiveCat { it.copy(repeatNextDay = on) } }
                    )
                    SettingToggleItem(
                        title = if (isBn) "মিস হওয়া রিমাইন্ডার আবার সাজান" else "Reschedule Missed Trigger",
                        subtitle = if (isBn) "বন্ধ থাকলে একসাথে একাধিক বার্তা না পাঠিয়ে শুধু সর্বশেষটি পাঠাবে" else "When off, avoids burst spam by sending only the latest reached slot",
                        checked = activeCatCfg.rescheduleMissed,
                        onCheckedChange = { on -> updateActiveCat { it.copy(rescheduleMissed = on) } }
                    )
                }
            }

            // D — INDIVIDUAL TUTOR SETTINGS
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Tutors,
                    title = if (isBn) "ব্যক্তিগত শিক্ষক সেটিংস" else "Individual Tutor Settings",
                    subtitle = if (isBn) {
                        "${overridesByTeacherId.count { it.value.useCustomSettings }} জনের কাস্টম নিয়ম চালু"
                    } else {
                        "${overridesByTeacherId.count { it.value.useCustomSettings }} custom override(s)"
                    },
                    expanded = expandedSection == "tutors",
                    onToggle = { toggleSection("tutors") },
                    testTag = "section_tutors"
                ) {
                    if (teachers.isEmpty()) {
                        Text(
                            text = if (isBn) "কাস্টম নিয়ম দিতে আগে শিক্ষক যোগ করুন।" else "Add a tutor first to customize per-tutor alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    } else {
                        teachers.forEach { t ->
                            val hasCustom = overridesByTeacherId[t.id]?.useCustomSettings == true
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTutorOverride(t.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TeacherAvatar(teacher = t, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.displayTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = if (hasCustom) {
                                                if (isBn) "কাস্টম নিয়ম সক্রিয়" else "Custom rules active"
                                            } else {
                                                if (isBn) "গ্লোবাল ডিফল্ট অনুসরণ করছে" else "Following global defaults"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (hasCustom) LedgerTheme.colors.success else LedgerTheme.colors.mutedText
                                        )
                                    }
                                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = LedgerTheme.colors.mutedText)
                                }
                            }
                        }
                    }
                }
            }

            // E — STUDENT PROFILE ISOLATION NOTE (Honest offline single-profile scope)
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.School,
                    title = if (isBn) "শিক্ষার্থী প্রোফাইল ও তথ্য" else "Student Profile Scope",
                    subtitle = userProfile.fullName.ifBlank { if (isBn) "একক অফলাইন প্রোফাইল" else "Single offline profile" },
                    expanded = expandedSection == "student",
                    onToggle = { toggleSection("student") }
                ) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = LedgerTheme.colors.coralText)
                        Text(
                            text = if (isBn) {
                                "এই অফলাইন সংস্করণে একটি শিক্ষার্থী প্রোফাইল (${userProfile.fullName.ifBlank { "আপনার প্রোফাইল" }}) সংরক্ষিত থাকে। {student_name} এবং {class_name} প্লেসহোল্ডারে আপনার প্রোফাইল তথ্য স্বয়ংক্রিয়ভাবে বসে যায়। বহু-অ্যাকাউন্ট লগইন ছাড়াই প্রতিটি শিক্ষকের জন্য আলাদা নিয়ম সেট করা যাবে।"
                            } else {
                                "This offline edition stores a single local student profile (${userProfile.fullName.ifBlank { "your profile" }}). Placeholders {student_name} and {class_name} automatically fill from it, and every tutor can have completely separate notification rules."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }
            }

            // F — CUSTOM MESSAGE BUILDER
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.Edit,
                    title = if (isBn) "মেসেজ বিল্ডার ও টেমপ্লেট" else "Message Builder",
                    subtitle = if (isBn) "ডাইনামিক প্লেসহোল্ডারসহ নিজস্ব বার্তা লিখুন" else "Custom title/body with 10 dynamic placeholders",
                    expanded = expandedSection == "messages",
                    onToggle = { toggleSection("messages") },
                    testTag = "section_messages"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to if (isBn) "১ম বার্তা" else "1st Alert",
                            2 to if (isBn) "২য় বার্তা" else "2nd Alert",
                            3 to if (isBn) "শেষ বার্তা" else "Final",
                            0 to if (isBn) "গ্রুপ বার্তা" else "Grouped"
                        ).forEach { (stage, lbl) ->
                            FilterChip(
                                selected = previewStage == stage,
                                onClick = { previewStage = stage },
                                label = { Text(lbl) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    val currentSet = activeCatCfg.customTemplates ?: previewTemplates
                    val titleVal = when (previewStage) {
                        0 -> currentSet.groupedTitle
                        2 -> currentSet.secondTitle
                        3 -> currentSet.finalTitle
                        else -> currentSet.firstTitle
                    }
                    val bodyVal = when (previewStage) {
                        0 -> currentSet.groupedBody
                        2 -> currentSet.secondBody
                        3 -> currentSet.finalBody
                        else -> currentSet.firstBody
                    }

                    OutlinedTextField(
                        value = titleVal,
                        onValueChange = { newTitle ->
                            updateActiveCat { c ->
                                val base = c.customTemplates ?: previewTemplates
                                val updated = when (previewStage) {
                                    0 -> base.copy(groupedTitle = newTitle)
                                    2 -> base.copy(secondTitle = newTitle)
                                    3 -> base.copy(finalTitle = newTitle)
                                    else -> base.copy(firstTitle = newTitle)
                                }
                                c.copy(customTemplates = updated, languageMode = NotificationLanguageMode.CUSTOM)
                            }
                        },
                        label = { Text(if (isBn) "নোটিফিকেশন শিরোনাম" else "Notification Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("template_title_input")
                    )

                    OutlinedTextField(
                        value = bodyVal,
                        onValueChange = { newBody ->
                            updateActiveCat { c ->
                                val base = c.customTemplates ?: previewTemplates
                                val updated = when (previewStage) {
                                    0 -> base.copy(groupedBody = newBody)
                                    2 -> base.copy(secondBody = newBody)
                                    3 -> base.copy(finalBody = newBody)
                                    else -> base.copy(firstBody = newBody)
                                }
                                c.copy(customTemplates = updated, languageMode = NotificationLanguageMode.CUSTOM)
                            }
                        },
                        label = { Text(if (isBn) "নোটিফিকেশন বার্তা" else "Notification Body") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("template_body_input")
                    )

                    Text(
                        text = if (isBn) "প্লেসহোল্ডার ট্যাপ করে যোগ করুন:" else "Tap placeholder to append:",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTheme.colors.mutedText
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        NotificationTemplateEngine.supportedPlaceholders.forEach { (token, _) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    updateActiveCat { c ->
                                        val base = c.customTemplates ?: previewTemplates
                                        val updated = when (previewStage) {
                                            0 -> base.copy(groupedBody = "${base.groupedBody} $token".trim())
                                            2 -> base.copy(secondBody = "${base.secondBody} $token".trim())
                                            3 -> base.copy(finalBody = "${base.finalBody} $token".trim())
                                            else -> base.copy(firstBody = "${base.firstBody} $token".trim())
                                        }
                                        c.copy(customTemplates = updated, languageMode = NotificationLanguageMode.CUSTOM)
                                    }
                                },
                                label = { Text(token, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { resetDialogType = "messages" },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "বার্তা ডিফল্টে ফিরিয়ে নিন" else "Restore Default Messages")
                    }
                }
            }

            // G — INDEPENDENT NOTIFICATION LANGUAGE
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Globe,
                    title = if (isBn) "নোটিফিকেশনের ভাষা" else "Notification Language",
                    subtitle = if (isBn) settings.globalLanguageMode.labelBn else settings.globalLanguageMode.labelEn,
                    expanded = expandedSection == "language",
                    onToggle = { toggleSection("language") },
                    testTag = "section_language"
                ) {
                    Text(
                        text = if (isBn) {
                            "অ্যাপের ভাষা বদলালেও আলাদাভাবে নির্বাচিত নোটিফিকেশনের ভাষা অপরিবর্তিত থাকবে।"
                        } else {
                            "Changing app UI language will never overwrite an independently selected notification language."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NotificationLanguageMode.entries.forEach { lm ->
                            FilterChip(
                                selected = settings.globalLanguageMode == lm,
                                onClick = { onUpdateSettings { it.copy(globalLanguageMode = lm) } },
                                label = { Text(if (isBn) lm.labelBn else lm.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // H — NOTIFICATION DAYS
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Calendar,
                    title = if (isBn) "অনুমোদিত দিনসমূহ" else "Notification Days",
                    subtitle = settings.allowedDays.sorted().joinToString(", ") {
                        NotificationTemplateEngine.dayShortLocalized(it, lang)
                    },
                    expanded = expandedSection == "days",
                    onToggle = { toggleSection("days") },
                    testTag = "section_days"
                ) {
                    SettingToggleItem(
                        title = if (isBn) "শুধু নির্বাচিত দিনে পাঠাবে" else "Selected Days Only",
                        subtitle = if (isBn) "বন্ধ থাকলে সপ্তাহের সব দিনেই কার্যকর" else "Limit reminders strictly to selected weekdays",
                        checked = settings.selectedDaysOnly,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(selectedDaysOnly = on) } }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.allowedDays == preset.days,
                                onClick = { onUpdateSettings { it.copy(allowedDays = preset.days, selectedDaysOnly = true) } },
                                label = { Text(if (isBn) preset.labelBn else preset.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    DayToggleStrip(
                        selectedDays = settings.allowedDays,
                        language = lang,
                        onToggleDay = { day ->
                            onUpdateSettings { cur ->
                                val next = if (day in cur.allowedDays) cur.allowedDays - day else cur.allowedDays + day
                                cur.copy(allowedDays = next.ifEmpty { setOf(day) })
                            }
                        }
                    )
                }
            }

            // I — QUIET HOURS (including overnight ranges)
            item {
                ExpandableNotificationSection(
                    icon = AppIcons.Moon,
                    title = if (isBn) "নীরব সময় (Quiet Hours)" else "Quiet Hours",
                    subtitle = if (settings.quietHours.enabled) {
                        "${NotificationTemplateEngine.formatMinutes(settings.quietHours.startMinutes, settings.clockFormat, device24, lang)} – ${NotificationTemplateEngine.formatMinutes(settings.quietHours.endMinutes, settings.clockFormat, device24, lang)}"
                    } else {
                        if (isBn) "নিষ্ক্রিয়" else "Off"
                    },
                    expanded = expandedSection == "quiet",
                    onToggle = { toggleSection("quiet") },
                    testTag = "section_quiet_hours"
                ) {
                    SettingToggleItem(
                        title = if (isBn) "নীরব সময় চালু করুন" else "Enable Quiet Hours",
                        subtitle = if (isBn) "রাত ১০টা–সকাল ৭টার মতো ওভারনাইট সময়ও সমর্থিত" else "Supports overnight ranges (e.g., 10:00 PM – 7:00 AM)",
                        checked = settings.quietHours.enabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(quietHours = it.quietHours.copy(enabled = on)) } },
                        testTag = "quiet_hours_switch"
                    )
                    if (settings.quietHours.enabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showQuietStartPicker = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("${if (isBn) "শুরু:" else "Start:"} ${NotificationTemplateEngine.formatMinutes(settings.quietHours.startMinutes, settings.clockFormat, device24, lang)}")
                            }
                            OutlinedButton(
                                onClick = { showQuietEndPicker = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("${if (isBn) "শেষ:" else "End:"} ${NotificationTemplateEngine.formatMinutes(settings.quietHours.endMinutes, settings.clockFormat, device24, lang)}")
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietHoursPolicy.entries.forEach { pol ->
                                FilterChip(
                                    selected = settings.quietHours.policy == pol,
                                    onClick = { onUpdateSettings { it.copy(quietHours = it.quietHours.copy(policy = pol)) } },
                                    label = { Text(if (isBn) pol.labelBn else pol.labelEn) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        SettingToggleItem(
                            title = if (isBn) "নীরব সময় শেষে পাঠান" else "Deliver After Quiet Hours End",
                            subtitle = if (isBn) "একসাথে অনেকগুলো বার্তা না পাঠিয়ে সংক্ষিপ্তভাবে পাঠাবে" else "Never bursts queued alerts simultaneously",
                            checked = settings.quietHours.deliverAfterEnd,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(quietHours = it.quietHours.copy(deliverAfterEnd = on)) } }
                        )
                    }
                }
            }

            // J — SOUND & VIBRATION
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.MusicNote,
                    title = if (isBn) "সাউন্ড ও ভাইব্রেশন" else "Sound & Vibration",
                    subtitle = if (settings.defaultSoundEnabled) settings.defaultSoundTitle else if (isBn) "সাইলেন্ট" else "Muted",
                    expanded = expandedSection == "sound",
                    onToggle = { toggleSection("sound") },
                    testTag = "section_sound"
                ) {
                    SettingToggleItem(
                        title = if (isBn) "নোটিফিকেশন সাউন্ড" else "Sound",
                        subtitle = settings.defaultSoundTitle,
                        checked = settings.defaultSoundEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(defaultSoundEnabled = on) } }
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                settings.defaultSoundUri?.let {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                                }
                            }
                            ringtoneLauncher.launch(intent)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "রিংটোন পরিবর্তন করুন" else "Pick System Ringtone")
                    }
                    SettingToggleItem(
                        title = if (isBn) "ভাইব্রেশন" else "Vibration",
                        subtitle = if (isBn) "নোটিফিকেশন আসলে ভাইব্রেট করবে" else "Vibrate on alert arrival",
                        checked = settings.defaultVibrationEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(defaultVibrationEnabled = on) } }
                    )
                    if (settings.defaultVibrationEnabled) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VibrationPattern.entries.forEach { pat ->
                                FilterChip(
                                    selected = settings.defaultVibrationPattern == pat,
                                    onClick = {
                                        onUpdateSettings { it.copy(defaultVibrationPattern = pat) }
                                        updateActiveCat { it.copy(vibrationPattern = pat) }
                                    },
                                    label = { Text(if (isBn) pat.labelBn else pat.labelEn) },
                                    leadingIcon = { Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    SettingToggleItem(
                        title = if (isBn) "অ্যাপ আইকন ব্যাজ" else "Launcher Badge",
                        subtitle = if (isBn) "সমর্থিত লঞ্চারে অপঠিত সংখ্যা দেখাবে" else "Show count badge where launcher supports it",
                        checked = settings.defaultBadgeEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(defaultBadgeEnabled = on) } }
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isBn) {
                                    "দ্রষ্টব্য: Android 8+ এ সিস্টেম চ্যানেলের সাউন্ড ও গুরুত্ব সরাসরি অ্যান্ড্রয়েড সেটিংস থেকেও নিয়ন্ত্রণ করা হয়।"
                                } else {
                                    "Note: On Android 8+, OS notification channels let you override sound, pop-on-screen, and importance directly in system settings."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                            OutlinedButton(
                                onClick = { SmartNotificationEngine.openSystemNotificationSettings(context, activeCategory.channelBaseId) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "সিস্টেম চ্যানেল সেটিংস" else "Open OS Channel Settings")
                            }
                        }
                    }
                }
            }

            // K — SMART GROUPING
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.Layers,
                    title = if (isBn) "স্মার্ট গ্রুপিং" else "Smart Grouping",
                    subtitle = if (isBn) settings.groupingMode.labelBn else settings.groupingMode.labelEn,
                    expanded = expandedSection == "grouping",
                    onToggle = { toggleSection("grouping") },
                    testTag = "section_grouping"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupingMode.entries.forEach { gm ->
                            FilterChip(
                                selected = settings.groupingMode == gm,
                                onClick = { onUpdateSettings { it.copy(groupingMode = gm) } },
                                label = { Text(if (isBn) gm.labelBn else gm.labelEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    if (settings.groupingMode == GroupingMode.AUTO_THRESHOLD) {
                        Text(
                            text = if (isBn) "কতগুলো বাদ পড়লে গ্রুপ হবে" else "Group when missing entries reach",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4, 5).forEach { n ->
                                FilterChip(
                                    selected = settings.autoGroupThreshold == n,
                                    onClick = { onUpdateSettings { it.copy(autoGroupThreshold = n) } },
                                    label = { Text("${n.toString().localizedDigits(lang)}+") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenMissingEntries,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (isBn) {
                                "আজকের বাদ পড়া ক্লাস দেখুন (${missingEntriesCount.toString().localizedDigits(lang)})"
                            } else {
                                "View Today's Missing Entries ($missingEntriesCount)"
                            }
                        )
                    }
                }
            }

            // L — NOTIFICATION HISTORY SHORTCUT
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.History,
                    title = if (isBn) "নোটিফিকেশন ইতিহাস" else "Notification History",
                    subtitle = if (isBn) "সার্চ, ফিল্টার ও পড়ার অবস্থা" else "Search, filter, mark read, or clear past alerts",
                    expanded = false,
                    onToggle = onOpenHistory,
                    badgeText = if (unreadHistoryCount > 0) "$unreadHistoryCount" else null,
                    testTag = "section_history_shortcut"
                ) {}
            }

            // M — ADVANCED & GRANULAR RESET
            item {
                ExpandableNotificationSection(
                    icon = Icons.Rounded.RestartAlt,
                    title = if (isBn) "রিসেট ও অ্যাডভান্সড" else "Advanced & Reset",
                    subtitle = if (isBn) "শিক্ষকের ডেটা অক্ষুণ্ণ রেখে রিসেট করুন" else "Granular resets never delete tutor or salary data",
                    expanded = expandedSection == "reset",
                    onToggle = { toggleSection("reset") },
                    testTag = "section_reset"
                ) {
                    OutlinedButton(
                        onClick = { resetDialogType = "schedules" },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "শুধু সময়সূচি রিসেট করুন" else "Reset Schedules Only")
                    }
                    OutlinedButton(
                        onClick = { resetDialogType = "messages" },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "শুধু বার্তা টেমপ্লেট রিসেট করুন" else "Reset Messages Only")
                    }
                    Button(
                        onClick = { resetDialogType = "all" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "সব নোটিফিকেশন সেটিংস রিসেট করুন" else "Reset All Notification Settings")
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }

    if (showAddSlotPicker) {
        TimePickerModalDialog(
            title = if (isBn) "নতুন রিমাইন্ডার সময়" else "Add Reminder Time",
            initialHour = 19,
            initialMinute = 0,
            is24Hour = device24,
            confirmLabel = if (isBn) "যোগ করুন" else "Add",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                updateActiveCat { c ->
                    c.copy(
                        slots = c.slots + ReminderSlot(
                            id = "slot_${System.currentTimeMillis()}",
                            hour = h,
                            minute = m,
                            enabled = true,
                            label = ""
                        )
                    )
                }
                showAddSlotPicker = false
            },
            onDismiss = { showAddSlotPicker = false }
        )
    }

    editingSlot?.let { slot ->
        TimePickerModalDialog(
            title = if (isBn) "সময় সম্পাদনা" else "Edit Reminder Time",
            initialHour = slot.hour,
            initialMinute = slot.minute,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                updateActiveCat { c ->
                    c.copy(slots = c.slots.map { if (it.id == slot.id) it.copy(hour = h, minute = m) else it })
                }
                editingSlot = null
            },
            onDismiss = { editingSlot = null }
        )
    }

    labelEditingSlot?.let { slot ->
        SlotLabelEditDialog(
            slot = slot,
            isBn = isBn,
            onSave = { newLabel ->
                updateActiveCat { c ->
                    c.copy(slots = c.slots.map { if (it.id == slot.id) it.copy(label = newLabel) else it })
                }
                labelEditingSlot = null
            },
            onDismiss = { labelEditingSlot = null }
        )
    }

    if (showCutoffPicker) {
        TimePickerModalDialog(
            title = if (isBn) "কাট-অফ সময়" else "Cutoff Time",
            initialHour = activeCatCfg.cutoffMinutes / 60,
            initialMinute = activeCatCfg.cutoffMinutes % 60,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                updateActiveCat { it.copy(cutoffMinutes = h * 60 + m) }
                showCutoffPicker = false
            },
            onDismiss = { showCutoffPicker = false }
        )
    }

    if (showQuietStartPicker) {
        TimePickerModalDialog(
            title = if (isBn) "নীরব সময় শুরু" else "Quiet Hours Start",
            initialHour = settings.quietHours.startMinutes / 60,
            initialMinute = settings.quietHours.startMinutes % 60,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                onUpdateSettings { it.copy(quietHours = it.quietHours.copy(startMinutes = h * 60 + m)) }
                showQuietStartPicker = false
            },
            onDismiss = { showQuietStartPicker = false }
        )
    }

    if (showQuietEndPicker) {
        TimePickerModalDialog(
            title = if (isBn) "নীরব সময় শেষ" else "Quiet Hours End",
            initialHour = settings.quietHours.endMinutes / 60,
            initialMinute = settings.quietHours.endMinutes % 60,
            is24Hour = device24,
            confirmLabel = if (isBn) "সংরক্ষণ" else "Save",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = { h, m ->
                onUpdateSettings { it.copy(quietHours = it.quietHours.copy(endMinutes = h * 60 + m)) }
                showQuietEndPicker = false
            },
            onDismiss = { showQuietEndPicker = false }
        )
    }

    resetDialogType?.let { type ->
        val (t, m, action) = when (type) {
            "schedules" -> Triple(
                if (isBn) "সময়সূচি রিসেট করবেন?" else "Reset schedules only?",
                if (isBn) "সব সময়সূচি ও নীরব সময় ডিফল্টে ফিরবে। শিক্ষক বা বার্তা টেমপ্লেট পরিবর্তন হবে না।" else "Restores schedules, days, and quiet hours to defaults. Messages and tutor data stay untouched.",
                onResetSchedules
            )
            "messages" -> Triple(
                if (isBn) "বার্তা টেমপ্লেট রিসেট করবেন?" else "Reset message templates?",
                if (isBn) "ইংরেজি ও বাংলা সব বার্তা টেমপ্লেট ডিফল্টে ফিরবে। সময়সূচি অপরিবর্তিত থাকবে।" else "Restores all English & Bangla notification templates to defaults. Schedules stay untouched.",
                onResetMessages
            )
            else -> Triple(
                if (isBn) "সব নোটিফিকেশন সেটিংস রিসেট করবেন?" else "Reset all notification settings?",
                if (isBn) "সব কাস্টম নিয়ম ও শিক্ষক ওভাররাইড রিসেট হবে। শিক্ষক, উপস্থিতি, পেমেন্ট ও প্রোফাইল সম্পূর্ণ নিরাপদ থাকবে।" else "Resets every notification setting and tutor override. Tutors, attendance, payments, and your profile remain untouched.",
                onResetAll
            )
        }
        ConfirmActionDialog(
            title = t,
            message = m,
            confirmLabel = if (isBn) "রিসেট" else "Reset",
            isDestructive = type == "all",
            onConfirm = action,
            onDismiss = { resetDialogType = null }
        )
    }
}
