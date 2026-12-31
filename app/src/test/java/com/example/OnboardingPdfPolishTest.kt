package com.example

import com.example.data.export.CycleRowData
import com.example.data.export.HistoryRowData
import com.example.data.export.PageBlock
import com.example.data.export.PdfPaginationPlanner
import com.example.data.export.PdfTemplateArt
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.PhoneUtils
import com.example.domain.UserProfile
import com.example.ui.i18n.BanglaStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.localizedDateLong
import com.example.ui.i18n.localizedReportDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPdfPolishTest {

    @Test
    fun phoneUtils_validatesAndFormatsBangladeshNumbers() {
        assertTrue(PhoneUtils.isValid("01701234567"))
        assertTrue(PhoneUtils.isValid("+8801701234567"))
        assertTrue(PhoneUtils.isValid("+880 1812-345678"))
        assertTrue(PhoneUtils.isValid("8801911223344"))
        assertEquals("+8801701234567", PhoneUtils.normalize("01701 234567"))
        assertEquals("+880 1701-234567", PhoneUtils.formatDisplay("01701234567"))
        assertEquals("+880 1812-345678", PhoneUtils.formatDisplay("+8801812345678"))

        // Invalid numbers
        assertFalse(PhoneUtils.isValid(""))
        assertFalse(PhoneUtils.isValid("01234567890")) // invalid BD prefix
        assertFalse(PhoneUtils.isValid("0171234"))     // too short
        assertFalse(PhoneUtils.isValid("abc123456"))

        // Legacy empty profile graceful display
        assertEquals("", PhoneUtils.formatDisplay(""))
        val legacy = UserProfile(fullName = "Rahim", academicClass = "Class 10 (SSC)", dateOfBirthEpochDay = 14000L)
        assertTrue(legacy.isComplete)
        assertEquals("", legacy.formattedPhone)
    }

    @Test
    fun ledgerDate_handlesLeapYearsAndFutureBirthdaysSafely() {
        assertTrue(LedgerDate.isLeapYear(2000))
        assertTrue(LedgerDate.isLeapYear(2004))
        assertTrue(LedgerDate.isLeapYear(2024))
        assertFalse(LedgerDate.isLeapYear(1900))
        assertFalse(LedgerDate.isLeapYear(2025))
        assertEquals(29, LedgerDate.daysInMonth(2024, 2))
        assertEquals(28, LedgerDate.daysInMonth(2025, 2))

        val leapBirthday = LedgerDate(2004, 2, 29)
        assertEquals(leapBirthday, LedgerDate.fromEpochDay(leapBirthday.epochDay))
        assertEquals("29 February 2004", localizedDateLong(leapBirthday, AppLanguage.ENGLISH))
        assertEquals("২৯ ফেব্রুয়ারি ২০০৪", localizedDateLong(leapBirthday, AppLanguage.BANGLA))
        assertEquals("31 December, 2026", localizedReportDate(LedgerDate(2026, 12, 31), AppLanguage.ENGLISH))
        assertEquals("৩১ ডিসেম্বর, ২০২৬", localizedReportDate(LedgerDate(2026, 12, 31), AppLanguage.BANGLA))
    }

    @Test
    fun pdfPaginationPlanner_singlePageAndMultiPageAccurate() {
        // Empty still yields 1 branded summary page
        val emptyPlan = PdfPaginationPlanner.plan(emptyList(), emptyList())
        assertEquals(1, emptyPlan.size)
        assertTrue(emptyPlan.first().isFirstPage)

        // Small report (3 cycles + 3 history) fits on Page 1
        val smallCycles = (1..3).map {
            CycleRowData("$it", "Jan 2027", "12/12", true, "Complete", "৳1,000", "—")
        }
        val smallHistory = (1..3).map {
            HistoryRowData("Jan $it, 2027", "Math", true, "Present", "Completed", "+৳500", "—")
        }
        val singlePlan = PdfPaginationPlanner.plan(smallCycles, smallHistory)
        assertEquals(1, singlePlan.size)
        assertEquals(2, singlePlan.first().blocks.size)

        // Large report splits cleanly across multiple pages with continuation flags
        val manyHistory = (1..60).map {
            HistoryRowData("Jan ${(it % 28) + 1}, 2027", "Physics", true, "Present", "Completed", "+৳500", "—")
        }
        val multiPlan = PdfPaginationPlanner.plan(smallCycles, manyHistory)
        assertTrue("Expected multi-page plan for 60 history rows", multiPlan.size >= 3)
        assertEquals(1, multiPlan.first().pageNumber)
        assertEquals(multiPlan.size, multiPlan.last().pageNumber)
        val hasContinuation = multiPlan.drop(1).flatMap { it.blocks }
            .any { it is PageBlock.HistoryTable && it.isContinuation }
        assertTrue("Expected continuation header flag on subsequent history pages", hasContinuation)
    }

    @Test
    fun pdfFooterCreditsAndBilingualStringsAreExact() {
        assertEquals("Powered by Tutor Pay Technology", PdfTemplateArt.FOOTER_TECH_LINE_1)
        assertEquals("A360 Development Team", PdfTemplateArt.FOOTER_TECH_LINE_2)

        assertTrue(EnglishStrings.stepWelcomeTitle.contains("Tutor Pay"))
        assertTrue(BanglaStrings.stepWelcomeTitle.contains("টিউটর পে"))
        assertEquals("Choose PDF Language", EnglishStrings.choosePdfLanguage)
        assertEquals("পিডিএফের ভাষা নির্বাচন করুন", BanglaStrings.choosePdfLanguage)
        assertEquals("Your birthday", EnglishStrings.yourBirthday)
        assertEquals("আপনার জন্মতারিখ", BanglaStrings.yourBirthday)
    }
}
