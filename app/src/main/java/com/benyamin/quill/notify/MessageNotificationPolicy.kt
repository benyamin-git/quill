package com.benyamin.quill.notify

/**
 * A sender is a service when the address is alphanumeric (for example
 * `DIGIKALA`). Numeric senders without a saved contact are unknown and are
 * silent unless the unknown switch is on.
 */
object MessageNotificationPolicy {
    fun isService(address: String): Boolean = address.any { it.isLetter() }

    fun shouldPost(name: String?, address: String, notifyUnknown: Boolean): Boolean =
        !name.isNullOrBlank() || isService(address) || notifyUnknown
}
