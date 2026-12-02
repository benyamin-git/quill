package com.benyamin.quill.sms

import com.benyamin.quill.data.model.BalanceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BalanceParserTest {
    private fun fixture(name: String): String =
        javaClass.getResource("/sms/$name")!!.readText()

    @Test
    fun `reads a purchase with its balance and account`() {
        val parse = BalanceParser.parse(fixture("bank-melli-balance.txt"))

        assertEquals(BalanceKind.PURCHASE, parse?.kind)
        assertEquals(-3_790_000L, parse?.deltaRial)
        assertEquals(13_264_896L, parse?.balanceRial)
        assertEquals("44444", parse?.account)
    }

    @Test
    fun `reads a deposit with an explicit plus`() {
        val parse = BalanceParser.parse(
            "بانک ملی ایران\nواریز\nمبلغ +1,000,000\nمانده:2,000,000",
        )

        assertEquals(BalanceKind.DEPOSIT, parse?.kind)
        assertEquals(1_000_000L, parse?.deltaRial)
    }

    @Test
    fun `explicit sign beats a conflicting keyword`() {
        val parse = BalanceParser.parse(
            "بانک ملی ایران\nواریز\nمبلغ 1,000,000-\nمانده:2,000,000",
        )

        assertEquals(-1_000_000L, parse?.deltaRial)
    }

    @Test
    fun `toman amounts scale to rials`() {
        val parse = BalanceParser.parse(
            "بانک ملی ایران\nخرید\nمبلغ 236,000 تومان\nمانده:5,000,000",
        )

        assertEquals(-2_360_000L, parse?.deltaRial)
    }

    @Test
    fun `falls back to موجودی when مانده is absent`() {
        val parse = BalanceParser.parse("موجودی: 5,000,000")

        assertEquals(5_000_000L, parse?.balanceRial)
        assertNull(parse?.deltaRial)
    }

    @Test
    fun `returns null for unrecognised text`() {
        assertNull(BalanceParser.parse("hello world"))
        assertNull(BalanceParser.parse(""))
    }
}
