package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.ReportRequest
import com.example.domain.LedgerDate
import com.example.domain.ReportScope
import com.example.domain.ReportType
import com.example.domain.SalaryCalculator
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: TutorLedgerUiState,
    initialTeacherId: Long? = null,
    onGeneratePdf: (ReportRequest, Boolean) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val teachers = uiState.teachers
    val currency = uiState.preferences.currencySymbol
    val today = LedgerDate.today()

    var scope by remember(initialTeacherId) {
        mutableStateOf(if (initialTeacherId != null) ReportScope.INDIVIDUAL else ReportScope.ALL_TEACHERS)
    }
    var selectedTeacherId by remember(initialTeacherId, teachers) {
        mutableStateOf(initialTeacherId ?: teachers.firstOrNull()?.id)
    }
    var reportType by remember { mutableStateOf(ReportType.COMPLETE_SUMMARY) }
    var monthYear by remember { mutableIntStateOf(today.year) }
    var monthNum by remember { mutableIntStateOf(today.month) }
    var startDate by remember { mutableStateOf(today.plusMonths(-1).startOfMonth()) }
    var endDate by remember { mutableStateOf(today) }
    var selectedCycleNum by remember { mutableIntStateOf(1) }

    val targetSummaries = remember(scope, selectedTeacherId, teachers, uiState.summariesByTeacherId) {
        when (scope) {
            ReportScope.ALL_TEACHERS -> teachers.filter { it.isActive }.ifEmpty { teachers }
                .mapNotNull { uiState.summariesByTeacherId[it.id] }
            ReportScope.INDIVIDUAL -> listOfNotNull(selectedTeacherId?.let { uiState.summariesByTeacherId[it] })
        }
    }

    val currentRequest = ReportRequest(
        scope = scope,
        type = reportType,
        selectedTeacherId = selectedTeacherId,
        startDate = startDate,
        endDate = endDate,
        selectedMonthKey = monthYear * 100 + monthNum,
        selectedCycleNumber = selectedCycleNum,
        currencySymbol = currency
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            val strings = LocalStrings.current
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.analyticsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText
                )
                Text(
                    text = strings.analyticsTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (teachers.isEmpty()) {
            item {
                val strings = LocalStrings.current
                EmptyStateView(
                    title = if (strings.language == com.example.domain.AppLanguage.BANGLA) "এখনও কোনো রিপোর্ট ডেটা নেই" else "No Data to Report Yet",
                    subtitle = if (strings.language == com.example.domain.AppLanguage.BANGLA) "পিডিএফ বেতন রিপোর্ট তৈরি করতে শিক্ষক যোগ করুন ও উপস্থিতি দিন।" else "Add tutors and mark attendance days to generate professionally formatted PDF salary reports."
                )
            }
            return@LazyColumn
        }

        // Scope & Report Type Config Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Report Scope", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportScope.entries.forEach { sc ->
                            FilterChip(
                                selected = scope == sc,
                                onClick = {
                                    scope = sc
                                    if (sc == ReportScope.INDIVIDUAL && selectedTeacherId == null) {
                                        selectedTeacherId = teachers.firstOrNull()?.id
                                    }
                                },
                                label = { Text(sc.label) }
                            )
                        }
                    }

                    if (scope == ReportScope.INDIVIDUAL) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(teachers, key = { it.id }) { t ->
                                FilterChip(
                                    selected = selectedTeacherId == t.id,
                                    onClick = { selectedTeacherId = t.id },
                                    label = { Text(t.displayTitle) }
                                )
                            }
                        }
                    }

                    Text("Report Type", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReportType.entries.forEach { rt ->
                            FilterChip(
                                selected = reportType == rt,
                                onClick = { reportType = rt },
                                label = { Text(rt.label) }
                            )
                        }
                    }

                    when (reportType) {
                        ReportType.MONTHLY_SUMMARY -> {
                            MonthSelectorBar(
                                year = monthYear,
                                month = monthNum,
                                onPrevious = {
                                    val p = LedgerDate(monthYear, monthNum, 1).plusMonths(-1)
                                    monthYear = p.year
                                    monthNum = p.month
                                },
                                onNext = {
                                    val n = LedgerDate(monthYear, monthNum, 1).plusMonths(1)
                                    monthYear = n.year
                                    monthNum = n.month
                                }
                            )
                        }
                        ReportType.CUSTOM_RANGE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DateStepperCompact("Start Date", startDate) { next ->
                                    if (next <= endDate) startDate = next
                                }
                                DateStepperCompact("End Date", endDate) { next ->
                                    if (next >= startDate) endDate = next
                                }
                            }
                        }
                        ReportType.INDIVIDUAL_CYCLE -> {
                            val maxCycles = (targetSummaries.maxOfOrNull { it.cycles.size } ?: 1).coerceAtLeast(1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Select Cycle:", style = MaterialTheme.typography.bodyMedium)
                                (1..maxCycles).forEach { cn ->
                                    FilterChip(
                                        selected = selectedCycleNum == cn,
                                        onClick = { selectedCycleNum = cn },
                                        label = { Text("#$cn") }
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Export Actions Card (both trigger PDF language picker first!)
        item {
            val strings = com.example.ui.i18n.LocalStrings.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onGeneratePdf(currentRequest, false) },
                    enabled = !uiState.isGeneratingPdf && targetSummaries.isNotEmpty(),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(54.dp)
                        .testTag("export_pdf_button")
                ) {
                    if (uiState.isGeneratingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(strings.exportPdf, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onGeneratePdf(currentRequest, true) },
                    enabled = !uiState.isGeneratingPdf && targetSummaries.isNotEmpty(),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(54.dp)
                        .testTag("share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sharePdf, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Live Report Preview Card
        item {
            Text("Live PDF Content Preview", style = MaterialTheme.typography.titleLarge)
        }

        items(targetSummaries, key = { it.teacher.id }) { summary ->
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(summary.teacher.displayTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${summary.teacher.subjects.joinToString(", ").ifBlank { "General" }} · ${summary.requiredDaysPerCycle} days/cycle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LedgerTheme.colors.mutedText
                                )
                            }
                        }
                        StatusPill(
                            text = if (summary.completedCycles == 0 && summary.hasIncompleteCycle) "Incomplete" else summary.statusLabel,
                            containerColor = if (summary.completedCycles == 0 && summary.hasIncompleteCycle) LedgerTheme.colors.warningContainer else LedgerTheme.colors.successContainer,
                            contentColor = if (summary.completedCycles == 0 && summary.hasIncompleteCycle) LedgerTheme.colors.onWarningContainer else LedgerTheme.colors.onSuccessContainer
                        )
                    }

                    // Explicitly mirror the required incomplete cycle statement from prompt!
                    val inc = summary.activeIncompleteCycle
                    if (inc != null && inc.completedDays > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = LedgerTheme.colors.warningContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = LedgerTheme.colors.warning, modifier = Modifier.size(18.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Status: Incomplete salary cycle",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = LedgerTheme.colors.onWarningContainer
                                    )
                                    Text(
                                        text = "Completed days: ${SalaryCalculator.formatDays(inc.completedDays)}/${inc.requiredDays} · Remaining days: ${SalaryCalculator.formatDays(inc.remainingDays)} · Completed salary cycles: ${summary.completedCycles}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTheme.colors.onWarningContainer
                                    )
                                    Text(
                                        text = "Earned (prorated rule): ${SalaryCalculator.formatMoney(inc.proratedEarned, currency)} · Paid: ${SalaryCalculator.formatMoney(summary.totalDirectPaid, currency)} · Payable (completed cycles): ${SalaryCalculator.formatMoney(summary.remainingPayableBalance.coerceAtLeast(0.0), currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTheme.colors.onWarningContainer
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReportStat("Total Days", SalaryCalculator.formatDays(summary.totalEligibleDays))
                        ReportStat("Cycles", "${summary.completedCycles}")
                        ReportStat("Paid", SalaryCalculator.formatMoney(summary.totalDirectPaid, currency))
                        ReportStat(
                            if (summary.advanceCredit > 0.005) "Advance" else "Payable",
                            SalaryCalculator.formatMoney(
                                if (summary.advanceCredit > 0.005) summary.advanceCredit else summary.remainingPayableBalance.coerceAtLeast(0.0),
                                currency
                            )
                        )
                    }
                }
            }
        }

        // Salary Calculation History (Snapshots)
        if (uiState.snapshots.isNotEmpty()) {
            item {
                Text("Calculation History Snapshots", style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.snapshots, key = { it.id }) { snap ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = LedgerTheme.colors.info, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${snap.teacherName} · ${snap.date.shortLabel()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Days: ${SalaryCalculator.formatDays(snap.totalCompletedDays)} · Cycles: ${snap.completedCycles} · Carry: ${SalaryCalculator.formatDays(snap.carryForwardDays)}/${snap.requiredDaysPerCycle}",
                                fontFamily = MonoFamily,
                                fontSize = 11.sp,
                                color = LedgerTheme.colors.mutedText
                            )
                            Text(
                                text = "${snap.note} · Due: ${SalaryCalculator.formatMoney(snap.payableBalance.coerceAtLeast(0.0), currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }
                        IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete snapshot", tint = LedgerTheme.colors.mutedText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = LedgerTheme.colors.mutedText)
        MonoNumber(value, fontSize = 13.sp)
    }
}

@Composable
private fun DateStepperCompact(label: String, date: LedgerDate, onChange: (LedgerDate) -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = LedgerTheme.colors.mutedText)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChange(date.minusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                }
                Text(date.shortLabel() + ", ${date.year}", fontFamily = MonoFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { onChange(date.plusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                }
            }
        }
    }
}
