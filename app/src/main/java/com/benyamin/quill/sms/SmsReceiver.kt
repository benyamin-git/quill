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
                    container.ingestor.ingest(
                        address = address,
                        body = parts.joinToString("") { it.displayMessageBody.orEmpty() },
                        occurredAt = parts.first().timestampMillis,
                        notify = true,
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
