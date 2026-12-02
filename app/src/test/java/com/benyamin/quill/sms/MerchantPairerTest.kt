package com.benyamin.quill.sms

import com.benyamin.quill.data.model.Charge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MerchantPairerTest {
    private val now = 1_800_000_000_000L
    private val minute = 60_000L

    private fun charge(id: Long, amount: Long, at: Long, bank: String = "bank-melli") =
        Charge(id, bank, amount, "merchant-$id", at)

    @Test
    fun `picks the nearest candidate`() {
        val picked = MerchantPairer.pick(
            listOf(
                charge(1, 3_790_000, now - 10 * minute),
                charge(2, 3_790_000, now - 5 * minute),
            ),
            bankId = "bank-melli",
            amountRial = 3_790_000,
            at = now,
        )

        assertEquals(2L, picked?.id)
    }

    @Test
    fun `rejects a charge older than the window`() {
        assertNull(
            MerchantPairer.pick(
                listOf(charge(1, 3_790_000, now - 16 * minute)),
                bankId = "bank-melli",
                amountRial = 3_790_000,
                at = now,
            ),
        )
    }

    @Test
    fun `rejects another bank and a different amount`() {
        assertNull(
            MerchantPairer.pick(
                listOf(charge(1, 3_790_000, now - minute, bank = "other")),
                bankId = "bank-melli",
                amountRial = 3_790_000,
                at = now,
            ),
        )
        assertNull(
            MerchantPairer.pick(
                listOf(charge(1, 3_790_000, now - minute)),
                bankId = "bank-melli",
                amountRial = 2_360_000,
                at = now,
            ),
        )
    }

    @Test
    fun `rejects a charge from the future`() {
        assertNull(
            MerchantPairer.pick(
                listOf(charge(1, 3_790_000, now + minute)),
                bankId = "bank-melli",
                amountRial = 3_790_000,
                at = now,
            ),
        )
    }

    @Test
    fun `includes both window edges`() {
        assertEquals(
            1L,
            MerchantPairer.pick(
                listOf(charge(1, 3_790_000, now - MerchantPairer.WINDOW_MS)),
                bankId = "bank-melli",
                amountRial = 3_790_000,
                at = now,
            )?.id,
        )
        assertEquals(
            2L,
            MerchantPairer.pick(
                listOf(charge(2, 3_790_000, now)),
                bankId = "bank-melli",
                amountRial = 3_790_000,
                at = now,
            )?.id,
        )
    }
}
