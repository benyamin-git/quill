package com.benyamin.quill.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test
    fun `formatT floors rials to thousands`() {
        assertEquals("1,526 T", formatT(15_264_896))
        assertEquals("236 T", formatT(2_360_000))
        assertEquals("236 T", formatT(2_360_001))
        assertEquals("0 T", formatT(0))
        assertEquals("236 T", formatT(-2_360_000))
    }

    @Test
    fun `formatSignedT marks direction with unicode minus`() {
        assertEquals("\u2212236 T", formatSignedT(-2_360_000))
        assertEquals("+236 T", formatSignedT(2_360_000))
        assertEquals("0 T", formatSignedT(0))
    }
}
