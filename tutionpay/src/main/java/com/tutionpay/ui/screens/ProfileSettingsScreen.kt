package com.tutionpay.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.ThemeMode
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.RichTintedCard
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionDialogShell
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.components.TutionTimePickerField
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
    onRestoreJson: (String) -> Unit,
    onOpenAbout: () -> Unit = {}
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val prefs = state.preferences
    val teacher = prefs.teacherProfile
    val academy = prefs.academyProfile
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                s.navProfile,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp)
            )
        }

        // Signature Emerald Teacher Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, c.gold.copy(alpha = 0.48f)),
                onClick = onEditTeacher
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.heroBrush)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PersonAvatar(teacher.fullName.ifBlank { "T" }, teacher.photoPath, size = 64.dp, borderColor = c.gold)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            teacher.fullName.ifBlank { if (bn) "শিক্ষক প্রোফাইল" else "Teacher Profile" },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            listOf(teacher.qualification, teacher.primarySubject).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { if (bn) "সম্পাদনা করতে ট্যাপ করুন" else "Tap to edit profile" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        if (teacher.phone.isNotBlank()) {
                            Text(PhoneUtils.formatDisplay(teacher.phone), style = MaterialTheme.typography.labelSmall, color = c.gold)
                        }
                    }
                    Icon(TutionIcons.Edit, contentDescription = "Edit", tint = c.gold, modifier = Modifier.size(20.dp))
                }
            }
        }

        item {
            SettingsRow(
                icon = TutionIcons.Building,
                tint = c.teal,
                softBg = c.tealSoft,
                title = s.academyProfile,
                subtitle = if (academy.isConfigured) academy.academyName else s.independentTutor,
                onClick = onEditAcademy
            )
        }
        item {
            SettingsRow(
                icon = TutionIcons.GraduationCap,
                tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                softBg = c.emeraldContainer,
                title = s.batchesAndSchedule,
                subtitle = if (bn) "${state.batches.size}টি ব্যাচ" else "${state.batches.size} batches",
                onClick = onOpenBatches
            )
        }
        item {
            SettingsRow(
                icon = TutionIcons.Layers,
                tint = c.goldText,
                softBg = c.goldContainer,
                title = s.manageCategories,
                subtitle = if (bn) "${state.categories.size}টি ক্যাটাগরি" else "${state.categories.size} categories",
                onClick = onOpenCategories
            )
        }
        item {
            val n = prefs.notifications
            val timeLabel = BatchTimeValue(n.reminderHour.coerceIn(0, 23), n.reminderMinute.coerceIn(0, 59)).format(bn)
            SettingsRow(
                icon = TutionIcons.Bell,
                tint = c.upcoming,
                softBg = c.upcomingSoft,
                title = s.notifications,
                subtitle = if (n.enabled) {
                    if (bn) "${n.activeCategoryCount}টি চালু • $timeLabel" else "${n.activeCategoryCount} active • $timeLabel"
                } else {
                    if (bn) "বন্ধ" else "Paused"
                },
                onClick = onOpenNotifications
            )
        }

        // App Language, Theme, Currency, Methods
        item {
            RichTintedCard(
                accent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                tintAlpha = if (c.isDark) 0.12f else 0.06f
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumIconBadge(TutionIcons.Globe, c.upcoming, c.upcomingSoft, size = 36.dp, cornerRadius = 11.dp, iconSize = 18.dp)
                        Text(if (bn) "অ্যাপ ভাষা" else "App Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutionFilterChip("English", prefs.language == AppLanguage.ENGLISH, { onLanguageChange(AppLanguage.ENGLISH) })
                        TutionFilterChip("বাংলা", prefs.language == AppLanguage.BENGALI, { onLanguageChange(AppLanguage.BENGALI) })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumIconBadge(if (c.isDark) TutionIcons.Moon else TutionIcons.Sun, c.goldText, c.goldContainer, size = 36.dp, cornerRadius = 11.dp, iconSize = 18.dp)
                        Text(if (bn) "থিম" else "Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutionFilterChip(if (bn) "সিস্টেম" else "System", prefs.themeMode == ThemeMode.SYSTEM, { onThemeChange(ThemeMode.SYSTEM) })
                        TutionFilterChip(if (bn) "লাইট" else "Light", prefs.themeMode == ThemeMode.LIGHT, { onThemeChange(ThemeMode.LIGHT) })
                        TutionFilterChip(if (bn) "ডার্ক" else "Dark", prefs.themeMode == ThemeMode.DARK, { onThemeChange(ThemeMode.DARK) })
                    }

                    Text(if (bn) "মুদ্রা প্রতীক" else "Currency Symbol", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("৳", "$", "₹", "€", "£").forEach { sym ->
                            TutionFilterChip(sym, prefs.currencySymbol == sym, { onCurrencyChange(sym) })
                        }
                    }

                    Text(if (bn) "সক্রিয় পেমেন্ট মাধ্যম" else "Payment Methods", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { pm ->
                            val enabled = pm.key in prefs.enabledPaymentMethods
                            TutionFilterChip(
                                label = pm.label(bn),
                                selected = enabled,
                                onClick = {
                                    val next = if (enabled) prefs.enabledPaymentMethods - pm.key else prefs.enabledPaymentMethods + pm.key
                                    if (next.isNotEmpty()) onMethodsChange(next)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore, CSV, About
        item { SettingsRow(TutionIcons.Upload, c.paid, c.paidSoft, if (bn) "JSON ব্যাকআপ শেয়ার" else "Export JSON Backup", if (bn) "সব ডেটা নিরাপদে সংরক্ষণ করুন" else "Share full database snapshot", onExportJson) }
        item { SettingsRow(TutionIcons.Table, c.violet, c.violetSoft, if (bn) "CSV রপ্তানি" else "Export Students CSV", if (bn) "স্প্রেডশিটে খুলতে পারবেন" else "Spreadsheet-ready student list", onExportCsv) }
        item { SettingsRow(TutionIcons.Download, c.partial, c.partialSoft, if (bn) "ব্যাকআপ পুনরুদ্ধার" else "Restore from JSON Backup", if (bn) "JSON ডেটা পেস্ট করুন" else "Import previously exported JSON") { showRestoreDialog = true } }
        item {
            RichTintedCard(
                accent = if (c.isDark) c.gold else MaterialTheme.colorScheme.primary,
                cornerRadius = 24.dp,
                tintAlpha = if (c.isDark) 0.18f else 0.11f,
                onClick = onOpenAbout,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_about_credits")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PremiumIconBadge(
                        icon = TutionIcons.Info,
                        tint = if (c.isDark) c.gold else MaterialTheme.colorScheme.primary,
                        containerStart = if (c.isDark) c.gold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                        containerEnd = if (c.isDark) c.gold.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                        size = 44.dp,
                        cornerRadius = 14.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = s.aboutApp,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Abir Arafat Chawdhury 🇧🇩 • v1.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.mutedText
                        )
                    }
                    Icon(
                        TutionIcons.ChevronRight,
                        contentDescription = null,
                        tint = if (c.isDark) c.gold else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        TutionDialogShell(onDismissRequest = { showRestoreDialog = false }) {
            Text(if (bn) "ব্যাকআপ পুনরুদ্ধার" else "Restore Backup JSON", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            TutionTextField(
                value = restoreText,
                onValueChange = { restoreText = it },
                placeholder = "{\"app\":\"TutionPay\", ...}",
                singleLine = false,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showRestoreDialog = false }) { Text(s.cancel, color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "পুনরুদ্ধার" else "Restore",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        if (restoreText.isNotBlank()) onRestoreJson(restoreText)
                        showRestoreDialog = false
                    }
                )
            }
        }
    }

}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    tint: Color,
    softBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = TutionTheme.colors
    RichTintedCard(
        accent = tint,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        tintAlpha = if (c.isDark) 0.13f else 0.08f,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumIconBadge(icon = icon, tint = tint, containerStart = softBg, size = 42.dp, cornerRadius = 13.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = c.mutedText)
            }
            Icon(TutionIcons.ChevronRight, contentDescription = null, tint = c.mutedText, modifier = Modifier.size(18.dp))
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
    val initialTimeParts = remember(initial.batchTime) {
        val parts = initial.batchTime.split(Regex("""\s*[–—-]\s*""")).filter { it.isNotBlank() }
        val s = parts.getOrNull(0)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() } ?: "5:00 PM"
        val e = parts.getOrNull(1)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() } ?: "7:00 PM"
        s to e
    }
    var batchStartTime by remember { mutableStateOf(initialTimeParts.first) }
    var batchEndTime by remember { mutableStateOf(initialTimeParts.second) }
    var batchSchedule by remember { mutableStateOf(initial.batchSchedule) }
    var email by remember { mutableStateOf(initial.email) }
    var address by remember { mutableStateOf(initial.address) }
    var experience by remember { mutableStateOf(initial.experience) }
    var designation by remember { mutableStateOf(initial.designation) }
    var notes by remember { mutableStateOf(initial.notes) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "teacher") { photo = it }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "শিক্ষকের প্রোফাইল সম্পাদনা" else "Edit Teacher Profile", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        Column(
            modifier = Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PersonAvatar(name.ifBlank { "T" }, photo, size = 68.dp)
                    TutionOutlineButton(
                        text = if (bn) "ছবি পরিবর্তন" else "Change Photo",
                        leadingIcon = TutionIcons.Camera,
                        height = 46.dp,
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                }
            }
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TutionTextField(
                        name, { name = it },
                        label = if (bn) "পূর্ণ নাম" else "Full Name",
                        leadingIcon = TutionIcons.User,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(
                        qual, { qual = it },
                        label = if (bn) "যোগ্যতা" else "Qualification",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(
                        subject, { subject = it },
                        label = if (bn) "প্রধান বিষয়" else "Primary Subject",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(
                        addSubj, { addSubj = it },
                        label = if (bn) "অতিরিক্ত বিষয়" else "Additional Subjects",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutionTextField(section, { section = it }, label = if (bn) "সেকশন" else "Section", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                        TutionTextField(designation, { designation = it }, label = if (bn) "পদবী" else "Designation", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                    }
                    TutionTextField(
                        phone, { phone = it; phoneError = null },
                        label = if (bn) "ফোন (+880)" else "Phone (+880)",
                        leadingIcon = TutionIcons.Phone,
                        errorText = phoneError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(
                        batchName, { batchName = it },
                        label = if (bn) "ব্যাচ নাম" else "Batch Name",
                        leadingIcon = TutionIcons.GraduationCap,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutionTimePickerField(
                            label = if (bn) "শুরুর সময়" else "Start Time",
                            value = batchStartTime,
                            bn = bn,
                            onTimePicked = { batchStartTime = it.formatCanonicalEn(); timeError = null },
                            modifier = Modifier.weight(1f),
                            testTag = "teacher_batch_start_time"
                        )
                        TutionTimePickerField(
                            label = if (bn) "শেষের সময়" else "End Time",
                            value = batchEndTime,
                            bn = bn,
                            onTimePicked = { batchEndTime = it.formatCanonicalEn(); timeError = null },
                            errorText = timeError,
                            modifier = Modifier.weight(1f),
                            testTag = "teacher_batch_end_time"
                        )
                    }
                    TutionTextField(
                        batchSchedule, { batchSchedule = it },
                        label = if (bn) "সময়সূচি (বার)" else "Schedule Days",
                        placeholder = if (bn) "যেমন: শনি–বৃহস্পতি" else "e.g., Sat–Thu",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(
                        email, { email = it; emailError = null },
                        label = if (bn) "ইমেইল" else "Email",
                        errorText = emailError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TutionTextField(address, { address = it }, label = if (bn) "ঠিকানা" else "Address", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(experience, { experience = it }, label = if (bn) "অভিজ্ঞতা" else "Experience", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(notes, { notes = it }, label = if (bn) "নোট" else "Notes", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }
            GradientPrimaryButton(
                text = if (bn) "সংরক্ষণ করুন" else "Save Teacher Profile",
                leadingIcon = TutionIcons.CheckCircle,
                onClick = {
                    val digits = phone.filter(Char::isDigit)
                    if (digits.length > 3 && !PhoneUtils.isValid(phone)) {
                        phoneError = if (bn) "সঠিক মোবাইল নম্বর দিন।" else "Please enter a valid phone number."
                        return@GradientPrimaryButton
                    }
                    if (email.isNotBlank() && !Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(email.trim())) {
                        emailError = if (bn) "সঠিক ইমেইল ঠিকানা দিন।" else "Please enter a valid email address."
                        return@GradientPrimaryButton
                    }
                    val sVal = BatchTimeValue.parse(batchStartTime)
                    val eVal = BatchTimeValue.parse(batchEndTime)
                    if (sVal != null && eVal != null && eVal.totalMinutes <= sVal.totalMinutes) {
                        timeError = if (bn) "শেষের সময় শুরুর পরে হতে হবে।" else "End time must be after start time."
                        return@GradientPrimaryButton
                    }
                    val combinedTime = BatchTimeValue.formatRange(batchStartTime, batchEndTime, bengali = false)
                    onSave(
                        TeacherProfile(
                            name.trim(), photo, qual.trim(), subject.trim(), addSubj.trim(), section.trim(),
                            if (digits.length > 3) PhoneUtils.normalize(phone) else "",
                            batchName.trim(), combinedTime, batchSchedule.trim(), email.trim(), address.trim(), experience.trim(), designation.trim(), notes.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "একাডেমি প্রোফাইল" else "Academy Profile", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { p ->
        Column(
            modifier = Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PersonAvatar(name.ifBlank { "AC" }, logo, size = 64.dp)
                    TutionOutlineButton(
                        text = if (bn) "লোগো পরিবর্তন" else "Upload Logo",
                        leadingIcon = TutionIcons.Camera,
                        height = 46.dp,
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                }
            }
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TutionTextField(name, { name = it }, label = if (bn) "একাডেমির নাম" else "Academy Name", leadingIcon = TutionIcons.Building, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(oath, { oath = it }, label = if (bn) "মূলমন্ত্র / শপথ" else "Oath / Motto", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutionTextField(est, { est = it.filter(Char::isDigit).take(4) }, label = if (bn) "প্রতিষ্ঠিত (সাল)" else "Est. Since", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                        TutionTextField(mentor, { mentor = it }, label = if (bn) "মেন্টর নাম" else "Mentor Name", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                    }
                    TutionTextField(loc, { loc = it }, label = if (bn) "অবস্থান" else "Location", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(phone, { phone = it }, label = if (bn) "ফোন" else "Academy Phone", leadingIcon = TutionIcons.Phone, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(desc, { desc = it }, label = if (bn) "বিবরণ" else "Description", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    TutionTextField(extra, { extra = it }, label = if (bn) "অতিরিক্ত তথ্য" else "Additional Info", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }
            GradientPrimaryButton(
                text = if (bn) "সংরক্ষণ করুন" else "Save Academy Profile",
                leadingIcon = TutionIcons.CheckCircle,
                onClick = { onSave(AcademyProfile(name, logo, oath, est, loc, phone, mentor, desc, extra)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (initial.isConfigured) {
                TutionOutlineButton(
                    text = if (bn) "একাডেমি মুছে স্বতন্ত্র শিক্ষক মোডে যান" else "Clear & Use Independent Tutor Mode",
                    onClick = { onSave(AcademyProfile()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
