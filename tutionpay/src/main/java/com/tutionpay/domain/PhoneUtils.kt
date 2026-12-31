package com.tutionpay.domain

/**
 * Normalizes, formats, and validates teacher, academy, student, and guardian phone numbers
 * with Bangladesh (+880) support.
 */
object PhoneUtils {

    private val NON_DIGIT_OR_PLUS = Regex("[^0-9+]")
    private val BD_LOCAL_REGEX = Regex("^01[3-9][0-9]{8}$")
    private val INTL_GENERIC_REGEX = Regex("^\\+[1-9][0-9]{7,14}$")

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

    fun formatDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val normalized = normalize(trimmed)
        if (normalized.startsWith("+880") && normalized.length == 14) {
            val sub = normalized.removePrefix("+880")
            return "+880 ${sub.substring(0, 4)}-${sub.substring(4)}"
        }
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.startsWith("01") && digitsOnly.length == 11) {
            return "${digitsOnly.substring(0, 5)} ${digitsOnly.substring(5)}"
        }
        return normalized
    }

    fun formatLocalOrDisplay(raw: String): String {
        val normalized = normalize(raw)
        if (normalized.startsWith("+880") && normalized.length == 14) {
            val local = "0" + normalized.removePrefix("+880")
            return "${local.substring(0, 5)} ${local.substring(5)}"
        }
        return formatDisplay(raw)
    }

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
