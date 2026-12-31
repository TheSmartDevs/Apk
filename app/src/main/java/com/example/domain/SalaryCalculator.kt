package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Detailed breakdown for a single salary cycle (either completed or currently in progress).
 * Cycles accumulate continuously across month and year boundaries.
 */
data class SalaryCycleDetail(
    val cycleNumber: Int,
    val startDate: LedgerDate?,
    val endDate: LedgerDate?,
    val monthsSpanned: List<Int>, // sorted distinct yearMonthKeys (e.g. 202612, 202701)
    val completedDays: Double,
    val requiredDays: Int,
    val remainingDays: Double,
    val isComplete: Boolean,
    val fullCycleSalary: Double,
    val proratedEarned: Double,
    val allocatedPaid: Double,
    val remainingDue: Double,
    val status: CycleStatus,
    val hasOpeningCarryForward: Boolean = false,
    val records: List<AttendanceRecord> = emptyList()
) {
    val isCrossMonth: Boolean get() = monthsSpanned.size > 1

    val progressFraction: Float
        get() = (completedDays / requiredDays.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)

    val monthSpanLabel: String
        get() = when {
            monthsSpanned.isEmpty() -> "Opening balance"
            monthsSpanned.size == 1 -> LedgerDate.monthYearFromKey(monthsSpanned.first())
            else -> "${LedgerDate.monthYearFromKey(monthsSpanned.first())} → ${LedgerDate.monthYearFromKey(monthsSpanned.last())}"
        }
}

data class TeacherFinancialSummary(
    val teacher: Teacher,
    val requiredDaysPerCycle: Int,
    val totalEligibleDays: Double,
    val totalAttendanceLogged: Int,
    val totalPresentCount: Int,
    val totalAbsentCount: Int,
    val totalCancelledCount: Int,
    val completedCycles: Int,
    val carryForwardDays: Double,
    val remainingDaysForNextCycle: Double,
    val currentCycleProgress: Float,
    val earnedFromCompletedCycles: Double,
    val openingBalanceDue: Double,
    val adjustmentAdds: Double,
    val adjustmentDeducts: Double,
    val totalObligationCompleted: Double, // openingDue + earnedFromCompletedCycles + adjAdd - adjDeduct
    val proratedCurrentCycleAmount: Double, // accrued estimate for INCOMPLETE cycle ONLY
    val totalDirectPaid: Double,
    val remainingPayableBalance: Double, // positive = owed to teacher, negative = advance credit
    val advanceCredit: Double,
    val isApproachingCompletion: Boolean,
    val hasIncompleteCycle: Boolean,
    val currentCycleIsCrossMonth: Boolean,
    val statusLabel: String,
    val primaryStatus: CycleStatus,
    val cycles: List<SalaryCycleDetail>,
    val activeIncompleteCycle: SalaryCycleDetail?,
    val lastTeachingDate: LedgerDate?,
    val monthBreakdown: Map<Int, Double> // yearMonthKey -> completed days in that month
) {
    val hasPayableDue: Boolean get() = remainingPayableBalance > 0.005
    val isSettled: Boolean get() = abs(remainingPayableBalance) <= 0.005 && completedCycles > 0 && carryForwardDays == 0.0
    val isFullySettledWithActiveCycle: Boolean get() = abs(remainingPayableBalance) <= 0.005
    val dailyRateEquivalent: Double get() = teacher.salaryPerCycle / requiredDaysPerCycle.coerceAtLeast(1)
}

data class MonthlyActivityPoint(
    val yearMonthKey: Int,
    val label: String,
    val completedDays: Double
)

data class UpcomingScheduleItem(
    val teacher: Teacher,
    val date: LedgerDate,
    val isToday: Boolean,
    val isMarkedAlready: Boolean
)

data class RecentActivityItem(
    val id: String,
    val teacher: Teacher,
    val date: LedgerDate,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val isPayment: Boolean,
    val attendanceRecord: AttendanceRecord? = null,
    val paymentTransaction: PaymentTransaction? = null
)

data class DashboardOverview(
    val activeTeachersCount: Int,
    val totalTeachingDays: Double,
    val totalCompletedCycles: Int,
    val totalPendingPayable: Double, // strictly completed cycles + opening due + adj - paid
    val totalPaidAmount: Double,
    val paidThisMonth: Double = 0.0,
    val monthlyTarget: Double = 0.0,
    val monthlyRemaining: Double = 0.0,
    val monthlyProgressFraction: Float = 0f,
    val teachingDaysThisMonth: Double = 0.0,
    val totalAccruedIncompleteEstimate: Double,
    val approachingTeachers: List<TeacherFinancialSummary>,
    val dueTeachers: List<TeacherFinancialSummary>,
    val allActiveSummaries: List<TeacherFinancialSummary>,
    val monthlyActivity: List<MonthlyActivityPoint>,
    val upcomingSchedules: List<UpcomingScheduleItem>,
    val recentActivities: List<RecentActivityItem>
)

/**
 * Pure, mathematically exact cross-month teaching-day & salary calculation engine.
 *
 * Key guarantees:
 * 1. Never resets teaching days when a calendar month or year changes.
 * 2. Uses integer half-day units internally to prevent IEEE-754 floating-point drift.
 * 3. Incomplete salary cycles are NEVER marked as fully payable cycles; their accrued value
 *    is tracked separately as [TeacherFinancialSummary.proratedCurrentCycleAmount].
 * 4. Editing or deleting any historical attendance or payment immediately reflects everywhere.
 */
object SalaryCalculator {

    private const val EPSILON = 0.005

    fun calculateTeacherSummary(
        teacher: Teacher,
        attendanceRecords: List<AttendanceRecord>,
        paymentTransactions: List<PaymentTransaction>
    ): TeacherFinancialSummary {
        val sortedRecords = attendanceRecords
            .filter { it.teacherId == teacher.id }
            .sortedBy { it.dateEpochDay }

        val sortedPayments = paymentTransactions
            .filter { it.teacherId == teacher.id }
            .sortedBy { it.dateEpochDay }

        val requiredDays = teacher.effectiveRequiredDays
        val requiredHalfUnits = requiredDays * 2

        val openingHalfUnits = (teacher.openingCarryForwardDays.coerceAtLeast(0.0) * 2.0).roundToInt()

        var totalPresentCount = 0
        var totalAbsentCount = 0
        var totalCancelledCount = 0
        val monthMap = linkedMapOf<Int, Double>()

        val recordHalfUnits = sortedRecords.sumOf { record ->
            when (record.attendanceStatus) {
                AttendanceStatus.PRESENT, AttendanceStatus.MAKEUP -> totalPresentCount++
                AttendanceStatus.ABSENT -> totalAbsentCount++
                AttendanceStatus.CANCELLED -> totalCancelledCount++
            }
            val units = record.effectiveHalfUnits
            if (units > 0) {
                val ym = record.date.yearMonthKey
                monthMap[ym] = (monthMap[ym] ?: 0.0) + (units / 2.0)
            }
            units
        }

        val totalHalfUnits = openingHalfUnits + recordHalfUnits
        val totalEligibleDays = totalHalfUnits / 2.0
        val completedCycles = totalHalfUnits / requiredHalfUnits
        val carryForwardHalfUnits = totalHalfUnits % requiredHalfUnits
        val carryForwardDays = carryForwardHalfUnits / 2.0

        val remainingDaysForNextCycle = when {
            totalHalfUnits == 0 -> requiredDays.toDouble()
            carryForwardHalfUnits == 0 -> requiredDays.toDouble()
            else -> (requiredHalfUnits - carryForwardHalfUnits) / 2.0
        }

        val currentCycleProgress = (carryForwardHalfUnits.toFloat() / requiredHalfUnits.toFloat()).coerceIn(0f, 1f)

        val earnedFromCompletedCycles = roundMoney(completedCycles * teacher.salaryPerCycle)
        val proratedCurrentCycleAmount = roundMoney(
            (carryForwardHalfUnits.toDouble() / requiredHalfUnits.toDouble()) * teacher.salaryPerCycle
        )

        var totalDirectPaid = 0.0
        var adjustmentAdds = 0.0
        var adjustmentDeducts = 0.0
        for (tx in sortedPayments) {
            when (tx.paymentType) {
                PaymentType.CYCLE_PAYMENT,
                PaymentType.PARTIAL_PAYMENT,
                PaymentType.ADVANCE_PAYMENT -> totalDirectPaid += tx.amount
                PaymentType.ADJUSTMENT_ADD -> adjustmentAdds += tx.amount
                PaymentType.ADJUSTMENT_DEDUCT -> adjustmentDeducts += tx.amount
            }
        }
        totalDirectPaid = roundMoney(totalDirectPaid)
        adjustmentAdds = roundMoney(adjustmentAdds)
        adjustmentDeducts = roundMoney(adjustmentDeducts)

        val totalObligationCompleted = roundMoney(
            teacher.openingBalanceDue + earnedFromCompletedCycles + adjustmentAdds - adjustmentDeducts
        )
        val rawBalance = roundMoney(totalObligationCompleted - totalDirectPaid)
        val advanceCredit = if (rawBalance < -EPSILON) roundMoney(-rawBalance) else 0.0

        // Build chronological continuous cycle breakdown across months
        val rawCycles = buildCycles(
            openingHalfUnits = openingHalfUnits,
            eligibleRecords = sortedRecords.filter { it.effectiveHalfUnits > 0 },
            requiredDays = requiredDays,
            requiredHalfUnits = requiredHalfUnits,
            salaryPerCycle = teacher.salaryPerCycle
        )

        // Allocate payments FIFO: first cover opening balance due, then oldest completed cycles.
        var availablePool = roundMoney((totalDirectPaid - teacher.openingBalanceDue + adjustmentDeducts - adjustmentAdds))
        if (availablePool < 0.0) availablePool = 0.0

        val finalizedCycles = rawCycles.map { draft ->
            if (!draft.isComplete) {
                // Incomplete cycle is NEVER marked as a completed payable cycle.
                draft.copy(
                    allocatedPaid = 0.0,
                    remainingDue = 0.0,
                    status = CycleStatus.INCOMPLETE
                )
            } else {
                val allocated = roundMoney(minOf(availablePool, draft.fullCycleSalary))
                availablePool = roundMoney((availablePool - allocated).coerceAtLeast(0.0))
                val due = roundMoney((draft.fullCycleSalary - allocated).coerceAtLeast(0.0))
                val status = when {
                    due <= EPSILON -> CycleStatus.COMPLETED_PAID
                    allocated > EPSILON -> CycleStatus.COMPLETED_PARTIAL
                    else -> CycleStatus.COMPLETED_UNPAID
                }
                draft.copy(
                    allocatedPaid = allocated,
                    remainingDue = due,
                    status = status
                )
            }
        }

        val activeIncompleteCycle = finalizedCycles.lastOrNull { !it.isComplete }
        val hasIncompleteCycle = activeIncompleteCycle != null && activeIncompleteCycle.completedDays > 0.0
        val isApproaching = hasIncompleteCycle && currentCycleProgress >= 0.70f

        val primaryStatus = when {
            totalHalfUnits == 0 && abs(teacher.openingBalanceDue) <= EPSILON -> CycleStatus.NO_RECORDS
            completedCycles > 0 && rawBalance > EPSILON -> {
                if (totalDirectPaid > EPSILON) CycleStatus.COMPLETED_PARTIAL else CycleStatus.COMPLETED_UNPAID
            }
            completedCycles == 0 && rawBalance > EPSILON -> CycleStatus.COMPLETED_UNPAID
            hasIncompleteCycle -> CycleStatus.INCOMPLETE
            else -> CycleStatus.COMPLETED_PAID
        }

        val statusLabel = when {
            totalHalfUnits == 0 && abs(teacher.openingBalanceDue) <= EPSILON -> "No classes yet"
            advanceCredit > EPSILON -> "Advance paid"
            completedCycles > 0 && rawBalance > EPSILON ->
                if (hasIncompleteCycle) "$completedCycles cycle due · ${formatDays(carryForwardDays)}/$requiredDays active"
                else "Payable due"
            completedCycles == 0 && hasIncompleteCycle -> "Incomplete salary cycle"
            hasIncompleteCycle -> "Cycle in progress"
            completedCycles > 0 -> "Settled"
            else -> "Up to date"
        }

        val lastTeachingDate = sortedRecords
            .lastOrNull { it.attendanceStatus == AttendanceStatus.PRESENT || it.attendanceStatus == AttendanceStatus.MAKEUP }
            ?.date

        return TeacherFinancialSummary(
            teacher = teacher,
            requiredDaysPerCycle = requiredDays,
            totalEligibleDays = totalEligibleDays,
            totalAttendanceLogged = sortedRecords.size,
            totalPresentCount = totalPresentCount,
            totalAbsentCount = totalAbsentCount,
            totalCancelledCount = totalCancelledCount,
            completedCycles = completedCycles,
            carryForwardDays = carryForwardDays,
            remainingDaysForNextCycle = remainingDaysForNextCycle,
            currentCycleProgress = currentCycleProgress,
            earnedFromCompletedCycles = earnedFromCompletedCycles,
            openingBalanceDue = roundMoney(teacher.openingBalanceDue),
            adjustmentAdds = adjustmentAdds,
            adjustmentDeducts = adjustmentDeducts,
            totalObligationCompleted = totalObligationCompleted,
            proratedCurrentCycleAmount = proratedCurrentCycleAmount,
            totalDirectPaid = totalDirectPaid,
            remainingPayableBalance = rawBalance,
            advanceCredit = advanceCredit,
            isApproachingCompletion = isApproaching,
            hasIncompleteCycle = hasIncompleteCycle,
            currentCycleIsCrossMonth = activeIncompleteCycle?.isCrossMonth ?: false,
            statusLabel = statusLabel,
            primaryStatus = primaryStatus,
            cycles = finalizedCycles,
            activeIncompleteCycle = activeIncompleteCycle,
            lastTeachingDate = lastTeachingDate,
            monthBreakdown = monthMap
        )
    }

    private fun buildCycles(
        openingHalfUnits: Int,
        eligibleRecords: List<AttendanceRecord>,
        requiredDays: Int,
        requiredHalfUnits: Int,
        salaryPerCycle: Double
    ): List<SalaryCycleDetail> {
        val result = mutableListOf<SalaryCycleDetail>()
        var cycleNum = 1
        var currentUnits = 0
        var startDate: LedgerDate? = null
        var endDate: LedgerDate? = null
        val monthKeys = linkedSetOf<Int>()
        var cycleRecords = mutableListOf<AttendanceRecord>()
        var hasOpening = false

        fun flush(isComplete: Boolean) {
            if (currentUnits == 0) return
            val completed = currentUnits / 2.0
            val remaining = ((requiredHalfUnits - currentUnits).coerceAtLeast(0)) / 2.0
            val prorated = roundMoney((currentUnits.toDouble() / requiredHalfUnits.toDouble()) * salaryPerCycle)
            result.add(
                SalaryCycleDetail(
                    cycleNumber = cycleNum,
                    startDate = startDate,
                    endDate = endDate,
                    monthsSpanned = monthKeys.sorted(),
                    completedDays = completed,
                    requiredDays = requiredDays,
                    remainingDays = remaining,
                    isComplete = isComplete,
                    fullCycleSalary = roundMoney(salaryPerCycle),
                    proratedEarned = if (isComplete) roundMoney(salaryPerCycle) else prorated,
                    allocatedPaid = 0.0,
                    remainingDue = 0.0,
                    status = if (isComplete) CycleStatus.COMPLETED_UNPAID else CycleStatus.INCOMPLETE,
                    hasOpeningCarryForward = hasOpening,
                    records = cycleRecords.toList()
                )
            )
            cycleNum++
            currentUnits = 0
            startDate = null
            endDate = null
            monthKeys.clear()
            cycleRecords = mutableListOf()
            hasOpening = false
        }

        // Seed opening carry-forward days into the earliest cycle(s)
        var remainingOpening = openingHalfUnits
        while (remainingOpening > 0) {
            val space = requiredHalfUnits - currentUnits
            val take = minOf(space, remainingOpening)
            currentUnits += take
            remainingOpening -= take
            hasOpening = true
            if (currentUnits == requiredHalfUnits) {
                flush(isComplete = true)
            }
        }

        // Feed every eligible record continuously across month boundaries
        for (record in eligibleRecords) {
            var remainingUnits = record.effectiveHalfUnits
            while (remainingUnits > 0) {
                val space = requiredHalfUnits - currentUnits
                val take = minOf(space, remainingUnits)
                if (startDate == null) startDate = record.date
                endDate = record.date
                monthKeys.add(record.date.yearMonthKey)
                if (cycleRecords.lastOrNull()?.id != record.id || cycleRecords.lastOrNull()?.dateEpochDay != record.dateEpochDay) {
                    cycleRecords.add(record)
                }
                currentUnits += take
                remainingUnits -= take
                if (currentUnits == requiredHalfUnits) {
                    flush(isComplete = true)
                }
            }
        }

        if (currentUnits > 0) {
            flush(isComplete = false)
        }
        return result
    }

    fun calculateDashboard(
        teachers: List<Teacher>,
        attendanceRecords: List<AttendanceRecord>,
        paymentTransactions: List<PaymentTransaction>,
        today: LedgerDate = LedgerDate.today()
    ): DashboardOverview {
        val activeTeachers = teachers.filter { it.isActive }
        val teacherById = teachers.associateBy { it.id }

        val summaries = activeTeachers.map {
            calculateTeacherSummary(it, attendanceRecords, paymentTransactions)
        }

        val totalTeachingDays = summaries.sumOf { it.totalEligibleDays }
        val totalCompletedCycles = summaries.sumOf { it.completedCycles }
        val totalPendingPayable = roundMoney(summaries.sumOf { it.remainingPayableBalance.coerceAtLeast(0.0) })
        val totalPaidAmount = roundMoney(summaries.sumOf { it.totalDirectPaid })
        val totalAccruedIncomplete = roundMoney(summaries.sumOf { it.proratedCurrentCycleAmount })

        val approaching = summaries
            .filter { it.isApproachingCompletion }
            .sortedByDescending { it.currentCycleProgress }

        val due = summaries
            .filter { it.hasPayableDue }
            .sortedByDescending { it.remainingPayableBalance }

        // Build last 6 months activity series
        val monthlyPoints = (5 downTo 0).map { back ->
            val targetMonth = today.plusMonths(-back)
            val key = targetMonth.yearMonthKey
            val days = attendanceRecords
                .filter { teacherById[it.teacherId]?.isActive == true && it.date.yearMonthKey == key }
                .sumOf { it.effectiveDays }
            MonthlyActivityPoint(
                yearMonthKey = key,
                label = LedgerDate.monthShortName(targetMonth.month),
                completedDays = days
            )
        }

        // Upcoming schedules for today & tomorrow
        val tomorrow = today.plusDays(1)
        val attendanceByKey = attendanceRecords.associateBy { it.teacherId to it.dateEpochDay }
        val upcoming = mutableListOf<UpcomingScheduleItem>()
        for (summary in summaries) {
            val t = summary.teacher
            if (t.isScheduledOn(today, summary.lastTeachingDate)) {
                upcoming.add(
                    UpcomingScheduleItem(
                        teacher = t,
                        date = today,
                        isToday = true,
                        isMarkedAlready = attendanceByKey.containsKey(t.id to today.epochDay)
                    )
                )
            } else if (t.isScheduledOn(tomorrow, summary.lastTeachingDate)) {
                upcoming.add(
                    UpcomingScheduleItem(
                        teacher = t,
                        date = tomorrow,
                        isToday = false,
                        isMarkedAlready = attendanceByKey.containsKey(t.id to tomorrow.epochDay)
                    )
                )
            }
        }

        // Recent mixed activity feed
        val activities = mutableListOf<RecentActivityItem>()
        attendanceRecords.forEach { record ->
            val t = teacherById[record.teacherId] ?: return@forEach
            val badge = when {
                record.effectiveDays > 0 -> "+${formatDays(record.effectiveDays)} d"
                else -> record.attendanceStatus.label
            }
            activities.add(
                RecentActivityItem(
                    id = "att_${record.id}",
                    teacher = t,
                    date = record.date,
                    title = "${t.displayTitle} · ${record.subject}",
                    subtitle = "${record.attendanceStatus.label} (${record.completionStatus.label})",
                    badgeText = badge,
                    isPayment = false,
                    attendanceRecord = record
                )
            )
        }
        paymentTransactions.forEach { tx ->
            val t = teacherById[tx.teacherId] ?: return@forEach
            activities.add(
                RecentActivityItem(
                    id = "pay_${tx.id}",
                    teacher = t,
                    date = tx.date,
                    title = "${t.displayTitle} · ${tx.paymentType.label}",
                    subtitle = "${tx.paymentMethod.label}${if (tx.referenceNote.isNotBlank()) " • ${tx.referenceNote}" else ""}",
                    badgeText = formatMoneyCompact(tx.amount),
                    isPayment = true,
                    paymentTransaction = tx
                )
            )
        }

        val sortedActivities = activities
            .sortedWith(compareByDescending<RecentActivityItem> { it.date.epochDay }.thenByDescending { it.id })
            .take(10)

        val currentMonthKey = today.yearMonthKey
        val activeIds = activeTeachers.map { it.id }.toSet()
        val paidThisMonth = roundMoney(
            paymentTransactions
                .filter { it.teacherId in activeIds && it.paymentType.isDirectCashPaid && it.date.yearMonthKey == currentMonthKey }
                .sumOf { it.amount }
        )
        val teachingDaysThisMonth = attendanceRecords
            .filter { it.teacherId in activeIds && it.date.yearMonthKey == currentMonthKey }
            .sumOf { it.effectiveDays }
        val monthlyTarget = roundMoney(activeTeachers.sumOf { it.salaryPerCycle.coerceAtLeast(0.0) })
        val monthlyRemaining = roundMoney((monthlyTarget - paidThisMonth).coerceAtLeast(0.0))
        val monthlyProgressFraction = if (monthlyTarget > 0.005) {
            (paidThisMonth / monthlyTarget).toFloat().coerceIn(0f, 1f)
        } else 0f

        return DashboardOverview(
            activeTeachersCount = activeTeachers.size,
            totalTeachingDays = totalTeachingDays,
            totalCompletedCycles = totalCompletedCycles,
            totalPendingPayable = totalPendingPayable,
            totalPaidAmount = totalPaidAmount,
            paidThisMonth = paidThisMonth,
            monthlyTarget = monthlyTarget,
            monthlyRemaining = monthlyRemaining,
            monthlyProgressFraction = monthlyProgressFraction,
            teachingDaysThisMonth = teachingDaysThisMonth,
            totalAccruedIncompleteEstimate = totalAccruedIncomplete,
            approachingTeachers = approaching,
            dueTeachers = due,
            allActiveSummaries = summaries,
            monthlyActivity = monthlyPoints,
            upcomingSchedules = upcoming.sortedWith(compareByDescending<UpcomingScheduleItem> { it.isToday }.thenBy { it.isMarkedAlready }),
            recentActivities = sortedActivities
        )
    }

    /**
     * Filters records to a date range while STILL computing accurate cycle context from full history.
     */
    fun calculateRangeAttendanceDays(
        records: List<AttendanceRecord>,
        startDate: LedgerDate,
        endDate: LedgerDate
    ): Double = records
        .filter { it.dateEpochDay in startDate.epochDay..endDate.epochDay }
        .sumOf { it.effectiveDays }

    fun roundMoney(value: Double): Double = ((value * 100.0).roundToInt()) / 100.0

    fun formatDays(days: Double): String {
        val rounded = (days * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 0.01) {
            rounded.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatMoney(amount: Double, symbol: String): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val absAmount = abs(amount)
        val hasDecimals = abs(absAmount - absAmount.roundToInt()) > 0.005
        val formatter = DecimalFormat(if (hasDecimals) "#,##0.00" else "#,##0", symbols)
        val prefix = if (amount < -0.005) "-" else ""
        return "$prefix$symbol${formatter.format(absAmount)}"
    }

    fun formatMoneyCompact(amount: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatter = DecimalFormat("#,##0", symbols)
        return formatter.format(abs(amount))
    }
}
