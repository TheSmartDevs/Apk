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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CurrencyOptions
import com.example.domain.ThemeMode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PremiumIconBadge
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: TutorLedgerUiState,
    onSetTheme: (ThemeMode) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetDefaultDays: (Int) -> Unit,
    onSetReminders: (Boolean) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val profile = prefs.userProfile
    var showClearConfirm by remember { mutableStateOf(false) }
    var showReloadConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Preferences, backup & developer credits",
                    style = MaterialTheme.typography.labelMedium,
                    color = LedgerTheme.colors.mutedText
                )
                Text(
                    text = "Settings",
                    fontFamily = DisplaySerifFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 33.sp,
                    letterSpacing = (-0.7).sp,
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
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserProfileAvatar(
                        profile = profile,
                        size = 58.dp,
                        borderColor = LedgerTheme.colors.goldAccent,
                        borderWidth = 2.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = profile.fullName.ifBlank { "Complete Your Profile" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val meta = listOfNotNull(
                            profile.academicClass.takeIf { it.isNotBlank() },
                            profile.birthDateFormatted.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Text(
                            text = meta.ifBlank { "Tap to edit name, photo, class & DOB" },
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LedgerTheme.colors.coralContainer
                    ) {
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelLarge,
                            color = LedgerTheme.colors.coralText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Theme Switcher
        item {
            SettingsCard("Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionTile(
                        label = "System",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = prefs.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSetTheme(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f).testTag("theme_system")
                    )
                    ThemeOptionTile(
                        label = "Light",
                        icon = Icons.Rounded.LightMode,
                        selected = prefs.themeMode == ThemeMode.LIGHT,
                        onClick = { onSetTheme(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f).testTag("theme_light")
                    )
                    ThemeOptionTile(
                        label = "Dark",
                        icon = Icons.Rounded.DarkMode,
                        selected = prefs.themeMode == ThemeMode.DARK,
                        onClick = { onSetTheme(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f).testTag("theme_dark")
                    )
                }
            }
        }

        // Financial Defaults
        item {
            SettingsCard("Salary Preferences") {
                Text("Currency Symbol", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CurrencyOptions.forEach { sym ->
                        FilterChip(
                            selected = prefs.currencySymbol == sym,
                            onClick = { onSetCurrency(sym) },
                            label = { Text(sym.trim()) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Default Teaching Days per Cycle", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 12, 16, 20, 24, 30).forEach { days ->
                        FilterChip(
                            selected = prefs.defaultRequiredDays == days,
                            onClick = { onSetDefaultDays(days) },
                            label = { Text("$days days") }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        PremiumIconBadge(
                            icon = Icons.Rounded.NotificationsActive,
                            tint = LedgerTheme.colors.coralText,
                            containerStart = LedgerTheme.colors.coralContainer,
                            size = 40.dp,
                            cornerRadius = 13.dp,
                            iconSize = 20.dp
                        )
                        Column {
                            Text("Due & Cycle Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Show approaching completion badges", style = MaterialTheme.typography.bodySmall, color = LedgerTheme.colors.mutedText)
                        }
                    }
                    Switch(
                        checked = prefs.remindersEnabled,
                        onCheckedChange = onSetReminders
                    )
                }
            }
        }

        // Data Backup, Restore & Export
        item {
            SettingsCard("Backup, Restore & Export") {
                SettingsRowItem(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Export Full Backup (.json)",
                    subtitle = "${uiState.teachers.size} tutors · ${uiState.attendanceRecords.size} records · ${uiState.payments.size} payments",
                    onClick = onExportJsonBackup
                )
                SettingsRowItem(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Restore from Backup (.json)",
                    subtitle = "Safely validate and import saved data",
                    onClick = onImportJsonBackup
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Description,
                    title = "Export Attendance Log (.csv)",
                    subtitle = "Spreadsheet-compatible history",
                    onClick = onExportCsv
                )
            }
        }

        // Storage Management
        item {
            SettingsCard("Data Management") {
                SettingsRowItem(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Load 4 Sample Tutors",
                    subtitle = "Demonstrates cross-month 10/12 & 30-day cycles",
                    onClick = { showReloadConfirm = true }
                )
                SettingsRowItem(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Clear All Data",
                    subtitle = "Permanently remove all tutors, attendance & payments",
                    isDestructive = true,
                    onClick = { showClearConfirm = true }
                )
            }
        }

        // About / Credits Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = LedgerTheme.colors.successContainer,
                border = BorderStroke(1.dp, LedgerTheme.colors.success.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout)
                    .testTag("open_about_credits")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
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
                            text = "About & Developer Credits",
                            style = MaterialTheme.typography.titleMedium,
                            color = LedgerTheme.colors.onSuccessContainer
                        )
                        Text(
                            text = "Abir Arafat Chawdhury 🇧🇩",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.onSuccessContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = LedgerTheme.colors.onSuccessContainer
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = "Clear All App Data?",
            message = "This permanently deletes every tutor, attendance record, payment, and snapshot from this device. Export a JSON backup first if you want to keep a copy.",
            confirmLabel = "Clear Everything",
            onConfirm = onClearAllData,
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showReloadConfirm) {
        ConfirmActionDialog(
            title = "Load 4 Sample Tutors?",
            message = "This replaces current records with 4 realistic sample tutors demonstrating cross-month accumulation, an incomplete 10/12 cycle, a fixed 30-day cycle, and partial/advance payments.",
            confirmLabel = "Load Sample Data",
            isDestructive = false,
            onConfirm = onLoadSampleData,
            onDismiss = { showReloadConfirm = false }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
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
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else LedgerTheme.colors.hairline)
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
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumIconBadge(
            icon = icon,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else LedgerTheme.colors.coralText,
            containerStart = if (isDestructive) MaterialTheme.colorScheme.errorContainer else LedgerTheme.colors.coralContainer,
            size = 42.dp,
            cornerRadius = 14.dp,
            iconSize = 20.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = LedgerTheme.colors.mutedText
        )
    }
}
