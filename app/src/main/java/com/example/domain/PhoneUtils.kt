package com.example.domain

/**
 * Normalizes, formats, and validates student & tutor phone numbers with Bangladesh (+880) support.
 * Handles local inputs (017XXXXXXXX), international inputs (+88017XXXXXXXX / 88017XXXXXXXX),
 * and gracefully allows empty strings for legacy profiles without inventing fake numbers.
 */
object PhoneUtils {

    private val NON_DIGIT_OR_PLUS = Regex("[^0-9+]")
    private val BD_LOCAL_REGEX = Regex("^01[3-9][0-9]{8}$")
    private val INTL_GENERIC_REGEX = Regex("^\\+[1-9][0-9]{7,14}$")

    /**
     * Strips formatting characters and normalizes Bangladesh numbers into canonical `+8801XXXXXXXXX` form.
     */
    fun normalize(raw: String): String {
        val cleaned = raw.trim().replace(NON_DIGIT_OR_PLUS, "")
        if (cleaned.isEmpty()) return ""
        val digitsOnly = cleaned.filter { it.isDigit() }
        return when {
            cleaned.startsWith("+8801") && digitsOnly.length == 13 -> "+$digitsOnly"
            cleaned.startsWith("8801") && digitsOnly.length == 13 -> "+$digitsOnly"
            cleaned.startsWith("01") && digitsOnly.length == 11 -> "+88$digitsOnly"
            cleaned.startsWith("1") && digitsOnly.length == 10 && cleaned[1] in '3'..'9' -> "+880$digitsOnly"
            cleaned.startsWith("+") -> "+$digitsOnly"
            else -> cleaned
        }
    }

    /**
     * Validates a phone number for required registration flows.
     * Supports Bangladesh mobile numbers (013–019, 11 digits local or +880 1X-XXXXXXXX)
     * as well as valid E.164 international numbers (+<country><digits>).
     */
    fun isValid(raw: String): Boolean {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return false
        return when {
            normalized.startsWith("+880") -> {
                val local = "0" + normalized.removePrefix("+880")
                BD_LOCAL_REGEX.matches(local)
            }
            normalized.startsWith("01") -> BD_LOCAL_REGEX.matches(normalized)
            else -> INTL_GENERIC_REGEX.matches(normalized)
        }
    }

    /**
     * Formats stored or typed phone numbers for clean display (e.g., `+880 1701-234567`).
     * Returns empty string when blank so callers can show an explicit "Not provided" fallback.
     */
    fun formatDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val normalized = normalize(trimmed)
        if (normalized.startsWith("+880") && normalized.length == 14) {
            val sub = normalized.removePrefix("+880") // 10 digits: 1701234567
            return "+880 ${sub.substring(0, 4)}-${sub.substring(4)}"
        }
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.startsWith("01") && digitsOnly.length == 11) {
            return "${digitsOnly.substring(0, 5)} ${digitsOnly.substring(5)}"
        }
        return normalized
    }

    /**
     * Normalizes partial text entered after a fixed `+880` prefix chip in the UI.
     */
    fun formatWithBdPrefix(rawInput: String): String {
        val digits = rawInput.filter { it.isDigit() }
        val withoutCountry = when {
            digits.startsWith("880") -> digits.removePrefix("880")
            digits.startsWith("0") -> digits.removePrefix("0")
            else -> digits
        }.take(10)
        return if (withoutCountry.isEmpty()) "" else "+880$withoutCountry"
    }
}
