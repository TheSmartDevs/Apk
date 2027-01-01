package com.tutionpay.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.tutionpay.R
import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.data.storage.AvatarStorage
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.AttendanceStatus
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.ReportType
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.TuitionFinanceCalculator
import com.tutionpay.domain.formatCurrency
import kotlin.math.abs

data class PdfExportRequest(
    val type: ReportType,
    val language: AppLanguage,
    val yearMonthKey: Int,
    val currencySymbol: String,
    val teacher: TeacherProfile,
    val academy: AcademyProfile,
    val snapshots: List<StudentMonthlySnapshot>,
    val allStudents: List<StudentEntity>,
    val batches: List<BatchEntity>,
    val payments: List<PaymentTransactionEntity>,
    val attendance: List<AttendanceEntity>,
    val selectedStudent: StudentMonthlySnapshot? = null,
    val selectedReceipt: PaymentReceiptEntity? = null,
    val dateRangeStartIso: String = "",
    val dateRangeEndIso: String = ""
)

/**
 * Generates high-resolution A4 portrait vector PDF documents (595 x 842 pt) using Android PdfDocument,
 * bundled local TTF fonts (including Noto Sans Bengali), and the exact user-supplied Tution Pay logo & seal.
 */
object TutionPayPdfEngine {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 18f
    private const val HEADER_H = 84f
    private const val FOOTER_H = 74f

    // Exact approved palette from student_report_demo.html
    private val EMERALD = Color.parseColor("#0A4A28")
    private val EMERALD_DARK = Color.parseColor("#052815")
    private val GOLD = Color.parseColor("#F5C518")
    private val MINT_BG = Color.parseColor("#F4FAF6")
    private val INK = Color.parseColor("#17231C")
    private val MUTED = Color.parseColor("#475F52")
    private val DASH_LINE = Color.parseColor("#CBDFD1")
    private val WHITE = Color.WHITE

    private val PAID_BG = Color.parseColor("#12823F")
    private val PARTIAL_BG = Color.parseColor("#B96F00")
    private val DUE_BG = Color.parseColor("#C81E1E")
    private val UPCOMING_BG = Color.parseColor("#1668C4")
    private val INACTIVE_BG = Color.parseColor("#62686E")

    private val AVATAR_PALETTE = listOf(
        Color.parseColor("#DCEFE2") to Color.parseColor("#0A4A28"),
        Color.parseColor("#DBEAFE") to Color.parseColor("#1E3A8A"),
        Color.parseColor("#FEF3C7") to Color.parseColor("#92400E"),
        Color.parseColor("#FCE7F3") to Color.parseColor("#9D174D"),
        Color.parseColor("#EDE9FE") to Color.parseColor("#5B21B6"),
        Color.parseColor("#CCFBF1") to Color.parseColor("#115E59")
    )

    private class Fonts(context: Context, bengali: Boolean) {
        val brand: Typeface = ResourcesCompat.getFont(context, R.font.lobster) ?: Typeface.DEFAULT_BOLD
        val tag: Typeface = ResourcesCompat.getFont(context, R.font.great_vibes) ?: Typeface.SERIF
        val heading: Typeface = if (bengali) {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali_800) ?: Typeface.DEFAULT_BOLD
        } else {
            ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        }
        val footer: Typeface = ResourcesCompat.getFont(context, R.font.cinzel) ?: Typeface.SERIF
        val body: Typeface = ResourcesCompat.getFont(
            context,
            if (bengali) R.font.noto_sans_bengali_500 else R.font.plus_jakarta_sans_500
        ) ?: Typeface.DEFAULT
        val bold: Typeface = ResourcesCompat.getFont(
            context,
            if (bengali) R.font.noto_sans_bengali_700 else R.font.plus_jakarta_sans_700
        ) ?: Typeface.DEFAULT_BOLD
        val extraBold: Typeface = ResourcesCompat.getFont(
            context,
            if (bengali) R.font.noto_sans_bengali_800 else R.font.plus_jakarta_sans_800
        ) ?: Typeface.DEFAULT_BOLD
    }

    fun generate(context: Context, req: PdfExportRequest): PdfDocument {
        val doc = PdfDocument()
        val bn = req.language.isBengali
        val fonts = Fonts(context, bn)
        val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_tution_pay_logo)
        val sealBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_tution_pay_seal)

        try {
            when (req.type) {
                ReportType.STUDENT_DATA -> renderStudentDataReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.COMPLETE_DIRECTORY -> renderDirectoryReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.INDIVIDUAL_STUDENT -> renderIndividualStudentReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.MONTHLY_PAYMENT -> renderMonthlyPaymentReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.UNPAID_STUDENTS -> renderUnpaidReport(doc, req, fonts, logoBmp, sealBmp, unpaidOnly = true)
                ReportType.OUTSTANDING_DUES -> renderUnpaidReport(doc, req, fonts, logoBmp, sealBmp, unpaidOnly = false)
                ReportType.PAYMENT_RECEIPT -> renderPaymentReceipt(doc, req, fonts, logoBmp, sealBmp)
                ReportType.ATTENDANCE -> renderAttendanceReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.CLASS_AND_BATCH -> renderBatchReport(doc, req, fonts, logoBmp, sealBmp)
                ReportType.CUSTOM_DATE_RANGE -> renderCustomDateRangeReport(doc, req, fonts, logoBmp, sealBmp)
            }
        } finally {
            logoBmp?.recycle()
            sealBmp?.recycle()
        }
        return doc
    }

    // -------------------------------------------------------------------------
    // 1. SIGNATURE REPORT: Exact Student Data Report (from student_report_demo.html)
    // -------------------------------------------------------------------------
    private fun renderStudentDataReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val activeOrdered = req.snapshots.filter { it.student.lifecycleStatus != "archived" }
        val pages = TuitionFinanceCalculator.paginateStudentDataReport(
            items = activeOrdered,
            firstPageCapacity = 6,
            subsequentPageCapacity = 10
        )

        val paidCount = activeOrdered.count { it.status.isPaidGroup }
        val partialCount = activeOrdered.count { it.status == PaymentStatus.PARTIAL }
        val dueCount = activeOrdered.count { it.status.isDueGroup }
        val upcomingCount = activeOrdered.count { it.status == PaymentStatus.UPCOMING }
        val inactiveCount = activeOrdered.count { it.status == PaymentStatus.INACTIVE }

        for (pageSpec in pages) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageSpec.pageIndex + 1).create())
            val canvas = page.canvas
            drawSheetBackground(canvas)
            drawCurvedHeader(canvas, fonts, logoBmp, bn)

            var y = HEADER_H + 10f
            y = drawTitlePill(canvas, fonts, if (bn) "শিক্ষার্থী ডেটা রিপোর্ট" else "Student Data Report", y) + 10f

            if (pageSpec.pageIndex == 0) {
                // Upper 2-column Tutor's Profile & Academy Profile
                val colGap = 10f
                val cardW = (PAGE_W - MARGIN_X * 2 - colGap) / 2f
                val profileCardH = 148f
                drawTutorProfileCard(canvas, fonts, req.teacher, MARGIN_X, y, cardW, profileCardH, bn)
                drawAcademyProfileCard(canvas, fonts, req.academy, MARGIN_X + cardW + colGap, y, cardW, profileCardH, bn)
                y += profileCardH + 10f

                // Summary Pills strip
                y = drawSummaryPills(
                    canvas = canvas,
                    fonts = fonts,
                    y = y,
                    pills = listOf(
                        Triple(if (bn) "শিক্ষার্থী: ${num(activeOrdered.size, true)}" else "Students: ${activeOrdered.size}", GOLD, INK),
                        Triple(if (bn) "পরিশোধিত: ${num(paidCount, true)}" else "Paid: $paidCount", PAID_BG, WHITE),
                        Triple(if (bn) "আংশিক: ${num(partialCount, true)}" else "Partial: $partialCount", PARTIAL_BG, WHITE),
                        Triple(if (bn) "বকেয়া: ${num(dueCount, true)}" else "Due: $dueCount", DUE_BG, WHITE),
                        Triple(if (bn) "আসন্ন: ${num(upcomingCount, true)}" else "Upcoming: $upcomingCount", UPCOMING_BG, WHITE),
                        Triple(if (bn) "নিষ্ক্রিয়: ${num(inactiveCount, true)}" else "Inactive: $inactiveCount", INACTIVE_BG, WHITE)
                    )
                ) + 10f
            }

            // 2-Column Student Profile Cards Grid
            val colGap = 10f
            val rowGap = 9f
            val cardW = (PAGE_W - MARGIN_X * 2 - colGap) / 2f
            val cardH = 112f

            if (pageSpec.items.isEmpty()) {
                drawEmptyMessageCard(
                    canvas, fonts, MARGIN_X, y + 12f, PAGE_W - MARGIN_X * 2,
                    if (bn) "কোনো শিক্ষার্থী রেকর্ড পাওয়া যায়নি।" else "No student records available yet."
                )
            } else {
                pageSpec.items.forEachIndexed { idx, snap ->
                    val col = idx % 2
                    val row = idx / 2
                    val cx = MARGIN_X + col * (cardW + colGap)
                    val cy = y + row * (cardH + rowGap)
                    drawCompactStudentCard(canvas, fonts, snap, cx, cy, cardW, cardH, bn)
                }
            }

            drawCurvedFooter(canvas, fonts, logoBmp, sealBmp, pageSpec.pageIndex + 1, pageSpec.totalPages, bn)
            doc.finishPage(page)
        }
    }

    private fun drawTutorProfileCard(
        canvas: Canvas,
        fonts: Fonts,
        t: TeacherProfile,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        bn: Boolean
    ) {
        drawCardShell(canvas, x, y, w, h)
        drawCardHeaderBar(canvas, fonts, x, y, w, 24f, if (bn) "শিক্ষকের প্রোফাইল" else "Tutor's Profile")

        val bodyY = y + 32f
        val avSize = 52f
        val bmp = AvatarStorage.loadBitmapSafe(t.photoPath, 200)
        drawCircularAvatar(canvas, fonts, x + 10f, bodyY, avSize, t.fullName.ifBlank { "T" }, bmp, GOLD, 2.5f)
        bmp?.recycle()

        val infoX = x + 70f
        val infoW = w - 78f
        val rows = listOf(
            (if (bn) "নাম" else "Name") to t.fullName.ifBlank { if (bn) "প্রদান করা হয়নি" else "Not set" },
            (if (bn) "যোগ্যতা" else "Qualification") to t.qualification.ifBlank { if (bn) "শিক্ষক" else "Tutor" },
            (if (bn) "বিষয়" else "Subject") to t.primarySubject.ifBlank { "—" },
            (if (bn) "সেকশন" else "Section") to t.teachingSection.ifBlank { "—" },
            (if (bn) "ফোন" else "Phone") to PhoneUtils.formatLocalOrDisplay(t.phone).ifBlank { "—" },
            (if (bn) "ব্যাচ সময়" else "Batch Time") to BatchTimeValue.displayRangeString(t.batchTime, bn).ifBlank { "—" },
            (if (bn) "সময়সূচি" else "Schedule") to t.batchSchedule.ifBlank { "—" },
            (if (bn) "ব্যাচ নাম" else "Batch Name") to t.batchName.ifBlank { "—" }
        )
        var ry = bodyY
        val rowStep = 13.5f
        rows.forEach { (k, v) ->
            drawKvRow(canvas, fonts, infoX, ry, infoW, k, v, 7.6f)
            ry += rowStep
        }
    }

    private fun drawAcademyProfileCard(
        canvas: Canvas,
        fonts: Fonts,
        a: AcademyProfile,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        bn: Boolean
    ) {
        drawCardShell(canvas, x, y, w, h)
        drawCardHeaderBar(canvas, fonts, x, y, w, 24f, if (bn) "একাডেমি প্রোফাইল" else "Academy Profile")

        val bodyY = y + 32f
        val avSize = 52f
        val bmp = AvatarStorage.loadBitmapSafe(a.logoPath, 200)
        val fallbackLabel = if (a.isConfigured) a.academyName else "IT"
        drawCircularAvatar(canvas, fonts, x + 10f, bodyY, avSize, fallbackLabel, bmp, GOLD, 2.5f)
        bmp?.recycle()

        val infoX = x + 70f
        val infoW = w - 78f
        val rows = if (a.isConfigured) {
            listOf(
                (if (bn) "একাডেমি" else "Academy Name") to a.academyName,
                (if (bn) "মূলমন্ত্র" else "Oath") to a.oathOrMotto.ifBlank { "—" },
                (if (bn) "প্রতিষ্ঠিত" else "Established") to a.establishedSince.ifBlank { "—" },
                (if (bn) "অবস্থান" else "Location") to a.location.ifBlank { "—" },
                (if (bn) "মেন্টর" else "Mentor Name") to a.mentorName.ifBlank { "—" }
            )
        } else {
            listOf(
                (if (bn) "ধরন" else "Teaching Mode") to if (bn) "স্বতন্ত্র শিক্ষক" else "Independent Tutor",
                (if (bn) "একাডেমি" else "Academy") to if (bn) "প্রযোজ্য নয়" else "Not configured",
                (if (bn) "তথ্য" else "Note") to if (bn) "প্রোফাইল থেকে একাডেমি যোগ করা যাবে" else "Optional — add anytime in Profile"
            )
        }
        var ry = bodyY + (if (a.isConfigured) 4f else 12f)
        rows.forEach { (k, v) ->
            drawKvRow(canvas, fonts, infoX, ry, infoW, k, v, 8.2f)
            ry += if (a.isConfigured) 19f else 22f
        }
    }

    private fun drawCompactStudentCard(
        canvas: Canvas,
        fonts: Fonts,
        snap: StudentMonthlySnapshot,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        bn: Boolean
    ) {
        val s = snap.student
        drawCardShell(canvas, x, y, w, h)

        val avSize = 48f
        val bmp = AvatarStorage.loadBitmapSafe(s.photoPath, 160)
        drawCircularAvatar(canvas, fonts, x + 9f, y + 14f, avSize, s.fullName, bmp, GOLD, 2.5f)
        bmp?.recycle()

        val infoX = x + 66f
        val infoW = w - 74f

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = 10.5f
            color = EMERALD
        }
        drawEllipsizedText(canvas, s.fullName, infoX, y + 18f, infoW, namePaint)

        val admitDate = LedgerDate.parseIso(s.admissionDateIso)?.localizedFullLabel(bn) ?: s.admissionDateIso
        val payMonth = LedgerDate.monthYearFromKey(snap.yearMonthKey, bn)
        val batchTime = BatchTimeValue.displayRangeString(
            s.batchTimeSnapshot.ifBlank { snap.batch?.let { BatchTimeValue.formatRange(it.startTime, it.endTime, false) }.orEmpty() },
            bn
        ).ifBlank { "—" }

        val rows = listOf(
            (if (bn) "ভর্তির তারিখ" else "Admit date") to admitDate,
            (if (bn) "পেমেন্ট মাস" else "Payment month") to payMonth,
            (if (bn) "বিষয়" else "Subject") to s.primarySubject.ifBlank { "—" },
            (if (bn) "শ্রেণি" else "Class") to s.classLevel.ifBlank { "—" },
            (if (bn) "ব্যাচ সময়" else "Batch time") to batchTime
        )
        var ry = y + 30f
        rows.forEach { (k, v) ->
            drawKvRow(canvas, fonts, infoX, ry, infoW, k, v, 7.6f)
            ry += 12.6f
        }

        // Status pill badge
        val badgeColor = statusColor(snap.status)
        val badgeText = snap.status.label(bn)
        val bp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = 7.4f
            color = WHITE
        }
        val tw = bp.measureText(badgeText)
        val rect = RectF(infoX, y + 92f, infoX + tw + 16f, y + 106f)
        canvas.drawRoundRect(rect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
        canvas.drawText(badgeText, rect.left + 8f, rect.centerY() + 2.7f, bp)
    }

    // -------------------------------------------------------------------------
    // 2. COMPLETE STUDENT DIRECTORY
    // -------------------------------------------------------------------------
    private fun renderDirectoryReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val rows = req.snapshots.filter { it.student.lifecycleStatus != "archived" }
        val headers = if (bn) listOf("আইডি", "নাম", "শ্রেণি", "বিষয়", "ফোন", "মাসিক ফি", "অবস্থা")
        else listOf("ID", "Name", "Class", "Subject", "Phone", "Fee", "Status")
        val colWeights = listOf(0.11f, 0.22f, 0.12f, 0.16f, 0.17f, 0.11f, 0.11f)
        val tableRows = rows.map { snap ->
            listOf(
                snap.student.studentCode,
                snap.student.fullName,
                snap.student.classLevel.ifBlank { "—" },
                snap.student.primarySubject.ifBlank { "—" },
                PhoneUtils.formatLocalOrDisplay(snap.student.phone).ifBlank { "—" },
                formatCurrency(snap.expectedFee, req.currencySymbol, bn),
                snap.status.label(bn)
            )
        }
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (bn) "সম্পূর্ণ শিক্ষার্থী তালিকা" else "Complete Student Directory",
            subtitle = "${if (bn) "মোট শিক্ষার্থী" else "Total"}: ${num(rows.size, bn)}  •  ${LedgerDate.monthYearFromKey(req.yearMonthKey, bn)}",
            headers = headers,
            colWeights = colWeights,
            rows = tableRows
        )
    }

    // -------------------------------------------------------------------------
    // 3. INDIVIDUAL STUDENT PROFILE REPORT
    // -------------------------------------------------------------------------
    private fun renderIndividualStudentReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val snap = req.selectedStudent ?: req.snapshots.firstOrNull()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        val canvas = page.canvas
        drawSheetBackground(canvas)
        drawCurvedHeader(canvas, fonts, logoBmp, bn)

        var y = HEADER_H + 12f
        y = drawTitlePill(canvas, fonts, if (bn) "একক শিক্ষার্থী প্রোফাইল" else "Individual Student Profile", y) + 12f

        if (snap == null) {
            drawEmptyMessageCard(canvas, fonts, MARGIN_X, y, PAGE_W - MARGIN_X * 2, if (bn) "কোনো শিক্ষার্থী নির্বাচন করা হয়নি।" else "No student selected.")
        } else {
            val s = snap.student
            val contentW = PAGE_W - MARGIN_X * 2
            drawCardShell(canvas, MARGIN_X, y, contentW, 136f)
            drawCardHeaderBar(canvas, fonts, MARGIN_X, y, contentW, 24f, "${s.fullName} (${s.studentCode})")
            val bmp = AvatarStorage.loadBitmapSafe(s.photoPath, 200)
            drawCircularAvatar(canvas, fonts, MARGIN_X + 14f, y + 36f, 70f, s.fullName, bmp, GOLD, 3f)
            bmp?.recycle()

            val leftX = MARGIN_X + 100f
            val halfW = (contentW - 114f) / 2f
            val infoLeft = listOf(
                (if (bn) "শ্রেণি" else "Class") to s.classLevel.ifBlank { "—" },
                (if (bn) "বিভাগ" else "Group") to s.academicGroup.ifBlank { "—" },
                (if (bn) "বিষয়" else "Subject") to s.primarySubject.ifBlank { "—" },
                (if (bn) "প্রতিষ্ঠান" else "School/College") to s.institution.ifBlank { "—" },
                (if (bn) "ভর্তি" else "Admission") to (LedgerDate.parseIso(s.admissionDateIso)?.localizedFullLabel(bn) ?: s.admissionDateIso)
            )
            val infoRight = listOf(
                (if (bn) "ফোন" else "Phone") to PhoneUtils.formatLocalOrDisplay(s.phone).ifBlank { "—" },
                (if (bn) "অভিভাবক" else "Guardian") to PhoneUtils.formatLocalOrDisplay(s.guardianPhone).ifBlank { "—" },
                (if (bn) "ব্যাচ" else "Batch") to s.batchNameSnapshot.ifBlank { "—" },
                (if (bn) "সময়" else "Batch Time") to BatchTimeValue.displayRangeString(s.batchTimeSnapshot, bn).ifBlank { "—" },
                (if (bn) "মাসিক ফি" else "Monthly Fee") to formatCurrency(s.monthlyFee, req.currencySymbol, bn)
            )
            infoLeft.forEachIndexed { i, (k, v) -> drawKvRow(canvas, fonts, leftX, y + 36f + i * 18f, halfW, k, v, 8.5f) }
            infoRight.forEachIndexed { i, (k, v) -> drawKvRow(canvas, fonts, leftX + halfW + 10f, y + 36f + i * 18f, halfW - 6f, k, v, 8.5f) }
            y += 148f

            // Financial KPI pills
            y = drawSummaryPills(
                canvas, fonts, y,
                listOf(
                    Triple("${if (bn) "মোট পরিশোধ" else "Total Paid"}: ${formatCurrency(snap.allTimePaid, req.currencySymbol, bn)}", PAID_BG, WHITE),
                    Triple("${if (bn) "চলতি বকেয়া" else "This Month Due"}: ${formatCurrency(snap.balanceDue, req.currencySymbol, bn)}", if (snap.balanceDue > 0) DUE_BG else PAID_BG, WHITE),
                    Triple("${if (bn) "মোট বকেয়া" else "All-Time Due"}: ${formatCurrency(snap.allTimeOutstanding, req.currencySymbol, bn)}", PARTIAL_BG, WHITE)
                )
            ) + 12f

            // Payment history table
            val studentPayments = req.payments.filter { it.studentId == s.id }.sortedByDescending { it.paymentDateIso }.take(12)
            y = drawSectionTable(
                canvas, fonts, MARGIN_X, y, contentW,
                title = if (bn) "পেমেন্ট ইতিহাস" else "Payment History",
                headers = if (bn) listOf("তারিখ", "মাস", "মাধ্যম", "রসিদ নং", "পরিমাণ", "অবস্থা")
                else listOf("Date", "Month", "Method", "Receipt", "Amount", "State"),
                colWeights = listOf(0.16f, 0.18f, 0.14f, 0.22f, 0.15f, 0.15f),
                rows = studentPayments.map { p ->
                    listOf(
                        LedgerDate.parseIso(p.paymentDateIso)?.localizedFullLabel(bn) ?: p.paymentDateIso,
                        LedgerDate.shortMonthYearFromKey(p.yearMonthKey, bn),
                        PaymentMethod.fromKey(p.method).label(bn),
                        p.receiptNumber,
                        formatCurrency(p.amount, req.currencySymbol, bn),
                        if (p.isReversed) (if (bn) "বাতিল" else "Reversed") else (if (bn) "সক্রিয়" else "Valid")
                    )
                },
                emptyText = if (bn) "কোনো পেমেন্ট রেকর্ড নেই।" else "No payments recorded yet."
            ) + 14f

            // Attendance summary
            val studentAtt = req.attendance.filter { it.studentId == s.id }.sortedByDescending { it.dateIso }.take(10)
            val present = req.attendance.count { it.studentId == s.id && it.status == AttendanceStatus.PRESENT.key }
            val absent = req.attendance.count { it.studentId == s.id && it.status == AttendanceStatus.ABSENT.key }
            drawSectionTable(
                canvas, fonts, MARGIN_X, y, contentW,
                title = if (bn) "উপস্থিতি ইতিহাস (উপস্থিত: ${num(present, true)}, অনুপস্থিত: ${num(absent, true)})"
                else "Attendance History (Present: $present, Absent: $absent)",
                headers = if (bn) listOf("তারিখ", "বিষয়", "অবস্থা", "নোট") else listOf("Date", "Subject", "Status", "Notes"),
                colWeights = listOf(0.22f, 0.26f, 0.20f, 0.32f),
                rows = studentAtt.map { a ->
                    listOf(
                        LedgerDate.parseIso(a.dateIso)?.localizedFullLabel(bn) ?: a.dateIso,
                        a.subject,
                        AttendanceStatus.fromKey(a.status).label(bn),
                        a.note.ifBlank { "—" }
                    )
                },
                emptyText = if (bn) "কোনো উপস্থিতি রেকর্ড নেই।" else "No attendance records yet."
            )
        }

        drawCurvedFooter(canvas, fonts, logoBmp, sealBmp, 1, 1, bn)
        doc.finishPage(page)
    }

    // -------------------------------------------------------------------------
    // 4. MONTHLY PAYMENT REPORT
    // -------------------------------------------------------------------------
    private fun renderMonthlyPaymentReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val activeSnaps = req.snapshots.filter { it.student.lifecycleStatus != "archived" }
        val summary = TuitionFinanceCalculator.summarizeMonth(req.yearMonthKey, activeSnaps)
        val headers = if (bn) listOf("শিক্ষার্থী", "শ্রেণি", "প্রত্যাশিত", "পরিশোধ", "বকেয়া", "অবস্থা")
        else listOf("Student", "Class", "Expected", "Paid", "Due", "Status")
        val weights = listOf(0.26f, 0.14f, 0.15f, 0.15f, 0.15f, 0.15f)
        val tableRows = activeSnaps.map { s ->
            listOf(
                s.student.fullName,
                s.student.classLevel.ifBlank { "—" },
                formatCurrency(s.expectedFee, req.currencySymbol, bn),
                formatCurrency(s.paidAmount, req.currencySymbol, bn),
                formatCurrency(s.balanceDue, req.currencySymbol, bn),
                s.status.label(bn)
            )
        }
        val subtitle = "${LedgerDate.monthYearFromKey(req.yearMonthKey, bn)}  •  " +
            "${if (bn) "প্রত্যাশিত" else "Expected"}: ${formatCurrency(summary.expectedTotal, req.currencySymbol, bn)}  •  " +
            "${if (bn) "আদায়" else "Collected"}: ${formatCurrency(summary.collectedTotal, req.currencySymbol, bn)} (${num(summary.collectionPercent, bn)}%)"
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (bn) "মাসিক পেমেন্ট রিপোর্ট" else "Monthly Payment Report",
            subtitle = subtitle,
            headers = headers,
            colWeights = weights,
            rows = tableRows
        )
    }

    // -------------------------------------------------------------------------
    // 5 & 6. UNPAID / OUTSTANDING DUES REPORT
    // -------------------------------------------------------------------------
    private fun renderUnpaidReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?,
        unpaidOnly: Boolean
    ) {
        val bn = req.language.isBengali
        val list = req.snapshots.filter {
            it.student.lifecycleStatus != "archived" &&
                (if (unpaidOnly) it.balanceDue > 0L else it.allTimeOutstanding > 0L)
        }
        val totalDue = list.sumOf { if (unpaidOnly) it.balanceDue else it.allTimeOutstanding }
        val headers = if (bn) listOf("শিক্ষার্থী", "আইডি", "ফোন", "শ্রেণি", "বকেয়া", "অবস্থা")
        else listOf("Student", "ID", "Phone", "Class", "Due Amount", "Status")
        val weights = listOf(0.24f, 0.12f, 0.19f, 0.13f, 0.16f, 0.16f)
        val tableRows = list.map { s ->
            listOf(
                s.student.fullName,
                s.student.studentCode,
                PhoneUtils.formatLocalOrDisplay(s.student.guardianPhone.ifBlank { s.student.phone }).ifBlank { "—" },
                s.student.classLevel.ifBlank { "—" },
                formatCurrency(if (unpaidOnly) s.balanceDue else s.allTimeOutstanding, req.currencySymbol, bn),
                s.status.label(bn)
            )
        }
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (unpaidOnly) {
                if (bn) "বকেয়া শিক্ষার্থী রিপোর্ট" else "Unpaid Student Report"
            } else {
                if (bn) "মোট বকেয়া রিপোর্ট" else "Outstanding Dues Report"
            },
            subtitle = "${if (bn) "শিক্ষার্থী" else "Students"}: ${num(list.size, bn)}  •  ${if (bn) "মোট বকেয়া" else "Total Due"}: ${formatCurrency(totalDue, req.currencySymbol, bn)}",
            headers = headers,
            colWeights = weights,
            rows = tableRows
        )
    }

    // -------------------------------------------------------------------------
    // 7. PAYMENT RECEIPT
    // -------------------------------------------------------------------------
    private fun renderPaymentReceipt(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val r = req.selectedReceipt
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        val canvas = page.canvas
        drawSheetBackground(canvas)
        drawCurvedHeader(canvas, fonts, logoBmp, bn)

        var y = HEADER_H + 18f
        y = drawTitlePill(canvas, fonts, if (bn) "পেমেন্ট রসিদ" else "Payment Receipt", y) + 20f

        val cw = PAGE_W - MARGIN_X * 2
        if (r == null) {
            drawEmptyMessageCard(canvas, fonts, MARGIN_X, y, cw, if (bn) "কোনো রসিদ নির্বাচন করা হয়নি।" else "No receipt selected.")
        } else {
            drawCardShell(canvas, MARGIN_X, y, cw, 310f)
            drawCardHeaderBar(
                canvas, fonts, MARGIN_X, y, cw, 30f,
                "${if (bn) "রসিদ নম্বর" else "Receipt No"}: ${r.receiptNumber}"
            )
            val rx = MARGIN_X + 22f
            val rw = cw - 44f
            var ry = y + 48f
            val rows = listOf(
                (if (bn) "শিক্ষার্থীর নাম" else "Student Name") to r.studentNameSnapshot,
                (if (bn) "শিক্ষার্থী আইডি" else "Student ID") to r.studentCodeSnapshot,
                (if (bn) "বিলিং মাস" else "Billing Month") to LedgerDate.monthYearFromKey(r.yearMonthKey, bn),
                (if (bn) "পেমেন্টের তারিখ" else "Payment Date") to (LedgerDate.parseIso(r.paymentDateIso)?.localizedFullLabel(bn) ?: r.paymentDateIso),
                (if (bn) "পেমেন্ট মাধ্যম" else "Payment Method") to PaymentMethod.fromKey(r.method).label(bn),
                (if (bn) "গৃহীত পরিমাণ" else "Amount Received") to formatCurrency(r.amountReceived, req.currencySymbol, bn),
                (if (bn) "অবশিষ্ট বকেয়া" else "Remaining Balance") to formatCurrency(r.remainingBalanceAfter, req.currencySymbol, bn),
                (if (bn) "শিক্ষক" else "Teacher") to r.teacherNameSnapshot.ifBlank { req.teacher.fullName.ifBlank { "—" } },
                (if (bn) "একাডেমি" else "Academy") to r.academyNameSnapshot.ifBlank { if (bn) "স্বতন্ত্র শিক্ষক" else "Independent Tutor" },
                (if (bn) "নোট" else "Note") to r.note.ifBlank { "—" }
            )
            rows.forEach { (k, v) ->
                drawKvRow(canvas, fonts, rx, ry, rw, k, v, 10.5f)
                ry += 24f
            }
            // Highlight strip
            val strip = RectF(rx, y + 266f, rx + rw, y + 296f)
            canvas.drawRoundRect(strip, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAID_BG })
            val sp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.extraBold
                textSize = 12f
                color = WHITE
                textAlign = Paint.Align.CENTER
            }
            val msg = if (bn) "ধন্যবাদ! পেমেন্ট সফলভাবে গ্রহণ করা হয়েছে।" else "Thank you! Payment received and recorded."
            canvas.drawText(msg, strip.centerX(), strip.centerY() + 4f, sp)
        }

        drawCurvedFooter(canvas, fonts, logoBmp, sealBmp, 1, 1, bn)
        doc.finishPage(page)
    }

    // -------------------------------------------------------------------------
    // 8. ATTENDANCE REPORT
    // -------------------------------------------------------------------------
    private fun renderAttendanceReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val sMap = req.allStudents.associateBy { it.id }
        val sorted = req.attendance.sortedByDescending { it.dateIso }
        val present = sorted.count { it.status == AttendanceStatus.PRESENT.key }
        val absent = sorted.count { it.status == AttendanceStatus.ABSENT.key }
        val headers = if (bn) listOf("তারিখ", "শিক্ষার্থী", "বিষয়", "অবস্থা", "নোট")
        else listOf("Date", "Student", "Subject", "Status", "Notes")
        val weights = listOf(0.18f, 0.25f, 0.19f, 0.16f, 0.22f)
        val rows = sorted.map { a ->
            listOf(
                LedgerDate.parseIso(a.dateIso)?.localizedFullLabel(bn) ?: a.dateIso,
                sMap[a.studentId]?.fullName ?: "—",
                a.subject,
                AttendanceStatus.fromKey(a.status).label(bn),
                a.note.ifBlank { "—" }
            )
        }
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (bn) "উপস্থিতি রিপোর্ট" else "Attendance Report",
            subtitle = "${if (bn) "উপস্থিত" else "Present"}: ${num(present, bn)}  •  ${if (bn) "অনুপস্থিত" else "Absent"}: ${num(absent, bn)}  •  ${if (bn) "মোট রেকর্ড" else "Records"}: ${num(sorted.size, bn)}",
            headers = headers,
            colWeights = weights,
            rows = rows
        )
    }

    // -------------------------------------------------------------------------
    // 9. CLASS & BATCH REPORT
    // -------------------------------------------------------------------------
    private fun renderBatchReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val summaries = TuitionFinanceCalculator.computeBatchCollections(req.batches, req.snapshots)
        val headers = if (bn) listOf("ব্যাচ", "শ্রেণি", "শিক্ষার্থী", "প্রত্যাশিত", "আদায়", "বকেয়া", "%")
        else listOf("Batch", "Class", "Students", "Expected", "Collected", "Due", "Rate")
        val weights = listOf(0.24f, 0.14f, 0.11f, 0.15f, 0.15f, 0.13f, 0.08f)
        val rows = summaries.map { bs ->
            listOf(
                bs.batch.name,
                bs.batch.classLevel.ifBlank { bs.batch.subject.ifBlank { "—" } },
                num(bs.studentCount, bn),
                formatCurrency(bs.expectedTotal, req.currencySymbol, bn),
                formatCurrency(bs.collectedTotal, req.currencySymbol, bn),
                formatCurrency(bs.outstandingTotal, req.currencySymbol, bn),
                "${num(bs.collectionPercent, bn)}%"
            )
        }
        val totalExp = summaries.sumOf { it.expectedTotal }
        val totalCol = summaries.sumOf { it.collectedTotal }
        val totalDue = summaries.sumOf { it.outstandingTotal }
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (bn) "শ্রেণি ও ব্যাচ রিপোর্ট" else "Class & Batch Report",
            subtitle = "${if (bn) "ব্যাচ" else "Batches"}: ${num(req.batches.size, bn)}  •  " +
                "${if (bn) "প্রত্যাশিত" else "Expected"}: ${formatCurrency(totalExp, req.currencySymbol, bn)}  •  " +
                "${if (bn) "আদায়" else "Collected"}: ${formatCurrency(totalCol, req.currencySymbol, bn)}  •  " +
                "${if (bn) "বকেয়া" else "Due"}: ${formatCurrency(totalDue, req.currencySymbol, bn)}",
            headers = headers,
            colWeights = weights,
            rows = rows
        )
    }

    // -------------------------------------------------------------------------
    // 10. CUSTOM DATE-RANGE REPORT
    // -------------------------------------------------------------------------
    private fun renderCustomDateRangeReport(
        doc: PdfDocument,
        req: PdfExportRequest,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?
    ) {
        val bn = req.language.isBengali
        val start = req.dateRangeStartIso.ifBlank { "0000-01-01" }
        val end = req.dateRangeEndIso.ifBlank { "9999-12-31" }
        val sMap = req.allStudents.associateBy { it.id }
        val filtered = req.payments
            .filter { !it.isReversed && it.paymentDateIso in start..end }
            .sortedByDescending { it.paymentDateIso }
        val total = filtered.sumOf { it.amount }
        val headers = if (bn) listOf("তারিখ", "শিক্ষার্থী", "বিলিং মাস", "মাধ্যম", "রসিদ", "পরিমাণ")
        else listOf("Date", "Student", "Billing Month", "Method", "Receipt", "Amount")
        val weights = listOf(0.16f, 0.24f, 0.16f, 0.13f, 0.17f, 0.14f)
        val rows = filtered.map { p ->
            listOf(
                LedgerDate.parseIso(p.paymentDateIso)?.localizedFullLabel(bn) ?: p.paymentDateIso,
                sMap[p.studentId]?.fullName ?: "—",
                LedgerDate.shortMonthYearFromKey(p.yearMonthKey, bn),
                PaymentMethod.fromKey(p.method).label(bn),
                p.receiptNumber,
                formatCurrency(p.amount, req.currencySymbol, bn)
            )
        }
        renderGenericTableReport(
            doc, fonts, logoBmp, sealBmp, bn,
            title = if (bn) "কাস্টম তারিখ-সীমা রিপোর্ট" else "Custom Date-Range Report",
            subtitle = "${start} → ${end}  •  ${if (bn) "মোট আদায়" else "Total"}: ${formatCurrency(total, req.currencySymbol, bn)}",
            headers = headers,
            colWeights = weights,
            rows = rows
        )
    }

    // -------------------------------------------------------------------------
    // Shared Branded Drawing Primitives
    // -------------------------------------------------------------------------
    private fun renderGenericTableReport(
        doc: PdfDocument,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?,
        bn: Boolean,
        title: String,
        subtitle: String,
        headers: List<String>,
        colWeights: List<Float>,
        rows: List<List<String>>
    ) {
        val rowsPerPage = 22
        val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(rowsPerPage)
        chunks.forEachIndexed { idx, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 1).create())
            val canvas = page.canvas
            drawSheetBackground(canvas)
            drawCurvedHeader(canvas, fonts, logoBmp, bn)

            var y = HEADER_H + 10f
            y = drawTitlePill(canvas, fonts, title, y) + 6f

            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.bold
                textSize = 9.5f
                color = MUTED
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subtitle, PAGE_W / 2f, y + 10f, subPaint)
            y += 22f

            drawSectionTable(
                canvas, fonts, MARGIN_X, y, PAGE_W - MARGIN_X * 2,
                title = null,
                headers = headers,
                colWeights = colWeights,
                rows = chunk,
                emptyText = if (bn) "কোনো তথ্য পাওয়া যায়নি।" else "No records found for this report."
            )

            drawCurvedFooter(canvas, fonts, logoBmp, sealBmp, idx + 1, chunks.size, bn)
            doc.finishPage(page)
        }
    }

    private fun drawSheetBackground(canvas: Canvas) {
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), Paint().apply { color = MINT_BG })
    }

    private fun drawCurvedHeader(canvas: Canvas, fonts: Fonts, logoBmp: Bitmap?, bn: Boolean) {
        // Curved emerald header with gold bottom arc (exact student_report_demo.html signature)
        val goldPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(PAGE_W.toFloat(), 0f)
            lineTo(PAGE_W.toFloat(), HEADER_H - 12f)
            quadTo(PAGE_W / 2f, HEADER_H + 14f, 0f, HEADER_H - 12f)
            close()
        }
        canvas.drawPath(goldPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })

        val greenPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(PAGE_W.toFloat(), 0f)
            lineTo(PAGE_W.toFloat(), HEADER_H - 17f)
            quadTo(PAGE_W / 2f, HEADER_H + 9f, 0f, HEADER_H - 17f)
            close()
        }
        val grad = LinearGradient(
            0f, 0f, PAGE_W.toFloat(), HEADER_H,
            intArrayOf(EMERALD_DARK, EMERALD, EMERALD_DARK),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(greenPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })

        // Left: Tution Pay circular logo
        logoBmp?.let {
            drawCircularBitmap(canvas, it, 20f, 10f, 54f, GOLD, 2f)
        }

        // Center: Tution Pay™ brand + tagline
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.brand
            textSize = 31f
            color = GOLD
            setShadowLayer(4f, 0f, 2f, Color.argb(140, 0, 0, 0))
        }
        canvas.drawText("Tution Pay™", 84f, 41f, brandPaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8.4f
            color = WHITE
        }
        val subText = if (bn) "শিক্ষার্থী পরিচালনা করুন। পেমেন্ট ট্র্যাক করুন। টিউশন বাড়ান।"
        else "Manage Students. Track Payments. Grow Your Teaching."
        canvas.drawText(subText, 86f, 56f, subPaint)

        // Right: Great Vibes tagline
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.tag
            textSize = 20f
            color = WHITE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Your Teaching,", PAGE_W - 88f, 34f, tagPaint)
        canvas.drawText("Our Priority!", PAGE_W - 88f, 54f, tagPaint)
    }

    private fun drawCurvedFooter(
        canvas: Canvas,
        fonts: Fonts,
        logoBmp: Bitmap?,
        sealBmp: Bitmap?,
        pageNo: Int,
        totalPages: Int,
        bn: Boolean
    ) {
        val topY = PAGE_H - FOOTER_H
        val goldPath = Path().apply {
            moveTo(0f, PAGE_H.toFloat())
            lineTo(0f, topY + 12f)
            quadTo(PAGE_W / 2f, topY - 12f, PAGE_W.toFloat(), topY + 12f)
            lineTo(PAGE_W.toFloat(), PAGE_H.toFloat())
            close()
        }
        canvas.drawPath(goldPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })

        val greenPath = Path().apply {
            moveTo(0f, PAGE_H.toFloat())
            lineTo(0f, topY + 17f)
            quadTo(PAGE_W / 2f, topY - 7f, PAGE_W.toFloat(), topY + 17f)
            lineTo(PAGE_W.toFloat(), PAGE_H.toFloat())
            close()
        }
        val grad = LinearGradient(
            0f, topY, PAGE_W.toFloat(), PAGE_H.toFloat(),
            intArrayOf(EMERALD_DARK, EMERALD, EMERALD_DARK),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(greenPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })

        logoBmp?.let { drawCircularBitmap(canvas, it, 20f, topY + 14f, 48f, GOLD, 1.8f) }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.footer
            textSize = 22f
            color = WHITE
        }
        canvas.drawText("Tuition Fee", 80f, topY + 38f, titlePaint)

        val mottoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.bold
            textSize = 7.6f
            color = GOLD
            letterSpacing = 0.08f
        }
        canvas.drawText("LEARN  •  TEACH  •  PAY", 81f, topY + 51f, mottoPaint)

        val pagePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 7.4f
            color = Color.argb(215, 255, 255, 255)
        }
        val pageText = if (bn) "পৃষ্ঠা ${num(pageNo, true)} / ${num(totalPages, true)}" else "Page $pageNo of $totalPages"
        canvas.drawText(pageText, 81f, topY + 63f, pagePaint)

        // Decorative report-integrity seal (right)
        sealBmp?.let { drawCircularBitmap(canvas, it, PAGE_W - 76f, topY + 9f, 56f, Color.TRANSPARENT, 0f) }
    }

    private fun drawTitlePill(canvas: Canvas, fonts: Fonts, title: String, y: Float): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.heading
            textSize = 15.5f
            color = WHITE
            textAlign = Paint.Align.CENTER
        }
        val pillW = (paint.measureText(title) + 56f).coerceIn(180f, PAGE_W - 60f)
        val pillH = 30f
        val rect = RectF((PAGE_W - pillW) / 2f, y, (PAGE_W + pillW) / 2f, y + pillH)
        canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD })
        canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        })
        canvas.drawText(title, rect.centerX(), rect.centerY() + 5.5f, paint)
        return y + pillH
    }

    private fun drawSummaryPills(
        canvas: Canvas,
        fonts: Fonts,
        y: Float,
        pills: List<Triple<String, Int, Int>>
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = 8.4f
        }
        val gap = 6f
        val widths = pills.map { paint.measureText(it.first) + 18f }
        val totalW = widths.sum() + gap * (pills.size - 1)
        var curX = (PAGE_W - totalW) / 2f
        val pillH = 19f
        pills.forEachIndexed { idx, (text, bg, fg) ->
            val pw = widths[idx]
            val rect = RectF(curX, y, curX + pw, y + pillH)
            canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
            paint.color = fg
            canvas.drawText(text, curX + 9f, rect.centerY() + 3f, paint)
            curX += pw + gap
        }
        return y + pillH
    }

    private fun drawCardShell(canvas: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, 11f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        canvas.drawRoundRect(rect, 11f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        })
    }

    private fun drawCardHeaderBar(canvas: Canvas, fonts: Fonts, x: Float, y: Float, w: Float, h: Float, title: String) {
        val path = Path().apply {
            val r = 11f
            addRoundRect(
                RectF(x, y, x + w, y + h),
                floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD })
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = 10f
            color = WHITE
        }
        drawEllipsizedText(canvas, title, x + 10f, y + h / 2f + 3.5f, w - 20f, tp)
    }

    private fun drawKvRow(
        canvas: Canvas,
        fonts: Fonts,
        x: Float,
        y: Float,
        w: Float,
        label: String,
        value: String,
        fontSize: Float
    ) {
        val labelW = w * 0.42f
        val lp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = fontSize
            color = MUTED
        }
        val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.bold
            textSize = fontSize
            color = INK
        }
        drawEllipsizedText(canvas, label, x, y, labelW - 4f, lp)
        drawEllipsizedText(canvas, value, x + labelW, y, w - labelW, vp)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DASH_LINE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(2.5f, 2f), 0f)
        }
        canvas.drawLine(x, y + 3f, x + w, y + 3f, linePaint)
    }

    private fun drawSectionTable(
        canvas: Canvas,
        fonts: Fonts,
        x: Float,
        startY: Float,
        w: Float,
        title: String?,
        headers: List<String>,
        colWeights: List<Float>,
        rows: List<List<String>>,
        emptyText: String
    ): Float {
        var y = startY
        val headerH = 22f
        val rowH = 22f
        val titleH = if (title != null) 24f else 0f
        val totalH = titleH + headerH + (if (rows.isEmpty()) 36f else rows.size * rowH)

        drawCardShell(canvas, x, y, w, totalH)
        if (title != null) {
            drawCardHeaderBar(canvas, fonts, x, y, w, titleH, title)
            y += titleH
        }

        val colWidths = colWeights.map { it * w }
        // Table column header bar
        val hdrRect = RectF(x, y, x + w, y + headerH)
        if (title == null) {
            val path = Path().apply {
                addRoundRect(hdrRect, floatArrayOf(11f, 11f, 11f, 11f, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD })
        } else {
            canvas.drawRect(hdrRect, Paint().apply { color = Color.parseColor("#E3F0E7") })
        }

        val hp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = 8.2f
            color = if (title == null) WHITE else EMERALD
        }
        var cx = x
        headers.forEachIndexed { i, h ->
            drawEllipsizedText(canvas, h, cx + 6f, y + 14.5f, colWidths[i] - 10f, hp)
            cx += colWidths[i]
        }
        y += headerH

        if (rows.isEmpty()) {
            val ep = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.body
                textSize = 9f
                color = MUTED
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(emptyText, x + w / 2f, y + 22f, ep)
            return y + 36f
        }

        val rp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8f
            color = INK
        }
        rows.forEachIndexed { rIdx, row ->
            if (rIdx % 2 == 1) {
                canvas.drawRect(x + 1f, y, x + w - 1f, y + rowH, Paint().apply { color = Color.parseColor("#F4FAF6") })
            }
            var rx = x
            row.forEachIndexed { cIdx, cell ->
                drawEllipsizedText(canvas, cell, rx + 6f, y + 14.5f, colWidths[cIdx] - 10f, rp)
                rx += colWidths[cIdx]
            }
            if (rIdx < rows.lastIndex) {
                canvas.drawLine(x + 4f, y + rowH, x + w - 4f, y + rowH, Paint().apply {
                    color = DASH_LINE; strokeWidth = 0.6f
                })
            }
            y += rowH
        }
        return y
    }

    private fun drawCircularAvatar(
        canvas: Canvas,
        fonts: Fonts,
        x: Float,
        y: Float,
        size: Float,
        name: String,
        bmp: Bitmap?,
        borderColor: Int,
        borderWidth: Float
    ) {
        if (bmp != null) {
            drawCircularBitmap(canvas, bmp, x, y, size, borderColor, borderWidth)
            return
        }
        val (bg, fg) = AVATAR_PALETTE[abs(name.hashCode()) % AVATAR_PALETTE.size]
        val cx = x + size / 2f
        val cy = y + size / 2f
        canvas.drawCircle(cx, cy, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        val initials = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.let { parts ->
            when {
                parts.isEmpty() -> "TP"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts.first().first()}${parts.last().first()}".uppercase()
            }
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.extraBold
            textSize = size * 0.34f
            color = fg
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(initials, cx, cy + size * 0.12f, tp)
        if (borderWidth > 0f) {
            canvas.drawCircle(cx, cy, size / 2f - borderWidth / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor; style = Paint.Style.STROKE; strokeWidth = borderWidth
            })
        }
    }

    private fun drawCircularBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        x: Float,
        y: Float,
        size: Float,
        borderColor: Int,
        borderWidth: Float
    ) {
        val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val scale = maxOf(size / bmp.width.toFloat(), size / bmp.height.toFloat())
        val dx = x + (size - bmp.width * scale) / 2f
        val dy = y + (size - bmp.height * scale) / 2f
        val m = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        shader.setLocalMatrix(m)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        val r = size / 2f
        canvas.drawCircle(x + r, y + r, r, paint)
        if (borderWidth > 0f && borderColor != Color.TRANSPARENT) {
            canvas.drawCircle(x + r, y + r, r - borderWidth / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor; style = Paint.Style.STROKE; strokeWidth = borderWidth
            })
        }
    }

    private fun drawEmptyMessageCard(canvas: Canvas, fonts: Fonts, x: Float, y: Float, w: Float, message: String) {
        drawCardShell(canvas, x, y, w, 64f)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.bold
            textSize = 11f
            color = MUTED
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(message, x + w / 2f, y + 36f, tp)
    }

    private fun drawEllipsizedText(canvas: Canvas, text: String, x: Float, baselineY: Float, maxW: Float, paint: TextPaint) {
        if (maxW <= 0f) return
        val ellipsized = android.text.TextUtils.ellipsize(text, paint, maxW, android.text.TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsized, x, baselineY, paint)
    }

    private fun statusColor(status: PaymentStatus): Int = when (status) {
        PaymentStatus.PAID, PaymentStatus.ADVANCE_PAID, PaymentStatus.WAIVED -> PAID_BG
        PaymentStatus.PARTIAL -> PARTIAL_BG
        PaymentStatus.UNPAID, PaymentStatus.OVERDUE -> DUE_BG
        PaymentStatus.UPCOMING -> UPCOMING_BG
        PaymentStatus.INACTIVE -> INACTIVE_BG
    }

    private fun num(value: Int, bengali: Boolean): String =
        if (bengali) LedgerDate.toBengaliDigits(value.toString()) else value.toString()
}
