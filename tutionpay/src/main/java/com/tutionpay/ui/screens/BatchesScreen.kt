package com.tutionpay.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.domain.BatchCollectionSummary
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.components.EmptyStatePanel
import com.tutionpay.ui.components.MonthSelectorBar
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.StatusBadge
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
    var viewTab by remember { mutableIntStateOf(0) } // 0=Batches, 1=Today, 2=Weekly
    var editingBatch by remember { mutableStateOf<BatchEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val todayIsoDay = LedgerDate.today().isoDayOfWeek
    val batchMap = remember(batches) { batches.associateBy { it.id } }
    val summaries = remember(batches, snapshots) {
        TuitionFinanceCalculator.computeBatchCollections(batches, snapshots)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "ব্যাচ ও সময়সূচি" else "Batches & Schedules") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBatch = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_batch")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Batch")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            MonthSelectorBar(
                yearMonthKey = yearMonthKey,
                bengali = bn,
                onPrevious = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            PrimaryTabRow(selectedTabIndex = viewTab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = viewTab == 0, onClick = { viewTab = 0 }, text = { Text(if (bn) "ব্যাচ" else "Batches") })
                Tab(selected = viewTab == 1, onClick = { viewTab = 1 }, text = { Text(if (bn) "আজ" else "Daily") })
                Tab(selected = viewTab == 2, onClick = { viewTab = 2 }, text = { Text(if (bn) "সাপ্তাহিক" else "Weekly") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (viewTab) {
                    0 -> {
                        if (summaries.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    Icons.Rounded.Schedule,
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
                        val todaySlots = slots.filter { it.isoDayOfWeek == todayIsoDay }
                        if (todaySlots.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    Icons.Rounded.Schedule,
                                    if (bn) "আজ কোনো ক্লাস নির্ধারিত নেই" else "No classes scheduled today",
                                    LedgerDate.today().localizedFullLabel(bn)
                                )
                            }
                        } else {
                            items(todaySlots, key = { it.id }) { slot ->
                                val b = batchMap[slot.batchId]
                                SoftCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { b?.let { onOpenBatch(it.id) } }
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(b?.name ?: "Batch", style = MaterialTheme.typography.titleSmall)
                                            Text(b?.subject.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText)
                                        }
                                        Text("${slot.startTime} – ${slot.endTime}".trim(' ', '–'), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        items((1..7).toList()) { day ->
                            val daySlots = slots.filter { it.isoDayOfWeek == day }
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        LedgerDate.dayOfWeekShort(day, bn) + if (day == todayIsoDay) (if (bn) " (আজ)" else " (Today)") else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (day == todayIsoDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (daySlots.isEmpty()) {
                                        Text(if (bn) "কোনো ক্লাস নেই" else "No sessions", style = MaterialTheme.typography.labelSmall, color = TutionTheme.colors.subtleText)
                                    } else {
                                        daySlots.forEach { slot ->
                                            val b = batchMap[slot.batchId]
                                            Text("• ${b?.name ?: "Batch"} — ${slot.startTime}–${slot.endTime}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(60.dp)) }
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
        var startTime by remember(editingBatch) { mutableStateOf(editingBatch?.startTime ?: "5:00 PM") }
        var endTime by remember(editingBatch) { mutableStateOf(editingBatch?.endTime ?: "7:00 PM") }
        var location by remember(editingBatch) { mutableStateOf(editingBatch?.location.orEmpty()) }
        var selectedDays by remember(editingBatch) { mutableStateOf(existingDays) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingBatch == null) (if (bn) "নতুন ব্যাচ" else "New Batch") else (if (bn) "ব্যাচ সম্পাদনা" else "Edit Batch")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(if (bn) "ব্যাচের নাম *" else "Batch Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(classLevel, { classLevel = it }, label = { Text(if (bn) "শ্রেণি" else "Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(subject, { subject = it }, label = { Text(if (bn) "বিষয়" else "Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text(if (bn) "শুরু" else "Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(endTime, { endTime = it }, label = { Text(if (bn) "শেষ" else "End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(location, { location = it }, label = { Text(if (bn) "স্থান" else "Location / Room") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..7).forEach { day ->
                            FilterChip(
                                selected = day in selectedDays,
                                onClick = {
                                    selectedDays = if (day in selectedDays) selectedDays - day else selectedDays + day
                                },
                                label = { Text(LedgerDate.dayOfWeekShort(day, bn)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val schedLabel = selectedDays.sorted().joinToString(", ") { LedgerDate.dayOfWeekShort(it, bn) }
                        onSaveBatch(
                            BatchEntity(
                                id = editingBatch?.id ?: 0L,
                                name = name.trim(),
                                classLevel = classLevel.trim(),
                                subject = subject.trim(),
                                scheduleText = schedLabel,
                                startTime = startTime.trim(),
                                endTime = endTime.trim(),
                                location = location.trim()
                            ),
                            selectedDays
                        )
                        showForm = false
                    }
                }) { Text(if (bn) "সংরক্ষণ" else "Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showForm = false }) { Text(if (bn) "বাতিল" else "Cancel") } }
        )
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(batch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(
                            batch.classLevel,
                            batch.subject,
                            if (bn) "${LedgerDate.toBengaliDigits(summary.studentCount.toString())} জন" else "${summary.studentCount} students"
                        ).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.subtleText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onEdit != null) IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Edit") }
                    if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open batch", tint = c.subtleText)
                }
            }
            LinearProgressIndicator(
                progress = { summary.collectionPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = c.paid,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${if (bn) "আদায়" else "Collected"}: ${formatCurrency(summary.collectedTotal, currencySymbol, bn)} / ${formatCurrency(summary.expectedTotal, currencySymbol, bn)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (summary.outstandingTotal > 0) "${if (bn) "বকেয়া" else "Due"}: ${formatCurrency(summary.outstandingTotal, currencySymbol, bn)}"
                    else (if (bn) "সম্পূর্ণ" else "All Paid"),
                    style = MaterialTheme.typography.labelSmall,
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
    var statusFilter by remember { mutableStateOf<String>("all") }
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
        topBar = {
            TopAppBar(
                title = { Text(batch.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
                actions = {
                    IconButton(onClick = onOpenAttendance) {
                        Icon(Icons.Rounded.Checklist, contentDescription = "Batch Attendance")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MonthSelectorBar(
                    yearMonthKey = yearMonthKey,
                    bengali = bn,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
            }

            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(if (bn) "প্রত্যাশিত" else "Expected", style = MaterialTheme.typography.labelSmall, color = c.subtleText)
                                Text(formatCurrency(summary.expectedTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (bn) "আদায়" else "Collected", style = MaterialTheme.typography.labelSmall, color = c.subtleText)
                                Text(formatCurrency(summary.collectedTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium, color = c.paid, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (bn) "বকেয়া" else "Outstanding", style = MaterialTheme.typography.labelSmall, color = c.subtleText)
                                Text(formatCurrency(summary.outstandingTotal, currencySymbol, bn), style = MaterialTheme.typography.titleMedium, color = c.due, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { summary.collectionPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = c.paid,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${if (bn) "পরিশোধিত" else "Paid"}: ${summary.paidCount}  •  ${if (bn) "আংশিক" else "Partial"}: ${summary.partialCount}  •  ${if (bn) "বকেয়া" else "Due"}: ${summary.unpaidCount + summary.overdueCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.subtleText
                            )
                            Text("${summary.collectionPercent}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (bn) "এই ব্যাচে শিক্ষার্থী খুঁজুন..." else "Search student in this batch...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = statusFilter == "all", onClick = { statusFilter = "all" }, label = { Text("${if (bn) "সব" else "All"} (${summary.studentCount})") })
                    FilterChip(selected = statusFilter == "due", onClick = { statusFilter = "due" }, label = { Text("${if (bn) "বকেয়া" else "Due"} (${summary.unpaidCount + summary.overdueCount})") })
                    FilterChip(selected = statusFilter == "partial", onClick = { statusFilter = "partial" }, label = { Text("${if (bn) "আংশিক" else "Partial"} (${summary.partialCount})") })
                    FilterChip(selected = statusFilter == "paid", onClick = { statusFilter = "paid" }, label = { Text("${if (bn) "পরিশোধিত" else "Paid"} (${summary.paidCount})") })
                }
            }

            if (batchStudents.isEmpty()) {
                item {
                    EmptyStatePanel(
                        Icons.Rounded.Payments,
                        if (bn) "এই ব্যাচে কোনো শিক্ষার্থী নেই" else "No matching students in this batch",
                        if (bn) "শিক্ষার্থী ফর্ম থেকে এই ব্যাচটি নির্বাচন করুন।" else "Assign students to this batch from the Add/Edit Student form."
                    )
                }
            } else {
                items(batchStudents, key = { it.student.id }) { snap ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenStudent(snap.student.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PersonAvatar(snap.student.fullName, snap.student.photoPath, size = 46.dp, seed = snap.student.studentCode)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(snap.student.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${if (bn) "ফি" else "Fee"}: ${formatCurrency(snap.expectedFee, currencySymbol, bn)} • ${if (bn) "বকেয়া" else "Due"}: ${formatCurrency(snap.balanceDue, currencySymbol, bn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.subtleText
                                )
                                StatusBadge(snap.status, bn)
                            }
                            Button(
                                onClick = { payTarget = snap },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(if (bn) "পেমেন্ট" else "Pay")
                            }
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

        AlertDialog(
            onDismissRequest = { payTarget = null },
            title = { Text("${if (bn) "পেমেন্ট নিন" else "Record Payment"} • ${target.student.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(LedgerDate.monthYearFromKey(yearMonthKey, bn), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter(Char::isDigit) },
                        label = { Text("${if (bn) "পরিমাণ" else "Amount"} ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.label(bn)) })
                        }
                    }
                    OutlinedTextField(note, { note = it }, label = { Text(if (bn) "নোট (ঐচ্ছিক)" else "Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toLongOrNull() ?: 0L
                    if (amt > 0L) {
                        onRecordPayment(target.student.id, yearMonthKey, amt, LedgerDate.today().numericLabel(), method, false, note)
                        payTarget = null
                    }
                }) { Text(if (bn) "নিশ্চিত করুন" else "Save Payment") }
            },
            dismissButton = { OutlinedButton(onClick = { payTarget = null }) { Text(if (bn) "বাতিল" else "Cancel") } }
        )
    }
}
