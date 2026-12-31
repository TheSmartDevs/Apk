package com.example.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.Teacher
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationHistoryEntry
import com.example.ui.components.AppIcons
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PremiumIconBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDigits
import com.example.ui.theme.LedgerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationHistoryScreen(
    history: List<NotificationHistoryEntry>,
    teachers: List<Teacher>,
    onBack: () -> Unit,
    onOpenEntry: (NotificationHistoryEntry) -> Unit,
    onToggleRead: (NotificationHistoryEntry) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BANGLA

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NotificationCategory?>(null) }
    var selectedTeacherId by remember { mutableStateOf<Long?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(history, query, selectedCategory, selectedTeacherId) {
        history.filter { item ->
            val matchCat = selectedCategory == null || item.category == selectedCategory
            val matchTeacher = selectedTeacherId == null || item.teacherId == selectedTeacherId
            val q = query.trim().lowercase(Locale.US)
            val matchQuery = q.isBlank() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.body.lowercase(Locale.US).contains(q) ||
                item.teacherName.lowercase(Locale.US).contains(q)
            matchCat && matchTeacher && matchQuery
        }
    }

    val unreadCount = remember(history) { history.count { !it.isRead } }
    val timeFormatter = remember { SimpleDateFormat("dd MMM · hh:mm a", Locale.US) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("notification_history_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text(
                            text = if (isBn) "নোটিফিকেশন ইতিহাস" else "Notification History",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (unreadCount > 0) {
                            Text(
                                text = if (isBn) "${unreadCount.toString().localizedDigits(strings.language)}টি অপঠিত" else "$unreadCount unread",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedgerTheme.colors.coralText
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (unreadCount > 0) {
                        IconButton(onClick = onMarkAllRead, modifier = Modifier.testTag("history_mark_all_read")) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read")
                        }
                    }
                    if (history.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirm = true }, modifier = Modifier.testTag("history_clear_all")) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                placeholder = { Text(if (isBn) "শিরোনাম, বার্তা বা শিক্ষক খুঁজুন…" else "Search title, message, or tutor…") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("history_search_input")
            )

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(if (isBn) "সব" else "All") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                NotificationCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Optional Tutor Filter Chips
            if (teachers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTeacherId == null,
                        onClick = { selectedTeacherId = null },
                        label = { Text(if (isBn) "সব শিক্ষক" else "All Tutors") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    teachers.forEach { t ->
                        FilterChip(
                            selected = selectedTeacherId == t.id,
                            onClick = { selectedTeacherId = if (selectedTeacherId == t.id) null else t.id },
                            label = { Text(t.displayTitle) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PremiumIconBadge(
                        icon = AppIcons.Bell,
                        tint = LedgerTheme.colors.mutedText,
                        containerStart = MaterialTheme.colorScheme.surfaceContainerLow,
                        size = 64.dp,
                        cornerRadius = 20.dp,
                        iconSize = 28.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isBn) "কোনো নোটিফিকেশন পাওয়া যায়নি" else "No notifications found",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isBn) {
                            "ভবিষ্যতে পাঠানো স্মার্ট রিমাইন্ডার ও পেমেন্ট বার্তা এখানে সংরক্ষিত থাকবে।"
                        } else {
                            "Smart reminders, missing class alerts, and payment confirmations will appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (item.isRead) MaterialTheme.colorScheme.surface else LedgerTheme.colors.coralContainer.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                if (item.isRead) LedgerTheme.colors.cardBorder else LedgerTheme.colors.coral.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEntry(item) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!item.isRead) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(LedgerTheme.colors.coral)
                                        )
                                    }
                                    Text(
                                        text = if (isBn) item.category.labelBn else item.category.labelEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LedgerTheme.colors.coralText
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "#${item.reminderNumber.toString().localizedDigits(strings.language)} · ${timeFormatter.format(Date(item.timestampMillis))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LedgerTheme.colors.mutedText
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.teacherName.ifBlank { if (isBn) "সাধারণ" else "General" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LedgerTheme.colors.success
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(onClick = { onToggleRead(item) }) {
                                            Icon(
                                                imageVector = if (item.isRead) Icons.Rounded.MarkEmailUnread else Icons.Rounded.MarkEmailRead,
                                                contentDescription = if (item.isRead) "Mark unread" else "Mark read",
                                                modifier = Modifier.size(19.dp),
                                                tint = LedgerTheme.colors.mutedText
                                            )
                                        }
                                        IconButton(onClick = { onDeleteItem(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete notification",
                                                modifier = Modifier.size(19.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = if (isBn) "সব ইতিহাস মুছে ফেলবেন?" else "Clear notification history?",
            message = if (isBn) {
                "শুধু নোটিফিকেশন ইতিহাস মুছবে। শিক্ষক, উপস্থিতি বা পেমেন্ট তথ্য সম্পূর্ণ নিরাপদ থাকবে।"
            } else {
                "This only deletes notification history. Tutors, attendance, and payment records stay completely untouched."
            },
            confirmLabel = if (isBn) "মুছে ফেলুন" else "Clear",
            onConfirm = onClearAll,
            onDismiss = { showClearConfirm = false }
        )
    }
}
