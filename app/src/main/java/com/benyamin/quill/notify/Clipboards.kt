package com.benyamin.quill.notify

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle

fun Context.copySensitiveCode(code: String) {
    val clip = ClipData.newPlainText("Code", code)
    clip.description.extras = PersistableBundle().apply {
        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

fun Context.copyMessage(text: String) {
    val clip = ClipData.newPlainText("Message", text)
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
