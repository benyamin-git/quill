package com.benyamin.quill.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizerTest {
    @Test
    fun `normalizes Arabic letters for matching`() {
        assertEquals("بانک ملی ایران", Normalizer.match("بانك ملي ايران"))
        assertEquals("خرید", Normalizer.match("خريد"))
    }

    @Test
    fun `converts Persian digits and commas`() {
        assertEquals("13,054,896", Normalizer.match("۱۳٬۰۵۴٬۸۹۶"))
        assertEquals("0123", Normalizer.match("۰۱۲۳"))
        assertEquals("0123", Normalizer.match("٠١٢٣"))
    }

    @Test
    fun `removes ZWNJ and collapses whitespace when matching`() {
        assertEquals("خریداینترنتی", Normalizer.match("خرید\u200Cاینترنتی"))
        assertEquals("a b", Normalizer.match(" a  \n b "))
    }

    @Test
    fun `display keeps ZWNJ and spacing`() {
        assertEquals("اسنپ\u200Cپلاس", Normalizer.display("اسنپ\u200Cپلاس"))
        assertEquals("خرید  اینترنتی", Normalizer.display("خريد  اينترنتي"))
    }

    @Test
    fun `digitsToAscii touches only digits`() {
        assertEquals("code 0162622", Normalizer.digitsToAscii("code ۰۱۶۲۶۲۲"))
    }
}
