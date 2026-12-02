package com.benyamin.quill.backfill

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.benyamin.quill.data.prefs.SettingsStore
import com.benyamin.quill.sms.SmsIngestor
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class Backfiller(
    private val context: Context,
    private val ingestor: SmsIngestor,
    private val settings: SettingsStore,
    private val revision: () -> Unit,
    private val scope: CoroutineScope,
) {
    private val running = AtomicBoolean(false)

    fun runIfNeeded() {
        if (!running.compareAndSet(false, true)) return
        scope.launch {
            try {
                if (!has(Manifest.permission.READ_SMS)) return@launch
                if (!settings.smsBackfillDone()) {
                    if (!ingestInbox()) return@launch
                    settings.setSmsBackfillDone()
                    revision()
                }
                if (
                    has(Manifest.permission.READ_CONTACTS) &&
                    !settings.contactsBackfillDone()
                ) {
                    if (!ingestInbox()) return@launch
                    settings.setContactsBackfillDone()
                    revision()
                }
            } finally {
                running.set(false)
            }
        }
    }

    private suspend fun ingestInbox(): Boolean {
        val rows: List<Row> = try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null,
                null,
                "${Telephony.Sms.DATE} ASC",
            )?.use { cursor ->
                val address = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val body = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val date = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                buildList<Row> {
                    while (cursor.moveToNext()) {
                        val sender = cursor.getString(address)
                        val text = cursor.getString(body)
                        if (sender != null && text != null) {
                            add(Row(sender, text, cursor.getLong(date)))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            null
        } ?: return false

        for (row in rows) {
            ingestor.ingest(row.address, row.body, row.date, notify = false)
        }
        return true
    }

    private fun has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED

    private data class Row(val address: String, val body: String, val date: Long)
}
