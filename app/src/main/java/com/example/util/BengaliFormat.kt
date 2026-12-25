package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode

object BengaliFormat {

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    const val MAX_AMOUNT_PAISA: Long = 999_999_999_99L // ৳ 99,99,99,999.99

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatCount(count: Int): String = toBengaliDigits(count.toString())

    /**
     * Formats paisa amount using Bangladeshi lakh/crore comma grouping and Bengali digits.
     * Examples: 0 -> "৳ ০", 150000 -> "৳ ১,৫০০", 123456750 -> "৳ ১২,৩৪,৫৬৭.৫০".
     */
    fun formatTaka(amountPaisa: Long, includeSymbol: Boolean = true): String {
        val isNegative = amountPaisa < 0
        val absPaisa = kotlin.math.abs(amountPaisa)
        val takaPart = absPaisa / 100
        val paisaPart = absPaisa % 100

        val groupedTaka = formatBangladeshiGrouping(takaPart)
        val numberStr = if (paisaPart == 0L) {
            groupedTaka
        } else {
            val decimalStr = paisaPart.toString().padStart(2, '0')
            "$groupedTaka.$decimalStr"
        }

        val bengaliNumber = toBengaliDigits(numberStr)
        val sign = if (isNegative) "-" else ""
        return if (includeSymbol) {
            "${sign}৳ $bengaliNumber"
        } else {
            "$sign$bengaliNumber"
        }
    }

    fun formatPaisaForEdit(amountPaisa: Long): String {
        if (amountPaisa <= 0L) return ""
        val takaPart = amountPaisa / 100
        val paisaPart = amountPaisa % 100
        val raw = if (paisaPart == 0L) {
            takaPart.toString()
        } else {
            "$takaPart.${paisaPart.toString().padStart(2, '0').trimEnd('0')}"
        }
        return toBengaliDigits(raw)
    }

    /**
     * Parses user-entered Taka string (supports both Bengali ০-৯ and English 0-9 digits).
     * Returns null if input cannot be parsed as a valid non-negative monetary amount.
     */
    fun parseTakaToPaisa(raw: String): Long? {
        val normalized = toEnglishDigits(raw)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()

        if (normalized.isEmpty()) return null
        if (normalized.startsWith("-")) return -1L // Caller distinguishes negative vs invalid format

        val validPattern = Regex("""^\d+(\.\d{1,2})?$""")
        if (!validPattern.matches(normalized)) return null

        return try {
            val decimal = BigDecimal(normalized)
            val paisa = decimal.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
            paisa.longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun normalizePhoneDigits(raw: String): String {
        val english = toEnglishDigits(raw)
        return buildString {
            for (ch in english) {
                if (ch.isDigit() || ch == '+') append(ch)
            }
        }
    }

    fun displayPhone(raw: String): String = toBengaliDigits(raw.trim())

    fun isValidPhone(raw: String): Boolean {
        val digitsOnly = toEnglishDigits(raw).count { it.isDigit() }
        return digitsOnly in 6..15
    }

    fun firstLetterAvatar(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "ক"
        return trimmed.substring(0, trimmed.offsetByCodePoints(0, 1))
    }

    private fun formatBangladeshiGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s

        val lastThree = s.substring(s.length - 3)
        val remaining = s.substring(0, s.length - 3)

        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }
}
