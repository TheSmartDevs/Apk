package com.example

import com.example.data.export.BackupManager
import com.example.data.repository.FullBackupPayload
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.CycleStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTransaction
import com.example.domain.PaymentType
import com.example.domain.SalaryCalculator
import com.example.domain.SalaryMethod
import com.example.domain.Teacher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SalaryCalculatorTest {

    private fun makeTeacher(
        id: Long = 1L,
        requiredDays: Int = 12,
        salaryPerCycle: Double = 6000.0,
        method: SalaryMethod = SalaryMethod.CUSTOM_DAYS,
        openingDays: Double = 0.0,
        openingDue: Double = 0.0
    ) = Teacher(
        id = id,
        name = "Test Tutor",
        designation = "Sir",
        subjects = listOf("Math"),
        salaryMethod = method,
        requiredDaysPerCycle = requiredDays,
        salaryPerCycle = salaryPerCycle,
        openingCarryForwardDays = openingDays,
        openingBalanceDue = openingDue
    )

    private fun makeRecord(
        id: Long,
        teacherId: Long = 1L,
        year: Int,
        month: Int,
        day: Int,
        status: AttendanceStatus = AttendanceStatus.PRESENT,
        completion: CompletionStatus = CompletionStatus.COMPLETED,
        counts: Boolean = true,
        weight: Double = 1.0
    ) = AttendanceRecord(
        id = id,
        teacherId = teacherId,
        dateEpochDay = LedgerDate(year, month, day).epochDay,
        subject = "Math",
        attendanceStatus = status,
        completionStatus = completion,
        countsTowardCycle = counts,
        dayWeight = weight
    )

    @Test
    fun `incomplete salary cycle 10 of 12 is never marked as fully payable`() {
        val teacher = makeTeacher(requiredDays = 12, salaryPerCycle = 6000.0)
        val records = (1..10).map { d -> makeRecord(d.toLong(), year = 2026, month = 12, day = d) }

        val summary = SalaryCalculator.calculateTeacherSummary(teacher, records, emptyList())

        assertEquals(10.0, summary.totalEligibleDays, 0.001)
        assertEquals(0, summary.completedCycles)
        assertEquals(10.0, summary.carryForwardDays, 0.001)
        assertEquals(2.0, summary.remainingDaysForNextCycle, 0.001)
        assertEquals(0.0, summary.earnedFromCompletedCycles, 0.001)
        assertEquals(0.0, summary.remainingPayableBalance, 0.001)
        assertEquals(5000.0, summary.proratedCurrentCycleAmount, 0.01)
        assertEquals("Incomplete salary cycle", summary.statusLabel)
        assertTrue(summary.hasIncompleteCycle)
        assertTrue(summary.isApproachingCompletion)
        assertEquals(CycleStatus.INCOMPLETE, summary.activeIncompleteCycle?.status)
    }

    @Test
    fun `cross month accumulation combines Dec 10 plus Jan 2 into 1 completed cycle`() {
        val teacher = makeTeacher(requiredDays = 12, salaryPerCycle = 6000.0)
        val decRecords = (1..10).map { d -> makeRecord(d.toLong(), year = 2026, month = 12, day = d) }
        val janRecords = listOf(
            makeRecord(11L, year = 2027, month = 1, day = 2),
            makeRecord(12L, year = 2027, month = 1, day = 5)
        )

        val summary = SalaryCalculator.calculateTeacherSummary(teacher, decRecords + janRecords, emptyList())

        assertEquals(12.0, summary.totalEligibleDays, 0.001)
        assertEquals(1, summary.completedCycles)
        assertEquals(0.0, summary.carryForwardDays, 0.001)
        assertEquals(6000.0, summary.earnedFromCompletedCycles, 0.001)
        assertEquals(6000.0, summary.remainingPayableBalance, 0.001)
        assertEquals(0.0, summary.proratedCurrentCycleAmount, 0.001)
        assertFalse(summary.hasIncompleteCycle)
        assertTrue(summary.cycles.first().isCrossMonth)
        assertEquals(listOf(202612, 202701), summary.cycles.first().monthsSpanned)
    }

    @Test
    fun `multiple cycles carry forward and FIFO partial payment allocation`() {
        val teacher = makeTeacher(requiredDays = 12, salaryPerCycle = 6000.0)
        // 27 completed days across 3 months -> 2 full cycles (24) + 3/12 carry forward
        val records = mutableListOf<AttendanceRecord>()
        var id = 1L
        (1..10).forEach { d -> records.add(makeRecord(id++, year = 2026, month = 10, day = d)) }
        (1..10).forEach { d -> records.add(makeRecord(id++, year = 2026, month = 11, day = d)) }
        (1..7).forEach { d -> records.add(makeRecord(id++, year = 2026, month = 12, day = d)) }

        val payments = listOf(
            PaymentTransaction(
                id = 1L, teacherId = 1L,
                dateEpochDay = LedgerDate(2026, 11, 20).epochDay,
                amount = 6000.0,
                paymentType = PaymentType.CYCLE_PAYMENT,
                paymentMethod = PaymentMethod.CASH
            ),
            PaymentTransaction(
                id = 2L, teacherId = 1L,
                dateEpochDay = LedgerDate(2026, 12, 10).epochDay,
                amount = 2500.0,
                paymentType = PaymentType.PARTIAL_PAYMENT,
                paymentMethod = PaymentMethod.MOBILE_BANKING
            )
        )

        val summary = SalaryCalculator.calculateTeacherSummary(teacher, records, payments)

        assertEquals(27.0, summary.totalEligibleDays, 0.001)
        assertEquals(2, summary.completedCycles)
        assertEquals(3.0, summary.carryForwardDays, 0.001)
        assertEquals(9.0, summary.remainingDaysForNextCycle, 0.001)
        assertEquals(12000.0, summary.earnedFromCompletedCycles, 0.001)
        assertEquals(8500.0, summary.totalDirectPaid, 0.001)
        assertEquals(3500.0, summary.remainingPayableBalance, 0.001)
        assertEquals(1500.0, summary.proratedCurrentCycleAmount, 0.001)

        // Check FIFO cycle allocation
        assertEquals(3, summary.cycles.size)
        assertEquals(CycleStatus.COMPLETED_PAID, summary.cycles[0].status)
        assertEquals(0.0, summary.cycles[0].remainingDue, 0.001)
        assertEquals(CycleStatus.COMPLETED_PARTIAL, summary.cycles[1].status)
        assertEquals(2500.0, summary.cycles[1].allocatedPaid, 0.001)
        assertEquals(3500.0, summary.cycles[1].remainingDue, 0.001)
        assertEquals(CycleStatus.INCOMPLETE, summary.cycles[2].status)
    }

    @Test
    fun `editing historical record recalculates completed cycle back to incomplete`() {
        val teacher = makeTeacher(requiredDays = 12, salaryPerCycle = 6000.0)
        val baseRecords = (1..12).map { d -> makeRecord(d.toLong(), year = 2026, month = 12, day = d) }

        val before = SalaryCalculator.calculateTeacherSummary(teacher, baseRecords, emptyList())
        assertEquals(1, before.completedCycles)
        assertEquals(6000.0, before.remainingPayableBalance, 0.001)

        // Edit day #5 from Present to Absent
        val edited = baseRecords.map { rec ->
            if (rec.id == 5L) rec.copy(attendanceStatus = AttendanceStatus.ABSENT, countsTowardCycle = false, dayWeight = 0.0)
            else rec
        }
        val after = SalaryCalculator.calculateTeacherSummary(teacher, edited, emptyList())
        assertEquals(11.0, after.totalEligibleDays, 0.001)
        assertEquals(0, after.completedCycles)
        assertEquals(11.0, after.carryForwardDays, 0.001)
        assertEquals(1.0, after.remainingDaysForNextCycle, 0.001)
        assertEquals(0.0, after.earnedFromCompletedCycles, 0.001)
    }

    @Test
    fun `half day precision and advance payment credit`() {
        val teacher = makeTeacher(requiredDays = 12, salaryPerCycle = 6000.0)
        val records = (1..11).map { d -> makeRecord(d.toLong(), year = 2026, month = 12, day = d) } + listOf(
            makeRecord(12L, year = 2026, month = 12, day = 15, completion = CompletionStatus.PARTIAL, weight = 0.5),
            makeRecord(13L, year = 2026, month = 12, day = 16, completion = CompletionStatus.PARTIAL, weight = 0.5)
        )
        val advance = listOf(
            PaymentTransaction(
                id = 1L, teacherId = 1L,
                dateEpochDay = LedgerDate(2026, 12, 16).epochDay,
                amount = 7500.0,
                paymentType = PaymentType.ADVANCE_PAYMENT
            )
        )

        val summary = SalaryCalculator.calculateTeacherSummary(teacher, records, advance)
        assertEquals(12.0, summary.totalEligibleDays, 0.001)
        assertEquals(1, summary.completedCycles)
        assertEquals(1500.0, summary.advanceCredit, 0.001)
        assertEquals(-1500.0, summary.remainingPayableBalance, 0.001)
        assertEquals("Advance paid", summary.statusLabel)
    }

    @Test
    fun `adjustments add and deduct properly`() {
        val teacher = makeTeacher(requiredDays = 10, salaryPerCycle = 5000.0, openingDue = 1000.0)
        val records = (1..10).map { d -> makeRecord(d.toLong(), year = 2026, month = 12, day = d) }
        val txs = listOf(
            PaymentTransaction(id = 1L, teacherId = 1L, dateEpochDay = LedgerDate(2026, 12, 11).epochDay, amount = 500.0, paymentType = PaymentType.ADJUSTMENT_ADD),
            PaymentTransaction(id = 2L, teacherId = 1L, dateEpochDay = LedgerDate(2026, 12, 12).epochDay, amount = 200.0, paymentType = PaymentType.ADJUSTMENT_DEDUCT),
            PaymentTransaction(id = 3L, teacherId = 1L, dateEpochDay = LedgerDate(2026, 12, 13).epochDay, amount = 3000.0, paymentType = PaymentType.PARTIAL_PAYMENT)
        )

        val summary = SalaryCalculator.calculateTeacherSummary(teacher, records, txs)
        // 1000 opening + 5000 cycle + 500 add - 200 deduct = 6300 obligation; - 3000 paid = 3300 due
        assertEquals(6300.0, summary.totalObligationCompleted, 0.001)
        assertEquals(3300.0, summary.remainingPayableBalance, 0.001)
    }

    @Test
    fun `ledger date epoch roundtrip including leap year`() {
        val dates = listOf(
            LedgerDate(2024, 2, 29),
            LedgerDate(2026, 12, 31),
            LedgerDate(2027, 1, 1),
            LedgerDate(2028, 2, 29)
        )
        for (d in dates) {
            val restored = LedgerDate.fromEpochDay(d.epochDay)
            assertEquals(d, restored)
        }
        assertEquals(LedgerDate(2027, 1, 1), LedgerDate(2026, 12, 31).plusDays(1))
        assertEquals(LedgerDate(2027, 1, 15), LedgerDate(2026, 12, 15).plusMonths(1))
    }
}
