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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.ui.components.CycleLinearBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InteractiveCalendarGrid
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    uiState: TutorLedgerUiState,
    onOpenAttendanceSheet: (Teacher, LedgerDate, AttendanceRecord?) -> Unit,
    onQuickToggleDay: (Teacher, LedgerDate) -> Unit,
    onBulkSave: (
        teacher: Teacher,
        dates: List<LedgerDate>,
        subject: String,
        attendanceStatus: AttendanceStatus,
        completionStatus: CompletionStatus,
        countsTowardCycle: Boolean,
        dayWeight: Double,
        notes: String
    ) -> Unit,
    onAddTeacher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTeachers = remember(uiState.teachers) { uiState.teachers.filter { it.isActive } }
    val today = LedgerDate.today()

    // Null = "All Tutors Quick Checklist" mode; non-null = focused tutor calendar mode
    var selectedTeacherId by remember { mutableStateOf<Long?>(null) }
    var checklistDate by remember { mutableStateOf(today) }
    var calYear by remember { mutableIntStateOf(today.year) }
    var calMonth by remember { mutableIntStateOf(today.month) }

    var bulkMode by remember { mutableStateOf(false) }
    var bulkSelectedDays by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var bulkStatus by remember { mutableStateOf(AttendanceStatus.PRESENT) }
    var bulkCompletion by remember { mutableStateOf(CompletionStatus.COMPLETED) }

    val selectedTeacher = activeTeachers.firstOrNull { it.id == selectedTeacherId }
    val selectedSummary = selectedTeacher?.let { uiState.summariesByTeacherId[it.id] }

    val teacherRecordsByDay = remember(uiState.attendanceRecords, selectedTeacherId) {
        if (selectedTeacherId == null) emptyMap()
        else uiState.attendanceRecords
            .filter { it.teacherId == selectedTeacherId }
            .associateBy { it.dateEpochDay }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("attendance_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val strings = LocalStrings.current
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.calendarSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                    Text(
                        text = strings.calendarTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (selectedTeacher != null) {
                    FilterChip(
                        selected = bulkMode,
                        onClick = {
                            bulkMode = !bulkMode
                            bulkSelectedDays = emptySet()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text(if (bulkMode) "Bulk ON" else "Bulk") }
                    )
                }
            }
        }

        if (activeTeachers.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No Active Tutors",
                    subtitle = "Add a tutor first to track daily teaching records and cross-month salary cycles.",
                    actionLabel = "Add Tutor",
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // Tutor selector chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedTeacherId == null,
                        onClick = {
                            selectedTeacherId = null
                            bulkMode = false
                            bulkSelectedDays = emptySet()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("All Tutors") }
                    )
                }
                items(activeTeachers, key = { it.id }) { teacher ->
                    FilterChip(
                        selected = selectedTeacherId == teacher.id,
                        onClick = {
                            selectedTeacherId = teacher.id
                            bulkSelectedDays = emptySet()
                        },
                        label = { Text(teacher.displayTitle, maxLines = 1) }
                    )
                }
            }
        }

        if (selectedTeacher == null) {
            // === MODE 1: All Tutors Interactive Checkbox Day Sheet ===
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { checklistDate = checklistDate.minusDays(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous date")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${LedgerDate.dayOfWeekShort(checklistDate.isoDayOfWeek)}, ${checklistDate.fullLabel()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (checklistDate == today) {
                                Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = { checklistDate = checklistDate.plusDays(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next date")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Check a tutor to quickly log Present (+1 day), or tap the row to customize subject, status, completion, and notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText
                )
            }

            items(activeTeachers, key = { it.id }) { teacher ->
                val summary = uiState.summariesByTeacherId[teacher.id]
                val record = uiState.attendanceRecords.firstOrNull {
                    it.teacherId == teacher.id && it.dateEpochDay == checklistDate.epochDay
                }
                val isPresent = record != null && record.effectiveDays > 0.0

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isPresent) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else LedgerTheme.colors.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAttendanceSheet(teacher, checklistDate, record) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = isPresent,
                                onCheckedChange = {
                                    if (record == null || isPresent) {
                                        onQuickToggleDay(teacher, checklistDate)
                                    } else {
                                        onOpenAttendanceSheet(teacher, checklistDate, record)
                                    }
                                },
                                modifier = Modifier.testTag("attendance_checkbox_${teacher.id}")
                            )
                            TeacherAvatar(teacher = teacher, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = teacher.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (record != null) {
                                        "${record.subject} · ${record.attendanceStatus.label} (${record.completionStatus.label})"
                                    } else {
                                        "${teacher.subjects.joinToString(", ").ifBlank { "General" }} · Tap to add details"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPresent) MaterialTheme.colorScheme.primary else LedgerTheme.colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onOpenAttendanceSheet(teacher, checklistDate, record) }) {
                                Icon(Icons.Rounded.EditCalendar, contentDescription = "Edit teaching day details", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (summary != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cycle: ${SalaryCalculator.formatDays(summary.carryForwardDays)}/${summary.requiredDaysPerCycle} · Done: ${summary.completedCycles}",
                                    fontFamily = MonoFamily,
                                    fontSize = 11.sp,
                                    color = LedgerTheme.colors.mutedText
                                )
                                if (summary.currentCycleIsCrossMonth) {
                                    StatusPill(
                                        text = "Cross-month",
                                        containerColor = LedgerTheme.colors.infoContainer,
                                        contentColor = LedgerTheme.colors.onInfoContainer
                                    )
                                }
                            }
                            CycleLinearBar(
                                progress = summary.currentCycleProgress,
                                height = 7.dp,
                                color = LedgerTheme.colors.coral,
                                trackColor = LedgerTheme.colors.sandTrack
                            )
                        }
                    }
                }
            }
        } else {
            // === MODE 2: Individual Tutor Calendar + Bulk Management ===
            if (selectedSummary != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TeacherAvatar(teacher = selectedTeacher, size = 48.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(selectedTeacher.displayTitle, style = MaterialTheme.typography.titleMedium)
                                    if (selectedSummary.currentCycleIsCrossMonth) {
                                        Icon(Icons.Rounded.Loop, contentDescription = "Cross-month", tint = LedgerTheme.colors.info, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "Total: ${SalaryCalculator.formatDays(selectedSummary.totalEligibleDays)}d · Active: ${SalaryCalculator.formatDays(selectedSummary.carryForwardDays)}/${selectedSummary.requiredDaysPerCycle} · Cycles: ${selectedSummary.completedCycles}",
                                    fontFamily = MonoFamily,
                                    fontSize = 11.sp,
                                    color = LedgerTheme.colors.mutedText
                                )
                                CycleLinearBar(
                                    progress = selectedSummary.currentCycleProgress,
                                    height = 7.dp,
                                    color = LedgerTheme.colors.coral,
                                    trackColor = LedgerTheme.colors.sandTrack
                                )
                            }
                        }
                    }
                }
            }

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
                    recordsByEpochDay = teacherRecordsByDay,
                    teacher = selectedTeacher,
                    lastTeachingDate = selectedSummary?.lastTeachingDate,
                    selectedDate = today,
                    bulkMode = bulkMode,
                    bulkSelectedDays = bulkSelectedDays,
                    onDateClick = { date ->
                        if (bulkMode) {
                            bulkSelectedDays = if (date.epochDay in bulkSelectedDays) {
                                bulkSelectedDays - date.epochDay
                            } else {
                                bulkSelectedDays + date.epochDay
                            }
                        } else {
                            onOpenAttendanceSheet(selectedTeacher, date, teacherRecordsByDay[date.epochDay])
                        }
                    }
                )
            }

            if (bulkMode) {
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${bulkSelectedDays.size} day(s) selected",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = {
                                        val daysCount = LedgerDate.daysInMonth(calYear, calMonth)
                                        val scheduled = (1..daysCount)
                                            .map { LedgerDate(calYear, calMonth, it) }
                                            .filter { it <= today && selectedTeacher.isScheduledOn(it, selectedSummary?.lastTeachingDate) }
                                            .map { it.epochDay }
                                            .toSet()
                                        bulkSelectedDays = scheduled
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Select Scheduled", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AttendanceStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = bulkStatus == st,
                                        onClick = {
                                            bulkStatus = st
                                            bulkCompletion = if (st.eligibleByDefault) CompletionStatus.COMPLETED else CompletionStatus.INCOMPLETE
                                        },
                                        label = { Text(st.label) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(CompletionStatus.COMPLETED, CompletionStatus.PARTIAL, CompletionStatus.INCOMPLETE).forEach { cs ->
                                    FilterChip(
                                        selected = bulkCompletion == cs,
                                        onClick = { bulkCompletion = cs },
                                        label = { Text(cs.label) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val dates = bulkSelectedDays.sorted().map { LedgerDate.fromEpochDay(it) }
                                    val counts = bulkStatus.eligibleByDefault && bulkCompletion.defaultWeight > 0.0
                                    onBulkSave(
                                        selectedTeacher,
                                        dates,
                                        selectedTeacher.subjects.firstOrNull() ?: "General",
                                        bulkStatus,
                                        bulkCompletion,
                                        counts,
                                        if (counts) bulkCompletion.defaultWeight else 0.0,
                                        "Bulk updated"
                                    )
                                    bulkSelectedDays = emptySet()
                                    bulkMode = false
                                },
                                enabled = bulkSelectedDays.isNotEmpty(),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Apply to ${bulkSelectedDays.size} Selected Day(s)")
                            }
                        }
                    }
                }
            }

            // Recent records list for selected tutor
            val monthRecords = teacherRecordsByDay.values
                .filter { it.date.year == calYear && it.date.month == calMonth }
                .sortedByDescending { it.dateEpochDay }
            item {
                Text(
                    text = "${LedgerDate.monthFullName(calMonth)} Records (${monthRecords.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (monthRecords.isEmpty()) {
                item {
                    Text(
                        text = "No entries recorded in ${LedgerDate.monthFullName(calMonth)} $calYear. Tap any calendar date above to log a teaching day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            } else {
                items(monthRecords, key = { it.id }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAttendanceSheet(selectedTeacher, rec.date, rec) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.date.fullLabel()} · ${rec.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${rec.attendanceStatus.label} (${rec.completionStatus.label})${if (rec.notes.isNotBlank()) " • ${rec.notes}" else ""}",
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
        }
    }
}
