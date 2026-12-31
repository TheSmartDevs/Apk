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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.ReportType
import com.tutionpay.ui.PendingPdfRequest
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.MonthSelectorBar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionDialogShell
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    s.navReports,
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp)
                )
                Text(
                    if (bn) "প্রতিটি PDF রপ্তানির আগে English বা বাংলা ভাষা নির্বাচন করুন।"
                    else "Choose English or বাংলা independently before every A4 PDF export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedText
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

        // Featured Signature Report: Exact Emerald & Gold Student Data Report
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("report_student_data_featured"),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, c.gold.copy(alpha = 0.72f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.heroBrush)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BrandLogoImage(size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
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
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "EN / বাং",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = c.gold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Text(
                            ReportType.STUDENT_DATA.subtitle(bn),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        GradientPrimaryButton(
                            text = if (bn) "Student Data Report তৈরি করুন" else "Export Student Data Report",
                            leadingIcon = TutionIcons.FilePdf,
                            useGold = true,
                            height = 50.dp,
                            onClick = { onRequestPdf(PendingPdfRequest(ReportType.STUDENT_DATA)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // All 9 additional reports with uniform PremiumIconBadges
        val others = ReportType.entries.filter { it != ReportType.STUDENT_DATA }
        items(others, key = { it.key }) { type ->
            val (tint, soft) = accentForReport(type)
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
                    PremiumIconBadge(
                        icon = iconForReport(type),
                        tint = tint,
                        containerStart = soft,
                        size = 44.dp,
                        cornerRadius = 14.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(type.title(bn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(type.subtitle(bn), style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                    }
                    Icon(TutionIcons.ChevronRight, contentDescription = null, tint = c.mutedText, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showStudentPicker) {
        TutionDialogShell(onDismissRequest = { showStudentPicker = false }) {
            Text(if (bn) "শিক্ষার্থী নির্বাচন করুন" else "Select Student", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            if (state.snapshots.isEmpty()) {
                Text(s.noStudentsYet, color = c.mutedText, style = MaterialTheme.typography.bodySmall)
            } else {
                state.snapshots.take(12).forEach { snap ->
                    TutionOutlineButton(
                        text = "${snap.student.fullName} (${snap.student.studentCode})",
                        height = 46.dp,
                        onClick = {
                            showStudentPicker = false
                            onRequestPdf(PendingPdfRequest(ReportType.INDIVIDUAL_STUDENT, selectedStudent = snap))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showStudentPicker = false }) { Text(s.close, color = c.mutedText) }
            }
        }
    }

    if (showReceiptPicker) {
        TutionDialogShell(onDismissRequest = { showReceiptPicker = false }) {
            Text(if (bn) "রসিদ নির্বাচন করুন" else "Select Receipt", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            if (state.receipts.isEmpty()) {
                Text(if (bn) "এখনও কোনো পেমেন্ট রসিদ নেই।" else "No payment receipts recorded yet.", color = c.mutedText, style = MaterialTheme.typography.bodySmall)
            } else {
                state.receipts.take(10).forEach { r ->
                    TutionOutlineButton(
                        text = "${r.receiptNumber} — ${r.studentNameSnapshot}",
                        height = 46.dp,
                        onClick = {
                            showReceiptPicker = false
                            onRequestPdf(PendingPdfRequest(ReportType.PAYMENT_RECEIPT, selectedReceipt = r))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showReceiptPicker = false }) { Text(s.close, color = c.mutedText) }
            }
        }
    }

    if (showDateRange) {
        TutionDialogShell(onDismissRequest = { showDateRange = false }) {
            Text(if (bn) "তারিখ সীমা নির্বাচন করুন" else "Custom Date Range", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            TutionTextField(startIso, { startIso = it }, label = "Start (YYYY-MM-DD)", modifier = Modifier.fillMaxWidth())
            TutionTextField(endIso, { endIso = it }, label = "End (YYYY-MM-DD)", modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showDateRange = false }) { Text(s.cancel, color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "পরবর্তী" else "Continue",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        showDateRange = false
                        onRequestPdf(
                            PendingPdfRequest(
                                type = ReportType.CUSTOM_DATE_RANGE,
                                dateRangeStartIso = startIso.trim(),
                                dateRangeEndIso = endIso.trim()
                            )
                        )
                    }
                )
            }
        }
    }
}

private fun iconForReport(type: ReportType): ImageVector = when (type) {
    ReportType.STUDENT_DATA -> TutionIcons.Award
    ReportType.COMPLETE_DIRECTORY -> TutionIcons.Students
    ReportType.INDIVIDUAL_STUDENT -> TutionIcons.User
    ReportType.MONTHLY_PAYMENT -> TutionIcons.Wallet
    ReportType.UNPAID_STUDENTS -> TutionIcons.AlertTriangle
    ReportType.OUTSTANDING_DUES -> TutionIcons.Calendar
    ReportType.PAYMENT_RECEIPT -> TutionIcons.Receipt
    ReportType.ATTENDANCE -> TutionIcons.Checklist
    ReportType.CLASS_AND_BATCH -> TutionIcons.GraduationCap
    ReportType.CUSTOM_DATE_RANGE -> TutionIcons.History
}

@Composable
private fun accentForReport(type: ReportType): Pair<Color, Color> {
    val c = TutionTheme.colors
    return when (type) {
        ReportType.COMPLETE_DIRECTORY -> c.upcoming to c.upcomingSoft
        ReportType.INDIVIDUAL_STUDENT -> c.teal to c.tealSoft
        ReportType.MONTHLY_PAYMENT -> c.paid to c.paidSoft
        ReportType.UNPAID_STUDENTS -> c.due to c.dueSoft
        ReportType.OUTSTANDING_DUES -> c.partial to c.partialSoft
        ReportType.PAYMENT_RECEIPT -> (if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary) to c.emeraldContainer
        ReportType.ATTENDANCE -> c.upcoming to c.upcomingSoft
        ReportType.CLASS_AND_BATCH -> c.violet to c.violetSoft
        ReportType.CUSTOM_DATE_RANGE -> c.goldText to c.goldContainer
        else -> (if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary) to c.emeraldContainer
    }
}
