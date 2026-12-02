package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.store.CodeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CodeDao(private val helper: QuillDatabase) : CodeStore {
    override suspend fun replace(code: NewCode) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", 1)
            put("bank_id", code.bankId)
            put("bank_label", code.bankLabel)
            put("code", code.code)
            putNullable("merchant", code.merchant)
            if (code.amountRial == null) putNull("amount_rial") else put("amount_rial", code.amountRial)
            put("occurred_at", code.occurredAt)
            put("raw_hash", code.rawHash)
        }
        helper.writableDatabase.insertWithOnConflict(
            "codes", null, values, SQLiteDatabase.CONFLICT_REPLACE,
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
