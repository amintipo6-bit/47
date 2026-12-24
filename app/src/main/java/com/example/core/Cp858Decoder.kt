package com.example.core

import java.nio.charset.Charset
import java.nio.charset.UnsupportedCharsetException
import java.util.Locale

/**
 * Decodes raw Korg SET bytes using IBM Code Page 858 (Cp858).
 * Attempts the platform Charset first and falls back to an embedded,
 * spec-accurate 256-entry Cp858 lookup table so Android devices
 * missing ICU Cp858 still decode every byte identically (0xD5 -> '€').
 */
object Cp858Decoder {

    private const val CHARSET_NAME = "Cp858"

    private val HIGH_TABLE = charArrayOf(
        '\u00C7', '\u00FC', '\u00E9', '\u00E2', '\u00E4', '\u00E0', '\u00E5', '\u00E7',
        '\u00EA', '\u00EB', '\u00E8', '\u00EF', '\u00EE', '\u00EC', '\u00C4', '\u00C5',
        '\u00C9', '\u00E6', '\u00C6', '\u00F4', '\u00F6', '\u00F2', '\u00FB', '\u00F9',
        '\u00FF', '\u00D6', '\u00DC', '\u00F8', '\u00A3', '\u00D8', '\u00D7', '\u0192',
        '\u00E1', '\u00ED', '\u00F3', '\u00FA', '\u00F1', '\u00D1', '\u00AA', '\u00BA',
        '\u00BF', '\u00AE', '\u00AC', '\u00BD', '\u00BC', '\u00A1', '\u00AB', '\u00BB',
        '\u2591', '\u2592', '\u2593', '\u2502', '\u2524', '\u00C1', '\u00C2', '\u00C0',
        '\u00A9', '\u2563', '\u2551', '\u2557', '\u255D', '\u00A2', '\u00A5', '\u2510',
        '\u2514', '\u2534', '\u252C', '\u251C', '\u2500', '\u253C', '\u00E3', '\u00C3',
        '\u255A', '\u2554', '\u2569', '\u2566', '\u2560', '\u2550', '\u256C', '\u00A4',
        '\u00F0', '\u00D0', '\u00CA', '\u00CB', '\u00C8', '\u20AC', '\u00CD', '\u00CE',
        '\u00CF', '\u2518', '\u250C', '\u2588', '\u2584', '\u00A6', '\u00CC', '\u2580',
        '\u00D3', '\u00DF', '\u00D4', '\u00D2', '\u00F5', '\u00D5', '\u00B5', '\u00FE',
        '\u00DE', '\u00DA', '\u00DB', '\u00D9', '\u00FD', '\u00DD', '\u00AF', '\u00B4',
        '\u00AD', '\u00B1', '\u2017', '\u00BE', '\u00B6', '\u00A7', '\u00F7', '\u00B8',
        '\u00B0', '\u00A8', '\u00B7', '\u00B9', '\u00B3', '\u00B2', '\u25A0', '\u00A0',
    )

    @Volatile
    private var cachedCharset: Charset? = null

    @Volatile
    private var charsetChecked: Boolean = false

    fun decode(data: ByteArray?): String {
        if (data == null || data.isEmpty()) return ""
        return decode(data, 0, data.size)
    }

    fun decode(data: ByteArray?, offset: Int, length: Int): String {
        if (data == null || length <= 0 || offset < 0 || offset >= data.size) return ""
        val safeLen = minOf(length, data.size - offset)
        val cp858 = resolvePlatformCharset()
        return if (cp858 != null) {
            String(data, offset, safeLen, cp858)
        } else {
            decodeWithTable(data, offset, safeLen)
        }
    }

    fun decodeWithTable(data: ByteArray, offset: Int, length: Int): String {
        val safeLen = minOf(length, data.size - offset)
        val out = CharArray(safeLen)
        for (i in 0 until safeLen) {
            val b = data[offset + i].toInt() and 0xFF
            out[i] = if (b < 0x80) b.toChar() else HIGH_TABLE[b - 0x80]
        }
        return String(out)
    }

    fun encodeWithTable(text: String?): ByteArray {
        if (text.isNullOrEmpty()) return ByteArray(0)
        val out = ByteArray(text.length)
        for (i in text.indices) {
            val ch = text[i]
            if (ch.code < 0x80) {
                out[i] = ch.code.toByte()
            } else {
                var mapped = '?'.code
                for (j in HIGH_TABLE.indices) {
                    if (HIGH_TABLE[j] == ch) {
                        mapped = j + 0x80
                        break
                    }
                }
                out[i] = mapped.toByte()
            }
        }
        return out
    }

    fun toPrintablePreview(data: ByteArray?, maxChars: Int): String {
        if (data == null || data.isEmpty() || maxChars <= 0) return ""
        val len = minOf(data.size, maxChars)
        val sb = StringBuilder(len)
        for (i in 0 until len) {
            val b = data[i].toInt() and 0xFF
            when {
                b == 0x09 || b == 0x0A || b == 0x0D -> sb.append(b.toChar())
                b < 0x20 || b == 0x7F -> sb.append('.')
                b < 0x80 -> sb.append(b.toChar())
                else -> sb.append(HIGH_TABLE[b - 0x80])
            }
        }
        return sb.toString()
    }

    fun toHexDump(data: ByteArray?, maxBytes: Int, bytesPerRow: Int = 8): String {
        if (data == null || data.isEmpty() || maxBytes <= 0 || bytesPerRow <= 0) return ""
        val len = minOf(data.size, maxBytes)
        val sb = StringBuilder(len * 5)
        var offset = 0
        while (offset < len) {
            if (offset > 0) sb.append('\n')
            sb.append(String.format(Locale.US, "%04X  ", offset))
            val rowEnd = minOf(offset + bytesPerRow, len)
            for (i in offset until offset + bytesPerRow) {
                if (i < rowEnd) {
                    sb.append(String.format(Locale.US, "%02X ", data[i].toInt() and 0xFF))
                } else {
                    sb.append("   ")
                }
            }
            sb.append(' ')
            for (i in offset until rowEnd) {
                val b = data[i].toInt() and 0xFF
                sb.append(
                    when {
                        b < 0x20 || b == 0x7F -> '.'
                        b < 0x80 -> b.toChar()
                        else -> HIGH_TABLE[b - 0x80]
                    }
                )
            }
            offset += bytesPerRow
        }
        return sb.toString()
    }

    fun isPlatformCharsetAvailable(): Boolean = resolvePlatformCharset() != null

    private fun resolvePlatformCharset(): Charset? {
        if (!charsetChecked) {
            synchronized(this) {
                if (!charsetChecked) {
                    cachedCharset = try {
                        Charset.forName(CHARSET_NAME)
                    } catch (_: UnsupportedCharsetException) {
                        null
                    }
                    charsetChecked = true
                }
            }
        }
        return cachedCharset
    }
}
