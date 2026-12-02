package com.benyamin.quill.notify

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.LatestCode

interface Notifier {
    suspend fun code(code: LatestCode)
    suspend fun balance(event: BalanceEvent)
}

class NoopNotifier : Notifier {
    override suspend fun code(code: LatestCode) = Unit
    override suspend fun balance(event: BalanceEvent) = Unit
}
