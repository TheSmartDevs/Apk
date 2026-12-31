package com.tutionpay.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BatchDao {
    @Query("SELECT * FROM batches ORDER BY isActive DESC, name ASC")
    fun observeAll(): Flow<List<BatchEntity>>

    @Query("SELECT * FROM batches ORDER BY isActive DESC, name ASC")
    suspend fun getAll(): List<BatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: BatchEntity): Long

    @Update
    suspend fun update(batch: BatchEntity)

    @Query("DELETE FROM batches WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM schedule_slots ORDER BY isoDayOfWeek ASC, startTime ASC")
    fun observeAllSlots(): Flow<List<ScheduleSlotEntity>>

    @Query("SELECT * FROM schedule_slots ORDER BY isoDayOfWeek ASC, startTime ASC")
    suspend fun getAllSlots(): List<ScheduleSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: ScheduleSlotEntity): Long

    @Query("DELETE FROM schedule_slots WHERE batchId = :batchId")
    suspend fun deleteSlotsForBatch(batchId: Long)

    @Query("DELETE FROM schedule_slots WHERE id = :slotId")
    suspend fun deleteSlotById(slotId: Long)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY fullName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY fullName COLLATE NOCASE ASC")
    suspend fun getAll(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StudentEntity?

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<StudentEntity?>

    @Query("SELECT studentCode FROM students")
    suspend fun getAllCodes(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: StudentEntity): Long

    @Update
    suspend fun update(student: StudentEntity)

    @Query("UPDATE students SET lifecycleStatus = :status, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun updateLifecycleStatus(id: Long, status: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FeeObligationDao {
    @Query("SELECT * FROM fee_obligations ORDER BY yearMonthKey DESC")
    fun observeAll(): Flow<List<FeeObligationEntity>>

    @Query("SELECT * FROM fee_obligations ORDER BY yearMonthKey DESC")
    suspend fun getAll(): List<FeeObligationEntity>

    @Query("SELECT * FROM fee_obligations WHERE studentId = :studentId AND yearMonthKey = :yearMonthKey LIMIT 1")
    suspend fun getForStudentMonth(studentId: Long, yearMonthKey: Int): FeeObligationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(obligation: FeeObligationEntity): Long
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payment_transactions ORDER BY paymentDateIso DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions ORDER BY paymentDateIso DESC, createdAtEpochMs DESC")
    suspend fun getAll(): List<PaymentTransactionEntity>

    @Query("SELECT * FROM payment_transactions WHERE studentId = :studentId ORDER BY yearMonthKey DESC, paymentDateIso DESC, createdAtEpochMs DESC")
    fun observeForStudent(studentId: Long): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT receiptNumber FROM payment_transactions")
    suspend fun getAllReceiptNumbers(): List<String>

    @Query("SELECT * FROM payment_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PaymentTransactionEntity?

    @Query("SELECT * FROM payment_transactions WHERE studentId = :studentId AND yearMonthKey = :yearMonthKey AND isReversed = 0")
    suspend fun getActiveForStudentMonth(studentId: Long, yearMonthKey: Int): List<PaymentTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: PaymentTransactionEntity): Long

    @Query("UPDATE payment_transactions SET isReversed = 1, reversedReason = :reason, reversedAtEpochMs = :now WHERE id = :id")
    suspend fun markReversed(id: Long, reason: String, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM payment_receipts ORDER BY createdAtEpochMs DESC")
    fun observeAllReceipts(): Flow<List<PaymentReceiptEntity>>

    @Query("SELECT * FROM payment_receipts ORDER BY createdAtEpochMs DESC")
    suspend fun getAllReceipts(): List<PaymentReceiptEntity>

    @Query("SELECT * FROM payment_receipts WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getReceiptForTransaction(transactionId: Long): PaymentReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: PaymentReceiptEntity): Long

    @Transaction
    suspend fun recordPaymentAtomic(
        obligationDao: FeeObligationDao,
        obligation: FeeObligationEntity,
        tx: PaymentTransactionEntity,
        receiptBuilder: (txId: Long, remainingBalance: Long) -> PaymentReceiptEntity
    ): Long {
        val existingObl = obligationDao.getForStudentMonth(obligation.studentId, obligation.yearMonthKey)
        val effectiveObligation = existingObl ?: obligation.also { obligationDao.upsert(it) }
        val txId = insertTransaction(tx)
        val activeTotal = getActiveForStudentMonth(tx.studentId, tx.yearMonthKey).sumOf { it.amount }
        val remaining = if (effectiveObligation.isWaived) 0L else (effectiveObligation.expectedFee - activeTotal).coerceAtLeast(0L)
        insertReceipt(receiptBuilder(txId, remaining))
        return txId
    }
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, createdAtEpochMs DESC")
    suspend fun getAll(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AttendanceEntity): Long

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY createdAtEpochMs DESC LIMIT 100")
    fun observeAll(): Flow<List<NotificationLogEntity>>

    @Query("SELECT COUNT(*) FROM notification_logs WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: NotificationLogEntity): Long

    @Query("UPDATE notification_logs SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notification_logs")
    suspend fun clearAll()
}
