package com.benyamin.quill.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Declared for default-SMS eligibility. MMS is not supported: nothing is
 * downloaded or rendered, and the once-ever notice lands with the notification
 * work. A blocked sender still never reaches this receiver with content.
 */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        if (intent.type != MMS_MIME) return
        // Never download: the role requires the receiver, not the feature.
    }

    private companion object {
        const val MMS_MIME = "application/vnd.wap.mms-message"
    }
}
