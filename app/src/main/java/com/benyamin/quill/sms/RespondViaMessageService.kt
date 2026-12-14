package com.benyamin.quill.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.benyamin.quill.AppContainer
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.launch

/**
 * System "reply via message" hook. Blocked senders and a missing role are a
 * silent no-op by design.
 */
class RespondViaMessageService : Service() {
    private val container: AppContainer
        get() = (application as QuillApplication).container

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val address = intent.data?.schemeSpecificPart
            ?.removePrefix("//")
            ?.substringBefore('?')
            ?.substringBefore(';')
            ?.trim()
            .orEmpty()
        val body = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val container = container
        container.appScope.launch {
            try {
                if (address.isNotEmpty()) {
                    container.smsSender.send(address, body)
                }
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }
}
