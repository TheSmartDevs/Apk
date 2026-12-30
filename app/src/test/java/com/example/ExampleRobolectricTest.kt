package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupManager
import com.example.data.local.SeedDataProvider
import com.example.data.repository.FullBackupPayload
import com.example.domain.SalaryCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches TutorLedger`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("TutorLedger", context.getString(R.string.app_name))
    }

    @Test
    fun `starter tutors demonstrate cross-month completion and incomplete 10 of 12 cycle`() {
        val (teacherEntities, attEntities, payEntities) = SeedDataProvider.createStarterTutors()
        val teachers = teacherEntities.map { it.toDomain() }
        val attendance = attEntities.map { it.toDomain() }
        val payments = payEntities.map { it.toDomain() }

        // Arif Sir (id=1): 12-day cycle, cross-month completed Cycle 1 + partial payment
        val arif = teachers.first { it.id == 1L }
        val arifSummary = SalaryCalculator.calculateTeacherSummary(arif, attendance, payments)
        assertTrue("Arif should have at least 1 completed cycle", arifSummary.completedCycles >= 1)
        assertTrue("Arif Cycle 1 should span multiple months", arifSummary.cycles.first().isCrossMonth)

        // Nusrat Madam (id=2): 12-day cycle, incomplete 10/12 cycle
        val nusrat = teachers.first { it.id == 2L }
        val nusratSummary = SalaryCalculator.calculateTeacherSummary(nusrat, attendance, payments)
        assertEquals(0, nusratSummary.completedCycles)
        assertEquals(10.0, nusratSummary.carryForwardDays, 0.001)
        assertEquals(2.0, nusratSummary.remainingDaysForNextCycle, 0.001)
        assertTrue(nusratSummary.hasIncompleteCycle)
    }

    @Test
    fun `json backup and csv export preserve all records accurately`() {
        val (teacherEntities, attEntities, payEntities) = SeedDataProvider.createStarterTutors()
        val teachers = teacherEntities.map { it.toDomain() }
        val attendance = attEntities.map { it.toDomain() }
        val payments = payEntities.map { it.toDomain() }

        val json = BackupManager.serializeToJson(
            FullBackupPayload(
                currencySymbol = "৳",
                teachers = teachers,
                attendanceRecords = attendance,
                paymentTransactions = payments
            )
        )
        val parsed = BackupManager.parseFromJson(json).getOrThrow()
        assertEquals("৳", parsed.currencySymbol)
        assertEquals(teachers.size, parsed.teachers.size)
        assertEquals(attendance.size, parsed.attendanceRecords.size)
        assertEquals(payments.size, parsed.paymentTransactions.size)

        val csv = BackupManager.exportAttendanceCsv(teachers, attendance)
        assertTrue(csv.startsWith("Date,Teacher,Designation,Subject"))
        assertTrue(csv.lines().size >= attendance.size + 1)
    }
}
