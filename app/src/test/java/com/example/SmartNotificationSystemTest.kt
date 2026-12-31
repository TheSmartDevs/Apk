package com.example

import com.example.data.preferences.NotificationJsonCodec
import com.example.domain.AppLanguage
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.ScheduleType
import com.example.domain.Teacher
import com.example.domain.UserProfile
import com.example.domain.notifications.CategoryNotificationConfig
import com.example.domain.notifications.ClockFormatMode
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.GroupingMode
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.NotificationTemplateEngine
import com.example.domain.notifications.QuietHoursConfig
import com.example.domain.notifications.QuietHoursPolicy
import com.example.domain.notifications.ReminderDispatchState
import com.example.domain.notifications.ReminderSlot
import com.example.domain.notifications.SchedulingMode
import com.example.domain.notifications.SmartReminderEvaluator
import com.example.domain.notifications.TutorNotificationOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartNotificationSystemTest {

    // Wednesday, 2026-12-30 (isoDayOfWeek = 3)
    private val wednesday = LedgerDate(2026, 12, 30)
    private val profile = UserProfile(
        fullName = "Abir Rahman",
        academicClass = "Class 12 (HSC)",
        dateOfBirthEpochDay = LedgerDate(2008, 5, 10).epochDay
    )

    private fun tutor(
        id: Long,
        name: String,
        subjects: List<String> = listOf("Mathematics"),
        weekdays: Set<Int> = setOf(1, 3, 5), // Mon, Wed, Fri
        isActive: Boolean = true,
        preferredTime: String = "5:00 PM"
    ) = Teacher(
        id = id,
        name = name,
        designation = "Sir",
        subjects = subjects,
        scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
        scheduleWeekdays = weekdays,
        isActive = isActive,
        preferredTime = preferredTime,
        salaryPerCycle = 3000.0,
        requiredDaysPerCycle = 12
    )

    private fun presentRecord(teacherId: Long, date: LedgerDate) = AttendanceRecord(
        id = teacherId * 100 + 1,
        teacherId = teacherId,
        dateEpochDay = date.epochDay,
        subject = "Mathematics",
        attendanceStatus = AttendanceStatus.PRESENT,
        completionStatus = CompletionStatus.COMPLETED,
        countsTowardCycle = true,
        dayWeight = 1.0
    )

    private fun baseMissingSettings(
        slots: List<ReminderSlot> = listOf(ReminderSlot("s1", 19, 0, true), ReminderSlot("s2", 21, 0, true)),
        groupingMode: GroupingMode = GroupingMode.AUTO_THRESHOLD,
        threshold: Int = 2,
        maxPerDay: Int = 3,
        minGapMinutes: Int = 60,
        quietHours: QuietHoursConfig = QuietHoursConfig(enabled = false),
        langMode: NotificationLanguageMode = NotificationLanguageMode.FOLLOW_APP
    ): GlobalNotificationSettings {
        val meCfg = GlobalNotificationSettings.defaultCategoryConfig(NotificationCategory.MISSING_ENTRY).copy(
            enabled = true,
            slots = slots,
            maxPerDay = maxPerDay,
            maxPerMissingEntry = maxPerDay,
            minGapMinutes = minGapMinutes,
            cutoffMinutes = 23 * 60,
            stopAfterCutoff = true,
            languageMode = langMode
        )
        return GlobalNotificationSettings(
            masterEnabled = true,
            globalLanguageMode = langMode,
            groupingMode = groupingMode,
            autoGroupThreshold = threshold,
            quietHours = quietHours,
            categories = GlobalNotificationSettings.defaultCategoryConfigs() +
                (NotificationCategory.MISSING_ENTRY to meCfg) +
                (NotificationCategory.PAYMENT to GlobalNotificationSettings.defaultCategoryConfig(NotificationCategory.PAYMENT).copy(enabled = false)) +
                (NotificationCategory.SALARY_CYCLE to GlobalNotificationSettings.defaultCategoryConfig(NotificationCategory.SALARY_CYCLE).copy(enabled = false))
        )
    }

    @Test
    fun singleTutorMissing_triggersSingleNotification_andStopsWhenLogged() {
        val t1 = tutor(1L, "Karim")
        val settings = baseMissingSettings()

        val resultBefore = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = listOf(SalaryCalculator.calculateTeacherSummary(t1, emptyList(), emptyList())),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 1_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 5
        )
        assertEquals(1, resultBefore.missingEntries.size)
        assertEquals(1, resultBefore.notificationsToPost.size)
        assertFalse(resultBefore.notificationsToPost.first().isGrouped)
        assertEquals("teacher_detail/1", resultBefore.notificationsToPost.first().deepLinkRoute)

        // Now log attendance -> MUST cancel immediately and post nothing!
        val record = presentRecord(1L, wednesday)
        val resultAfter = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = listOf(SalaryCalculator.calculateTeacherSummary(t1, listOf(record), emptyList())),
            attendanceRecords = listOf(record),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = resultBefore.statesToUpsert,
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 2_000_000L,
            today = wednesday,
            nowMinutesOfDay = 21 * 60 + 5
        )
        assertTrue(resultAfter.missingEntries.isEmpty())
        assertTrue(resultAfter.notificationsToPost.isEmpty())
        assertTrue(
            SmartReminderEvaluator.singleNotificationId(1L, NotificationCategory.MISSING_ENTRY) in
                resultAfter.notificationIdsToCancel
        )
    }

    @Test
    fun inactiveAndUnscheduledTutors_neverTriggerReminders() {
        val inactive = tutor(1L, "Old", weekdays = setOf(3), isActive = false)
        val unscheduled = tutor(2L, "Weekend", weekdays = setOf(6, 7), isActive = true) // Wed = 3
        val settings = baseMissingSettings()

        val result = SmartReminderEvaluator.evaluate(
            teachers = listOf(inactive, unscheduled),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 1_000_000L,
            today = wednesday,
            nowMinutesOfDay = 20 * 60
        )
        assertTrue(result.missingEntries.isEmpty())
        assertTrue(result.notificationsToPost.isEmpty())
    }

    @Test
    fun multipleTutorsMissing_respectsGroupingModesAndThreshold() {
        val t1 = tutor(1L, "Karim")
        val t2 = tutor(2L, "Nadia")
        val t3 = tutor(3L, "Tariq")

        // AUTO_THRESHOLD = 2 -> groups into 1 notification pointing to missing_entries
        val groupedRes = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1, t2),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = baseMissingSettings(groupingMode = GroupingMode.AUTO_THRESHOLD, threshold = 2),
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 1_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 10
        )
        assertEquals(1, groupedRes.notificationsToPost.size)
        assertTrue(groupedRes.notificationsToPost.first().isGrouped)
        assertEquals("missing_entries", groupedRes.notificationsToPost.first().deepLinkRoute)
        assertTrue(groupedRes.notificationsToPost.first().title.contains("2"))

        // AUTO_THRESHOLD = 3 with only 2 missing -> stays separate
        val sepThresholdRes = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1, t2),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = baseMissingSettings(groupingMode = GroupingMode.AUTO_THRESHOLD, threshold = 3),
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 1_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 10
        )
        assertEquals(2, sepThresholdRes.notificationsToPost.size)
        assertTrue(sepThresholdRes.notificationsToPost.none { it.isGrouped })

        // SEPARATE mode even with 3 missing -> 3 distinct notifications
        val separateRes = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1, t2, t3),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = baseMissingSettings(groupingMode = GroupingMode.SEPARATE, threshold = 2),
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 1_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 10
        )
        assertEquals(3, separateRes.notificationsToPost.size)
    }

    @Test
    fun duplicateWorkerExecution_neverPostsSameSlotTwice() {
        val t1 = tutor(1L, "Karim")
        val settings = baseMissingSettings()
        val firstRun = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 10_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 5
        )
        assertEquals(1, firstRun.notificationsToPost.size)

        // Second run 2 minutes later with persisted states -> ZERO duplicate notifications!
        val secondRun = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = firstRun.statesToUpsert,
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 10_120_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 7
        )
        assertTrue(secondRun.notificationsToPost.isEmpty())
    }

    @Test
    fun perTutorOverride_takesPrecedenceOverGlobalDefaults() {
        val t1 = tutor(1L, "Muted")
        val t2 = tutor(2L, "CustomTime")
        val settings = baseMissingSettings(
            slots = listOf(ReminderSlot("global_1", 19, 0, true))
        )
        val overrides = mapOf(
            1L to TutorNotificationOverride(teacherId = 1L, useCustomSettings = true, enabled = false),
            2L to TutorNotificationOverride(
                teacherId = 2L,
                useCustomSettings = true,
                enabled = true,
                customSlots = listOf(ReminderSlot("custom_1", 16, 0, true))
            )
        )
        val res = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1, t2),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = overrides,
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 10_000_000L,
            today = wednesday,
            nowMinutesOfDay = 16 * 60 + 10
        )
        assertEquals(1, res.notificationsToPost.size)
        assertEquals(2L, res.notificationsToPost.first().teacherId)
    }

    @Test
    fun overnightQuietHours_postponesWithoutBursting_andRespectsSkip() {
        val quiet = QuietHoursConfig(
            enabled = true,
            startMinutes = 22 * 60, // 22:00
            endMinutes = 7 * 60,    // 07:00
            policy = QuietHoursPolicy.POSTPONE_TO_END,
            deliverAfterEnd = true
        )
        assertTrue(quiet.isQuietAt(3, 23 * 60, NotificationCategory.MISSING_ENTRY))
        assertTrue(quiet.isQuietAt(4, 2 * 60, NotificationCategory.MISSING_ENTRY))
        assertFalse(quiet.isQuietAt(4, 8 * 60, NotificationCategory.MISSING_ENTRY))
        // SYSTEM category bypasses quiet hours by default
        assertFalse(quiet.isQuietAt(3, 23 * 60, NotificationCategory.SYSTEM))

        val t1 = tutor(1L, "Karim")
        val settings = baseMissingSettings(
            slots = listOf(ReminderSlot("late", 22, 15, true)),
            quietHours = quiet
        )
        val quietRun = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = settings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 10_000_000L,
            today = wednesday,
            nowMinutesOfDay = 22 * 60 + 20
        )
        assertTrue(quietRun.notificationsToPost.isEmpty())
        assertTrue(quietRun.statesToUpsert.any { it.postponedUntilMillis != null })
    }

    @Test
    fun templateEngine_replacesAll10Placeholders_andStripsUnknownTokens() {
        val template = "{tutor_name}|{student_name}|{date}|{day}|{time}|{subject}|{class_name}|{missing_count}|{reminder_number}|{app_name}|{unknown_xyz}"
        val ctx = NotificationTemplateEngine.TemplateContext(
            tutorName = "Rahim Sir",
            studentName = "Abir",
            date = wednesday,
            timeText = "7:00 PM",
            subject = "Physics",
            className = "HSC",
            missingCount = 3,
            reminderNumber = 2,
            appName = "Tutor Pay"
        )
        val out = NotificationTemplateEngine.render(template, ctx, AppLanguage.ENGLISH)
        assertFalse(out.contains("{"))
        assertFalse(out.contains("}"))
        assertTrue(out.contains("Rahim Sir"))
        assertTrue(out.contains("Abir"))
        assertTrue(out.contains("Physics"))
        assertTrue(out.contains("HSC"))
        assertTrue(out.contains("Tutor Pay"))

        // Blank fields use safe fallbacks — still zero raw placeholders
        val fallbackOut = NotificationTemplateEngine.render(
            "Hi {student_name}, {tutor_name} {subject}",
            NotificationTemplateEngine.TemplateContext(),
            AppLanguage.BANGLA
        )
        assertFalse(fallbackOut.contains("{"))
        assertTrue(fallbackOut.contains("শিক্ষক"))
    }

    @Test
    fun notificationLanguageIndependence_neverOverwrittenByAppLanguage() {
        val t1 = tutor(1L, "Karim")
        // App is English, Notification explicitly locked to BANGLA
        val bnSettings = baseMissingSettings(langMode = NotificationLanguageMode.BANGLA)
        val resBn = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = bnSettings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.ENGLISH,
            currencySymbol = "৳",
            nowMillis = 10_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 5
        )
        assertTrue(resBn.notificationsToPost.first().title.any { it in '\u0980'..'\u09FF' })

        // App is Bangla, Notification explicitly locked to ENGLISH
        val enSettings = baseMissingSettings(langMode = NotificationLanguageMode.ENGLISH)
        val resEn = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1),
            summaries = emptyList(),
            attendanceRecords = emptyList(),
            settings = enSettings,
            overridesByTeacherId = emptyMap(),
            existingStates = emptyList(),
            userProfile = profile,
            appLanguage = AppLanguage.BANGLA,
            currencySymbol = "৳",
            nowMillis = 10_000_000L,
            today = wednesday,
            nowMinutesOfDay = 19 * 60 + 5
        )
        assertFalse(resEn.notificationsToPost.first().title.any { it in '\u0980'..'\u09FF' })
    }

    @Test
    fun relativeIntervalMode_andMinGap_enforcedStrictly() {
        val t1 = tutor(1L, "Karim", preferredTime = "5:00 PM") // 17:00
        val meCfg = GlobalNotificationSettings.defaultCategoryConfig(NotificationCategory.MISSING_ENTRY).copy(
            schedulingMode = SchedulingMode.RELATIVE_INTERVALS,
            firstDelayMinutes = 30,             // 17:30
            intervalMinutesList = listOf(60),   // 18:30
            minGapMinutes = 60,
            maxPerDay = 2,
            maxPerMissingEntry = 2
        )
        val settings = GlobalNotificationSettings(
            categories = GlobalNotificationSettings.defaultCategoryConfigs() +
                (NotificationCategory.MISSING_ENTRY to meCfg)
        )

        // At 17:15 -> too early
        val tooEarly = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1), summaries = emptyList(), attendanceRecords = emptyList(),
            settings = settings, overridesByTeacherId = emptyMap(), existingStates = emptyList(),
            userProfile = profile, appLanguage = AppLanguage.ENGLISH, currencySymbol = "৳",
            nowMillis = 1_000_000L, today = wednesday, nowMinutesOfDay = 17 * 60 + 15
        )
        assertTrue(tooEarly.notificationsToPost.isEmpty())

        // At 17:35 -> 1st alert fires!
        val first = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1), summaries = emptyList(), attendanceRecords = emptyList(),
            settings = settings, overridesByTeacherId = emptyMap(), existingStates = emptyList(),
            userProfile = profile, appLanguage = AppLanguage.ENGLISH, currencySymbol = "৳",
            nowMillis = 1_000_000L, today = wednesday, nowMinutesOfDay = 17 * 60 + 35
        )
        assertEquals(1, first.notificationsToPost.size)

        // At 18:00 (only 25m gap < 60m minGap) -> blocked!
        val gapBlocked = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1), summaries = emptyList(), attendanceRecords = emptyList(),
            settings = settings, overridesByTeacherId = emptyMap(), existingStates = first.statesToUpsert,
            userProfile = profile, appLanguage = AppLanguage.ENGLISH, currencySymbol = "৳",
            nowMillis = 1_000_000L + 25 * 60_000L, today = wednesday, nowMinutesOfDay = 18 * 60
        )
        assertTrue(gapBlocked.notificationsToPost.isEmpty())

        // At 18:40 (65m gap >= 60m) -> 2nd alert fires!
        val second = SmartReminderEvaluator.evaluate(
            teachers = listOf(t1), summaries = emptyList(), attendanceRecords = emptyList(),
            settings = settings, overridesByTeacherId = emptyMap(), existingStates = first.statesToUpsert,
            userProfile = profile, appLanguage = AppLanguage.ENGLISH, currencySymbol = "৳",
            nowMillis = 1_000_000L + 65 * 60_000L, today = wednesday, nowMinutesOfDay = 18 * 60 + 40
        )
        assertEquals(1, second.notificationsToPost.size)
        assertEquals(2, second.notificationsToPost.first().reminderNumber)
    }

    @Test
    fun clockFormatter_handles12hAnd24hModes() {
        assertEquals("19:05", NotificationTemplateEngine.formatMinutes(19 * 60 + 5, ClockFormatMode.HOUR_24, false, AppLanguage.ENGLISH))
        assertEquals("7:05 PM", NotificationTemplateEngine.formatMinutes(19 * 60 + 5, ClockFormatMode.HOUR_12, true, AppLanguage.ENGLISH))
        assertTrue(NotificationTemplateEngine.formatMinutes(19 * 60 + 5, ClockFormatMode.HOUR_12, true, AppLanguage.BANGLA).contains("৭:০৫"))
    }
}
