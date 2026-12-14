package com.benyamin.quill.notify

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.LatestCode

interface Notifier {
    suspend fun code(code: LatestCode)
    suspend fun balance(event: BalanceEvent)

    /**
     * One card per address. [name] is null when the sender is not a saved
     * contact; the card then titles itself with the raw address. [threadId]
     * lets the tap open that conversation.
     */
    suspend fun message(
        address: String,
        name: String?,
        body: String,
        occurredAt: Long,
        threadId: Long? = null,
    )

    suspend fun cancelMessage(address: String)

    /** Posts the once-ever MMS notice; false when it could not be posted. */
    suspend fun mmsUnsupported(): Boolean
}

class NoopNotifier : Notifier {
    override suspend fun code(code: LatestCode) = Unit
    override suspend fun balance(event: BalanceEvent) = Unit
    override suspend fun message(
        address: String,
        name: String?,
        body: String,
        occurredAt: Long,
        threadId: Long?,
    ) = Unit

    override suspend fun cancelMessage(address: String) = Unit
    override suspend fun mmsUnsupported(): Boolean = false
}
