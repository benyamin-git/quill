package com.benyamin.quill.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.model.BalanceKind
import com.benyamin.quill.data.model.NewBalance
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.model.NewMessage
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.SenderSource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuillDatabaseTest {
    private lateinit var db: QuillDatabase
    private lateinit var senders: SenderDao
    private lateinit var balances: BalanceDao
    private lateinit var messages: MessageDao
    private lateinit var codes: CodeDao
    private lateinit var charges: ChargeDao

    @Before
    fun setUp() {
        db = QuillDatabase(ApplicationProvider.getApplicationContext<Context>(), null)
        senders = SenderDao(db)
        balances = BalanceDao(db)
        messages = MessageDao(db)
        codes = CodeDao(db)
        charges = ChargeDao(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun sender(address: String) = NewSender(
        address = address,
        label = "Bank Melli",
        bankId = "bank-melli",
        bankLabel = "Bank Melli",
        source = SenderSource.DISCOVERED,
    )

    private fun balance(
        hash: String,
        at: Long,
        bank: String = "bank-melli",
        balance: Long = 1_000,
    ) = NewBalance(
        bankId = bank,
        bankLabel = bank,
        kind = BalanceKind.PURCHASE,
        deltaRial = -100,
        balanceRial = balance,
        merchant = null,
        account = null,
        occurredAt = at,
        sender = "9830",
        rawHash = hash,
    )

    private fun message(hash: String, at: Long) = NewMessage(
        address = "0912",
        name = "Ada",
        body = "body $at",
        occurredAt = at,
        rawHash = hash,
    )

    private fun code(value: String, at: Long) = NewCode(
        bankId = "bank-melli",
        bankLabel = "Bank Melli",
        code = value,
        merchant = null,
        amountRial = null,
        occurredAt = at,
        rawHash = "code-$at",
    )

    @Test
    fun sendersInsertFindDeleteAndRejectCaseDuplicate() = runBlocking {
        val id = senders.insert(sender("Bank-ABC"))
        assertTrue(id > 0)
        assertEquals("Bank-ABC", senders.find(" bank-abc ")?.address)
        assertEquals(-1L, senders.insert(sender("BANK-abc")))
        assertEquals(1, senders.all().size)

        senders.delete(id)
        assertNull(senders.find("Bank-ABC"))
    }

    @Test
    fun duplicateBalanceHashIsIgnored() = runBlocking {
        assertTrue(balances.insert(balance("h1", 100)) > 0)
        assertEquals(-1L, balances.insert(balance("h1", 200)))
        assertEquals(1, balances.count())
    }

    @Test
    fun latestPerBankReturnsNewestOnePerBank() = runBlocking {
        balances.insert(balance("a1", 100, "bank-a", 1_000))
        balances.insert(balance("a2", 200, "bank-a", 2_000))
        balances.insert(balance("b1", 150, "bank-b", 3_000))

        val latest = balances.latestPerBank()

        assertEquals(listOf("bank-a", "bank-b"), latest.map { it.bankId })
        assertEquals(2_000L, latest[0].balanceRial)
        assertEquals(3_000L, latest[1].balanceRial)
    }

    @Test
    fun previousBalanceUsesOnlyEarlierRows() = runBlocking {
        balances.insert(balance("a1", 100, balance = 1_000))
        balances.insert(balance("a2", 200, balance = 2_000))

        assertEquals(1_000L, balances.previousBalance("bank-melli", 200))
        assertNull(balances.previousBalance("bank-melli", 100))
    }

    @Test
    fun balancePruneKeepsNewest200() = runBlocking {
        repeat(205) { i -> balances.insert(balance("h$i", i.toLong())) }

        balances.prune(200)

        assertEquals(200, balances.count())
        val history = balances.history("bank-melli")
        assertEquals(204L, history.first().occurredAt)
        assertEquals(5L, history.last().occurredAt)
    }

    @Test
    fun messagePruneKeepsNewest100() = runBlocking {
        repeat(105) { i -> messages.insert(message("m$i", i.toLong())) }

        messages.prune(100)

        val newest = messages.newest(200)
        assertEquals(100, messages.count())
        assertEquals(104L, newest.first().occurredAt)
        assertEquals(5L, newest.last().occurredAt)
    }

    @Test
    fun codeAlwaysKeepsOnlyTheLatest() = runBlocking {
        codes.replace(code("1111", 100))
        codes.replace(code("2222", 200))

        assertEquals("2222", codes.latest()?.code)
        db.readableDatabase.query("codes", null, null, null, null, null, null).use {
            assertEquals(1, it.count)
        }
    }

    @Test
    fun codeReplacementKeepsOnlyTheLatestByTime() = runBlocking {
        codes.replace(code("1111", 200))
        codes.replace(code("2222", 100))

        assertEquals("1111", codes.latest()?.code)
        assertEquals(200L, codes.latest()?.occurredAt)
    }

    @Test
    fun chargeMatchRemovesItFromCandidates() = runBlocking {
        val id = charges.insert(
            NewCharge("bank-melli", 3_790_000, "اسنپ", 1_000, "c1"),
        )
        assertTrue(id > 0)

        val before = charges.candidates("bank-melli", 0, 2_000)
        assertEquals(1, before.size)
        assertEquals("اسنپ", before.first().merchant)

        charges.markMatched(id, 42)
        assertTrue(charges.candidates("bank-melli", 0, 2_000).isEmpty())
    }

    @Test
    fun clearHistoryKeepsSendersAndTheCode() = runBlocking {
        senders.insert(sender("9830"))
        balances.insert(balance("h1", 100))
        messages.insert(message("m1", 100))
        codes.replace(code("0162622", 100))

        db.clearHistory()

        assertEquals(0, balances.count())
        assertEquals(0, messages.count())
        assertEquals(1, senders.all().size)
        assertNotNull(codes.latest())
    }
}
