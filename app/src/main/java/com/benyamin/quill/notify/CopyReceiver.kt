package com.benyamin.quill.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationManagerCompat
import com.benyamin.quill.MainActivity

class CopyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(EXTRA_CODE) ?: return
        NotificationManagerCompat.from(context).cancel(CODES)
        try {
            context.copySensitiveCode(code)
            vibrate(context)
        } catch (_: Exception) {
            // Background clipboard writes may be refused; finish the copy in-app.
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_CODE, code)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }

    private fun vibrate(context: Context) {
        try {
            val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
            vibrator.vibrate(
                VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        } catch (_: Exception) {
            // Haptics are best effort.
        }
    }
}
