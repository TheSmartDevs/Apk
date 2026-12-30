package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.domain.CycleStatus
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFilterOption
import com.example.domain.TeacherFinancialSummary
import com.example.domain.TeacherSortOption
import com.example.ui.components.CycleLinearBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeachersScreen(
    uiState: TutorLedgerUiState,
    onTeacherClick: (Long) -> Unit,
    onAddTeacher: () -> Unit,
    onMarkDay: (Teacher, LedgerDate) -> Unit,
    onRecordPayment: (Teacher) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TeacherFilterOption.ALL) }
    var sortOption by remember { mutableStateOf(TeacherSortOption.DUE_DESC) }
    var sortExpanded by remember { mutableStateOf(false) }

    val currency = uiState.preferences.currencySymbol
    val today = LedgerDate.today()

    val filteredSummaries by remember(uiState.teachers, uiState.summariesByTeacherId, searchQuery, activeFilter, sortOption) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val list = uiState.teachers.mapNotNull { t -> uiState.summariesByTeacherId[t.id] }
                .filter { s ->
                    val matchesFilter = when (activeFilter) {
                        TeacherFilterOption.ALL -> s.teacher.isActive
                        TeacherFilterOption.DUE -> s.teacher.isActive && s.hasPayableDue
                        TeacherFilterOption.APPROACHING -> s.teacher.isActive && s.isApproachingCompletion
                        TeacherFilterOption.INCOMPLETE -> s.teacher.isActive && s.hasIncompleteCycle
                        TeacherFilterOption.SETTLED -> s.teacher.isActive && !s.hasPayableDue && s.completedCycles > 0
                        TeacherFilterOption.ARCHIVED -> !s.teacher.isActive
                    }
                    val matchesQuery = q.isEmpty() ||
                        s.teacher.name.lowercase().contains(q) ||
                        s.teacher.designation.lowercase().contains(q) ||
                        s.teacher.subjects.any { it.lowercase().contains(q) }
                    matchesFilter && matchesQuery
                }
            when (sortOption) {
                TeacherSortOption.DUE_DESC -> list.sortedByDescending { it.remainingPayableBalance }
                TeacherSortOption.PROGRESS_DESC -> list.sortedByDescending { it.currentCycleProgress }
                TeacherSortOption.DAYS_DESC -> list.sortedByDescending { it.totalEligibleDays }
                TeacherSortOption.NAME_ASC -> list.sortedBy { it.teacher.name.lowercase() }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTeacher,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Tutor") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .padding(bottom = 84.dp)
                    .testTag("add_teacher_fab")
            )
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${uiState.teachers.count { it.isActive }} active · unlimited capacity",
                            style = MaterialTheme.typography.labelMedium,
                            color = LedgerTheme.colors.mutedText
                        )
                        Text(
                            text = "Tutors",
                            fontFamily = DisplaySerifFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 33.sp,
                            letterSpacing = (-0.7).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
                        ) {
                            IconButton(
                                onClick = { sortExpanded = true },
                                modifier = Modifier.testTag("sort_teachers_button")
                            ) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Sort tutors", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false }
                        ) {
                            TeacherSortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        sortOption = opt
                                        sortExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, designation, or subject…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_search_input")
                )
            }

            // Filter chips row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TeacherFilterOption.entries) { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            if (filteredSummaries.isEmpty()) {
                item {
                    EmptyStateView(
                        title = if (uiState.teachers.isEmpty()) "No Tutors Yet" else "No Matching Tutors",
                        subtitle = if (uiState.teachers.isEmpty()) {
                            "Add unlimited tutors with custom subjects, schedules, and cross-month salary cycles."
                        } else {
                            "Try changing the search text or filter chip above."
                        },
                        actionLabel = if (uiState.teachers.isEmpty()) "Add Tutor" else null,
                        onAction = if (uiState.teachers.isEmpty()) onAddTeacher else null
                    )
                }
            } else {
                items(filteredSummaries, key = { it.teacher.id }) { summary ->
                    TeacherCard(
                        summary = summary,
                        currency = currency,
                        onClick = { onTeacherClick(summary.teacher.id) },
                        onMarkDay = { onMarkDay(summary.teacher, today) },
                        onPay = { onRecordPayment(summary.teacher) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherCard(
    summary: TeacherFinancialSummary,
    currency: String,
    onClick: () -> Unit,
    onMarkDay: () -> Unit,
    onPay: () -> Unit
) {
    val teacher = summary.teacher
    val progressColor = when {
        summary.isApproachingCompletion -> LedgerTheme.colors.warning
        summary.primaryStatus == CycleStatus.COMPLETED_UNPAID || summary.primaryStatus == CycleStatus.COMPLETED_PARTIAL -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }

    val badgeContainer = when {
        !teacher.isActive -> MaterialTheme.colorScheme.surfaceContainerHigh
        summary.advanceCredit > 0.005 -> LedgerTheme.colors.infoContainer
        summary.hasPayableDue -> LedgerTheme.colors.warningContainer
        summary.hasIncompleteCycle -> LedgerTheme.colors.warningContainer
        else -> LedgerTheme.colors.successContainer
    }
    val badgeContent = when {
        !teacher.isActive -> LedgerTheme.colors.mutedText
        summary.advanceCredit > 0.005 -> LedgerTheme.colors.onInfoContainer
        summary.hasPayableDue -> LedgerTheme.colors.onWarningContainer
        summary.hasIncompleteCycle -> LedgerTheme.colors.onWarningContainer
        else -> LedgerTheme.colors.onSuccessContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("teacher_card_${teacher.id}"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherAvatar(teacher = teacher, size = 50.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = teacher.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (summary.currentCycleIsCrossMonth) {
                            Icon(
                                Icons.Rounded.Loop,
                                contentDescription = "Cross-month cycle",
                                tint = LedgerTheme.colors.info,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${teacher.salaryMethod.label} · ${SalaryCalculator.formatMoney(teacher.salaryPerCycle, currency)} / ${summary.requiredDaysPerCycle} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
                StatusPill(
                    text = if (!teacher.isActive) "Archived" else summary.statusLabel,
                    containerColor = badgeContainer,
                    contentColor = badgeContent
                )
            }

            if (teacher.subjects.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teacher.subjects.forEach { subj ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = subj,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = teacher.scheduleSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Cross-month cycle progress bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Active Cycle: ${SalaryCalculator.formatDays(summary.carryForwardDays)} / ${summary.requiredDaysPerCycle} days",
                        fontFamily = MonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${SalaryCalculator.formatDays(summary.remainingDaysForNextCycle)} left",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
                CycleLinearBar(
                    progress = summary.currentCycleProgress,
                    color = progressColor,
                    height = 8.dp
                )
            }

            // Financial strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("Cycles Done", "${summary.completedCycles}")
                MiniStat("Paid", SalaryCalculator.formatMoney(summary.totalDirectPaid, currency))
                MiniStat(
                    label = if (summary.advanceCredit > 0.005) "Advance" else "Payable Due",
                    value = SalaryCalculator.formatMoney(
                        if (summary.advanceCredit > 0.005) summary.advanceCredit else summary.remainingPayableBalance.coerceAtLeast(0.0),
                        currency
                    ),
                    highlight = summary.hasPayableDue
                )
            }

            if (teacher.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onMarkDay,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Day")
                    }
                    OutlinedButton(
                        onClick = onPay,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Pay")
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LedgerTheme.colors.mutedText
        )
        MonoNumber(
            text = value,
            fontSize = 14.sp,
            color = if (highlight) LedgerTheme.colors.warning else MaterialTheme.colorScheme.onSurface
        )
    }
}
