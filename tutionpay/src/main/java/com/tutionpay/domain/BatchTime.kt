package com.tutionpay.domain

/**
 * Pure API 24+ 12-hour AM/PM time parser, normalizer, comparator, and formatter for Tution Pay.
 * Ensures "7:00 PM" is NEVER confused with "7:00 AM" across batches, schedules, students,
 * notifications, and exported PDF reports.
 */
data class BatchTimeValue(
    val hour24: Int, // 0..23
    val minute: Int  // 0..59
) {
    val isPm: Boolean get() = hour24 >= 12
    val hour12: Int
        get() = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
    val totalMinutes: Int get() = hour24 * 60 + minute
    val periodLabel: String get() = if (isPm) "PM" else "AM"

    /** Always produces crisp unambiguous 12-hour AM/PM output, e.g. "7:00 PM" or "৭:০০ PM". */
    fun format(bengali: Boolean = false): String {
        val raw = "%d:%02d".format(java.util.Locale.US, hour12, minute)
        val numPart = if (bengali) LedgerDate.toBengaliDigits(raw) else raw
        return "$numPart $periodLabel"
    }

    /** Human-readable Bangla/English period hint for time-picker previews. */
    fun friendlyPeriodHint(bengali: Boolean): String = if (bengali) {
        when (hour24) {
            in 4..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
    } else {
        when (hour24) {
            in 4..11 -> "Morning"
            in 12..16 -> "Afternoon"
            in 17..20 -> "Evening"
            else -> "Night"
        }
    }

    fun formatCanonicalEn(): String = format(bengali = false)

    companion object {
        fun from12Hour(hour12: Int, minute: Int, isPm: Boolean): BatchTimeValue {
            val h12 = hour12.coerceIn(1, 12)
            val m = minute.coerceIn(0, 59)
            val h24 = when {
                isPm && h12 == 12 -> 12
                isPm -> h12 + 12
                h12 == 12 -> 0
                else -> h12
            }
            return BatchTimeValue(h24, m)
        }

        /**
         * Parses "7:00 PM", "7 PM", "07:00 AM", "19:00", "7:00pm", "৭:০০ PM", etc.
         * Returns null only when input is empty or unrecognizable.
         */
        fun parse(raw: String): BatchTimeValue? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val normalized = toAsciiDigits(trimmed)
                .replace("সকাল", " AM ")
                .replace("দুপুর", " PM ")
                .replace("বিকাল", " PM ")
                .replace("সন্ধ্যা", " PM ")
                .replace("রাত", " PM ")
                .replace(".", ":")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .uppercase(java.util.Locale.US)

            val trailingRegex = Regex("""^(\d{1,2})(?::(\d{1,2}))?\s*(AM|PM)?$""")
            val leadingRegex = Regex("""^(AM|PM)\s*(\d{1,2})(?::(\d{1,2}))?$""")

            val rawHour: Int
            val rawMin: Int
            val meridiem: String
            val tMatch = trailingRegex.matchEntire(normalized)
            val lMatch = if (tMatch == null) leadingRegex.matchEntire(normalized) else null
            when {
                tMatch != null -> {
                    rawHour = tMatch.groupValues[1].toIntOrNull() ?: return null
                    rawMin = tMatch.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
                    meridiem = tMatch.groupValues[3]
                }
                lMatch != null -> {
                    meridiem = lMatch.groupValues[1]
                    rawHour = lMatch.groupValues[2].toIntOrNull() ?: return null
                    rawMin = lMatch.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
                }
                else -> return null
            }
            if (rawMin !in 0..59) return null

            return if (meridiem.isNotEmpty()) {
                if (rawHour !in 1..12) return null
                from12Hour(rawHour, rawMin, isPm = meridiem == "PM")
            } else {
                if (rawHour !in 0..23) return null
                BatchTimeValue(rawHour, rawMin)
            }
        }

        /** Converts a stored time string into minutes from midnight for accurate AM-before-PM sorting. */
        fun sortKey(raw: String): Int = parse(raw)?.totalMinutes ?: Int.MAX_VALUE

        /** Normalizes a single time string to canonical "h:mm AM/PM" when parseable. */
        fun normalize(raw: String): String = parse(raw)?.formatCanonicalEn() ?: raw.trim()

        /** Formats a single time for UI/PDF/Notification display with unambiguous AM/PM. */
        fun display(raw: String, bengali: Boolean = false): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            return parse(trimmed)?.format(bengali) ?: trimmed
        }

        /** Formats a start/end range consistently, e.g. "5:00 PM – 7:00 PM" or "৫:০০ PM – ৭:০০ PM". */
        fun formatRange(startRaw: String, endRaw: String, bengali: Boolean = false): String {
            val s = display(startRaw, bengali)
            val e = display(endRaw, bengali)
            return when {
                s.isNotEmpty() && e.isNotEmpty() -> "$s – $e"
                s.isNotEmpty() -> s
                else -> e
            }
        }

        /** Formats an already-combined range snapshot like "5:00 PM - 7:00 PM" consistently. */
        fun displayRangeString(rangeRaw: String, bengali: Boolean = false): String {
            val trimmed = rangeRaw.trim()
            if (trimmed.isEmpty()) return ""
            val parts = trimmed.split(Regex("""\s*[–—-]\s*""")).filter { it.isNotBlank() }
            return when (parts.size) {
                2 -> formatRange(parts[0], parts[1], bengali)
                1 -> display(parts[0], bengali)
                else -> trimmed
            }
        }

        private fun toAsciiDigits(input: String): String = buildString(input.length) {
            for (ch in input) {
                val bnIdx = "০১২৩৪৫৬৭৮৯".indexOf(ch)
                append(if (bnIdx >= 0) ('0' + bnIdx) else ch)
            }
        }
    }
}
