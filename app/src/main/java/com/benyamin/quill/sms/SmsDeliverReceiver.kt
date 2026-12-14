package com.benyamin.quill.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.launch

/**
 * The authoritative receive path when Quill holds the default-SMS role. Joins
 * multipart bodies, writes one Inbox row, then lets the ingestor notify once.
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val segments = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            .filter { !it.displayMessageBody.isNullOrEmpty() }
        if (segments.isEmpty()) return
        val pending = goAsync()
        val container = (context.applicationContext as QuillApplication).container
        val subId = intent.getIntExtra("subscription", -1).takeIf { it > 0 }
        container.appScope.launch {
            try {
                if (!container.smsRole.isHeld()) return@launch
                segments.groupBy { it.originatingAddress.orEmpty() }.forEach { (address, parts) ->
                    if (address.isBlank()) return@forEach
                    val body = parts.joinToString("") { it.displayMessageBody.orEmpty() }
                    val date = parts.first().timestampMillis
                    container.providerWriter.insertInbox(
                        address = address,
                        body = body,
                        date = date,
                        subId = subId,
                        read = false,
                    )
                    val blocked = container.blockedSenders.isBlocked(address)
                    container.ingestor.ingest(address, body, date, notify = !blocked)
                    if (!blocked) {
                        container.notifyIncoming(
                            address = address,
                            body = body,
                            occurredAt = date,
                            threadId = container.messaging.threadIdFor(address),
                        )
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
