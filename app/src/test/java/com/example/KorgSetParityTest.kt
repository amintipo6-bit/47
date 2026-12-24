package com.example

import com.example.core.Cp858Decoder
import com.example.core.LegacyPasswordExtractor
import com.example.core.SafFileReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStream
import java.io.StringReader
import java.nio.charset.Charset

class KorgSetParityTest {

    // Exact 105-entry reference map matching LegacyPasswordExtractor.java
    private val referenceJavaMap: Map<Char, String> = mapOf(
        '\u00E2' to "A", '\u00C7' to "B", '\u00FC' to "C", '\u00E5' to "D", '\u00E7' to "E",
        '\u00E4' to "F", '\u00E0' to "G", '\u00E8' to "H", '\u00EF' to "I", '\u00EA' to "J",
        '\u00EB' to "K", '\u00C4' to "L", '\u00C5' to "M", '\u00EE' to "N", '\u00EC' to "O",
        '\u00C6' to "P", '\u00F4' to "Q", '\u00C9' to "R", '\u00E6' to "S", '\u00FB' to "T",
        '\u00F9' to "U", '\u00F6' to "V", '\u00F2' to "W", '\u00DC' to "X", '\u00F8' to "Y",
        '\u00FF' to "Z", '\u00FA' to "a", '\u00E1' to "b", '\u00ED' to "c", '\u00AA' to "d",
        '\u00BA' to "e", '\u00F1' to "f", '\u00D1' to "g", '\u00AC' to "h", '\u00BD' to "i",
        '\u00BF' to "j", '\u00AE' to "k", '\u00AB' to "l", '\u00BB' to "m", '\u00BC' to "n",
        '\u00A1' to "o", '\u2593' to "p", '\u2502' to "q", '\u2591' to "r", '\u2592' to "s",
        '\u00C2' to "t", '\u00C0' to "u", '\u2524' to "v", '\u00C1' to "w", '\u2551' to "x",
        '\u2557' to "y", '\u00A9' to "z", '\u2017' to "0", '\u00BE' to "1", '\u00AD' to "2",
        '\u00B1' to "3", '\u00F7' to "4", '\u00B8' to "5", '\u00B6' to "6", '\u00A7' to "7",
        '\u00B7' to "8", '\u00B9' to "9", '\u255D' to "~", '\u00D2' to "!", '\u00E9' to "@",
        '\u00DF' to "#", '\u00B5' to "$", '\u00FE' to "%", '\u00A3' to "^", '\u00F5' to "&",
        '\u00DE' to "*", '\u00DB' to "(", '\u00D9' to ")", '\u00D8' to "_", '\u00DA' to "+",
        'e' to "ا", 'j' to "ب", 'h' to "ت", 'i' to "ث", 'n' to "ج",
        'o' to "ح", 'l' to "خ", 'm' to "د", 'r' to "ذ", 's' to "ر",
        'p' to "ز", 'q' to "س", 'v' to "ش", 'w' to "ص", 't' to "ض",
        'u' to "ط", 'z' to "ظ", '{' to "ع", 'x' to "غ", 'C' to "ف",
        '@' to "ق", 'A' to "ك", 'F' to "ل", 'G' to "م", 'D' to "ن",
        'E' to "ه", 'J' to "و", 'H' to "ي", 'K' to "ى", '\u00D4' to "darag"
    )

    private fun referenceJavaExtract(cp858Text: String): String? {
        BufferedReader(StringReader(cp858Text)).use { reader ->
            val header = arrayOfNulls<String>(5)
            for (i in 0 until 5) {
                header[i] = reader.readLine()
            }
            val encodedLine = header[2] ?: return null
            if (encodedLine.length < 20) return null
            val nul = encodedLine.indexOf('\u0000', 20)
            if (nul < 0) return null
            val encoded = encodedLine.substring(20, nul)
            val sb = StringBuilder()
            for (ch in encoded) {
                val value = referenceJavaMap[ch]
                if (value != null && value != "darag") {
                    sb.append(value)
                }
            }
            return if (sb.isEmpty()) null else sb.toString()
        }
    }

    private fun buildSetBytes(line3Payload: String, lineBreak: String = "\n"): ByteArray {
        val text = "KORG_HEADER_1${lineBreak}KORG_HEADER_2${lineBreak}$line3Payload${lineBreak}LINE4${lineBreak}LINE5$lineBreak"
        return Cp858Decoder.encodeWithTable(text)
    }

    @Test
    fun referenceMapContainsAll105EntriesAndMatchesEverySingleChar() {
        assertEquals(105, referenceJavaMap.size)
        for ((encodedChar, expectedOutput) in referenceJavaMap) {
            val payload = "01234567890123456789$encodedChar\u0000END"
            val bytes = buildSetBytes(payload)
            val text = Cp858Decoder.decodeWithTable(bytes, 0, bytes.size)
            val result = LegacyPasswordExtractor.extract(bytes, text)

            if (expectedOutput == "darag") {
                assertEquals(LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND, result.status)
                assertEquals(LegacyPasswordExtractor.FailureReason.EMPTY_DECODED, result.failureReason)
            } else {
                assertEquals(
                    "Mismatch for encoded char U+${encodedChar.code.toString(16).uppercase()}",
                    LegacyPasswordExtractor.ExtractionStatus.FOUND,
                    result.status
                )
                assertEquals(expectedOutput, result.password)
            }
        }
    }

    @Test
    fun cp858EmbeddedTableMatchesJvmIBM858ForAll256Bytes() {
        val jvmCp858 = runCatching { Charset.forName("Cp858") }.getOrNull() ?: return
        val allBytes = ByteArray(256) { it.toByte() }
        val fromJvm = String(allBytes, jvmCp858)
        val fromTable = Cp858Decoder.decodeWithTable(allBytes, 0, allBytes.size)
        assertEquals(fromJvm, fromTable)
    }

    @Test
    fun parityAcrossPasswordCombinationsAndLineTerminators() {
        val cases = listOf(
            "01234567890123456789\u00E2\u00C7\u00FC\u2017\u00BE\u00AD\u00D2\u00E9\u0000REST",
            "ABCDEFGHIJKLMNOPQRST\u00D4ejhino\u00D4\u0000\u0000EXTRA",
            "                    \u00FA\u00E1\u00ED\u00B1\u00F7\u00B8?\u00D4\u00D8\u00DA\u0000",
            "12345678901234567890\u0000ONLY_NUL",
            "12345678901234567890NO_NUL_HERE",
            "12345678901234567890???\u00D4\u0000UNMAPPED_ONLY",
            "SHORT"
        )
        val lineBreaks = listOf("\n", "\r\n", "\r")
        for (lb in lineBreaks) {
            for (payload in cases) {
                val bytes = buildSetBytes(payload, lb)
                val decoded = Cp858Decoder.decode(bytes)
                val expected = referenceJavaExtract(decoded)
                val actual = LegacyPasswordExtractor.extract(bytes, decoded)
                if (expected == null) {
                    assertEquals(LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND, actual.status)
                } else {
                    assertEquals(LegacyPasswordExtractor.ExtractionStatus.FOUND, actual.status)
                    assertEquals(expected, actual.password)
                }
            }
        }
    }

    @Test
    fun nulTerminatorStopsStrictlyAtFirstNul() {
        // After first NUL, 'â' (-> A) must NOT be included
        val payload = "01234567890123456789\u00E2\u0000\u00E2\u00C7\u0000"
        val bytes = buildSetBytes(payload)
        val text = Cp858Decoder.decode(bytes)
        val result = LegacyPasswordExtractor.extract(bytes, text)
        assertEquals(LegacyPasswordExtractor.ExtractionStatus.FOUND, result.status)
        assertEquals("A", result.password)
    }

    @Test
    fun streamingReaderExtractsPasswordFromSynthetic20MbSetFileWithoutLoadingAllBytes() {
        val header = buildSetBytes("01234567890123456789\u00E2\u00FA\u2017\u00B9\u0000TAIL", "\r\n")
        val totalSimulatedSize = 20L * 1024L * 1024L // 20 MB

        val syntheticStream = object : InputStream() {
            var pos = 0L
            override fun read(): Int {
                if (pos >= totalSimulatedSize) return -1
                val b = if (pos < header.size) header[pos.toInt()].toInt() and 0xFF else 0x41
                pos++
                return b
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (pos >= totalSimulatedSize) return -1
                val count = minOf(len.toLong(), totalSimulatedSize - pos).toInt()
                for (i in 0 until count) {
                    val idx = pos + i
                    b[off + i] = if (idx < header.size) header[idx.toInt()] else 0x41.toByte()
                }
                pos += count
                return count
            }
        }

        val sample = SafFileReader.readHeaderSampleFromStream(
            input = syntheticStream,
            knownSizeBytes = totalSimulatedSize
        )

        assertTrue("Expected streamed read to stop well before 20 MB", sample.isTruncated)
        assertTrue("Header buffer must stay tiny", sample.headerBytes.size <= SafFileReader.MAX_HEADER_BUFFER_BYTES)
        assertEquals(totalSimulatedSize, sample.reportedSizeBytes)

        val decoded = Cp858Decoder.decode(sample.headerBytes)
        val result = LegacyPasswordExtractor.extract(sample.headerBytes, decoded)
        assertEquals(LegacyPasswordExtractor.ExtractionStatus.FOUND, result.status)
        assertEquals("Aa09", result.password)
    }
}
