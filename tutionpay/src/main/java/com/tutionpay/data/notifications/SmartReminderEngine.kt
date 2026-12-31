package com.tutionpay.data.notifications

import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.SummaryCadence
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency

data class SmartAlertCandidate(
    val dedupKey: String,
    val category: String,
    val channelId: String,
    val notificationId: Int,
    val title: String,
    val body: String
)

/**
 * Real DB-backed smart reminder evaluator for Tution Pay.
 * Zero hardcoded or sample messages; strictly suppresses already-paid students and duplicate daily alerts.
 */
object SmartReminderEngine {

    fun isInQuietHours(
        nowHour: Int,
        nowMinute: Int,
        prefs: NotificationPreferences
    ): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val now = nowHour * 60 + nowMinute
        val start = prefs.quietStartHour * 60 + prefs.quietStartMinute
        val end = prefs.quietEndHour * 60 + prefs.quietEndMinute
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            // Overnight range (e.g., 22:00 → 07:00)
            now >= start || now < end
        }
    }

    fun formatTime(hour: Int, minute: Int, bn: Boolean): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val period = if (hour < 12) (if (bn) "সকাল/পূর্বাহ্ণ" else "AM") else (if (bn) "বিকাল/অপরাহ্ণ" else "PM")
        val raw = "%d:%02d".format(h12, minute)
        return if (bn) "${LedgerDate.toBengaliDigits(raw)} $period" else "$raw $period"
    }

    fun evaluate(
        students: List<StudentEntity>,
        batches: List<BatchEntity>,
        slots: List<ScheduleSlotEntity>,
        obligations: List<com.tutionpay.data.db.FeeObligationEntity>,
        payments: List<PaymentTransactionEntity>,
        attendance: List<AttendanceEntity>,
        prefs: NotificationPreferences,
        appLanguage: AppLanguage,
        currencySymbol: String,
        today: LedgerDate = LedgerDate.today(),
        sentKeys: Set<String> = emptySet(),
        ignoreFrequencyGate: Boolean = false
    ): List<SmartAlertCandidate> {
        if (!prefs.enabled) return emptyList()

        val resolvedLang = prefs.languageMode.resolve(appLanguage)
        val bn = resolvedLang.isBengali
        val dateKey = today.numericLabel()
        val bucketKey = if (ignoreFrequencyGate || prefs.frequency.daysInterval <= 1) {
            dateKey
        } else {
            "${today.year}_${today.dayOfYearApproximate() / prefs.frequency.daysInterval}"
        }

        val activeStudents = students.filter { it.lifecycleStatus == "active" }
        val batchMap = batches.associateBy { it.id }
        val snapshots = activeStudents.map { s ->
            TuitionFinanceCalculator.deriveStudentMonthlySnapshot(
                student = s,
                batch = s.batchId?.let { batchMap[it] },
                yearMonthKey = today.yearMonthKey,
                today = today,
                obligations = obligations,
                payments = payments
            )
        }

        val alerts = mutableListOf<SmartAlertCandidate>()
        fun addIfFresh(
            category: String,
            channelId: String,
            id: Int,
            title: String,
            body: String,
            customKey: String = "${category}_$bucketKey"
        ) {
            if (customKey in sentKeys) return
            alerts.add(SmartAlertCandidate(customKey, category, channelId, id, title, body))
        }

        val paidCount = snapshots.count { it.status.isPaidGroup }
        val unpaid = snapshots.filter { it.status == PaymentStatus.UNPAID }
        val overdue = snapshots.filter { it.status == PaymentStatus.OVERDUE }
        val partial = snapshots.filter { it.status == PaymentStatus.PARTIAL }
        val pendingAll = unpaid + overdue + partial
        val monthName = LedgerDate.shortMonthYearFromKey(today.yearMonthKey, bn)

        // 1. Overdue payment notifications (never includes paid students)
        if (prefs.overdueAlerts && overdue.isNotEmpty()) {
            val amount = formatCurrency(overdue.sumOf { it.balanceDue }, currencySymbol, bn)
            val countStr = if (bn) LedgerDate.toBengaliDigits(overdue.size.toString()) else overdue.size.toString()
            addIfFresh(
                category = "overdue",
                channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                id = 2001,
                title = if (bn) "বিলম্বিত টিউশন ফি সতর্কতা" else "Overdue Tuition Alert",
                body = if (bn) {
                    "$countStr জন শিক্ষার্থীর মোট $amount টিউশন ফি পরিশোধের তারিখ পেরিয়ে গেছে।"
                } else {
                    "${overdue.size} student${if (overdue.size == 1) "" else "s"} have $amount overdue for $monthName."
                }
            )
        }

        // 2. Partial payment reminders
        if (prefs.partialPaymentAlerts && partial.isNotEmpty()) {
            val countStr = if (bn) LedgerDate.toBengaliDigits(partial.size.toString()) else partial.size.toString()
            val amount = formatCurrency(partial.sumOf { it.balanceDue }, currencySymbol, bn)
            addIfFresh(
                category = "partial",
                channelId = TutionPayNotificationManager.CHANNEL_PAYMENTS,
                id = 2002,
                title = if (bn) "আংশিক পেমেন্ট অনুস্মারক" else "Partial Payment Reminder",
                body = if (bn) {
                    "$countStr জন শিক্ষার্থী আংশিক টিউশন ফি পরিশোধ করেছেন ($amount বাকি)।"
                } else {
                    "${partial.size} student${if (partial.size == 1) "" else "s"} have partially paid their tuition fees ($amount left)."
                }
            )
        }

        // 3. Upcoming payment due tomorrow (strictly unpaid/partial only!)
        val tomorrow = today.plusDays(1L)
        if (prefs.dueReminders) {
            val dueTomorrow = pendingAll.filter { snap ->
                val dueDay = snap.student.dueDayOfMonth.coerceIn(1, 28)
                dueDay == tomorrow.day
            }
            if (dueTomorrow.isNotEmpty()) {
                val first = dueTomorrow.first().student.fullName
                addIfFresh(
                    category = "due",
                    channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                    id = 2003,
                    title = if (bn) "আগামীকাল ফি পরিশোধের তারিখ" else "Payment Due Tomorrow",
                    body = if (dueTomorrow.size == 1) {
                        if (bn) "আগামীকাল $first-এর টিউশন ফি পরিশোধের তারিখ।"
                        else "Payment due tomorrow for $first."
                    } else {
                        val n = if (bn) LedgerDate.toBengaliDigits(dueTomorrow.size.toString()) else dueTomorrow.size.toString()
                        if (bn) "আগামীকাল $first সহ $n জন শিক্ষার্থীর টিউশন ফি পরিশোধের তারিখ।"
                        else "Payment due tomorrow for $first and ${dueTomorrow.size - 1} other student(s)."
                    },
                    customKey = "due_tomorrow_$dateKey"
                )
            }
        }

        // 4. Monthly tuition payment reminder (overall unpaid count) OR celebration if complete!
        if (prefs.monthlyTuitionReminders && activeStudents.isNotEmpty()) {
            if (pendingAll.isNotEmpty()) {
                val n = if (bn) LedgerDate.toBengaliDigits(pendingAll.size.toString()) else pendingAll.size.toString()
                addIfFresh(
                    category = "monthly_tuition",
                    channelId = TutionPayNotificationManager.CHANNEL_PAYMENTS,
                    id = 2004,
                    title = if (bn) "মাসিক টিউশন ফি অনুস্মারক" else "Monthly Tuition Reminder",
                    body = if (bn) {
                        "মনে করিয়ে দিচ্ছি: এই মাসে এখনও $n জন শিক্ষার্থীর টিউশন ফি বাকি আছে।"
                    } else {
                        "Reminder: ${pendingAll.size} student${if (pendingAll.size == 1) "" else "s"} still have unpaid tuition fees this month."
                    }
                )
            } else if (paidCount > 0) {
                val monthOnly = LedgerDate.monthNameOnly(today.month, bn)
                addIfFresh(
                    category = "monthly_complete",
                    channelId = TutionPayNotificationManager.CHANNEL_SUMMARY,
                    id = 2005,
                    title = if (bn) "মাসিক আদায় সম্পন্ন!" else "Collection Complete!",
                    body = if (bn) {
                        "অভিনন্দন! আপনার $monthOnly মাসের সব টিউশন ফি আদায় সম্পন্ন হয়েছে!"
                    } else {
                        "Your $monthOnly collection is complete!"
                    },
                    customKey = "complete_${today.yearMonthKey}"
                )
            }
        }

        // 5. Upcoming batch reminders (batches scheduled today)
        val todayBatchIds = slots.filter { it.isoDayOfWeek == today.isoDayOfWeek }.map { it.batchId }.toSet()
        val todayBatches = batches.filter { it.id in todayBatchIds }
        if (prefs.upcomingBatchAlerts && todayBatches.isNotEmpty()) {
            val names = todayBatches.take(2).joinToString(", ") { it.name }
            val extra = if (todayBatches.size > 2) " +${todayBatches.size - 2}" else ""
            addIfFresh(
                category = "batch",
                channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                id = 2006,
                title = if (bn) "আজকের ব্যাচ অনুস্মারক" else "Upcoming Batch Today",
                body = if (bn) {
                    "আজ আপনার নির্ধারিত ব্যাচ: $names$extra।"
                } else {
                    "Scheduled today: $names$extra."
                },
                customKey = "batch_$dateKey"
            )
        }

        // 6. Class schedule reminders (total sessions today with time)
        if (prefs.classScheduleAlerts && todayBatches.isNotEmpty()) {
            val sessionCount = todayBatches.size
            val n = if (bn) LedgerDate.toBengaliDigits(sessionCount.toString()) else sessionCount.toString()
            val timeSnippet = todayBatches.firstOrNull { it.startTime.isNotBlank() }?.let { b ->
                if (b.endTime.isNotBlank()) "${b.startTime} – ${b.endTime}" else b.startTime
            }
            addIfFresh(
                category = "schedule",
                channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                id = 2007,
                title = if (bn) "আজকের ক্লাস সময়সূচি" else "Today's Class Schedule",
                body = if (bn) {
                    if (!timeSnippet.isNullOrBlank()) "আজ $n টি ক্লাস নির্ধারিত আছে (প্রথম ক্লাস: $timeSnippet)।"
                    else "আজ আপনার $n টি ক্লাস নির্ধারিত আছে।"
                } else {
                    if (!timeSnippet.isNullOrBlank()) "You have $sessionCount class session(s) today (first at $timeSnippet)."
                    else "You have $sessionCount class session(s) scheduled today."
                },
                customKey = "schedule_$dateKey"
            )
        }

        // 7. Attendance reminders (students in today's batches without attendance logged yet)
        if (prefs.attendanceAlerts && todayBatches.isNotEmpty()) {
            val markedToday = attendance.filter { it.dateIso == dateKey }.map { it.studentId }.toSet()
            val unmarked = activeStudents.filter { it.batchId in todayBatchIds && it.id !in markedToday }
            if (unmarked.isNotEmpty()) {
                val n = if (bn) LedgerDate.toBengaliDigits(unmarked.size.toString()) else unmarked.size.toString()
                addIfFresh(
                    category = "attendance",
                    channelId = TutionPayNotificationManager.CHANNEL_REMINDERS,
                    id = 2008,
                    title = if (bn) "উপস্থিতি নথিভুক্ত করুন" else "Attendance Reminder",
                    body = if (bn) {
                        "আজকের ক্লাসের $n জন শিক্ষার্থীর উপস্থিতি এখনও নেওয়া হয়নি।"
                    } else {
                        "${unmarked.size} student(s) in today's batches still need attendance logged."
                    },
                    customKey = "attendance_$dateKey"
                )
            }
        }

        // 8. Collection summary according to user cadence (Daily / Weekly / Monthly)
        val shouldSendSummary = when (prefs.summaryCadence) {
            SummaryCadence.DAILY -> true
            SummaryCadence.WEEKLY -> today.isoDayOfWeek == 5 // Friday summary
            SummaryCadence.MONTHLY -> today.day == 1
        }
        if (prefs.monthlySummaryAlerts && shouldSendSummary && activeStudents.isNotEmpty()) {
            val targetKey = if (prefs.summaryCadence == SummaryCadence.MONTHLY && today.day == 1) {
                LedgerDate.nextMonthKey(today.yearMonthKey, -1)
            } else today.yearMonthKey
            val metrics = TuitionFinanceCalculator.computeDashboardMetrics(
                students, batches, obligations, payments, targetKey, today
            )
            val collected = formatCurrency(metrics.currentMonth.collectedTotal, currencySymbol, bn)
            val pct = if (bn) LedgerDate.toBengaliDigits("${metrics.currentMonth.collectionPercent}%") else "${metrics.currentMonth.collectionPercent}%"
            val label = LedgerDate.shortMonthYearFromKey(targetKey, bn)
            addIfFresh(
                category = "summary",
                channelId = TutionPayNotificationManager.CHANNEL_SUMMARY,
                id = 2009,
                title = when (prefs.summaryCadence) {
                    SummaryCadence.DAILY -> if (bn) "দৈনিক আদায় সারসংক্ষেপ" else "Daily Collection Summary"
                    SummaryCadence.WEEKLY -> if (bn) "সাপ্তাহিক আদায় সারসংক্ষেপ" else "Weekly Collection Summary"
                    SummaryCadence.MONTHLY -> if (bn) "মাসিক আদায় সারসংক্ষেপ" else "Monthly Collection Summary"
                },
                body = if (bn) {
                    "$label-এ মোট $collected আদায় হয়েছে ($pct সম্পন্ন)।"
                } else {
                    "Collected $collected in $label ($pct of expected fees)."
                },
                customKey = "summary_${prefs.summaryCadence.key}_$dateKey"
            )
        }

        return alerts
    }
}

private fun LedgerDate.dayOfYearApproximate(): Int {
    val cal = java.util.Calendar.getInstance().apply { set(year, month - 1, day) }
    return cal.get(java.util.Calendar.DAY_OF_YEAR)
}
