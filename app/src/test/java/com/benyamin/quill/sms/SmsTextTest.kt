package com.benyamin.quill.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsTextTest {
    @Test
    fun latinFillsOneHundredSixtyCharacters() {
        val counter = SmsText.counter("a".repeat(160))

        assertEquals(160, counter.used)
        assertEquals(160, counter.limit)
        assertEquals(1, counter.parts)
        assertFalse(counter.show)
    }

    @Test
    fun latinSplitsAtOneHundredFiftyThree() {
        val two = SmsText.counter("a".repeat(161))
        assertEquals(161, two.used)
        assertEquals(153, two.limit)
        assertEquals(2, two.parts)
        assertTrue(two.show)

        assertEquals(2, SmsText.parts("a".repeat(306)))
        assertEquals(3, SmsText.parts("a".repeat(307)))
    }

    @Test
    fun persianUsesUcs2SeventySeventy() {
        val single = SmsText.counter("م".repeat(70))
        assertEquals(SmsEncoding.UCS2, SmsText.encoding("م".repeat(70)))
        assertEquals(70, single.used)
        assertEquals(70, single.limit)
        assertEquals(1, single.parts)
        assertFalse(single.show)

        val double = SmsText.counter("م".repeat(71))
        assertEquals(71, double.used)
        assertEquals(67, double.limit)
        assertEquals(2, double.parts)
        assertTrue(double.show)

        assertEquals(2, SmsText.parts("م".repeat(134)))
        assertEquals(3, SmsText.parts("م".repeat(135)))
    }

    @Test
    fun extensionCharactersCountAsTwoSeptets() {
        assertEquals(SmsEncoding.GSM7, SmsText.encoding("€"))

        val single = SmsText.counter("€".repeat(80))
        assertEquals(160, single.used)
        assertEquals(1, single.parts)

        val double = SmsText.counter("€".repeat(81))
        assertEquals(162, double.used)
        assertEquals(2, double.parts)
    }

    @Test
    fun emojiIsUcs2AndCountsSurrogatePairs() {
        val counter = SmsText.counter("😀")

        assertEquals(SmsEncoding.UCS2, SmsText.encoding("😀"))
        assertEquals(2, counter.used)
        assertEquals(1, counter.parts)
    }

    @Test
    fun emptyTextIsOnePart() {
        val counter = SmsText.counter("")

        assertEquals(0, counter.used)
        assertEquals(160, counter.limit)
        assertEquals(1, counter.parts)
        assertFalse(counter.show)
    }
}
