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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AttendanceRecord
import com.example.domain.CycleStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.SalaryCalculator
import com.example.domain.SalaryCycleDetail
import com.example.domain.Teacher
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.CycleLinearBar
import com.example.ui.components.CycleProgressRing
import com.example.ui.components.InteractiveCalendarGrid
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeacherDetailScreen(
    teacherId: Long,
    uiState: TutorLedgerUiState,
    onBack: () -> Unit,
    onEditTeacher: (Teacher) -> Unit,
    onToggleArchive: (Teacher) -> Unit,
    onDeleteTeacher: (Teacher) -> Unit,
    onOpenAttendance: (Teacher, LedgerDate, AttendanceRecord?) -> Unit,
    onOpenPayment: (Teacher, PaymentTransaction?) -> Unit,
    onGeneratePdf: (Teacher) -> Unit,
    onSaveSnapshot: (Teacher) -> Unit,
    hasCustomNotificationOverride: Boolean = false,
    onOpenTutorNotifications: (Teacher) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val summary = uiState.summariesByTeacherId[teacherId]
    val currency = uiState.preferences.currencySymbol

    if (summary == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Tutor Profile") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Tutor not found.", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Go Back") }
            }
        }
        return
    }

    val teacher = summary.teacher
    val records = remember(uiState.attendanceRecords, teacherId) {
        uiState.attendanceRecords.filter { it.teacherId == teacherId }.sortedByDescending { it.dateEpochDay }
    }
    val recordsByDay = remember(records) { records.associateBy { it.dateEpochDay } }
    val payments = remember(uiState.payments, teacherId) {
        uiState.payments.filter { it.teacherId == teacherId }.sortedByDescending { it.dateEpochDay }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val today = LedgerDate.today()
    var calYear by remember { mutableIntStateOf(today.year) }
    var calMonth by remember { mutableIntStateOf(today.month) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = teacher.displayTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onGeneratePdf(teacher) }) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF report", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onEditTeacher(teacher) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit tutor")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tutor", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            TeacherAvatar(teacher = teacher, size = 62.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = teacher.displayTitle,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "${teacher.salaryMethod.label} · ${SalaryCalculator.formatMoney(teacher.salaryPerCycle, currency)} / ${summary.requiredDaysPerCycle} days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LedgerTheme.colors.mutedText
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${teacher.scheduleSummary}${if (teacher.preferredTime.isNotBlank()) " · ${teacher.preferredTime}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            CycleProgressRing(
                                progress = summary.currentCycleProgress,
                                centerTop = SalaryCalculator.formatDays(summary.carryForwardDays),
                                centerBottom = "/${summary.requiredDaysPerCycle}",
                                size = 68.dp,
                                strokeWidth = 6.dp,
                                activeColor = LedgerTheme.colors.coral,
                                trackColor = LedgerTheme.colors.sandTrack
                            )
                        }

                        if (teacher.subjects.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                teacher.subjects.forEach { subj ->
                                    StatusPill(
                                        text = subj,
                                        containerColor = LedgerTheme.colors.successContainer,
                                        contentColor = LedgerTheme.colors.onSuccessContainer
                                    )
                                }
                                if (summary.currentCycleIsCrossMonth) {
                                    StatusPill(
                                        text = "Cross-month active",
                                        containerColor = LedgerTheme.colors.infoContainer,
                                        contentColor = LedgerTheme.colors.onInfoContainer
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onOpenAttendance(teacher, today, recordsByDay[today.epochDay]) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_mark_day_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mark Day")
                            }
                            FilledTonalButton(
                                onClick = { onOpenPayment(teacher, null) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_record_payment_button")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Record Pay")
                            }
                        }
                    }
                }
            }

            // Explicit Incomplete Cycle Callout
            val incomplete = summary.activeIncompleteCycle
            if (incomplete != null && incomplete.completedDays > 0.0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = LedgerTheme.colors.warningContainer,
                        border = BorderStroke(1.dp, LedgerTheme.colors.warning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = LedgerTheme.colors.warning, modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Incomplete Salary Cycle #${incomplete.cycleNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTheme.colors.onWarningContainer
                                )
                                Text(
                                    text = "Completed ${SalaryCalculator.formatDays(incomplete.completedDays)}/${incomplete.requiredDays} days (${SalaryCalculator.formatDays(incomplete.remainingDays)} remaining). Accrued estimate: ${SalaryCalculator.formatMoney(incomplete.proratedEarned, currency)}. Not yet marked as fully payable.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LedgerTheme.colors.onWarningContainer
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Tabs
            item {
                val tabs = listOf("Overview", "Cycles (${summary.cycles.size})", "Calendar", "Payments (${payments.size})")
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> { // Overview
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Financial Breakdown", style = MaterialTheme.typography.titleMedium)
                                SummaryRow("Total Completed Days", SalaryCalculator.formatDays(summary.totalEligibleDays))
                                SummaryRow("Completed Salary Cycles", "${summary.completedCycles}")
                                SummaryRow("Active Carry-Forward", "${SalaryCalculator.formatDays(summary.carryForwardDays)} / ${summary.requiredDaysPerCycle}")
                                SummaryRow("Earned (Completed Cycles)", SalaryCalculator.formatMoney(summary.earnedFromCompletedCycles, currency))
                                if (summary.openingBalanceDue != 0.0) {
                                    SummaryRow("Opening Balance Due", SalaryCalculator.formatMoney(summary.openingBalanceDue, currency))
                                }
                                if (summary.adjustmentAdds > 0.0) {
                                    SummaryRow("Bonuses / Additions (+)", SalaryCalculator.formatMoney(summary.adjustmentAdds, currency))
                                }
                                if (summary.adjustmentDeducts > 0.0) {
                                    SummaryRow("Adjustments / Deductions (−)", SalaryCalculator.formatMoney(summary.adjustmentDeducts, currency))
                                }
                                SummaryRow("Total Paid (Cash/Bank/MFS)", SalaryCalculator.formatMoney(summary.totalDirectPaid, currency))
                                SummaryRow(
                                    label = if (summary.advanceCredit > 0.005) "Advance Credit" else "Remaining Payable",
                                    value = SalaryCalculator.formatMoney(
                                        if (summary.advanceCredit > 0.005) summary.advanceCredit else summary.remainingPayableBalance.coerceAtLeast(0.0),
                                        currency
                                    ),
                                    emphasize = true
                                )
                                if (summary.proratedCurrentCycleAmount > 0.005) {
                                    SummaryRow(
                                        label = "Incomplete Cycle Accrued Est.",
                                        value = SalaryCalculator.formatMoney(summary.proratedCurrentCycleAmount, currency)
                                    )
                                }
                            }
                        }
                    }

                    // Month-by-month teaching day summary
                    if (summary.monthBreakdown.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Days Accumulated by Month", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Totals never reset at month-end — they feed one continuous salary ledger.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTheme.colors.mutedText
                                    )
                                    summary.monthBreakdown.entries.sortedByDescending { it.key }.forEach { (ym, days) ->
                                        SummaryRow(
                                            label = LedgerDate.fullMonthYearFromKey(ym),
                                            value = "${SalaryCalculator.formatDays(days)} day(s)"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Notes & Actions
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Profile & Actions", style = MaterialTheme.typography.titleMedium)
                                if (teacher.phone.isNotBlank()) SummaryRow("Phone", teacher.phone)
                                SummaryRow("Daily Rate Equivalent", SalaryCalculator.formatMoney(summary.dailyRateEquivalent, currency))
                                if (teacher.notes.isNotBlank()) {
                                    Text(teacher.notes, style = MaterialTheme.typography.bodySmall, color = LedgerTheme.colors.mutedText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onSaveSnapshot(teacher) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Snapshot")
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleArchive(teacher) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            if (teacher.isActive) Icons.Rounded.Archive else Icons.Rounded.Unarchive,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (teacher.isActive) "Archive" else "Restore")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenTutorNotifications(teacher) },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_tutor_notifications_button")
                                ) {
                                    Icon(
                                        com.example.ui.components.AppIcons.Bell,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (hasCustomNotificationOverride) LedgerTheme.colors.success else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (hasCustomNotificationOverride) "Reminder Preferences (Custom)" else "Reminder Preferences (Global Default)"
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> { // Cycles Breakdown
                    if (summary.cycles.isEmpty()) {
                        item {
                            Text(
                                text = "No teaching days logged yet. Mark a teaching day to start Cycle #1.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LedgerTheme.colors.mutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(summary.cycles.reversed(), key = { it.cycleNumber }) { cycle ->
                            CycleDetailCard(cycle = cycle, currency = currency)
                        }
                    }
                }

                2 -> { // Calendar
                    item {
                        MonthSelectorBar(
                            year = calYear,
                            month = calMonth,
                            onPrevious = {
                                val prev = LedgerDate(calYear, calMonth, 1).plusMonths(-1)
                                calYear = prev.year
                                calMonth = prev.month
                            },
                            onNext = {
                                val next = LedgerDate(calYear, calMonth, 1).plusMonths(1)
                                calYear = next.year
                                calMonth = next.month
                            }
                        )
                    }
                    item {
                        InteractiveCalendarGrid(
                            year = calYear,
                            month = calMonth,
                            recordsByEpochDay = recordsByDay,
                            teacher = teacher,
                            lastTeachingDate = summary.lastTeachingDate,
                            selectedDate = today,
                            onDateClick = { date ->
                                onOpenAttendance(teacher, date, recordsByDay[date.epochDay])
                            }
                        )
                    }
                    items(records.take(15), key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAttendance(teacher, rec.date, rec) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.date.fullLabel()} · ${rec.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${rec.attendanceStatus.label} (${rec.completionStatus.label})${if (rec.notes.isNotBlank()) " — ${rec.notes}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTheme.colors.mutedText
                                    )
                                }
                                StatusPill(
                                    text = if (rec.effectiveDays > 0) "+${SalaryCalculator.formatDays(rec.effectiveDays)}d" else "0d",
                                    containerColor = if (rec.effectiveDays > 0) LedgerTheme.colors.successContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = if (rec.effectiveDays > 0) LedgerTheme.colors.onSuccessContainer else LedgerTheme.colors.mutedText
                                )
                            }
                        }
                    }
                }

                3 -> { // Payments
                    item {
                        OutlinedButton(
                            onClick = { onOpenPayment(teacher, null) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Payment, Advance, or Adjustment")
                        }
                    }
                    if (payments.isEmpty()) {
                        item {
                            Text(
                                text = "No payment transactions recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LedgerTheme.colors.mutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(payments, key = { it.id }) { tx ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPayment(teacher, tx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.paymentType.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${tx.date.fullLabel()} · ${tx.paymentMethod.label}${tx.cycleNumber?.let { " · Cycle #$it" } ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LedgerTheme.colors.mutedText
                                        )
                                        if (tx.referenceNote.isNotBlank()) {
                                            Text(tx.referenceNote, style = MaterialTheme.typography.bodySmall, color = LedgerTheme.colors.mutedText)
                                        }
                                    }
                                    MonoNumber(
                                        text = SalaryCalculator.formatMoney(tx.amount, currency),
                                        fontSize = 15.sp,
                                        color = if (tx.paymentType.isCreditToTeacherPayable) LedgerTheme.colors.warning else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = "Remove ${teacher.displayTitle}?",
            message = "This permanently deletes this tutor along with all their attendance records and payment transactions. Consider archiving instead to preserve historical reports.",
            confirmLabel = "Delete Forever",
            onConfirm = { onDeleteTeacher(teacher) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasize: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasize) MaterialTheme.colorScheme.onSurface else LedgerTheme.colors.mutedText
        )
        Text(
            text = value,
            fontFamily = MonoFamily,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = if (emphasize) 15.sp else 13.sp,
            color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CycleDetailCard(cycle: SalaryCycleDetail, currency: String) {
    val badgeBg = when (cycle.status) {
        CycleStatus.COMPLETED_PAID -> LedgerTheme.colors.successContainer
        CycleStatus.COMPLETED_PARTIAL, CycleStatus.INCOMPLETE -> LedgerTheme.colors.warningContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeFg = when (cycle.status) {
        CycleStatus.COMPLETED_PAID -> LedgerTheme.colors.onSuccessContainer
        CycleStatus.COMPLETED_PARTIAL, CycleStatus.INCOMPLETE -> LedgerTheme.colors.onWarningContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cycle #${cycle.cycleNumber}", style = MaterialTheme.typography.titleMedium)
                    if (cycle.isCrossMonth) {
                        StatusPill(
                            text = "Cross-month",
                            containerColor = LedgerTheme.colors.infoContainer,
                            contentColor = LedgerTheme.colors.onInfoContainer
                        )
                        Icon(Icons.Rounded.Loop, contentDescription = null, tint = LedgerTheme.colors.info, modifier = Modifier.size(14.dp))
                    }
                }
                StatusPill(
                    text = if (cycle.isComplete) cycle.status.label else "Incomplete",
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }
            Text(
                text = cycle.monthSpanLabel,
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText
            )
            CycleLinearBar(
                progress = cycle.progressFraction,
                color = if (cycle.isComplete) MaterialTheme.colorScheme.primary else LedgerTheme.colors.warning
            )
            SummaryRow("Days Completed", "${SalaryCalculator.formatDays(cycle.completedDays)} / ${cycle.requiredDays}")
            if (!cycle.isComplete) {
                SummaryRow("Remaining Days", SalaryCalculator.formatDays(cycle.remainingDays))
                SummaryRow("Prorated Estimate (Not Payable Yet)", SalaryCalculator.formatMoney(cycle.proratedEarned, currency))
            } else {
                SummaryRow("Cycle Salary", SalaryCalculator.formatMoney(cycle.fullCycleSalary, currency))
                SummaryRow("Allocated Paid", SalaryCalculator.formatMoney(cycle.allocatedPaid, currency))
                SummaryRow("Remaining Due", SalaryCalculator.formatMoney(cycle.remainingDue, currency), emphasize = cycle.remainingDue > 0.005)
            }
        }
    }
}
