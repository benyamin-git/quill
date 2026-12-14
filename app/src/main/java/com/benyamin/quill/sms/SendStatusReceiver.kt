package com.benyamin.quill.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Collects one result per part; the first error decides the whole message. */
class SendStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SENT) return
        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1L)
        if (messageId < 0) return
        val sent = SendStatusTracker.complete(
            messageId = messageId,
            part = intent.getIntExtra(EXTRA_PART, 0),
            parts = intent.getIntExtra(EXTRA_PARTS, 1),
            success = resultCode == Activity.RESULT_OK,
        ) ?: return
        val pending = goAsync()
        ReceiverScope.launch {
            try {
                SmsRows.markResult(context, messageId, sent, resultCode)
                (context.applicationContext as? QuillApplication)
                    ?.container
                    ?.repository
                    ?.bump()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SENT = "com.benyamin.quill.action.SMS_SENT"
        const val EXTRA_MESSAGE_ID = "message_id"
        const val EXTRA_PART = "part"
        const val EXTRA_PARTS = "parts"
        private val ReceiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

internal object SendStatusTracker {
    private class State(val parts: Int) {
        val results = mutableMapOf<Int, Boolean>()
        var finished = false
    }

    private val states = mutableMapOf<Long, State>()

    @Synchronized
    fun start(messageId: Long, parts: Int) {
        states[messageId] = State(parts.coerceAtLeast(1))
    }

    @Synchronized
    fun abandon(messageId: Long) {
        states.remove(messageId)
    }

    /** Null while parts are outstanding; true or false once decided. */
    @Synchronized
    fun complete(messageId: Long, part: Int, parts: Int, success: Boolean): Boolean? {
        val state = states[messageId] ?: return null
        if (state.finished) return null
        state.results[part] = success
        val decided = when {
            !success -> false
            state.results.size >= state.parts && state.results.values.all { it } -> true
            else -> null
        }
        if (decided != null) {
            state.finished = true
            states.remove(messageId)
        }
        return decided
    }
}
