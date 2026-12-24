package com.example

import com.example.core.Cp858Decoder
import com.example.core.LegacyPasswordExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KorgSetCoreTest {

    @Test
    fun cp858DecoderMapsEuroSignAt0xD5() {
        val decoded = Cp858Decoder.decodeWithTable(byteArrayOf(0xD5.toByte()), 0, 1)
        assertEquals("€", decoded)
    }

    @Test
    fun cp858DecoderRoundTripsExtendedCharacters() {
        val sample = "KORG€Pa4X\u00E2\u00C7\u00AD\u2017\u2593"
        val encoded = Cp858Decoder.encodeWithTable(sample)
        val decoded = Cp858Decoder.decodeWithTable(encoded, 0, encoded.size)
        assertEquals(sample, decoded)
    }

    @Test
    fun cp858HexDumpFormatsOffsetsAndAsciiColumn() {
        val bytes = byteArrayOf(0x4B, 0x4F, 0x52, 0x47, 0x00, 0xD5.toByte())
        val dump = Cp858Decoder.toHexDump(bytes, maxBytes = 64, bytesPerRow = 8)
        assertTrue(dump.startsWith("0000  4B 4F 52 47 00 D5 "))
        assertTrue(dump.endsWith("KORG.€"))
    }

    @Test
    fun extractorDecodesLegacyLatinDigitsSymbolsAndArabicAndStripsDarag() {
        // 'â'->A, 'ú'->a, '‗'->0, '­'->2, 'Ô'->darag(stripped), 'Ò'->!, 'e'->ا, 'j'->ب
        val encodedPassword = "\u00E2\u00FA\u2017\u00AD\u00D4\u00D2ej"
        val header = buildString {
            append("LINE1\n")
            append("LINE2\n")
            append("01234567890123456789") // 20-char prefix
            append(encodedPassword)
            append('\u0000')
            append("TRAILING\n")
            append("LINE4\n")
            append("LINE5\n")
        }
        val rawBytes = Cp858Decoder.encodeWithTable(header)
        val result = LegacyPasswordExtractor.extract(rawBytes, Cp858Decoder.decodeWithTable(rawBytes, 0, rawBytes.size))

        assertEquals(LegacyPasswordExtractor.ExtractionStatus.FOUND, result.status)
        assertEquals("Aa02!اب", result.password)
        assertEquals(20, result.offset)
        assertEquals(5, result.linesRead)
        assertEquals(encodedPassword, result.rawEncodedSlice)
        assertNull(result.failureReason)
    }

    @Test
    fun extractorReportsMissingNulWhenLine3HasNoTerminator() {
        val header = "L1\nL2\n01234567890123456789ABC\nL4\nL5\n"
        val bytes = Cp858Decoder.encodeWithTable(header)
        val result = LegacyPasswordExtractor.extract(bytes, header)
        assertEquals(LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND, result.status)
        assertEquals(LegacyPasswordExtractor.FailureReason.MISSING_NUL, result.failureReason)
    }

    @Test
    fun extractorReportsHeaderTooShortForSmallFile() {
        val header = "L1\nL2\nSHORT\nL4\nL5\n"
        val bytes = Cp858Decoder.encodeWithTable(header)
        val result = LegacyPasswordExtractor.extract(bytes, header)
        assertEquals(LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND, result.status)
        assertEquals(LegacyPasswordExtractor.FailureReason.HEADER_TOO_SHORT, result.failureReason)
    }
}
