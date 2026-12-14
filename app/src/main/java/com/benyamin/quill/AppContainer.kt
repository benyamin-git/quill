package com.benyamin.quill

import android.content.Context
import com.benyamin.quill.backfill.Backfiller
import com.benyamin.quill.data.QuillRepository
import com.benyamin.quill.data.contacts.ContactDirectory
import com.benyamin.quill.data.db.BalanceDao
import com.benyamin.quill.data.db.BlockedSenderDao
import com.benyamin.quill.data.db.ChargeDao
import com.benyamin.quill.data.db.CodeDao
import com.benyamin.quill.data.db.MessageDao
import com.benyamin.quill.data.db.QuillDatabase
import com.benyamin.quill.data.db.SenderDao
import com.benyamin.quill.data.db.ThreadSimDao
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.messaging.ProviderMessagingStore
import com.benyamin.quill.data.prefs.SettingsStore
import com.benyamin.quill.notify.AndroidNotifier
import com.benyamin.quill.permissions.PermissionMonitor
import com.benyamin.quill.sms.SmsIngestor
import com.benyamin.quill.sms.SmsRole
import com.benyamin.quill.sms.SmsSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    val database = QuillDatabase(context)
    val settings = SettingsStore(context)
    val contacts = ContactDirectory(context)
    val smsRole = SmsRole(context)
    val permissions = PermissionMonitor(context, smsRole)

    val senders = SenderDao(database)
    val balances = BalanceDao(database)
    val messages = MessageDao(database)
    val codes = CodeDao(database)
    val charges = ChargeDao(database)
    val blockedSenders = BlockedSenderDao(database)
    val threadSims = ThreadSimDao(database)

    val messaging: MessagingStore =
        ProviderMessagingStore(context, contacts, blockedSenders)

    val smsSender = SmsSender(context, messaging, blockedSenders, threadSims, smsRole)

    val repository = QuillRepository(
        senders, balances, messages, codes, blockedSenders, threadSims, database,
    )
    val notifier = AndroidNotifier(context, settings)
    val ingestor = SmsIngestor(
        senders, balances, messages, codes, charges, contacts, notifier,
        repository::bump,
    )
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val backfiller = Backfiller(context, ingestor, settings, repository::bump, appScope)
}
