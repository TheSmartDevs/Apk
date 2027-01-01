package com.tutionpay.domain

import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.StudentEntity

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    BENGALI("bn");

    val isBengali: Boolean get() = this == BENGALI

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class PaymentMethod(val key: String, val labelEn: String, val labelBn: String) {
    CASH("cash", "Cash", "নগদ"),
    BKASH("bkash", "bKash", "বিকাশ"),
    NAGAD("nagad", "Nagad", "নগদ অ্যাপ"),
    BANK("bank", "Bank Transfer", "ব্যাংক ট্রান্সফার"),
    OTHER("other", "Other", "অন্যান্য");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    companion object {
        fun fromKey(key: String): PaymentMethod =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CASH
    }
}

enum class PaymentStatus(val key: String, val labelEn: String, val labelBn: String) {
    PAID("paid", "Paid", "পরিশোধিত"),
    ADVANCE_PAID("advance", "Advance Paid", "অগ্রিম পরিশোধিত"),
    PARTIAL("partial", "Partial", "আংশিক"),
    UNPAID("unpaid", "Due", "বকেয়া"),
    OVERDUE("overdue", "Overdue", "বিলম্বিত"),
    WAIVED("waived", "Waived", "মওকুফ"),
    UPCOMING("upcoming", "Upcoming", "আসন্ন"),
    INACTIVE("inactive", "Inactive", "নিষ্ক্রিয়");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    val isPaidGroup: Boolean get() = this == PAID || this == ADVANCE_PAID || this == WAIVED
    val isDueGroup: Boolean get() = this == UNPAID || this == OVERDUE
}

enum class StudentLifecycleStatus(val key: String) {
    ACTIVE("active"),
    INACTIVE("inactive"),
    ARCHIVED("archived");

    companion object {
        fun fromKey(key: String): StudentLifecycleStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AttendanceStatus(val key: String, val labelEn: String, val labelBn: String) {
    PRESENT("present", "Present", "উপস্থিত"),
    ABSENT("absent", "Absent", "অনুপস্থিত"),
    CANCELLED("cancelled", "Cancelled", "বাতিল"),
    RESCHEDULED("rescheduled", "Rescheduled", "পুনঃনির্ধারিত");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    companion object {
        fun fromKey(key: String): AttendanceStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PRESENT
    }
}

enum class CategoryType(val key: String, val labelEn: String, val labelBn: String) {
    CLASS_LEVEL("class", "Classes", "শ্রেণি"),
    ACADEMIC_GROUP("group", "Academic Groups", "বিভাগ"),
    SUBJECT("subject", "Subjects", "বিষয়"),
    BATCH_TYPE("batch_type", "Batch Types", "ব্যাচের ধরন");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    companion object {
        fun fromKey(key: String): CategoryType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CLASS_LEVEL
    }
}

enum class StudentFilterOption {
    ALL, ACTIVE, PAID, PARTIAL, DUE, OVERDUE, UPCOMING, INACTIVE, ARCHIVED
}

enum class StudentSortOption {
    NAME_ASC, ADMISSION_NEWEST, FEE_HIGH, STATUS_DUE_FIRST
}

enum class ReportType(val key: String, val titleEn: String, val titleBn: String, val subtitleEn: String, val subtitleBn: String) {
    STUDENT_DATA(
        "student_data",
        "Student Data Report",
        "শিক্ষার্থী ডেটা রিপোর্ট",
        "Official 2-column profile cards with tutor & academy headers",
        "শিক্ষক ও একাডেমি প্রোফাইলসহ ২-কলামের শিক্ষার্থী কার্ড"
    ),
    COMPLETE_DIRECTORY(
        "directory",
        "Complete Student Directory",
        "সম্পূর্ণ শিক্ষার্থী তালিকা",
        "Tabular roster with ID, class, subject, batch & contact",
        "আইডি, শ্রেণি, বিষয়, ব্যাচ ও ফোনসহ পূর্ণ তালিকা"
    ),
    INDIVIDUAL_STUDENT(
        "individual",
        "Individual Student Profile",
        "একক শিক্ষার্থী প্রোফাইল",
        "Full profile, payment ledger & attendance summary",
        "সম্পূর্ণ প্রোফাইল, পেমেন্ট লেজার ও উপস্থিতি সারসংক্ষেপ"
    ),
    MONTHLY_PAYMENT(
        "monthly_payment",
        "Monthly Payment Report",
        "মাসিক পেমেন্ট রিপোর্ট",
        "Expected, collected, due & method breakdown for a month",
        "একটি মাসের প্রত্যাশিত, আদায়, বকেয়া ও মাধ্যম বিবরণ"
    ),
    UNPAID_STUDENTS(
        "unpaid",
        "Unpaid Student Report",
        "বকেয়া শিক্ষার্থী রিপোর্ট",
        "Students with pending or overdue tuition this month",
        "চলতি মাসে বকেয়া বা বিলম্বিত টিউশন ফি তালিকা"
    ),
    OUTSTANDING_DUES(
        "outstanding_dues",
        "Outstanding Dues Report",
        "মোট বকেয়া রিপোর্ট",
        "Cumulative unpaid balances across all billing months",
        "সকল মাসের সম্মিলিত বকেয়া হিসাব"
    ),
    PAYMENT_RECEIPT(
        "receipt",
        "Payment Receipt",
        "পেমেন্ট রসিদ",
        "Printable receipt for any recorded tuition payment",
        "যে কোনো নিবন্ধিত পেমেন্টের প্রিন্টযোগ্য রসিদ"
    ),
    ATTENDANCE(
        "attendance",
        "Attendance Report",
        "উপস্থিতি রিপোর্ট",
        "Present, absent, cancelled & rescheduled class history",
        "উপস্থিত, অনুপস্থিত, বাতিল ও পুনঃনির্ধারিত ক্লাস ইতিহাস"
    ),
    CLASS_AND_BATCH(
        "class_batch",
        "Class & Batch Report",
        "শ্রেণি ও ব্যাচ রিপোর্ট",
        "Batch schedule, strength & monthly fee expectations",
        "ব্যাচের সময়সূচি, শিক্ষার্থী সংখ্যা ও প্রত্যাশিত ফি"
    ),
    CUSTOM_DATE_RANGE(
        "custom_range",
        "Custom Date-Range Report",
        "কাস্টম তারিখ-সীমা রিপোর্ট",
        "All payments & attendance recorded within chosen dates",
        "নির্বাচিত তারিখের মধ্যে সকল পেমেন্ট ও উপস্থিতি"
    );

    fun title(bengali: Boolean): String = if (bengali) titleBn else titleEn
    fun subtitle(bengali: Boolean): String = if (bengali) subtitleBn else subtitleEn
}

data class TeacherProfile(
    val fullName: String = "",
    val photoPath: String = "",
    val qualification: String = "",
    val primarySubject: String = "",
    val additionalSubjects: String = "",
    val teachingSection: String = "",
    val phone: String = "",
    val batchName: String = "",
    val batchTime: String = "",
    val batchSchedule: String = "",
    val email: String = "",
    val address: String = "",
    val experience: String = "",
    val designation: String = "",
    val notes: String = ""
) {
    val isComplete: Boolean get() = fullName.isNotBlank()
}

data class AcademyProfile(
    val academyName: String = "",
    val logoPath: String = "",
    val oathOrMotto: String = "",
    val establishedSince: String = "",
    val location: String = "",
    val phone: String = "",
    val mentorName: String = "",
    val description: String = "",
    val additionalInfo: String = ""
) {
    val isConfigured: Boolean get() = academyName.isNotBlank()
}

enum class ReminderFrequency(val key: String, val labelEn: String, val labelBn: String, val daysInterval: Int) {
    DAILY("daily", "Daily", "প্রতিদিন", 1),
    EVERY_2_DAYS("every_2_days", "Every 2 Days", "২ দিন পরপর", 2),
    EVERY_3_DAYS("every_3_days", "Every 3 Days", "৩ দিন পরপর", 3),
    WEEKLY("weekly", "Weekly", "সাপ্তাহিক", 7);

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    companion object {
        fun fromKey(key: String): ReminderFrequency =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DAILY
    }
}

enum class SummaryCadence(val key: String, val labelEn: String, val labelBn: String) {
    DAILY("daily", "Daily", "দৈনিক"),
    WEEKLY("weekly", "Weekly", "সাপ্তাহিক"),
    MONTHLY("monthly", "Monthly", "মাসিক");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn

    companion object {
        fun fromKey(key: String): SummaryCadence =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MONTHLY
    }
}

enum class NotificationLanguageMode(val key: String, val labelEn: String, val labelBn: String) {
    FOLLOW_APP("follow_app", "Follow App", "অ্যাপ অনুযায়ী"),
    ENGLISH("en", "English", "ইংরেজি"),
    BENGALI("bn", "বাংলা", "বাংলা");

    fun label(bengali: Boolean): String = if (bengali) labelBn else labelEn
    fun resolve(appLanguage: AppLanguage): AppLanguage = when (this) {
        FOLLOW_APP -> appLanguage
        ENGLISH -> AppLanguage.ENGLISH
        BENGALI -> AppLanguage.BENGALI
    }

    companion object {
        fun fromKey(key: String): NotificationLanguageMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOLLOW_APP
    }
}

data class NotificationPreferences(
    val enabled: Boolean = true,
    val monthlyTuitionReminders: Boolean = true,
    val dueReminders: Boolean = true,
    val overdueAlerts: Boolean = true,
    val partialPaymentAlerts: Boolean = true,
    val upcomingBatchAlerts: Boolean = true,
    val classScheduleAlerts: Boolean = true,
    val attendanceAlerts: Boolean = true,
    val paymentReceivedAlerts: Boolean = true,
    val monthlySummaryAlerts: Boolean = true,
    val importantAppAlerts: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val frequency: ReminderFrequency = ReminderFrequency.DAILY,
    val summaryCadence: SummaryCadence = SummaryCadence.MONTHLY,
    val languageMode: NotificationLanguageMode = NotificationLanguageMode.FOLLOW_APP,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 7,
    val quietEndMinute: Int = 0
) {
    val activeCategoryCount: Int
        get() = listOf(
            monthlyTuitionReminders,
            dueReminders,
            overdueAlerts,
            partialPaymentAlerts,
            upcomingBatchAlerts,
            classScheduleAlerts,
            attendanceAlerts,
            monthlySummaryAlerts,
            importantAppAlerts
        ).count { it }
}

data class AppPreferences(
    val onboardingComplete: Boolean = false,
    val onboardingStep: Int = 0,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val lastPdfLanguage: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencySymbol: String = "৳",
    val enabledPaymentMethods: Set<String> = PaymentMethod.entries.map { it.key }.toSet(),
    val teacherProfile: TeacherProfile = TeacherProfile(),
    val academyProfile: AcademyProfile = AcademyProfile(),
    val notifications: NotificationPreferences = NotificationPreferences()
)

data class StudentMonthlySnapshot(
    val student: StudentEntity,
    val batch: BatchEntity?,
    val yearMonthKey: Int,
    val expectedFee: Long,
    val paidAmount: Long,
    val balanceDue: Long,
    val advanceCredit: Long,
    val status: PaymentStatus,
    val isWaived: Boolean,
    val lastPaymentDateIso: String?,
    val allTimePaid: Long,
    val allTimeOutstanding: Long
)

data class MonthlyCollectionSummary(
    val yearMonthKey: Int,
    val expectedTotal: Long,
    val collectedTotal: Long,
    val remainingDue: Long,
    val overdueTotal: Long,
    val totalStudents: Int,
    val paidCount: Int,
    val partialCount: Int,
    val unpaidCount: Int,
    val overdueCount: Int,
    val upcomingCount: Int,
    val inactiveCount: Int,
    val waivedCount: Int
) {
    val collectionPercent: Int
        get() = if (expectedTotal <= 0L) 0 else ((collectedTotal * 100L) / expectedTotal).toInt().coerceIn(0, 100)
}

data class DistributionSlice(
    val label: String,
    val count: Int,
    val amount: Long
)

data class BatchCollectionSummary(
    val batch: BatchEntity,
    val studentCount: Int,
    val expectedTotal: Long,
    val collectedTotal: Long,
    val outstandingTotal: Long,
    val paidCount: Int,
    val partialCount: Int,
    val unpaidCount: Int,
    val overdueCount: Int
) {
    val collectionPercent: Int
        get() = if (expectedTotal <= 0L) 0 else ((collectedTotal * 100L) / expectedTotal).toInt().coerceIn(0, 100)
}

data class DashboardMetrics(
    val totalStudents: Int,
    val activeStudents: Int,
    val inactiveStudents: Int,
    val archivedStudents: Int,
    val currentMonth: MonthlyCollectionSummary,
    val previousMonth: MonthlyCollectionSummary,
    val totalCollectedAllTime: Long,
    val totalOutstandingAllTime: Long,
    val monthlyTrend: List<MonthlyCollectionSummary>,
    val subjectDistribution: List<DistributionSlice>,
    val classDistribution: List<DistributionSlice>,
    val batchCollections: List<BatchCollectionSummary>,
    val recentPayments: List<PaymentWithStudent>
)

data class PaymentWithStudent(
    val transaction: PaymentTransactionEntity,
    val studentName: String,
    val studentCode: String,
    val studentClass: String
)

data class StudentDataReportPage(
    val pageIndex: Int,
    val totalPages: Int,
    val items: List<StudentMonthlySnapshot>
)

fun formatCurrency(amount: Long, symbol: String, bengali: Boolean): String {
    val absValue = kotlin.math.abs(amount)
    val grouped = formatWithGrouping(absValue)
    val digits = if (bengali) LedgerDate.toBengaliDigits(grouped) else grouped
    val sign = if (amount < 0) "-" else ""
    return "$sign$symbol$digits"
}

private fun formatWithGrouping(value: Long): String {
    val s = value.toString()
    if (s.length <= 3) return s
    // Standard South Asian grouping (e.g., 1,25,000) for natural ৳ formatting
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    val sb = StringBuilder()
    var count = 0
    for (i in rest.length - 1 downTo 0) {
        sb.append(rest[i])
        count++
        if (count == 2 && i > 0) {
            sb.append(',')
            count = 0
        }
    }
    return sb.reverse().toString() + "," + last3
}
