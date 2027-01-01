package com.tutionpay

import androidx.test.core.app.ApplicationProvider
import com.tutionpay.data.backup.TutionPayBackupManager
import com.tutionpay.data.backup.TutionPayBackupSnapshot
import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.FeeObligationEntity
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.data.export.PdfExportRequest
import com.tutionpay.data.export.TutionPayPdfEngine
import com.tutionpay.data.notifications.SmartReminderEngine
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationLanguageMode
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.ReportType
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TutionPayCoreTest {

    private val today = LedgerDate(2026, 12, 15)

    private fun makeStudent(
        id: Long,
        code: String = "TP-${id.toString().padStart(3, '0')}",
        name: String = "Student $id",
        monthlyFee: Long = 2000L,
        admitIso: String = "2026-10-01",
        dueDay: Int = 5,
        status: String = "active"
    ) = StudentEntity(
        id = id,
        studentCode = code,
        fullName = name,
        classLevel = "Class 10",
        primarySubject = "Mathematics",
        batchNameSnapshot = "Morning Batch",
        batchTimeSnapshot = "5 PM – 7 PM",
        admissionDateIso = admitIso,
        lifecycleStatus = status,
        monthlyFee = monthlyFee,
        dueDayOfMonth = dueDay
    )

    @Test
    fun phoneUtilsValidatesAndFormatsBangladeshNumbers() {
        assertEquals("+8801701234567", PhoneUtils.normalize("01701-234567"))
        assertTrue(PhoneUtils.isValid("01701234567"))
        assertTrue(PhoneUtils.isValid("+8801812345678"))
        assertFalse(PhoneUtils.isValid("12345"))
        assertEquals("+880 1701-234567", PhoneUtils.formatDisplay("01701234567"))
    }

    @Test
    fun emptyDatabaseProducesZeroDashboardMetrics() {
        val metrics = TuitionFinanceCalculator.computeDashboardMetrics(
            students = emptyList(),
            batches = emptyList(),
            obligations = emptyList(),
            payments = emptyList(),
            selectedYearMonthKey = today.yearMonthKey,
            today = today
        )
        assertEquals(0, metrics.totalStudents)
        assertEquals(0L, metrics.currentMonth.expectedTotal)
        assertEquals(0L, metrics.currentMonth.collectedTotal)
        assertEquals(0L, metrics.totalOutstandingAllTime)
        assertEquals(0, metrics.currentMonth.collectionPercent)
    }

    @Test
    fun derivesPaidPartialOverdueAdvanceWaivedAndInactiveStrictly() {
        val sPaid = makeStudent(1, monthlyFee = 2000L)
        val sPartial = makeStudent(2, monthlyFee = 2000L)
        val sOverdue = makeStudent(3, monthlyFee = 2000L, dueDay = 5)
        val sUnpaid = makeStudent(4, monthlyFee = 2000L, dueDay = 25)
        val sWaived = makeStudent(5, monthlyFee = 2000L)
        val sInactive = makeStudent(6, monthlyFee = 2000L, status = "inactive")

        val ym = today.yearMonthKey
        val obligations = listOf(
            FeeObligationEntity(1, 5, ym, 2000L, "2026-12-05", isWaived = true, waivedReason = "Scholarship")
        )
        val payments = listOf(
            // Two partial payments for student 1 totaling 2000 -> PAID
            PaymentTransactionEntity(1, 1, ym, 1200L, "2026-12-02", "cash", "RCP-1"),
            PaymentTransactionEntity(2, 1, ym, 800L, "2026-12-10", "bkash", "RCP-2"),
            // Student 2 paid 1000 -> PARTIAL
            PaymentTransactionEntity(3, 2, ym, 1000L, "2026-12-04", "nagad", "RCP-3"),
            // Student 3 had a payment that was reversed -> excluded -> OVERDUE
            PaymentTransactionEntity(4, 3, ym, 2000L, "2026-12-03", "cash", "RCP-4", isReversed = true, reversedReason = "Wrong student")
        )

        val snap1 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sPaid, null, ym, today, obligations, payments)
        val snap2 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sPartial, null, ym, today, obligations, payments)
        val snap3 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sOverdue, null, ym, today, obligations, payments)
        val snap4 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sUnpaid, null, ym, today, obligations, payments)
        val snap5 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sWaived, null, ym, today, obligations, payments)
        val snap6 = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(sInactive, null, ym, today, obligations, payments)

        assertEquals(PaymentStatus.PAID, snap1.status)
        assertEquals(0L, snap1.balanceDue)
        assertEquals(PaymentStatus.PARTIAL, snap2.status)
        assertEquals(1000L, snap2.balanceDue)
        assertEquals(PaymentStatus.OVERDUE, snap3.status)
        assertEquals(2000L, snap3.balanceDue)
        assertEquals(PaymentStatus.UNPAID, snap4.status)
        assertEquals(PaymentStatus.WAIVED, snap5.status)
        assertEquals(0L, snap5.balanceDue)
        assertEquals(PaymentStatus.INACTIVE, snap6.status)
    }

    @Test
    fun changingCurrentMonthlyFeeDoesNotRewritePastObligation() {
        val updatedStudent = makeStudent(1, monthlyFee = 3500L) // raised fee from 2000 -> 3500
        val pastObligation = listOf(FeeObligationEntity(1, 1, 202611, 2000L, "2026-11-05"))
        val pastPayment = listOf(PaymentTransactionEntity(1, 1, 202611, 2000L, "2026-11-04", "cash", "RCP-OLD"))

        val novSnap = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(updatedStudent, null, 202611, today, pastObligation, pastPayment)
        val decSnap = TuitionFinanceCalculator.deriveStudentMonthlySnapshot(updatedStudent, null, 202612, today, pastObligation, pastPayment)

        assertEquals(2000L, novSnap.expectedFee)
        assertEquals(PaymentStatus.PAID, novSnap.status)
        assertEquals(3500L, decSnap.expectedFee)
    }

    @Test
    fun paginationSplitsTenStudentsIntoTwoPages() {
        val snaps = (1L..10L).map { id ->
            TuitionFinanceCalculator.deriveStudentMonthlySnapshot(
                makeStudent(id), null, today.yearMonthKey, today, emptyList(), emptyList()
            )
        }
        val pages = TuitionFinanceCalculator.paginateStudentDataReport(snaps, firstPageCapacity = 6, subsequentPageCapacity = 10)
        assertEquals(2, pages.size)
        assertEquals(6, pages[0].items.size)
        assertEquals(4, pages[1].items.size)
    }

    @Test
    fun backupJsonRoundTripPreservesAllRecords() {
        val snap = TutionPayBackupSnapshot(
            categories = listOf(CategoryEntity(1, "Class 10", "class", 0, true)),
            batches = listOf(BatchEntity(1, "Excellence Batch", "Class 10", "Math", "Mon–Sat", "5 PM", "7 PM")),
            scheduleSlots = emptyList(),
            students = listOf(makeStudent(1, name = "Amina Akter", monthlyFee = 2500L)),
            obligations = listOf(FeeObligationEntity(1, 1, 202612, 2500L, "2026-12-05")),
            payments = listOf(PaymentTransactionEntity(1, 1, 202612, 1500L, "2026-12-06", "bkash", "RCP-202612-0001")),
            receipts = listOf(PaymentReceiptEntity(1, "RCP-202612-0001", 1, 1, "Amina Akter", "TP-001", 202612, 1500L, 1000L, "2026-12-06", "bkash", "Teacher", "")),
            attendance = listOf(AttendanceEntity(1, 1, 1, "Math", "2026-12-06", "present"))
        )
        val json = TutionPayBackupManager.toJson(snap)
        val restored = TutionPayBackupManager.fromJson(json)
        assertEquals(1, restored.students.size)
        assertEquals("Amina Akter", restored.students[0].fullName)
        assertEquals(1500L, restored.payments[0].amount)
        assertEquals("RCP-202612-0001", restored.receipts[0].receiptNumber)
    }

    @Test
    fun currencyFormattingUsesSouthAsianGroupingAndBengaliDigits() {
        assertEquals("৳1,25,000", formatCurrency(125000L, "৳", false))
        assertEquals("৳২৫,০০০", formatCurrency(25000L, "৳", true))
    }

    @Test
    fun pdfBrandAssetsFontsAndMultiPagePlanLoadCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val logo = android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.img_tution_pay_logo)
        val seal = android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.img_tution_pay_seal)
        assertTrue(logo != null && logo.width > 0)
        assertTrue(seal != null && seal.width > 0)
        assertTrue(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.lobster) != null)
        assertTrue(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.great_vibes) != null)
        assertTrue(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.playfair_display) != null)
        assertTrue(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.cinzel) != null)
        assertTrue(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.noto_sans_bengali_700) != null)

        val students = (1L..16L).map { makeStudent(it, name = "Learner $it", monthlyFee = 2000L) }
        val snaps = students.map {
            TuitionFinanceCalculator.deriveStudentMonthlySnapshot(it, null, today.yearMonthKey, today, emptyList(), emptyList())
        }
        val pages = TuitionFinanceCalculator.paginateStudentDataReport(snaps, firstPageCapacity = 6, subsequentPageCapacity = 10)
        assertEquals(2, pages.size)
        assertEquals(6, pages[0].items.size)
        assertEquals(10, pages[1].items.size)
        assertEquals(0, pages[0].pageIndex)
        assertEquals(1, pages[1].pageIndex)
        assertEquals(2, pages[0].totalPages)
        assertEquals(2, pages[1].totalPages)

        // Verify next student code & receipt number helpers are deterministic
        assertEquals("TP-017", TuitionFinanceCalculator.nextStudentCode(students.map { it.studentCode }))
        assertEquals(
            "RCP-202612-0002",
            TuitionFinanceCalculator.nextReceiptNumber(202612, listOf("RCP-202612-0001"))
        )
    }

    @Test
    fun fiveBatchesSeventyFiveStudentsBatchWiseAndOverallTotalsMatch() {
        val batches = (1L..5L).map { id ->
            BatchEntity(id = id, name = "Batch $id", classLevel = "Class ${5 + id}", subject = "Math")
        }
        val students = mutableListOf<StudentEntity>()
        val payments = mutableListOf<PaymentTransactionEntity>()
        var sId = 1L
        var pId = 1L
        val ym = today.yearMonthKey

        // 5 batches x 15 students = 75 students, each 2000৳/month -> 150,000৳ expected total
        for (batch in batches) {
            for (i in 1..15) {
                students.add(makeStudent(sId, monthlyFee = 2000L).copy(batchId = batch.id, batchNameSnapshot = batch.name))
                when {
                    i <= 10 -> payments.add(PaymentTransactionEntity(pId++, sId, ym, 2000L, "2026-12-04", "cash", "RCP-$pId")) // 10 paid = 20,000
                    i <= 12 -> payments.add(PaymentTransactionEntity(pId++, sId, ym, 1000L, "2026-12-06", "bkash", "RCP-$pId")) // 2 partial = 2,000
                    else -> Unit // 3 overdue = 6,000 due
                }
                sId++
            }
        }

        val metrics = TuitionFinanceCalculator.computeDashboardMetrics(
            students = students,
            batches = batches,
            obligations = emptyList(),
            payments = payments,
            selectedYearMonthKey = ym,
            today = today
        )

        assertEquals(75, metrics.totalStudents)
        assertEquals(5, metrics.batchCollections.size)
        assertEquals(150_000L, metrics.currentMonth.expectedTotal)
        assertEquals(110_000L, metrics.currentMonth.collectedTotal)
        assertEquals(40_000L, metrics.currentMonth.remainingDue)
        assertEquals(50, metrics.currentMonth.paidCount)
        assertEquals(10, metrics.currentMonth.partialCount)
        assertEquals(15, metrics.currentMonth.overdueCount)

        // Each batch must match exact 30,000 expected, 22,000 collected, 8,000 outstanding (73%)
        metrics.batchCollections.forEach { bc ->
            assertEquals(15, bc.studentCount)
            assertEquals(30_000L, bc.expectedTotal)
            assertEquals(22_000L, bc.collectedTotal)
            assertEquals(8_000L, bc.outstandingTotal)
            assertEquals(10, bc.paidCount)
            assertEquals(2, bc.partialCount)
            assertEquals(3, bc.overdueCount)
            assertEquals(73, bc.collectionPercent)
        }
    }

    @Test
    fun smartReminderQuietHoursHandlesOvernightAndDaytimeRanges() {
        val overnight = NotificationPreferences(
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 7,
            quietEndMinute = 0
        )
        assertTrue(SmartReminderEngine.isInQuietHours(23, 15, overnight))
        assertTrue(SmartReminderEngine.isInQuietHours(6, 59, overnight))
        assertFalse(SmartReminderEngine.isInQuietHours(7, 0, overnight))
        assertFalse(SmartReminderEngine.isInQuietHours(14, 30, overnight))

        val disabled = overnight.copy(quietHoursEnabled = false)
        assertFalse(SmartReminderEngine.isInQuietHours(23, 15, disabled))
    }

    @Test
    fun smartReminderNeverNagsAboutAlreadyPaidAndCelebratesCompletion() {
        val s1 = makeStudent(1, name = "Amina", monthlyFee = 2000L, dueDay = 16)
        val payments = listOf(
            PaymentTransactionEntity(1, 1, today.yearMonthKey, 2000L, "2026-12-05", "cash", "RCP-1")
        )
        val alerts = SmartReminderEngine.evaluate(
            students = listOf(s1),
            batches = emptyList(),
            slots = emptyList(),
            obligations = emptyList(),
            payments = payments,
            attendance = emptyList(),
            prefs = NotificationPreferences(enabled = true, monthlyTuitionReminders = true, dueReminders = true, overdueAlerts = true),
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            today = today
        )
        assertTrue(alerts.none { it.category == "due" || it.category == "overdue" || it.category == "monthly_tuition" })
        val complete = alerts.firstOrNull { it.category == "monthly_complete" }
        assertTrue(complete != null)
        assertTrue(complete!!.body.contains("December"))
    }

    @Test
    fun smartReminderDeduplicatesSentKeysAndRespectsBengaliLanguageOverride() {
        val s1 = makeStudent(1, name = "Rafi", monthlyFee = 2000L, dueDay = 16)
        val prefs = NotificationPreferences(
            enabled = true,
            monthlyTuitionReminders = true,
            dueReminders = true,
            languageMode = NotificationLanguageMode.BENGALI
        )
        val firstRun = SmartReminderEngine.evaluate(
            students = listOf(s1),
            batches = emptyList(),
            slots = emptyList(),
            obligations = emptyList(),
            payments = emptyList(),
            attendance = emptyList(),
            prefs = prefs,
            appLanguage = AppLanguage.ENGLISH, // App is EN, Notification override is BN
            currencySymbol = "৳",
            today = today
        )
        assertTrue(firstRun.any { it.category == "due" })
        assertTrue(firstRun.first { it.category == "due" }.body.contains("আগামীকাল"))

        val sentKeys = firstRun.map { it.dedupKey }.toSet()
        val secondRun = SmartReminderEngine.evaluate(
            students = listOf(s1),
            batches = emptyList(),
            slots = emptyList(),
            obligations = emptyList(),
            payments = emptyList(),
            attendance = emptyList(),
            prefs = prefs,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            today = today,
            sentKeys = sentKeys
        )
        assertTrue(secondRun.isEmpty())
    }

    @Test
    fun batchTimeValuePreservesAmPmSortsChronologicallyAndFormatsBengali() {
        val sevenAm = BatchTimeValue.parse("7:00 AM")!!
        val sevenPm = BatchTimeValue.parse("7:00 PM")!!
        assertFalse(sevenAm.isPm)
        assertTrue(sevenPm.isPm)
        assertEquals(420, sevenAm.totalMinutes)
        assertEquals(1140, sevenPm.totalMinutes)
        assertEquals("7:00 AM", sevenAm.format(false))
        assertEquals("7:00 PM", sevenPm.format(false))
        assertEquals("৭:০০ PM", sevenPm.format(true))

        // 24-hour and boundary values
        assertEquals("7:00 PM", BatchTimeValue.parse("19:00")!!.formatCanonicalEn())
        assertEquals("12:30 AM", BatchTimeValue.parse("00:30")!!.formatCanonicalEn())
        assertEquals("12:00 PM", BatchTimeValue.parse("12:00")!!.formatCanonicalEn())
        assertEquals("12:00 AM", BatchTimeValue.parse("12:00 AM")!!.formatCanonicalEn())

        // Bengali period parsing & range display
        assertEquals("7:00 PM", BatchTimeValue.parse("সন্ধ্যা ৭:০০")!!.formatCanonicalEn())
        assertEquals("5:00 PM – 7:00 PM", BatchTimeValue.formatRange("17:00", "19:00", false))
        assertEquals("৫:০০ PM – ৭:০০ PM", BatchTimeValue.displayRangeString("5 PM - 7 PM", true))

        // Chronological sort places AM strictly before PM (never alphabetical)
        val unsorted = listOf("7:00 PM", "10:00 AM", "5:00 PM", "7:00 AM", "12:15 PM")
        val sorted = unsorted.sortedBy { BatchTimeValue.sortKey(it) }
        assertEquals(
            listOf("7:00 AM", "10:00 AM", "12:15 PM", "5:00 PM", "7:00 PM"),
            sorted
        )
    }
}
