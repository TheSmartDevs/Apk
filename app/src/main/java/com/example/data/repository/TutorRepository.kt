package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.CalculationSnapshotEntity
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.SeedDataProvider
import com.example.data.local.TeacherEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.AppPreferences
import com.example.domain.AttendanceRecord
import com.example.domain.CalculationSnapshot
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.ThemeMode
import com.example.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class FullBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val currencySymbol: String = "৳",
    val teachers: List<Teacher>,
    val attendanceRecords: List<AttendanceRecord>,
    val paymentTransactions: List<PaymentTransaction>,
    val snapshots: List<CalculationSnapshot> = emptyList()
)

class TutorRepository(
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val teacherDao = database.teacherDao()
    private val attendanceDao = database.attendanceDao()
    private val paymentDao = database.paymentDao()
    private val snapshotDao = database.snapshotDao()

    val teachersFlow: Flow<List<Teacher>> =
        teacherDao.observeAll().map { list -> list.map { it.toDomain() } }

    val attendanceFlow: Flow<List<AttendanceRecord>> =
        attendanceDao.observeAll().map { list -> list.map { it.toDomain() } }

    val paymentsFlow: Flow<List<PaymentTransaction>> =
        paymentDao.observeAll().map { list -> list.map { it.toDomain() } }

    val snapshotsFlow: Flow<List<CalculationSnapshot>> =
        snapshotDao.observeAll().map { list -> list.map { it.toDomain() } }

    val preferencesFlow: Flow<AppPreferences> = preferencesRepository.preferencesFlow

    suspend fun ensureStarterDataIfFirstLaunch() {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.demoDataSeeded) {
            preferencesRepository.markDemoSeeded()
        }
    }

    suspend fun loadDemoDataAgain() {
        val (teachers, attendance, payments) = SeedDataProvider.createStarterTutors()
        database.withTransaction {
            snapshotDao.deleteAll()
            paymentDao.deleteAll()
            attendanceDao.deleteAll()
            teacherDao.deleteAll()
            teacherDao.insertAll(teachers)
            attendanceDao.upsertAll(attendance)
            paymentDao.insertAll(payments)
        }
        preferencesRepository.markDemoSeeded()
    }

    suspend fun saveTeacher(teacher: Teacher): Long {
        val entity = TeacherEntity.fromDomain(teacher)
        return if (teacher.id == 0L) {
            teacherDao.insert(entity)
        } else {
            teacherDao.update(entity)
            teacher.id
        }
    }

    suspend fun setTeacherActive(teacher: Teacher, active: Boolean) {
        teacherDao.update(TeacherEntity.fromDomain(teacher.copy(isActive = active)))
    }

    suspend fun deleteTeacher(teacherId: Long) {
        teacherDao.deleteById(teacherId)
    }

    /**
     * Upserts attendance strictly ensuring no duplicate record exists for the same (teacherId, dateEpochDay).
     */
    suspend fun upsertAttendance(record: AttendanceRecord): Long {
        val existing = attendanceDao.findByTeacherAndDate(record.teacherId, record.dateEpochDay)
        val merged = record.copy(id = existing?.id ?: record.id)
        return attendanceDao.upsert(AttendanceRecordEntity.fromDomain(merged))
    }

    suspend fun bulkUpsertAttendance(records: List<AttendanceRecord>) {
        database.withTransaction {
            for (record in records) {
                val existing = attendanceDao.findByTeacherAndDate(record.teacherId, record.dateEpochDay)
                val merged = record.copy(id = existing?.id ?: 0L)
                attendanceDao.upsert(AttendanceRecordEntity.fromDomain(merged))
            }
        }
    }

    suspend fun deleteAttendance(recordId: Long) {
        attendanceDao.deleteById(recordId)
    }

    suspend fun deleteAttendanceByTeacherDate(teacherId: Long, dateEpochDay: Long) {
        attendanceDao.deleteByTeacherAndDate(teacherId, dateEpochDay)
    }

    suspend fun savePayment(transaction: PaymentTransaction): Long {
        return paymentDao.upsert(PaymentTransactionEntity.fromDomain(transaction))
    }

    suspend fun deletePayment(paymentId: Long) {
        paymentDao.deleteById(paymentId)
    }

    suspend fun saveCalculationSnapshot(
        teacher: Teacher,
        note: String = "Snapshot saved"
    ): Long {
        val allAttendance = attendanceDao.getAllOnce().map { it.toDomain() }
        val allPayments = paymentDao.getAllOnce().map { it.toDomain() }
        val summary = SalaryCalculator.calculateTeacherSummary(teacher, allAttendance, allPayments)
        val snapshot = CalculationSnapshot(
            teacherId = teacher.id,
            teacherName = teacher.displayTitle,
            snapshotDateEpochDay = LedgerDate.today().epochDay,
            totalCompletedDays = summary.totalEligibleDays,
            completedCycles = summary.completedCycles,
            carryForwardDays = summary.carryForwardDays,
            requiredDaysPerCycle = summary.requiredDaysPerCycle,
            earnedFromCompletedCycles = summary.earnedFromCompletedCycles,
            proratedCurrentCycle = summary.proratedCurrentCycleAmount,
            totalPaid = summary.totalDirectPaid,
            payableBalance = summary.remainingPayableBalance,
            statusLabel = summary.statusLabel,
            note = note
        )
        return snapshotDao.insert(CalculationSnapshotEntity.fromDomain(snapshot))
    }

    suspend fun deleteSnapshot(snapshotId: Long) {
        snapshotDao.deleteById(snapshotId)
    }

    suspend fun createBackupPayload(): FullBackupPayload {
        val prefs = preferencesRepository.preferencesFlow.first()
        return FullBackupPayload(
            currencySymbol = prefs.currencySymbol,
            teachers = teacherDao.getAllOnce().map { it.toDomain() },
            attendanceRecords = attendanceDao.getAllOnce().map { it.toDomain() },
            paymentTransactions = paymentDao.getAllOnce().map { it.toDomain() },
            snapshots = snapshotDao.getAllOnce().map { it.toDomain() }
        )
    }

    suspend fun restoreBackupPayload(payload: FullBackupPayload, replaceExisting: Boolean = true) {
        database.withTransaction {
            if (replaceExisting) {
                snapshotDao.deleteAll()
                paymentDao.deleteAll()
                attendanceDao.deleteAll()
                teacherDao.deleteAll()
            }
            val teacherIdMap = mutableMapOf<Long, Long>()
            for (t in payload.teachers) {
                val targetId = if (replaceExisting) t.id else 0L
                val insertedId = teacherDao.insert(TeacherEntity.fromDomain(t.copy(id = targetId)))
                teacherIdMap[t.id] = insertedId
            }
            val remappedAttendance = payload.attendanceRecords.mapNotNull { rec ->
                val newTeacherId = teacherIdMap[rec.teacherId] ?: return@mapNotNull null
                val targetId = if (replaceExisting) rec.id else 0L
                AttendanceRecordEntity.fromDomain(rec.copy(id = targetId, teacherId = newTeacherId))
            }
            attendanceDao.upsertAll(remappedAttendance)

            val remappedPayments = payload.paymentTransactions.mapNotNull { pay ->
                val newTeacherId = teacherIdMap[pay.teacherId] ?: return@mapNotNull null
                val targetId = if (replaceExisting) pay.id else 0L
                PaymentTransactionEntity.fromDomain(pay.copy(id = targetId, teacherId = newTeacherId))
            }
            paymentDao.insertAll(remappedPayments)

            val remappedSnapshots = payload.snapshots.mapNotNull { snap ->
                val newTeacherId = teacherIdMap[snap.teacherId] ?: return@mapNotNull null
                val targetId = if (replaceExisting) snap.id else 0L
                CalculationSnapshotEntity.fromDomain(snap.copy(id = targetId, teacherId = newTeacherId))
            }
            snapshotDao.insertAll(remappedSnapshots)
        }
        preferencesRepository.setCurrencySymbol(payload.currencySymbol)
        preferencesRepository.markDemoSeeded()
    }

    suspend fun clearAllData() {
        database.withTransaction {
            snapshotDao.deleteAll()
            paymentDao.deleteAll()
            attendanceDao.deleteAll()
            teacherDao.deleteAll()
        }
        preferencesRepository.markDemoSeeded()
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)
    suspend fun setAppLanguage(language: com.example.domain.AppLanguage) = preferencesRepository.setAppLanguage(language)
    suspend fun setLastPdfLanguage(language: com.example.domain.AppLanguage) = preferencesRepository.setLastPdfLanguage(language)
    suspend fun setCurrencySymbol(symbol: String) = preferencesRepository.setCurrencySymbol(symbol)
    suspend fun setDefaultRequiredDays(days: Int) = preferencesRepository.setDefaultRequiredDays(days)
    suspend fun setRemindersEnabled(enabled: Boolean) = preferencesRepository.setRemindersEnabled(enabled)
    suspend fun setUpcomingRemindersEnabled(enabled: Boolean) = preferencesRepository.setUpcomingRemindersEnabled(enabled)
    suspend fun setOverdueRemindersEnabled(enabled: Boolean) = preferencesRepository.setOverdueRemindersEnabled(enabled)
    suspend fun markNotificationPromptShown() = preferencesRepository.markNotificationPromptShown()
    suspend fun saveUserProfile(profile: UserProfile, markOnboardingComplete: Boolean = false) =
        preferencesRepository.saveUserProfile(profile, markOnboardingComplete)
}
