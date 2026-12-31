package com.tutionpay.domain

import java.util.Calendar
import java.util.Locale

/**
 * Pure-Kotlin Gregorian date represented as days since Unix epoch (1970-01-01 = 0).
 * Compatible with Android API 24+ without requiring core library desugaring.
 */
data class LedgerDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<LedgerDate> {

    val epochDay: Long by lazy { toEpochDay(year, month, day) }

    /** ISO-8601 day of week: 1 = Monday .. 7 = Sunday. */
    val isoDayOfWeek: Int
        get() {
            val dow = ((epochDay + 3) % 7 + 7) % 7
            return dow.toInt() + 1
        }

    val yearMonthKey: Int get() = year * 100 + month

    fun plusDays(days: Long): LedgerDate = fromEpochDay(epochDay + days)

    fun minusDays(days: Long): LedgerDate = fromEpochDay(epochDay - days)

    fun plusMonths(delta: Int): LedgerDate {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val clampedDay = day.coerceAtMost(daysInMonth(newYear, newMonth))
        return LedgerDate(newYear, newMonth, clampedDay)
    }

    fun startOfMonth(): LedgerDate = LedgerDate(year, month, 1)

    fun endOfMonth(): LedgerDate = LedgerDate(year, month, daysInMonth(year, month))

    fun shortLabel(): String = "$day ${monthShortName(month)}"

    fun fullLabel(): String = "$day ${monthShortName(month)}, $year"

    fun numericLabel(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun monthYearLabel(): String = "${monthFullName(month)} $year"

    fun shortMonthYearLabel(): String = "${monthShortName(month)} $year"

    fun localizedFullLabel(bengali: Boolean): String = if (bengali) {
        "${toBengaliDigits(day.toString())} ${monthFullNameBn(month)}, ${toBengaliDigits(year.toString())}"
    } else {
        fullLabel()
    }

    fun localizedMonthYear(bengali: Boolean): String = if (bengali) {
        "${monthFullNameBn(month)} ${toBengaliDigits(year.toString())}"
    } else {
        monthYearLabel()
    }

    override fun compareTo(other: LedgerDate): Int = epochDay.compareTo(other.epochDay)

    companion object {
        fun today(): LedgerDate {
            val cal = Calendar.getInstance()
            return LedgerDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun toEpochDay(year: Int, month: Int, day: Int): Long {
            val y = year.toLong() - if (month <= 2) 1L else 0L
            val era = if (y >= 0) y / 400 else (y - 399) / 400
            val yoe = y - era * 400
            val m = month.toLong()
            val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097 + doe - 719468
        }

        fun fromEpochDay(epochDay: Long): LedgerDate {
            val z = epochDay + 719468
            val era = if (z >= 0) z / 146097 else (z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            var y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = mp + if (mp < 10) 3 else -9
            if (m <= 2) y += 1
            return LedgerDate(y.toInt(), m.toInt(), d.toInt())
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }

        fun monthShortName(month: Int): String = when (month) {
            1 -> "Jan"; 2 -> "Feb"; 3 -> "Mar"; 4 -> "Apr"
            5 -> "May"; 6 -> "Jun"; 7 -> "Jul"; 8 -> "Aug"
            9 -> "Sep"; 10 -> "Oct"; 11 -> "Nov"; 12 -> "Dec"
            else -> ""
        }

        fun monthFullName(month: Int): String = when (month) {
            1 -> "January"; 2 -> "February"; 3 -> "March"; 4 -> "April"
            5 -> "May"; 6 -> "June"; 7 -> "July"; 8 -> "August"
            9 -> "September"; 10 -> "October"; 11 -> "November"; 12 -> "December"
            else -> ""
        }

        fun monthNameOnly(month: Int, bengali: Boolean): String =
            if (bengali) monthFullNameBn(month) else monthFullName(month)

        fun monthFullNameBn(month: Int): String = when (month) {
            1 -> "জানুয়ারি"; 2 -> "ফেব্রুয়ারি"; 3 -> "মার্চ"; 4 -> "এপ্রিল"
            5 -> "মে"; 6 -> "জুন"; 7 -> "জুলাই"; 8 -> "আগস্ট"
            9 -> "সেপ্টেম্বর"; 10 -> "অক্টোবর"; 11 -> "নভেম্বর"; 12 -> "ডিসেম্বর"
            else -> ""
        }

        fun dayOfWeekShort(isoDay: Int, bengali: Boolean = false): String = if (bengali) {
            when (isoDay) {
                1 -> "সোম"; 2 -> "মঙ্গল"; 3 -> "বুধ"; 4 -> "বৃহঃ"
                5 -> "শুক্র"; 6 -> "শনি"; 7 -> "রবি"; else -> ""
            }
        } else {
            when (isoDay) {
                1 -> "Mon"; 2 -> "Tue"; 3 -> "Wed"; 4 -> "Thu"
                5 -> "Fri"; 6 -> "Sat"; 7 -> "Sun"; else -> ""
            }
        }

        fun fromYearMonthKey(key: Int): Pair<Int, Int> = (key / 100) to (key % 100)

        fun monthYearFromKey(key: Int, bengali: Boolean = false): String {
            val (y, m) = fromYearMonthKey(key)
            return if (bengali) "${monthFullNameBn(m)} ${toBengaliDigits(y.toString())}"
            else "${monthFullName(m)} $y"
        }

        fun shortMonthYearFromKey(key: Int, bengali: Boolean = false): String {
            val (y, m) = fromYearMonthKey(key)
            return if (bengali) "${monthFullNameBn(m).take(4)} ${toBengaliDigits(y.toString().takeLast(2))}"
            else "${monthShortName(m)} ${y % 100}"
        }

        fun nextMonthKey(key: Int, delta: Int = 1): Int {
            val (y, m) = fromYearMonthKey(key)
            return LedgerDate(y, m, 1).plusMonths(delta).yearMonthKey
        }

        fun parseIso(value: String): LedgerDate? {
            val parts = value.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val d = parts[2].toIntOrNull()?.takeIf { it in 1..daysInMonth(y, m) } ?: return null
            return LedgerDate(y, m, d)
        }

        fun toBengaliDigits(input: String): String = buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(('০'.code + (ch - '0')).toChar()) else append(ch)
            }
        }
    }
}
