package com.tutionpay.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.ReportType
import com.tutionpay.ui.PendingPdfRequest
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.MonthSelectorBar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun ReportsScreen(
    state: TutionUiState,
    onShiftMonth: (Int) -> Unit,
    onRequestPdf: (PendingPdfRequest) -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali

    var showStudentPicker by remember { mutableStateOf(false) }
    var showReceiptPicker by remember { mutableStateOf(false) }
    var showDateRange by remember { mutableStateOf(false) }
    var startIso by remember { mutableStateOf(LedgerDate.today().startOfMonth().numericLabel()) }
    var endIso by remember { mutableStateOf(LedgerDate.today().numericLabel()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(s.navReports, style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (bn) "প্রতিটি PDF রপ্তানির আগে English বা বাংলা ভাষা নির্বাচন করুন।"
                    else "Choose English or বাংলা independently before every A4 PDF export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.subtleText
                )
            }
        }

        item {
            MonthSelectorBar(
                yearMonthKey = state.selectedYearMonthKey,
                bengali = bn,
                onPrevious = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) }
            )
        }

        // Featured Signature Report: Exact Student Data Report
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("report_student_data_featured"),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(2.dp, c.gold)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(c.heroStart, c.heroEnd)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c.gold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = Color(0xFF1A1400))
                            }
                            Column {
                                Text(
                                    ReportType.STUDENT_DATA.title(bn),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.gold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    if (bn) "অনুমোদিত A4 ২-কলাম ডিজাইন" else "Signature Approved A4 Design",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Text(
                            ReportType.STUDENT_DATA.subtitle(bn),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = { onRequestPdf(PendingPdfRequest(ReportType.STUDENT_DATA)) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF1A1400)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (bn) "Student Data Report তৈরি করুন" else "Export Student Data Report")
                        }
                    }
                }
            }
        }

        // All 9 additional reports
        val others = ReportType.entries.filter { it != ReportType.STUDENT_DATA }
        items(others, key = { it.key }) { type ->
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    when (type) {
                        ReportType.INDIVIDUAL_STUDENT -> showStudentPicker = true
                        ReportType.PAYMENT_RECEIPT -> showReceiptPicker = true
                        ReportType.CUSTOM_DATE_RANGE -> showDateRange = true
                        else -> onRequestPdf(PendingPdfRequest(type))
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconForReport(type), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(type.title(bn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text(type.subtitle(bn), style = MaterialTheme.typography.bodySmall, color = c.subtleText)
                    }
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.subtleText)
                }
            }
        }
    }

    if (showStudentPicker) {
        AlertDialog(
            onDismissRequest = { showStudentPicker = false },
            title = { Text(if (bn) "শিক্ষার্থী নির্বাচন করুন" else "Select Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.snapshots.isEmpty()) {
                        Text(s.noStudentsYet)
                    } else {
                        state.snapshots.take(20).forEach { snap ->
                            OutlinedButton(
                                onClick = {
                                    showStudentPicker = false
                                    onRequestPdf(PendingPdfRequest(ReportType.INDIVIDUAL_STUDENT, selectedStudent = snap))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${snap.student.fullName} (${snap.student.studentCode})")
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { OutlinedButton(onClick = { showStudentPicker = false }) { Text(s.close) } }
        )
    }

    if (showReceiptPicker) {
        AlertDialog(
            onDismissRequest = { showReceiptPicker = false },
            title = { Text(if (bn) "রসিদ নির্বাচন করুন" else "Select Receipt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.receipts.isEmpty()) {
                        Text(if (bn) "এখনও কোনো পেমেন্ট রসিদ নেই।" else "No payment receipts recorded yet.")
                    } else {
                        state.receipts.take(15).forEach { r ->
                            OutlinedButton(
                                onClick = {
                                    showReceiptPicker = false
                                    onRequestPdf(PendingPdfRequest(ReportType.PAYMENT_RECEIPT, selectedReceipt = r))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${r.receiptNumber} — ${r.studentNameSnapshot}")
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { OutlinedButton(onClick = { showReceiptPicker = false }) { Text(s.close) } }
        )
    }

    if (showDateRange) {
        AlertDialog(
            onDismissRequest = { showDateRange = false },
            title = { Text(if (bn) "তারিখ সীমা নির্বাচন করুন" else "Custom Date Range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(startIso, { startIso = it }, label = { Text("Start (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(endIso, { endIso = it }, label = { Text("End (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDateRange = false
                    onRequestPdf(
                        PendingPdfRequest(
                            type = ReportType.CUSTOM_DATE_RANGE,
                            dateRangeStartIso = startIso.trim(),
                            dateRangeEndIso = endIso.trim()
                        )
                    )
                }) { Text(if (bn) "পরবর্তী" else "Continue") }
            },
            dismissButton = { OutlinedButton(onClick = { showDateRange = false }) { Text(s.cancel) } }
        )
    }
}

private fun iconForReport(type: ReportType): ImageVector = when (type) {
    ReportType.STUDENT_DATA -> Icons.Rounded.Badge
    ReportType.COMPLETE_DIRECTORY -> Icons.Rounded.Group
    ReportType.INDIVIDUAL_STUDENT -> Icons.Rounded.Person
    ReportType.MONTHLY_PAYMENT -> Icons.Rounded.Payments
    ReportType.UNPAID_STUDENTS -> Icons.Rounded.Warning
    ReportType.OUTSTANDING_DUES -> Icons.Rounded.CalendarMonth
    ReportType.PAYMENT_RECEIPT -> Icons.Rounded.ReceiptLong
    ReportType.ATTENDANCE -> Icons.Rounded.Checklist
    ReportType.CLASS_AND_BATCH -> Icons.Rounded.School
    ReportType.CUSTOM_DATE_RANGE -> Icons.Rounded.DateRange
}
