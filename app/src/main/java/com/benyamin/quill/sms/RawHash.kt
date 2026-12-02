package com.benyamin.quill.sms

import java.security.MessageDigest

/** Stable duplicate key for one SMS delivery. */
fun rawHash(sender: String, body: String, occurredAt: Long): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("$sender\n$body\n$occurredAt".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
