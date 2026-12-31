package com.example.domain.notifications

import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.Teacher

enum class NotificationCategory(
    val channelBaseId: String,
    val labelEn: String,
    val labelBn: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val defaultEnabled: Boolean = true
) {
    MISSING_ENTRY(
        channelBaseId = "tp_missing_entry",
        labelEn = "Missing Teaching Entries",
        labelBn = "বাদ পড়া ক্লাসের রিমাইন্ডার",
        descriptionEn = "Reminds when a scheduled tutor class has not been logged yet",
        descriptionBn = "নির্ধারিত শিক্ষকের ক্লাস এখনো এন্ট্রি না হলে মনে করিয়ে দেবে",
        defaultEnabled = true
    ),
    PAYMENT(
        channelBaseId = "tp_payment",
        labelEn = "Payment Reminders",
        labelBn = "পেমেন্ট রিমাইন্ডার",
        descriptionEn = "Alerts for completed cycles with remaining payable balances",
        descriptionBn = "সম্পন্ন বেতন চক্রের বকেয়া পরিশোধের স্মারক",
        defaultEnabled = true
    ),
    SALARY_CYCLE(
        channelBaseId = "tp_salary_cycle",
        labelEn = "Salary Cycle Alerts",
        labelBn = "বেতন চক্রের সতর্কতা",
        descriptionEn = "Notifies when 1–2 classes remain before a cycle unlocks",
        descriptionBn = "চক্র পূর্ণ হতে ১–২ দিন বাকি থাকলে সতর্ক করবে",
        defaultEnabled = true
    ),
    GENERAL(
        channelBaseId = "tp_general",
        labelEn = "General App Reminders",
        labelBn = "সাধারণ অ্যাপ রিমাইন্ডার",
        descriptionEn = "Optional daily ledger check-in or custom reminders",
        descriptionBn = "ঐচ্ছিক দৈনিক খাতা যাচাই বা কাস্টম রিমাইন্ডার",
        defaultEnabled = false
    ),
    SYSTEM(
        channelBaseId = "tp_system",
        labelEn = "Important System Alerts",
        labelBn = "গুরুত্বপূর্ণ সিস্টেম বার্তা",
        descriptionEn = "Payment confirmations and backup/schedule status alerts",
        descriptionBn = "পেমেন্ট নিশ্চিতকরণ ও সময়সূচি সংক্রান্ত বার্তা",
        defaultEnabled = true
    );

    companion object {
        fun fromName(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MISSING_ENTRY
    }
}

enum class NotificationLanguageMode(val labelEn: String, val labelBn: String) {
    FOLLOW_APP("Follow App Language", "অ্যাপের ভাষা অনুসরণ"),
    ENGLISH("English Only", "শুধু ইংরেজি"),
    BANGLA("Bangla Only", "শুধু বাংলা"),
    CUSTOM("Custom Templates", "কাস্টম টেমপ্লেট");

    fun resolveLanguage(appLanguage: AppLanguage): AppLanguage = when (this) {
        FOLLOW_APP -> appLanguage
        ENGLISH -> AppLanguage.ENGLISH
        BANGLA -> AppLanguage.BANGLA
        CUSTOM -> appLanguage
    }

    companion object {
        fun fromName(raw: String?): NotificationLanguageMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOLLOW_APP
    }
}

enum class SchedulingMode(val labelEn: String, val labelBn: String) {
    EXACT_TIMES("Exact Clock Times", "নির্দিষ্ট সময় অনুযায়ী"),
    RELATIVE_INTERVALS("Interval After Deadline", "সময়সীমার পর বিরতি অনুযায়ী");

    companion object {
        fun fromName(raw: String?): SchedulingMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXACT_TIMES
    }
}

enum class GroupingMode(val labelEn: String, val labelBn: String) {
    SEPARATE("Always Separate", "সবসময় আলাদা"),
    ALWAYS_GROUP("Always Group", "সবসময় একত্রে গ্রুপ"),
    AUTO_THRESHOLD("Auto-Group Threshold", "নির্দিষ্ট সংখ্যার বেশি হলে গ্রুপ");

    companion object {
        fun fromName(raw: String?): GroupingMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO_THRESHOLD
    }
}

enum class QuietHoursPolicy(val labelEn: String, val labelBn: String) {
    POSTPONE_TO_END("Postpone Until Quiet Hours End", "নীরব সময় শেষ হলে পাঠাবে"),
    SKIP("Skip Silently", "বাদ দিয়ে পরের সময় পাঠাবে");

    companion object {
        fun fromName(raw: String?): QuietHoursPolicy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POSTPONE_TO_END
    }
}

enum class ClockFormatMode(val labelEn: String, val labelBn: String) {
    FOLLOW_DEVICE("Device Default", "ডিভাইসের সময় ফরম্যাট"),
    HOUR_12("12-Hour (AM/PM)", "১২-ঘণ্টা"),
    HOUR_24("24-Hour", "২৪-ঘণ্টা");

    companion object {
        fun fromName(raw: String?): ClockFormatMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOLLOW_DEVICE
    }
}

enum class VibrationPattern(val labelEn: String, val labelBn: String, val timings: LongArray) {
    DEFAULT("Default", "ডিফল্ট", longArrayOf(0, 220, 120, 220)),
    GENTLE("Gentle Pulse", "হালকা", longArrayOf(0, 110)),
    STRONG("Strong Alert", "জোরালো", longArrayOf(0, 380, 140, 380, 140, 280)),
    DOUBLE_TAP("Double Tap", "ডাবল ট্যাপ", longArrayOf(0, 90, 90, 90));

    companion object {
        fun fromName(raw: String?): VibrationPattern =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

enum class DayPreset(val labelEn: String, val labelBn: String, val days: Set<Int>) {
    EVERY_DAY("Every Day", "প্রতিদিন", setOf(1, 2, 3, 4, 5, 6, 7)),
    WEEKDAYS_BD("BD Weekdays (Sun–Thu)", "কর্মদিবস (রবি–বৃহঃ)", setOf(7, 1, 2, 3, 4)),
    WEEKDAYS_INTL("Mon–Fri", "সোম–শুক্র", setOf(1, 2, 3, 4, 5)),
    WEEKENDS_BD("Weekend (Fri–Sat)", "সাপ্তাহিক ছুটি (শুক্র–শনি)", setOf(5, 6))
}

/**
 * A single customizable reminder slot (clock time).
 * daysOverride = null means follow the parent's allowed days; non-null restricts to ISO days 1..7.
 */
data class ReminderSlot(
    val id: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val label: String = "",
    val daysOverride: Set<Int>? = null
) {
    val minutesOfDay: Int get() = (hour.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)

    fun appliesToDay(isoDayOfWeek: Int): Boolean {
        val filter = daysOverride ?: return true
        return isoDayOfWeek in filter
    }
}

data class DayScheduleOverride(
    val isoDayOfWeek: Int, // 1=Mon..7=Sun
    val enabled: Boolean = true,
    val customSlots: List<ReminderSlot>? = null, // null = inherit global slots
    val quietStartMinutes: Int? = null,
    val quietEndMinutes: Int? = null
)

data class MessageTemplateSet(
    val firstTitle: String,
    val firstBody: String,
    val secondTitle: String,
    val secondBody: String,
    val finalTitle: String,
    val finalBody: String,
    val groupedTitle: String,
    val groupedBody: String
)

data class CategoryNotificationConfig(
    val enabled: Boolean = true,
    val schedulingMode: SchedulingMode = SchedulingMode.EXACT_TIMES,
    val slots: List<ReminderSlot> = emptyList(),
    val intervalMinutesList: List<Int> = listOf(60, 180, 360),
    val firstDelayMinutes: Int = 30,
    val cutoffMinutes: Int = 21 * 60 + 30, // 21:30
    val stopAfterCutoff: Boolean = true,
    val maxPerDay: Int = 3,
    val maxPerMissingEntry: Int = 3,
    val minGapMinutes: Int = 60,
    val repeatNextDay: Boolean = true,
    val rescheduleMissed: Boolean = false,
    val languageMode: NotificationLanguageMode = NotificationLanguageMode.FOLLOW_APP,
    val englishTemplates: MessageTemplateSet,
    val banglaTemplates: MessageTemplateSet,
    val customTemplates: MessageTemplateSet? = null,
    val soundEnabled: Boolean = true,
    val soundUri: String? = null,
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: VibrationPattern = VibrationPattern.DEFAULT,
    val badgeEnabled: Boolean = true,
    val quietHoursRespect: Boolean = true
)

data class QuietHoursConfig(
    val enabled: Boolean = false,
    val startMinutes: Int = 22 * 60, // 22:00
    val endMinutes: Int = 7 * 60,    // 07:00
    val policy: QuietHoursPolicy = QuietHoursPolicy.POSTPONE_TO_END,
    val deliverAfterEnd: Boolean = true,
    val perDayOverrides: Map<Int, Pair<Int, Int>> = emptyMap(),
    val bypassedCategories: Set<NotificationCategory> = setOf(NotificationCategory.SYSTEM)
) {
    /**
     * Checks if [minutesOfDay] falls inside quiet hours on [isoDayOfWeek].
     * Correctly handles overnight ranges (e.g., 22:00..07:00) and same-day ranges (e.g., 13:00..15:00).
     */
    fun isQuietAt(isoDayOfWeek: Int, minutesOfDay: Int, category: NotificationCategory): Boolean {
        if (!enabled) return false
        if (category in bypassedCategories) return false
        val range = perDayOverrides[isoDayOfWeek] ?: (startMinutes to endMinutes)
        val start = range.first.coerceIn(0, 1439)
        val end = range.second.coerceIn(0, 1439)
        if (start == end) return false
        return if (start < end) {
            minutesOfDay in start until end
        } else {
            // Overnight range (e.g. 22:00 -> 07:00)
            minutesOfDay >= start || minutesOfDay < end
        }
    }

    /**
     * Computes epoch millis of the next end of quiet hours (for postponing safely without spam).
     */
    fun minutesUntilQuietEnds(isoDayOfWeek: Int, minutesOfDay: Int): Int {
        val range = perDayOverrides[isoDayOfWeek] ?: (startMinutes to endMinutes)
        val end = range.second.coerceIn(0, 1439)
        return if (minutesOfDay < end) {
            end - minutesOfDay
        } else {
            (1440 - minutesOfDay) + end
        }
    }
}

data class GlobalNotificationSettings(
    val masterEnabled: Boolean = true,
    val clockFormat: ClockFormatMode = ClockFormatMode.FOLLOW_DEVICE,
    val globalLanguageMode: NotificationLanguageMode = NotificationLanguageMode.FOLLOW_APP,
    val allowedDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val selectedDaysOnly: Boolean = true,
    val dayOverrides: Map<Int, DayScheduleOverride> = emptyMap(),
    val quietHours: QuietHoursConfig = QuietHoursConfig(),
    val groupingMode: GroupingMode = GroupingMode.AUTO_THRESHOLD,
    val autoGroupThreshold: Int = 2,
    val defaultSoundEnabled: Boolean = true,
    val defaultSoundUri: String? = null,
    val defaultSoundTitle: String = "Default",
    val defaultVibrationEnabled: Boolean = true,
    val defaultVibrationPattern: VibrationPattern = VibrationPattern.DEFAULT,
    val defaultBadgeEnabled: Boolean = true,
    val defaultFallbackDeadlineMinutes: Int = 18 * 60, // 18:00 fallback if tutor has no preferredTime
    val categories: Map<NotificationCategory, CategoryNotificationConfig> = defaultCategoryConfigs()
) {
    fun categoryConfig(category: NotificationCategory): CategoryNotificationConfig =
        categories[category] ?: defaultCategoryConfig(category)

    companion object {
        fun defaultCategoryConfigs(): Map<NotificationCategory, CategoryNotificationConfig> =
            NotificationCategory.entries.associateWith { defaultCategoryConfig(it) }

        fun defaultCategoryConfig(category: NotificationCategory): CategoryNotificationConfig {
            val defaultSlots = when (category) {
                NotificationCategory.MISSING_ENTRY -> listOf(
                    ReminderSlot("slot_me_1", 19, 0, enabled = true, label = "Evening check"),
                    ReminderSlot("slot_me_2", 21, 0, enabled = true, label = "Night follow-up")
                )
                NotificationCategory.PAYMENT -> listOf(
                    ReminderSlot("slot_pay_1", 10, 0, enabled = true, label = "Morning reminder")
                )
                NotificationCategory.SALARY_CYCLE -> listOf(
                    ReminderSlot("slot_cyc_1", 10, 30, enabled = true, label = "Cycle update")
                )
                NotificationCategory.GENERAL -> listOf(
                    ReminderSlot("slot_gen_1", 20, 0, enabled = false, label = "Daily review")
                )
                NotificationCategory.SYSTEM -> emptyList()
            }
            return CategoryNotificationConfig(
                enabled = category.defaultEnabled,
                schedulingMode = SchedulingMode.EXACT_TIMES,
                slots = defaultSlots,
                intervalMinutesList = listOf(60, 180),
                firstDelayMinutes = 30,
                cutoffMinutes = 22 * 60,
                stopAfterCutoff = true,
                maxPerDay = if (category == NotificationCategory.MISSING_ENTRY) 3 else 1,
                maxPerMissingEntry = 3,
                minGapMinutes = if (category == NotificationCategory.MISSING_ENTRY) 60 else 180,
                repeatNextDay = true,
                rescheduleMissed = false,
                languageMode = NotificationLanguageMode.FOLLOW_APP,
                englishTemplates = NotificationTemplateEngine.defaultEnglishTemplates(category),
                banglaTemplates = NotificationTemplateEngine.defaultBanglaTemplates(category),
                customTemplates = null,
                soundEnabled = true,
                vibrationEnabled = category != NotificationCategory.SYSTEM,
                badgeEnabled = true,
                quietHoursRespect = category != NotificationCategory.SYSTEM
            )
        }
    }
}

data class TutorNotificationOverride(
    val teacherId: Long,
    val useCustomSettings: Boolean = false,
    val enabled: Boolean = true,
    val schedulingMode: SchedulingMode? = null,
    val customSlots: List<ReminderSlot>? = null,
    val intervalMinutesList: List<Int>? = null,
    val firstDelayMinutes: Int? = null,
    val cutoffMinutes: Int? = null,
    val maxPerDay: Int? = null,
    val minGapMinutes: Int? = null,
    val maxPerMissingEntry: Int? = null,
    val allowedDays: Set<Int>? = null,
    val quietHoursEnabled: Boolean? = null,
    val quietStartMinutes: Int? = null,
    val quietEndMinutes: Int? = null,
    val languageMode: NotificationLanguageMode? = null,
    val customTemplates: MessageTemplateSet? = null,
    val soundEnabled: Boolean? = null,
    val soundUri: String? = null,
    val soundTitle: String? = null,
    val vibrationEnabled: Boolean? = null
)

data class NotificationHistoryEntry(
    val id: Long = 0L,
    val teacherId: Long? = null,
    val teacherName: String = "",
    val category: NotificationCategory,
    val title: String,
    val body: String,
    val reminderNumber: Int = 1,
    val epochDay: Long,
    val timestampMillis: Long,
    val isRead: Boolean = false,
    val deepLinkRoute: String = "dashboard",
    val dedupKey: String = ""
)

data class ReminderDispatchState(
    val dedupKey: String,
    val teacherId: Long,
    val epochDay: Long,
    val category: NotificationCategory,
    val entryKey: String,
    val reminderCount: Int,
    val lastSentMillis: Long,
    val resolved: Boolean = false,
    val postponedUntilMillis: Long? = null
)

data class MissingEntryItem(
    val teacher: Teacher,
    val expectedDate: LedgerDate,
    val subject: String,
    val deadlineMinutesOfDay: Int,
    val remindersSent: Int,
    val maxAllowedReminders: Int,
    val isPostponedByQuietHours: Boolean = false
)

data class PlannedNotification(
    val notificationId: Int,
    val dedupKey: String,
    val entryKey: String,
    val teacherId: Long?,
    val teacherName: String,
    val category: NotificationCategory,
    val title: String,
    val body: String,
    val reminderNumber: Int,
    val epochDay: Long,
    val deepLinkRoute: String,
    val isGrouped: Boolean = false,
    val groupedCount: Int = 1,
    val soundEnabled: Boolean = true,
    val soundUri: String? = null,
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: VibrationPattern = VibrationPattern.DEFAULT,
    val badgeEnabled: Boolean = true
)

data class EvaluationResult(
    val notificationsToPost: List<PlannedNotification>,
    val statesToUpsert: List<ReminderDispatchState>,
    val notificationIdsToCancel: List<Int>,
    val missingEntries: List<MissingEntryItem>,
    val nextSuggestedDelayMinutes: Long
)
