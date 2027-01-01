package com.tutionpay.data

import android.content.Context
import androidx.room.withTransaction
import com.tutionpay.data.backup.TutionPayBackupManager
import com.tutionpay.data.backup.TutionPayBackupSnapshot
import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.FeeObligationEntity
import com.tutionpay.data.db.NotificationLogEntity
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.data.db.TutionPayDatabase
import com.tutionpay.data.notifications.TutionPayNotificationManager
import com.tutionpay.data.prefs.PreferencesRepository
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.AppPreferences
import com.tutionpay.domain.AttendanceStatus
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.StudentLifecycleStatus
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.ThemeMode
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class TutionPayRepository(
    private val context: Context,
    private val db: TutionPayDatabase,
    val prefs: PreferencesRepository
) {
    val preferences: Flow<AppPreferences> = prefs.preferencesFlow
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val batches: Flow<List<BatchEntity>> = db.batchDao().observeAll()
    val scheduleSlots: Flow<List<ScheduleSlotEntity>> = db.batchDao().observeAllSlots()
    val students: Flow<List<StudentEntity>> = db.studentDao().observeAll()
    val obligations: Flow<List<FeeObligationEntity>> = db.feeObligationDao().observeAll()
    val payments: Flow<List<PaymentTransactionEntity>> = db.paymentDao().observeAll()
    val receipts: Flow<List<PaymentReceiptEntity>> = db.paymentDao().observeAllReceipts()
    val attendance: Flow<List<AttendanceEntity>> = db.attendanceDao().observeAll()
    val notificationLogs: Flow<List<NotificationLogEntity>> = db.notificationLogDao().observeAll()
    val unreadNotifications: Flow<Int> = db.notificationLogDao().observeUnreadCount()

    suspend fun saveTeacherProfile(profile: TeacherProfile, completeOnboarding: Boolean = true) {
        prefs.saveTeacherProfile(profile, completeOnboarding)
    }

    suspend fun saveAcademyProfile(academy: AcademyProfile) {
        prefs.saveAcademyProfile(academy)
    }

    suspend fun saveOnboardingDraft(step: Int, teacher: TeacherProfile, academy: AcademyProfile?) {
        prefs.saveOnboardingDraft(step, teacher, academy)
    }

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    suspend fun setLastPdfLanguage(language: AppLanguage) = prefs.setLastPdfLanguage(language)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setCurrencySymbol(symbol: String) = prefs.setCurrencySymbol(symbol)
    suspend fun setEnabledPaymentMethods(methods: Set<String>) = prefs.setEnabledPaymentMethods(methods)

    suspend fun saveNotificationPreferences(nPrefs: NotificationPreferences) {
        prefs.saveNotificationPreferences(nPrefs)
        TutionPayNotificationManager.scheduleDailyReminders(context, nPrefs)
    }

    suspend fun markAllNotificationsRead() = db.notificationLogDao().markAllRead()
    suspend fun clearNotifications() = db.notificationLogDao().clearAll()

    // --- Categories ---
    suspend fun addCategory(name: String, type: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val existing = db.categoryDao().getAll().filter { it.type == type }
        if (existing.any { it.name.equals(clean, ignoreCase = true) }) return
        db.categoryDao().insert(CategoryEntity(name = clean, type = type, sortOrder = existing.size))
    }

    suspend fun updateCategory(category: CategoryEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        db.categoryDao().update(category.copy(name = clean))
    }

    suspend fun reorderCategory(category: CategoryEntity, moveUp: Boolean) {
        val sameType = db.categoryDao().getAll().filter { it.type == category.type }.sortedBy { it.sortOrder }
        val index = sameType.indexOfFirst { it.id == category.id }
        if (index == -1) return
        val swapIndex = if (moveUp) index - 1 else index + 1
        if (swapIndex !in sameType.indices) return
        val list = sameType.toMutableList()
        val temp = list[index]
        list[index] = list[swapIndex]
        list[swapIndex] = temp
        list.forEachIndexed { idx, item ->
            db.categoryDao().update(item.copy(sortOrder = idx))
        }
    }

    suspend fun deleteCategory(id: Long) = db.categoryDao().deleteById(id)

    // --- Batches & Schedule Slots ---
    suspend fun saveBatchWithSlots(batch: BatchEntity, daysOfWeek: Set<Int>): Long {
        val cleanStart = BatchTimeValue.normalize(batch.startTime)
        val cleanEnd = BatchTimeValue.normalize(batch.endTime)
        val normalizedBatch = batch.copy(startTime = cleanStart, endTime = cleanEnd)
        return db.withTransaction {
            val id = if (normalizedBatch.id == 0L) {
                db.batchDao().insert(normalizedBatch)
            } else {
                db.batchDao().update(normalizedBatch)
                normalizedBatch.id
            }
            db.batchDao().deleteSlotsForBatch(id)
            daysOfWeek.sorted().forEach { isoDay ->
                db.batchDao().insertSlot(
                    ScheduleSlotEntity(
                        batchId = id,
                        isoDayOfWeek = isoDay,
                        startTime = cleanStart,
                        endTime = cleanEnd,
                        roomOrLocation = normalizedBatch.location
                    )
                )
            }
            id
        }
    }

    suspend fun deleteBatch(id: Long) = db.batchDao().deleteById(id)

    // --- Students ---
    suspend fun saveStudent(input: StudentEntity, recordInitialPayment: Boolean = false): Long {
        val currentPrefs = prefs.preferencesFlow.first()
        return db.withTransaction {
            val studentCode = if (input.studentCode.isBlank()) {
                TuitionFinanceCalculator.nextStudentCode(db.studentDao().getAllCodes())
            } else input.studentCode.trim()

            val batch = input.batchId?.let { id -> db.batchDao().getAll().firstOrNull { it.id == id } }
            val entity = input.copy(
                studentCode = studentCode,
                batchNameSnapshot = input.batchNameSnapshot.ifBlank { batch?.name.orEmpty() },
                batchTimeSnapshot = input.batchTimeSnapshot.trim().let { raw ->
                    if (raw.isNotBlank()) BatchTimeValue.displayRangeString(raw, false)
                    else if (batch != null && batch.startTime.isNotBlank()) BatchTimeValue.formatRange(batch.startTime, batch.endTime, false)
                    else ""
                },
                batchScheduleSnapshot = input.batchScheduleSnapshot.ifBlank { batch?.scheduleText.orEmpty() },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            val id = if (entity.id == 0L) {
                db.studentDao().insert(entity)
            } else {
                db.studentDao().update(entity)
                entity.id
            }

            // Ensure current admission month obligation exists for new student (locking historical fee!)
            if (input.id == 0L && entity.monthlyFee > 0L) {
                val admitDate = LedgerDate.parseIso(entity.admissionDateIso) ?: LedgerDate.today()
                val dueDay = entity.dueDayOfMonth.coerceIn(1, LedgerDate.daysInMonth(admitDate.year, admitDate.month))
                val dueIso = LedgerDate(admitDate.year, admitDate.month, dueDay).numericLabel()
                db.feeObligationDao().upsert(
                    FeeObligationEntity(
                        studentId = id,
                        yearMonthKey = admitDate.yearMonthKey,
                        expectedFee = entity.monthlyFee,
                        dueDateIso = dueIso
                    )
                )
                if (recordInitialPayment && entity.initialFeePaid > 0L) {
                    recordPaymentInternal(
                        student = entity.copy(id = id),
                        yearMonthKey = admitDate.yearMonthKey,
                        amount = entity.initialFeePaid,
                        paymentDateIso = admitDate.numericLabel(),
                        method = PaymentMethod.fromKey(entity.preferredMethod),
                        isAdvance = false,
                        note = "Initial tuition payment",
                        teacherName = currentPrefs.teacherProfile.fullName,
                        academyName = currentPrefs.academyProfile.academyName
                    )
                }
            }
            id
        }
    }

    suspend fun setStudentLifecycle(studentId: Long, status: StudentLifecycleStatus) {
        db.studentDao().updateLifecycleStatus(studentId, status.key)
    }

    // --- Payments & Receipts (atomic, audit-safe) ---
    suspend fun recordPayment(
        studentId: Long,
        yearMonthKey: Int,
        amount: Long,
        paymentDateIso: String,
        method: PaymentMethod,
        isAdvance: Boolean,
        note: String
    ): Long? {
        if (amount <= 0L) return null
        val currentPrefs = prefs.preferencesFlow.first()
        val student = db.studentDao().getById(studentId) ?: return null
        val txId = db.withTransaction {
            recordPaymentInternal(
                student = student,
                yearMonthKey = yearMonthKey,
                amount = amount,
                paymentDateIso = paymentDateIso,
                method = method,
                isAdvance = isAdvance,
                note = note.trim(),
                teacherName = currentPrefs.teacherProfile.fullName,
                academyName = currentPrefs.academyProfile.academyName
            )
        }
        if (currentPrefs.notifications.enabled && currentPrefs.notifications.paymentReceivedAlerts) {
            val bn = currentPrefs.language.isBengali
            val amt = formatCurrency(amount, currentPrefs.currencySymbol, bn)
            val title = if (bn) "পেমেন্ট সম্পন্ন" else "Payment Received"
            val body = if (bn) {
                "${student.fullName} থেকে $amt গ্রহণ করা হয়েছে (${LedgerDate.monthYearFromKey(yearMonthKey, true)})।"
            } else {
                "Received $amt from ${student.fullName} for ${LedgerDate.monthYearFromKey(yearMonthKey, false)}."
            }
            db.notificationLogDao().insert(
                NotificationLogEntity(title = title, body = body, category = "payment", relatedStudentId = studentId)
            )
            TutionPayNotificationManager.postNotification(
                context,
                TutionPayNotificationManager.CHANNEL_PAYMENTS,
                (3000 + (txId % 999)).toInt(),
                title,
                body
            )
        }
        return txId
    }

    private suspend fun recordPaymentInternal(
        student: StudentEntity,
        yearMonthKey: Int,
        amount: Long,
        paymentDateIso: String,
        method: PaymentMethod,
        isAdvance: Boolean,
        note: String,
        teacherName: String,
        academyName: String
    ): Long {
        val (y, m) = LedgerDate.fromYearMonthKey(yearMonthKey)
        val clampedDueDay = student.dueDayOfMonth.coerceIn(1, LedgerDate.daysInMonth(y, m))
        val obligation = FeeObligationEntity(
            studentId = student.id,
            yearMonthKey = yearMonthKey,
            expectedFee = student.monthlyFee,
            dueDateIso = LedgerDate(y, m, clampedDueDay).numericLabel()
        )
        val receiptNo = TuitionFinanceCalculator.nextReceiptNumber(yearMonthKey, db.paymentDao().getAllReceiptNumbers())
        val tx = PaymentTransactionEntity(
            studentId = student.id,
            yearMonthKey = yearMonthKey,
            amount = amount,
            paymentDateIso = paymentDateIso,
            method = method.key,
            receiptNumber = receiptNo,
            isAdvance = isAdvance,
            note = note
        )
        return db.paymentDao().recordPaymentAtomic(
            obligationDao = db.feeObligationDao(),
            obligation = obligation,
            tx = tx
        ) { txId, remaining ->
            PaymentReceiptEntity(
                receiptNumber = receiptNo,
                transactionId = txId,
                studentId = student.id,
                studentNameSnapshot = student.fullName,
                studentCodeSnapshot = student.studentCode,
                yearMonthKey = yearMonthKey,
                amountReceived = amount,
                remainingBalanceAfter = remaining,
                paymentDateIso = paymentDateIso,
                method = method.key,
                teacherNameSnapshot = teacherName,
                academyNameSnapshot = academyName,
                note = note
            )
        }
    }

    suspend fun reversePayment(transactionId: Long, reason: String) {
        val clean = reason.trim().ifBlank { "Correction / Reversal" }
        db.paymentDao().markReversed(transactionId, clean)
    }

    suspend fun waiveMonthFee(student: StudentEntity, yearMonthKey: Int, reason: String) {
        val existing = db.feeObligationDao().getForStudentMonth(student.id, yearMonthKey)
        val (y, m) = LedgerDate.fromYearMonthKey(yearMonthKey)
        val dueDay = student.dueDayOfMonth.coerceIn(1, LedgerDate.daysInMonth(y, m))
        val updated = existing?.copy(isWaived = true, waivedReason = reason.trim())
            ?: FeeObligationEntity(
                studentId = student.id,
                yearMonthKey = yearMonthKey,
                expectedFee = student.monthlyFee,
                dueDateIso = LedgerDate(y, m, dueDay).numericLabel(),
                isWaived = true,
                waivedReason = reason.trim()
            )
        db.feeObligationDao().upsert(updated)
    }

    // --- Attendance (strictly independent of fees!) ---
    suspend fun markAttendance(
        studentId: Long,
        batchId: Long?,
        subject: String,
        dateIso: String,
        status: AttendanceStatus,
        note: String = ""
    ) {
        db.attendanceDao().upsert(
            AttendanceEntity(
                studentId = studentId,
                batchId = batchId,
                subject = subject.ifBlank { "General" },
                dateIso = dateIso,
                status = status.key,
                note = note.trim()
            )
        )
    }

    suspend fun deleteAttendance(id: Long) = db.attendanceDao().deleteById(id)

    // --- Backup / Restore / CSV ---
    suspend fun exportBackupJson(): String {
        val snapshot = TutionPayBackupSnapshot(
            categories = db.categoryDao().getAll(),
            batches = db.batchDao().getAll(),
            scheduleSlots = db.batchDao().getAllSlots(),
            students = db.studentDao().getAll(),
            obligations = db.feeObligationDao().getAll(),
            payments = db.paymentDao().getAll(),
            receipts = db.paymentDao().getAllReceipts(),
            attendance = db.attendanceDao().getAll()
        )
        return TutionPayBackupManager.toJson(snapshot)
    }

    suspend fun restoreBackupJson(json: String): Result<Int> = runCatching {
        val snapshot = TutionPayBackupManager.fromJson(json)
        db.withTransaction {
            db.clearAllTables()
            snapshot.categories.forEach { db.categoryDao().insert(it) }
            snapshot.batches.forEach { db.batchDao().insert(it) }
            snapshot.scheduleSlots.forEach { db.batchDao().insertSlot(it) }
            snapshot.students.forEach { db.studentDao().insert(it) }
            snapshot.obligations.forEach { db.feeObligationDao().upsert(it) }
            snapshot.payments.forEach { db.paymentDao().insertTransaction(it) }
            snapshot.receipts.forEach { db.paymentDao().insertReceipt(it) }
            snapshot.attendance.forEach { db.attendanceDao().upsert(it) }
        }
        snapshot.students.size
    }

    suspend fun exportStudentsCsv(): String {
        return TutionPayBackupManager.toStudentsCsv(db.studentDao().getAll(), db.paymentDao().getAll())
    }
}
