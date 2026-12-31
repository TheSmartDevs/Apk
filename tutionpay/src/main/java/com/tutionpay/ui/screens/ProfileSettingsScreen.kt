package com.tutionpay.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.ThemeMode
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun ProfileSettingsScreen(
    state: TutionUiState,
    onEditTeacher: () -> Unit,
    onEditAcademy: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onMethodsChange: (Set<String>) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onRestoreJson: (String) -> Unit
) {
    val s = LocalTutionStrings.current
    val bn = s.isBengali
    val prefs = state.preferences
    val teacher = prefs.teacherProfile
    val academy = prefs.academyProfile
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }
    var showAbout by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(s.navProfile, style = MaterialTheme.typography.headlineMedium) }

        // Teacher card
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), onClick = onEditTeacher) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PersonAvatar(teacher.fullName.ifBlank { "T" }, teacher.photoPath, size = 60.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(teacher.fullName.ifBlank { if (bn) "শিক্ষক প্রোফাইল" else "Teacher Profile" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOf(teacher.qualification, teacher.primarySubject).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { if (bn) "সম্পাদনা করতে ট্যাপ করুন" else "Tap to edit profile" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TutionTheme.colors.subtleText
                        )
                        if (teacher.phone.isNotBlank()) {
                            Text(PhoneUtils.formatDisplay(teacher.phone), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        }

        // Academy card (optional)
        item {
            SettingsRow(
                icon = Icons.Rounded.AccountBalance,
                title = s.academyProfile,
                subtitle = if (academy.isConfigured) academy.academyName else s.independentTutor,
                onClick = onEditAcademy
            )
        }
        item {
            SettingsRow(Icons.Rounded.Schedule, s.batchesAndSchedule, "${state.batches.size} batches", onOpenBatches)
        }
        item {
            SettingsRow(Icons.Rounded.Category, s.manageCategories, "${state.categories.size} categories", onOpenCategories)
        }
        item {
            SettingsRow(Icons.Rounded.Notifications, s.notifications, if (prefs.notifications.enabled) (if (bn) "সক্রিয়" else "Enabled") else (if (bn) "বন্ধ" else "Paused"), onOpenNotifications)
        }

        // App Language & Theme
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(if (bn) "অ্যাপ ভাষা" else "App Language", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = prefs.language == AppLanguage.ENGLISH, onClick = { onLanguageChange(AppLanguage.ENGLISH) }, label = { Text("English") })
                        FilterChip(selected = prefs.language == AppLanguage.BENGALI, onClick = { onLanguageChange(AppLanguage.BENGALI) }, label = { Text("বাংলা") })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(if (bn) "থিম" else "Appearance", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = prefs.themeMode == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) }, label = { Text(if (bn) "সিস্টেম" else "System") })
                        FilterChip(selected = prefs.themeMode == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) }, label = { Text(if (bn) "লাইট" else "Light") })
                        FilterChip(selected = prefs.themeMode == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) }, label = { Text(if (bn) "ডার্ক" else "Dark") })
                    }

                    Text(if (bn) "মুদ্রা প্রতীক" else "Currency Symbol", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("৳", "$", "₹", "€", "£").forEach { sym ->
                            FilterChip(selected = prefs.currencySymbol == sym, onClick = { onCurrencyChange(sym) }, label = { Text(sym) })
                        }
                    }

                    Text(if (bn) "সক্রিয় পেমেন্ট মাধ্যম" else "Payment Methods", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { pm ->
                            val enabled = pm.key in prefs.enabledPaymentMethods
                            FilterChip(
                                selected = enabled,
                                onClick = {
                                    val next = if (enabled) prefs.enabledPaymentMethods - pm.key else prefs.enabledPaymentMethods + pm.key
                                    if (next.isNotEmpty()) onMethodsChange(next)
                                },
                                label = { Text(pm.label(bn)) }
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore, CSV
        item { SettingsRow(Icons.Rounded.Backup, if (bn) "JSON ব্যাকআপ শেয়ার" else "Export JSON Backup", if (bn) "সব ডেটা নিরাপদে সংরক্ষণ করুন" else "Share full database snapshot", onExportJson) }
        item { SettingsRow(Icons.Rounded.TableChart, if (bn) "CSV রপ্তানি" else "Export Students CSV", if (bn) "স্প্রেডশিটে খুলতে পারবেন" else "Spreadsheet-ready student list", onExportCsv) }
        item { SettingsRow(Icons.Rounded.Restore, if (bn) "ব্যাকআপ পুনরুদ্ধার" else "Restore from JSON Backup", if (bn) "JSON ডেটা পেস্ট করুন" else "Import previously exported JSON", { showRestoreDialog = true }) }
        item { SettingsRow(Icons.Rounded.Info, s.aboutApp, "Tution Pay™ v1.0", { showAbout = true }) }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text(if (bn) "ব্যাকআপ পুনরুদ্ধার" else "Restore Backup JSON") },
            text = {
                OutlinedTextField(
                    value = restoreText,
                    onValueChange = { restoreText = it },
                    placeholder = { Text("{\"app\":\"TutionPay\", ...}") },
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (restoreText.isNotBlank()) onRestoreJson(restoreText)
                    showRestoreDialog = false
                }) { Text(if (bn) "পুনরুদ্ধার" else "Restore") }
            },
            dismissButton = { OutlinedButton(onClick = { showRestoreDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            icon = { BrandLogoImage(size = 56.dp) },
            title = { Text("Tution Pay™ v1.0", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    if (bn) "শিক্ষক, প্রাইভেট টিউটর, কোচিং শিক্ষক ও একাডেমির জন্য সম্পূর্ণ অফলাইন শিক্ষার্থী ও টিউশন পেমেন্ট ব্যবস্থাপনা অ্যাপ। আপনার সকল তথ্য শুধুমাত্র আপনার ডিভাইসেই সংরক্ষিত থাকে।"
                    else "Complete offline student, batch, attendance, and tuition payment management for teachers and coaching academies. All records stay private on your device.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { Button(onClick = { showAbout = false }) { Text(s.close) } }
        )
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TutionTheme.colors.subtleText)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TutionTheme.colors.subtleText)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherEditorScreen(
    initial: TeacherProfile,
    bn: Boolean,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onBack: () -> Unit,
    onSave: (TeacherProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial.fullName) }
    var photo by remember { mutableStateOf(initial.photoPath) }
    var qual by remember { mutableStateOf(initial.qualification) }
    var subject by remember { mutableStateOf(initial.primarySubject) }
    var addSubj by remember { mutableStateOf(initial.additionalSubjects) }
    var section by remember { mutableStateOf(initial.teachingSection) }
    var phone by remember { mutableStateOf(initial.phone) }
    var batchName by remember { mutableStateOf(initial.batchName) }
    var batchTime by remember { mutableStateOf(initial.batchTime) }
    var batchSchedule by remember { mutableStateOf(initial.batchSchedule) }
    var email by remember { mutableStateOf(initial.email) }
    var address by remember { mutableStateOf(initial.address) }
    var experience by remember { mutableStateOf(initial.experience) }
    var designation by remember { mutableStateOf(initial.designation) }
    var notes by remember { mutableStateOf(initial.notes) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "teacher") { photo = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "শিক্ষকের প্রোফাইল সম্পাদনা" else "Edit Teacher Profile") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        Column(
            modifier = Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PersonAvatar(name.ifBlank { "T" }, photo, size = 68.dp)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (bn) "ছবি পরিবর্তন" else "Change Photo")
                }
            }
            OutlinedTextField(name, { name = it }, label = { Text(if (bn) "পূর্ণ নাম" else "Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(qual, { qual = it }, label = { Text(if (bn) "যোগ্যতা" else "Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text(if (bn) "প্রধান বিষয়" else "Primary Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(addSubj, { addSubj = it }, label = { Text(if (bn) "অতিরিক্ত বিষয়" else "Additional Subjects") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(section, { section = it }, label = { Text(if (bn) "সেকশন" else "Section") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(designation, { designation = it }, label = { Text(if (bn) "পদবী" else "Designation") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(phone, { phone = it }, label = { Text(if (bn) "ফোন (+880)" else "Phone (+880)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(batchName, { batchName = it }, label = { Text(if (bn) "ব্যাচ নাম" else "Batch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(batchTime, { batchTime = it }, label = { Text(if (bn) "ব্যাচ সময়" else "Batch Time") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(batchSchedule, { batchSchedule = it }, label = { Text(if (bn) "সময়সূচি" else "Schedule") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(email, { email = it }, label = { Text(if (bn) "ইমেইল" else "Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text(if (bn) "ঠিকানা" else "Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(experience, { experience = it }, label = { Text(if (bn) "অভিজ্ঞতা" else "Experience") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text(if (bn) "নোট" else "Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        TeacherProfile(
                            name, photo, qual, subject, addSubj, section,
                            if (phone.filter(Char::isDigit).length > 3) PhoneUtils.normalize(phone) else "",
                            batchName, batchTime, batchSchedule, email, address, experience, designation, notes
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (bn) "সংরক্ষণ করুন" else "Save Teacher Profile") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyEditorScreen(
    initial: AcademyProfile,
    bn: Boolean,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onBack: () -> Unit,
    onSave: (AcademyProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial.academyName) }
    var logo by remember { mutableStateOf(initial.logoPath) }
    var oath by remember { mutableStateOf(initial.oathOrMotto) }
    var est by remember { mutableStateOf(initial.establishedSince) }
    var loc by remember { mutableStateOf(initial.location) }
    var phone by remember { mutableStateOf(initial.phone) }
    var mentor by remember { mutableStateOf(initial.mentorName) }
    var desc by remember { mutableStateOf(initial.description) }
    var extra by remember { mutableStateOf(initial.additionalInfo) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "academy") { logo = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "একাডেমি প্রোফাইল" else "Academy Profile") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        Column(
            modifier = Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PersonAvatar(name.ifBlank { "AC" }, logo, size = 64.dp)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (bn) "লোগো পরিবর্তন" else "Upload Logo")
                }
            }
            OutlinedTextField(name, { name = it }, label = { Text(if (bn) "একাডেমির নাম" else "Academy Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(oath, { oath = it }, label = { Text(if (bn) "মূলমন্ত্র / শপথ" else "Oath / Motto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(est, { est = it }, label = { Text(if (bn) "প্রতিষ্ঠিত" else "Established Since") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(mentor, { mentor = it }, label = { Text(if (bn) "মেন্টর নাম" else "Mentor Name") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(loc, { loc = it }, label = { Text(if (bn) "অবস্থান" else "Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text(if (bn) "ফোন" else "Academy Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(desc, { desc = it }, label = { Text(if (bn) "বিবরণ" else "Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(extra, { extra = it }, label = { Text(if (bn) "অতিরিক্ত তথ্য" else "Additional Info") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onSave(AcademyProfile(name, logo, oath, est, loc, phone, mentor, desc, extra)) },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (bn) "সংরক্ষণ করুন" else "Save Academy Profile") }
            if (initial.isConfigured) {
                OutlinedButton(
                    onClick = { onSave(AcademyProfile()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (bn) "একাডেমি মুছে স্বতন্ত্র শিক্ষক মোডে যান" else "Clear & Use Independent Tutor Mode") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: TutionUiState,
    onBack: () -> Unit,
    onSavePrefs: (NotificationPreferences) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val bn = state.preferences.language.isBengali
    var prefs by remember(state.preferences.notifications) { mutableStateOf(state.preferences.notifications) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "নোটিফিকেশন ও অনুস্মারক" else "Notifications & Reminders") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = onClearAll) { Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(p),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToggleRow(if (bn) "সব অনুস্মারক সক্রিয়" else "Enable Smart Reminders", prefs.enabled) { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            prefs = prefs.copy(enabled = enabled)
                            onSavePrefs(prefs)
                        }
                        ToggleRow(if (bn) "বকেয়া ফি অনুস্মারক" else "Tuition Due Reminders", prefs.dueReminders) {
                            prefs = prefs.copy(dueReminders = it); onSavePrefs(prefs)
                        }
                        ToggleRow(if (bn) "বিলম্বিত ফি সতর্কতা" else "Overdue Fee Alerts", prefs.overdueAlerts) {
                            prefs = prefs.copy(overdueAlerts = it); onSavePrefs(prefs)
                        }
                        ToggleRow(if (bn) "আসন্ন ব্যাচ ক্লাস" else "Upcoming Batch Alerts", prefs.upcomingBatchAlerts) {
                            prefs = prefs.copy(upcomingBatchAlerts = it); onSavePrefs(prefs)
                        }
                        ToggleRow(if (bn) "পেমেন্ট প্রাপ্তি" else "Payment Received Alerts", prefs.paymentReceivedAlerts) {
                            prefs = prefs.copy(paymentReceivedAlerts = it); onSavePrefs(prefs)
                        }
                        ToggleRow(if (bn) "মাসিক সারসংক্ষেপ" else "Monthly Summary Alert", prefs.monthlySummaryAlerts) {
                            prefs = prefs.copy(monthlySummaryAlerts = it); onSavePrefs(prefs)
                        }
                        if (state.unreadCount > 0) {
                            OutlinedButton(onClick = onMarkAllRead, modifier = Modifier.fillMaxWidth()) {
                                Text(if (bn) "সব পঠিত হিসেবে চিহ্নিত করুন" else "Mark All Read")
                            }
                        }
                    }
                }
            }
            if (state.notifications.isEmpty()) {
                item {
                    Text(
                        if (bn) "এখনও কোনো নোটিফিকেশন লগ নেই।" else "No notifications yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TutionTheme.colors.subtleText,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else {
                items(state.notifications, key = { it.id }) { log ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(log.title, style = MaterialTheme.typography.titleSmall)
                            Text(log.body, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
