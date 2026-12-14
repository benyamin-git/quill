package com.benyamin.quill.notify

import com.benyamin.quill.data.contacts.PhoneNumbers

const val CODES = 1001
const val BALANCE = 1002
const val MMS_NOTICE = 1003
const val EXTRA_CODE = "com.benyamin.quill.extra.CODE"
const val EXTRA_THREAD_ID = "com.benyamin.quill.extra.THREAD_ID"
const val EXTRA_REPLY_ADDRESS = "com.benyamin.quill.extra.REPLY_ADDRESS"
const val KEY_REPLY_TEXT = "com.benyamin.quill.extra.REPLY_TEXT"
const val CHANNEL_CODES = "codes"
const val CHANNEL_BALANCE = "balance_v2" // v2: existing channels can't be raised to high
const val CHANNEL_MESSAGES = "messages"

const val GROUP_QUILL = "quill.notifications"

private const val MESSAGE_ID_BASE = 2000
private const val MESSAGE_ID_BUCKETS = 1_000_000

/**
 * One notification per contact: a newer text from the same number replaces
 * that contact's row instead of every message collapsing into one.
 */
fun messageNotificationId(address: String): Int {
    val key = PhoneNumbers.last10(address) ?: address
    return MESSAGE_ID_BASE + (key.hashCode() and 0x7FFFFFFF) % MESSAGE_ID_BUCKETS
}
