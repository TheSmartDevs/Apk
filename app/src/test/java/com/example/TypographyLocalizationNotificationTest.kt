package com.example

import com.example.domain.AppLanguage
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.SalaryMethod
import com.example.domain.Teacher
import com.example.notifications.PaymentReminderManager
import com.example.notifications.ReminderKind
import com.example.ui.i18n.BanglaStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.formatLocalizedMoney
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedMonthName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypographyLocalizationNotificationTest {

    @Test
    fun banglaDigitsAndMoneyFormatting() {
        assertEquals("১২,৭৫০", "12,750".localizedDigits(AppLanguage.BANGLA))
        assertEquals("৳১২,৭৫০", formatLocalizedMoney(12750.0, "৳", AppLanguage.BANGLA))
        assertEquals("৳12,750", formatLocalizedMoney(12750.0, "৳", AppLanguage.ENGLISH))
        assertEquals("ডিসেম্বর", localizedMonthName(12, AppLanguage.BANGLA))
        assertEquals("১২শ শ্রেণি (এইচএসসি)", localizedClassOption("Class 12 (HSC)", AppLanguage.BANGLA))
    }

    @Test
    fun banglaAndEnglishStringsAreNonBlank() {
        assertFalse(EnglishStrings.navHome.isBlank())
        assertFalse(BanglaStrings.navHome.isBlank())
        assertFalse(BanglaStrings.onboardingHeading.isBlank())
        assertFalse(BanglaStrings.notifDialogTitle.isBlank())
        assertFalse(BanglaStrings.totalPaid.isBlank())
    }

    @Test
    fun reminderEvaluatorDetectsOverdueAndUpcomingProperly() {
        val today = LedgerDate(2026, 12, 31)
        val overdueTeacher = Teacher(
            id = 1L,
            name = "Rahim",
            designation = "Sir",
            salaryMethod = SalaryMethod.CUSTOM_DAYS,
            requiredDaysPerCycle = 2,
            salaryPerCycle = 2000.0
        )
        val upcomingTeacher = Teacher(
            id = 2L,
            name = "Karim",
            designation = "Sir",
            salaryMethod = SalaryMethod.CUSTOM_DAYS,
            requiredDaysPerCycle = 4,
            salaryPerCycle = 3000.0
        )
        val attendance = listOf(
            // Rahim completed 2/2 -> overdue
            AttendanceRecord(1L, 1L, today.epochDay - 2, "Math", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0),
            AttendanceRecord(2L, 1L, today.epochDay - 1, "Math", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0),
            // Karim completed 3/4 -> 1 day left -> upcoming
            AttendanceRecord(3L, 2L, today.epochDay - 3, "Physics", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0),
            AttendanceRecord(4L, 2L, today.epochDay - 2, "Physics", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0),
            AttendanceRecord(5L, 2L, today.epochDay - 1, "Physics", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0)
        )
        val summaries = listOf(
            SalaryCalculator.calculateTeacherSummary(overdueTeacher, attendance, emptyList()),
            SalaryCalculator.calculateTeacherSummary(upcomingTeacher, attendance, emptyList())
        )

        val candidatesBn = PaymentReminderManager.buildReminderCandidates(
            summaries = summaries,
            currencySymbol = "৳",
            language = AppLanguage.BANGLA,
            upcomingEnabled = true,
            overdueEnabled = true,
            today = today
        )
        assertEquals(2, candidatesBn.size)
        val overdue = candidatesBn.first { it.teacherId == 1L }
        val upcoming = candidatesBn.first { it.teacherId == 2L }
        assertEquals(ReminderKind.OVERDUE, overdue.kind)
        assertTrue(overdue.body.contains("৳২,০০০"))
        assertEquals("teacher_detail/1", overdue.deepLinkRoute)
        assertEquals(ReminderKind.UPCOMING, upcoming.kind)
        assertTrue(upcoming.body.contains("১"))
        assertEquals("teacher_detail/2", upcoming.deepLinkRoute)
    }

    @Test
    fun reminderEvaluatorRespectsToggleDisables() {
        val today = LedgerDate(2026, 12, 31)
        val teacher = Teacher(
            id = 5L,
            name = "Salma",
            designation = "Madam",
            salaryMethod = SalaryMethod.CUSTOM_DAYS,
            requiredDaysPerCycle = 2,
            salaryPerCycle = 2500.0
        )
        val attendance = listOf(
            AttendanceRecord(1L, 5L, today.epochDay - 1, "English", AttendanceStatus.PRESENT, CompletionStatus.COMPLETED, true, 1.0)
        )
        val summary = SalaryCalculator.calculateTeacherSummary(teacher, attendance, emptyList())
        val disabled = PaymentReminderManager.buildReminderCandidates(
            summaries = listOf(summary),
            currencySymbol = "৳",
            language = AppLanguage.ENGLISH,
            upcomingEnabled = false,
            overdueEnabled = false,
            today = today
        )
        assertTrue(disabled.isEmpty())
    }
}
