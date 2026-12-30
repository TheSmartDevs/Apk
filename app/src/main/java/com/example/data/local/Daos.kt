package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherDao {
    @Query("SELECT * FROM teachers ORDER BY isActive DESC, name ASC")
    fun observeAll(): Flow<List<TeacherEntity>>

    @Query("SELECT * FROM teachers ORDER BY id ASC")
    suspend fun getAllOnce(): List<TeacherEntity>

    @Query("SELECT COUNT(*) FROM teachers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TeacherEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TeacherEntity>)

    @Update
    suspend fun update(entity: TeacherEntity)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM teachers")
    suspend fun deleteAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY dateEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllOnce(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records WHERE teacherId = :teacherId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun findByTeacherAndDate(teacherId: Long, dateEpochDay: Long): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AttendanceRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AttendanceRecordEntity>)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM attendance_records WHERE teacherId = :teacherId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteByTeacherAndDate(teacherId: Long, dateEpochDay: Long)

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAll()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payment_transactions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllOnce(): List<PaymentTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaymentTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PaymentTransactionEntity>)

    @Query("DELETE FROM payment_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payment_transactions")
    suspend fun deleteAll()
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM calculation_snapshots ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CalculationSnapshotEntity>>

    @Query("SELECT * FROM calculation_snapshots ORDER BY createdAtMillis ASC")
    suspend fun getAllOnce(): List<CalculationSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CalculationSnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CalculationSnapshotEntity>)

    @Query("DELETE FROM calculation_snapshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculation_snapshots")
    suspend fun deleteAll()
}
