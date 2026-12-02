package com.benyamin.quill.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "quill_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val CODE_NOTIFICATIONS = booleanPreferencesKey("code_notifications")
        val BALANCE_NOTIFICATIONS = booleanPreferencesKey("balance_notifications")
        val SMS_BACKFILL_DONE = booleanPreferencesKey("sms_backfill_done")
        val CONTACTS_BACKFILL_DONE = booleanPreferencesKey("contacts_backfill_done")
    }

    val codeNotifications: Flow<Boolean> = context.settingsDataStore.data
        .map { it[Keys.CODE_NOTIFICATIONS] ?: true }

    val balanceNotifications: Flow<Boolean> = context.settingsDataStore.data
        .map { it[Keys.BALANCE_NOTIFICATIONS] ?: true }

    suspend fun setCodeNotifications(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CODE_NOTIFICATIONS] = enabled }
    }

    suspend fun setBalanceNotifications(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BALANCE_NOTIFICATIONS] = enabled }
    }

    suspend fun smsBackfillDone(): Boolean =
        context.settingsDataStore.data.first()[Keys.SMS_BACKFILL_DONE] ?: false

    suspend fun setSmsBackfillDone() {
        context.settingsDataStore.edit { it[Keys.SMS_BACKFILL_DONE] = true }
    }

    suspend fun contactsBackfillDone(): Boolean =
        context.settingsDataStore.data.first()[Keys.CONTACTS_BACKFILL_DONE] ?: false

    suspend fun setContactsBackfillDone() {
        context.settingsDataStore.edit { it[Keys.CONTACTS_BACKFILL_DONE] = true }
    }
}
