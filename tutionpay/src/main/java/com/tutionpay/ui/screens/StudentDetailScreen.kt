package com.tutionpay.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.domain.AttendanceStatus
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.StudentLifecycleStatus
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.SquircleTopButton
import com.tutionpay.ui.components.StatusBadge
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    state: TutionUiState,
    studentId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRecordPayment: () -> Unit,
    onGeneratePdf: (StudentMonthlySnapshot) -> Unit,
    onOpenReceipt: (PaymentReceiptEntity) -> Unit,
    onSetLifecycle: (StudentLifecycleStatus) -> Unit
) {
    val context = LocalContext.current
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val cur = state.preferences.currencySymbol
    val snap = state.snapshots.firstOrNull { it.student.id == studentId }

    if (snap == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Student") },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } }
                )
            }
        ) { p ->
            Column(Modifier.padding(p).padding(24.dp)) { Text("Student not found.") }
        }
        return
    }

    val st = snap.student
    val lifecycle = StudentLifecycleStatus.fromKey(st.lifecycleStatus)
    val studentPayments = state.payments.filter { it.studentId == studentId }.sortedByDescending { it.paymentDateIso }
    val studentReceipts = state.receipts.filter { it.studentId == studentId }
    val studentAttendance = state.attendance.filter { it.studentId == studentId }.sortedByDescending { it.dateIso }

    var tab by remember { mutableIntStateOf(0) }
    val tabs = if (bn) listOf("সারসংক্ষেপ", "একাডেমিক", "পেমেন্ট", "সময়সূচি", "উপস্থিতি", "নোট")
    else listOf("Overview", "Academic", "Payments", "Schedule", "Attendance", "Notes")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(st.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                actions = {
                    IconButton(onClick = onEdit) { Icon(TutionIcons.Edit, contentDescription = s.edit) }
                    IconButton(onClick = { onGeneratePdf(snap) }) { Icon(TutionIcons.FilePdf, contentDescription = "Student PDF") }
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
            // Signature Emerald & Gold Student Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, c.gold.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.heroBrush)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            PersonAvatar(st.fullName, st.photoPath, size = 70.dp, borderColor = c.gold, seed = st.studentCode)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(st.fullName, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(st.studentCode, st.classLevel, st.primarySubject).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusBadge(snap.status, bn)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GradientPrimaryButton(
                                text = if (bn) "পেমেন্ট নিন" else "Record Pay",
                                leadingIcon = TutionIcons.Wallet,
                                useGold = true,
                                onClick = onRecordPayment,
                                height = 48.dp,
                                cornerRadius = 15.dp,
                                modifier = Modifier.weight(1f)
                            )
                            if (st.phone.isNotBlank() || st.guardianPhone.isNotBlank()) {
                                val target = st.phone.ifBlank { st.guardianPhone }
                                SquircleTopButton(
                                    icon = TutionIcons.Phone,
                                    contentDescription = "Call",
                                    onDarkSurface = true,
                                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target"))) } }
                                )
                                SquircleTopButton(
                                    icon = TutionIcons.Message,
                                    contentDescription = "SMS",
                                    onDarkSurface = true,
                                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$target"))) } }
                                )
                            }
                            SquircleTopButton(
                                icon = TutionIcons.FilePdf,
                                contentDescription = "PDF Report",
                                onDarkSurface = true,
                                tint = c.gold,
                                onClick = { onGeneratePdf(snap) }
                            )
                        }
                    }
                }
            }

            // Lifecycle Action Controls
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TutionOutlineButton(
                        text = if (lifecycle == StudentLifecycleStatus.ACTIVE) (if (bn) "নিষ্ক্রিয় করুন" else "Mark Inactive") else (if (bn) "সক্রিয় করুন" else "Activate"),
                        height = 46.dp,
                        onClick = {
                            val next = if (lifecycle == StudentLifecycleStatus.ACTIVE) StudentLifecycleStatus.INACTIVE else StudentLifecycleStatus.ACTIVE
                            onSetLifecycle(next)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TutionOutlineButton(
                        text = if (lifecycle == StudentLifecycleStatus.ARCHIVED) (if (bn) "পুনরুদ্ধার" else "Restore") else (if (bn) "আর্কাইভ" else "Archive"),
                        leadingIcon = if (lifecycle == StudentLifecycleStatus.ARCHIVED) TutionIcons.Restore else TutionIcons.Archive,
                        height = 46.dp,
                        onClick = {
                            val next = if (lifecycle == StudentLifecycleStatus.ARCHIVED) StudentLifecycleStatus.ACTIVE else StudentLifecycleStatus.ARCHIVED
                            onSetLifecycle(next)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Non-deprecated PrimaryScrollableTabRow
            item {
                PrimaryScrollableTabRow(
                    selectedTabIndex = tab,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            when (tab) {
                0 -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailRow(if (bn) "মাসিক ফি" else "Monthly Fee", formatCurrency(st.monthlyFee, cur, bn), tabular = true)
                            DetailRow(if (bn) "চলতি মাসের পরিশোধ" else "Paid This Month", formatCurrency(snap.paidAmount, cur, bn), c.paid, true)
                            DetailRow(if (bn) "চলতি বকেয়া" else "Balance Due", formatCurrency(snap.balanceDue, cur, bn), if (snap.balanceDue > 0) c.due else c.paid, true)
                            DetailRow(if (bn) "মোট পরিশোধ (সর্বকাল)" else "Total Paid (All Time)", formatCurrency(snap.allTimePaid, cur, bn), tabular = true)
                            DetailRow(if (bn) "মোট বকেয়া (সর্বকাল)" else "All-Time Outstanding", formatCurrency(snap.allTimeOutstanding, cur, bn), tabular = true)
                            DetailRow(if (bn) "ফোন" else "Phone", PhoneUtils.formatDisplay(st.phone).ifBlank { "—" })
                            DetailRow(if (bn) "অভিভাবকের ফোন" else "Guardian Phone", PhoneUtils.formatDisplay(st.guardianPhone).ifBlank { "—" })
                            DetailRow(if (bn) "ভর্তির তারিখ" else "Admission Date", LedgerDate.parseIso(st.admissionDateIso)?.localizedFullLabel(bn) ?: st.admissionDateIso)
                        }
                    }
                }
                1 -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailRow(if (bn) "শ্রেণি" else "Class", st.classLevel.ifBlank { "—" })
                            DetailRow(if (bn) "সেকশন" else "Section", st.section.ifBlank { "—" })
                            DetailRow(if (bn) "বিভাগ" else "Group", st.academicGroup.ifBlank { "—" })
                            DetailRow(if (bn) "প্রধান বিষয়" else "Primary Subject", st.primarySubject.ifBlank { "—" })
                            DetailRow(if (bn) "অতিরিক্ত বিষয়" else "Additional Subjects", st.additionalSubjects.ifBlank { "—" })
                            DetailRow(if (bn) "স্কুল / কলেজ" else "Institution", st.institution.ifBlank { "—" })
                            DetailRow(if (bn) "সেশন" else "Session", st.sessionYear.ifBlank { "—" })
                            DetailRow(if (bn) "জন্ম তারিখ" else "Date of Birth", st.dateOfBirthIso.ifBlank { "—" })
                            DetailRow(if (bn) "ঠিকানা" else "Address", st.address.ifBlank { "—" })
                        }
                    }
                }
                2 -> {
                    if (studentPayments.isEmpty()) {
                        item { Text(s.noPaymentsYet, color = c.mutedText, modifier = Modifier.padding(8.dp)) }
                    } else {
                        items(studentPayments, key = { it.id }) { tx ->
                            val receipt = studentReceipts.firstOrNull { it.transactionId == tx.id }
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        PremiumIconBadge(
                                            icon = TutionIcons.Receipt,
                                            tint = if (tx.isReversed) c.due else c.paid,
                                            containerStart = if (tx.isReversed) c.dueSoft else c.paidSoft,
                                            size = 40.dp,
                                            cornerRadius = 12.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                "${LedgerDate.monthYearFromKey(tx.yearMonthKey, bn)} • ${PaymentMethod.fromKey(tx.method).label(bn)}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                "${tx.receiptNumber} • ${tx.paymentDateIso}${if (tx.isReversed) " (REVERSED)" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (tx.isReversed) c.due else c.mutedText
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatCurrency(tx.amount, cur, bn),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (tx.isReversed) c.mutedText else c.paid,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        if (receipt != null) {
                                            IconButton(onClick = { onOpenReceipt(receipt) }) {
                                                Icon(TutionIcons.FilePdf, contentDescription = "View Receipt", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailRow(if (bn) "ব্যাচ নাম" else "Batch Name", st.batchNameSnapshot.ifBlank { snap.batch?.name ?: "—" })
                            DetailRow(
                                if (bn) "ব্যাচ সময়" else "Batch Time",
                                BatchTimeValue.displayRangeString(
                                    st.batchTimeSnapshot.ifBlank {
                                        snap.batch?.let { BatchTimeValue.formatRange(it.startTime, it.endTime, false) }.orEmpty()
                                    },
                                    bn
                                ).ifBlank { "—" }
                            )
                            DetailRow(if (bn) "সময়সূচি" else "Schedule Days", st.batchScheduleSnapshot.ifBlank { "—" })
                            DetailRow(if (bn) "বকেয়ার দিন" else "Monthly Due Day", st.dueDayOfMonth.toString(), tabular = true)
                        }
                    }
                }
                4 -> {
                    val present = studentAttendance.count { it.status == AttendanceStatus.PRESENT.key }
                    val absent = studentAttendance.count { it.status == AttendanceStatus.ABSENT.key }
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(present.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"), color = c.paid)
                                    Text(if (bn) "উপস্থিত" else "Present", style = MaterialTheme.typography.labelSmall, color = c.mutedText)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(absent.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"), color = c.due)
                                    Text(if (bn) "অনুপস্থিত" else "Absent", style = MaterialTheme.typography.labelSmall, color = c.mutedText)
                                }
                            }
                        }
                    }
                    items(studentAttendance, key = { it.id }) { a ->
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(LedgerDate.parseIso(a.dateIso)?.localizedFullLabel(bn) ?: a.dateIso, style = MaterialTheme.typography.titleSmall)
                                    Text(a.subject, style = MaterialTheme.typography.labelSmall, color = c.mutedText)
                                }
                                Text(AttendanceStatus.fromKey(a.status).label(bn), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                5 -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (bn) "শিক্ষকের নোট" else "Student Notes", style = MaterialTheme.typography.titleSmall)
                            Text(st.personalNotes.ifBlank { if (bn) "কোনো নোট নেই।" else "No notes saved yet." }, color = c.mutedText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface, tabular: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.mutedText)
        Text(
            value,
            style = if (tabular) MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum") else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}
