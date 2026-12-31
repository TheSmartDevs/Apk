package com.tutionpay.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // CategoryType.key
    val sortOrder: Int = 0,
    val isDefault: Boolean = false
)

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val classLevel: String = "",
    val subject: String = "",
    val scheduleText: String = "", // e.g., "Mon – Sat"
    val startTime: String = "",    // e.g., "5:00 PM"
    val endTime: String = "",      // e.g., "7:00 PM"
    val location: String = "",
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "schedule_slots",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val isoDayOfWeek: Int, // 1 = Mon .. 7 = Sun
    val startTime: String,
    val endTime: String,
    val roomOrLocation: String = "",
    val note: String = ""
)

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("batchId"), Index(value = ["studentCode"], unique = true)]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentCode: String,
    val fullName: String,
    val photoPath: String = "",
    val phone: String = "",
    val guardianPhone: String = "",
    val dateOfBirthIso: String = "",
    val gender: String = "",
    val institution: String = "",
    val address: String = "",
    val personalNotes: String = "",
    // Academic details
    val classLevel: String = "",
    val section: String = "",
    val academicGroup: String = "",
    val primarySubject: String = "",
    val additionalSubjects: String = "",
    val batchId: Long? = null,
    val batchNameSnapshot: String = "",
    val batchTimeSnapshot: String = "",
    val batchScheduleSnapshot: String = "",
    val sessionYear: String = "",
    // Admission & lifecycle
    val admissionDateIso: String,
    val lifecycleStatus: String = "active", // active / inactive / archived
    val admissionFee: Long = 0L,
    val initialFeePaid: Long = 0L,
    val admissionNotes: String = "",
    // Current tuition config (changing this NEVER rewrites past fee_obligations!)
    val monthlyFee: Long = 0L,
    val dueDayOfMonth: Int = 5,
    val paymentCycle: String = "Monthly",
    val preferredMethod: String = "cash",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fee_obligations",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("studentId"),
        Index(value = ["studentId", "yearMonthKey"], unique = true)
    ]
)
data class FeeObligationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val yearMonthKey: Int, // YYYYMM
    val expectedFee: Long,
    val dueDateIso: String,
    val isWaived: Boolean = false,
    val waivedReason: String = "",
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payment_transactions",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId"), Index("yearMonthKey"), Index("paymentDateIso")]
)
data class PaymentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val yearMonthKey: Int, // Billing month this payment applies to
    val amount: Long,
    val paymentDateIso: String,
    val method: String, // PaymentMethod.key
    val receiptNumber: String,
    val isAdvance: Boolean = false,
    val note: String = "",
    // Audit-safe reversal instead of silent deletion
    val isReversed: Boolean = false,
    val reversedReason: String = "",
    val reversedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payment_receipts",
    foreignKeys = [
        ForeignKey(
            entity = PaymentTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("transactionId"),
        Index(value = ["receiptNumber"], unique = true)
    ]
)
data class PaymentReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String,
    val transactionId: Long,
    val studentId: Long,
    val studentNameSnapshot: String,
    val studentCodeSnapshot: String,
    val yearMonthKey: Int,
    val amountReceived: Long,
    val remainingBalanceAfter: Long,
    val paymentDateIso: String,
    val method: String,
    val teacherNameSnapshot: String,
    val academyNameSnapshot: String,
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("studentId"),
        Index("dateIso"),
        Index(value = ["studentId", "dateIso", "subject"], unique = true)
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val batchId: Long? = null,
    val subject: String = "",
    val dateIso: String,
    val status: String, // AttendanceStatus.key
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String, // due, overdue, batch, payment, summary
    val relatedStudentId: Long? = null,
    val isRead: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
