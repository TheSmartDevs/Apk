package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOptions
import com.example.domain.ThemeMode
import com.example.ui.components.AppIcons
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PremiumIconBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedThemeLabel
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: TutorLedgerUiState,
    onSetTheme: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetDefaultDays: (Int) -> Unit,
    onSetReminders: (Boolean) -> Unit,
    onSetUpcomingReminders: (Boolean) -> Unit,
    onSetOverdueReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Boolean,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    unreadNotificationCount: Int = 0,
    onOpenNotificationCenter: () -> Unit = {},
    onOpenNotificationHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = strings.language
    val isBn = lang == AppLanguage.BANGLA
    val prefs = uiState.preferences
    val profile = prefs.userProfile
    var showClearConfirm by remember { mutableStateOf(false) }
    var showReloadConfirm by remember { mutableStateOf(false) }
    var testNotice by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isBn) "ভাষা, থিম, নোটিফিকেশন ও ব্যাকআপ" else "Preferences, reminders & backup",
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText
                )
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Personal Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfile)
                    .testTag("settings_profile_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserProfileAvatar(
                        profile = profile,
                        size = 56.dp,
                        borderColor = LedgerTheme.colors.goldAccent,
                        borderWidth = 2.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = profile.fullName.ifBlank { strings.personalProfile },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val meta = listOfNotNull(
                            profile.academicClass.takeIf { it.isNotBlank() }?.let { localizedClassOption(it, lang) },
                            profile.birthDateFormatted.takeIf { it.isNotBlank() }?.localizedDigits(lang)
                        ).joinToString(" • ")
                        Text(
                            text = meta.ifBlank { strings.editProfile },
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                        if (profile.formattedPhone.isNotBlank()) {
                            Text(
                                text = profile.formattedPhone.localizedDigits(lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LedgerTheme.colors.success
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LedgerTheme.colors.coralContainer
                    ) {
                        Text(
                            text = strings.edit,
                            style = MaterialTheme.typography.labelLarge,
                            color = LedgerTheme.colors.coralText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // === LANGUAGE SWITCHER (English / বাংলা) ===
        item {
            SettingsCard(strings.languageSection) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.entries.forEach { option ->
                        val selected = prefs.appLanguage == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetLanguage(option) }
                                .testTag("lang_${option.code}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) LedgerTheme.colors.coral else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) LedgerTheme.colors.coral else LedgerTheme.colors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Globe,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else LedgerTheme.colors.coralText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = option.nativeLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = if (option == AppLanguage.BANGLA) NotoSansBengaliFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme Switcher
        item {
            SettingsCard(strings.appearance) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionTile(
                        label = localizedThemeLabel(ThemeMode.SYSTEM, lang),
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = prefs.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSetTheme(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f).testTag("theme_system")
                    )
                    ThemeOptionTile(
                        label = localizedThemeLabel(ThemeMode.LIGHT, lang),
                        icon = AppIcons.Sun,
                        selected = prefs.themeMode == ThemeMode.LIGHT,
                        onClick = { onSetTheme(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f).testTag("theme_light")
                    )
                    ThemeOptionTile(
                        label = localizedThemeLabel(ThemeMode.DARK, lang),
                        icon = AppIcons.Moon,
                        selected = prefs.themeMode == ThemeMode.DARK,
                        onClick = { onSetTheme(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f).testTag("theme_dark")
                    )
                }
            }
        }

        // === SMART NOTIFICATIONS ===
        item {
            SettingsCard(strings.notificationsTitle) {
                ToggleRow(
                    icon = AppIcons.Bell,
                    title = strings.enableReminders,
                    subtitle = if (isBn) "কাস্টম সময়সূচি, নীরব সময় ও স্মার্ট সতর্কতা" else "Custom schedules, quiet hours & smart alerts",
                    checked = prefs.remindersEnabled,
                    onCheckedChange = onSetReminders
                )
                SettingsRowItem(
                    icon = AppIcons.Settings,
                    title = if (isBn) "নোটিফিকেশন কন্ট্রোল সেন্টার" else "Notification Control Center",
                    subtitle = if (isBn) {
                        "সময়, বিরতি, টেমপ্লেট, ভাষা, নীরব সময়, সাউন্ড ও গ্রুপিং"
                    } else {
                        "Schedules, limits, templates, language, quiet hours, sound & grouping"
                    },
                    onClick = onOpenNotificationCenter
                )
                SettingsRowItem(
                    icon = AppIcons.Clock,
                    title = if (isBn) "নোটিফিকেশন ইতিহাস" else "Notification History",
                    subtitle = if (unreadNotificationCount > 0) {
                        if (isBn) "${unreadNotificationCount.toString().localizedDigits(lang)}টি অপঠিত বার্তা" else "$unreadNotificationCount unread notification(s)"
                    } else {
                        if (isBn) "পাঠানো রিমাইন্ডার দেখুন ও খুঁজুন" else "Search, filter, and manage past alerts"
                    },
                    onClick = onOpenNotificationHistory
                )
                if (prefs.remindersEnabled) {
                    OutlinedButton(
                        onClick = {
                            val sent = onSendTestReminder()
                            testNotice = if (sent) strings.notifTestSent else strings.notifPermissionDenied
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Bell, contentDescription = null, modifier = Modifier.size(18.dp), tint = LedgerTheme.colors.coralText)
                        Spacer(Modifier.size(8.dp))
                        Text(strings.testReminder, style = MaterialTheme.typography.labelLarge, color = LedgerTheme.colors.coralText)
                    }
                    testNotice?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.success
                        )
                    }
                }
            }
        }

        // Financial Defaults
        item {
            SettingsCard(if (isBn) "বেতন পছন্দসমূহ" else "Salary Preferences") {
                Text(strings.currencySymbol, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CurrencyOptions.forEach { sym ->
                        FilterChip(
                            selected = prefs.currencySymbol == sym,
                            onClick = { onSetCurrency(sym) },
                            label = {
                                Text(
                                    text = sym.trim(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = if (sym.trim() == "৳") NotoSansBengaliFontFamily else MaterialTheme.typography.labelLarge.fontFamily
                                    )
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(strings.defaultCycleDays, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 12, 16, 20, 24, 30).forEach { days ->
                        FilterChip(
                            selected = prefs.defaultRequiredDays == days,
                            onClick = { onSetDefaultDays(days) },
                            label = { Text("${days.toString().localizedDigits(lang)} ${strings.daysLabel}") }
                        )
                    }
                }
            }
        }

        // Data Backup, Restore & Export
        item {
            SettingsCard(strings.dataBackup) {
                SettingsRowItem(
                    icon = Icons.Rounded.CloudUpload,
                    title = strings.exportJson,
                    subtitle = if (isBn) {
                        "${uiState.teachers.size.toString().localizedDigits(lang)} শিক্ষক · ${uiState.attendanceRecords.size.toString().localizedDigits(lang)} রেকর্ড · ${uiState.payments.size.toString().localizedDigits(lang)} পেমেন্ট"
                    } else {
                        "${uiState.teachers.size} tutors · ${uiState.attendanceRecords.size} records · ${uiState.payments.size} payments"
                    },
                    onClick = onExportJsonBackup
                )
                SettingsRowItem(
                    icon = Icons.Rounded.CloudDownload,
                    title = strings.importJson,
                    subtitle = if (isBn) "সংরক্ষিত ব্যাকআপ নিরাপদে রিস্টোর করুন" else "Safely validate and import saved data",
                    onClick = onImportJsonBackup
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Description,
                    title = strings.exportCsv,
                    subtitle = if (isBn) "স্প্রেডশিট উপযোগী ইতিহাস" else "Spreadsheet-compatible history",
                    onClick = onExportCsv
                )
            }
        }

        // Storage Management
        item {
            SettingsCard(if (isBn) "ডেটা ব্যবস্থাপনা" else "Data Management") {
                SettingsRowItem(
                    icon = Icons.Rounded.RestartAlt,
                    title = strings.loadSampleData,
                    subtitle = if (isBn) "১০/১২ ও ৩০ দিনের চক্রের ৪ জন নমুনা শিক্ষক" else "Demonstrates cross-month 10/12 & 30-day cycles",
                    onClick = { showReloadConfirm = true }
                )
                SettingsRowItem(
                    icon = Icons.Rounded.DeleteForever,
                    title = strings.clearAllData,
                    subtitle = if (isBn) "সব শিক্ষক, উপস্থিতি ও পেমেন্ট মুছে ফেলুন" else "Permanently remove all tutors, attendance & payments",
                    isDestructive = true,
                    onClick = { showClearConfirm = true }
                )
            }
        }

        // About / Credits Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LedgerTheme.colors.successContainer,
                border = BorderStroke(1.dp, LedgerTheme.colors.success.copy(alpha = 0.36f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout)
                    .testTag("open_about_credits")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PremiumIconBadge(
                        icon = Icons.Rounded.Info,
                        tint = LedgerTheme.colors.success,
                        containerStart = MaterialTheme.colorScheme.surface,
                        containerEnd = MaterialTheme.colorScheme.surface,
                        size = 44.dp,
                        cornerRadius = 14.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.aboutDeveloper,
                            style = MaterialTheme.typography.titleMedium,
                            color = LedgerTheme.colors.onSuccessContainer
                        )
                        Text(
                            text = "Abir Arafat Chawdhury 🇧🇩",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.onSuccessContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = LedgerTheme.colors.onSuccessContainer
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = strings.clearDataTitle,
            message = strings.clearDataBody,
            confirmLabel = strings.delete,
            onConfirm = onClearAllData,
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showReloadConfirm) {
        ConfirmActionDialog(
            title = strings.loadSampleData,
            message = if (isBn) {
                "বর্তমান রেকর্ডগুলো প্রতিস্থাপন করে ৪ জন নমুনা শিক্ষক লোড করা হবে।"
            } else {
                "This replaces current records with 4 realistic sample tutors demonstrating cross-month accumulation and payments."
            },
            confirmLabel = strings.confirm,
            isDestructive = false,
            onConfirm = onLoadSampleData,
            onDismiss = { showReloadConfirm = false }
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            PremiumIconBadge(
                icon = icon,
                tint = LedgerTheme.colors.coralText,
                containerStart = LedgerTheme.colors.coralContainer,
                size = 40.dp,
                cornerRadius = 12.dp,
                iconSize = 19.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = LedgerTheme.colors.mutedText)
            }
        }
        Spacer(Modifier.size(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else LedgerTheme.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumIconBadge(
            icon = icon,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else LedgerTheme.colors.coralText,
            containerStart = if (isDestructive) MaterialTheme.colorScheme.errorContainer else LedgerTheme.colors.coralContainer,
            size = 40.dp,
            cornerRadius = 12.dp,
            iconSize = 19.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText
            )
        }
        Icon(
            AppIcons.ChevronRight,
            contentDescription = null,
            tint = LedgerTheme.colors.mutedText,
            modifier = Modifier.size(20.dp)
        )
    }
}
