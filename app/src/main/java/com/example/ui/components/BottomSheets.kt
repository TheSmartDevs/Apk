package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTransaction
import com.example.domain.PaymentType
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily

/**
 * Intuitive bottom sheet for marking or editing a single teaching day.
 * Shows live cross-month cycle impact preview before saving.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceEntrySheet(
    teacher: Teacher,
    summary: TeacherFinancialSummary?,
    initialDate: LedgerDate,
    existingRecord: AttendanceRecord?,
    onSave: (AttendanceRecord) -> Unit,
    onDelete: ((AttendanceRecord) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDate by remember(initialDate, existingRecord) {
        mutableStateOf(existingRecord?.date ?: initialDate)
    }
    var selectedSubject by remember(teacher, existingRecord) {
        mutableStateOf(existingRecord?.subject?.ifBlank { null } ?: teacher.subjects.firstOrNull() ?: "General")
    }
    var customSubject by remember { mutableStateOf("") }
    var attendanceStatus by remember(existingRecord) {
        mutableStateOf(existingRecord?.attendanceStatus ?: AttendanceStatus.PRESENT)
    }
    var completionStatus by remember(existingRecord) {
        mutableStateOf(existingRecord?.completionStatus ?: CompletionStatus.COMPLETED)
    }
    var countsTowardCycle by remember(existingRecord) {
        mutableStateOf(existingRecord?.countsTowardCycle ?: true)
    }
    var dayWeight by remember(existingRecord) {
        mutableDoubleStateOf(existingRecord?.dayWeight ?: 1.0)
    }
    var notes by remember(existingRecord) {
        mutableStateOf(existingRecord?.notes ?: "")
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val effectiveCredit = if (countsTowardCycle && attendanceStatus.eligibleByDefault) dayWeight else 0.0
    val previousCredit = existingRecord?.effectiveDays ?: 0.0
    val projectedTotal = ((summary?.totalEligibleDays ?: 0.0) - previousCredit + effectiveCredit).coerceAtLeast(0.0)
    val reqDays = teacher.effectiveRequiredDays
    val projectedCarry = projectedTotal % reqDays
    val projectedCycles = (projectedTotal / reqDays).toInt()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherAvatar(teacher = teacher, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingRecord == null) "Mark Teaching Day" else "Edit Teaching Record",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = teacher.displayTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }

            // Date Stepper
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${LedgerDate.dayOfWeekShort(selectedDate.isoDayOfWeek)}, ${selectedDate.fullLabel()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }

            // Subject Selector
            Text("Subject", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val subjects = (teacher.subjects + listOfNotNull(selectedSubject.takeIf { it.isNotBlank() })).distinct()
                    .ifEmpty { listOf("General") }
                subjects.forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj && customSubject.isBlank(),
                        onClick = {
                            selectedSubject = subj
                            customSubject = ""
                        },
                        label = { Text(subj) }
                    )
                }
            }
            if (teacher.subjects.isEmpty()) {
                OutlinedTextField(
                    value = customSubject,
                    onValueChange = { customSubject = it },
                    label = { Text("Custom Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                )
            }

            // Attendance Status
            Text("Attendance Status", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AttendanceStatus.entries.forEach { status ->
                    FilterChip(
                        selected = attendanceStatus == status,
                        onClick = {
                            attendanceStatus = status
                            if (!status.eligibleByDefault) {
                                countsTowardCycle = false
                                dayWeight = 0.0
                                completionStatus = CompletionStatus.INCOMPLETE
                            } else {
                                countsTowardCycle = true
                                if (dayWeight == 0.0) {
                                    dayWeight = 1.0
                                    completionStatus = CompletionStatus.COMPLETED
                                }
                            }
                        },
                        label = { Text(status.label) }
                    )
                }
            }

            // Class Completion Status
            Text("Class Completion Status", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompletionStatus.entries.forEach { cs ->
                    FilterChip(
                        selected = completionStatus == cs,
                        onClick = {
                            completionStatus = cs
                            dayWeight = cs.defaultWeight
                            countsTowardCycle = attendanceStatus.eligibleByDefault && cs.defaultWeight > 0.0
                        },
                        label = { Text(cs.label) }
                    )
                }
            }

            // Explicit checkbox for counting toward cycle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = attendanceStatus.eligibleByDefault) {
                        countsTowardCycle = !countsTowardCycle
                        if (countsTowardCycle && dayWeight == 0.0) dayWeight = 1.0
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = countsTowardCycle && attendanceStatus.eligibleByDefault,
                    enabled = attendanceStatus.eligibleByDefault,
                    onCheckedChange = { checked ->
                        countsTowardCycle = checked
                        if (checked && dayWeight == 0.0) dayWeight = 1.0
                    }
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Count toward cross-month salary cycle",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Live cycle impact preview card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (effectiveCredit > 0) LedgerTheme.colors.successContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (effectiveCredit > 0) Icons.Rounded.TrendingUp else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (effectiveCredit > 0) MaterialTheme.colorScheme.primary else LedgerTheme.colors.mutedText
                    )
                    Column {
                        Text(
                            text = if (effectiveCredit > 0) "+${SalaryCalculator.formatDays(effectiveCredit)} day added to continuous cycle" else "0.0 day credit (logged in history)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val beforeCarry = summary?.carryForwardDays ?: 0.0
                        Text(
                            text = "Active cycle: ${SalaryCalculator.formatDays(beforeCarry)}/$reqDays → ${SalaryCalculator.formatDays(projectedCarry)}/$reqDays · Total completed cycles: $projectedCycles",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Optional Notes (topic covered, homework, etc.)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingRecord != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record", modifier = Modifier.size(20.dp))
                    }
                }
                Button(
                    onClick = {
                        val finalSubject = customSubject.trim().ifBlank { selectedSubject.trim() }.ifBlank { "General" }
                        onSave(
                            AttendanceRecord(
                                id = existingRecord?.id ?: 0L,
                                teacherId = teacher.id,
                                dateEpochDay = selectedDate.epochDay,
                                subject = finalSubject,
                                attendanceStatus = attendanceStatus,
                                completionStatus = completionStatus,
                                countsTowardCycle = countsTowardCycle && attendanceStatus.eligibleByDefault && dayWeight > 0.0,
                                dayWeight = if (countsTowardCycle && attendanceStatus.eligibleByDefault) dayWeight else 0.0,
                                notes = notes.trim()
                            )
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_attendance_button")
                ) {
                    Text(if (existingRecord == null) "Save Teaching Day" else "Update Record")
                }
            }
        }
    }

    if (showDeleteConfirm && existingRecord != null && onDelete != null) {
        ConfirmActionDialog(
            title = "Delete Attendance Record?",
            message = "Remove ${existingRecord.date.fullLabel()} for ${teacher.displayTitle}? Salary cycles and balances will recalculate automatically.",
            confirmLabel = "Delete",
            onConfirm = {
                onDelete(existingRecord)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/**
 * Rich bottom sheet for recording payments, partial settlements, advances, or adjustments.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentEntrySheet(
    teacher: Teacher,
    summary: TeacherFinancialSummary?,
    currencySymbol: String,
    existingPayment: PaymentTransaction? = null,
    onSave: (PaymentTransaction) -> Unit,
    onDelete: ((PaymentTransaction) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentType by remember(existingPayment) {
        mutableStateOf(
            existingPayment?.paymentType ?: if (summary != null && summary.completedCycles > 0 && summary.hasPayableDue) {
                PaymentType.CYCLE_PAYMENT
            } else {
                PaymentType.ADVANCE_PAYMENT
            }
        )
    }
    var amountText by remember(existingPayment, summary) {
        val defaultAmount = existingPayment?.amount
            ?: summary?.remainingPayableBalance?.takeIf { it > 0.0 }
            ?: teacher.salaryPerCycle.takeIf { it > 0.0 }
        mutableStateOf(
            when {
                defaultAmount == null || defaultAmount == 0.0 -> ""
                defaultAmount % 1.0 == 0.0 -> defaultAmount.toInt().toString()
                else -> defaultAmount.toString()
            }
        )
    }
    var selectedDate by remember(existingPayment) {
        mutableStateOf(existingPayment?.date ?: LedgerDate.today())
    }
    var paymentMethod by remember(existingPayment) {
        mutableStateOf(existingPayment?.paymentMethod ?: PaymentMethod.CASH)
    }
    var cycleNumText by remember(existingPayment) {
        mutableStateOf(existingPayment?.cycleNumber?.toString() ?: "")
    }
    var referenceNote by remember(existingPayment) {
        mutableStateOf(existingPayment?.referenceNote ?: "")
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val currentBalance = summary?.remainingPayableBalance ?: 0.0
    val prevDelta = when (existingPayment?.paymentType) {
        PaymentType.CYCLE_PAYMENT, PaymentType.PARTIAL_PAYMENT, PaymentType.ADVANCE_PAYMENT -> existingPayment.amount
        PaymentType.ADJUSTMENT_ADD -> -(existingPayment.amount)
        PaymentType.ADJUSTMENT_DEDUCT -> existingPayment.amount
        null -> 0.0
    }
    val newDelta = when (paymentType) {
        PaymentType.CYCLE_PAYMENT, PaymentType.PARTIAL_PAYMENT, PaymentType.ADVANCE_PAYMENT -> -parsedAmount
        PaymentType.ADJUSTMENT_ADD -> parsedAmount
        PaymentType.ADJUSTMENT_DEDUCT -> -parsedAmount
    }
    val projectedBalance = currentBalance + prevDelta + newDelta

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = LedgerTheme.colors.successContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(
                        text = if (existingPayment == null) "Record Payment" else "Edit Payment",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${teacher.displayTitle} · Due now: ${SalaryCalculator.formatMoney(currentBalance.coerceAtLeast(0.0), currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }

            Text("Transaction Type", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PaymentType.entries.forEach { type ->
                    FilterChip(
                        selected = paymentType == type,
                        onClick = { paymentType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = raw
                    }
                },
                placeholder = { Text("0") },
                label = { Text("Amount ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_amount_input"),
                shape = RoundedCornerShape(20.dp)
            )

            // Date Stepper
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Text(
                        text = selectedDate.fullLabel(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }

            Text("Payment Method", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) }
                    )
                }
            }

            OutlinedTextField(
                value = cycleNumText,
                onValueChange = { if (it.all { c -> c.isDigit() }) cycleNumText = it },
                label = { Text("Cycle # (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )

            OutlinedTextField(
                value = referenceNote,
                onValueChange = { referenceNote = it },
                label = { Text("Reference / Note (e.g., bKash TxID, cash handoff)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )

            // Live balance preview
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (projectedBalance < -0.005) LedgerTheme.colors.infoContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (projectedBalance < -0.005) {
                            "Resulting Advance Credit: ${SalaryCalculator.formatMoney(-projectedBalance, currencySymbol)}"
                        } else {
                            "Remaining Payable After Save: ${SalaryCalculator.formatMoney(projectedBalance, currencySymbol)}"
                        },
                        fontFamily = MonoFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (summary != null && summary.completedCycles == 0 && summary.hasIncompleteCycle && paymentType.isDirectCashPaid) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Active cycle is incomplete (${SalaryCalculator.formatDays(summary.carryForwardDays)}/${summary.requiredDaysPerCycle}). This payment will be held as an advance until the cycle completes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.warning
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingPayment != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete payment", modifier = Modifier.size(20.dp))
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            PaymentTransaction(
                                id = existingPayment?.id ?: 0L,
                                teacherId = teacher.id,
                                dateEpochDay = selectedDate.epochDay,
                                amount = parsedAmount,
                                paymentType = paymentType,
                                cycleNumber = cycleNumText.toIntOrNull(),
                                paymentMethod = paymentMethod,
                                referenceNote = referenceNote.trim()
                            )
                        )
                        onDismiss()
                    },
                    enabled = parsedAmount > 0.0,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_payment_button")
                ) {
                    Text(if (existingPayment == null) "Save Transaction" else "Update Transaction")
                }
            }
        }
    }

    if (showDeleteConfirm && existingPayment != null && onDelete != null) {
        ConfirmActionDialog(
            title = "Delete Payment Transaction?",
            message = "Remove ${SalaryCalculator.formatMoney(existingPayment.amount, currencySymbol)} (${existingPayment.paymentType.label})? Payable balance will update immediately.",
            confirmLabel = "Delete",
            onConfirm = {
                onDelete(existingPayment)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
