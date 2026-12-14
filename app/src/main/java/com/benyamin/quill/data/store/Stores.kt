package com.benyamin.quill.data.store

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BankBalance
import com.benyamin.quill.data.model.BlockedSender
import com.benyamin.quill.data.model.Charge
import com.benyamin.quill.data.model.ContactMessage
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewBalance
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.model.NewMessage
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.Sender

interface SenderStore {
    suspend fun all(): List<Sender>
    suspend fun find(address: String): Sender?
    suspend fun insert(sender: NewSender): Long
    suspend fun delete(id: Long)
}

interface BalanceStore {
    suspend fun insert(event: NewBalance): Long
    suspend fun latestPerBank(): List<BankBalance>
    suspend fun previousBalance(bankId: String, before: Long): Long?
    suspend fun history(bankId: String): List<BalanceEvent>
    suspend fun count(): Int
    suspend fun prune(maxRows: Int)
}

interface MessageStore {
    suspend fun insert(message: NewMessage): Long
    suspend fun newest(limit: Int = 100): List<ContactMessage>
    suspend fun count(): Int
    suspend fun prune(maxRows: Int)
}

interface CodeStore {
    suspend fun replace(code: NewCode)
    suspend fun latest(): LatestCode?
}

interface ChargeStore {
    suspend fun insert(charge: NewCharge): Long
    suspend fun candidates(bankId: String, notBefore: Long, notAfter: Long): List<Charge>
    suspend fun markMatched(chargeId: Long, balanceId: Long)
    suspend fun prune(maxRows: Int)
}

interface BlockedSenderStore {
    suspend fun isBlocked(address: String): Boolean
    suspend fun block(address: String, label: String?)
    suspend fun unblock(address: String)
    suspend fun list(): List<BlockedSender>
    suspend fun count(): Int
}

interface ThreadSimStore {
    suspend fun subId(threadId: Long): Int?
    suspend fun remember(threadId: Long, subId: Int)
    suspend fun forget(threadId: Long)
}
