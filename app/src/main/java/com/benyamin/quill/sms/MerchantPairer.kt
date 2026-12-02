package com.benyamin.quill.sms

import com.benyamin.quill.data.model.Charge
import kotlin.math.abs

object MerchantPairer {
    const val WINDOW_MS = 15 * 60 * 1000L

    /** Newest unused OTP charge for this bank and amount inside the window. */
    fun pick(candidates: List<Charge>, bankId: String, amountRial: Long, at: Long): Charge? =
        candidates
            .filter {
                it.bankId == bankId &&
                    abs(it.amountRial) == abs(amountRial) &&
                    it.occurredAt in (at - WINDOW_MS)..at
            }
            .maxByOrNull { it.occurredAt }
}
