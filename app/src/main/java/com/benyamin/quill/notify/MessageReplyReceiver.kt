package com.benyamin.quill.notify

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.launch

/**
 * Sends a Direct Reply through SmsSender. A blocked sender or a missing
 * default-SMS role fails silently: the result is ignored and the card is
 * removed either way.
 */
class MessageReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val address = intent.getStringExtra(EXTRA_REPLY_ADDRESS) ?: return
        val body = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(KEY_REPLY_TEXT)
            ?.toString()
            .orEmpty()
        val container = (context.applicationContext as QuillApplication).container
        val pending = goAsync()
        container.appScope.launch {
            try {
                deliverReply(
                    address = address,
                    body = body,
                    send = { target, text -> container.smsSender.send(target, text) },
                    cancel = container.notifier::cancelMessage,
                )
            } finally {
                pending.finish()
            }
        }
    }
}

internal suspend fun deliverReply(
    address: String,
    body: String,
    send: suspend (String, String) -> Result<Long>,
    cancel: suspend (String) -> Unit,
) {
    if (body.isNotBlank()) send(address, body)
    cancel(address)
}
