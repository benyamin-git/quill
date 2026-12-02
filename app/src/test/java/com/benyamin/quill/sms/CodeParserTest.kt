package com.benyamin.quill.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CodeParserTest {
    private fun fixture(name: String): String =
        javaClass.getResource("/sms/$name")!!.readText()

    @Test
    fun `reads the code merchant and amount from an OTP`() {
        val parse = CodeParser.parse(fixture("bank-melli-otp.txt"))

        assertEquals("0162622", parse?.code)
        assertEquals("اسنپ", parse?.merchant)
        assertEquals(3_790_000L, parse?.amountRial)
    }

    @Test
    fun `reads the Arabic spelling and Persian digits`() {
        val parse = CodeParser.parse(fixture("bank-melli-otp-arabic.txt"))

        assertEquals("0162622", parse?.code)
        assertEquals("اسنپ", parse?.merchant)
        assertEquals(3_790_000L, parse?.amountRial)
    }

    @Test
    fun `rejects runs that are too short or too long`() {
        assertNull(CodeParser.parse("بانک ملی ایران\nرمز 123"))
        assertNull(CodeParser.parse("بانک ملی ایران\nرمز 123456789"))
    }

    @Test
    fun `rejects comma amounts and timestamp tails`() {
        assertNull(CodeParser.parse("رمز 3,790,000\n0905-20:06"))
    }

    @Test
    fun `returns null for unrecognised text`() {
        assertNull(CodeParser.parse("hello world"))
        assertNull(CodeParser.parse(""))
    }

    @Test
    fun `reads a toman amount and scales it to rials`() {
        val parse = CodeParser.parse("رمز 0162622\nمبلغ 379,000 تومان")

        assertEquals(3_790_000L, parse?.amountRial)
    }

    @Test
    fun `returns null merchant for a numeric line`() {
        val parse = CodeParser.parse("رمز 0162622\nخرید\n123456")

        assertNull(parse?.merchant)
    }
}
