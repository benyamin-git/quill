package com.benyamin.quill.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.benyamin.quill.data.store.ThreadSimStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ThreadSimDao(private val helper: QuillDatabase) : ThreadSimStore {
    override suspend fun subId(threadId: Long): Int? = withContext(Dispatchers.IO) {
        helper.readableDatabase.query(
            "thread_sims",
            arrayOf("sub_id"),
            "thread_id = ?",
            arrayOf(threadId.toString()),
            null,
            null,
            null,
        ).use { if (it.moveToFirst()) it.getInt(0) else null }
    }

    override suspend fun remember(threadId: Long, subId: Int): Unit =
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("thread_id", threadId)
                put("sub_id", subId)
            }
            helper.writableDatabase.insertWithOnConflict(
                "thread_sims", null, values, SQLiteDatabase.CONFLICT_REPLACE,
            )
            Unit
        }

    override suspend fun forget(threadId: Long): Unit = withContext(Dispatchers.IO) {
        helper.writableDatabase.delete(
            "thread_sims", "thread_id = ?", arrayOf(threadId.toString()),
        )
        Unit
    }
}
