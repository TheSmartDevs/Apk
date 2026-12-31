package com.example.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import com.example.R
import java.io.File

/**
 * Vector art, wave backgrounds, official seal, illustrated fallback avatars, and icons
 * replicated with exact coordinates from the approved Tutor Pay A4 HTML template (1055 × 1491).
 */
internal object PdfTemplateArt {

    const val REF_W = 1055f
    const val REF_H = 1491f

    val EMERALD_DARK = Color.parseColor("#0a3b22")
    val EMERALD_MID = Color.parseColor("#0f5a35")
    val EMERALD_PRIMARY = Color.parseColor("#0b4a2c")
    val EMERALD_LINE = Color.parseColor("#14693f")
    val EMERALD_BRIGHT = Color.parseColor("#1f8f4f")
    val EMERALD_CHECK = Color.parseColor("#1f9d4d")
    val EMERALD_TEXT = Color.parseColor("#1c8a3d")
    val EMERALD_DEEP_CHECK = Color.parseColor("#0b6b30")
    val EMERALD_BORDER = Color.parseColor("#2f8c5c")
    val TABLE_BORDER = Color.parseColor("#7fc79b")
    val TABLE_BG = Color.parseColor("#f2fbf4")
    val PILL_GREEN_LIGHT = Color.parseColor("#d6f0de")
    val PILL_GREEN_CARD = Color.parseColor("#cdeed6")
    val PILL_STATUS_GREEN = Color.parseColor("#c6eecf")

    val STUDENT_NAVY = Color.parseColor("#10265e")
    val STUDENT_BORDER = Color.parseColor("#2a3f8f")
    val STUDENT_PILL = Color.parseColor("#cfe1fa")

    val GOLD_WAVE = Color.parseColor("#e8b11e")
    val GOLD_TEXT = Color.parseColor("#f0b429")
    val GOLD_FOOTER_TEXT = Color.parseColor("#e0a21b")
    val GOLD_DARK = Color.parseColor("#c8860a")
    val GOLD_RIBBON = Color.parseColor("#d49a12")
    val GOLD_STROKE = Color.parseColor("#b9770e")

    val ORANGE_PROGRESS = Color.parseColor("#f08a24")
    val RED_ABSENT = Color.parseColor("#d62828")
    val RED_CLOCK = Color.parseColor("#e02020")
    val BLUE_CAL = Color.parseColor("#2f4fbf")
    val BLUE_GEAR = Color.parseColor("#1f6fd0")
    val PURPLE_CYCLE = Color.parseColor("#7a3fd0")
    val STRIPE_GRAY = Color.parseColor("#efefef")
    val DIVIDER_GRAY = Color.parseColor("#bbbbbb")
    val CARD_DIVIDER = Color.parseColor("#cccccc")
    val INK = Color.parseColor("#111111")

    const val FOOTER_TECH_LINE_1 = "Powered by Tutor Pay Technology"
    const val FOOTER_TECH_LINE_2 = "A360 Development Team"

    fun drawTopWave(c: Canvas, compact: Boolean = false) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val scaleY = if (compact) 0.62f else 1f
        c.save()
        c.scale(1f, scaleY)

        fill.shader = LinearGradient(
            0f, 0f, REF_W, 0f,
            intArrayOf(EMERALD_DARK, EMERALD_MID, EMERALD_PRIMARY),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        val greenWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(1055f, 0f)
            lineTo(1055f, 127f)
            cubicTo(1000f, 160f, 940f, 178f, 880f, 173f)
            cubicTo(800f, 167f, 740f, 150f, 650f, 139f)
            cubicTo(560f, 130f, 480f, 130f, 400f, 140f)
            cubicTo(320f, 150f, 250f, 152f, 190f, 150f)
            cubicTo(120f, 148f, 60f, 130f, 0f, 105f)
            close()
        }
        c.drawPath(greenWave, fill)

        fill.shader = null
        fill.color = GOLD_WAVE
        val goldWave = Path().apply {
            moveTo(0f, 105f)
            cubicTo(60f, 130f, 120f, 148f, 190f, 150f)
            cubicTo(250f, 152f, 320f, 150f, 400f, 140f)
            cubicTo(480f, 130f, 560f, 130f, 650f, 139f)
            cubicTo(740f, 150f, 800f, 167f, 880f, 173f)
            cubicTo(940f, 178f, 1000f, 160f, 1055f, 127f)
            lineTo(1055f, 143f)
            cubicTo(1000f, 172f, 940f, 190f, 880f, 187f)
            cubicTo(800f, 181f, 740f, 164f, 650f, 153f)
            cubicTo(560f, 144f, 480f, 144f, 400f, 154f)
            cubicTo(320f, 164f, 250f, 168f, 190f, 166f)
            cubicTo(110f, 164f, 50f, 148f, 0f, 125f)
            close()
        }
        c.drawPath(goldWave, fill)
        c.restore()
    }

    fun drawBottomWave(c: Canvas) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save()
        c.translate(0f, 1290f)

        fill.color = GOLD_WAVE
        val goldWave = Path().apply {
            moveTo(0f, 105f)
            cubicTo(80f, 135f, 160f, 138f, 320f, 140f)
            cubicTo(480f, 146f, 560f, 150f, 640f, 152f)
            cubicTo(740f, 150f, 800f, 135f, 880f, 118f)
            cubicTo(940f, 102f, 1000f, 100f, 1055f, 100f)
            lineTo(1055f, 201f)
            lineTo(0f, 201f)
            close()
        }
        c.drawPath(goldWave, fill)

        fill.shader = LinearGradient(
            0f, 0f, REF_W, 0f,
            intArrayOf(EMERALD_DARK, EMERALD_MID, EMERALD_PRIMARY),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        val greenWave = Path().apply {
            moveTo(0f, 118f)
            cubicTo(80f, 148f, 160f, 151f, 320f, 153f)
            cubicTo(480f, 159f, 560f, 163f, 640f, 165f)
            cubicTo(740f, 163f, 800f, 148f, 880f, 131f)
            cubicTo(940f, 115f, 1000f, 113f, 1055f, 113f)
            lineTo(1055f, 201f)
            lineTo(0f, 201f)
            close()
        }
        c.drawPath(greenWave, fill)
        c.restore()
    }

    fun drawTpLogo(c: Canvas, logoBitmap: Bitmap?, x: Float, y: Float, w: Float, h: Float, darkBackdrop: Boolean) {
        if (logoBitmap != null && darkBackdrop) {
            val dest = RectF(x, y, x + w, y + h)
            c.save()
            val clip = Path().apply { addRoundRect(dest, 20f, 20f, Path.Direction.CW) }
            c.clipPath(clip)
            c.drawBitmap(logoBitmap, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            c.restore()
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
                color = GOLD_WAVE
            }
            c.drawRoundRect(dest, 20f, 20f, rim)
            return
        }

        // Crisp vector TP emblem matching the approved HTML SVG logo (perfect on white footer wave too!)
        c.save()
        c.translate(x, y)
        c.scale(w / 127f, h / 105f)

        val goldGrad = LinearGradient(0f, 0f, 127f, 105f, Color.parseColor("#f7d25a"), GOLD_DARK, Shader.TileMode.CLAMP)
        val strokeGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            shader = goldGrad
        }
        c.save()
        c.rotate(-8f, 63f, 62f)
        c.drawOval(RectF(5f, 28f, 121f, 96f), strokeGold)
        c.restore()

        val capFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0b3d24") }
        val capStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = goldGrad
        }
        val capTop = Path().apply {
            moveTo(63f, 8f); lineTo(100f, 24f); lineTo(63f, 40f); lineTo(26f, 24f); close()
        }
        c.drawPath(capTop, capFill)
        c.drawPath(capTop, capStroke)

        val capBand = Path().apply {
            moveTo(42f, 33f); lineTo(42f, 47f)
            quadTo(63f, 59f, 84f, 47f)
            lineTo(84f, 33f); lineTo(63f, 42f); close()
        }
        c.drawPath(capBand, capFill)
        capStroke.strokeWidth = 2f
        c.drawPath(capBand, capStroke)

        val tpPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
            shader = goldGrad
        }
        c.drawText("TP", 64f, 84f, tpPaint)
        c.restore()
    }

    fun drawCapBooksLeaves(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        c.save()
        c.translate(x, y)
        c.scale(w / 235f, h / 150f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.color = Color.parseColor("#3a9d4f")
        val leftLeaf = Path().apply {
            moveTo(30f, 96f)
            cubicTo(4f, 66f, 12f, 34f, 38f, 16f)
            cubicTo(30f, 46f, 42f, 68f, 68f, 86f)
            close()
        }
        c.drawPath(leftLeaf, p)
        val rightLeaf = Path().apply {
            moveTo(200f, 96f)
            cubicTo(226f, 66f, 218f, 34f, 192f, 16f)
            cubicTo(200f, 46f, 188f, 68f, 162f, 86f)
            close()
        }
        c.drawPath(rightLeaf, p)
        p.color = Color.parseColor("#6bc36f")
        val smallLeaf = Path().apply {
            moveTo(60f, 100f)
            cubicTo(38f, 94f, 26f, 74f, 30f, 54f)
            cubicTo(48f, 62f, 60f, 78f, 60f, 100f)
            close()
        }
        c.drawPath(smallLeaf, p)

        // Books stack
        p.color = Color.parseColor("#f2f2f2")
        c.drawRoundRect(RectF(20f, 104f, 210f, 120f), 3f, 3f, p)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.parseColor("#cccccc") }
        c.drawRoundRect(RectF(20f, 104f, 210f, 120f), 3f, 3f, stroke)

        p.color = Color.parseColor("#1f6e3f")
        c.drawRoundRect(RectF(26f, 88f, 204f, 106f), 3f, 3f, p)
        p.color = Color.parseColor("#c9a36a")
        c.drawRoundRect(RectF(40f, 72f, 190f, 89f), 3f, 3f, p)
        p.color = GOLD_WAVE
        c.drawRect(26f, 95f, 204f, 98f, p)

        // Graduation cap
        p.color = Color.parseColor("#14202b")
        val capBody = Path().apply {
            moveTo(65f, 42f); lineTo(118f, 18f); lineTo(190f, 40f); lineTo(190f, 62f); lineTo(118f, 74f); lineTo(65f, 62f); close()
        }
        c.drawPath(capBody, p)
        p.color = Color.parseColor("#0c141b")
        val capBase = Path().apply {
            moveTo(92f, 60f); lineTo(92f, 46f); lineTo(118f, 57f); lineTo(146f, 47f); lineTo(146f, 61f); lineTo(118f, 74f); close()
        }
        c.drawPath(capBase, p)
        p.color = Color.parseColor("#26343f")
        val capTop = Path().apply {
            moveTo(118f, 18f); lineTo(190f, 40f); lineTo(118f, 55f); lineTo(65f, 42f); close()
        }
        c.drawPath(capTop, p)

        // Gold tassel
        stroke.color = GOLD_WAVE
        stroke.strokeWidth = 3f
        c.drawLine(190f, 40f, 190f, 72f, stroke)
        p.color = GOLD_WAVE
        c.drawRect(186f, 70f, 194f, 90f, p)
        c.restore()
    }

    /**
     * Draws circular avatar using real photo if valid, otherwise draws the crisp vector illustrated
     * Tutor (glasses + navy suit + teal bg) or Student (white shirt + navy tie + sky-blue bg) avatar.
     */
    fun drawProfileAvatar(
        c: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        photoPath: String?,
        isTutor: Boolean
    ) {
        val bgColor = if (isTutor) Color.parseColor("#9fe0d6") else Color.parseColor("#a8d4f5")
        val photo = loadSampledBitmap(photoPath, (radius * 2.5f).toInt().coerceAtLeast(160))

        c.save()
        val circle = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        c.clipPath(circle)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = bgColor
        c.drawCircle(cx, cy, radius, p)

        if (photo != null) {
            // Center-crop square photo inside circle
            val bw = photo.width.toFloat()
            val bh = photo.height.toFloat()
            val scale = maxOf((radius * 2f) / bw, (radius * 2f) / bh)
            val sw = bw * scale
            val sh = bh * scale
            val dest = RectF(cx - sw / 2f, cy - sh / 2f, cx + sw / 2f, cy + sh / 2f)
            c.drawBitmap(photo, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            photo.recycle()
        } else {
            // Exact vector illustrated fallback matching reference template (164 × 164 viewBox)
            c.save()
            c.translate(cx - radius, cy - radius)
            c.scale(radius * 2f / 164f, radius * 2f / 164f)

            val skin = Color.parseColor("#f5c9a0")
            val hair = Color.parseColor(if (isTutor) "#141414" else "#161616")
            val shirt = Color.parseColor(if (isTutor) "#14233f" else "#ffffff")
            val tie = Color.parseColor("#12315f")

            // Shoulders / jacket
            p.color = shirt
            val torso = Path().apply {
                moveTo(22f, 152f)
                quadTo(32f, 112f, 82f, 112f)
                quadTo(132f, 112f, 142f, 152f)
                lineTo(142f, 168f)
                lineTo(22f, 168f)
                close()
            }
            c.drawPath(torso, p)

            // Shirt collar
            p.color = Color.WHITE
            val collar = Path().apply {
                moveTo(68f, 112f); lineTo(96f, 112f); lineTo(90f, 128f); lineTo(74f, 128f); close()
            }
            c.drawPath(collar, p)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.parseColor("#d0d7e2") }
            c.drawPath(collar, stroke)

            // Tie
            p.color = tie
            val tiePath = Path().apply {
                moveTo(80f, 120f); lineTo(75f, 150f); lineTo(82f, 156f); lineTo(89f, 150f); lineTo(84f, 120f); close()
            }
            c.drawPath(tiePath, p)

            // Neck & face
            p.color = skin
            c.drawRect(70f, 96f, 94f, 116f, p)
            c.drawOval(RectF(53f, 38f, 111f, 106f), p)

            // Hair
            p.color = hair
            val hairPath = Path().apply {
                moveTo(52f, 66f)
                quadTo(48f, 28f, 82f, 28f)
                quadTo(116f, 28f, 112f, 66f)
                quadTo(106f, 48f, 82f, 48f)
                quadTo(58f, 48f, 52f, 66f)
                close()
            }
            c.drawPath(hairPath, p)

            // Eyes / glasses
            if (isTutor) {
                stroke.color = hair
                stroke.strokeWidth = 4f
                c.drawRoundRect(RectF(57f, 62f, 78f, 78f), 6f, 6f, stroke)
                c.drawRoundRect(RectF(86f, 62f, 107f, 78f), 6f, 6f, stroke)
                c.drawLine(78f, 69f, 86f, 69f, stroke)
                p.color = Color.parseColor("#222222")
                c.drawCircle(67.5f, 70f, 2.8f, p)
                c.drawCircle(96.5f, 70f, 2.8f, p)
            } else {
                p.color = Color.parseColor("#222222")
                c.drawCircle(70f, 72f, 3.6f, p)
                c.drawCircle(96f, 72f, 3.6f, p)
            }

            // Friendly smile
            stroke.color = Color.parseColor("#a24b3a")
            stroke.strokeWidth = 3f
            stroke.strokeCap = Paint.Cap.ROUND
            val smile = Path().apply {
                moveTo(72f, 90f)
                quadTo(82f, 98f, 92f, 90f)
            }
            c.drawPath(smile, stroke)
            c.restore()
        }
        c.restore()

        // Crisp subtle circular rim
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = if (isTutor) EMERALD_BORDER else STUDENT_BORDER
        }
        c.drawCircle(cx, cy, radius, rim)
    }

    fun drawCheckBadge(c: Canvas, cx: Float, cy: Float, r: Float, fillColor: Int = EMERALD_CHECK, borderWhite: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        c.drawCircle(cx, cy, r, p)
        if (borderWhite) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = r * 0.16f
            p.color = Color.WHITE
            c.drawCircle(cx, cy, r, p)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = r * 0.24f
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val tick = Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.03f)
            lineTo(cx - r * 0.12f, cy + r * 0.34f)
            lineTo(cx + r * 0.45f, cy - r * 0.32f)
        }
        c.drawPath(tick, stroke)
    }

    fun drawAbsentBadge(c: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED_ABSENT }
        c.drawCircle(cx, cy, r, p)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = r * 0.24f
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
        }
        val d = r * 0.34f
        c.drawLine(cx - d, cy - d, cx + d, cy + d, stroke)
        c.drawLine(cx + d, cy - d, cx - d, cy + d, stroke)
    }

    fun drawProgressClockBadge(c: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE_PROGRESS }
        c.drawCircle(cx, cy, r, p)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = r * 0.22f
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(cx, cy, cx, cy - r * 0.48f, stroke)
        c.drawLine(cx, cy, cx + r * 0.38f, cy + r * 0.18f, stroke)
    }

    fun drawDocIcon(c: Canvas, x: Float, y: Float, size: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD_PRIMARY }
        c.drawCircle(cx, cy, size * 0.49f, p)
        val s = size / 100f
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.WHITE; strokeWidth = 4f * s; strokeCap = Paint.Cap.ROUND
        }
        c.drawRoundRect(RectF(x + 31f * s, y + 22f * s, x + 69f * s, y + 74f * s), 5f * s, 5f * s, st)
        st.strokeWidth = 3.5f * s
        c.drawLine(x + 39f * s, y + 36f * s, x + 61f * s, y + 36f * s, st)
        c.drawLine(x + 39f * s, y + 46f * s, x + 61f * s, y + 46f * s, st)
        c.drawLine(x + 39f * s, y + 56f * s, x + 49f * s, y + 56f * s, st)
        val graph = Path().apply {
            moveTo(x + 52f * s, y + 70f * s)
            lineTo(x + 60f * s, y + 62f * s)
            lineTo(x + 66f * s, y + 66f * s)
            lineTo(x + 72f * s, y + 58f * s)
        }
        c.drawPath(graph, st)
    }

    fun drawCalendarIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float, fillColor: Int, outlineOnly: Boolean = false) {
        c.save()
        c.translate(x, y)
        c.scale(w / 46f, h / 48f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (outlineOnly) {
            p.color = Color.WHITE
            c.drawRoundRect(RectF(4f, 6f, 42f, 42f), 6f, 6f, p)
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = fillColor }
            c.drawRoundRect(RectF(4f, 6f, 42f, 42f), 6f, 6f, st)
            p.color = fillColor
            c.drawRoundRect(RectF(4f, 6f, 42f, 17f), 5f, 5f, p)
            for (r in 0..1) for (col in 0..2) {
                c.drawRect(10f + col * 10f, 22f + r * 9f, 16f + col * 10f, 27f + r * 9f, p)
            }
        } else {
            p.color = fillColor
            c.drawRoundRect(RectF(3f, 7f, 43f, 45f), 6f, 6f, p)
            c.drawRoundRect(RectF(11f, 2f, 15f, 11f), 2f, 2f, p)
            c.drawRoundRect(RectF(31f, 2f, 35f, 11f), 2f, 2f, p)
            p.color = Color.WHITE
            for (r in 0..1) for (col in 0..2) {
                c.drawRoundRect(RectF(8f + col * 11f, 22f + r * 10f, 15f + col * 11f, 28f + r * 10f), 1.5f, 1.5f, p)
            }
        }
        c.restore()
    }

    fun drawMoneyBagIcon(c: Canvas, x: Float, y: Float, size: Float) {
        c.save()
        c.translate(x, y)
        c.scale(size / 44f, size / 48f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = GOLD_DARK
        val top = Path().apply {
            moveTo(13f, 8f); quadTo(21f, 14f, 29f, 8f); lineTo(25f, 16f); lineTo(17f, 16f); close()
        }
        c.drawPath(top, p)
        p.color = GOLD_TEXT
        val bag = Path().apply {
            moveTo(14f, 16f); lineTo(28f, 16f)
            quadTo(40f, 26f, 38f, 38f)
            quadTo(36f, 44f, 21f, 44f)
            quadTo(6f, 44f, 4f, 38f)
            quadTo(2f, 26f, 14f, 16f); close()
        }
        c.drawPath(bag, p)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = GOLD_STROKE }
        c.drawPath(bag, st)
        val txt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8a5a05")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("$", 21f, 37f, txt)
        c.restore()
    }

    fun drawShieldIcon(c: Canvas, x: Float, y: Float, size: Float) {
        c.save()
        c.translate(x, y)
        c.scale(size / 42f, size / 46f)
        val shield = Path().apply {
            moveTo(21f, 3f); lineTo(38f, 9f); lineTo(38f, 23f)
            cubicTo(38f, 33f, 30f, 39f, 21f, 42f)
            cubicTo(12f, 39f, 4f, 33f, 4f, 23f)
            lineTo(4f, 9f); close()
        }
        c.drawPath(shield, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD_CHECK })
        c.drawPath(shield, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = EMERALD_DEEP_CHECK })
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.WHITE
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val tick = Path().apply { moveTo(12f, 22f); lineTo(18f, 28f); lineTo(29f, 16f) }
        c.drawPath(tick, st)
        c.restore()
    }

    fun drawUsersIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        c.save()
        c.translate(x, y)
        c.scale(w / 50f, h / 46f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD_CHECK }
        c.drawCircle(25f, 14f, 8f, p)
        c.drawArc(RectF(10f, 24f, 40f, 52f), 180f, 180f, true, p)
        c.drawCircle(8f, 19f, 6f, p)
        c.drawArc(RectF(-2f, 26f, 20f, 46f), 180f, 180f, true, p)
        c.drawCircle(42f, 19f, 6f, p)
        c.drawArc(RectF(30f, 26f, 52f, 46f), 180f, 180f, true, p)
        c.restore()
    }

    fun drawCycleIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int = PURPLE_CYCLE) {
        c.save()
        c.translate(x, y)
        c.scale(w / 50f, h / 46f)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 5f; strokeCap = Paint.Cap.ROUND; this.color = color
        }
        c.drawArc(RectF(10f, 8f, 40f, 38f), 195f, 130f, false, st)
        c.drawArc(RectF(10f, 8f, 40f, 38f), 15f, 130f, false, st)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val topTri = Path().apply { moveTo(38f, 6f); lineTo(38f, 20f); lineTo(24f, 20f); close() }
        val botTri = Path().apply { moveTo(8f, 42f); lineTo(8f, 28f); lineTo(22f, 28f); close() }
        c.drawPath(topTri, p)
        c.drawPath(botTri, p)
        c.restore()
    }

    fun drawRedClockIcon(c: Canvas, x: Float, y: Float, size: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        val r = size * 0.44f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED_CLOCK }
        c.drawCircle(cx, cy, r, p)
        p.color = Color.WHITE
        c.drawCircle(cx, cy, r * 0.76f, p)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = r * 0.2f; color = RED_CLOCK; strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(cx, cy, cx, cy - r * 0.48f, st)
        c.drawLine(cx, cy, cx + r * 0.38f, cy + r * 0.22f, st)
    }

    fun drawBarsIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        c.save()
        c.translate(x, y)
        c.scale(w / 44f, h / 44f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_TEXT }
        c.drawRoundRect(RectF(2f, 24f, 12f, 42f), 2f, 2f, p)
        c.drawRoundRect(RectF(17f, 12f, 27f, 42f), 2f, 2f, p)
        c.drawRoundRect(RectF(32f, 2f, 42f, 42f), 2f, 2f, p)
        c.restore()
    }

    fun drawHistoryClockIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        c.save()
        c.translate(x, y)
        c.scale(w / 40f, h / 36f)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 4f; color = EMERALD_PRIMARY; strokeCap = Paint.Cap.ROUND
        }
        c.drawCircle(20f, 17f, 14f, st)
        c.drawLine(20f, 8f, 20f, 18f, st)
        c.drawLine(20f, 18f, 27f, 22f, st)
        c.restore()
    }

    fun drawGearIcon(c: Canvas, x: Float, y: Float, size: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        val r = size * 0.36f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BLUE_GEAR }
        // 8 crisp gear teeth
        c.save()
        for (i in 0 until 8) {
            c.drawRoundRect(RectF(cx - r * 0.24f, cy - r * 1.38f, cx + r * 0.24f, cy - r * 0.72f), 1.5f, 1.5f, p)
            c.rotate(45f, cx, cy)
        }
        c.restore()
        c.drawCircle(cx, cy, r * 0.96f, p)
        p.color = Color.WHITE
        c.drawCircle(cx, cy, r * 0.42f, p)
    }

    fun drawVerifiedOfficialSeal(c: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, typeface: Typeface) {
        c.save()
        c.translate(x, y)
        c.scale(w / 155f, h / 130f)

        // Laurel wreath stems
        val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 4f; color = GOLD_DARK; strokeCap = Paint.Cap.ROUND
        }
        val leftBranch = Path().apply {
            moveTo(30f, 118f)
            cubicTo(6f, 100f, 8f, 50f, 30f, 24f)
        }
        val rightBranch = Path().apply {
            moveTo(125f, 118f)
            cubicTo(149f, 100f, 147f, 50f, 125f, 24f)
        }
        c.drawPath(leftBranch, stem)
        c.drawPath(rightBranch, stem)

        // Golden laurel leaves
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_WAVE }
        val leftLeaves = listOf(Triple(14f, 55f, -20f), Triple(12f, 80f, 0f), Triple(22f, 100f, 30f), Triple(22f, 36f, -35f))
        for ((lx, ly, rot) in leftLeaves) {
            c.save(); c.rotate(rot, lx, ly)
            c.drawOval(RectF(lx - 5.5f, ly - 9.5f, lx + 5.5f, ly + 9.5f), leafPaint)
            c.restore()
        }
        val rightLeaves = listOf(Triple(141f, 55f, 20f), Triple(143f, 80f, 0f), Triple(133f, 100f, -30f), Triple(133f, 36f, 35f))
        for ((rx, ry, rot) in rightLeaves) {
            c.save(); c.rotate(rot, rx, ry)
            c.drawOval(RectF(rx - 5.5f, ry - 9.5f, rx + 5.5f, ry + 9.5f), leafPaint)
            c.restore()
        }

        // Green official shield with metallic rim
        val shield = Path().apply {
            moveTo(77f, 6f); lineTo(118f, 22f); lineTo(118f, 60f)
            cubicTo(118f, 88f, 98f, 104f, 77f, 114f)
            cubicTo(56f, 104f, 36f, 88f, 36f, 60f)
            lineTo(36f, 22f); close()
        }
        c.drawPath(shield, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2d9a52") })
        c.drawPath(shield, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.parseColor("#c8d3cc")
        })
        val tick = Path().apply { moveTo(56f, 58f); lineTo(71f, 74f); lineTo(99f, 44f) }
        c.drawPath(tick, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 9f; color = Color.WHITE
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        })

        // Gold Verified ribbon
        val ribbon = Path().apply {
            moveTo(22f, 100f); lineTo(132f, 100f); lineTo(124f, 112f); lineTo(132f, 124f)
            lineTo(22f, 124f); lineTo(30f, 112f); close()
        }
        c.drawPath(ribbon, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_RIBBON })

        val txt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3b2a00")
            textSize = 18.5f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        c.drawText(label, 77f, 118.5f, txt)
        c.restore()
    }

    fun loadLogoBitmap(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.img_official_logo)
    }.getOrNull()

    private fun loadSampledBitmap(path: String?, targetPx: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > targetPx * 2 && bounds.outHeight / sample > targetPx * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}
