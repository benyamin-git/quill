package com.benyamin.quill.data.contacts

/** One key per sender: contact matching and the blocklist use the same form. */
object AddressKey {
    fun of(address: String): String = PhoneNumbers.normalize(address)
}
