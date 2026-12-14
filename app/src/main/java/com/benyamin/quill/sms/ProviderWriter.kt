package com.benyamin.quill.sms

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes the Inbox row that makes the system provider the source of truth. */
class ProviderWriter(private val resolver: ContentResolver) {
    suspend fun insertInbox(
        address: String,
        body: String,
        date: Long,
        subId: Int?,
        read: Boolean,
    ): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, date)
            put(Telephony.Sms.DATE_SENT, date)
            put(Telephony.Sms.READ, if (read) 1 else 0)
            put(Telephony.Sms.SEEN, if (read) 1 else 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
            put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_NONE)
            if (subId != null) put(Telephony.Sms.SUBSCRIPTION_ID, subId)
        }
        val uri = resolver.insert(Telephony.Sms.CONTENT_URI, values)
            ?: error("The SMS provider rejected the inbox row")
        ContentUris.parseId(uri)
    }
}
