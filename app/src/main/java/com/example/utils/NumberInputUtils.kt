package com.example.utils

object NumberInputUtils {

    /**
     * Converts Arabic-Indic ('٠'..'٩'), Extended Arabic-Indic/Persian ('۰'..'۹'),
     * and Arabic/localized decimal separators ('٫', ',') into standard ASCII digits and '.'.
     */
    fun normalizeDigits(raw: String, normalizeSeparators: Boolean = false): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                '٫', ',' -> if (normalizeSeparators) sb.append('.') else sb.append(ch)
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes Arabic/Persian numerals and validates that the entire string is ASCII digits
     * with length <= maxLength. Returns null if invalid characters are present.
     */
    fun filterIntegerInput(raw: String, maxLength: Int = 7): String? {
        val normalized = normalizeDigits(raw)
        if (normalized.length > maxLength) return null
        if (!normalized.all { it in '0'..'9' }) return null
        return normalized
    }

    /**
     * Normalizes Arabic/Persian numerals and separators ('٫', ',') into ASCII decimals
     * matching ^\d*\.?\d{0,maxDecimals}$ with length <= maxLength. Returns null if invalid.
     */
    fun filterDecimalInput(
        raw: String,
        maxLength: Int = 12,
        maxDecimals: Int = 2
    ): String? {
        val normalized = normalizeDigits(raw, normalizeSeparators = true)
        if (normalized.length > maxLength) return null
        val regex = Regex("^\\d*\\.?\\d{0,$maxDecimals}$")
        return if (regex.matches(normalized)) normalized else null
    }

    fun parseLongOrNull(raw: String): Long? {
        val normalized = normalizeDigits(raw).trim()
        if (normalized.isEmpty()) return null
        return normalized.toLongOrNull()
    }

    fun parseDoubleOrNull(raw: String): Double? {
        val normalized = normalizeDigits(raw, normalizeSeparators = true).trim()
        if (normalized.isEmpty() || normalized == ".") return null
        return normalized.toDoubleOrNull()
    }
}
