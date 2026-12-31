package com.example.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.Teacher
import com.example.domain.notifications.MissingEntryItem
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.ui.components.AppIcons
import com.example.ui.components.PremiumIconBadge
import com.example.ui.components.TeacherAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDigits
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissingEntriesScreen(
    missingEntries: List<MissingEntryItem>,
    onBack: () -> Unit,
    onLogClass: (Teacher, LedgerDate) -> Unit,
    onOpenTeacher: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BANGLA

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("missing_entries_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = if (isBn) "বাদ পড়া ক্লাসের তালিকা" else "Missing Teaching Entries",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { pad ->
        if (missingEntries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PremiumIconBadge(
                    icon = AppIcons.CheckCircle,
                    tint = LedgerTheme.colors.success,
                    containerStart = LedgerTheme.colors.successContainer,
                    size = 68.dp,
                    cornerRadius = 22.dp,
                    iconSize = 32.dp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isBn) "সব ক্লাস হালনাগাদ আছে!" else "All caught up!",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isBn) {
                        "আজকের নির্ধারিত কোনো শিক্ষকের ক্লাস এন্ট্রি বাকি নেই।"
                    } else {
                        "No scheduled teaching entries are missing for today."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = LedgerTheme.colors.mutedText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LedgerTheme.colors.coralContainer,
                        border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(AppIcons.Clock, contentDescription = null, tint = LedgerTheme.colors.coralText)
                            Text(
                                text = if (isBn) {
                                    "আজ ${missingEntries.size.toString().localizedDigits(strings.language)}টি নির্ধারিত ক্লাসের এন্ট্রি বাকি আছে। এন্ট্রি দিলেই রিমাইন্ডার স্বয়ংক্রিয়ভাবে বন্ধ হয়ে যাবে।"
                                } else {
                                    "${missingEntries.size} scheduled class(es) waiting to be logged today. Saving an entry cancels its reminder immediately."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.coralText
                            )
                        }
                    }
                }
                items(missingEntries, key = { "${it.teacher.id}_${it.expectedDate.epochDay}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTeacher(item.teacher.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TeacherAvatar(teacher = item.teacher, size = 48.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.teacher.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = listOfNotNull(
                                        item.subject.takeIf { it.isNotBlank() },
                                        NotificationTemplateEngine.formatDateLocalized(item.expectedDate, strings.language)
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LedgerTheme.colors.mutedText
                                )
                                Text(
                                    text = if (isBn) {
                                        "রিমাইন্ডার পাঠানো হয়েছে: ${item.remindersSent}/${item.maxAllowedReminders}".localizedDigits(strings.language)
                                    } else {
                                        "Reminders sent: ${item.remindersSent}/${item.maxAllowedReminders}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isPostponedByQuietHours) LedgerTheme.colors.goldAccent else LedgerTheme.colors.coralText
                                )
                            }
                            Button(
                                onClick = { onLogClass(item.teacher, item.expectedDate) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LedgerTheme.colors.coral,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (isBn) "এন্ট্রি" else "Log")
                            }
                        }
                    }
                }
            }
        }
    }
}
