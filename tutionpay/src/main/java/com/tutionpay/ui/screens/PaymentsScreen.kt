package com.tutionpay.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.TutionUiState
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
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun PaymentsScreen(
    state: TutionUiState,
    initialTab: Int = 0,
    initialPayStudentId: Long? = null,
    onShiftMonth: (Int) -> Unit,
    onRecordPayment: (studentId: Long, yearMonthKey: Int, amount: Long, dateIso: String, method: PaymentMethod, isAdvance: Boolean, note: String) -> Unit,
    onReversePayment: (txId: Long, reason: String) -> Unit,
    onWaiveMonth: (StudentMonthlySnapshot, String) -> Unit,
    onPrintReceipt: (PaymentReceiptEntity) -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val cur = state.preferences.currencySymbol
    val curMonth = state.dashboard.currentMonth
    val prevMonth = state.dashboard.previousMonth

    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var payDialogStudent by remember(initialPayStudentId) {
        mutableStateOf(initialPayStudentId?.let { id -> state.snapshots.firstOrNull { it.student.id == id } })
    }
    var reverseTarget by remember { mutableStateOf<PaymentTransactionEntity?>(null) }
    var reverseReason by remember { mutableStateOf("") }

    val activeSnapshots = remember(state.snapshots) {
        state.snapshots.filter { it.student.lifecycleStatus != "archived" }
    }
    val studentMap = remember(state.students) { state.students.associateBy { it.id } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeSnapshots.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { payDialogStudent = activeSnapshots.firstOrNull { it.balanceDue > 0 } ?: activeSnapshots.first() },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = c.heroStart,
                    contentColor = c.gold,
                    modifier = Modifier.padding(bottom = 86.dp).testTag("fab_record_payment")
                ) {
                    Icon(TutionIcons.Plus, contentDescription = s.recordPayment, modifier = Modifier.size(24.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()
        ) {
            Text(
                s.navPayments,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )

            MonthSelectorBar(
                yearMonthKey = state.selectedYearMonthKey,
                bengali = bn,
                onPrevious = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Monthly KPI summary cards with top accent bar & tabular numerals
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoneyMiniCard(s.expectedFees, formatCurrency(curMonth.expectedTotal, cur, bn), if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MoneyMiniCard(s.collected, formatCurrency(curMonth.collectedTotal, cur, bn), c.paid, Modifier.weight(1f))
                MoneyMiniCard(s.due, formatCurrency(curMonth.remainingDue, cur, bn), c.due, Modifier.weight(1f))
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedLinearBar(
                    progress = curMonth.collectionPercent / 100f,
                    height = 7.dp,
                    brush = c.goldProgressBrush
                )
                val diff = curMonth.collectedTotal - prevMonth.collectedTotal
                Text(
                    text = if (bn) {
                        "গত মাসের তুলনায়: ${if (diff >= 0) "+" else ""}${formatCurrency(diff, cur, true)}  •  আদায় ${LedgerDate.toBengaliDigits("${curMonth.collectionPercent}%")}"
                    } else {
                        "vs ${LedgerDate.shortMonthYearFromKey(prevMonth.yearMonthKey)}: ${if (diff >= 0) "+" else ""}${formatCurrency(diff, cur, false)}  •  ${curMonth.collectionPercent}% collected"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = c.mutedText
                )
            }

            PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (bn) "সংগ্রহ তালিকা" else "Collection", style = MaterialTheme.typography.labelLarge) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (bn) "ইতিহাস" else "History", style = MaterialTheme.typography.labelLarge) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (bn) "রসিদ" else "Receipts", style = MaterialTheme.typography.labelLarge) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (activeSnapshots.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    TutionIcons.Wallet,
                                    s.noStudentsYet,
                                    if (bn) "শিক্ষার্থী যোগ করার পর এখানে মাসিক ফি দেখা যাবে।" else "Add students to begin monthly tuition tracking."
                                )
                            }
                        } else {
                            items(activeSnapshots, key = { it.student.id }) { snap ->
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        PersonAvatar(snap.student.fullName, snap.student.photoPath, size = 48.dp, seed = snap.student.studentCode)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(snap.student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${if (bn) "ফি" else "Fee"}: ${formatCurrency(snap.expectedFee, cur, bn)}  •  ${if (bn) "পরিশোধ" else "Paid"}: ${formatCurrency(snap.paidAmount, cur, bn)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = c.mutedText
                                            )
                                            StatusBadge(snap.status, bn)
                                        }
                                        GradientPrimaryButton(
                                            text = if (bn) "পেমেন্ট" else "Pay",
                                            height = 42.dp,
                                            cornerRadius = 13.dp,
                                            onClick = { payDialogStudent = snap }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val monthPayments = state.payments.sortedByDescending { it.paymentDateIso }
                        if (monthPayments.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    TutionIcons.Banknote,
                                    s.noPaymentsYet,
                                    if (bn) "প্রথম পেমেন্ট নিবন্ধন করলে এখানে দেখা যাবে।" else "Recorded payments and audit reversals appear here."
                                )
                            }
                        } else {
                            items(monthPayments, key = { it.id }) { tx ->
                                val st = studentMap[tx.studentId]
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            PremiumIconBadge(
                                                icon = if (tx.isReversed) TutionIcons.Undo else TutionIcons.Banknote,
                                                tint = if (tx.isReversed) c.due else c.paid,
                                                containerStart = if (tx.isReversed) c.dueSoft else c.paidSoft,
                                                size = 42.dp,
                                                cornerRadius = 13.dp
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(st?.fullName ?: "Student #${tx.studentId}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${LedgerDate.monthYearFromKey(tx.yearMonthKey, bn)} • ${PaymentMethod.fromKey(tx.method).label(bn)} • ${tx.receiptNumber}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.mutedText
                                                )
                                                if (tx.isReversed) {
                                                    Text(
                                                        "${if (bn) "বাতিল" else "REVERSED"}: ${tx.reversedReason}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = c.due,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatCurrency(tx.amount, cur, bn),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (tx.isReversed) c.mutedText else c.paid,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (!tx.isReversed) {
                                                IconButton(onClick = { reverseTarget = tx; reverseReason = "" }) {
                                                    Icon(TutionIcons.Undo, contentDescription = "Reverse payment", tint = c.due, modifier = Modifier.size(19.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (state.receipts.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    TutionIcons.Receipt,
                                    if (bn) "কোনো রসিদ নেই" else "No receipts yet",
                                    if (bn) "পেমেন্ট নিবন্ধন করলেই স্বয়ংক্রিয়ভাবে রসিদ তৈরি হয়।" else "A printable receipt is generated automatically for every payment."
                                )
                            }
                        } else {
                            items(state.receipts, key = { it.id }) { receipt ->
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            PremiumIconBadge(
                                                icon = TutionIcons.Receipt,
                                                tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                                                containerStart = c.emeraldContainer,
                                                size = 42.dp,
                                                cornerRadius = 13.dp
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(receipt.receiptNumber, style = MaterialTheme.typography.titleSmall, color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                                                Text(
                                                    "${receipt.studentNameSnapshot} • ${LedgerDate.monthYearFromKey(receipt.yearMonthKey, bn)}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    "${formatCurrency(receipt.amountReceived, cur, bn)} • ${PaymentMethod.fromKey(receipt.method).label(bn)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    color = c.mutedText
                                                )
                                            }
                                        }
                                        TutionOutlineButton(
                                            text = "PDF",
                                            leadingIcon = TutionIcons.FilePdf,
                                            height = 42.dp,
                                            onClick = { onPrintReceipt(receipt) }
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

    payDialogStudent?.let { initialSnap ->
        RecordPaymentDialog(
            snapshots = activeSnapshots,
            initialSnapshot = initialSnap,
            yearMonthKey = state.selectedYearMonthKey,
            currency = cur,
            bn = bn,
            onDismiss = { payDialogStudent = null },
            onWaive = { snap, reason ->
                onWaiveMonth(snap, reason)
                payDialogStudent = null
            },
            onConfirm = { studentId, ym, amount, dateIso, method, isAdvance, note ->
                onRecordPayment(studentId, ym, amount, dateIso, method, isAdvance, note)
                payDialogStudent = null
            }
        )
    }

    reverseTarget?.let { tx ->
        TutionDialogShell(onDismissRequest = { reverseTarget = null }) {
            Text(
                if (bn) "পেমেন্ট বাতিল (অডিটসহ)" else "Reverse Payment (Audit Trail)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
                if (bn) "এই লেনদেনটি মুছে না ফেলে বাতিল হিসেবে চিহ্নিত করা হবে।" else "Instead of deleting financial history, this payment is marked reversed.",
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedText
            )
            TutionTextField(
                value = reverseReason,
                onValueChange = { reverseReason = it },
                label = if (bn) "কারণ" else "Reason for reversal",
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { reverseTarget = null }) { Text(s.cancel, color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "বাতিল নিশ্চিত" else "Confirm Reversal",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        onReversePayment(tx.id, reverseReason)
                        reverseTarget = null
                    }
                )
            }
        }
    }
}

@Composable
private fun RecordPaymentDialog(
    snapshots: List<StudentMonthlySnapshot>,
    initialSnapshot: StudentMonthlySnapshot,
    yearMonthKey: Int,
    currency: String,
    bn: Boolean,
    onDismiss: () -> Unit,
    onWaive: (StudentMonthlySnapshot, String) -> Unit,
    onConfirm: (Long, Int, Long, String, PaymentMethod, Boolean, String) -> Unit
) {
    val c = TutionTheme.colors
    var selectedSnap by remember { mutableStateOf(initialSnapshot) }
    var amountText by remember(selectedSnap) {
        mutableStateOf(
            (selectedSnap.balanceDue.takeIf { it > 0L } ?: selectedSnap.expectedFee).takeIf { it > 0L }?.toString().orEmpty()
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.fromKey(selectedSnap.student.preferredMethod)) }
    var dateIso by remember { mutableStateOf(LedgerDate.today().numericLabel()) }
    var isAdvance by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    TutionDialogShell(onDismissRequest = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PremiumIconBadge(
                icon = TutionIcons.Wallet,
                tint = c.paid,
                containerStart = c.paidSoft,
                size = 46.dp,
                cornerRadius = 15.dp
            )
            Column {
                Text(
                    if (bn) "টিউশন পেমেন্ট নিবন্ধন" else "Record Tuition Payment",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    "${selectedSnap.student.fullName} • ${LedgerDate.monthYearFromKey(yearMonthKey, bn)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
                )
            }
        }

        if (snapshots.size > 1) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                snapshots.forEach { snap ->
                    TutionFilterChip(
                        label = snap.student.fullName.substringBefore(" "),
                        selected = snap.student.id == selectedSnap.student.id,
                        onClick = { selectedSnap = snap }
                    )
                }
            }
        }

        Text(
            "${if (bn) "বকেয়া" else "Balance Due"}: ${formatCurrency(selectedSnap.balanceDue, currency, bn)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = c.mutedText
        )
        TutionTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit) },
            label = if (bn) "পরিমাণ ($currency)" else "Amount ($currency)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaymentMethod.entries.forEach { pm ->
                TutionFilterChip(pm.label(bn), method == pm, { method = pm })
            }
        }
        TutionTextField(
            value = dateIso,
            onValueChange = { dateIso = it },
            label = if (bn) "তারিখ (YYYY-MM-DD)" else "Date (YYYY-MM-DD)",
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (bn) "অগ্রিম পেমেন্ট" else "Mark as Advance Payment", style = MaterialTheme.typography.bodySmall)
            Switch(checked = isAdvance, onCheckedChange = { isAdvance = it })
        }
        TutionTextField(
            value = note,
            onValueChange = { note = it },
            label = if (bn) "নোট (ঐচ্ছিক)" else "Note (optional)",
            modifier = Modifier.fillMaxWidth()
        )
        TutionOutlineButton(
            text = if (bn) "এই মাসের ফি মওকুফ করুন" else "Waive Fee for This Month",
            height = 44.dp,
            onClick = { onWaive(selectedSnap, note.ifBlank { "Fee waived" }) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDismiss) { Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText) }
            Spacer(Modifier.width(8.dp))
            GradientPrimaryButton(
                text = if (bn) "নিশ্চিত করুন" else "Save Payment",
                height = 48.dp,
                cornerRadius = 999.dp,
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L) {
                        onConfirm(selectedSnap.student.id, yearMonthKey, amt, dateIso.trim().ifBlank { LedgerDate.today().numericLabel() }, method, isAdvance, note)
                    }
                },
                testTag = "payment_confirm_button"
            )
        }
    }
}

@Composable
private fun MoneyMiniCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    SoftCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.5f), color)))
            )
            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), color = TutionTheme.colors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = color, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}
