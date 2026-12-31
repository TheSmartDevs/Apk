package com.example.domain

enum class SalaryMethod(val label: String, val subtitle: String) {
    FIXED_DAYS("Fixed Days", "e.g., 30 completed days = 1 cycle"),
    CUSTOM_DAYS("Custom Days", "e.g., 12 completed days = 1 cycle"),
    PER_CLASS("Per Class", "Earn per completed teaching day");

    companion object {
        fun fromName(raw: String): SalaryMethod =
            entries.firstOrNull { it.name == raw } ?: CUSTOM_DAYS
    }
}

enum class ScheduleType(val label: String) {
    EVERY_DAY("Every Day"),
    ALTERNATE_DAY("Alternate Days"),
    SPECIFIC_WEEKDAYS("Specific Weekdays"),
    FLEXIBLE("Flexible / Irregular");

    companion object {
        fun fromName(raw: String): ScheduleType =
            entries.firstOrNull { it.name == raw } ?: FLEXIBLE
    }
}

enum class AttendanceStatus(val label: String, val eligibleByDefault: Boolean) {
    PRESENT("Present", true),
    MAKEUP("Make-up Class", true),
    ABSENT("Absent", false),
    CANCELLED("Cancelled", false);

    companion object {
        fun fromName(raw: String): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class CompletionStatus(val label: String, val defaultWeight: Double) {
    COMPLETED("Completed", 1.0),
    PARTIAL("Partial (0.5 day)", 0.5),
    INCOMPLETE("Incomplete", 0.0),
    SCHEDULED("Scheduled", 0.0);

    companion object {
        fun fromName(raw: String): CompletionStatus =
            entries.firstOrNull { it.name == raw } ?: COMPLETED
    }
}

enum class PaymentType(val label: String, val isCreditToTeacherPayable: Boolean, val isDeductionFromPayable: Boolean) {
    CYCLE_PAYMENT("Cycle Salary Payment", false, false),
    PARTIAL_PAYMENT("Partial Payment", false, false),
    ADVANCE_PAYMENT("Advance Payment", false, false),
    ADJUSTMENT_ADD("Bonus / Extra Due (+)", true, false),
    ADJUSTMENT_DEDUCT("Adjustment / Deduction (−)", false, true);

    val isDirectCashPaid: Boolean
        get() = this == CYCLE_PAYMENT || this == PARTIAL_PAYMENT || this == ADVANCE_PAYMENT

    companion object {
        fun fromName(raw: String): PaymentType =
            entries.firstOrNull { it.name == raw } ?: CYCLE_PAYMENT
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    MOBILE_BANKING("Mobile Banking"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        fun fromName(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ReportScope(val label: String) {
    ALL_TEACHERS("All Tutors"),
    INDIVIDUAL("Single Tutor")
}

enum class ReportType(val label: String) {
    COMPLETE_SUMMARY("Complete Summary"),
    MONTHLY_SUMMARY("Monthly Summary"),
    CUSTOM_RANGE("Custom Date Range"),
    INDIVIDUAL_CYCLE("Individual Cycle"),
    PAYMENT_HISTORY("Payment History"),
    TEACHING_HISTORY("Teaching History")
}

enum class TeacherSortOption(val label: String) {
    DUE_DESC("Highest Payable"),
    PROGRESS_DESC("Closest to Cycle"),
    DAYS_DESC("Most Days"),
    NAME_ASC("Name A–Z")
}

enum class TeacherFilterOption(val label: String) {
    ALL("Active"),
    DUE("Payable Due"),
    APPROACHING("Approaching"),
    INCOMPLETE("Incomplete"),
    SETTLED("Settled"),
    ARCHIVED("Archived")
}

enum class CycleStatus(val label: String) {
    COMPLETED_PAID("Paid"),
    COMPLETED_PARTIAL("Partially Paid"),
    COMPLETED_UNPAID("Payable Due"),
    INCOMPLETE("Incomplete salary cycle"),
    NO_RECORDS("No classes yet")
}

data class Teacher(
    val id: Long = 0,
    val name: String,
    val designation: String = "Sir",
    val subjects: List<String> = emptyList(),
    val avatarColorHex: String = "#0E5A4C",
    val avatarPath: String? = null,
    val phone: String = "",
    val notes: String = "",
    val salaryMethod: SalaryMethod = SalaryMethod.CUSTOM_DAYS,
    val requiredDaysPerCycle: Int = 12,
    val salaryPerCycle: Double = 0.0,
    val scheduleType: ScheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
    val scheduleWeekdays: Set<Int> = setOf(1, 3, 5), // ISO 1=Mon..7=Sun
    val preferredTime: String = "",
    val isActive: Boolean = true,
    val openingCarryForwardDays: Double = 0.0,
    val openingBalanceDue: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = if (designation.isBlank()) name.trim() else "${name.trim()} ${designation.trim()}"

    val initials: String
        get() = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "T" }

    val effectiveRequiredDays: Int
        get() = when (salaryMethod) {
            SalaryMethod.PER_CLASS -> 1
            else -> requiredDaysPerCycle.coerceAtLeast(1)
        }

    val scheduleSummary: String
        get() = when (scheduleType) {
            ScheduleType.EVERY_DAY -> "Every day"
            ScheduleType.ALTERNATE_DAY -> "Every other day"
            ScheduleType.SPECIFIC_WEEKDAYS -> {
                if (scheduleWeekdays.isEmpty()) "Flexible days"
                else scheduleWeekdays.sorted().joinToString(", ") { LedgerDate.dayOfWeekShort(it) }
            }
            ScheduleType.FLEXIBLE -> "Flexible schedule"
        }

    fun isScheduledOn(date: LedgerDate, lastTeachingDate: LedgerDate? = null): Boolean {
        if (!isActive) return false
        return when (scheduleType) {
            ScheduleType.EVERY_DAY -> true
            ScheduleType.SPECIFIC_WEEKDAYS -> date.isoDayOfWeek in scheduleWeekdays
            ScheduleType.ALTERNATE_DAY -> {
                val anchor = lastTeachingDate?.epochDay ?: (date.epochDay - 2)
                val diff = kotlin.math.abs(date.epochDay - anchor)
                diff % 2L == 0L
            }
            ScheduleType.FLEXIBLE -> false
        }
    }
}

data class AttendanceRecord(
    val id: Long = 0,
    val teacherId: Long,
    val dateEpochDay: Long,
    val subject: String,
    val attendanceStatus: AttendanceStatus,
    val completionStatus: CompletionStatus,
    val countsTowardCycle: Boolean,
    val dayWeight: Double, // 1.0 full day, 0.5 half/partial day, 0.0 none
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val date: LedgerDate get() = LedgerDate.fromEpochDay(dateEpochDay)

    val effectiveHalfUnits: Int
        get() {
            if (!countsTowardCycle) return 0
            if (attendanceStatus == AttendanceStatus.ABSENT || attendanceStatus == AttendanceStatus.CANCELLED) return 0
            return (dayWeight.coerceIn(0.0, 1.0) * 2.0 + 0.0001).toInt()
        }

    val effectiveDays: Double get() = effectiveHalfUnits / 2.0
}

data class PaymentTransaction(
    val id: Long = 0,
    val teacherId: Long,
    val dateEpochDay: Long,
    val amount: Double,
    val paymentType: PaymentType,
    val cycleNumber: Int? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val referenceNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val date: LedgerDate get() = LedgerDate.fromEpochDay(dateEpochDay)
}

data class CalculationSnapshot(
    val id: Long = 0,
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
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val date: LedgerDate get() = LedgerDate.fromEpochDay(snapshotDateEpochDay)
}

data class UserProfile(
    val fullName: String = "",
    val phoneNumber: String = "",
    val academicClass: String = "",
    val dateOfBirthEpochDay: Long? = null,
    val avatarPath: String? = null
) {
    val firstName: String
        get() = fullName.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: ""

    val initials: String
        get() = fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "TP" }

    val formattedPhone: String
        get() = PhoneUtils.formatDisplay(phoneNumber)

    val birthDateFormatted: String
        get() = dateOfBirthEpochDay?.let { LedgerDate.fromEpochDay(it).fullLabel() } ?: ""

    val isComplete: Boolean
        get() = fullName.trim().isNotBlank() &&
            academicClass.trim().isNotBlank() &&
            dateOfBirthEpochDay != null &&
            dateOfBirthEpochDay <= LedgerDate.today().epochDay
}

enum class AppLanguage(val code: String, val nativeLabel: String, val englishLabel: String) {
    ENGLISH("en", "English", "English"),
    BANGLA("bn", "বাংলা", "Bangla");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ENGLISH
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val lastPdfLanguage: AppLanguage = AppLanguage.ENGLISH,
    val currencySymbol: String = "৳",
    val defaultRequiredDays: Int = 12,
    val remindersEnabled: Boolean = true,
    val upcomingRemindersEnabled: Boolean = true,
    val overdueRemindersEnabled: Boolean = true,
    val notificationPromptShown: Boolean = false,
    val demoDataSeeded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val userProfile: UserProfile = UserProfile()
)

val AcademicClassOptions = listOf(
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9", "Class 10 (SSC)",
    "Class 11 (HSC)", "Class 12 (HSC)", "O Level", "A Level",
    "Undergraduate", "Postgraduate", "Other"
)

val AvatarPaletteHexes = listOf(
    "#0E5A4C", // Deep Emerald
    "#2E5A88", // Slate Indigo
    "#B36B16", // Burnished Amber
    "#8E3B46", // Mulberry Crimson
    "#556B2F", // Olive Sage
    "#5E4B8B", // Royal Plum
    "#1E7878", // Petrol Teal
    "#7A5538"  // Espresso Bronze
)

val CurrencyOptions = listOf("৳", "₹", "$", "€", "£", "AED ")

val DesignationPresets = listOf("Sir", "Madam", "Prof.", "Dr.", "Ustad", "Mentor")
