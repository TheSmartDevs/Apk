package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CalculationSnapshot
import com.example.domain.CompletionStatus
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTransaction
import com.example.domain.PaymentType
import com.example.domain.SalaryMethod
import com.example.domain.ScheduleType
import com.example.domain.Teacher

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val designation: String,
    val subjectsCsv: String,
    val avatarColorHex: String,
    val avatarPath: String?,
    val phone: String,
    val notes: String,
    val salaryMethod: String,
    val requiredDaysPerCycle: Int,
    val salaryPerCycle: Double,
    val scheduleType: String,
    val scheduleWeekdaysCsv: String,
    val preferredTime: String,
    val isActive: Boolean,
    val openingCarryForwardDays: Double,
    val openingBalanceDue: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Teacher = Teacher(
        id = id,
        name = name,
        designation = designation,
        subjects = subjectsCsv.split("||").map { it.trim() }.filter { it.isNotBlank() },
        avatarColorHex = avatarColorHex,
        avatarPath = avatarPath,
        phone = phone,
        notes = notes,
        salaryMethod = SalaryMethod.fromName(salaryMethod),
        requiredDaysPerCycle = requiredDaysPerCycle,
        salaryPerCycle = salaryPerCycle,
        scheduleType = ScheduleType.fromName(scheduleType),
        scheduleWeekdays = scheduleWeekdaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet(),
        preferredTime = preferredTime,
        isActive = isActive,
        openingCarryForwardDays = openingCarryForwardDays,
        openingBalanceDue = openingBalanceDue,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(teacher: Teacher): TeacherEntity = TeacherEntity(
            id = teacher.id,
            name = teacher.name.trim(),
            designation = teacher.designation.trim(),
            subjectsCsv = teacher.subjects.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString("||"),
            avatarColorHex = teacher.avatarColorHex,
            avatarPath = teacher.avatarPath,
            phone = teacher.phone.trim(),
            notes = teacher.notes.trim(),
            salaryMethod = teacher.salaryMethod.name,
            requiredDaysPerCycle = teacher.requiredDaysPerCycle.coerceAtLeast(1),
            salaryPerCycle = teacher.salaryPerCycle.coerceAtLeast(0.0),
            scheduleType = teacher.scheduleType.name,
            scheduleWeekdaysCsv = teacher.scheduleWeekdays.sorted().joinToString(","),
            preferredTime = teacher.preferredTime.trim(),
            isActive = teacher.isActive,
            openingCarryForwardDays = teacher.openingCarryForwardDays.coerceAtLeast(0.0),
            openingBalanceDue = teacher.openingBalanceDue,
            createdAtMillis = teacher.createdAtMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["teacherId", "dateEpochDay"], unique = true),
        Index(value = ["dateEpochDay"])
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val dateEpochDay: Long,
    val subject: String,
    val attendanceStatus: String,
    val completionStatus: String,
    val countsTowardCycle: Boolean,
    val dayWeight: Double,
    val notes: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): AttendanceRecord = AttendanceRecord(
        id = id,
        teacherId = teacherId,
        dateEpochDay = dateEpochDay,
        subject = subject,
        attendanceStatus = AttendanceStatus.fromName(attendanceStatus),
        completionStatus = CompletionStatus.fromName(completionStatus),
        countsTowardCycle = countsTowardCycle,
        dayWeight = dayWeight,
        notes = notes,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(record: AttendanceRecord): AttendanceRecordEntity = AttendanceRecordEntity(
            id = record.id,
            teacherId = record.teacherId,
            dateEpochDay = record.dateEpochDay,
            subject = record.subject.trim(),
            attendanceStatus = record.attendanceStatus.name,
            completionStatus = record.completionStatus.name,
            countsTowardCycle = record.countsTowardCycle,
            dayWeight = record.dayWeight.coerceIn(0.0, 1.0),
            notes = record.notes.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}

@Entity(
    tableName = "payment_transactions",
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["teacherId", "dateEpochDay"])
    ]
)
data class PaymentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val dateEpochDay: Long,
    val amount: Double,
    val paymentType: String,
    val cycleNumber: Int?,
    val paymentMethod: String,
    val referenceNote: String,
    val createdAtMillis: Long
) {
    fun toDomain(): PaymentTransaction = PaymentTransaction(
        id = id,
        teacherId = teacherId,
        dateEpochDay = dateEpochDay,
        amount = amount,
        paymentType = PaymentType.fromName(paymentType),
        cycleNumber = cycleNumber,
        paymentMethod = PaymentMethod.fromName(paymentMethod),
        referenceNote = referenceNote,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(tx: PaymentTransaction): PaymentTransactionEntity = PaymentTransactionEntity(
            id = tx.id,
            teacherId = tx.teacherId,
            dateEpochDay = tx.dateEpochDay,
            amount = tx.amount.coerceAtLeast(0.0),
            paymentType = tx.paymentType.name,
            cycleNumber = tx.cycleNumber,
            paymentMethod = tx.paymentMethod.name,
            referenceNote = tx.referenceNote.trim(),
            createdAtMillis = tx.createdAtMillis
        )
    }
}

@Entity(
    tableName = "calculation_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["teacherId"])]
)
data class CalculationSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val teacherName: String,
    val snapshotDateEpochDay: Long,
    val totalCompletedDays: Double,
    val completedCycles: Int,
    val carryForwardDays: Double,
    val requiredDaysPerCycle: Int,
    val earnedFromCompletedCycles: Double,
    val proratedCurrentCycle: Double,
    val totalPaid: Double,
    val payableBalance: Double,
    val statusLabel: String,
    val note: String,
    val createdAtMillis: Long
) {
    fun toDomain(): CalculationSnapshot = CalculationSnapshot(
        id = id,
        teacherId = teacherId,
        teacherName = teacherName,
        snapshotDateEpochDay = snapshotDateEpochDay,
        totalCompletedDays = totalCompletedDays,
        completedCycles = completedCycles,
        carryForwardDays = carryForwardDays,
        requiredDaysPerCycle = requiredDaysPerCycle,
        earnedFromCompletedCycles = earnedFromCompletedCycles,
        proratedCurrentCycle = proratedCurrentCycle,
        totalPaid = totalPaid,
        payableBalance = payableBalance,
        statusLabel = statusLabel,
        note = note,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(snapshot: CalculationSnapshot): CalculationSnapshotEntity = CalculationSnapshotEntity(
            id = snapshot.id,
            teacherId = snapshot.teacherId,
            teacherName = snapshot.teacherName,
            snapshotDateEpochDay = snapshot.snapshotDateEpochDay,
            totalCompletedDays = snapshot.totalCompletedDays,
            completedCycles = snapshot.completedCycles,
            carryForwardDays = snapshot.carryForwardDays,
            requiredDaysPerCycle = snapshot.requiredDaysPerCycle,
            earnedFromCompletedCycles = snapshot.earnedFromCompletedCycles,
            proratedCurrentCycle = snapshot.proratedCurrentCycle,
            totalPaid = snapshot.totalPaid,
            payableBalance = snapshot.payableBalance,
            statusLabel = snapshot.statusLabel,
            note = snapshot.note,
            createdAtMillis = snapshot.createdAtMillis
        )
    }
}
