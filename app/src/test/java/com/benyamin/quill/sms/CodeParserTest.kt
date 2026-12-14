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

    @Test
    fun `reads an English code after the keyword`() {
        val parse = CodeParser.parse("Your verification code is 482913")

        assertEquals("482913", parse?.code)
    }

    @Test
    fun `reads an English code before the keyword and keeps leading zeros`() {
        val parse = CodeParser.parse("004821 is your OTP")

        assertEquals("004821", parse?.code)
    }

    @Test
    fun `reads a Persian code before the keyword`() {
        val parse = CodeParser.parse("۱۲۳۴ کد ورود شما")

        assertEquals("1234", parse?.code)
    }

    @Test
    fun `reads the confirmation phrase before the code`() {
        val parse = CodeParser.parse("کد تایید: ۵۵۶۶")

        assertEquals("5566", parse?.code)
    }

    @Test
    fun `rejects a keyword outside the forty character window`() {
        assertNull(CodeParser.parse("code " + "x".repeat(45) + " 1234"))
    }

    @Test
    fun `rejects three and nine digit runs next to a keyword`() {
        assertNull(CodeParser.parse("Your code is 123"))
        assertNull(CodeParser.parse("Your code is 123456789"))
    }

    @Test
    fun `rejects amounts and dates next to a keyword`() {
        assertNull(CodeParser.parse("Your code: 12,345"))
        assertNull(CodeParser.parse("Your code on 2026-12-14"))
    }

    @Test
    fun `does not treat pin inside a word as a keyword`() {
        assertNull(CodeParser.parse("shopping list 1234"))
    }
}
