package com.benyamin.quill.data.messaging

object ThreadClassifier {
    fun kindOf(address: String, contactName: String?, isService: Boolean): ThreadKind {
        val letters = address.any { it.isLetter() }
        return when {
            isService || letters -> ThreadKind.SERVICE
            !contactName.isNullOrBlank() -> ThreadKind.CONTACT
            else -> ThreadKind.UNKNOWN
        }
    }
}
