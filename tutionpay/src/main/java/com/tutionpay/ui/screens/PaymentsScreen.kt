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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.EmptyStatePanel
import com.tutionpay.ui.components.MonthSelectorBar
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.StatusBadge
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
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(bottom = 84.dp).testTag("fab_record_payment")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = s.recordPayment)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()
        ) {
            Text(
                s.navPayments,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            MonthSelectorBar(
                yearMonthKey = state.selectedYearMonthKey,
                bengali = bn,
                onPrevious = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Monthly KPI summary
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoneyMiniCard(s.expectedFees, formatCurrency(curMonth.expectedTotal, cur, bn), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MoneyMiniCard(s.collected, formatCurrency(curMonth.collectedTotal, cur, bn), c.paid, Modifier.weight(1f))
                MoneyMiniCard(s.due, formatCurrency(curMonth.remainingDue, cur, bn), c.due, Modifier.weight(1f))
            }
            val diff = curMonth.collectedTotal - prevMonth.collectedTotal
            Text(
                text = if (bn) {
                    "গত মাসের তুলনায়: ${if (diff >= 0) "+" else ""}${formatCurrency(diff, cur, true)}  •  আদায় ${LedgerDate.toBengaliDigits("${curMonth.collectionPercent}%")}"
                } else {
                    "vs ${LedgerDate.shortMonthYearFromKey(prevMonth.yearMonthKey)}: ${if (diff >= 0) "+" else ""}${formatCurrency(diff, cur, false)}  •  ${curMonth.collectionPercent}% collected"
                },
                style = MaterialTheme.typography.labelSmall,
                color = c.subtleText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (bn) "সংগ্রহ তালিকা" else "Collection") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (bn) "ইতিহাস" else "History") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (bn) "রসিদ" else "Receipts") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (activeSnapshots.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.Payments, s.noStudentsYet, if (bn) "শিক্ষার্থী যোগ করার পর এখানে মাসিক ফি দেখা যাবে।" else "Add students to begin monthly tuition tracking.") }
                        } else {
                            items(activeSnapshots, key = { it.student.id }) { snap ->
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PersonAvatar(snap.student.fullName, snap.student.photoPath, size = 46.dp, seed = snap.student.studentCode)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(snap.student.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            Text(
                                                "${if (bn) "ফি" else "Fee"}: ${formatCurrency(snap.expectedFee, cur, bn)}  •  ${if (bn) "পরিশোধ" else "Paid"}: ${formatCurrency(snap.paidAmount, cur, bn)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.subtleText
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            StatusBadge(snap.status, bn)
                                        }
                                        Button(
                                            onClick = { payDialogStudent = snap },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(if (bn) "পেমেন্ট" else "Pay")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val monthPayments = state.payments.sortedByDescending { it.paymentDateIso }
                        if (monthPayments.isEmpty()) {
                            item { EmptyStatePanel(Icons.Rounded.Payments, s.noPaymentsYet, if (bn) "প্রথম পেমেন্ট নিবন্ধন করলে এখানে দেখা যাবে।" else "Recorded payments and audit reversals appear here.") }
                        } else {
                            items(monthPayments, key = { it.id }) { tx ->
                                val st = studentMap[tx.studentId]
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st?.fullName ?: "Student #${tx.studentId}", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${LedgerDate.monthYearFromKey(tx.yearMonthKey, bn)} • ${PaymentMethod.fromKey(tx.method).label(bn)} • ${tx.receiptNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.subtleText
                                            )
                                            if (tx.isReversed) {
                                                Text(
                                                    "${if (bn) "বাতিল" else "REVERSED"}: ${tx.reversedReason}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatCurrency(tx.amount, cur, bn),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (tx.isReversed) c.subtleText else c.paid,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (!tx.isReversed) {
                                                IconButton(onClick = { reverseTarget = tx; reverseReason = "" }) {
                                                    Icon(Icons.Rounded.Undo, contentDescription = "Reverse payment", tint = MaterialTheme.colorScheme.error)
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
                            item { EmptyStatePanel(Icons.Rounded.ReceiptLong, if (bn) "কোনো রসিদ নেই" else "No receipts yet", if (bn) "পেমেন্ট নিবন্ধন করলেই স্বয়ংক্রিয়ভাবে রসিদ তৈরি হয়।" else "A printable receipt is generated automatically for every payment.") }
                        } else {
                            items(state.receipts, key = { it.id }) { receipt ->
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(receipt.receiptNumber, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                "${receipt.studentNameSnapshot} • ${LedgerDate.monthYearFromKey(receipt.yearMonthKey, bn)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                "${formatCurrency(receipt.amountReceived, cur, bn)} • ${PaymentMethod.fromKey(receipt.method).label(bn)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.subtleText
                                            )
                                        }
                                        OutlinedButton(onClick = { onPrintReceipt(receipt) }) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF")
                                        }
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
        AlertDialog(
            onDismissRequest = { reverseTarget = null },
            title = { Text(if (bn) "পেমেন্ট বাতিল (অডিটসহ)" else "Reverse Payment (Audit Trail)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (bn) "এই লেনদেনটি মুছে না ফেলে বাতিল হিসেবে চিহ্নিত করা হবে।" else "Instead of deleting financial history, this payment is marked reversed.")
                    OutlinedTextField(
                        value = reverseReason,
                        onValueChange = { reverseReason = it },
                        label = { Text(if (bn) "কারণ" else "Reason for reversal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReversePayment(tx.id, reverseReason)
                    reverseTarget = null
                }) { Text(if (bn) "বাতিল নিশ্চিত" else "Confirm Reversal") }
            },
            dismissButton = { OutlinedButton(onClick = { reverseTarget = null }) { Text(s.cancel) } }
        )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (bn) "টিউশন পেমেন্ট নিবন্ধন" else "Record Tuition Payment", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Quick student selector chips if multiple
                if (snapshots.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        snapshots.forEach { snap ->
                            FilterChip(
                                selected = snap.student.id == selectedSnap.student.id,
                                onClick = { selectedSnap = snap },
                                label = { Text(snap.student.fullName.substringBefore(" ")) }
                            )
                        }
                    }
                }
                Text(
                    "${selectedSnap.student.fullName} • ${LedgerDate.monthYearFromKey(yearMonthKey, bn)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${if (bn) "বকেয়া" else "Balance Due"}: ${formatCurrency(selectedSnap.balanceDue, currency, bn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TutionTheme.colors.subtleText
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text(if (bn) "পরিমাণ ($currency)" else "Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.label(bn)) })
                    }
                }
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text(if (bn) "তারিখ (YYYY-MM-DD)" else "Date (YYYY-MM-DD)") },
                    singleLine = true,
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
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (bn) "নোট (ঐচ্ছিক)" else "Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onWaive(selectedSnap, note.ifBlank { "Fee waived" }) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "এই মাসের ফি মওকুফ করুন" else "Waive Fee for This Month")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L) {
                        onConfirm(selectedSnap.student.id, yearMonthKey, amt, dateIso.trim().ifBlank { LedgerDate.today().numericLabel() }, method, isAdvance, note)
                    }
                },
                modifier = Modifier.testTag("payment_confirm_button")
            ) {
                Text(if (bn) "নিশ্চিত করুন" else "Save Payment")
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(if (bn) "বাতিল" else "Cancel") } }
    )
}

@Composable
private fun MoneyMiniCard(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    SoftCard(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TutionTheme.colors.subtleText, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}
