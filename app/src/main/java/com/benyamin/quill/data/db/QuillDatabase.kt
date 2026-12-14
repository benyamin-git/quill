package com.benyamin.quill.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class QuillDatabase(context: Context, name: String? = "quill.db") :
    SQLiteOpenHelper(context, name, null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE senders (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              address TEXT NOT NULL UNIQUE COLLATE NOCASE,
              label TEXT NOT NULL,
              bank_id TEXT NOT NULL,
              bank_label TEXT NOT NULL,
              source TEXT NOT NULL,
              created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE balances (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              bank_id TEXT NOT NULL,
              bank_label TEXT NOT NULL,
              kind TEXT NOT NULL,
              delta_rial INTEGER NOT NULL,
              balance_rial INTEGER NOT NULL,
              merchant TEXT,
              account TEXT,
              occurred_at INTEGER NOT NULL,
              sender TEXT NOT NULL,
              raw_hash TEXT NOT NULL UNIQUE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX balances_bank_time ON balances(bank_id, occurred_at DESC)")
        db.execSQL(
            """
            CREATE TABLE messages (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              address TEXT NOT NULL,
              name TEXT NOT NULL,
              body TEXT NOT NULL,
              occurred_at INTEGER NOT NULL,
              raw_hash TEXT NOT NULL UNIQUE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX messages_time ON messages(occurred_at DESC)")
        db.execSQL(
            """
            CREATE TABLE codes (
              id INTEGER PRIMARY KEY CHECK (id = 1),
              bank_id TEXT NOT NULL,
              bank_label TEXT NOT NULL,
              code TEXT NOT NULL,
              merchant TEXT,
              amount_rial INTEGER,
              occurred_at INTEGER NOT NULL,
              raw_hash TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE charges (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              bank_id TEXT NOT NULL,
              amount_rial INTEGER NOT NULL,
              merchant TEXT,
              occurred_at INTEGER NOT NULL,
              matched_balance_id INTEGER,
              raw_hash TEXT NOT NULL UNIQUE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX charges_match ON charges(bank_id, amount_rial, occurred_at)")
        createMessengerTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Messages stay until Home reads the provider (v3); only add tables here.
        if (oldVersion < 2) createMessengerTables(db)
    }

    private fun createMessengerTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE blocked_senders (
              address_norm TEXT PRIMARY KEY,
              address TEXT NOT NULL,
              label TEXT,
              created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE thread_sims (
              thread_id INTEGER PRIMARY KEY,
              sub_id INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    /** Removes the timeline; senders, the latest code, and settings stay. */
    fun clearHistory() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("balances", null, null)
            db.delete("messages", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

internal fun ContentValues.putNullable(key: String, value: String?) {
    if (value == null) putNull(key) else put(key, value)
}
