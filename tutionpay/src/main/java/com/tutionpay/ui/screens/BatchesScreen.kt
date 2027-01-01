package com.tutionpay.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.domain.BatchCollectionSummary
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.components.AnimatedLinearBar
import com.tutionpay.ui.components.EmptyStatePanel
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.MonthSelectorBar
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.StatusBadge
import com.tutionpay.ui.components.TutionDialogShell
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.components.TutionTimePickerField
import com.tutionpay.ui.theme.TutionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchesScreen(
    batches: List<BatchEntity>,
    slots: List<ScheduleSlotEntity>,
    snapshots: List<StudentMonthlySnapshot>,
    yearMonthKey: Int,
    currencySymbol: String,
    bn: Boolean,
    onBack: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenBatch: (Long) -> Unit,
    onSaveBatch: (BatchEntity, Set<Int>) -> Unit,
    onDeleteBatch: (Long) -> Unit
) {
    val c = TutionTheme.colors
    var viewTab by remember { mutableIntStateOf(0) }
    var editingBatch by remember { mutableStateOf<BatchEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val todayIsoDay = LedgerDate.today().isoDayOfWeek
    val batchMap = remember(batches) { batches.associateBy { it.id } }
    val summaries = remember(batches, snapshots) {
        TuitionFinanceCalculator.computeBatchCollections(batches, snapshots)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "ব্যাচ ও সময়সূচি" else "Batches & Schedules", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBatch = null; showForm = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = c.heroStart,
                contentColor = c.gold,
                modifier = Modifier.testTag("fab_add_batch")
            ) {
                Icon(TutionIcons.Plus, contentDescription = "Add Batch")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            MonthSelectorBar(
                yearMonthKey = yearMonthKey,
                bengali = bn,
                onPrevious = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            PrimaryTabRow(selectedTabIndex = viewTab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = viewTab == 0, onClick = { viewTab = 0 }, text = { Text(if (bn) "ব্যাচ" else "Batches", style = MaterialTheme.typography.labelLarge) })
                Tab(selected = viewTab == 1, onClick = { viewTab = 1 }, text = { Text(if (bn) "আজ" else "Daily", style = MaterialTheme.typography.labelLarge) })
                Tab(selected = viewTab == 2, onClick = { viewTab = 2 }, text = { Text(if (bn) "সাপ্তাহিক" else "Weekly", style = MaterialTheme.typography.labelLarge) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (viewTab) {
                    0 -> {
                        if (summaries.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    TutionIcons.GraduationCap,
                                    if (bn) "কোনো ব্যাচ তৈরি হয়নি" else "No batches yet",
                                    if (bn) "ব্যাচ তৈরি করে শিক্ষার্থী ও মাসিক আদায় এক সাথে দেখুন।" else "Create class batches to see every student, payment status, and batch collection.",
                                    if (bn) "ব্যাচ যোগ করুন" else "Add Batch"
                                ) { editingBatch = null; showForm = true }
                            }
                        } else {
                            items(summaries, key = { it.batch.id }) { summary ->
                                BatchSummaryCard(
                                    summary = summary,
                                    currencySymbol = currencySymbol,
                                    bn = bn,
                                    onOpen = { onOpenBatch(summary.batch.id) },
                                    onEdit = { editingBatch = summary.batch; showForm = true },
                                    onDelete = { onDeleteBatch(summary.batch.id) }
                                )
                            }
                        }
                    }

                    1 -> {
                        val todaySlots = slots
                            .filter { it.isoDayOfWeek == todayIsoDay }
                            .sortedBy { BatchTimeValue.sortKey(it.startTime) }
                        if (todaySlots.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    TutionIcons.Clock,
                                    if (bn) "আজ কোনো ক্লাস নির্ধারিত নেই" else "No classes scheduled today",
                                    LedgerDate.today().localizedFullLabel(bn)
                                )
                            }
                        } else {
                            items(todaySlots, key = { it.id }) { slot ->
                                val b = batchMap[slot.batchId]
                                SoftCard(modifier = Modifier.fillMaxWidth(), onClick = { b?.let { onOpenBatch(it.id) } }) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                            PremiumIconBadge(icon = TutionIcons.Clock, tint = c.upcoming, containerStart = c.upcomingSoft)
                                            Column {
                                                Text(b?.name ?: "Batch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(b?.subject.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                                            }
                                        }
                                        Text(
                                            BatchTimeValue.formatRange(slot.startTime, slot.endTime, bn),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        items((1..7).toList()) { day ->
                            val daySlots = slots
                                .filter { it.isoDayOfWeek == day }
                                .sortedBy { BatchTimeValue.sortKey(it.startTime) }
                            val isToday = day == todayIsoDay
                            SoftCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (isToday) MaterialTheme.colorScheme.primary else c.cardBorder
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        LedgerDate.dayOfWeekShort(day, bn) + if (isToday) (if (bn) " (আজ)" else " (Today)") else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isToday) (if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (daySlots.isEmpty()) {
                                        Text(if (bn) "কোনো ক্লাস নেই" else "No sessions", style = MaterialTheme.typography.labelSmall, color = c.mutedText)
                                    } else {
                                        daySlots.forEach { slot ->
                                            val b = batchMap[slot.batchId]
                                            Text(
                                                "• ${b?.name ?: "Batch"} — ${BatchTimeValue.formatRange(slot.startTime, slot.endTime, bn)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showForm) {
        val existingDays = remember(editingBatch, slots) {
            editingBatch?.let { b -> slots.filter { it.batchId == b.id }.map { it.isoDayOfWeek }.toSet() } ?: setOf(1, 3, 5)
        }
        var name by remember(editingBatch) { mutableStateOf(editingBatch?.name.orEmpty()) }
        var classLevel by remember(editingBatch) { mutableStateOf(editingBatch?.classLevel.orEmpty()) }
        var subject by remember(editingBatch) { mutableStateOf(editingBatch?.subject.orEmpty()) }
        var startTime by remember(editingBatch) {
            mutableStateOf(editingBatch?.startTime?.let { BatchTimeValue.normalize(it) } ?: "5:00 PM")
        }
        var endTime by remember(editingBatch) {
            mutableStateOf(editingBatch?.endTime?.let { BatchTimeValue.normalize(it) } ?: "7:00 PM")
        }
        var location by remember(editingBatch) { mutableStateOf(editingBatch?.location.orEmpty()) }
        var selectedDays by remember(editingBatch) { mutableStateOf(existingDays) }
        var nameError by remember(editingBatch) { mutableStateOf<String?>(null) }
        var timeError by remember(editingBatch) { mutableStateOf<String?>(null) }

        TutionDialogShell(onDismissRequest = { showForm = false }) {
            Text(
                if (editingBatch == null) (if (bn) "নতুন ব্যাচ" else "New Batch") else (if (bn) "ব্যাচ সম্পাদনা" else "Edit Batch"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
            TutionTextField(
                value = name,
                onValueChange = { name = it; nameError = null },
                label = if (bn) "ব্যাচের নাম *" else "Batch Name *",
                leadingIcon = TutionIcons.GraduationCap,
                errorText = nameError,
                modifier = Modifier.fillMaxWidth().testTag("batch_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TutionTextField(classLevel, { classLevel = it }, label = if (bn) "শ্রেণি" else "Class", modifier = Modifier.weight(1f))
                TutionTextField(subject, { subject = it }, label = if (bn) "বিষয়" else "Subject", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TutionTimePickerField(
                    label = if (bn) "শুরু (AM/PM)" else "Start Time",
                    value = startTime,
                    bn = bn,
                    onTimePicked = {
                        startTime = it.formatCanonicalEn()
                        timeError = null
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "batch_start_time_picker"
                )
                TutionTimePickerField(
                    label = if (bn) "শেষ (AM/PM)" else "End Time",
                    value = endTime,
                    bn = bn,
                    onTimePicked = {
                        endTime = it.formatCanonicalEn()
                        timeError = null
                    },
                    errorText = timeError,
                    modifier = Modifier.weight(1f),
                    testTag = "batch_end_time_picker"
                )
            }
            TutionTextField(
                location,
                { location = it },
                label = if (bn) "স্থান / রুম (ঐচ্ছিক)" else "Location / Room (Optional)",
                leadingIcon = TutionIcons.MapPin,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (bn) "সপ্তাহের দিনসমূহ" else "Class Days",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = c.mutedText
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..7).forEach { day ->
                    TutionFilterChip(
                        label = LedgerDate.dayOfWeekShort(day, bn),
                        selected = day in selectedDays,
                        onClick = { selectedDays = if (day in selectedDays) selectedDays - day else selectedDays + day }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showForm = false }) { Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "সংরক্ষণ" else "Save Batch",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    testTag = "batch_save_button",
                    onClick = {
                        if (name.trim().isEmpty()) {
                            nameError = if (bn) "ব্যাচের নাম আবশ্যক।" else "Batch name is required."
                            return@GradientPrimaryButton
                        }
                        val sVal = BatchTimeValue.parse(startTime)
                        val eVal = BatchTimeValue.parse(endTime)
                        if (sVal != null && eVal != null && eVal.totalMinutes <= sVal.totalMinutes) {
                            timeError = if (bn) "শেষের সময় শুরুর পরে দিন" else "Must be after start"
                            return@GradientPrimaryButton
                        }
                        val schedLabel = selectedDays.sorted().joinToString(", ") { LedgerDate.dayOfWeekShort(it, bn) }
                        onSaveBatch(
                            BatchEntity(
                                id = editingBatch?.id ?: 0L,
                                name = name.trim(),
                                classLevel = classLevel.trim(),
                                subject = subject.trim(),
                                scheduleText = schedLabel,
                                startTime = BatchTimeValue.normalize(startTime),
                                endTime = BatchTimeValue.normalize(endTime),
                                location = location.trim()
                            ),
                            selectedDays
                        )
                        showForm = false
                    }
                )
            }
        }
    }
}

@Composable
fun BatchSummaryCard(
    summary: BatchCollectionSummary,
    currencySymbol: String,
    bn: Boolean,
    onOpen: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val c = TutionTheme.colors
    val batch = summary.batch
    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumIconBadge(
                        icon = TutionIcons.GraduationCap,
                        tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                        containerStart = c.emeraldContainer,
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(batch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOf(
                                batch.classLevel,
                                batch.subject,
                                if (bn) "${LedgerDate.toBengaliDigits(summary.studentCount.toString())} জন" else "${summary.studentCount} students"
                            ).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val timeRange = BatchTimeValue.formatRange(batch.startTime, batch.endTime, bn)
                        if (timeRange.isNotBlank()) {
                            Text(
                                text = timeRange + (if (batch.scheduleText.isNotBlank()) " • ${batch.scheduleText}" else ""),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onEdit != null) IconButton(onClick = onEdit) { Icon(TutionIcons.Edit, contentDescription = "Edit", modifier = Modifier.size(19.dp)) }
                    if (onDelete != null) IconButton(onClick = onDelete) { Icon(TutionIcons.Trash, contentDescription = "Delete", tint = c.due, modifier = Modifier.size(19.dp)) }
                    Icon(TutionIcons.ChevronRight, contentDescription = "Open batch", tint = c.mutedText, modifier = Modifier.size(18.dp))
                }
            }
            AnimatedLinearBar(
                progress = summary.collectionPercent / 100f,
                height = 7.dp,
                brush = Brush.horizontalGradient(listOf(c.paid, if (c.isDark) c.emeraldAccent else Color(0xFF1A9D58)))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${if (bn) "আদায়" else "Collected"}: ${formatCurrency(summary.collectedTotal, currencySymbol, bn)} / ${formatCurrency(summary.expectedTotal, currencySymbol, bn)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (summary.outstandingTotal > 0) "${if (bn) "বকেয়া" else "Due"}: ${formatCurrency(summary.outstandingTotal, currencySymbol, bn)}"
                    else (if (bn) "সম্পূর্ণ" else "All Paid"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (summary.outstandingTotal > 0) c.due else c.paid,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchDetailScreen(
    batch: BatchEntity,
    snapshots: List<StudentMonthlySnapshot>,
    yearMonthKey: Int,
    currencySymbol: String,
    bn: Boolean,
    onBack: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenStudent: (Long) -> Unit,
    onOpenAttendance: () -> Unit,
    onRecordPayment: (studentId: Long, yearMonthKey: Int, amount: Long, dateIso: String, method: PaymentMethod, isAdvance: Boolean, note: String) -> Unit
) {
    val c = TutionTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var payTarget by remember { mutableStateOf<StudentMonthlySnapshot?>(null) }

    val summary = remember(batch, snapshots) {
        TuitionFinanceCalculator.computeBatchCollections(listOf(batch), snapshots).first()
    }
    val batchStudents = remember(batch.id, snapshots, searchQuery, statusFilter) {
        snapshots.filter { snap ->
            snap.student.batchId == batch.id && snap.student.lifecycleStatus != "archived"
        }.filter { snap ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                snap.student.fullName.lowercase().contains(q) ||
                snap.student.studentCode.lowercase().contains(q) ||
                snap.student.phone.lowercase().contains(q)
            val matchesStatus = when (statusFilter) {
                "paid" -> snap.status == PaymentStatus.PAID || snap.status == PaymentStatus.ADVANCE_PAID
                "partial" -> snap.status == PaymentStatus.PARTIAL
                "due" -> snap.status == PaymentStatus.UNPAID || snap.status == PaymentStatus.OVERDUE
                else -> true
            }
            matchesQuery && matchesStatus
        }.sortedByDescending { it.balanceDue }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(batch.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                actions = {
                    IconButton(onClick = onOpenAttendance) {
                        Icon(TutionIcons.Checklist, contentDescription = "Batch Attendance")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthSelectorBar(
                    yearMonthKey = yearMonthKey,
                    bengali = bn,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
            }

            // Emerald & Gold Batch Collection Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, c.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.heroBrush)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(if (bn) "প্রত্যাশিত" else "Expected", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(formatCurrency(summary.expectedTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (bn) "আদায়" else "Collected", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(formatCurrency(summary.collectedTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = c.gold, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (bn) "বকেয়া" else "Outstanding", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(formatCurrency(summary.outstandingTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = Color(0xFFFFB4B4), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        AnimatedLinearBar(
                            progress = summary.collectionPercent / 100f,
                            height = 8.dp,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            brush = c.goldBrush
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${if (bn) "পরিশোধিত" else "Paid"}: ${summary.paidCount}  •  ${if (bn) "আংশিক" else "Partial"}: ${summary.partialCount}  •  ${if (bn) "বকেয়া" else "Due"}: ${summary.unpaidCount + summary.overdueCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text("${summary.collectionPercent}%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.ExtraBold, color = c.gold)
                        }
                    }
                }
            }

            item {
                TutionTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = if (bn) "এই ব্যাচে শিক্ষার্থী খুঁজুন..." else "Search student in this batch...",
                    leadingIcon = TutionIcons.Search,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TutionFilterChip("${if (bn) "সব" else "All"} (${summary.studentCount})", statusFilter == "all", { statusFilter = "all" })
                    TutionFilterChip("${if (bn) "বকেয়া" else "Due"} (${summary.unpaidCount + summary.overdueCount})", statusFilter == "due", { statusFilter = "due" }, accent = c.due)
                    TutionFilterChip("${if (bn) "আংশিক" else "Partial"} (${summary.partialCount})", statusFilter == "partial", { statusFilter = "partial" }, accent = c.partial)
                    TutionFilterChip("${if (bn) "পরিশোধিত" else "Paid"} (${summary.paidCount})", statusFilter == "paid", { statusFilter = "paid" }, accent = c.paid)
                }
            }

            if (batchStudents.isEmpty()) {
                item {
                    EmptyStatePanel(
                        TutionIcons.Wallet,
                        if (bn) "এই ব্যাচে কোনো শিক্ষার্থী নেই" else "No matching students in this batch",
                        if (bn) "শিক্ষার্থী ফর্ম থেকে এই ব্যাচটি নির্বাচন করুন।" else "Assign students to this batch from the Add/Edit Student form."
                    )
                }
            } else {
                items(batchStudents, key = { it.student.id }) { snap ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenStudent(snap.student.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PersonAvatar(snap.student.fullName, snap.student.photoPath, size = 48.dp, seed = snap.student.studentCode)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(snap.student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${if (bn) "ফি" else "Fee"}: ${formatCurrency(snap.expectedFee, currencySymbol, bn)} • ${if (bn) "বকেয়া" else "Due"}: ${formatCurrency(snap.balanceDue, currencySymbol, bn)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.mutedText
                                )
                                StatusBadge(snap.status, bn)
                            }
                            GradientPrimaryButton(
                                text = if (bn) "পেমেন্ট" else "Pay",
                                height = 42.dp,
                                cornerRadius = 13.dp,
                                onClick = { payTarget = snap }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }

    payTarget?.let { target ->
        var amtText by remember(target) {
            mutableStateOf((target.balanceDue.takeIf { it > 0L } ?: target.expectedFee).takeIf { it > 0L }?.toString().orEmpty())
        }
        var method by remember(target) { mutableStateOf(PaymentMethod.fromKey(target.student.preferredMethod)) }
        var note by remember { mutableStateOf("") }

        TutionDialogShell(onDismissRequest = { payTarget = null }) {
            Text(
                "${if (bn) "পেমেন্ট নিন" else "Record Payment"} • ${target.student.fullName}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
                LedgerDate.monthYearFromKey(yearMonthKey, bn),
                style = MaterialTheme.typography.labelMedium,
                color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
            )
            TutionTextField(
                value = amtText,
                onValueChange = { amtText = it.filter(Char::isDigit) },
                label = "${if (bn) "পরিমাণ" else "Amount"} ($currencySymbol)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentMethod.entries.forEach { pm ->
                    TutionFilterChip(pm.label(bn), method == pm, { method = pm })
                }
            }
            TutionTextField(note, { note = it }, label = if (bn) "নোট (ঐচ্ছিক)" else "Note (optional)", modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { payTarget = null }) { Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "নিশ্চিত করুন" else "Save Payment",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        val amt = amtText.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onRecordPayment(target.student.id, yearMonthKey, amt, LedgerDate.today().numericLabel(), method, false, note)
                            payTarget = null
                        }
                    }
                )
            }
        }
    }
}
