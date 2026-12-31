package com.tutionpay.data.backup

import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.FeeObligationEntity
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.data.db.StudentEntity
import org.json.JSONArray
import org.json.JSONObject

data class TutionPayBackupSnapshot(
    val version: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val categories: List<CategoryEntity>,
    val batches: List<BatchEntity>,
    val scheduleSlots: List<ScheduleSlotEntity>,
    val students: List<StudentEntity>,
    val obligations: List<FeeObligationEntity>,
    val payments: List<PaymentTransactionEntity>,
    val receipts: List<PaymentReceiptEntity>,
    val attendance: List<AttendanceEntity>
)

/**
 * Pure JSON & CSV serializer/deserializer for Tution Pay backup & restore.
 */
object TutionPayBackupManager {

    fun toJson(snapshot: TutionPayBackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "TutionPay")
        root.put("version", snapshot.version)
        root.put("exportedAtEpochMs", snapshot.exportedAtEpochMs)

        root.put("categories", JSONArray().apply {
            snapshot.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type)
                    put("sortOrder", c.sortOrder)
                    put("isDefault", c.isDefault)
                })
            }
        })

        root.put("batches", JSONArray().apply {
            snapshot.batches.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("classLevel", b.classLevel)
                    put("subject", b.subject)
                    put("scheduleText", b.scheduleText)
                    put("startTime", b.startTime)
                    put("endTime", b.endTime)
                    put("location", b.location)
                    put("notes", b.notes)
                    put("isActive", b.isActive)
                    put("createdAtEpochMs", b.createdAtEpochMs)
                })
            }
        })

        root.put("scheduleSlots", JSONArray().apply {
            snapshot.scheduleSlots.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("batchId", s.batchId)
                    put("isoDayOfWeek", s.isoDayOfWeek)
                    put("startTime", s.startTime)
                    put("endTime", s.endTime)
                    put("roomOrLocation", s.roomOrLocation)
                    put("note", s.note)
                })
            }
        })

        root.put("students", JSONArray().apply {
            snapshot.students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("studentCode", s.studentCode)
                    put("fullName", s.fullName)
                    put("photoPath", s.photoPath)
                    put("phone", s.phone)
                    put("guardianPhone", s.guardianPhone)
                    put("dateOfBirthIso", s.dateOfBirthIso)
                    put("gender", s.gender)
                    put("institution", s.institution)
                    put("address", s.address)
                    put("personalNotes", s.personalNotes)
                    put("classLevel", s.classLevel)
                    put("section", s.section)
                    put("academicGroup", s.academicGroup)
                    put("primarySubject", s.primarySubject)
                    put("additionalSubjects", s.additionalSubjects)
                    if (s.batchId != null) put("batchId", s.batchId) else put("batchId", JSONObject.NULL)
                    put("batchNameSnapshot", s.batchNameSnapshot)
                    put("batchTimeSnapshot", s.batchTimeSnapshot)
                    put("batchScheduleSnapshot", s.batchScheduleSnapshot)
                    put("sessionYear", s.sessionYear)
                    put("admissionDateIso", s.admissionDateIso)
                    put("lifecycleStatus", s.lifecycleStatus)
                    put("admissionFee", s.admissionFee)
                    put("initialFeePaid", s.initialFeePaid)
                    put("admissionNotes", s.admissionNotes)
                    put("monthlyFee", s.monthlyFee)
                    put("dueDayOfMonth", s.dueDayOfMonth)
                    put("paymentCycle", s.paymentCycle)
                    put("preferredMethod", s.preferredMethod)
                    put("createdAtEpochMs", s.createdAtEpochMs)
                    put("updatedAtEpochMs", s.updatedAtEpochMs)
                })
            }
        })

        root.put("obligations", JSONArray().apply {
            snapshot.obligations.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("studentId", o.studentId)
                    put("yearMonthKey", o.yearMonthKey)
                    put("expectedFee", o.expectedFee)
                    put("dueDateIso", o.dueDateIso)
                    put("isWaived", o.isWaived)
                    put("waivedReason", o.waivedReason)
                    put("note", o.note)
                    put("createdAtEpochMs", o.createdAtEpochMs)
                })
            }
        })

        root.put("payments", JSONArray().apply {
            snapshot.payments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("studentId", p.studentId)
                    put("yearMonthKey", p.yearMonthKey)
                    put("amount", p.amount)
                    put("paymentDateIso", p.paymentDateIso)
                    put("method", p.method)
                    put("receiptNumber", p.receiptNumber)
                    put("isAdvance", p.isAdvance)
                    put("note", p.note)
                    put("isReversed", p.isReversed)
                    put("reversedReason", p.reversedReason)
                    if (p.reversedAtEpochMs != null) put("reversedAtEpochMs", p.reversedAtEpochMs)
                    put("createdAtEpochMs", p.createdAtEpochMs)
                })
            }
        })

        root.put("receipts", JSONArray().apply {
            snapshot.receipts.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("receiptNumber", r.receiptNumber)
                    put("transactionId", r.transactionId)
                    put("studentId", r.studentId)
                    put("studentNameSnapshot", r.studentNameSnapshot)
                    put("studentCodeSnapshot", r.studentCodeSnapshot)
                    put("yearMonthKey", r.yearMonthKey)
                    put("amountReceived", r.amountReceived)
                    put("remainingBalanceAfter", r.remainingBalanceAfter)
                    put("paymentDateIso", r.paymentDateIso)
                    put("method", r.method)
                    put("teacherNameSnapshot", r.teacherNameSnapshot)
                    put("academyNameSnapshot", r.academyNameSnapshot)
                    put("note", r.note)
                    put("createdAtEpochMs", r.createdAtEpochMs)
                })
            }
        })

        root.put("attendance", JSONArray().apply {
            snapshot.attendance.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("studentId", a.studentId)
                    if (a.batchId != null) put("batchId", a.batchId) else put("batchId", JSONObject.NULL)
                    put("subject", a.subject)
                    put("dateIso", a.dateIso)
                    put("status", a.status)
                    put("note", a.note)
                    put("createdAtEpochMs", a.createdAtEpochMs)
                })
            }
        })

        return root.toString(2)
    }

    fun fromJson(json: String): TutionPayBackupSnapshot {
        val root = JSONObject(json)
        require(root.optString("app") == "TutionPay") { "Invalid Tution Pay backup file." }

        val categories = root.optJSONArray("categories").mapObjects { o ->
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = o.getString("type"),
                sortOrder = o.optInt("sortOrder", 0),
                isDefault = o.optBoolean("isDefault", false)
            )
        }
        val batches = root.optJSONArray("batches").mapObjects { o ->
            BatchEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                classLevel = o.optString("classLevel"),
                subject = o.optString("subject"),
                scheduleText = o.optString("scheduleText"),
                startTime = o.optString("startTime"),
                endTime = o.optString("endTime"),
                location = o.optString("location"),
                notes = o.optString("notes"),
                isActive = o.optBoolean("isActive", true),
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
        }
        val slots = root.optJSONArray("scheduleSlots").mapObjects { o ->
            ScheduleSlotEntity(
                id = o.getLong("id"),
                batchId = o.getLong("batchId"),
                isoDayOfWeek = o.getInt("isoDayOfWeek"),
                startTime = o.optString("startTime"),
                endTime = o.optString("endTime"),
                roomOrLocation = o.optString("roomOrLocation"),
                note = o.optString("note")
            )
        }
        val students = root.optJSONArray("students").mapObjects { o ->
            StudentEntity(
                id = o.getLong("id"),
                studentCode = o.getString("studentCode"),
                fullName = o.getString("fullName"),
                photoPath = o.optString("photoPath"),
                phone = o.optString("phone"),
                guardianPhone = o.optString("guardianPhone"),
                dateOfBirthIso = o.optString("dateOfBirthIso"),
                gender = o.optString("gender"),
                institution = o.optString("institution"),
                address = o.optString("address"),
                personalNotes = o.optString("personalNotes"),
                classLevel = o.optString("classLevel"),
                section = o.optString("section"),
                academicGroup = o.optString("academicGroup"),
                primarySubject = o.optString("primarySubject"),
                additionalSubjects = o.optString("additionalSubjects"),
                batchId = if (o.isNull("batchId")) null else o.getLong("batchId"),
                batchNameSnapshot = o.optString("batchNameSnapshot"),
                batchTimeSnapshot = o.optString("batchTimeSnapshot"),
                batchScheduleSnapshot = o.optString("batchScheduleSnapshot"),
                sessionYear = o.optString("sessionYear"),
                admissionDateIso = o.getString("admissionDateIso"),
                lifecycleStatus = o.optString("lifecycleStatus", "active"),
                admissionFee = o.optLong("admissionFee", 0L),
                initialFeePaid = o.optLong("initialFeePaid", 0L),
                admissionNotes = o.optString("admissionNotes"),
                monthlyFee = o.optLong("monthlyFee", 0L),
                dueDayOfMonth = o.optInt("dueDayOfMonth", 5),
                paymentCycle = o.optString("paymentCycle", "Monthly"),
                preferredMethod = o.optString("preferredMethod", "cash"),
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis())
            )
        }
        val obligations = root.optJSONArray("obligations").mapObjects { o ->
            FeeObligationEntity(
                id = o.getLong("id"),
                studentId = o.getLong("studentId"),
                yearMonthKey = o.getInt("yearMonthKey"),
                expectedFee = o.getLong("expectedFee"),
                dueDateIso = o.getString("dueDateIso"),
                isWaived = o.optBoolean("isWaived", false),
                waivedReason = o.optString("waivedReason"),
                note = o.optString("note"),
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
        }
        val payments = root.optJSONArray("payments").mapObjects { o ->
            PaymentTransactionEntity(
                id = o.getLong("id"),
                studentId = o.getLong("studentId"),
                yearMonthKey = o.getInt("yearMonthKey"),
                amount = o.getLong("amount"),
                paymentDateIso = o.getString("paymentDateIso"),
                method = o.optString("method", "cash"),
                receiptNumber = o.getString("receiptNumber"),
                isAdvance = o.optBoolean("isAdvance", false),
                note = o.optString("note"),
                isReversed = o.optBoolean("isReversed", false),
                reversedReason = o.optString("reversedReason"),
                reversedAtEpochMs = if (o.has("reversedAtEpochMs") && !o.isNull("reversedAtEpochMs")) o.getLong("reversedAtEpochMs") else null,
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
        }
        val receipts = root.optJSONArray("receipts").mapObjects { o ->
            PaymentReceiptEntity(
                id = o.getLong("id"),
                receiptNumber = o.getString("receiptNumber"),
                transactionId = o.getLong("transactionId"),
                studentId = o.getLong("studentId"),
                studentNameSnapshot = o.optString("studentNameSnapshot"),
                studentCodeSnapshot = o.optString("studentCodeSnapshot"),
                yearMonthKey = o.getInt("yearMonthKey"),
                amountReceived = o.getLong("amountReceived"),
                remainingBalanceAfter = o.optLong("remainingBalanceAfter", 0L),
                paymentDateIso = o.getString("paymentDateIso"),
                method = o.optString("method", "cash"),
                teacherNameSnapshot = o.optString("teacherNameSnapshot"),
                academyNameSnapshot = o.optString("academyNameSnapshot"),
                note = o.optString("note"),
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
        }
        val attendance = root.optJSONArray("attendance").mapObjects { o ->
            AttendanceEntity(
                id = o.getLong("id"),
                studentId = o.getLong("studentId"),
                batchId = if (o.isNull("batchId")) null else o.getLong("batchId"),
                subject = o.optString("subject"),
                dateIso = o.getString("dateIso"),
                status = o.getString("status"),
                note = o.optString("note"),
                createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
        }

        return TutionPayBackupSnapshot(
            version = root.optInt("version", 1),
            exportedAtEpochMs = root.optLong("exportedAtEpochMs", System.currentTimeMillis()),
            categories = categories,
            batches = batches,
            scheduleSlots = slots,
            students = students,
            obligations = obligations,
            payments = payments,
            receipts = receipts,
            attendance = attendance
        )
    }

    fun toStudentsCsv(students: List<StudentEntity>, payments: List<PaymentTransactionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("Student ID,Full Name,Class,Section,Group,Primary Subject,Batch,Phone,Guardian Phone,Admission Date,Monthly Fee,Status,Total Paid")
        val paidByStudent = payments.filter { !it.isReversed }.groupBy { it.studentId }.mapValues { (_, list) -> list.sumOf { it.amount } }
        students.forEach { s ->
            val cols = listOf(
                s.studentCode, s.fullName, s.classLevel, s.section, s.academicGroup,
                s.primarySubject, s.batchNameSnapshot, s.phone, s.guardianPhone,
                s.admissionDateIso, s.monthlyFee.toString(), s.lifecycleStatus,
                (paidByStudent[s.id] ?: 0L).toString()
            )
            sb.appendLine(cols.joinToString(",") { csvEscape(it) })
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val safe = raw.replace("\"", "\"\"")
        return if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) "\"$safe\"" else safe
    }

    private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) {
            list.add(transform(getJSONObject(i)))
        }
        return list
    }
}
