package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.model.ContactMessage
import com.benyamin.quill.data.model.NewMessage
import com.benyamin.quill.data.store.MessageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MessageDao(private val helper: QuillDatabase) : MessageStore {
    override suspend fun insert(message: NewMessage): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("address", message.address)
            put("name", message.name)
            put("body", message.body)
            put("occurred_at", message.occurredAt)
            put("raw_hash", message.rawHash)
        }
        helper.writableDatabase.insertWithOnConflict(
            "messages", null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    override suspend fun newest(limit: Int): List<ContactMessage> = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "messages", null, null, null, null, null, "occurred_at DESC, id DESC", limit.toString(),
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toMessage()) } }
    }

    override suspend fun count(): Int = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT COUNT(*) FROM messages", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    override suspend fun prune(maxRows: Int) = withContext(Dispatchers.IO) {
        helper.writableDatabase.execSQL(
            "DELETE FROM messages WHERE id NOT IN " +
                "(SELECT id FROM messages ORDER BY occurred_at DESC, id DESC LIMIT ?)",
            arrayOf(maxRows),
        )
    }

    private fun Cursor.toMessage() = ContactMessage(
        id = getLong(getColumnIndexOrThrow("id")),
        address = getString(getColumnIndexOrThrow("address")),
        name = getString(getColumnIndexOrThrow("name")),
        body = getString(getColumnIndexOrThrow("body")),
        occurredAt = getLong(getColumnIndexOrThrow("occurred_at")),
    )
}
