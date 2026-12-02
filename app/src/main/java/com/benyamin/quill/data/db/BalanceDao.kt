package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BalanceKind
import com.benyamin.quill.data.model.BankBalance
import com.benyamin.quill.data.model.NewBalance
import com.benyamin.quill.data.store.BalanceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BalanceDao(private val helper: QuillDatabase) : BalanceStore {
    override suspend fun insert(event: NewBalance): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("bank_id", event.bankId)
            put("bank_label", event.bankLabel)
            put("kind", event.kind.name)
            put("delta_rial", event.deltaRial)
            put("balance_rial", event.balanceRial)
            putNullable("merchant", event.merchant)
            putNullable("account", event.account)
            put("occurred_at", event.occurredAt)
            put("sender", event.sender)
            put("raw_hash", event.rawHash)
        }
        helper.writableDatabase.insertWithOnConflict(
            "balances", null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    override suspend fun latestPerBank(): List<BankBalance> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery(
            """
            SELECT bank_id, bank_label, balance_rial, occurred_at
            FROM balances b
            WHERE b.id = (
              SELECT id FROM balances b2
              WHERE b2.bank_id = b.bank_id
              ORDER BY occurred_at DESC, id DESC LIMIT 1
            )
            ORDER BY occurred_at DESC
            """.trimIndent(),
            null,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        BankBalance(
                            bankId = cursor.getString(0),
                            bankLabel = cursor.getString(1),
                            balanceRial = cursor.getLong(2),
                            occurredAt = cursor.getLong(3),
                        ),
                    )
                }
            }
        }
    }

    override suspend fun previousBalance(bankId: String, before: Long): Long? =
        withContext(Dispatchers.IO) {
            helper.readableDatabase.rawQuery(
                """
                SELECT balance_rial FROM balances
                WHERE bank_id = ? AND occurred_at < ?
                ORDER BY occurred_at DESC, id DESC LIMIT 1
                """.trimIndent(),
                arrayOf(bankId, before.toString()),
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
        }

    override suspend fun history(bankId: String): List<BalanceEvent> =
        withContext(Dispatchers.IO) {
            helper.readableDatabase.query(
                "balances", null, "bank_id = ?", arrayOf(bankId), null, null,
                "occurred_at DESC, id DESC",
            ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toEvent()) } }
        }

    override suspend fun count(): Int = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT COUNT(*) FROM balances", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    override suspend fun prune(maxRows: Int) = withContext(Dispatchers.IO) {
        helper.writableDatabase.execSQL(
            "DELETE FROM balances WHERE id NOT IN " +
                "(SELECT id FROM balances ORDER BY occurred_at DESC, id DESC LIMIT ?)",
            arrayOf(maxRows),
        )
    }

    private fun Cursor.toEvent() = BalanceEvent(
        id = getLong(getColumnIndexOrThrow("id")),
        bankId = getString(getColumnIndexOrThrow("bank_id")),
        bankLabel = getString(getColumnIndexOrThrow("bank_label")),
        kind = BalanceKind.valueOf(getString(getColumnIndexOrThrow("kind"))),
        deltaRial = getLong(getColumnIndexOrThrow("delta_rial")),
        balanceRial = getLong(getColumnIndexOrThrow("balance_rial")),
        merchant = getString(getColumnIndexOrThrow("merchant")),
        account = getString(getColumnIndexOrThrow("account")),
        occurredAt = getLong(getColumnIndexOrThrow("occurred_at")),
    )
}
