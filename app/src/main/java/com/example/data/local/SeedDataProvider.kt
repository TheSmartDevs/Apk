package com.example.data.local

import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentMethod
import com.example.domain.PaymentType
import com.example.domain.SalaryMethod
import com.example.domain.ScheduleType

/**
 * Provides realistic initial starter data showcasing cross-month accumulation,
 * incomplete salary cycles (10/12), fixed 30-day cycles, and partial/advance payments.
 */
object SeedDataProvider {

    fun createStarterTutors(today: LedgerDate = LedgerDate.today()): Triple<
        List<TeacherEntity>,
        List<AttendanceRecordEntity>,
        List<PaymentTransactionEntity>
    > {
        val now = System.currentTimeMillis()
        val prevMonth = today.plusMonths(-1)
        val twoMonthsAgo = today.plusMonths(-2)

        val t1 = TeacherEntity(
            id = 1L,
            name = "Arif Hossain",
            designation = "Sir",
            subjectsCsv = "Mathematics||Physics",
            avatarColorHex = "#0E5A4C",
            avatarPath = null,
            phone = "+880 1711-000112",
            notes = "HSC & Olympiad prep. Cycle carries forward seamlessly across months.",
            salaryMethod = SalaryMethod.CUSTOM_DAYS.name,
            requiredDaysPerCycle = 12,
            salaryPerCycle = 6000.0,
            scheduleType = ScheduleType.SPECIFIC_WEEKDAYS.name,
            scheduleWeekdaysCsv = "1,3,5",
            preferredTime = "4:30 PM",
            isActive = true,
            openingCarryForwardDays = 0.0,
            openingBalanceDue = 0.0,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val t2 = TeacherEntity(
            id = 2L,
            name = "Nusrat Jahan",
            designation = "Madam",
            subjectsCsv = "English Literature||Grammar",
            avatarColorHex = "#B36B16",
            avatarPath = null,
            phone = "+880 1812-000245",
            notes = "Currently at 10/12 days — 2 more teaching days unlock Cycle 1.",
            salaryMethod = SalaryMethod.CUSTOM_DAYS.name,
            requiredDaysPerCycle = 12,
            salaryPerCycle = 5000.0,
            scheduleType = ScheduleType.ALTERNATE_DAY.name,
            scheduleWeekdaysCsv = "2,4,6",
            preferredTime = "6:00 PM",
            isActive = true,
            openingCarryForwardDays = 0.0,
            openingBalanceDue = 0.0,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val t3 = TeacherEntity(
            id = 3L,
            name = "Mahmudul Hasan",
            designation = "Sir",
            subjectsCsv = "Chemistry||Biology",
            avatarColorHex = "#2E5A88",
            avatarPath = null,
            phone = "+880 1915-000388",
            notes = "Fixed 30-day cycle tracking lab theory and problem sets.",
            salaryMethod = SalaryMethod.FIXED_DAYS.name,
            requiredDaysPerCycle = 30,
            salaryPerCycle = 9000.0,
            scheduleType = ScheduleType.EVERY_DAY.name,
            scheduleWeekdaysCsv = "1,2,3,4,5,6,7",
            preferredTime = "7:30 PM",
            isActive = true,
            openingCarryForwardDays = 0.0,
            openingBalanceDue = 1500.0,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val t4 = TeacherEntity(
            id = 4L,
            name = "Farhana Yasmin",
            designation = "Madam",
            subjectsCsv = "ICT||Higher Math",
            avatarColorHex = "#5E4B8B",
            avatarPath = null,
            phone = "+880 1618-000490",
            notes = "Flexible weekend & evening sessions with advance paid.",
            salaryMethod = SalaryMethod.CUSTOM_DAYS.name,
            requiredDaysPerCycle = 8,
            salaryPerCycle = 4000.0,
            scheduleType = ScheduleType.FLEXIBLE.name,
            scheduleWeekdaysCsv = "5,6",
            preferredTime = "3:00 PM",
            isActive = true,
            openingCarryForwardDays = 0.0,
            openingBalanceDue = 0.0,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val attendance = mutableListOf<AttendanceRecordEntity>()

        fun addDay(
            teacherId: Long,
            date: LedgerDate,
            subject: String,
            status: AttendanceStatus = AttendanceStatus.PRESENT,
            completion: CompletionStatus = CompletionStatus.COMPLETED,
            weight: Double = 1.0,
            note: String = ""
        ) {
            attendance.add(
                AttendanceRecordEntity(
                    id = 0,
                    teacherId = teacherId,
                    dateEpochDay = date.epochDay,
                    subject = subject,
                    attendanceStatus = status.name,
                    completionStatus = completion.name,
                    countsTowardCycle = status.eligibleByDefault && weight > 0.0,
                    dayWeight = weight,
                    notes = note,
                    updatedAtMillis = now
                )
            )
        }

        // Teacher 1 (Arif Sir - 12-day cycle):
        // 10 days in previous month + 2 days early this month = 12/12 CROSS-MONTH Cycle 1!
        // Plus 4 more days this month = Cycle 2 at 4/12.
        listOf(3, 5, 7, 10, 12, 14, 17, 19, 21, 24).forEachIndexed { idx, day ->
            val clamped = day.coerceAtMost(LedgerDate.daysInMonth(prevMonth.year, prevMonth.month))
            addDay(
                1L,
                LedgerDate(prevMonth.year, prevMonth.month, clamped),
                if (idx % 2 == 0) "Mathematics" else "Physics",
                note = if (idx == 9) "Completed 10th day before month-end" else ""
            )
        }
        // Carry into current month: 2 days complete Cycle 1 (10 + 2 = 12!), then 4 days toward Cycle 2
        val currentMonthDaysT1 = listOf(2, 4, 7, 9, 12, 14).filter { it <= today.day }
        val t1ThisMonth = if (currentMonthDaysT1.size >= 6) currentMonthDaysT1 else (1..6).map { offset ->
            (today.day - (6 - offset)).coerceAtLeast(1)
        }.distinct()
        t1ThisMonth.forEachIndexed { idx, day ->
            addDay(
                1L,
                LedgerDate(today.year, today.month, day),
                if (idx % 2 == 0) "Physics" else "Mathematics",
                note = if (idx == 1) "Cross-month Cycle 1 completed (10 + 2 = 12)" else ""
            )
        }

        // Teacher 2 (Nusrat Madam - 12-day cycle):
        // EXACT prompt scenario: 10/12 completed across previous + current month! 2 remaining!
        listOf(4, 8, 11, 15, 18, 22, 26).forEachIndexed { idx, day ->
            val clamped = day.coerceAtMost(LedgerDate.daysInMonth(prevMonth.year, prevMonth.month))
            addDay(
                2L,
                LedgerDate(prevMonth.year, prevMonth.month, clamped),
                if (idx % 2 == 0) "English Literature" else "Grammar"
            )
        }
        val t2Current = (1..3).map { i -> (today.day - (3 - i) * 2).coerceIn(1, today.day) }.distinct()
        val extraNeeded = 3 - t2Current.size
        t2Current.forEachIndexed { idx, day ->
            addDay(
                2L,
                LedgerDate(today.year, today.month, day),
                if (idx % 2 == 0) "Grammar" else "English Literature",
                note = if (idx == t2Current.lastIndex) "2 classes remaining for Cycle 1" else ""
            )
        }
        if (extraNeeded > 0) {
            for (k in 1..extraNeeded) {
                addDay(2L, LedgerDate(prevMonth.year, prevMonth.month, (27 + k).coerceAtMost(LedgerDate.daysInMonth(prevMonth.year, prevMonth.month))), "Grammar")
            }
        }
        // One absent record for realism (0 credit)
        val absentDate = prevMonth.endOfMonth().minusDays(2)
        if (attendance.none { it.teacherId == 2L && it.dateEpochDay == absentDate.epochDay }) {
            addDay(2L, absentDate, "English Literature", AttendanceStatus.ABSENT, CompletionStatus.INCOMPLETE, 0.0, "Teacher unwell — rescheduled")
        }

        // Teacher 3 (Mahmudul Sir - Fixed 30-day cycle): 22 completed days across 2 months
        listOf(2, 5, 9, 13, 17, 20, 24, 27).forEachIndexed { idx, d ->
            addDay(3L, LedgerDate(twoMonthsAgo.year, twoMonthsAgo.month, d.coerceAtMost(LedgerDate.daysInMonth(twoMonthsAgo.year, twoMonthsAgo.month))), if (idx % 2 == 0) "Chemistry" else "Biology")
        }
        listOf(2, 4, 7, 10, 13, 16, 19, 22, 25, 28).forEachIndexed { idx, d ->
            addDay(3L, LedgerDate(prevMonth.year, prevMonth.month, d.coerceAtMost(LedgerDate.daysInMonth(prevMonth.year, prevMonth.month))), if (idx % 2 == 0) "Biology" else "Chemistry")
        }
        listOf(1, 3, 6, 8).forEachIndexed { idx, d ->
            addDay(3L, LedgerDate(today.year, today.month, d.coerceAtMost(today.day.coerceAtLeast(1))), "Chemistry")
        }

        // Teacher 4 (Farhana Madam - 8-day cycle): 10 completed days -> 1 full cycle + 2/8 active!
        listOf(5, 10, 14, 19, 23, 27).forEachIndexed { idx, d ->
            addDay(4L, LedgerDate(prevMonth.year, prevMonth.month, d.coerceAtMost(LedgerDate.daysInMonth(prevMonth.year, prevMonth.month))), if (idx % 2 == 0) "ICT" else "Higher Math")
        }
        listOf(2, 5, 8, 11).forEachIndexed { idx, d ->
            val targetDay = (today.day - (3 - idx) * 2).coerceIn(1, today.day)
            val date = LedgerDate(today.year, today.month, targetDay)
            if (attendance.none { it.teacherId == 4L && it.dateEpochDay == date.epochDay }) {
                addDay(4L, date, if (idx % 2 == 0) "Higher Math" else "ICT")
            }
        }

        // Ensure strict uniqueness on (teacherId, dateEpochDay)
        val dedupedAttendance = attendance.distinctBy { it.teacherId to it.dateEpochDay }

        val payments = listOf(
            // Partial payment on Arif Sir's completed Cycle 1 (6,000 due, 3,500 paid -> 2,500 remaining!)
            PaymentTransactionEntity(
                id = 0,
                teacherId = 1L,
                dateEpochDay = today.minusDays(1).epochDay,
                amount = 3500.0,
                paymentType = PaymentType.PARTIAL_PAYMENT.name,
                cycleNumber = 1,
                paymentMethod = PaymentMethod.MOBILE_BANKING.name,
                referenceNote = "Partial settlement for Cycle 1 (bKash)",
                createdAtMillis = now
            ),
            // Advance given to Nusrat Madam while cycle is still incomplete (10/12)
            PaymentTransactionEntity(
                id = 0,
                teacherId = 2L,
                dateEpochDay = today.minusDays(2).epochDay,
                amount = 1000.0,
                paymentType = PaymentType.ADVANCE_PAYMENT.name,
                cycleNumber = null,
                paymentMethod = PaymentMethod.CASH.name,
                referenceNote = "Small advance prior to completing Cycle 1",
                createdAtMillis = now
            ),
            // Farhana Madam's Cycle 1 fully settled
            PaymentTransactionEntity(
                id = 0,
                teacherId = 4L,
                dateEpochDay = today.minusDays(3).epochDay,
                amount = 4000.0,
                paymentType = PaymentType.CYCLE_PAYMENT.name,
                cycleNumber = 1,
                paymentMethod = PaymentMethod.BANK_TRANSFER.name,
                referenceNote = "Full settlement for Cycle 1",
                createdAtMillis = now
            )
        )

        return Triple(listOf(t1, t2, t3, t4), dedupedAttendance, payments)
    }
}
