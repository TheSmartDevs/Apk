package com.example.domain.notifications

import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.ui.i18n.localizedDigits
import java.util.Locale

object NotificationTemplateEngine {

    val supportedPlaceholders: List<Pair<String, String>> = listOf(
        "{tutor_name}" to "Tutor name",
        "{student_name}" to "Student name",
        "{date}" to "Formatted date",
        "{day}" to "Day of week",
        "{time}" to "Reminder/class time",
        "{subject}" to "Subject",
        "{class_name}" to "Student class/grade",
        "{missing_count}" to "Missing entries count",
        "{reminder_number}" to "Reminder #",
        "{app_name}" to "App name"
    )

    data class TemplateContext(
        val tutorName: String = "",
        val studentName: String = "",
        val date: LedgerDate = LedgerDate.today(),
        val timeText: String = "",
        val subject: String = "",
        val className: String = "",
        val missingCount: Int = 1,
        val reminderNumber: Int = 1,
        val amountFormatted: String = "",
        val remainingDaysFormatted: String = "",
        val appName: String = "Tutor Pay"
    )

    fun defaultEnglishTemplates(category: NotificationCategory): MessageTemplateSet = when (category) {
        NotificationCategory.MISSING_ENTRY -> MessageTemplateSet(
            firstTitle = "Class entry missing: {tutor_name}",
            firstBody = "Hi {student_name}, {subject} class on {date} ({day}) is not logged yet. Tap to update.",
            secondTitle = "Follow-up (#{reminder_number}): {tutor_name}",
            secondBody = "Still missing {subject} entry for {date}. Logging keeps your salary cycle accurate.",
            finalTitle = "Final reminder: Log {tutor_name}'s class",
            finalBody = "Please record {tutor_name}'s {subject} class for {date} before today ends.",
            groupedTitle = "{missing_count} teaching entries missing today",
            groupedBody = "You have {missing_count} scheduled classes waiting to be logged for {date}. Tap to review."
        )
        NotificationCategory.PAYMENT -> MessageTemplateSet(
            firstTitle = "Payment due: {tutor_name}",
            firstBody = "{student_name}, completed salary cycle payment is due for {tutor_name}. Tap to review.",
            secondTitle = "Payment reminder (#{reminder_number}): {tutor_name}",
            secondBody = "Pending salary balance awaits review for {tutor_name} on {date}.",
            finalTitle = "Final payment notice: {tutor_name}",
            finalBody = "Please settle or check {tutor_name}'s due balance when convenient.",
            groupedTitle = "{missing_count} tutor payments due",
            groupedBody = "{missing_count} tutors have completed cycles with payable balances. Tap to review."
        )
        NotificationCategory.SALARY_CYCLE -> MessageTemplateSet(
            firstTitle = "Cycle almost done: {tutor_name}",
            firstBody = "{tutor_name} is close to completing the current salary cycle ({date}).",
            secondTitle = "Cycle check-in: {tutor_name}",
            secondBody = "Only a couple of classes remain before {tutor_name}'s next payment cycle unlocks.",
            finalTitle = "Cycle nearing completion: {tutor_name}",
            finalBody = "Get ready — {tutor_name}'s cycle will unlock soon.",
            groupedTitle = "{missing_count} salary cycles approaching completion",
            groupedBody = "{missing_count} tutors are close to finishing a salary cycle. Tap to check progress."
        )
        NotificationCategory.GENERAL -> MessageTemplateSet(
            firstTitle = "Daily check-in · {app_name}",
            firstBody = "Hi {student_name}, take a moment to review today's ({date}) tutor log.",
            secondTitle = "Evening check-in · {app_name}",
            secondBody = "Keep your {class_name} tutoring ledger up to date for {date}.",
            finalTitle = "Wrap up today · {app_name}",
            finalBody = "Final check-in for {day}, {date}.",
            groupedTitle = "{missing_count} reminders · {app_name}",
            groupedBody = "Open {app_name} to review your scheduled items for {date}."
        )
        NotificationCategory.SYSTEM -> MessageTemplateSet(
            firstTitle = "{app_name} update",
            firstBody = "Your notification schedule is active for {date}.",
            secondTitle = "{app_name} status",
            secondBody = "Reminder status updated on {date}.",
            finalTitle = "{app_name} alert",
            finalBody = "Important update on {date}.",
            groupedTitle = "{missing_count} system notices",
            groupedBody = "Tap to view details in {app_name}."
        )
    }

    fun defaultBanglaTemplates(category: NotificationCategory): MessageTemplateSet = when (category) {
        NotificationCategory.MISSING_ENTRY -> MessageTemplateSet(
            firstTitle = "ক্লাস এন্ট্রি বাকি: {tutor_name}",
            firstBody = "{student_name}, {date} ({day}) তারিখে {subject} ক্লাসের এন্ট্রি এখনো দেওয়া হয়নি। আপডেট করতে ট্যাপ করুন।",
            secondTitle = "রিমাইন্ডার (#{reminder_number}): {tutor_name}",
            secondBody = "{date} তারিখের {subject} ক্লাস এখনো নথিভুক্ত হয়নি। সঠিক বেতন হিসাবের জন্য এখনই যোগ করুন।",
            finalTitle = "শেষ রিমাইন্ডার: {tutor_name}-এর ক্লাস",
            finalBody = "আজ শেষ হওয়ার আগে {tutor_name}-এর {date} তারিখের {subject} ক্লাসটি এন্ট্রি করে রাখুন।",
            groupedTitle = "আজ {missing_count}টি ক্লাস এন্ট্রি বাকি আছে",
            groupedBody = "{date} তারিখে নির্ধারিত {missing_count}টি ক্লাসের তথ্য এখনো যোগ করা হয়নি। তালিকা দেখতে ট্যাপ করুন।"
        )
        NotificationCategory.PAYMENT -> MessageTemplateSet(
            firstTitle = "বকেয়া বেতন: {tutor_name}",
            firstBody = "{student_name}, {tutor_name}-এর সম্পন্ন বেতন চক্রের পেমেন্ট বাকি আছে। বিস্তারিত দেখতে ট্যাপ করুন।",
            secondTitle = "পেমেন্ট স্মারক (#{reminder_number}): {tutor_name}",
            secondBody = "{tutor_name}-এর বকেয়া বেতন পরিশোধ বা যাচাইয়ের অপেক্ষায় রয়েছে ({date})।",
            finalTitle = "চূড়ান্ত পেমেন্ট স্মারক: {tutor_name}",
            finalBody = "সুবিধামতো {tutor_name}-এর বকেয়া হিসাবটি সম্পন্ন করে নিন।",
            groupedTitle = "{missing_count} জন শিক্ষকের বেতন বকেয়া",
            groupedBody = "{missing_count} জন শিক্ষকের বেতন চক্র সম্পন্ন হয়েছে এবং পরিশোধ বাকি আছে। দেখতে ট্যাপ করুন।"
        )
        NotificationCategory.SALARY_CYCLE -> MessageTemplateSet(
            firstTitle = "চক্র শেষের পথে: {tutor_name}",
            firstBody = "{tutor_name}-এর চলমান বেতন চক্র প্রায় শেষ হয়ে এসেছে ({date})।",
            secondTitle = "বেতন চক্রের খবর: {tutor_name}",
            secondBody = "আর মাত্র কয়েকটি ক্লাস হলেই {tutor_name}-এর নতুন বেতন চক্র পূর্ণ হবে।",
            finalTitle = "চক্র প্রায় সম্পন্ন: {tutor_name}",
            finalBody = "প্রস্তুত থাকুন — {tutor_name}-এর বেতন চক্র শিগগিরই পূর্ণ হবে।",
            groupedTitle = "{missing_count}টি বেতন চক্র প্রায় সম্পন্ন",
            groupedBody = "{missing_count} জন শিক্ষকের বেতন চক্র শেষ হওয়ার পথে। অগ্রগতি দেখতে ট্যাপ করুন।"
        )
        NotificationCategory.GENERAL -> MessageTemplateSet(
            firstTitle = "দৈনিক খাতা যাচাই · {app_name}",
            firstBody = "হ্যালো {student_name}, আজকের ({date}) শিক্ষক হিসাবটি একবার দেখে নিন।",
            secondTitle = "সন্ধ্যার রিমাইন্ডার · {app_name}",
            secondBody = "{class_name}-এর টিউশন হিসাবটি {date} তারিখে হালনাগাদ রাখুন।",
            finalTitle = "আজকের শেষ আপডেট · {app_name}",
            finalBody = "{day}, {date} তারিখের হিসাব সম্পন্ন করুন।",
            groupedTitle = "{missing_count}টি রিমাইন্ডার · {app_name}",
            groupedBody = "{date} তারিখের কাজগুলো দেখতে {app_name} খুলুন।"
        )
        NotificationCategory.SYSTEM -> MessageTemplateSet(
            firstTitle = "{app_name} আপডেট",
            firstBody = "{date} তারিখে আপনার রিমাইন্ডার সময়সূচি সক্রিয় আছে।",
            secondTitle = "{app_name} স্ট্যাটাস",
            secondBody = "{date} তারিখে রিমাইন্ডার তথ্য হালনাগাদ হয়েছে।",
            finalTitle = "{app_name} সতর্কতা",
            finalBody = "{date} তারিখের গুরুত্বপূর্ণ বিজ্ঞপ্তি।",
            groupedTitle = "{missing_count}টি সিস্টেম বিজ্ঞপ্তি",
            groupedBody = "বিস্তারিত দেখতে {app_name} খুলুন।"
        )
    }

    fun resolveTemplateSet(
        config: CategoryNotificationConfig,
        overrideTemplates: MessageTemplateSet?,
        effectiveLangMode: NotificationLanguageMode,
        appLanguage: AppLanguage
    ): MessageTemplateSet {
        if (overrideTemplates != null) return overrideTemplates
        return when (effectiveLangMode) {
            NotificationLanguageMode.CUSTOM -> config.customTemplates ?: defaultSetFor(config, appLanguage)
            NotificationLanguageMode.BANGLA -> config.banglaTemplates
            NotificationLanguageMode.ENGLISH -> config.englishTemplates
            NotificationLanguageMode.FOLLOW_APP -> defaultSetFor(config, appLanguage)
        }
    }

    private fun defaultSetFor(config: CategoryNotificationConfig, lang: AppLanguage): MessageTemplateSet =
        if (lang == AppLanguage.BANGLA) config.banglaTemplates else config.englishTemplates

    fun renderSingle(
        templates: MessageTemplateSet,
        reminderNumber: Int,
        maxReminders: Int,
        ctx: TemplateContext,
        language: AppLanguage
    ): Pair<String, String> {
        val (rawTitle, rawBody) = when {
            reminderNumber >= maxReminders && maxReminders >= 3 -> templates.finalTitle to templates.finalBody
            reminderNumber >= 2 -> templates.secondTitle to templates.secondBody
            else -> templates.firstTitle to templates.firstBody
        }
        return render(rawTitle, ctx, language) to render(rawBody, ctx, language)
    }

    fun renderGrouped(
        templates: MessageTemplateSet,
        ctx: TemplateContext,
        language: AppLanguage
    ): Pair<String, String> {
        return render(templates.groupedTitle, ctx, language) to render(templates.groupedBody, ctx, language)
    }

    /**
     * Renders all supported placeholders with safe localized fallbacks.
     * Guarantees no raw `{placeholder}` token remains in the output string.
     */
    fun render(template: String, ctx: TemplateContext, language: AppLanguage): String {
        val isBn = language == AppLanguage.BANGLA
        val tutorFallback = ctx.tutorName.trim().ifBlank { if (isBn) "শিক্ষক" else "Tutor" }
        val studentFallback = ctx.studentName.trim().ifBlank { if (isBn) "শিক্ষার্থী" else "there" }
        val subjectFallback = ctx.subject.trim().ifBlank { if (isBn) "টিউশন" else "tuition" }
        val classFallback = ctx.className.trim().ifBlank { if (isBn) "আপনার শ্রেণি" else "your class" }
        val dateText = formatDateLocalized(ctx.date, language)
        val dayText = dayOfWeekLocalized(ctx.date.isoDayOfWeek, language)
        val timeText = ctx.timeText.trim().ifBlank { if (isBn) "নির্ধারিত সময়" else "scheduled time" }
        val missingText = ctx.missingCount.coerceAtLeast(0).toString().localizedDigits(language)
        val remNumText = ctx.reminderNumber.coerceAtLeast(1).toString().localizedDigits(language)
        val appName = ctx.appName.trim().ifBlank { "Tutor Pay" }

        var result = template
            .replace("{tutor_name}", tutorFallback)
            .replace("{student_name}", studentFallback)
            .replace("{date}", dateText)
            .replace("{day}", dayText)
            .replace("{time}", timeText)
            .replace("{subject}", subjectFallback)
            .replace("{class_name}", classFallback)
            .replace("{missing_count}", missingText)
            .replace("{reminder_number}", remNumText)
            .replace("{app_name}", appName)

        // Safety net: strip any unknown leftover `{...}` tokens so raw placeholders never leak
        result = result.replace(Regex("\\{[a-zA-Z0-9_]+\\}"), "").replace(Regex("\\s{2,}"), " ").trim()
        return result
    }

    fun formatMinutes(
        minutesOfDay: Int,
        clockFormat: ClockFormatMode,
        deviceIs24Hour: Boolean,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String {
        val m = minutesOfDay.coerceIn(0, 1439)
        val h24 = m / 60
        val min = m % 60
        val use24 = when (clockFormat) {
            ClockFormatMode.HOUR_24 -> true
            ClockFormatMode.HOUR_12 -> false
            ClockFormatMode.FOLLOW_DEVICE -> deviceIs24Hour
        }
        val raw = if (use24) {
            String.format(Locale.US, "%02d:%02d", h24, min)
        } else {
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            val period = if (language == AppLanguage.BANGLA) {
                when {
                    h24 < 6 -> "রাত"
                    h24 < 12 -> "সকাল"
                    h24 < 16 -> "দুপুর"
                    h24 < 18 -> "বিকাল"
                    h24 < 20 -> "সন্ধ্যা"
                    else -> "রাত"
                }
            } else {
                if (h24 < 12) "AM" else "PM"
            }
            if (language == AppLanguage.BANGLA) {
                "$period ${String.format(Locale.US, "%d:%02d", h12, min)}"
            } else {
                String.format(Locale.US, "%d:%02d %s", h12, min, period)
            }
        }
        return raw.localizedDigits(language)
    }

    fun formatDateLocalized(date: LedgerDate, language: AppLanguage): String {
        return if (language == AppLanguage.BANGLA) {
            val monthBn = when (date.month) {
                1 -> "জানুয়ারি"
                2 -> "ফেব্রুয়ারি"
                3 -> "মার্চ"
                4 -> "এপ্রিল"
                5 -> "মে"
                6 -> "জুন"
                7 -> "জুলাই"
                8 -> "আগস্ট"
                9 -> "সেপ্টেম্বর"
                10 -> "অক্টোবর"
                11 -> "নভেম্বর"
                12 -> "ডিসেম্বর"
                else -> ""
            }
            "${date.day.toString().localizedDigits(language)} $monthBn"
        } else {
            date.shortLabel()
        }
    }

    fun dayOfWeekLocalized(isoDay: Int, language: AppLanguage): String = if (language == AppLanguage.BANGLA) {
        when (isoDay) {
            1 -> "সোমবার"
            2 -> "মঙ্গলবার"
            3 -> "বুধবার"
            4 -> "বৃহস্পতিবার"
            5 -> "শুক্রবার"
            6 -> "শনিবার"
            7 -> "রবিবার"
            else -> ""
        }
    } else {
        when (isoDay) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> ""
        }
    }

    fun dayShortLocalized(isoDay: Int, language: AppLanguage): String = if (language == AppLanguage.BANGLA) {
        when (isoDay) {
            1 -> "সোম"
            2 -> "মঙ্গল"
            3 -> "বুধ"
            4 -> "বৃহঃ"
            5 -> "শুক্র"
            6 -> "শনি"
            7 -> "রবি"
            else -> ""
        }
    } else {
        LedgerDate.dayOfWeekShort(isoDay)
    }

    /**
     * Parses a tutor's free-form preferred time (e.g., "4:30 PM", "16:30", "7 pm") into minutes of day.
     */
    fun parseTimeToMinutes(raw: String): Int? {
        val text = raw.trim().uppercase(Locale.US)
        if (text.isBlank()) return null
        val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)?").find(text) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3]
        if (minute !in 0..59) return null
        when (amPm) {
            "PM" -> if (hour in 1..11) hour += 12
            "AM" -> if (hour == 12) hour = 0
        }
        if (hour !in 0..23) return null
        return hour * 60 + minute
    }
}
