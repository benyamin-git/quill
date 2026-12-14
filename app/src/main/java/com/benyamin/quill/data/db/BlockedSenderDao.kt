package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.contacts.AddressKey
import com.benyamin.quill.data.messaging.BlockedLookup
import com.benyamin.quill.data.model.BlockedSender
import com.benyamin.quill.data.store.BlockedSenderStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BlockedSenderDao(private val helper: QuillDatabase) : BlockedSenderStore, BlockedLookup {
    override suspend fun isBlocked(address: String): Boolean = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "blocked_senders",
            arrayOf("address_norm"),
            "address_norm = ?",
            arrayOf(AddressKey.of(address)),
            null,
            null,
            null,
            "1",
        ).use { it.moveToFirst() }
    }

    override suspend fun block(address: String, label: String?): Unit = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("address_norm", AddressKey.of(address))
            put("address", address.trim())
            putNullable("label", label?.trim()?.takeIf { it.isNotEmpty() })
            put("created_at", System.currentTimeMillis())
        }
        helper.writableDatabase.insertWithOnConflict(
            "blocked_senders", null, values, SQLiteDatabase.CONFLICT_REPLACE,
        )
        Unit
    }

    override suspend fun unblock(address: String): Unit = withContext(Dispatchers.IO) {
        helper.writableDatabase.delete(
            "blocked_senders", "address_norm = ?", arrayOf(AddressKey.of(address)),
        )
        Unit
    }

    override suspend fun list(): List<BlockedSender> = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "blocked_senders", null, null, null, null, null, "created_at DESC",
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toBlocked()) } }
    }

    override suspend fun count(): Int = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT COUNT(*) FROM blocked_senders", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    private fun Cursor.toBlocked() = BlockedSender(
        address = getString(getColumnIndexOrThrow("address")),
        label = getString(getColumnIndexOrThrow("label")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
    )
}
