package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.data.model.SenderSource
import com.benyamin.quill.data.store.SenderStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SenderDao(private val helper: QuillDatabase) : SenderStore {
    override suspend fun all(): List<Sender> = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "senders", null, null, null, null, null, "label COLLATE NOCASE, address",
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toSender()) } }
    }

    override suspend fun find(address: String): Sender? = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "senders", null, "address = ?", arrayOf(address.trim()), null, null, null,
        ).use { cursor -> if (cursor.moveToFirst()) cursor.toSender() else null }
    }

    override suspend fun insert(sender: NewSender): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("address", sender.address.trim())
            put("label", sender.label)
            put("bank_id", sender.bankId)
            put("bank_label", sender.bankLabel)
            put("source", sender.source.name)
            put("created_at", System.currentTimeMillis())
        }
        helper.writableDatabase.insertWithOnConflict(
            "senders", null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    override suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        helper.writableDatabase.delete("senders", "id = ?", arrayOf(id.toString()))
        Unit
    }

    private fun android.database.Cursor.toSender() = Sender(
        id = getLong(getColumnIndexOrThrow("id")),
        address = getString(getColumnIndexOrThrow("address")),
        label = getString(getColumnIndexOrThrow("label")),
        bankId = getString(getColumnIndexOrThrow("bank_id")),
        bankLabel = getString(getColumnIndexOrThrow("bank_label")),
        source = SenderSource.valueOf(getString(getColumnIndexOrThrow("source"))),
    )
}
