package com.example.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.AttendanceRecord
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.ReportScope
import com.example.domain.ReportType
import com.example.domain.SalaryCalculator
import com.example.domain.SalaryCycleDetail
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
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
    val currencySymbol: String = "৳"
)

/**
 * Generates professionally typeset multi-page A4 PDF reports offline using Android's PdfDocument.
 * Explicitly highlights incomplete salary cycles so they are never misrepresented as fully payable.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595 // A4 points @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val COLOR_EMERALD = Color.rgb(14, 90, 76)
    private val COLOR_EMERALD_SOFT = Color.rgb(218, 242, 234)
    private val COLOR_GOLD = Color.rgb(196, 127, 23)
    private val COLOR_GOLD_SOFT = Color.rgb(254, 243, 218)
    private val COLOR_INK = Color.rgb(24, 30, 28)
    private val COLOR_MUTED = Color.rgb(98, 108, 104)
    private val COLOR_BORDER = Color.rgb(215, 212, 204)
    private val COLOR_SURFACE = Color.rgb(248, 247, 243)
    private val COLOR_CRIMSON = Color.rgb(184, 59, 50)
    private val COLOR_CRIMSON_SOFT = Color.rgb(252, 232, 230)

    fun generateReportPdf(
        context: Context,
        request: ReportRequest,
        teachers: List<Teacher>,
        allAttendance: List<AttendanceRecord>,
        allPayments: List<PaymentTransaction>
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = buildFileName(request, teachers)
        val outFile = File(reportsDir, fileName)

        val doc = PdfDocument()
        val writer = PdfPageWriter(doc, request)

        val targetTeachers = when (request.scope) {
            ReportScope.ALL_TEACHERS -> teachers.filter { it.isActive }.ifEmpty { teachers }
            ReportScope.INDIVIDUAL -> teachers.filter { it.id == request.selectedTeacherId }
        }

        val summaries = targetTeachers.map {
            SalaryCalculator.calculateTeacherSummary(it, allAttendance, allPayments)
        }

        val currency = request.currencySymbol
        val rangeLabel = when (request.type) {
            ReportType.MONTHLY_SUMMARY -> LedgerDate.fullMonthYearFromKey(request.selectedMonthKey)
            ReportType.CUSTOM_RANGE -> "${request.startDate.fullLabel()} — ${request.endDate.fullLabel()}"
            ReportType.INDIVIDUAL_CYCLE -> "Salary Cycle #${request.selectedCycleNumber ?: 1}"
            else -> "Continuous Cross-Month Ledger (All Time)"
        }

        // Cover header on page 1
        writer.drawCoverHeader(
            title = "TutorLedger Financial Report",
            subtitle = "${request.type.label}  ·  $rangeLabel",
            generatedDate = "Generated ${LedgerDate.today().fullLabel()}"
        )

        // Overall Financial Summary Cards (for All Teachers or single)
        if (summaries.isNotEmpty()) {
            val totalDays = summaries.sumOf { it.totalEligibleDays }
            val totalCycles = summaries.sumOf { it.completedCycles }
            val totalEarnedFull = summaries.sumOf { it.totalObligationCompleted }
            val totalPaid = summaries.sumOf { it.totalDirectPaid }
            val totalDue = summaries.sumOf { it.remainingPayableBalance.coerceAtLeast(0.0) }
            val totalProrated = summaries.sumOf { it.proratedCurrentCycleAmount }

            writer.drawSectionHeading("Executive Summary")
            writer.drawSummaryGrid(
                listOf(
                    "Active Tutors" to summaries.size.toString(),
                    "Completed Days" to SalaryCalculator.formatDays(totalDays),
                    "Completed Cycles" to totalCycles.toString(),
                    "Total Earned (Full)" to SalaryCalculator.formatMoney(totalEarnedFull, currency),
                    "Total Paid" to SalaryCalculator.formatMoney(totalPaid, currency),
                    "Remaining Payable" to SalaryCalculator.formatMoney(totalDue, currency)
                )
            )
            if (totalProrated > 0.01) {
                writer.drawInfoBanner(
                    title = "Note on Incomplete Cycles",
                    body = "Accrued estimate for in-progress (incomplete) cycles is ${SalaryCalculator.formatMoney(totalProrated, currency)}. Incomplete cycles are NOT counted as fully payable until required teaching days are completed.",
                    isWarning = true
                )
            }
        }

        // Per-Teacher detailed section
        for ((index, summary) in summaries.withIndex()) {
            if (index > 0 && request.scope == ReportScope.ALL_TEACHERS) {
                writer.ensureSpace(190f)
                writer.drawDivider()
            }

            val teacher = summary.teacher
            writer.ensureSpace(150f)
            writer.drawTeacherBanner(
                name = teacher.displayTitle,
                meta = "${teacher.subjects.joinToString(", ").ifBlank { "General Tutoring" }}  ·  ${teacher.salaryMethod.label}: ${SalaryCalculator.formatMoney(teacher.salaryPerCycle, currency)} / ${summary.requiredDaysPerCycle} days",
                status = summary.statusLabel,
                isIncomplete = summary.completedCycles == 0 && summary.hasIncompleteCycle
            )

            // Explicitly show incomplete cycle box whenever teacher has an incomplete cycle
            val activeIncomplete = summary.activeIncompleteCycle
            if (activeIncomplete != null && activeIncomplete.completedDays > 0.0) {
                writer.drawIncompleteCycleBox(activeIncomplete, summary, currency)
            }

            // Teacher Key Totals Grid
            writer.drawSummaryGrid(
                listOf(
                    "Total Completed Days" to SalaryCalculator.formatDays(summary.totalEligibleDays),
                    "Completed Cycles" to summary.completedCycles.toString(),
                    "Active Carry-Forward" to "${SalaryCalculator.formatDays(summary.carryForwardDays)} / ${summary.requiredDaysPerCycle}",
                    "Earned (Completed)" to SalaryCalculator.formatMoney(summary.earnedFromCompletedCycles, currency),
                    "Paid Amount" to SalaryCalculator.formatMoney(summary.totalDirectPaid, currency),
                    if (summary.advanceCredit > 0.005)
                        "Advance Credit" to SalaryCalculator.formatMoney(summary.advanceCredit, currency)
                    else
                        "Remaining Payable" to SalaryCalculator.formatMoney(summary.remainingPayableBalance.coerceAtLeast(0.0), currency)
                )
            )

            // Cycle Breakdown Table
            if (request.type != ReportType.PAYMENT_HISTORY && request.type != ReportType.TEACHING_HISTORY && summary.cycles.isNotEmpty()) {
                val cyclesToShow = if (request.type == ReportType.INDIVIDUAL_CYCLE && request.selectedCycleNumber != null) {
                    summary.cycles.filter { it.cycleNumber == request.selectedCycleNumber }
                } else {
                    summary.cycles
                }
                if (cyclesToShow.isNotEmpty()) {
                    writer.drawSectionHeading("Salary Cycle Breakdown (Cross-Month)")
                    writer.drawTable(
                        headers = listOf("Cycle", "Period", "Days", "Status", "Amount", "Due"),
                        colWeights = listOf(0.8f, 2.2f, 1.0f, 1.6f, 1.2f, 1.1f),
                        rows = cyclesToShow.map { c ->
                            listOf(
                                "#${c.cycleNumber}",
                                c.monthSpanLabel + if (c.isCrossMonth) " *" else "",
                                "${SalaryCalculator.formatDays(c.completedDays)}/${c.requiredDays}",
                                if (c.isComplete) c.status.label else "Incomplete",
                                SalaryCalculator.formatMoney(if (c.isComplete) c.fullCycleSalary else c.proratedEarned, currency),
                                if (c.isComplete) SalaryCalculator.formatMoney(c.remainingDue, currency) else "—"
                            )
                        }
                    )
                    if (cyclesToShow.any { it.isCrossMonth }) {
                        writer.drawSmallNote("* Cross-month accumulation: teaching days carried forward continuously without resetting at month-end.")
                    }
                }
            }

            // Attendance Records Table (filtered by report type)
            if (request.type != ReportType.PAYMENT_HISTORY) {
                val filteredAttendance = when (request.type) {
                    ReportType.MONTHLY_SUMMARY -> allAttendance.filter {
                        it.teacherId == teacher.id && it.date.yearMonthKey == request.selectedMonthKey
                    }
                    ReportType.CUSTOM_RANGE -> allAttendance.filter {
                        it.teacherId == teacher.id && it.dateEpochDay in request.startDate.epochDay..request.endDate.epochDay
                    }
                    ReportType.INDIVIDUAL_CYCLE -> {
                        val cycle = summary.cycles.firstOrNull { it.cycleNumber == request.selectedCycleNumber }
                        cycle?.records ?: emptyList()
                    }
                    else -> allAttendance.filter { it.teacherId == teacher.id }
                }.sortedBy { it.dateEpochDay }

                if (filteredAttendance.isNotEmpty()) {
                    writer.drawSectionHeading("Teaching History (${filteredAttendance.size} records)")
                    writer.drawTable(
                        headers = listOf("Date", "Subject", "Attendance", "Completion", "Credit", "Notes"),
                        colWeights = listOf(1.3f, 1.5f, 1.1f, 1.1f, 0.7f, 1.8f),
                        rows = filteredAttendance.map { r ->
                            listOf(
                                r.date.shortLabel() + ", ${r.date.year}",
                                r.subject.ifBlank { "—" },
                                r.attendanceStatus.label,
                                r.completionStatus.label,
                                if (r.effectiveDays > 0) "+${SalaryCalculator.formatDays(r.effectiveDays)}" else "0",
                                r.notes.ifBlank { "—" }.take(28)
                            )
                        }
                    )
                }
            }

            // Payment History Table
            if (request.type != ReportType.TEACHING_HISTORY) {
                val filteredPayments = when (request.type) {
                    ReportType.MONTHLY_SUMMARY -> allPayments.filter {
                        it.teacherId == teacher.id && it.date.yearMonthKey == request.selectedMonthKey
                    }
                    ReportType.CUSTOM_RANGE -> allPayments.filter {
                        it.teacherId == teacher.id && it.dateEpochDay in request.startDate.epochDay..request.endDate.epochDay
                    }
                    else -> allPayments.filter { it.teacherId == teacher.id }
                }.sortedBy { it.dateEpochDay }

                if (filteredPayments.isNotEmpty()) {
                    writer.drawSectionHeading("Payment & Adjustment Ledger")
                    writer.drawTable(
                        headers = listOf("Date", "Type", "Method", "Cycle", "Amount", "Note"),
                        colWeights = listOf(1.3f, 1.6f, 1.1f, 0.7f, 1.2f, 1.6f),
                        rows = filteredPayments.map { p ->
                            listOf(
                                p.date.shortLabel() + ", ${p.date.year}",
                                p.paymentType.label,
                                p.paymentMethod.label,
                                p.cycleNumber?.let { "#$it" } ?: "—",
                                SalaryCalculator.formatMoney(p.amount, currency),
                                p.referenceNote.ifBlank { "—" }.take(24)
                            )
                        }
                    )
                }
            }
        }

        writer.finishCurrentPage()
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    private fun buildFileName(request: ReportRequest, teachers: List<Teacher>): String {
        val stamp = LedgerDate.today().numericLabel()
        val slug = if (request.scope == ReportScope.INDIVIDUAL) {
            teachers.firstOrNull { it.id == request.selectedTeacherId }?.name
                ?.lowercase()?.replace(Regex("[^a-z0-9]+"), "_") ?: "tutor"
        } else {
            "all_tutors"
        }
        return "tutorledger_${slug}_${stamp}.pdf"
    }

    private class PdfPageWriter(
        private val document: PdfDocument,
        private val request: ReportRequest
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(pageInfo)
            canvas = currentPage!!.canvas
            y = MARGIN
            if (pageNumber > 1) {
                textPaint.color = COLOR_MUTED
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 8f
                canvas?.drawText("TutorLedger · ${request.type.label}", MARGIN, 24f, textPaint)
                strokePaint.color = COLOR_BORDER
                canvas?.drawLine(MARGIN, 30f, PAGE_WIDTH - MARGIN, 30f, strokePaint)
                y = 46f
            }
        }

        fun finishCurrentPage() {
            val c = canvas ?: return
            // Footer
            strokePaint.color = COLOR_BORDER
            c.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, strokePaint)
            textPaint.color = COLOR_MUTED
            textPaint.textSize = 8f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c.drawText("Generated by TutorLedger  ·  Continuous Cross-Month Salary Engine", MARGIN, PAGE_HEIGHT - 22f, textPaint)
            val pageText = "Page $pageNumber"
            val tw = textPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN - tw, PAGE_HEIGHT - 22f, textPaint)

            currentPage?.let { document.finishPage(it) }
            currentPage = null
            canvas = null
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 50f) {
                startNewPage()
            }
        }

        fun drawCoverHeader(title: String, subtitle: String, generatedDate: String) {
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 78f)
            fillPaint.color = COLOR_EMERALD
            c.drawRoundRect(rect, 10f, 10f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textPaint.textSize = 20f
            c.drawText(title, MARGIN + 18f, y + 32f, textPaint)

            textPaint.color = Color.rgb(214, 242, 234)
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 10f
            c.drawText(subtitle, MARGIN + 18f, y + 52f, textPaint)

            textPaint.textSize = 8.5f
            val dw = textPaint.measureText(generatedDate)
            c.drawText(generatedDate, PAGE_WIDTH - MARGIN - 18f - dw, y + 66f, textPaint)

            y += 94f
        }

        fun drawSectionHeading(title: String) {
            ensureSpace(28f)
            val c = canvas ?: return
            textPaint.color = COLOR_EMERALD
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 10.5f
            c.drawText(title.uppercase(), MARGIN, y + 12f, textPaint)
            strokePaint.color = COLOR_EMERALD
            strokePaint.strokeWidth = 1.2f
            c.drawLine(MARGIN, y + 16f, PAGE_WIDTH - MARGIN, y + 16f, strokePaint)
            strokePaint.strokeWidth = 0.75f
            y += 24f
        }

        fun drawSummaryGrid(items: List<Pair<String, String>>) {
            ensureSpace(92f)
            val c = canvas ?: return
            val cols = 3
            val gap = 8f
            val cardW = (CONTENT_WIDTH - gap * (cols - 1)) / cols
            val cardH = 38f
            items.forEachIndexed { idx, (label, value) ->
                val row = idx / cols
                val col = idx % cols
                val left = MARGIN + col * (cardW + gap)
                val top = y + row * (cardH + gap)
                val rect = RectF(left, top, left + cardW, top + cardH)
                fillPaint.color = COLOR_SURFACE
                c.drawRoundRect(rect, 6f, 6f, fillPaint)
                strokePaint.color = COLOR_BORDER
                c.drawRoundRect(rect, 6f, 6f, strokePaint)

                textPaint.color = COLOR_MUTED
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 7.5f
                c.drawText(label, left + 8f, top + 13f, textPaint)

                textPaint.color = COLOR_INK
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textPaint.textSize = 11f
                c.drawText(value, left + 8f, top + 29f, textPaint)
            }
            val totalRows = (items.size + cols - 1) / cols
            y += totalRows * (cardH + gap) + 6f
        }

        fun drawInfoBanner(title: String, body: String, isWarning: Boolean) {
            ensureSpace(48f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 40f)
            fillPaint.color = if (isWarning) COLOR_GOLD_SOFT else COLOR_EMERALD_SOFT
            c.drawRoundRect(rect, 6f, 6f, fillPaint)
            fillPaint.color = if (isWarning) COLOR_GOLD else COLOR_EMERALD
            c.drawRect(MARGIN, y, MARGIN + 4f, y + 40f, fillPaint)

            textPaint.color = if (isWarning) COLOR_GOLD else COLOR_EMERALD
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 8.5f
            c.drawText(title, MARGIN + 12f, y + 14f, textPaint)

            textPaint.color = COLOR_INK
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 7.8f
            val clipped = wrapSingleOrTwoLines(body, CONTENT_WIDTH - 24f, textPaint)
            clipped.forEachIndexed { i, line ->
                c.drawText(line, MARGIN + 12f, y + 26f + i * 10f, textPaint)
            }
            y += 48f
        }

        fun drawTeacherBanner(name: String, meta: String, status: String, isIncomplete: Boolean) {
            ensureSpace(48f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 40f)
            fillPaint.color = COLOR_EMERALD_SOFT
            c.drawRoundRect(rect, 8f, 8f, fillPaint)

            textPaint.color = COLOR_INK
            textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textPaint.textSize = 13f
            c.drawText(name, MARGIN + 12f, y + 18f, textPaint)

            textPaint.color = COLOR_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 8.2f
            c.drawText(meta, MARGIN + 12f, y + 32f, textPaint)

            // Status pill on right
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 8f
            val pillW = textPaint.measureText(status) + 16f
            val pillRect = RectF(PAGE_WIDTH - MARGIN - pillW - 10f, y + 10f, PAGE_WIDTH - MARGIN - 10f, y + 28f)
            fillPaint.color = if (isIncomplete) COLOR_GOLD_SOFT else COLOR_EMERALD
            c.drawRoundRect(pillRect, 9f, 9f, fillPaint)
            textPaint.color = if (isIncomplete) COLOR_GOLD else Color.WHITE
            c.drawText(status, pillRect.left + 8f, pillRect.top + 12f, textPaint)

            y += 48f
        }

        fun drawIncompleteCycleBox(
            cycle: SalaryCycleDetail,
            summary: TeacherFinancialSummary,
            currency: String
        ) {
            ensureSpace(78f)
            val c = canvas ?: return
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
            fillPaint.color = COLOR_GOLD_SOFT
            c.drawRoundRect(rect, 6f, 6f, fillPaint)
            strokePaint.color = COLOR_GOLD
            c.drawRoundRect(rect, 6f, 6f, strokePaint)

            textPaint.color = COLOR_GOLD
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 9f
            c.drawText("STATUS: INCOMPLETE SALARY CYCLE (Cycle #${cycle.cycleNumber})", MARGIN + 12f, y + 16f, textPaint)

            textPaint.color = COLOR_INK
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 8.2f
            val line1 = "Completed days: ${SalaryCalculator.formatDays(cycle.completedDays)}/${cycle.requiredDays}   ·   Remaining days: ${SalaryCalculator.formatDays(cycle.remainingDays)}   ·   Completed salary cycles: ${summary.completedCycles}"
            val line2 = "Earned salary (prorated estimate): ${SalaryCalculator.formatMoney(cycle.proratedEarned, currency)}   ·   Paid amount: ${SalaryCalculator.formatMoney(summary.totalDirectPaid, currency)}   ·   Remaining payable (completed cycles): ${SalaryCalculator.formatMoney(summary.remainingPayableBalance.coerceAtLeast(0.0), currency)}"
            c.drawText(line1, MARGIN + 12f, y + 32f, textPaint)
            c.drawText(line2, MARGIN + 12f, y + 45f, textPaint)

            textPaint.color = COLOR_MUTED
            textPaint.textSize = 7.4f
            c.drawText("Note: This cycle is NOT marked as fully payable until all ${cycle.requiredDays} required teaching days are completed.", MARGIN + 12f, y + 58f, textPaint)

            y += 74f
        }

        fun drawTable(
            headers: List<String>,
            colWeights: List<Float>,
            rows: List<List<String>>
        ) {
            val totalWeight = colWeights.sum()
            val colWidths = colWeights.map { (it / totalWeight) * CONTENT_WIDTH }
            val headerH = 20f
            val rowH = 18f

            fun drawHeaderRow() {
                val c = canvas ?: return
                fillPaint.color = COLOR_EMERALD
                c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + headerH, fillPaint)
                textPaint.color = Color.WHITE
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = 7.8f
                var x = MARGIN
                headers.forEachIndexed { idx, h ->
                    c.drawText(h, x + 5f, y + 13f, textPaint)
                    x += colWidths[idx]
                }
                y += headerH
            }

            ensureSpace(headerH + rowH * 2)
            drawHeaderRow()

            rows.forEachIndexed { rowIdx, row ->
                if (y + rowH > PAGE_HEIGHT - 48f) {
                    startNewPage()
                    drawHeaderRow()
                }
                val c = canvas ?: return@forEachIndexed
                if (rowIdx % 2 == 1) {
                    fillPaint.color = COLOR_SURFACE
                    c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                }
                strokePaint.color = COLOR_BORDER
                c.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

                textPaint.color = COLOR_INK
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 7.5f
                var x = MARGIN
                row.forEachIndexed { colIdx, cell ->
                    val maxChars = ((colWidths[colIdx] - 8f) / 4.2f).toInt().coerceAtLeast(4)
                    val trimmed = if (cell.length > maxChars) cell.take(maxChars - 1) + "…" else cell
                    c.drawText(trimmed, x + 5f, y + 12f, textPaint)
                    x += colWidths[colIdx]
                }
                y += rowH
            }
            y += 10f
        }

        fun drawSmallNote(text: String) {
            ensureSpace(16f)
            val c = canvas ?: return
            textPaint.color = COLOR_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textPaint.textSize = 7.4f
            c.drawText(text, MARGIN, y + 6f, textPaint)
            y += 14f
        }

        fun drawDivider() {
            strokePaint.color = COLOR_BORDER
            canvas?.drawLine(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 4f, strokePaint)
            y += 14f
        }

        private fun wrapSingleOrTwoLines(text: String, maxWidth: Float, paint: Paint): List<String> {
            if (paint.measureText(text) <= maxWidth) return listOf(text)
            val words = text.split(" ")
            val first = StringBuilder()
            val second = StringBuilder()
            var onSecond = false
            for (word in words) {
                val candidate = if (!onSecond && first.isEmpty()) word else if (!onSecond) "$first $word" else if (second.isEmpty()) word else "$second $word"
                if (!onSecond && paint.measureText(candidate) <= maxWidth) {
                    first.clear().append(candidate)
                } else {
                    onSecond = true
                    if (paint.measureText(candidate) <= maxWidth) {
                        second.clear().append(candidate)
                    } else {
                        break
                    }
                }
            }
            return listOfNotNull(first.toString().takeIf { it.isNotBlank() }, second.toString().takeIf { it.isNotBlank() })
        }
    }
}
