package com.benyamin.quill.data.db

import android.database.Cursor
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.store.CodeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CodeDao(private val helper: QuillDatabase) : CodeStore {
    override suspend fun replace(code: NewCode) = withContext(Dispatchers.IO) {
        // Re-ingesting the inbox can deliver codes out of order; the card is
        // always the newest message, never the last one processed.
        helper.writableDatabase.execSQL(
            """
            INSERT INTO codes (id, bank_id, bank_label, code, merchant, amount_rial, occurred_at, raw_hash)
            VALUES (1, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
              bank_id = excluded.bank_id,
              bank_label = excluded.bank_label,
              code = excluded.code,
              merchant = excluded.merchant,
              amount_rial = excluded.amount_rial,
              occurred_at = excluded.occurred_at,
              raw_hash = excluded.raw_hash
            WHERE excluded.occurred_at >= codes.occurred_at
            """.trimIndent(),
            arrayOf<Any?>(
                code.bankId, code.bankLabel, code.code, code.merchant,
                code.amountRial, code.occurredAt, code.rawHash,
            ),
        )
        Unit
    }

    override suspend fun latest(): LatestCode? = withContext(Dispatchers.IO) {
        helper.readableDatabase.query("codes", null, null, null, null, null, "id DESC", "1")
            .use { cursor -> if (cursor.moveToFirst()) cursor.toCode() else null }
    }

    private fun Cursor.toCode() = LatestCode(
        bankId = getString(getColumnIndexOrThrow("bank_id")),
        bankLabel = getString(getColumnIndexOrThrow("bank_label")),
        code = getString(getColumnIndexOrThrow("code")),
        merchant = getString(getColumnIndexOrThrow("merchant")),
        amountRial = if (isNull(getColumnIndexOrThrow("amount_rial"))) {
            null
        } else {
            getLong(getColumnIndexOrThrow("amount_rial"))
        },
        occurredAt = getLong(getColumnIndexOrThrow("occurred_at")),
    )
}
