package com.example.data.export

import com.example.data.repository.FullBackupPayload
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CalculationSnapshot
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTransaction
import com.example.domain.PaymentType
import com.example.domain.SalaryMethod
import com.example.domain.ScheduleType
import com.example.domain.Teacher
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON backup/restore serializer and CSV exporter using built-in org.json.
 * Zero external reflection dependencies; schema-versioned and validated on import.
 */
object BackupManager {

    private const val APP_TAG = "TutorLedger"
    private const val SCHEMA_VERSION = 1

    fun serializeToJson(payload: FullBackupPayload): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAtMillis", payload.exportedAtMillis)
        root.put("currencySymbol", payload.currencySymbol)

        val teachersArr = JSONArray()
        payload.teachers.forEach { t ->
            val obj = JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("designation", t.designation)
                put("subjects", JSONArray(t.subjects))
                put("avatarColorHex", t.avatarColorHex)
                put("phone", t.phone)
                put("notes", t.notes)
                put("salaryMethod", t.salaryMethod.name)
                put("requiredDaysPerCycle", t.requiredDaysPerCycle)
                put("salaryPerCycle", t.salaryPerCycle)
                put("scheduleType", t.scheduleType.name)
                put("scheduleWeekdays", JSONArray(t.scheduleWeekdays.sorted()))
                put("preferredTime", t.preferredTime)
                put("isActive", t.isActive)
                put("openingCarryForwardDays", t.openingCarryForwardDays)
                put("openingBalanceDue", t.openingBalanceDue)
                put("createdAtMillis", t.createdAtMillis)
                put("updatedAtMillis", t.updatedAtMillis)
            }
            teachersArr.put(obj)
        }
        root.put("teachers", teachersArr)

        val attArr = JSONArray()
        payload.attendanceRecords.forEach { a ->
            val obj = JSONObject().apply {
                put("id", a.id)
                put("teacherId", a.teacherId)
                put("dateEpochDay", a.dateEpochDay)
                put("subject", a.subject)
                put("attendanceStatus", a.attendanceStatus.name)
                put("completionStatus", a.completionStatus.name)
                put("countsTowardCycle", a.countsTowardCycle)
                put("dayWeight", a.dayWeight)
                put("notes", a.notes)
                put("updatedAtMillis", a.updatedAtMillis)
            }
            attArr.put(obj)
        }
        root.put("attendanceRecords", attArr)

        val payArr = JSONArray()
        payload.paymentTransactions.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("teacherId", p.teacherId)
                put("dateEpochDay", p.dateEpochDay)
                put("amount", p.amount)
                put("paymentType", p.paymentType.name)
                if (p.cycleNumber != null) put("cycleNumber", p.cycleNumber) else put("cycleNumber", JSONObject.NULL)
                put("paymentMethod", p.paymentMethod.name)
                put("referenceNote", p.referenceNote)
                put("createdAtMillis", p.createdAtMillis)
            }
            payArr.put(obj)
        }
        root.put("paymentTransactions", payArr)

        val snapArr = JSONArray()
        payload.snapshots.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                put("teacherId", s.teacherId)
                put("teacherName", s.teacherName)
                put("snapshotDateEpochDay", s.snapshotDateEpochDay)
                put("totalCompletedDays", s.totalCompletedDays)
                put("completedCycles", s.completedCycles)
                put("carryForwardDays", s.carryForwardDays)
                put("requiredDaysPerCycle", s.requiredDaysPerCycle)
                put("earnedFromCompletedCycles", s.earnedFromCompletedCycles)
                put("proratedCurrentCycle", s.proratedCurrentCycle)
                put("totalPaid", s.totalPaid)
                put("payableBalance", s.payableBalance)
                put("statusLabel", s.statusLabel)
                put("note", s.note)
                put("createdAtMillis", s.createdAtMillis)
            }
            snapArr.put(obj)
        }
        root.put("snapshots", snapArr)

        return root.toString(2)
    }

    fun parseFromJson(jsonText: String): Result<FullBackupPayload> = runCatching {
        val root = JSONObject(jsonText)
        val teachersArr = root.getJSONArray("teachers")
        val teachers = (0 until teachersArr.length()).map { idx ->
            val obj = teachersArr.getJSONObject(idx)
            val subjectsArr = obj.optJSONArray("subjects") ?: JSONArray()
            val subjects = (0 until subjectsArr.length()).mapNotNull { subjectsArr.optString(it).takeIf { s -> s.isNotBlank() } }
            val weekdaysArr = obj.optJSONArray("scheduleWeekdays") ?: JSONArray()
            val weekdays = (0 until weekdaysArr.length()).map { weekdaysArr.optInt(it) }.filter { it in 1..7 }.toSet()
            Teacher(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                designation = obj.optString("designation", "Sir"),
                subjects = subjects,
                avatarColorHex = obj.optString("avatarColorHex", "#0E5A4C"),
                avatarPath = null,
                phone = obj.optString("phone", ""),
                notes = obj.optString("notes", ""),
                salaryMethod = SalaryMethod.fromName(obj.optString("salaryMethod", SalaryMethod.CUSTOM_DAYS.name)),
                requiredDaysPerCycle = obj.optInt("requiredDaysPerCycle", 12).coerceAtLeast(1),
                salaryPerCycle = obj.optDouble("salaryPerCycle", 0.0).coerceAtLeast(0.0),
                scheduleType = ScheduleType.fromName(obj.optString("scheduleType", ScheduleType.FLEXIBLE.name)),
                scheduleWeekdays = weekdays,
                preferredTime = obj.optString("preferredTime", ""),
                isActive = obj.optBoolean("isActive", true),
                openingCarryForwardDays = obj.optDouble("openingCarryForwardDays", 0.0).coerceAtLeast(0.0),
                openingBalanceDue = obj.optDouble("openingBalanceDue", 0.0),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }

        val attArr = root.optJSONArray("attendanceRecords") ?: JSONArray()
        val attendance = (0 until attArr.length()).map { idx ->
            val obj = attArr.getJSONObject(idx)
            AttendanceRecord(
                id = obj.optLong("id", 0L),
                teacherId = obj.getLong("teacherId"),
                dateEpochDay = obj.getLong("dateEpochDay"),
                subject = obj.optString("subject", ""),
                attendanceStatus = AttendanceStatus.fromName(obj.optString("attendanceStatus", AttendanceStatus.PRESENT.name)),
                completionStatus = CompletionStatus.fromName(obj.optString("completionStatus", CompletionStatus.COMPLETED.name)),
                countsTowardCycle = obj.optBoolean("countsTowardCycle", true),
                dayWeight = obj.optDouble("dayWeight", 1.0).coerceIn(0.0, 1.0),
                notes = obj.optString("notes", ""),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }

        val payArr = root.optJSONArray("paymentTransactions") ?: JSONArray()
        val payments = (0 until payArr.length()).map { idx ->
            val obj = payArr.getJSONObject(idx)
            PaymentTransaction(
                id = obj.optLong("id", 0L),
                teacherId = obj.getLong("teacherId"),
                dateEpochDay = obj.getLong("dateEpochDay"),
                amount = obj.getDouble("amount").coerceAtLeast(0.0),
                paymentType = PaymentType.fromName(obj.optString("paymentType", PaymentType.CYCLE_PAYMENT.name)),
                cycleNumber = if (obj.isNull("cycleNumber")) null else obj.optInt("cycleNumber"),
                paymentMethod = PaymentMethod.fromName(obj.optString("paymentMethod", PaymentMethod.CASH.name)),
                referenceNote = obj.optString("referenceNote", ""),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
            )
        }

        val snapArr = root.optJSONArray("snapshots") ?: JSONArray()
        val snapshots = (0 until snapArr.length()).map { idx ->
            val obj = snapArr.getJSONObject(idx)
            CalculationSnapshot(
                id = obj.optLong("id", 0L),
                teacherId = obj.getLong("teacherId"),
                teacherName = obj.optString("teacherName", ""),
                snapshotDateEpochDay = obj.optLong("snapshotDateEpochDay", LedgerDate.today().epochDay),
                totalCompletedDays = obj.optDouble("totalCompletedDays", 0.0),
                completedCycles = obj.optInt("completedCycles", 0),
                carryForwardDays = obj.optDouble("carryForwardDays", 0.0),
                requiredDaysPerCycle = obj.optInt("requiredDaysPerCycle", 12),
                earnedFromCompletedCycles = obj.optDouble("earnedFromCompletedCycles", 0.0),
                proratedCurrentCycle = obj.optDouble("proratedCurrentCycle", 0.0),
                totalPaid = obj.optDouble("totalPaid", 0.0),
                payableBalance = obj.optDouble("payableBalance", 0.0),
                statusLabel = obj.optString("statusLabel", ""),
                note = obj.optString("note", ""),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
            )
        }

        FullBackupPayload(
            schemaVersion = root.optInt("schemaVersion", 1),
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            currencySymbol = root.optString("currencySymbol", "৳"),
            teachers = teachers,
            attendanceRecords = attendance,
            paymentTransactions = payments,
            snapshots = snapshots
        )
    }

    fun exportAttendanceCsv(
        teachers: List<Teacher>,
        attendanceRecords: List<AttendanceRecord>
    ): String {
        val teacherMap = teachers.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("Date,Teacher,Designation,Subject,Attendance Status,Completion Status,Counts Toward Cycle,Day Weight,Notes")
        attendanceRecords.sortedWith(compareBy<AttendanceRecord> { it.dateEpochDay }.thenBy { it.teacherId }).forEach { r ->
            val t = teacherMap[r.teacherId]
            sb.appendLine(
                listOf(
                    r.date.numericLabel(),
                    csvEscape(t?.name ?: "Unknown"),
                    csvEscape(t?.designation ?: ""),
                    csvEscape(r.subject),
                    csvEscape(r.attendanceStatus.label),
                    csvEscape(r.completionStatus.label),
                    if (r.countsTowardCycle) "Yes" else "No",
                    r.effectiveDays.toString(),
                    csvEscape(r.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n')
        return if (needsQuotes) "\"${raw.replace("\"", "\"\"")}\"" else raw
    }
}
