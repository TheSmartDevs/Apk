package com.tutionpay.domain

import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.FeeObligationEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.StudentEntity

/**
 * Pure-Kotlin financial derivation engine for Tution Pay.
 * Every payment status, balance, monthly summary, and dashboard KPI is derived strictly
 * from real stored obligations and non-reversed payment transactions.
 */
object TuitionFinanceCalculator {

    fun deriveStudentMonthlySnapshot(
        student: StudentEntity,
        batch: BatchEntity?,
        yearMonthKey: Int,
        today: LedgerDate,
        obligations: List<FeeObligationEntity>,
        payments: List<PaymentTransactionEntity>
    ): StudentMonthlySnapshot {
        val lifecycle = StudentLifecycleStatus.fromKey(student.lifecycleStatus)
        val admissionDate = LedgerDate.parseIso(student.admissionDateIso) ?: today
        val studentObligations = obligations.filter { it.studentId == student.id }
        val activePayments = payments.filter { it.studentId == student.id && !it.isReversed }

        val monthObligation = studentObligations.firstOrNull { it.yearMonthKey == yearMonthKey }
        val monthPayments = activePayments.filter { it.yearMonthKey == yearMonthKey }
        val paidThisMonth = monthPayments.sumOf { it.amount }

        val (targetYear, targetMonth) = LedgerDate.fromYearMonthKey(yearMonthKey)
        val clampedDueDay = student.dueDayOfMonth.coerceIn(1, LedgerDate.daysInMonth(targetYear, targetMonth))
        val targetDueDate = monthObligation?.let { LedgerDate.parseIso(it.dueDateIso) }
            ?: LedgerDate(targetYear, targetMonth, clampedDueDay)

        val isBeforeAdmissionMonth = yearMonthKey < admissionDate.yearMonthKey
        val expectedFee = when {
            monthObligation != null -> monthObligation.expectedFee
            lifecycle != StudentLifecycleStatus.ACTIVE -> 0L
            isBeforeAdmissionMonth -> 0L
            else -> student.monthlyFee
        }
        val isWaived = monthObligation?.isWaived == true
        val effectiveDue = if (isWaived) 0L else (expectedFee - paidThisMonth).coerceAtLeast(0L)
        val advanceCredit = if (isWaived) paidThisMonth else (paidThisMonth - expectedFee).coerceAtLeast(0L)

        val status = when {
            lifecycle == StudentLifecycleStatus.INACTIVE || lifecycle == StudentLifecycleStatus.ARCHIVED ->
                PaymentStatus.INACTIVE
            isWaived -> PaymentStatus.WAIVED
            yearMonthKey > today.yearMonthKey && paidThisMonth >= expectedFee && expectedFee > 0L ->
                PaymentStatus.ADVANCE_PAID
            yearMonthKey > today.yearMonthKey && paidThisMonth == 0L ->
                PaymentStatus.UPCOMING
            expectedFee <= 0L && paidThisMonth > 0L -> PaymentStatus.ADVANCE_PAID
            expectedFee <= 0L -> PaymentStatus.UPCOMING
            paidThisMonth >= expectedFee ->
                if (monthPayments.any { it.isAdvance }) PaymentStatus.ADVANCE_PAID else PaymentStatus.PAID
            paidThisMonth > 0L -> PaymentStatus.PARTIAL
            today > targetDueDate -> PaymentStatus.OVERDUE
            else -> PaymentStatus.UNPAID
        }

        // All-time paid & cumulative outstanding up to current month
        val allTimePaid = activePayments.sumOf { it.amount }
        val allTimeOutstanding = computeAllTimeOutstanding(
            student = student,
            upToYearMonthKey = today.yearMonthKey,
            obligations = studentObligations,
            activePayments = activePayments
        )

        val lastPaymentIso = activePayments
            .maxByOrNull { it.paymentDateIso }
            ?.paymentDateIso

        return StudentMonthlySnapshot(
            student = student,
            batch = batch,
            yearMonthKey = yearMonthKey,
            expectedFee = expectedFee,
            paidAmount = paidThisMonth,
            balanceDue = effectiveDue,
            advanceCredit = advanceCredit,
            status = status,
            isWaived = isWaived,
            lastPaymentDateIso = lastPaymentIso,
            allTimePaid = allTimePaid,
            allTimeOutstanding = allTimeOutstanding
        )
    }

    private fun computeAllTimeOutstanding(
        student: StudentEntity,
        upToYearMonthKey: Int,
        obligations: List<FeeObligationEntity>,
        activePayments: List<PaymentTransactionEntity>
    ): Long {
        val monthKeys = obligations
            .filter { it.yearMonthKey <= upToYearMonthKey }
            .map { it.yearMonthKey }
            .toMutableSet()
        // Always include current month for active students if admitted
        val admission = LedgerDate.parseIso(student.admissionDateIso)
        if (student.lifecycleStatus == StudentLifecycleStatus.ACTIVE.key &&
            (admission == null || admission.yearMonthKey <= upToYearMonthKey)
        ) {
            monthKeys.add(upToYearMonthKey)
        }
        var totalDue = 0L
        for (ym in monthKeys) {
            val obl = obligations.firstOrNull { it.yearMonthKey == ym }
            if (obl?.isWaived == true) continue
            val expected = obl?.expectedFee ?: student.monthlyFee
            val paid = activePayments.filter { it.yearMonthKey == ym }.sumOf { it.amount }
            totalDue += (expected - paid).coerceAtLeast(0L)
        }
        return totalDue
    }

    fun summarizeMonth(
        yearMonthKey: Int,
        snapshots: List<StudentMonthlySnapshot>
    ): MonthlyCollectionSummary {
        var expected = 0L
        var collected = 0L
        var remaining = 0L
        var overdue = 0L
        var paidCount = 0
        var partialCount = 0
        var unpaidCount = 0
        var overdueCount = 0
        var upcomingCount = 0
        var inactiveCount = 0
        var waivedCount = 0

        for (snap in snapshots) {
            val isArchived = snap.student.lifecycleStatus == StudentLifecycleStatus.ARCHIVED.key
            if (isArchived && snap.paidAmount == 0L && snap.expectedFee == 0L) continue

            if (!snap.isWaived) {
                expected += snap.expectedFee
                remaining += snap.balanceDue
            }
            collected += snap.paidAmount
            if (snap.status == PaymentStatus.OVERDUE) overdue += snap.balanceDue

            when (snap.status) {
                PaymentStatus.PAID, PaymentStatus.ADVANCE_PAID -> paidCount++
                PaymentStatus.PARTIAL -> partialCount++
                PaymentStatus.UNPAID -> unpaidCount++
                PaymentStatus.OVERDUE -> overdueCount++
                PaymentStatus.UPCOMING -> upcomingCount++
                PaymentStatus.INACTIVE -> inactiveCount++
                PaymentStatus.WAIVED -> waivedCount++
            }
        }

        return MonthlyCollectionSummary(
            yearMonthKey = yearMonthKey,
            expectedTotal = expected,
            collectedTotal = collected,
            remainingDue = remaining,
            overdueTotal = overdue,
            totalStudents = snapshots.count { it.student.lifecycleStatus != StudentLifecycleStatus.ARCHIVED.key },
            paidCount = paidCount,
            partialCount = partialCount,
            unpaidCount = unpaidCount,
            overdueCount = overdueCount,
            upcomingCount = upcomingCount,
            inactiveCount = inactiveCount,
            waivedCount = waivedCount
        )
    }

    fun computeDashboardMetrics(
        students: List<StudentEntity>,
        batches: List<BatchEntity>,
        obligations: List<FeeObligationEntity>,
        payments: List<PaymentTransactionEntity>,
        selectedYearMonthKey: Int,
        today: LedgerDate = LedgerDate.today()
    ): DashboardMetrics {
        val batchMap = batches.associateBy { it.id }
        val studentMap = students.associateBy { it.id }

        val currentSnapshots = students.map { student ->
            deriveStudentMonthlySnapshot(
                student = student,
                batch = student.batchId?.let { batchMap[it] },
                yearMonthKey = selectedYearMonthKey,
                today = today,
                obligations = obligations,
                payments = payments
            )
        }
        val prevKey = LedgerDate.nextMonthKey(selectedYearMonthKey, -1)
        val prevSnapshots = students.map { student ->
            deriveStudentMonthlySnapshot(
                student = student,
                batch = student.batchId?.let { batchMap[it] },
                yearMonthKey = prevKey,
                today = today,
                obligations = obligations,
                payments = payments
            )
        }

        // Last 6 months trend ending at selectedYearMonthKey
        val trend = (5 downTo 0).map { offset ->
            val key = LedgerDate.nextMonthKey(selectedYearMonthKey, -offset)
            val snaps = students.map { student ->
                deriveStudentMonthlySnapshot(
                    student = student,
                    batch = student.batchId?.let { batchMap[it] },
                    yearMonthKey = key,
                    today = today,
                    obligations = obligations,
                    payments = payments
                )
            }
            summarizeMonth(key, snaps)
        }

        val activeStudents = students.filter { it.lifecycleStatus == StudentLifecycleStatus.ACTIVE.key }
        val subjectDistribution = activeStudents
            .groupBy { it.primarySubject.ifBlank { "General" } }
            .map { (label, group) -> DistributionSlice(label, group.size, group.sumOf { it.monthlyFee }) }
            .sortedByDescending { it.count }

        val classDistribution = activeStudents
            .groupBy { it.classLevel.ifBlank { "Unassigned" } }
            .map { (label, group) -> DistributionSlice(label, group.size, group.sumOf { it.monthlyFee }) }
            .sortedByDescending { it.count }

        val recentPayments = payments
            .filter { !it.isReversed }
            .sortedWith(compareByDescending<PaymentTransactionEntity> { it.paymentDateIso }.thenByDescending { it.createdAtEpochMs })
            .take(8)
            .mapNotNull { tx ->
                val student = studentMap[tx.studentId] ?: return@mapNotNull null
                PaymentWithStudent(
                    transaction = tx,
                    studentName = student.fullName,
                    studentCode = student.studentCode,
                    studentClass = student.classLevel
                )
            }

        val activeSnapshots = currentSnapshots.filter { it.student.lifecycleStatus != StudentLifecycleStatus.ARCHIVED.key }
        val totalCollectedAllTime = payments.filter { !it.isReversed }.sumOf { it.amount }
        val totalOutstandingAllTime = currentSnapshots.sumOf { it.allTimeOutstanding }
        val batchCollections = computeBatchCollections(batches, activeSnapshots)

        return DashboardMetrics(
            totalStudents = students.count { it.lifecycleStatus != StudentLifecycleStatus.ARCHIVED.key },
            activeStudents = students.count { it.lifecycleStatus == StudentLifecycleStatus.ACTIVE.key },
            inactiveStudents = students.count { it.lifecycleStatus == StudentLifecycleStatus.INACTIVE.key },
            archivedStudents = students.count { it.lifecycleStatus == StudentLifecycleStatus.ARCHIVED.key },
            currentMonth = summarizeMonth(selectedYearMonthKey, activeSnapshots),
            previousMonth = summarizeMonth(prevKey, prevSnapshots.filter { it.student.lifecycleStatus != StudentLifecycleStatus.ARCHIVED.key }),
            totalCollectedAllTime = totalCollectedAllTime,
            totalOutstandingAllTime = totalOutstandingAllTime,
            monthlyTrend = trend,
            subjectDistribution = subjectDistribution,
            classDistribution = classDistribution,
            batchCollections = batchCollections,
            recentPayments = recentPayments
        )
    }

    /**
     * Calculates batch-wise expected, collected, outstanding totals and status counts
     * directly from derived student monthly snapshots.
     */
    fun computeBatchCollections(
        batches: List<BatchEntity>,
        snapshots: List<StudentMonthlySnapshot>
    ): List<BatchCollectionSummary> = batches.map { batch ->
        val members = snapshots.filter {
            it.student.batchId == batch.id &&
                it.student.lifecycleStatus != StudentLifecycleStatus.ARCHIVED.key
        }
        val expected = members.filter { !it.isWaived }.sumOf { it.expectedFee }
        val collected = members.sumOf { it.paidAmount }
        val outstanding = members.filter { !it.isWaived }.sumOf { it.balanceDue }
        BatchCollectionSummary(
            batch = batch,
            studentCount = members.size,
            expectedTotal = expected,
            collectedTotal = collected,
            outstandingTotal = outstanding,
            paidCount = members.count { it.status == PaymentStatus.PAID || it.status == PaymentStatus.ADVANCE_PAID },
            partialCount = members.count { it.status == PaymentStatus.PARTIAL },
            unpaidCount = members.count { it.status == PaymentStatus.UNPAID },
            overdueCount = members.count { it.status == PaymentStatus.OVERDUE }
        )
    }

    /**
     * Generates deterministic sequential student codes (e.g., TP-001, TP-002).
     */
    fun nextStudentCode(existingCodes: List<String>): String {
        val maxNum = existingCodes.mapNotNull { code ->
            code.removePrefix("TP-").toIntOrNull()
        }.maxOrNull() ?: 0
        return "TP-${(maxNum + 1).toString().padStart(3, '0')}"
    }

    /**
     * Generates deterministic unique receipt numbers (e.g., RCP-202612-0001).
     */
    fun nextReceiptNumber(yearMonthKey: Int, existingReceipts: List<String>): String {
        val prefix = "RCP-$yearMonthKey-"
        val maxSeq = existingReceipts
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .maxOrNull() ?: 0
        return "$prefix${(maxSeq + 1).toString().padStart(4, '0')}"
    }

    /**
     * Paginates student cards for the exact A4 Student Data Report layout.
     * Page 1 reserves space for Tutor's Profile + Academy Profile + Summary Pills (6–8 cards).
     * Subsequent pages fit up to 10 cards cleanly in a 2-column grid.
     */
    fun paginateStudentDataReport(
        items: List<StudentMonthlySnapshot>,
        firstPageCapacity: Int = 6,
        subsequentPageCapacity: Int = 10
    ): List<StudentDataReportPage> {
        if (items.isEmpty()) {
            return listOf(StudentDataReportPage(0, 1, emptyList()))
        }
        val chunks = mutableListOf<List<StudentMonthlySnapshot>>()
        chunks.add(items.take(firstPageCapacity))
        var cursor = firstPageCapacity
        while (cursor < items.size) {
            chunks.add(items.subList(cursor, (cursor + subsequentPageCapacity).coerceAtMost(items.size)))
            cursor += subsequentPageCapacity
        }
        return chunks.mapIndexed { idx, list ->
            StudentDataReportPage(
                pageIndex = idx,
                totalPages = chunks.size,
                items = list
            )
        }
    }
}
