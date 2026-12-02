package com.benyamin.quill.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankTemplateTest {
    private fun fixture(name: String): String =
        javaClass.getResource("/sms/$name")!!.readText()

    @Test
    fun `matches an OTP and a balance confirmation`() {
        assertTrue(BankTemplate.matches(fixture("bank-melli-otp.txt")))
        assertTrue(BankTemplate.matches(fixture("bank-melli-balance.txt")))
        assertTrue(BankTemplate.matches(fixture("bank-melli-otp-arabic.txt")))
    }

    @Test
    fun `rejects a promo with no code or balance`() {
        assertFalse(BankTemplate.matches("بانک ملی ایران\nجشنواره وام"))
    }

    @Test
    fun `rejects a body that does not start with the bank name`() {
        assertFalse(BankTemplate.matches("سلام\nبانک ملی ایران\nرمز 0162622"))
        assertFalse(BankTemplate.matches("hello world"))
    }
}
