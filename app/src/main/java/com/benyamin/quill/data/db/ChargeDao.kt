package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.model.Charge
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.store.ChargeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ChargeDao(private val helper: QuillDatabase) : ChargeStore {
    override suspend fun insert(charge: NewCharge): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("bank_id", charge.bankId)
            put("amount_rial", charge.amountRial)
            putNullable("merchant", charge.merchant)
            put("occurred_at", charge.occurredAt)
            put("raw_hash", charge.rawHash)
        }
        helper.writableDatabase.insertWithOnConflict(
            "charges", null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    override suspend fun candidates(bankId: String, notBefore: Long, notAfter: Long): List<Charge> =
        withContext(Dispatchers.IO) {
            helper.readableDatabase.query(
                "charges", null,
                "bank_id = ? AND matched_balance_id IS NULL AND occurred_at BETWEEN ? AND ?",
                arrayOf(bankId, notBefore.toString(), notAfter.toString()),
                null, null, "occurred_at DESC",
            ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toCharge()) } }
        }

    override suspend fun markMatched(chargeId: Long, balanceId: Long) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply { put("matched_balance_id", balanceId) }
        helper.writableDatabase.update("charges", values, "id = ?", arrayOf(chargeId.toString()))
        Unit
    }

    override suspend fun prune(maxRows: Int) = withContext(Dispatchers.IO) {
        helper.writableDatabase.execSQL(
            "DELETE FROM charges WHERE id NOT IN " +
                "(SELECT id FROM charges ORDER BY occurred_at DESC, id DESC LIMIT ?)",
            arrayOf(maxRows),
        )
    }

    private fun Cursor.toCharge() = Charge(
        id = getLong(getColumnIndexOrThrow("id")),
        bankId = getString(getColumnIndexOrThrow("bank_id")),
        amountRial = getLong(getColumnIndexOrThrow("amount_rial")),
        merchant = getString(getColumnIndexOrThrow("merchant")),
        occurredAt = getLong(getColumnIndexOrThrow("occurred_at")),
    )
}
