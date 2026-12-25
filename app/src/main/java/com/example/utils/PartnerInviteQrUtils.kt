package com.example.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

object PartnerInviteQrUtils {

    private const val PAYLOAD_PREFIX = "ASWAQI_INVITE"
    private val INVISIBLE_MARKS_REGEX = Regex("[\u200B-\u200F\u061C\uFEFF]")
    private val CODE_PATTERN = Regex("(ASW-[A-Z0-9]{6,12})")
    private val PIN_PATTERN = Regex("(?<!\\d)(\\d{4})(?!\\d)")

    fun normalizeCode(raw: String): String {
        val cleaned = raw
            .replace(INVISIBLE_MARKS_REGEX, "")
            .replace('–', '-')
            .replace('—', '-')
            .replace('−', '-')
            .trim()
        return NumberInputUtils.normalizeDigits(cleaned).uppercase()
    }

    fun normalizePin(raw: String): String {
        val cleaned = raw
            .replace(INVISIBLE_MARKS_REGEX, "")
            .replace(Regex("\\s+"), "")
            .trim()
        return NumberInputUtils.normalizeDigits(cleaned)
    }

    fun encodeInvitePayload(code: String, pin: String): String {
        val cleanCode = normalizeCode(code)
        val cleanPin = normalizePin(pin)
        return "$PAYLOAD_PREFIX|$cleanCode|$cleanPin"
    }

    fun parseInvitePayload(raw: String): Pair<String, String>? {
        val cleaned = raw
            .replace(INVISIBLE_MARKS_REGEX, "")
            .replace('–', '-')
            .replace('—', '-')
            .replace('−', '-')
            .trim()
        if (cleaned.isEmpty()) return null

        val normalized = NumberInputUtils.normalizeDigits(cleaned)

        // Format 1: ASWAQI_INVITE|ASW-XXXXXXXX|4829
        if (normalized.uppercase().startsWith("$PAYLOAD_PREFIX|")) {
            val parts = normalized.split("|")
            if (parts.size >= 3) {
                val code = normalizeCode(parts[1])
                val pin = normalizePin(parts[2])
                if (code.length >= 6 && pin.length == 4 && pin.all { it in '0'..'9' }) {
                    return code to pin
                }
            }
        }

        // Format 2: URI style aswaqi://invite?code=ASW-XXXXXXXX&pin=4829
        if (normalized.lowercase().startsWith("aswaqi://invite")) {
            val query = normalized.substringAfter("?", "")
            val params = query.split("&")
                .mapNotNull { entry ->
                    val idx = entry.indexOf('=')
                    if (idx <= 0) null
                    else entry.substring(0, idx).lowercase() to entry.substring(idx + 1)
                }
                .toMap()
            val code = normalizeCode(params["code"].orEmpty())
            val pin = normalizePin(params["pin"].orEmpty())
            if (code.length >= 6 && pin.length == 4 && pin.all { it in '0'..'9' }) {
                return code to pin
            }
        }

        // Format 3: Copied share text containing ASW-XXXXXXXX and a 4-digit PIN
        val upper = normalized.uppercase()
        val matchedCode = CODE_PATTERN.find(upper)?.groupValues?.getOrNull(1)
        val matchedPin = if (matchedCode != null) {
            val afterCode = normalized.replace(matchedCode, " ", ignoreCase = true)
            PIN_PATTERN.find(afterCode)?.groupValues?.getOrNull(1)
        } else {
            null
        }
        if (matchedCode != null && matchedPin != null) {
            return matchedCode to matchedPin
        }

        return null
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M)
                put(EncodeHintType.MARGIN, 2)
            }
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }
}
