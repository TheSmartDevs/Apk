package com.example.domain.notifications

import com.example.domain.AppLanguage
import com.example.domain.AttendanceRecord
import com.example.domain.LedgerDate
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.UserProfile
import com.example.ui.i18n.formatLocalizedDays
import com.example.ui.i18n.formatLocalizedMoney
import kotlin.math.abs

/**
 * Deterministic, pure-Kotlin smart reminder evaluation engine.
 * Safe to call from WorkManager, BroadcastReceiver, ViewModel, and JVM unit tests.
 */
object SmartReminderEvaluator {

    const val GROUPED_MISSING_NOTIF_ID = 710_001
    const val GROUPED_PAYMENT_NOTIF_ID = 710_002
    const val GROUPED_CYCLE_NOTIF_ID = 710_003
    const val GENERAL_NOTIF_ID = 710_004

    fun singleNotificationId(teacherId: Long, category: NotificationCategory): Int {
        val base = when (category) {
            NotificationCategory.MISSING_ENTRY -> 100_000
            NotificationCategory.PAYMENT -> 200_000
            NotificationCategory.SALARY_CYCLE -> 300_000
            NotificationCategory.GENERAL -> 400_000
            NotificationCategory.SYSTEM -> 500_000
        }
        return base + abs(teacherId.toInt() % 90_000)
    }

    /**
     * Finds all currently missing scheduled teaching entries for [today] (without posting anything).
     * Never includes inactive tutors, unscheduled days, or tutors with an existing attendance record.
     */
    fun detectMissingEntries(
        teachers: List<Teacher>,
        attendanceRecords: List<AttendanceRecord>,
        today: LedgerDate,
        settings: GlobalNotificationSettings,
        overridesByTeacherId: Map<Long, TutorNotificationOverride>,
        dispatchStates: List<ReminderDispatchState>
    ): List<MissingEntryItem> {
        val categoryConfig = settings.categoryConfig(NotificationCategory.MISSING_ENTRY)
        val todayRecordsByTeacher = attendanceRecords
            .filter { it.dateEpochDay == today.epochDay }
            .associateBy { it.teacherId }

        val lastTeachingByTeacher = attendanceRecords
            .groupBy { it.teacherId }
            .mapValues { (_, list) ->
                list.maxOfOrNull { it.dateEpochDay }?.let { LedgerDate.fromEpochDay(it) }
            }

        val sentCountByTeacherDay = dispatchStates
            .filter { it.category == NotificationCategory.MISSING_ENTRY && it.epochDay == today.epochDay }
            .groupBy { it.teacherId }
            .mapValues { (_, list) -> list.maxOfOrNull { it.reminderCount } ?: 0 }

        val items = mutableListOf<MissingEntryItem>()
        for (teacher in teachers) {
            if (!teacher.isActive) continue
            // If an attendance record exists for today (present, makeup, absent, cancelled), DO NOT treat as missing!
            if (todayRecordsByTeacher.containsKey(teacher.id)) continue
            // Only tutors actually scheduled on this date!
            if (!teacher.isScheduledOn(today, lastTeachingByTeacher[teacher.id])) continue

            val override = overridesByTeacherId[teacher.id]?.takeIf { it.useCustomSettings }
            val maxEntry = override?.maxPerMissingEntry ?: categoryConfig.maxPerMissingEntry
            val deadline = NotificationTemplateEngine.parseTimeToMinutes(teacher.preferredTime)
                ?: settings.defaultFallbackDeadlineMinutes
            val subject = teacher.subjects.firstOrNull().orEmpty()
            val sentCount = sentCountByTeacherDay[teacher.id] ?: 0
            val postponed = dispatchStates.any {
                it.teacherId == teacher.id &&
                    it.category == NotificationCategory.MISSING_ENTRY &&
                    it.epochDay == today.epochDay &&
                    it.postponedUntilMillis != null
            }
            items += MissingEntryItem(
                teacher = teacher,
                expectedDate = today,
                subject = subject,
                deadlineMinutesOfDay = deadline,
                remindersSent = sentCount,
                maxAllowedReminders = maxEntry,
                isPostponedByQuietHours = postponed
            )
        }
        return items.sortedWith(compareBy<MissingEntryItem> { it.deadlineMinutesOfDay }.thenBy { it.teacher.displayTitle })
    }

    fun evaluate(
        teachers: List<Teacher>,
        summaries: List<TeacherFinancialSummary>,
        attendanceRecords: List<AttendanceRecord>,
        settings: GlobalNotificationSettings,
        overridesByTeacherId: Map<Long, TutorNotificationOverride>,
        existingStates: List<ReminderDispatchState>,
        userProfile: UserProfile,
        appLanguage: AppLanguage,
        currencySymbol: String,
        nowMillis: Long,
        today: LedgerDate,
        nowMinutesOfDay: Int,
        deviceIs24Hour: Boolean = false
    ): EvaluationResult {
        val missingEntries = detectMissingEntries(
            teachers = teachers,
            attendanceRecords = attendanceRecords,
            today = today,
            settings = settings,
            overridesByTeacherId = overridesByTeacherId,
            dispatchStates = existingStates
        )

        val notificationsToCancel = mutableListOf<Int>()
        val statesToUpsert = mutableListOf<ReminderDispatchState>()
        val statesByKey = existingStates.associateBy { it.dedupKey }.toMutableMap()

        // Track active entries that are now resolved so we cancel stale notifications immediately!
        val missingTeacherIds = missingEntries.map { it.teacher.id }.toSet()
        for (teacher in teachers) {
            if (teacher.id !in missingTeacherIds) {
                notificationsToCancel += singleNotificationId(teacher.id, NotificationCategory.MISSING_ENTRY)
                // Mark unresolved missing-entry states for today as resolved
                existingStates
                    .filter {
                        it.teacherId == teacher.id &&
                            it.category == NotificationCategory.MISSING_ENTRY &&
                            it.epochDay == today.epochDay &&
                            !it.resolved
                    }
                    .forEach { stale ->
                        val updated = stale.copy(resolved = true, postponedUntilMillis = null)
                        statesToUpsert += updated
                        statesByKey[updated.dedupKey] = updated
                    }
            }
        }
        if (missingEntries.isEmpty()) {
            notificationsToCancel += GROUPED_MISSING_NOTIF_ID
        }

        val summariesById = summaries.associateBy { it.teacher.id }
        for (teacher in teachers) {
            val s = summariesById[teacher.id]
            if (s == null || !teacher.isActive || !s.hasPayableDue || s.remainingPayableBalance <= 0.0) {
                notificationsToCancel += singleNotificationId(teacher.id, NotificationCategory.PAYMENT)
            }
            if (s == null || !teacher.isActive || s.remainingDaysForNextCycle !in 0.5..2.0) {
                notificationsToCancel += singleNotificationId(teacher.id, NotificationCategory.SALARY_CYCLE)
            }
        }

        if (!settings.masterEnabled) {
            return EvaluationResult(
                notificationsToPost = emptyList(),
                statesToUpsert = statesToUpsert,
                notificationIdsToCancel = notificationsToCancel.distinct(),
                missingEntries = missingEntries,
                nextSuggestedDelayMinutes = 60L
            )
        }

        val isoDay = today.isoDayOfWeek
        val plannedNotifications = mutableListOf<PlannedNotification>()
        var nextDelayMinutes = 60L

        fun registerNextDelay(candidateMinutes: Int) {
            if (candidateMinutes > 0) {
                nextDelayMinutes = minOf(nextDelayMinutes, candidateMinutes.toLong().coerceAtLeast(15L))
            }
        }

        // ---- 1. MISSING TEACHING ENTRIES ----
        val meConfig = settings.categoryConfig(NotificationCategory.MISSING_ENTRY)
        if (meConfig.enabled && missingEntries.isNotEmpty()) {
            val eligibleMissing = mutableListOf<PendingMissingCandidate>()
            for (item in missingEntries) {
                val teacher = item.teacher
                val override = overridesByTeacherId[teacher.id]?.takeIf { it.useCustomSettings }
                if (override != null && !override.enabled) continue

                val effectiveDays = override?.allowedDays
                    ?: if (settings.selectedDaysOnly) settings.allowedDays else setOf(1, 2, 3, 4, 5, 6, 7)
                val dayOverride = settings.dayOverrides[isoDay]
                if (dayOverride != null && !dayOverride.enabled && override?.allowedDays == null) continue
                if (isoDay !in effectiveDays) continue

                // Effective quiet hours check
                val qEnabled = override?.quietHoursEnabled ?: (settings.quietHours.enabled && meConfig.quietHoursRespect)
                val qStart = override?.quietStartMinutes
                    ?: settings.dayOverrides[isoDay]?.quietStartMinutes
                    ?: settings.quietHours.startMinutes
                val qEnd = override?.quietEndMinutes
                    ?: settings.dayOverrides[isoDay]?.quietEndMinutes
                    ?: settings.quietHours.endMinutes
                val effectiveQuiet = settings.quietHours.copy(
                    enabled = qEnabled,
                    startMinutes = qStart,
                    endMinutes = qEnd
                )

                val entryKey = "me_${teacher.id}_${today.epochDay}"
                val priorStatesForEntry = statesByKey.values.filter {
                    it.entryKey == entryKey && it.category == NotificationCategory.MISSING_ENTRY
                }
                val priorSentToday = priorStatesForEntry.filter { it.lastSentMillis > 0L }
                val totalSentForEntry = priorSentToday.size
                val maxPerDay = (override?.maxPerDay ?: meConfig.maxPerDay).coerceAtLeast(1)
                val maxPerEntry = (override?.maxPerMissingEntry ?: meConfig.maxPerMissingEntry).coerceAtLeast(1)
                val effectiveMax = minOf(maxPerDay, maxPerEntry)
                if (totalSentForEntry >= effectiveMax) continue

                val minGapMin = (override?.minGapMinutes ?: meConfig.minGapMinutes).coerceAtLeast(1)
                val lastSentMillis = priorSentToday.maxOfOrNull { it.lastSentMillis } ?: 0L
                val gapElapsedMin = if (lastSentMillis == 0L) Long.MAX_VALUE else (nowMillis - lastSentMillis) / 60_000L
                if (gapElapsedMin < minGapMin) {
                    registerNextDelay((minGapMin - gapElapsedMin).toInt())
                    continue
                }

                // Cutoff check
                val cutoff = (override?.cutoffMinutes ?: meConfig.cutoffMinutes).coerceIn(0, 1439)
                if (meConfig.stopAfterCutoff && nowMinutesOfDay > cutoff) continue

                // Determine whether a scheduled trigger has arrived
                val mode = override?.schedulingMode ?: meConfig.schedulingMode
                val triggerInfo = evaluateScheduleTrigger(
                    mode = mode,
                    slots = override?.customSlots
                        ?: dayOverride?.customSlots
                        ?: meConfig.slots,
                    isoDay = isoDay,
                    intervalMinutesList = override?.intervalMinutesList ?: meConfig.intervalMinutesList,
                    firstDelayMinutes = override?.firstDelayMinutes ?: meConfig.firstDelayMinutes,
                    deadlineMinutesOfDay = item.deadlineMinutesOfDay,
                    nowMinutesOfDay = nowMinutesOfDay,
                    sentSlotKeys = priorSentToday.map { it.dedupKey }.toSet(),
                    entryKey = entryKey,
                    rescheduleMissed = meConfig.rescheduleMissed
                )

                val dueSlotKey = triggerInfo.dueKey
                if (dueSlotKey == null) {
                    triggerInfo.minutesUntilNext?.let { registerNextDelay(it) }
                    continue
                }

                // Quiet hours check (never burst-post! Postpone ONE pending marker or skip)
                if (effectiveQuiet.isQuietAt(isoDay, nowMinutesOfDay, NotificationCategory.MISSING_ENTRY)) {
                    val waitMin = effectiveQuiet.minutesUntilQuietEnds(isoDay, nowMinutesOfDay)
                    registerNextDelay(waitMin)
                    if (effectiveQuiet.policy == QuietHoursPolicy.POSTPONE_TO_END && effectiveQuiet.deliverAfterEnd) {
                        val postponedUntil = nowMillis + waitMin * 60_000L
                        val marker = ReminderDispatchState(
                            dedupKey = dueSlotKey,
                            teacherId = teacher.id,
                            epochDay = today.epochDay,
                            category = NotificationCategory.MISSING_ENTRY,
                            entryKey = entryKey,
                            reminderCount = totalSentForEntry,
                            lastSentMillis = 0L,
                            resolved = false,
                            postponedUntilMillis = postponedUntil
                        )
                        statesToUpsert += marker
                        statesByKey[marker.dedupKey] = marker
                    }
                    continue
                }

                val reminderNum = totalSentForEntry + 1
                val langMode = override?.languageMode
                    ?: if (meConfig.languageMode != NotificationLanguageMode.FOLLOW_APP) meConfig.languageMode else settings.globalLanguageMode
                val resolvedLang = langMode.resolveLanguage(appLanguage)
                val templates = NotificationTemplateEngine.resolveTemplateSet(
                    config = meConfig,
                    overrideTemplates = override?.customTemplates,
                    effectiveLangMode = langMode,
                    appLanguage = appLanguage
                )
                val timeStr = NotificationTemplateEngine.formatMinutes(
                    nowMinutesOfDay, settings.clockFormat, deviceIs24Hour, resolvedLang
                )
                val ctx = NotificationTemplateEngine.TemplateContext(
                    tutorName = teacher.displayTitle,
                    studentName = userProfile.firstName,
                    date = today,
                    timeText = timeStr,
                    subject = item.subject,
                    className = userProfile.academicClass,
                    missingCount = missingEntries.size,
                    reminderNumber = reminderNum
                )
                val (title, body) = NotificationTemplateEngine.renderSingle(
                    templates, reminderNum, effectiveMax, ctx, resolvedLang
                )
                eligibleMissing += PendingMissingCandidate(
                    item = item,
                    dedupKey = dueSlotKey,
                    entryKey = entryKey,
                    reminderNum = reminderNum,
                    title = title,
                    body = body,
                    soundEnabled = override?.soundEnabled ?: (settings.defaultSoundEnabled && meConfig.soundEnabled),
                    soundUri = override?.soundUri ?: meConfig.soundUri ?: settings.defaultSoundUri,
                    vibrationEnabled = override?.vibrationEnabled ?: (settings.defaultVibrationEnabled && meConfig.vibrationEnabled),
                    vibrationPattern = meConfig.vibrationPattern,
                    badgeEnabled = settings.defaultBadgeEnabled && meConfig.badgeEnabled,
                    templates = templates,
                    resolvedLang = resolvedLang
                )
            }

            if (eligibleMissing.isNotEmpty()) {
                val shouldGroup = when (settings.groupingMode) {
                    GroupingMode.SEPARATE -> false
                    GroupingMode.ALWAYS_GROUP -> eligibleMissing.size >= 2
                    GroupingMode.AUTO_THRESHOLD -> eligibleMissing.size >= settings.autoGroupThreshold.coerceAtLeast(2)
                }

                if (shouldGroup) {
                    // Cancel individual notifications when grouping replaces them
                    eligibleMissing.forEach { c ->
                        notificationsToCancel += singleNotificationId(c.item.teacher.id, NotificationCategory.MISSING_ENTRY)
                    }
                    val first = eligibleMissing.first()
                    val langMode = if (meConfig.languageMode != NotificationLanguageMode.FOLLOW_APP) meConfig.languageMode else settings.globalLanguageMode
                    val resolvedLang = langMode.resolveLanguage(appLanguage)
                    val templates = NotificationTemplateEngine.resolveTemplateSet(meConfig, null, langMode, appLanguage)
                    val ctx = NotificationTemplateEngine.TemplateContext(
                        tutorName = eligibleMissing.joinToString(", ") { it.item.teacher.displayTitle },
                        studentName = userProfile.firstName,
                        date = today,
                        timeText = NotificationTemplateEngine.formatMinutes(nowMinutesOfDay, settings.clockFormat, deviceIs24Hour, resolvedLang),
                        subject = eligibleMissing.joinToString(", ") { it.item.subject }.trim(','),
                        className = userProfile.academicClass,
                        missingCount = eligibleMissing.size,
                        reminderNumber = first.reminderNum
                    )
                    val (gTitle, gBody) = NotificationTemplateEngine.renderGrouped(templates, ctx, resolvedLang)
                    val groupKey = "me_group_${today.epochDay}_${eligibleMissing.map { it.dedupKey }.sorted().joinToString("_").hashCode()}"
                    plannedNotifications += PlannedNotification(
                        notificationId = GROUPED_MISSING_NOTIF_ID,
                        dedupKey = groupKey,
                        entryKey = "me_group_${today.epochDay}",
                        teacherId = null,
                        teacherName = "${eligibleMissing.size} Tutors",
                        category = NotificationCategory.MISSING_ENTRY,
                        title = gTitle,
                        body = gBody,
                        reminderNumber = first.reminderNum,
                        epochDay = today.epochDay,
                        deepLinkRoute = "missing_entries",
                        isGrouped = true,
                        groupedCount = eligibleMissing.size,
                        soundEnabled = first.soundEnabled,
                        soundUri = first.soundUri,
                        vibrationEnabled = first.vibrationEnabled,
                        vibrationPattern = first.vibrationPattern,
                        badgeEnabled = first.badgeEnabled
                    )
                    eligibleMissing.forEach { c ->
                        val st = ReminderDispatchState(
                            dedupKey = c.dedupKey,
                            teacherId = c.item.teacher.id,
                            epochDay = today.epochDay,
                            category = NotificationCategory.MISSING_ENTRY,
                            entryKey = c.entryKey,
                            reminderCount = c.reminderNum,
                            lastSentMillis = nowMillis,
                            resolved = false,
                            postponedUntilMillis = null
                        )
                        statesToUpsert += st
                        statesByKey[st.dedupKey] = st
                    }
                } else {
                    notificationsToCancel += GROUPED_MISSING_NOTIF_ID
                    eligibleMissing.forEach { c ->
                        plannedNotifications += PlannedNotification(
                            notificationId = singleNotificationId(c.item.teacher.id, NotificationCategory.MISSING_ENTRY),
                            dedupKey = c.dedupKey,
                            entryKey = c.entryKey,
                            teacherId = c.item.teacher.id,
                            teacherName = c.item.teacher.displayTitle,
                            category = NotificationCategory.MISSING_ENTRY,
                            title = c.title,
                            body = c.body,
                            reminderNumber = c.reminderNum,
                            epochDay = today.epochDay,
                            deepLinkRoute = "teacher_detail/${c.item.teacher.id}",
                            isGrouped = false,
                            groupedCount = 1,
                            soundEnabled = c.soundEnabled,
                            soundUri = c.soundUri,
                            vibrationEnabled = c.vibrationEnabled,
                            vibrationPattern = c.vibrationPattern,
                            badgeEnabled = c.badgeEnabled
                        )
                        val st = ReminderDispatchState(
                            dedupKey = c.dedupKey,
                            teacherId = c.item.teacher.id,
                            epochDay = today.epochDay,
                            category = NotificationCategory.MISSING_ENTRY,
                            entryKey = c.entryKey,
                            reminderCount = c.reminderNum,
                            lastSentMillis = nowMillis,
                            resolved = false,
                            postponedUntilMillis = null
                        )
                        statesToUpsert += st
                        statesByKey[st.dedupKey] = st
                    }
                }
            }
        }

        // ---- 2. PAYMENT DUE REMINDERS ----
        evaluateFinancialCategory(
            category = NotificationCategory.PAYMENT,
            summaries = summaries.filter { it.teacher.isActive && it.hasPayableDue && it.remainingPayableBalance > 0.0 },
            settings = settings,
            overridesByTeacherId = overridesByTeacherId,
            statesByKey = statesByKey,
            statesToUpsert = statesToUpsert,
            plannedNotifications = plannedNotifications,
            notificationsToCancel = notificationsToCancel,
            groupedNotifId = GROUPED_PAYMENT_NOTIF_ID,
            userProfile = userProfile,
            appLanguage = appLanguage,
            currencySymbol = currencySymbol,
            nowMillis = nowMillis,
            today = today,
            nowMinutesOfDay = nowMinutesOfDay,
            deviceIs24Hour = deviceIs24Hour,
            onNextDelay = { registerNextDelay(it) }
        )

        // ---- 3. SALARY CYCLE ALERTS ----
        evaluateFinancialCategory(
            category = NotificationCategory.SALARY_CYCLE,
            summaries = summaries.filter {
                it.teacher.isActive &&
                    !it.hasPayableDue &&
                    it.remainingDaysForNextCycle in 0.5..2.0 &&
                    it.teacher.salaryPerCycle > 0.0
            },
            settings = settings,
            overridesByTeacherId = overridesByTeacherId,
            statesByKey = statesByKey,
            statesToUpsert = statesToUpsert,
            plannedNotifications = plannedNotifications,
            notificationsToCancel = notificationsToCancel,
            groupedNotifId = GROUPED_CYCLE_NOTIF_ID,
            userProfile = userProfile,
            appLanguage = appLanguage,
            currencySymbol = currencySymbol,
            nowMillis = nowMillis,
            today = today,
            nowMinutesOfDay = nowMinutesOfDay,
            deviceIs24Hour = deviceIs24Hour,
            onNextDelay = { registerNextDelay(it) }
        )

        // ---- 4. GENERAL DAILY CHECK-IN ----
        val genConfig = settings.categoryConfig(NotificationCategory.GENERAL)
        if (genConfig.enabled && isoDay in settings.allowedDays) {
            val quiet = settings.quietHours.isQuietAt(isoDay, nowMinutesOfDay, NotificationCategory.GENERAL)
            val entryKey = "gen_${today.epochDay}"
            val priorKeys = statesByKey.values.filter { it.entryKey == entryKey && it.lastSentMillis > 0L }.map { it.dedupKey }.toSet()
            val trigger = evaluateScheduleTrigger(
                mode = SchedulingMode.EXACT_TIMES,
                slots = genConfig.slots,
                isoDay = isoDay,
                intervalMinutesList = emptyList(),
                firstDelayMinutes = 0,
                deadlineMinutesOfDay = 0,
                nowMinutesOfDay = nowMinutesOfDay,
                sentSlotKeys = priorKeys,
                entryKey = entryKey,
                rescheduleMissed = genConfig.rescheduleMissed
            )
            if (trigger.dueKey != null && !quiet && priorKeys.size < genConfig.maxPerDay.coerceAtLeast(1)) {
                val langMode = if (genConfig.languageMode != NotificationLanguageMode.FOLLOW_APP) genConfig.languageMode else settings.globalLanguageMode
                val resolvedLang = langMode.resolveLanguage(appLanguage)
                val templates = NotificationTemplateEngine.resolveTemplateSet(genConfig, null, langMode, appLanguage)
                val ctx = NotificationTemplateEngine.TemplateContext(
                    studentName = userProfile.firstName,
                    date = today,
                    timeText = NotificationTemplateEngine.formatMinutes(nowMinutesOfDay, settings.clockFormat, deviceIs24Hour, resolvedLang),
                    className = userProfile.academicClass
                )
                val (t, b) = NotificationTemplateEngine.renderSingle(templates, priorKeys.size + 1, genConfig.maxPerDay, ctx, resolvedLang)
                plannedNotifications += PlannedNotification(
                    notificationId = GENERAL_NOTIF_ID,
                    dedupKey = trigger.dueKey,
                    entryKey = entryKey,
                    teacherId = null,
                    teacherName = "",
                    category = NotificationCategory.GENERAL,
                    title = t,
                    body = b,
                    reminderNumber = priorKeys.size + 1,
                    epochDay = today.epochDay,
                    deepLinkRoute = "dashboard",
                    soundEnabled = settings.defaultSoundEnabled && genConfig.soundEnabled,
                    soundUri = genConfig.soundUri ?: settings.defaultSoundUri,
                    vibrationEnabled = settings.defaultVibrationEnabled && genConfig.vibrationEnabled,
                    vibrationPattern = genConfig.vibrationPattern,
                    badgeEnabled = settings.defaultBadgeEnabled && genConfig.badgeEnabled
                )
                statesToUpsert += ReminderDispatchState(
                    dedupKey = trigger.dueKey,
                    teacherId = 0L,
                    epochDay = today.epochDay,
                    category = NotificationCategory.GENERAL,
                    entryKey = entryKey,
                    reminderCount = priorKeys.size + 1,
                    lastSentMillis = nowMillis
                )
            } else {
                trigger.minutesUntilNext?.let { registerNextDelay(it) }
            }
        }

        return EvaluationResult(
            notificationsToPost = plannedNotifications,
            statesToUpsert = statesToUpsert,
            notificationIdsToCancel = notificationsToCancel.distinct(),
            missingEntries = missingEntries,
            nextSuggestedDelayMinutes = nextDelayMinutes
        )
    }

    private fun evaluateFinancialCategory(
        category: NotificationCategory,
        summaries: List<TeacherFinancialSummary>,
        settings: GlobalNotificationSettings,
        overridesByTeacherId: Map<Long, TutorNotificationOverride>,
        statesByKey: MutableMap<String, ReminderDispatchState>,
        statesToUpsert: MutableList<ReminderDispatchState>,
        plannedNotifications: MutableList<PlannedNotification>,
        notificationsToCancel: MutableList<Int>,
        groupedNotifId: Int,
        userProfile: UserProfile,
        appLanguage: AppLanguage,
        currencySymbol: String,
        nowMillis: Long,
        today: LedgerDate,
        nowMinutesOfDay: Int,
        deviceIs24Hour: Boolean,
        onNextDelay: (Int) -> Unit
    ) {
        val cfg = settings.categoryConfig(category)
        if (!cfg.enabled || summaries.isEmpty()) return
        val isoDay = today.isoDayOfWeek
        val eligible = mutableListOf<PlannedNotification>()

        for (s in summaries) {
            val teacher = s.teacher
            val override = overridesByTeacherId[teacher.id]?.takeIf { it.useCustomSettings }
            if (override != null && !override.enabled) continue

            val effectiveDays = override?.allowedDays
                ?: if (settings.selectedDaysOnly) settings.allowedDays else setOf(1, 2, 3, 4, 5, 6, 7)
            if (isoDay !in effectiveDays) continue

            val qEnabled = override?.quietHoursEnabled ?: (settings.quietHours.enabled && cfg.quietHoursRespect)
            val effectiveQuiet = settings.quietHours.copy(enabled = qEnabled)
            if (effectiveQuiet.isQuietAt(isoDay, nowMinutesOfDay, category)) {
                onNextDelay(effectiveQuiet.minutesUntilQuietEnds(isoDay, nowMinutesOfDay))
                continue
            }

            val entryKey = "${category.name.lowercase()}_${teacher.id}_${s.completedCycles}_${today.epochDay}"
            val priorStates = statesByKey.values.filter { it.entryKey == entryKey && it.lastSentMillis > 0L }
            val maxAllowed = (override?.maxPerDay ?: cfg.maxPerDay).coerceAtLeast(1)
            if (priorStates.size >= maxAllowed) continue

            val minGapMin = (override?.minGapMinutes ?: cfg.minGapMinutes).coerceAtLeast(1)
            val lastSent = priorStates.maxOfOrNull { it.lastSentMillis } ?: 0L
            if (lastSent > 0L && (nowMillis - lastSent) / 60_000L < minGapMin) continue

            val trigger = evaluateScheduleTrigger(
                mode = override?.schedulingMode ?: cfg.schedulingMode,
                slots = cfg.slots,
                isoDay = isoDay,
                intervalMinutesList = cfg.intervalMinutesList,
                firstDelayMinutes = cfg.firstDelayMinutes,
                deadlineMinutesOfDay = cfg.slots.firstOrNull { it.enabled }?.minutesOfDay ?: (10 * 60),
                nowMinutesOfDay = nowMinutesOfDay,
                sentSlotKeys = priorStates.map { it.dedupKey }.toSet(),
                entryKey = entryKey,
                rescheduleMissed = cfg.rescheduleMissed
            )
            val dueKey = trigger.dueKey ?: run {
                trigger.minutesUntilNext?.let(onNextDelay)
                continue
            }

            val langMode = override?.languageMode
                ?: if (cfg.languageMode != NotificationLanguageMode.FOLLOW_APP) cfg.languageMode else settings.globalLanguageMode
            val resolvedLang = langMode.resolveLanguage(appLanguage)
            val templates = NotificationTemplateEngine.resolveTemplateSet(cfg, override?.customTemplates, langMode, appLanguage)
            val ctx = NotificationTemplateEngine.TemplateContext(
                tutorName = teacher.displayTitle,
                studentName = userProfile.firstName,
                date = today,
                timeText = NotificationTemplateEngine.formatMinutes(nowMinutesOfDay, settings.clockFormat, deviceIs24Hour, resolvedLang),
                subject = teacher.subjects.firstOrNull().orEmpty(),
                className = userProfile.academicClass,
                missingCount = summaries.size,
                reminderNumber = priorStates.size + 1
            )
            val (baseTitle, baseBody) = NotificationTemplateEngine.renderSingle(
                templates, priorStates.size + 1, maxAllowed, ctx, resolvedLang
            )
            val extraMetric = if (category == NotificationCategory.PAYMENT) {
                val amt = formatLocalizedMoney(s.remainingPayableBalance, currencySymbol, resolvedLang)
                if (resolvedLang == AppLanguage.BANGLA) " (বকেয়া: $amt)" else " (Due: $amt)"
            } else {
                val d = formatLocalizedDays(s.remainingDaysForNextCycle, resolvedLang)
                if (resolvedLang == AppLanguage.BANGLA) " (বাকি: $d দিন)" else " ($d day(s) left)"
            }
            val finalBody = if (baseBody.contains("৳") || baseBody.contains("$")) baseBody else "$baseBody$extraMetric"

            eligible += PlannedNotification(
                notificationId = singleNotificationId(teacher.id, category),
                dedupKey = dueKey,
                entryKey = entryKey,
                teacherId = teacher.id,
                teacherName = teacher.displayTitle,
                category = category,
                title = baseTitle,
                body = finalBody,
                reminderNumber = priorStates.size + 1,
                epochDay = today.epochDay,
                deepLinkRoute = "teacher_detail/${teacher.id}",
                soundEnabled = override?.soundEnabled ?: (settings.defaultSoundEnabled && cfg.soundEnabled),
                soundUri = override?.soundUri ?: cfg.soundUri ?: settings.defaultSoundUri,
                vibrationEnabled = override?.vibrationEnabled ?: (settings.defaultVibrationEnabled && cfg.vibrationEnabled),
                vibrationPattern = cfg.vibrationPattern,
                badgeEnabled = settings.defaultBadgeEnabled && cfg.badgeEnabled
            )
            val st = ReminderDispatchState(
                dedupKey = dueKey,
                teacherId = teacher.id,
                epochDay = today.epochDay,
                category = category,
                entryKey = entryKey,
                reminderCount = priorStates.size + 1,
                lastSentMillis = nowMillis
            )
            statesToUpsert += st
            statesByKey[st.dedupKey] = st
        }

        if (eligible.isEmpty()) return
        val shouldGroup = when (settings.groupingMode) {
            GroupingMode.SEPARATE -> false
            GroupingMode.ALWAYS_GROUP -> eligible.size >= 2
            GroupingMode.AUTO_THRESHOLD -> eligible.size >= settings.autoGroupThreshold.coerceAtLeast(2)
        }
        if (shouldGroup) {
            eligible.forEach { notificationsToCancel += it.notificationId }
            val langMode = if (cfg.languageMode != NotificationLanguageMode.FOLLOW_APP) cfg.languageMode else settings.globalLanguageMode
            val resolvedLang = langMode.resolveLanguage(appLanguage)
            val templates = NotificationTemplateEngine.resolveTemplateSet(cfg, null, langMode, appLanguage)
            val ctx = NotificationTemplateEngine.TemplateContext(
                tutorName = eligible.joinToString(", ") { it.teacherName },
                studentName = userProfile.firstName,
                date = today,
                className = userProfile.academicClass,
                missingCount = eligible.size,
                reminderNumber = 1
            )
            val (gTitle, gBody) = NotificationTemplateEngine.renderGrouped(templates, ctx, resolvedLang)
            plannedNotifications += eligible.first().copy(
                notificationId = groupedNotifId,
                teacherId = null,
                title = gTitle,
                body = gBody,
                deepLinkRoute = "teachers",
                isGrouped = true,
                groupedCount = eligible.size
            )
        } else {
            notificationsToCancel += groupedNotifId
            plannedNotifications += eligible
        }
    }

    private data class TriggerEvaluation(
        val dueKey: String?,
        val minutesUntilNext: Int?
    )

    private fun evaluateScheduleTrigger(
        mode: SchedulingMode,
        slots: List<ReminderSlot>,
        isoDay: Int,
        intervalMinutesList: List<Int>,
        firstDelayMinutes: Int,
        deadlineMinutesOfDay: Int,
        nowMinutesOfDay: Int,
        sentSlotKeys: Set<String>,
        entryKey: String,
        rescheduleMissed: Boolean
    ): TriggerEvaluation {
        return when (mode) {
            SchedulingMode.EXACT_TIMES -> {
                val activeSlots = slots
                    .filter { it.enabled && it.appliesToDay(isoDay) }
                    .sortedBy { it.minutesOfDay }
                if (activeSlots.isEmpty()) return TriggerEvaluation(null, null)

                val dueCandidates = activeSlots.filter { slot ->
                    val key = "${entryKey}_slot_${slot.id}"
                    key !in sentSlotKeys && nowMinutesOfDay >= slot.minutesOfDay
                }
                val chosenDue = if (rescheduleMissed) {
                    dueCandidates.firstOrNull()
                } else {
                    // Pick latest reached slot so we never spam missed earlier slots in a burst!
                    dueCandidates.lastOrNull()
                }
                if (chosenDue != null) {
                    TriggerEvaluation("${entryKey}_slot_${chosenDue.id}", null)
                } else {
                    val nextFuture = activeSlots.firstOrNull { it.minutesOfDay > nowMinutesOfDay }
                    val wait = nextFuture?.let { it.minutesOfDay - nowMinutesOfDay }
                    TriggerEvaluation(null, wait)
                }
            }

            SchedulingMode.RELATIVE_INTERVALS -> {
                val triggerMinutes = buildList {
                    val first = (deadlineMinutesOfDay + firstDelayMinutes.coerceAtLeast(0)).coerceAtMost(1439)
                    add(first)
                    intervalMinutesList.filter { it > 0 }.sorted().forEach { offset ->
                        val t = deadlineMinutesOfDay + firstDelayMinutes.coerceAtLeast(0) + offset
                        if (t <= 1439) add(t)
                    }
                }.distinct().sorted()

                val dueIndices = triggerMinutes.withIndex().filter { (idx, min) ->
                    val key = "${entryKey}_rel_$idx"
                    key !in sentSlotKeys && nowMinutesOfDay >= min
                }
                val chosen = if (rescheduleMissed) dueIndices.firstOrNull() else dueIndices.lastOrNull()
                if (chosen != null) {
                    TriggerEvaluation("${entryKey}_rel_${chosen.index}", null)
                } else {
                    val next = triggerMinutes.firstOrNull { it > nowMinutesOfDay }
                    TriggerEvaluation(null, next?.let { it - nowMinutesOfDay })
                }
            }
        }
    }

    private data class PendingMissingCandidate(
        val item: MissingEntryItem,
        val dedupKey: String,
        val entryKey: String,
        val reminderNum: Int,
        val title: String,
        val body: String,
        val soundEnabled: Boolean,
        val soundUri: String?,
        val vibrationEnabled: Boolean,
        val vibrationPattern: VibrationPattern,
        val badgeEnabled: Boolean,
        val templates: MessageTemplateSet,
        val resolvedLang: AppLanguage
    )
}
