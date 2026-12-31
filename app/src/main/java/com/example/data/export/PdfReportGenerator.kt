package com.example.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.MetricAffectingSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.ReportScope
import com.example.domain.ReportType
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.UserProfile
import com.example.ui.i18n.formatLocalizedDays
import com.example.ui.i18n.formatLocalizedMoney
import com.example.ui.i18n.localizedAttendanceLabel
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedCompletionLabel
import com.example.ui.i18n.localizedDateLong
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedMonthName
import com.example.ui.i18n.localizedMonthShortName
import com.example.ui.i18n.localizedReportDate
import java.io.File
import java.io.FileOutputStream

data class ReportRequest(
    val scope: ReportScope,
    val type: ReportType,
    val selectedTeacherId: Long? = null,
    val startDate: LedgerDate = LedgerDate.today().plusMonths(-1).startOfMonth(),
    val endDate: LedgerDate = LedgerDate.today(),
    val selectedMonthKey: Int = LedgerDate.today().yearMonthKey,
    val selectedCycleNumber: Int? = null,
    val currencySymbol: String = "৳",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val studentProfile: UserProfile = UserProfile()
)

data class GeneratedPdfResult(
    val file: File,
    val pageCount: Int,
    val jobName: String
)

data class CycleRowData(
    val cycleLabel: String,
    val period: String,
    val days: String,
    val isComplete: Boolean,
    val statusText: String,
    val amount: String,
    val due: String
)

data class HistoryRowData(
    val date: String,
    val subject: String,
    val isPresent: Boolean,
    val attendanceText: String,
    val statusText: String,
    val credit: String,
    val notes: String
)

sealed interface PageBlock {
    data class CyclesTable(
        val rows: List<CycleRowData>,
        val totalCycleCount: Int,
        val isContinuation: Boolean
    ) : PageBlock

    data class HistoryTable(
        val rows: List<HistoryRowData>,
        val totalHistoryCount: Int,
        val isContinuation: Boolean
    ) : PageBlock
}

data class PlannedPdfPage(
    val pageNumber: Int,
    val isFirstPage: Boolean,
    val blocks: List<PageBlock>
)

/**
 * Pure Kotlin pagination planner calculating exact page count before drawing so
 * Page 1 always prints the accurate "Page 1 of N" total.
 */
object PdfPaginationPlanner {
    const val FIRST_PAGE_TABLE_START_Y = 850f
    const val CONT_PAGE_TABLE_START_Y = 148f
    const val CONTENT_BOTTOM_Y = 1274f
    const val TABLE_BOX_CHROME_H = 88f // title + table header bar + bottom padding
    const val CYCLE_ROW_H = 35f
    const val HISTORY_ROW_H = 35f
    const val TABLE_GAP = 14f

    fun plan(
        cycles: List<CycleRowData>,
        history: List<HistoryRowData>
    ): List<PlannedPdfPage> {
        val pages = mutableListOf<PlannedPdfPage>()
        var currentBlocks = mutableListOf<PageBlock>()
        var isFirst = true
        var y = FIRST_PAGE_TABLE_START_Y

        fun flushPage() {
            pages += PlannedPdfPage(
                pageNumber = pages.size + 1,
                isFirstPage = isFirst,
                blocks = currentBlocks.toList()
            )
            currentBlocks = mutableListOf()
            isFirst = false
            y = CONT_PAGE_TABLE_START_Y
        }

        // Pack Salary Cycle rows
        if (cycles.isNotEmpty()) {
            var idx = 0
            var continuation = false
            while (idx < cycles.size) {
                val available = CONTENT_BOTTOM_Y - y - TABLE_BOX_CHROME_H
                val fitCount = (available / CYCLE_ROW_H).toInt()
                if (fitCount < 1) {
                    flushPage()
                    continue
                }
                val end = (idx + fitCount).coerceAtMost(cycles.size)
                val slice = cycles.subList(idx, end)
                currentBlocks += PageBlock.CyclesTable(slice, cycles.size, continuation)
                y += TABLE_BOX_CHROME_H + slice.size * CYCLE_ROW_H + TABLE_GAP
                idx = end
                continuation = true
            }
        }

        // Pack Teaching History rows
        if (history.isNotEmpty()) {
            var idx = 0
            var continuation = false
            while (idx < history.size) {
                val available = CONTENT_BOTTOM_Y - y - TABLE_BOX_CHROME_H
                val fitCount = (available / HISTORY_ROW_H).toInt()
                if (fitCount < 1) {
                    flushPage()
                    continue
                }
                val end = (idx + fitCount).coerceAtMost(history.size)
                val slice = history.subList(idx, end)
                currentBlocks += PageBlock.HistoryTable(slice, history.size, continuation)
                y += TABLE_BOX_CHROME_H + slice.size * HISTORY_ROW_H + TABLE_GAP
                idx = end
                continuation = true
            }
        }

        if (pages.isEmpty() || currentBlocks.isNotEmpty()) {
            flushPage()
        }
        return pages
    }
}

/**
 * Exact implementation of the approved Tutor Pay A4 Portrait vector PDF report.
 * Supports BOTH English and Bangla using the exact same approved visual layout,
 * real embedded TTF fonts (Plus Jakarta Sans + Noto Sans Bengali), real/illustrated avatars,
 * Student Phone Number, exact footer branding, Verified Official Seal, and multi-page pagination.
 */
object PdfReportGenerator {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val SCALE_X = A4_WIDTH_PT / PdfTemplateArt.REF_W
    private const val SCALE_Y = A4_HEIGHT_PT / PdfTemplateArt.REF_H

    fun generateReportPdf(
        context: Context,
        request: ReportRequest,
        teachers: List<Teacher>,
        allAttendance: List<AttendanceRecord>,
        allPayments: List<PaymentTransaction>
    ): GeneratedPdfResult {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val lang = request.language
        val isBn = lang == AppLanguage.BANGLA
        val fileName = buildFileName(request, teachers)
        val outFile = File(reportsDir, fileName)

        val fonts = PdfFontBundle.load(context)
        val logoBitmap = PdfTemplateArt.loadLogoBitmap(context)

        val targetTeachers = when (request.scope) {
            ReportScope.ALL_TEACHERS -> teachers.filter { it.isActive }.ifEmpty { teachers }
            ReportScope.INDIVIDUAL -> teachers.filter { it.id == request.selectedTeacherId }
                .ifEmpty { teachers.take(1) }
        }

        val summaries = targetTeachers.map {
            SalaryCalculator.calculateTeacherSummary(it, allAttendance, allPayments)
        }

        val primarySummary = summaries.firstOrNull()
        val primaryTeacher = primarySummary?.teacher
        val currency = request.currencySymbol

        val totalActiveTutors = targetTeachers.count { it.isActive }.ifZero(targetTeachers.size)
        val totalDays = summaries.sumOf { it.totalEligibleDays }
        val totalCycles = summaries.sumOf { it.completedCycles }
        val totalEarned = summaries.sumOf { it.totalObligationCompleted }
        val totalPaid = summaries.sumOf { it.totalDirectPaid }
        val totalDue = summaries.sumOf { it.remainingPayableBalance.coerceAtLeast(0.0) }

        val periodPill = when (request.type) {
            ReportType.MONTHLY_SUMMARY -> {
                val (y, m) = LedgerDate.fromYearMonthKey(request.selectedMonthKey)
                "${localizedMonthShortName(m, lang)} ${y.toString().localizedDigits(lang)}"
            }
            ReportType.CUSTOM_RANGE -> if (isBn) "নির্বাচিত সময়" else "Custom Range"
            ReportType.INDIVIDUAL_CYCLE -> {
                val c = (request.selectedCycleNumber ?: 1).toString().localizedDigits(lang)
                if (isBn) "চক্র #$c" else "Cycle #$c"
            }
            else -> if (isBn) "এই বছর" else "This Year"
        }

        // Build Salary Cycle rows (real live cross-month calculations)
        val cycleRows = mutableListOf<CycleRowData>()
        if (request.type != ReportType.PAYMENT_HISTORY && request.type != ReportType.TEACHING_HISTORY) {
            for (summary in summaries) {
                val list = if (request.type == ReportType.INDIVIDUAL_CYCLE && request.selectedCycleNumber != null) {
                    summary.cycles.filter { it.cycleNumber == request.selectedCycleNumber }
                } else {
                    summary.cycles
                }
                for (c in list) {
                    val prefix = if (summaries.size > 1) "${summary.teacher.name.take(6)} #" else ""
                    val cycleNum = c.cycleNumber.toString().localizedDigits(lang)
                    val periodText = localizeMonthSpan(c.monthSpanLabel, lang)
                    val daysText = "${formatLocalizedDays(c.completedDays, lang)}/${c.requiredDays.toString().localizedDigits(lang)}"
                    val statusText = if (c.isComplete) {
                        if (isBn) "সম্পন্ন" else "Complete"
                    } else {
                        if (isBn) "চলমান" else "In Progress"
                    }
                    val amtVal = if (c.isComplete) c.fullCycleSalary else c.proratedEarned
                    val dueStr = if (c.isComplete && c.remainingDue > 0.005) {
                        formatLocalizedMoney(c.remainingDue, currency, lang)
                    } else "—"
                    cycleRows += CycleRowData(
                        cycleLabel = "$prefix$cycleNum",
                        period = periodText,
                        days = daysText,
                        isComplete = c.isComplete,
                        statusText = statusText,
                        amount = formatLocalizedMoney(amtVal, currency, lang),
                        due = dueStr
                    )
                }
            }
        }

        // Build Teaching History rows (real attendance records, most recent first)
        val targetTeacherIds = targetTeachers.map { it.id }.toSet()
        val teachersById = teachers.associateBy { it.id }
        val filteredAttendance = when (request.type) {
            ReportType.MONTHLY_SUMMARY -> allAttendance.filter {
                it.teacherId in targetTeacherIds && it.date.yearMonthKey == request.selectedMonthKey
            }
            ReportType.CUSTOM_RANGE -> allAttendance.filter {
                it.teacherId in targetTeacherIds && it.dateEpochDay in request.startDate.epochDay..request.endDate.epochDay
            }
            ReportType.INDIVIDUAL_CYCLE -> {
                val selectedCycle = primarySummary?.cycles?.firstOrNull { it.cycleNumber == request.selectedCycleNumber }
                selectedCycle?.records ?: emptyList()
            }
            ReportType.PAYMENT_HISTORY -> emptyList()
            else -> allAttendance.filter { it.teacherId in targetTeacherIds }
        }.sortedByDescending { it.dateEpochDay }

        val historyRows = filteredAttendance.map { r ->
            val t = teachersById[r.teacherId]
            val perClassRate = when {
                t == null -> 0.0
                t.effectiveRequiredDays > 0 -> t.salaryPerCycle / t.effectiveRequiredDays
                else -> 0.0
            }
            val creditAmount = if (r.effectiveDays > 0.0) perClassRate * r.effectiveDays else 0.0
            val isPresent = r.attendanceStatus == AttendanceStatus.PRESENT || r.attendanceStatus == AttendanceStatus.MAKEUP
            HistoryRowData(
                date = formatTableDate(r.date, lang),
                subject = r.subject.ifBlank { t?.subjects?.firstOrNull().orEmpty() }.ifBlank { "—" },
                isPresent = isPresent,
                attendanceText = localizedAttendanceLabel(r.attendanceStatus, lang),
                statusText = localizedCompletionLabel(r.completionStatus, lang),
                credit = "+${formatLocalizedMoney(creditAmount, currency, lang)}",
                notes = r.notes.ifBlank { "—" }
            )
        }

        val pagePlans = PdfPaginationPlanner.plan(cycleRows, historyRows)
        val totalPages = pagePlans.size.coerceAtLeast(1)

        val document = PdfDocument()
        try {
            val renderer = TemplatePageRenderer(
                fonts = fonts,
                logoBitmap = logoBitmap,
                language = lang,
                currency = currency
            )
            for (plan in pagePlans) {
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, plan.pageNumber).create()
                val page = document.startPage(pageInfo)
                val c = page.canvas
                c.drawColor(Color.WHITE)
                c.save()
                c.scale(SCALE_X, SCALE_Y)

                if (plan.isFirstPage) {
                    renderer.drawHeaderWave(c, compact = false)
                    renderer.drawTitleStrip(c, request.type)
                    renderer.drawProfileCards(
                        c = c,
                        teacher = primaryTeacher,
                        teacherCount = targetTeachers.size,
                        classesCompleted = primarySummary?.totalEligibleDays ?: totalDays,
                        studentProfile = request.studentProfile,
                        subjectFallback = primaryTeacher?.subjects?.joinToString(", ").orEmpty()
                    )
                    renderer.drawFinancialSummaryCard(
                        c = c,
                        periodPill = periodPill,
                        activeTutors = totalActiveTutors,
                        teachingDays = totalDays,
                        completedCycles = totalCycles,
                        totalEarned = totalEarned,
                        totalPaid = totalPaid,
                        remainingDue = totalDue
                    )
                    var y = PdfPaginationPlanner.FIRST_PAGE_TABLE_START_Y
                    for (block in plan.blocks) {
                        y = renderer.drawTableBlock(c, block, y)
                    }
                    if (plan.blocks.isEmpty()) {
                        renderer.drawEmptyLedgerNotice(c, PdfPaginationPlanner.FIRST_PAGE_TABLE_START_Y)
                    }
                } else {
                    renderer.drawHeaderWave(c, compact = true)
                    var y = PdfPaginationPlanner.CONT_PAGE_TABLE_START_Y
                    for (block in plan.blocks) {
                        y = renderer.drawTableBlock(c, block, y)
                    }
                }

                // Exact authoritative footer on EVERY page
                renderer.drawFooter(c, plan.pageNumber, totalPages)

                c.restore()
                document.finishPage(page)
            }

            FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        } finally {
            document.close()
            logoBitmap?.recycle()
        }

        val jobLabel = if (isBn) "টিউটর পে বেতন প্রতিবেদন" else "Tutor Pay Payment Report"
        return GeneratedPdfResult(file = outFile, pageCount = totalPages, jobName = jobLabel)
    }

    private fun Int.ifZero(fallback: Int): Int = if (this == 0) fallback else this

    private fun formatTableDate(date: LedgerDate, lang: AppLanguage): String {
        val mo = localizedMonthShortName(date.month, lang)
        val day = date.day.toString().localizedDigits(lang)
        val yr = date.year.toString().localizedDigits(lang)
        return "$mo $day, $yr"
    }

    private fun localizeMonthSpan(raw: String, lang: AppLanguage): String {
        if (lang != AppLanguage.BANGLA) return raw
        var out = raw.localizedDigits(lang)
        val months = mapOf(
            "Jan" to "জানু", "Feb" to "ফেব্রু", "Mar" to "মার্চ", "Apr" to "এপ্রিল",
            "May" to "মে", "Jun" to "জুন", "Jul" to "জুলাই", "Aug" to "আগস্ট",
            "Sep" to "সেপ্টে", "Oct" to "অক্টো", "Nov" to "নভে", "Dec" to "ডিসে"
        )
        months.forEach { (en, bn) -> out = out.replace(en, bn) }
        return out
    }

    private fun buildFileName(request: ReportRequest, teachers: List<Teacher>): String {
        val stamp = LedgerDate.today().numericLabel()
        val langTag = request.language.code
        val slug = if (request.scope == ReportScope.INDIVIDUAL) {
            teachers.firstOrNull { it.id == request.selectedTeacherId }?.name
                ?.lowercase()?.replace(Regex("[^a-z0-9]+"), "_")?.trim('_')
                ?.ifBlank { "tutor" } ?: "tutor"
        } else {
            "all_tutors"
        }
        return "tutor_pay_${slug}_${langTag}_${stamp}.pdf"
    }

    private class PdfFontBundle(
        val latinRegular: Typeface,
        val latinSemiBold: Typeface,
        val latinBold: Typeface,
        val latinExtraBold: Typeface,
        val latinBoldItalic: Typeface,
        val bnRegular: Typeface,
        val bnSemiBold: Typeface,
        val bnBold: Typeface,
        val bnExtraBold: Typeface
    ) {
        fun forWeight(weight: Int, useBengaliBase: Boolean, italic: Boolean = false): Typeface {
            if (useBengaliBase) {
                return when {
                    weight >= 800 -> bnExtraBold
                    weight >= 700 -> bnBold
                    weight >= 600 -> bnSemiBold
                    else -> bnRegular
                }
            }
            if (italic) return latinBoldItalic
            return when {
                weight >= 800 -> latinExtraBold
                weight >= 700 -> latinBold
                weight >= 600 -> latinSemiBold
                else -> latinRegular
            }
        }

        fun bnForWeight(weight: Int): Typeface = forWeight(weight, useBengaliBase = true)

        companion object {
            fun load(context: Context): PdfFontBundle {
                val lr = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_400) ?: Typeface.SANS_SERIF
                val ls = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_600) ?: lr
                val lb = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_700) ?: Typeface.DEFAULT_BOLD
                val le = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_800) ?: lb
                val lbi = Typeface.create(le, Typeface.BOLD_ITALIC)

                val br = ResourcesCompat.getFont(context, R.font.noto_sans_bengali_400) ?: lr
                val bs = ResourcesCompat.getFont(context, R.font.noto_sans_bengali_600) ?: br
                val bb = ResourcesCompat.getFont(context, R.font.noto_sans_bengali_700) ?: br
                val be = ResourcesCompat.getFont(context, R.font.noto_sans_bengali_800) ?: bb

                return PdfFontBundle(lr, ls, lb, le, lbi, br, bs, bb, be)
            }
        }
    }

    private class TypefaceSpanCompat(private val tf: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = tf
        }
        override fun updateMeasureState(tp: TextPaint) {
            tp.typeface = tf
        }
    }

    private class TemplatePageRenderer(
        private val fonts: PdfFontBundle,
        private val logoBitmap: android.graphics.Bitmap?,
        private val language: AppLanguage,
        private val currency: String
    ) {
        private val isBn = language == AppLanguage.BANGLA
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        private fun hasBengali(text: String): Boolean = text.any { it in '\u0980'..'\u09FF' }

        private fun buildSpanned(text: String, weight: Int, italic: Boolean): CharSequence {
            if (!hasBengali(text)) return text
            val spannable = SpannableString(text)
            val bnTf = fonts.bnForWeight(weight)
            var i = 0
            while (i < text.length) {
                if (text[i] in '\u0980'..'\u09FF') {
                    val start = i
                    while (i < text.length && text[i] in '\u0980'..'\u09FF') i++
                    spannable.setSpan(TypefaceSpanCompat(bnTf), start, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                } else {
                    i++
                }
            }
            return spannable
        }

        private fun drawText(
            c: Canvas,
            text: String,
            x: Float,
            centerY: Float,
            size: Float,
            weight: Int,
            color: Int,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            maxWidth: Float = 560f,
            italic: Boolean = false,
            forceLatin: Boolean = false
        ) {
            if (text.isEmpty()) return
            val useBnBase = isBn && !forceLatin
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                this.textSize = size
                this.typeface = fonts.forWeight(weight, useBengaliBase = useBnBase, italic = italic)
                if (italic && useBnBase) {
                    textSkewX = -0.18f
                }
            }
            val spanned = if (forceLatin && !hasBengali(text)) text else buildSpanned(text, weight, italic)
            val ellipsized = TextUtils.ellipsize(spanned, tp, maxWidth, TextUtils.TruncateAt.END)
            val widthPx = maxWidth.toInt().coerceAtLeast(24)
            val layout = StaticLayout.Builder.obtain(ellipsized, 0, ellipsized.length, tp, widthPx)
                .setAlignment(align)
                .setIncludePad(false)
                .setMaxLines(1)
                .build()

            val drawX = when (align) {
                Layout.Alignment.ALIGN_CENTER -> x - widthPx / 2f
                Layout.Alignment.ALIGN_OPPOSITE -> x - widthPx
                else -> x
            }
            val drawY = centerY - layout.height / 2f
            c.save()
            c.translate(drawX, drawY)
            layout.draw(c)
            c.restore()
        }

        private fun drawTwoPartText(
            c: Canvas,
            part1: String,
            color1: Int,
            weight1: Int,
            part2: String,
            color2: Int,
            weight2: Int,
            x: Float,
            centerY: Float,
            size: Float,
            italic: Boolean = false,
            forceLatin: Boolean = false
        ) {
            val useBn = isBn && !forceLatin
            val tp1 = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; color = color1
                typeface = fonts.forWeight(weight1, useBengaliBase = useBn, italic = italic)
            }
            val w1 = tp1.measureText(part1)
            drawText(c, part1, x, centerY, size, weight1, color1, italic = italic, maxWidth = 360f, forceLatin = forceLatin)
            drawText(c, part2, x + w1, centerY, size, weight2, color2, italic = italic, maxWidth = 360f, forceLatin = forceLatin)
        }

        fun drawHeaderWave(c: Canvas, compact: Boolean) {
            PdfTemplateArt.drawTopWave(c, compact = compact)
            if (compact) {
                PdfTemplateArt.drawTpLogo(c, logoBitmap, 42f, 12f, 70f, 58f, darkBackdrop = true)
                drawTwoPartText(
                    c, "Tutor ", Color.WHITE, 800, "Pay", PdfTemplateArt.GOLD_TEXT, 800,
                    x = 128f, centerY = 38f, size = 32f, italic = true, forceLatin = true
                )
                drawText(
                    c,
                    if (isBn) "শিক্ষক বেতন প্রতিবেদন (চলমান পৃষ্ঠা)" else "Tutor Payment Report (Continued)",
                    x = 1015f, centerY = 40f, size = 19f, weight = 600, color = Color.WHITE,
                    align = Layout.Alignment.ALIGN_OPPOSITE, maxWidth = 520f
                )
                return
            }

            PdfTemplateArt.drawTpLogo(c, logoBitmap, 45f, 18f, 127f, 105f, darkBackdrop = true)
            drawTwoPartText(
                c, "Tutor ", Color.WHITE, 800, "Pay", PdfTemplateArt.GOLD_TEXT, 800,
                x = 198f, centerY = 58f, size = 48f, italic = true, forceLatin = true
            )
            drawText(
                c, "Learn • Teach • Pay", x = 202f, centerY = 103f,
                size = 20.5f, weight = 400, color = Color.WHITE, maxWidth = 280f, forceLatin = true
            )

            // Vertical white divider
            fill.color = Color.WHITE
            c.drawRect(486f, 36f, 488f, 102f, fill)

            drawText(
                c,
                if (isBn) "স্মার্ট টিউটর ম্যানেজমেন্ট" else "Smart Tutor Management",
                x = 516f, centerY = 54f, size = 21f, weight = 400, color = Color.WHITE, italic = true, maxWidth = 290f
            )
            drawText(
                c,
                if (isBn) "একটি উজ্জ্বল ভবিষ্যতের জন্য" else "for a Better Tomorrow",
                x = 516f, centerY = 83f, size = 21f, weight = 400, color = Color.WHITE, italic = true, maxWidth = 290f
            )

            PdfTemplateArt.drawCapBooksLeaves(c, 805f, 20f, 235f, 150f)
        }

        fun drawTitleStrip(c: Canvas, type: ReportType) {
            PdfTemplateArt.drawDocIcon(c, 40f, 178f, 92f)
            drawText(
                c,
                if (isBn) "শিক্ষক বেতন প্রতিবেদন" else "Tutor Payment Report",
                x = 154f, centerY = 210f, size = if (isBn) 37f else 41f, weight = 800,
                color = PdfTemplateArt.INK, maxWidth = 575f
            )
            val subtitle = if (isBn) {
                "সম্পূর্ণ আর্থিক বিবরণী • ধারাবাহিক মাসান্তিক লেজার"
            } else {
                "Complete Financial Overview • Continuous Cross-Month Ledger"
            }
            drawText(
                c, subtitle, x = 156f, centerY = 250f, size = 18.5f, weight = 400,
                color = Color.parseColor("#333333"), maxWidth = 575f
            )

            // Generated On pill
            fill.color = PdfTemplateArt.PILL_GREEN_LIGHT
            c.drawRoundRect(RectF(742f, 198f, 1022f, 266f), 14f, 14f, fill)
            PdfTemplateArt.drawCalendarIcon(c, 762f, 209f, 44f, 46f, PdfTemplateArt.EMERALD_PRIMARY)
            drawText(
                c,
                if (isBn) "প্রস্তুতের তারিখ" else "Generated On",
                x = 822f, centerY = 218f, size = 16.5f, weight = 400, color = Color.parseColor("#2b4738"), maxWidth = 190f
            )
            drawText(
                c,
                localizedReportDate(LedgerDate.today(), language),
                x = 822f, centerY = 244f, size = 20.5f, weight = 700, color = PdfTemplateArt.INK, maxWidth = 192f
            )

            // Emerald divider rule
            fill.color = PdfTemplateArt.EMERALD_LINE
            c.drawRect(40f, 284f, 1015f, 286f, fill)
        }

        fun drawProfileCards(
            c: Canvas,
            teacher: Teacher?,
            teacherCount: Int,
            classesCompleted: Double,
            studentProfile: UserProfile,
            subjectFallback: String
        ) {
            // --- LEFT: Tutor's Profile Card (38..517 × 296..620) ---
            val tutorRect = RectF(38f, 296f, 517f, 620f)
            fill.color = Color.WHITE
            c.drawRoundRect(tutorRect, 22f, 22f, fill)
            stroke.color = PdfTemplateArt.EMERALD_BORDER
            stroke.strokeWidth = 2f
            c.drawRoundRect(tutorRect, 22f, 22f, stroke)

            // Top-left green tab
            fill.color = PdfTemplateArt.EMERALD_PRIMARY
            val tutorTab = android.graphics.Path().apply {
                addRoundRect(
                    RectF(38f, 296f, 305f, 343f),
                    floatArrayOf(22f, 22f, 0f, 0f, 28f, 28f, 0f, 0f),
                    android.graphics.Path.Direction.CW
                )
            }
            c.drawPath(tutorTab, fill)
            // Small white user icon
            fill.color = Color.WHITE
            c.drawCircle(70f, 315f, 6f, fill)
            c.drawArc(RectF(59f, 322f, 81f, 342f), 180f, 180f, true, fill)
            drawText(
                c, if (isBn) "শিক্ষকের প্রোফাইল" else "Tutor's Profile",
                x = 96f, centerY = 320f, size = 21.5f, weight = 700, color = Color.WHITE, maxWidth = 198f
            )

            // Avatar (real photo or illustrated glasses+suit fallback)
            PdfTemplateArt.drawProfileAvatar(
                c = c, cx = 135f, cy = 445f, radius = 78f,
                photoPath = teacher?.avatarPath, isTutor = true
            )
            PdfTemplateArt.drawCheckBadge(c, 193f, 503f, 18f, PdfTemplateArt.EMERALD_CHECK, borderWhite = true)

            // Vertical divider
            fill.color = PdfTemplateArt.CARD_DIVIDER
            c.drawRect(233f, 358f, 235f, 558f, fill)

            val tutorName = when {
                teacher != null && teacherCount == 1 -> teacher.displayTitle
                teacher != null && teacherCount > 1 -> "${teacher.displayTitle} (+${(teacherCount - 1).toString().localizedDigits(language)})"
                else -> if (isBn) "শিক্ষক নির্ধারিত নয়" else "No Tutor Added"
            }
            val tutorSubject = teacher?.subjects?.joinToString(", ")?.ifBlank { if (isBn) "সাধারণ" else "General" }
                ?: (if (isBn) "সাধারণ" else "General")
            val tutorPhone = teacher?.phone?.takeIf { it.isNotBlank() }?.let {
                com.example.domain.PhoneUtils.formatDisplay(it).localizedDigits(language)
            } ?: if (isBn) "প্রদান করা হয়নি" else "Not provided"

            drawKvRow(c, 252f, 378f, if (isBn) "নাম:" else "Name:", tutorName, 22f)
            drawKvRow(c, 252f, 430f, if (isBn) "বিষয়:" else "Subject Taught:", tutorSubject, 19.5f)
            drawKvRow(c, 252f, 482f, if (isBn) "সম্পন্ন ক্লাস:" else "Class Completed:", formatLocalizedDays(classesCompleted, language), 20f)
            drawKvRow(c, 252f, 534f, if (isBn) "ফোন নম্বর:" else "Phone Number:", tutorPhone, 19.5f)

            // Bottom salary pill
            fill.color = PdfTemplateArt.PILL_GREEN_CARD
            c.drawRoundRect(RectF(52f, 566f, 503f, 611f), 12f, 12f, fill)
            PdfTemplateArt.drawMoneyBagIcon(c, 108f, 569f, 38f)
            val perClassSalary = if (teacher != null && teacher.effectiveRequiredDays > 0) {
                teacher.salaryPerCycle / teacher.effectiveRequiredDays
            } else 0.0
            val salLabel = if (isBn) "প্রতি ক্লাসের বেতন: " else "Salary Per Class: "
            drawTwoPartText(
                c, salLabel, PdfTemplateArt.INK, 600,
                formatLocalizedMoney(perClassSalary, currency, language), PdfTemplateArt.INK, 800,
                x = 156f, centerY = 589f, size = 20.5f
            )

            // --- RIGHT: Student's Profile Card (539..1022 × 296..620) ---
            val studentRect = RectF(539f, 296f, 1022f, 620f)
            fill.color = Color.WHITE
            c.drawRoundRect(studentRect, 22f, 22f, fill)
            stroke.color = PdfTemplateArt.STUDENT_BORDER
            stroke.strokeWidth = 2f
            c.drawRoundRect(studentRect, 22f, 22f, stroke)

            // Top-left navy tab
            fill.color = PdfTemplateArt.STUDENT_NAVY
            val stuTab = android.graphics.Path().apply {
                addRoundRect(
                    RectF(539f, 296f, 825f, 343f),
                    floatArrayOf(22f, 22f, 0f, 0f, 28f, 28f, 0f, 0f),
                    android.graphics.Path.Direction.CW
                )
            }
            c.drawPath(stuTab, fill)
            // Small white graduation cap icon
            fill.color = Color.WHITE
            val cap = android.graphics.Path().apply {
                moveTo(572f, 309f); lineTo(590f, 317f); lineTo(572f, 325f); lineTo(554f, 317f); close()
            }
            c.drawPath(cap, fill)
            c.drawRect(564f, 324f, 580f, 330f, fill)
            drawText(
                c, if (isBn) "শিক্ষার্থীর প্রোফাইল" else "Student's Profile",
                x = 602f, centerY = 320f, size = 21.5f, weight = 700, color = Color.WHITE, maxWidth = 212f
            )

            // Student avatar (real photo or illustrated white shirt + tie fallback)
            PdfTemplateArt.drawProfileAvatar(
                c = c, cx = 636f, cy = 445f, radius = 78f,
                photoPath = studentProfile.avatarPath, isTutor = false
            )

            // Vertical divider
            fill.color = PdfTemplateArt.CARD_DIVIDER
            c.drawRect(734f, 358f, 736f, 558f, fill)

            val studentName = studentProfile.fullName.ifBlank { if (isBn) "শিক্ষার্থীর নাম" else "Student" }
            val studentClass = if (studentProfile.academicClass.isNotBlank()) {
                localizedClassOption(studentProfile.academicClass, language)
            } else (if (isBn) "প্রদান করা হয়নি" else "Not provided")
            val studentDob = studentProfile.dateOfBirthEpochDay?.let {
                localizedDateLong(LedgerDate.fromEpochDay(it), language)
            } ?: (if (isBn) "প্রদান করা হয়নি" else "Not provided")
            val studentPhone = studentProfile.formattedPhone.ifBlank {
                if (isBn) "প্রদান করা হয়নি" else "Not provided"
            }.localizedDigits(language)
            val studentSubject = subjectFallback.ifBlank { if (isBn) "সকল বিষয়" else "All Subjects" }

            // 5 neatly spaced rows (Name, Class, DOB, Phone Number, Subject)
            drawKvRowCompact(c, 754f, 372f, if (isBn) "নাম:" else "Name:", studentName, 19.5f)
            drawKvRowCompact(c, 754f, 412f, if (isBn) "শ্রেণি:" else "Class:", studentClass, 18f)
            drawKvRowCompact(c, 754f, 452f, if (isBn) "জন্মতারিখ:" else "Date of Birth:", studentDob, 18f)
            drawKvRowCompact(c, 754f, 492f, if (isBn) "ফোন নম্বর:" else "Phone Number:", studentPhone, 17.5f)
            drawKvRowCompact(c, 754f, 532f, if (isBn) "বিষয়:" else "Subject:", studentSubject, 17.5f)

            // Bottom status pill
            fill.color = PdfTemplateArt.STUDENT_PILL
            c.drawRoundRect(RectF(553f, 566f, 1008f, 611f), 12f, 12f, fill)
            PdfTemplateArt.drawShieldIcon(c, 675f, 569f, 38f)
            drawTwoPartText(
                c,
                if (isBn) "অবস্থা: " else "Status: ", PdfTemplateArt.STUDENT_NAVY, 700,
                if (isBn) "সক্রিয়" else "Active", Color.parseColor("#17924a"), 800,
                x = 724f, centerY = 589f, size = 21f
            )
        }

        private fun drawKvRow(c: Canvas, x: Float, y: Float, label: String, value: String, valueSize: Float) {
            drawText(c, label, x = x, centerY = y - 10f, size = 15.5f, weight = 400, color = Color.parseColor("#444444"), maxWidth = 250f)
            drawText(c, value, x = x, centerY = y + 12f, size = valueSize, weight = 700, color = PdfTemplateArt.INK, maxWidth = 252f)
        }

        private fun drawKvRowCompact(c: Canvas, x: Float, y: Float, label: String, value: String, valueSize: Float) {
            drawText(c, label, x = x, centerY = y - 8f, size = 13.5f, weight = 400, color = Color.parseColor("#444444"), maxWidth = 254f)
            drawText(c, value, x = x, centerY = y + 10f, size = valueSize, weight = 700, color = PdfTemplateArt.INK, maxWidth = 256f)
        }

        fun drawFinancialSummaryCard(
            c: Canvas,
            periodPill: String,
            activeTutors: Int,
            teachingDays: Double,
            completedCycles: Int,
            totalEarned: Double,
            totalPaid: Double,
            remainingDue: Double
        ) {
            val cardRect = RectF(33f, 640f, 1027f, 832f)
            fill.color = Color.WHITE
            c.drawRoundRect(cardRect, 22f, 22f, fill)
            stroke.color = PdfTemplateArt.EMERALD_LINE
            stroke.strokeWidth = 2f
            c.drawRoundRect(cardRect, 22f, 22f, stroke)

            // Green header bar
            fill.color = PdfTemplateArt.EMERALD_PRIMARY
            val headerPath = android.graphics.Path().apply {
                addRoundRect(
                    RectF(33f, 640f, 1027f, 700f),
                    floatArrayOf(22f, 22f, 22f, 22f, 0f, 0f, 0f, 0f),
                    android.graphics.Path.Direction.CW
                )
            }
            c.drawPath(headerPath, fill)

            PdfTemplateArt.drawBarsIcon(c, 52f, 651f, 40f, 38f)
            drawText(
                c, if (isBn) "আর্থিক সারসংক্ষেপ" else "Financial Summary",
                x = 104f, centerY = 670f, size = 28.5f, weight = 700, color = Color.WHITE, maxWidth = 560f
            )

            // Period pill
            fill.color = PdfTemplateArt.EMERALD_BRIGHT
            c.drawRoundRect(RectF(858f, 651f, 1012f, 690f), 20f, 20f, fill)
            drawText(
                c, periodPill, x = 935f, centerY = 671f, size = 18.5f, weight = 600,
                color = Color.WHITE, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 140f
            )

            // 6 KPI Columns
            val cxs = floatArrayOf(116f, 277f, 441f, 612f, 783f, 946f)
            val stats = listOf(
                activeTutors.toString().localizedDigits(language) to if (isBn) "সক্রিয় শিক্ষক" else "Active Tutors",
                formatLocalizedDays(teachingDays, language) to if (isBn) "পাঠদানের দিন" else "Teaching Days",
                completedCycles.toString().localizedDigits(language) to if (isBn) "সম্পন্ন চক্র" else "Completed Cycles",
                formatLocalizedMoney(totalEarned, currency, language) to if (isBn) "মোট আয়" else "Total Earned",
                formatLocalizedMoney(totalPaid, currency, language) to if (isBn) "মোট পরিশোধ" else "Total Paid",
                formatLocalizedMoney(remainingDue, currency, language) to if (isBn) "বকেয়া বাকি" else "Remaining Due"
            )

            stats.forEachIndexed { idx, (value, label) ->
                val cx = cxs[idx]
                when (idx) {
                    0 -> PdfTemplateArt.drawUsersIcon(c, cx - 24f, 712f, 48f, 44f)
                    1 -> PdfTemplateArt.drawCalendarIcon(c, cx - 22f, 712f, 44f, 44f, PdfTemplateArt.BLUE_CAL, outlineOnly = true)
                    2 -> PdfTemplateArt.drawCycleIcon(c, cx - 23f, 712f, 46f, 44f, PdfTemplateArt.PURPLE_CYCLE)
                    3 -> PdfTemplateArt.drawMoneyBagIcon(c, cx - 21f, 711f, 42f)
                    4 -> PdfTemplateArt.drawCheckBadge(c, cx, 734f, 20f, PdfTemplateArt.EMERALD_DEEP_CHECK)
                    5 -> PdfTemplateArt.drawRedClockIcon(c, cx - 21f, 713f, 42f)
                }
                drawText(
                    c, value, x = cx, centerY = 777f, size = if (value.length > 8) 25f else 31f,
                    weight = 800, color = PdfTemplateArt.INK, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 154f
                )
                drawText(
                    c, label, x = cx, centerY = 808f, size = 16f, weight = 400,
                    color = Color.parseColor("#222222"), align = Layout.Alignment.ALIGN_CENTER, maxWidth = 150f
                )
            }

            // Vertical gray dividers
            fill.color = PdfTemplateArt.DIVIDER_GRAY
            listOf(196f, 358f, 524f, 699f, 867f).forEach { dx ->
                c.drawRect(dx, 713f, dx + 2f, 820f, fill)
            }
        }

        fun drawTableBlock(c: Canvas, block: PageBlock, startY: Float): Float {
            return when (block) {
                is PageBlock.CyclesTable -> drawCyclesTable(c, block, startY)
                is PageBlock.HistoryTable -> drawHistoryTable(c, block, startY)
            }
        }

        private fun drawCyclesTable(c: Canvas, block: PageBlock.CyclesTable, y0: Float): Float {
            val rowH = PdfPaginationPlanner.CYCLE_ROW_H
            val tableTop = y0 + 48f
            val boxBottom = tableTop + 36f + block.rows.size * rowH + 4f

            fill.color = PdfTemplateArt.TABLE_BG
            c.drawRoundRect(RectF(38f, y0, 1022f, boxBottom), 20f, 20f, fill)
            stroke.color = PdfTemplateArt.TABLE_BORDER
            stroke.strokeWidth = 2f
            c.drawRoundRect(RectF(38f, y0, 1022f, boxBottom), 20f, 20f, stroke)

            PdfTemplateArt.drawCycleIcon(c, 50f, y0 + 8f, 36f, 34f, PdfTemplateArt.EMERALD_BRIGHT)
            val titleBase = if (isBn) "বেতন চক্রের বিবরণী (মাসান্তিক)" else "Salary Cycle Breakdown (Cross-Month)"
            val title = if (block.isContinuation) {
                if (isBn) "$titleBase (চলমান)" else "$titleBase (cont.)"
            } else titleBase
            drawText(c, title, x = 96f, centerY = y0 + 26f, size = 24f, weight = 700, color = PdfTemplateArt.INK, maxWidth = 760f)

            val countPill = if (isBn) "${block.totalCycleCount.toString().localizedDigits(language)} টি চক্র" else "${block.totalCycleCount} Cycles"
            fill.color = PdfTemplateArt.PILL_GREEN_LIGHT
            c.drawRoundRect(RectF(884f, y0 + 9f, 1008f, y0 + 43f), 17f, 17f, fill)
            stroke.color = PdfTemplateArt.EMERALD_BRIGHT
            stroke.strokeWidth = 1.5f
            c.drawRoundRect(RectF(884f, y0 + 9f, 1008f, y0 + 43f), 17f, 17f, stroke)
            drawText(
                c, countPill, x = 946f, centerY = y0 + 26f, size = 16.5f, weight = 600,
                color = PdfTemplateArt.EMERALD_PRIMARY, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 116f
            )

            // Header bar
            val cxs = floatArrayOf(110f, 261f, 442f, 595f, 777f, 939f)
            val headers = if (isBn) {
                listOf("চক্র", "সময়কাল", "দিন", "অবস্থা", "পরিমাণ", "বকেয়া")
            } else {
                listOf("Cycle", "Period", "Days", "Status", "Amount", "Due")
            }
            fill.color = PdfTemplateArt.EMERALD_PRIMARY
            c.drawRect(40f, tableTop, 1020f, tableTop + 37f, fill)
            headers.forEachIndexed { idx, h ->
                drawText(
                    c, h, x = cxs[idx], centerY = tableTop + 18.5f, size = 19f, weight = 700,
                    color = Color.WHITE, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 160f
                )
            }

            block.rows.forEachIndexed { i, r ->
                val rowY = tableTop + 37f + i * rowH
                fill.color = if (i % 2 == 1) PdfTemplateArt.STRIPE_GRAY else Color.WHITE
                c.drawRect(40f, rowY, 1020f, rowY + rowH, fill)
                val cy = rowY + rowH / 2f

                drawText(c, r.cycleLabel, cxs[0], cy, 18.5f, 700, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 120f)
                drawText(c, r.period, cxs[1], cy, 18f, 700, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 200f)
                drawText(c, r.days, cxs[2], cy, 18.5f, 400, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 120f)

                if (r.isComplete) {
                    PdfTemplateArt.drawCheckBadge(c, 540f, cy, 11.5f, PdfTemplateArt.EMERALD_CHECK)
                    drawText(c, r.statusText, 559f, cy, 18.5f, 600, PdfTemplateArt.EMERALD_TEXT, maxWidth = 140f)
                } else {
                    PdfTemplateArt.drawProgressClockBadge(c, 540f, cy, 11.5f)
                    drawText(c, r.statusText, 559f, cy, 18.5f, 600, PdfTemplateArt.ORANGE_PROGRESS, maxWidth = 140f)
                }
                drawText(c, r.amount, cxs[4], cy, 18.5f, 700, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 150f)
                drawText(c, r.due, cxs[5], cy, 18.5f, if (r.due == "—") 400 else 700, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 140f)
            }
            return boxBottom + PdfPaginationPlanner.TABLE_GAP
        }

        private fun drawHistoryTable(c: Canvas, block: PageBlock.HistoryTable, y0: Float): Float {
            val rowH = PdfPaginationPlanner.HISTORY_ROW_H
            val tableTop = y0 + 48f
            val boxBottom = tableTop + 36f + block.rows.size * rowH + 4f

            fill.color = PdfTemplateArt.TABLE_BG
            c.drawRoundRect(RectF(38f, y0, 1022f, boxBottom), 20f, 20f, fill)
            stroke.color = PdfTemplateArt.TABLE_BORDER
            stroke.strokeWidth = 2f
            c.drawRoundRect(RectF(38f, y0, 1022f, boxBottom), 20f, 20f, stroke)

            PdfTemplateArt.drawHistoryClockIcon(c, 50f, y0 + 10f, 36f, 32f)
            val totalStr = block.totalHistoryCount.toString().localizedDigits(language)
            val baseTitle = if (isBn) "পাঠদানের ইতিহাস (মোট $totalStr টি রেকর্ড)" else "Teaching History ($totalStr Records)"
            val title = if (block.isContinuation) {
                if (isBn) "$baseTitle (চলমান)" else "$baseTitle (cont.)"
            } else baseTitle
            drawText(c, title, x = 96f, centerY = y0 + 26f, size = 24f, weight = 700, color = PdfTemplateArt.INK, maxWidth = 760f)

            val pillTxt = if (isBn) "$totalStr টি" else "$totalStr Logs"
            fill.color = PdfTemplateArt.PILL_GREEN_LIGHT
            c.drawRoundRect(RectF(884f, y0 + 9f, 1008f, y0 + 43f), 17f, 17f, fill)
            stroke.color = PdfTemplateArt.EMERALD_BRIGHT
            stroke.strokeWidth = 1.5f
            c.drawRoundRect(RectF(884f, y0 + 9f, 1008f, y0 + 43f), 17f, 17f, stroke)
            drawText(
                c, pillTxt, x = 946f, centerY = y0 + 26f, size = 16.5f, weight = 600,
                color = PdfTemplateArt.EMERALD_PRIMARY, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 116f
            )

            val cxs = floatArrayOf(126f, 270f, 468f, 628f, 787f, 944f)
            val headers = if (isBn) {
                listOf("তারিখ", "বিষয়", "উপস্থিতি", "অবস্থা", "ক্রেডিট", "মন্তব্য")
            } else {
                listOf("Date", "Subject", "Attendance", "Status", "Credit", "Notes")
            }
            fill.color = PdfTemplateArt.EMERALD_PRIMARY
            c.drawRect(40f, tableTop, 1020f, tableTop + 37f, fill)
            headers.forEachIndexed { idx, h ->
                drawText(
                    c, h, x = cxs[idx], centerY = tableTop + 18.5f, size = 19f, weight = 700,
                    color = Color.WHITE, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 158f
                )
            }

            block.rows.forEachIndexed { i, r ->
                val rowY = tableTop + 37f + i * rowH
                fill.color = if (i % 2 == 1) PdfTemplateArt.STRIPE_GRAY else Color.WHITE
                c.drawRect(40f, rowY, 1020f, rowY + rowH, fill)
                val cy = rowY + rowH / 2f

                drawText(c, r.date, cxs[0], cy, 17.5f, 400, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 160f)
                drawText(c, r.subject, cxs[1], cy, 17.5f, 400, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 146f)

                if (r.isPresent) {
                    PdfTemplateArt.drawCheckBadge(c, 412f, cy, 11f, PdfTemplateArt.EMERALD_CHECK)
                    drawText(c, r.attendanceText, 430f, cy, 17.5f, 600, PdfTemplateArt.EMERALD_TEXT, maxWidth = 122f)
                } else {
                    PdfTemplateArt.drawAbsentBadge(c, 412f, cy, 11f)
                    drawText(c, r.attendanceText, 430f, cy, 17.5f, 600, PdfTemplateArt.RED_ABSENT, maxWidth = 122f)
                }

                // Soft emerald status pill
                fill.color = PdfTemplateArt.PILL_STATUS_GREEN
                c.drawRoundRect(RectF(566f, cy - 12f, 690f, cy + 12f), 12f, 12f, fill)
                drawText(c, r.statusText, 628f, cy, 16.5f, 600, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 116f)

                drawText(c, r.credit, cxs[4], cy, 17.5f, 600, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 134f)
                drawText(c, r.notes, cxs[5], cy, 17f, 400, PdfTemplateArt.INK, Layout.Alignment.ALIGN_CENTER, 144f)
            }
            return boxBottom + PdfPaginationPlanner.TABLE_GAP
        }

        fun drawEmptyLedgerNotice(c: Canvas, y0: Float) {
            fill.color = PdfTemplateArt.TABLE_BG
            c.drawRoundRect(RectF(38f, y0, 1022f, y0 + 130f), 20f, 20f, fill)
            stroke.color = PdfTemplateArt.TABLE_BORDER
            stroke.strokeWidth = 2f
            c.drawRoundRect(RectF(38f, y0, 1022f, y0 + 130f), 20f, 20f, stroke)
            drawText(
                c,
                if (isBn) "এই প্রতিবেদনের জন্য এখনো কোনো ক্লাস বা বেতন চক্র রেকর্ড করা হয়নি।" else "No classes or salary cycles recorded for this report period yet.",
                x = 530f, centerY = y0 + 65f, size = 21f, weight = 600,
                color = PdfTemplateArt.EMERALD_PRIMARY, align = Layout.Alignment.ALIGN_CENTER, maxWidth = 900f
            )
        }

        /**
         * Authoritative approved footer preserved verbatim in BOTH English & Bangla PDFs:
         * - Left: Tutor Pay logo + "Tutor Pay" + "Learn • Teach • Pay"
         * - Center: "Powered by Tutor Pay Technology" / "A360 Development Team"
         * - Right: Verified Official Seal
         * - Bottom right: Page X of Y
         */
        fun drawFooter(c: Canvas, pageNumber: Int, totalPages: Int) {
            PdfTemplateArt.drawBottomWave(c)

            // Left TP logo + brand
            PdfTemplateArt.drawTpLogo(c, logoBitmap, 58f, 1316f, 92f, 77f, darkBackdrop = false)
            drawTwoPartText(
                c, "Tutor ", PdfTemplateArt.EMERALD_PRIMARY, 800,
                "Pay", PdfTemplateArt.GOLD_FOOTER_TEXT, 800,
                x = 156f, centerY = 1350f, size = 35f, italic = true, forceLatin = true
            )
            drawText(
                c, "Learn • Teach • Pay", x = 158f, centerY = 1380f, size = 15.5f, weight = 600,
                color = PdfTemplateArt.INK, maxWidth = 185f, forceLatin = true
            )

            // Vertical dividers
            fill.color = Color.parseColor("#222222")
            c.drawRect(351f, 1332f, 353f, 1392f, fill)
            c.drawRect(741f, 1332f, 743f, 1392f, fill)

            // Center credit (exact immutable wording!)
            PdfTemplateArt.drawGearIcon(c, 372f, 1336f, 34f)
            drawText(
                c, PdfTemplateArt.FOOTER_TECH_LINE_1,
                x = 414f, centerY = 1349f, size = 18.5f, weight = 700,
                color = PdfTemplateArt.INK, maxWidth = 318f, forceLatin = true
            )
            drawText(
                c, PdfTemplateArt.FOOTER_TECH_LINE_2,
                x = 414f, centerY = 1378f, size = 18.5f, weight = 400,
                color = PdfTemplateArt.INK, italic = true, maxWidth = 318f, forceLatin = true
            )

            // Right Verified Official Seal
            PdfTemplateArt.drawVerifiedOfficialSeal(
                c = c, x = 848f, y = 1286f, w = 156f, h = 126f,
                label = if (isBn) "যাচাইকৃত" else "Verified",
                typeface = fonts.forWeight(800, useBengaliBase = isBn)
            )

            // Page X of Y on emerald footer wave
            val pageText = if (isBn) {
                "পৃষ্ঠা ${pageNumber.toString().localizedDigits(language)} / ${totalPages.toString().localizedDigits(language)}"
            } else {
                "Page $pageNumber of $totalPages"
            }
            drawText(
                c, pageText, x = 1007f, centerY = 1454f, size = 19.5f, weight = 700,
                color = Color.WHITE, align = Layout.Alignment.ALIGN_OPPOSITE, maxWidth = 280f
            )
        }
    }
}
