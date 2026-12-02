package com.benyamin.quill.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat

interface ContactLookup {
    fun nameFor(address: String): String?
}

class ContactDirectory(private val context: Context) : ContactLookup {
    @Volatile
    private var names: Map<String, String> = emptyMap()

    override fun nameFor(address: String): String? {
        val key = PhoneNumbers.last10(address) ?: return null
        return names[key]
    }

    /** Rebuilds the last-10-digits cache; no permission means an empty map. */
    fun refresh() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            names = emptyMap()
            return
        }
        val result = HashMap<String, String>()
        try {
            context.contentResolver.query(
                Phone.CONTENT_URI,
                arrayOf(Phone.NUMBER, Phone.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val key = PhoneNumbers.last10(cursor.getString(0) ?: continue) ?: continue
                    val name = cursor.getString(1) ?: continue
                    result.putIfAbsent(key, name)
                }
            }
        } catch (_: SecurityException) {
            result.clear()
        }
        names = result
    }
}
