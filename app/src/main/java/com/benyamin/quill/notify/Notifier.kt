package com.benyamin.quill.notify

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.LatestCode

interface Notifier {
    suspend fun code(code: LatestCode)
    suspend fun balance(event: BalanceEvent)
    suspend fun message(address: String, name: String, body: String, occurredAt: Long)
    suspend fun cancelMessage(address: String)
}

class NoopNotifier : Notifier {
    override suspend fun code(code: LatestCode) = Unit
    override suspend fun balance(event: BalanceEvent) = Unit
    override suspend fun message(address: String, name: String, body: String, occurredAt: Long) = Unit
    override suspend fun cancelMessage(address: String) = Unit
}
