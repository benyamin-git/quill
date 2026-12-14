package com.benyamin.quill.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.benyamin.quill.QuillApplication
import kotlinx.coroutines.launch

/**
 * Declared for default-SMS eligibility. MMS is not supported: nothing is
 * downloaded or rendered. One notice is posted ever, tracked in DataStore.
 */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        if (intent.type != MMS_MIME) return
        // Never download: the role requires the receiver, not the feature.
        val container = (context.applicationContext as QuillApplication).container
        val pending = goAsync()
        container.appScope.launch {
            try {
                if (container.settings.mmsNoticeShown()) return@launch
                if (container.notifier.mmsUnsupported()) {
                    container.settings.markMmsNoticeShown()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val MMS_MIME = "application/vnd.wap.mms-message"
    }
}
