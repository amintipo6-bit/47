package com.example.core

import java.io.BufferedReader
import java.io.IOException
import java.io.StringReader

/**
 * Exact legacy extraction path recovered from the supplied filereader.jar:
 * openkorg.getpw() reads five Cp858 lines and extracts line 3 from char 20
 * to the next NUL; Dictionary_Demo.getph() translates each character using
 * the original substitution dictionary.
 */
object LegacyPasswordExtractor {

    enum class ExtractionStatus {
        FOUND,
        NOT_FOUND
    }

    enum class FailureReason {
        EMPTY_FILE,
        HEADER_TOO_SHORT,
        MISSING_NUL,
        EMPTY_DECODED,
        PARSE_ERROR
    }

    data class ExtractionResult(
        val status: ExtractionStatus,
        val password: String = "",
        val offset: Int = -1,
        val linesRead: Int = 0,
        val rawEncodedSlice: String = "",
        val failureReason: FailureReason? = null
    )

    private const val HEADER_LINES_COUNT = 5
    private const val ENCODED_LINE_INDEX = 2
    private const val PASSWORD_START_OFFSET = 20
    private const val DARAG_MARKER = "darag"

    /**
     * Exact character substitution table from Dictionary_Demo.getph().
     * Unicode escapes ensure invisible/control characters (such as U+00AD soft hyphen)
     * and extended IBM858 symbols are preserved verbatim.
     */
    private val LEGACY_MAP: Map<Char, String> = mapOf(
        '\u00E2' to "A", // â
        '\u00C7' to "B", // Ç
        '\u00FC' to "C", // ü
        '\u00E5' to "D", // å
        '\u00E7' to "E", // ç
        '\u00E4' to "F", // ä
        '\u00E0' to "G", // à
        '\u00E8' to "H", // è
        '\u00EF' to "I", // ï
        '\u00EA' to "J", // ê
        '\u00EB' to "K", // ë
        '\u00C4' to "L", // Ä
        '\u00C5' to "M", // Å
        '\u00EE' to "N", // î
        '\u00EC' to "O", // ì
        '\u00C6' to "P", // Æ
        '\u00F4' to "Q", // ô
        '\u00C9' to "R", // É
        '\u00E6' to "S", // æ
        '\u00FB' to "T", // û
        '\u00F9' to "U", // ù
        '\u00F6' to "V", // ö
        '\u00F2' to "W", // ò
        '\u00DC' to "X", // Ü
        '\u00F8' to "Y", // ø
        '\u00FF' to "Z", // ÿ
        '\u00FA' to "a", // ú
        '\u00E1' to "b", // á
        '\u00ED' to "c", // í
        '\u00AA' to "d", // ª
        '\u00BA' to "e", // º
        '\u00F1' to "f", // ñ
        '\u00D1' to "g", // Ñ
        '\u00AC' to "h", // ¬
        '\u00BD' to "i", // ½
        '\u00BF' to "j", // ¿
        '\u00AE' to "k", // ®
        '\u00AB' to "l", // «
        '\u00BB' to "m", // »
        '\u00BC' to "n", // ¼
        '\u00A1' to "o", // ¡
        '\u2593' to "p", // ▓
        '\u2502' to "q", // │
        '\u2591' to "r", // ░
        '\u2592' to "s", // ▒
        '\u00C2' to "t", // Â
        '\u00C0' to "u", // À
        '\u2524' to "v", // ┤
        '\u00C1' to "w", // Á
        '\u2551' to "x", // ║
        '\u2557' to "y", // ╗
        '\u00A9' to "z", // ©
        '\u2017' to "0", // ‗
        '\u00BE' to "1", // ¾
        '\u00AD' to "2", // ­ (soft hyphen)
        '\u00B1' to "3", // ±
        '\u00F7' to "4", // ÷
        '\u00B8' to "5", // ¸
        '\u00B6' to "6", // ¶
        '\u00A7' to "7", // §
        '\u00B7' to "8", // ·
        '\u00B9' to "9", // ¹
        '\u255D' to "~", // ╝
        '\u00D2' to "!", // Ò
        '\u00E9' to "@", // é
        '\u00DF' to "#", // ß
        '\u00B5' to "$", // µ
        '\u00FE' to "%", // þ
        '\u00A3' to "^", // £
        '\u00F5' to "&", // õ
        '\u00DE' to "*", // Þ
        '\u00DB' to "(", // Û
        '\u00D9' to ")", // Ù
        '\u00D8' to "_", // Ø
        '\u00DA' to "+", // Ú
        'e' to "ا",
        'j' to "ب",
        'h' to "ت",
        'i' to "ث",
        'n' to "ج",
        'o' to "ح",
        'l' to "خ",
        'm' to "د",
        'r' to "ذ",
        's' to "ر",
        'p' to "ز",
        'q' to "س",
        'v' to "ش",
        'w' to "ص",
        't' to "ض",
        'u' to "ط",
        'z' to "ظ",
        '{' to "ع",
        'x' to "غ",
        'C' to "ف",
        '@' to "ق",
        'A' to "ك",
        'F' to "ل",
        'G' to "م",
        'D' to "ن",
        'E' to "ه",
        'J' to "و",
        'H' to "ي",
        'K' to "ى",
        '\u00D4' to DARAG_MARKER // Ô
    )

    fun extract(rawBytes: ByteArray?, cp858Text: String?): ExtractionResult {
        if (rawBytes == null || rawBytes.isEmpty() || cp858Text == null) {
            return ExtractionResult(
                status = ExtractionStatus.NOT_FOUND,
                failureReason = FailureReason.EMPTY_FILE
            )
        }

        return try {
            BufferedReader(StringReader(cp858Text)).use { reader ->
                val header = arrayOfNulls<String>(HEADER_LINES_COUNT)
                var readCount = 0
                for (i in 0 until HEADER_LINES_COUNT) {
                    val line = reader.readLine()
                    header[i] = line
                    if (line != null) readCount++
                }

                val encodedLine = header[ENCODED_LINE_INDEX]
                if (encodedLine == null || encodedLine.length < PASSWORD_START_OFFSET) {
                    return ExtractionResult(
                        status = ExtractionStatus.NOT_FOUND,
                        linesRead = readCount,
                        failureReason = FailureReason.HEADER_TOO_SHORT
                    )
                }

                val nulIndex = encodedLine.indexOf('\u0000', PASSWORD_START_OFFSET)
                if (nulIndex < 0) {
                    return ExtractionResult(
                        status = ExtractionStatus.NOT_FOUND,
                        linesRead = readCount,
                        failureReason = FailureReason.MISSING_NUL
                    )
                }

                val encoded = encodedLine.substring(PASSWORD_START_OFFSET, nulIndex)
                val decoded = StringBuilder(encoded.length)
                for (ch in encoded) {
                    val mapped = LEGACY_MAP[ch]
                    // Original Arrays.toString(...).replace("darag","").replace("null","")
                    // strips both the special marker and unmapped characters.
                    if (mapped != null && mapped != DARAG_MARKER) {
                        decoded.append(mapped)
                    }
                }

                if (decoded.isEmpty()) {
                    return ExtractionResult(
                        status = ExtractionStatus.NOT_FOUND,
                        offset = PASSWORD_START_OFFSET,
                        linesRead = readCount,
                        rawEncodedSlice = encoded,
                        failureReason = FailureReason.EMPTY_DECODED
                    )
                }

                ExtractionResult(
                    status = ExtractionStatus.FOUND,
                    password = decoded.toString(),
                    offset = PASSWORD_START_OFFSET,
                    linesRead = readCount,
                    rawEncodedSlice = encoded
                )
            }
        } catch (_: IOException) {
            ExtractionResult(
                status = ExtractionStatus.NOT_FOUND,
                failureReason = FailureReason.PARSE_ERROR
            )
        }
    }
}
