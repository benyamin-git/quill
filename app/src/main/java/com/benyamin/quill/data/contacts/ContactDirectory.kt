package com.benyamin.quill.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat

interface ContactLookup {
    fun nameFor(address: String): String?
}

data class ContactSuggestion(val name: String, val number: String)

class ContactDirectory(private val context: Context) : ContactLookup {
    @Volatile
    private var names: Map<String, String> = emptyMap()

    override fun nameFor(address: String): String? {
        val key = PhoneNumbers.lookupKey(address) ?: return null
        return names[key]
    }

    fun hasAccess(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /** One row per distinct number, ordered by display name. */
    fun suggestions(limit: Int = 300): List<ContactSuggestion> {
        if (!hasAccess()) return emptyList()
        val rows = ArrayList<ContactSuggestion>()
        try {
            context.contentResolver.query(
                Phone.CONTENT_URI,
                arrayOf(Phone.NUMBER, Phone.DISPLAY_NAME),
                null,
                null,
                "${Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val number = cursor.getString(0)?.trim().orEmpty()
                    val name = cursor.getString(1)?.trim().orEmpty()
                    if (number.isEmpty() || name.isEmpty()) continue
                    rows += ContactSuggestion(name = name, number = number)
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return rows
            .distinctBy { PhoneNumbers.normalize(it.number) }
            .take(limit)
    }

    /** Rebuilds the lookup-key cache; no permission means an empty map. */
    fun refresh() {
        if (!hasAccess()) {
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
                    val key = PhoneNumbers.lookupKey(cursor.getString(0) ?: continue) ?: continue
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
