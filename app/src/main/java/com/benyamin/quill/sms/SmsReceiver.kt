package com.benyamin.quill.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val pending = goAsync()
        val segments = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            .filter { !it.displayMessageBody.isNullOrEmpty() }
        if (segments.isEmpty()) {
            pending.finish()
            return
        }
        val container = (context.applicationContext as QuillApplication).container
        container.appScope.launch {
            try {
                // SMS_DELIVER is authoritative while Quill holds the role.
                if (container.smsRole.isHeld()) return@launch
                segments.groupBy { it.originatingAddress.orEmpty() }.forEach { (address, parts) ->
                    if (address.isBlank()) return@forEach
                    val body = parts.joinToString("") { it.displayMessageBody.orEmpty() }
                    val date = parts.first().timestampMillis
                    val blocked = container.blockedSenders.isBlocked(address)
                    container.ingestor.ingest(address, body, date, notify = !blocked)
                    if (!blocked) {
                        container.notifyIncoming(address, body, date)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
