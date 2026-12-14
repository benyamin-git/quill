package com.benyamin.quill.sms

import com.benyamin.quill.data.model.BalanceKind
import com.benyamin.quill.data.model.IngestResult
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.SenderSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SmsIngestorTest {
    private lateinit var senders: FakeSenderStore
    private lateinit var balances: FakeBalanceStore
    private lateinit var codes: FakeCodeStore
    private lateinit var charges: FakeChargeStore
    private lateinit var notifier: FakeNotifier
    private lateinit var ingestor: SmsIngestor
    private var revisions = 0

    private val now = 1_800_000_000_000L

    private fun fixture(name: String): String = javaClass.getResource("/sms/$name")!!.readText()
    private val otp get() = fixture("bank-melli-otp.txt")
    private val confirmation get() = fixture("bank-melli-balance.txt")

    @Before
    fun setUp() {
        senders = FakeSenderStore()
        balances = FakeBalanceStore()
        codes = FakeCodeStore()
        charges = FakeChargeStore()
        notifier = FakeNotifier()
        revisions = 0
        ingestor = SmsIngestor(
            senders, balances, codes, charges, FakeContacts(),
            notifier,
        ) { revisions++ }
    }

    private suspend fun addBankSender(address: String = "9830") {
        senders.insert(
            NewSender(address, "Bank Melli", "bank-melli", "Bank Melli", SenderSource.DISCOVERED),
        )
    }

    @Test
    fun `stores an OTP from a known sender and notifies once`() = runBlocking {
        addBankSender()

        val result = ingestor.ingest("9830", otp, now, notify = true)

        assertEquals(IngestResult.CODE, result)
        assertEquals("0162622", codes.latestCode?.code)
        assertEquals(1, charges.items.size)
        assertEquals(0, balances.count())
        assertEquals(1, notifier.codes.size)
        assertEquals(0, notifier.balances.size + notifier.messages.size)
        assertEquals(1, revisions)
    }

    @Test
    fun `pairs a confirmation with its OTP merchant`() = runBlocking {
        addBankSender()

        ingestor.ingest("9830", otp, now, notify = false)
        val result = ingestor.ingest("9830", confirmation, now + 60_000, notify = true)

        assertEquals(IngestResult.BALANCE, result)
        val balance = balances.items.single()
        assertEquals("اسنپ", balance.merchant)
        assertEquals(-3_790_000L, balance.deltaRial)
        assertEquals(BalanceKind.PURCHASE, balance.kind)
        assertEquals(1, notifier.balances.size)
        assertTrue(charges.items.single().matched)
    }

    @Test
    fun `discovers an unknown Bank Melli sender`() = runBlocking {
        val result = ingestor.ingest("9831", otp, now, notify = false)

        assertEquals(IngestResult.CODE, result)
        assertEquals(1, senders.items.size)
        assertEquals("bank-melli", senders.items.single().bankId)
        assertEquals("0162622", codes.latestCode?.code)
    }

    @Test
    fun `discards an unknown non-template sender`() = runBlocking {
        val result = ingestor.ingest("0912", "hello there", now, notify = true)

        assertEquals(IngestResult.IGNORED, result)
        assertEquals(0, senders.items.size)
        assertEquals(0, notifier.codes.size + notifier.balances.size + notifier.messages.size)
    }

    @Test
    fun `classifies a saved contact message without storing it`() = runBlocking {
        ingestor = SmsIngestor(
            senders, balances, codes, charges,
            FakeContacts(mapOf("0912" to "Ada")), notifier,
        ) { revisions++ }

        val result = ingestor.ingest("0912", "see you soon", now, notify = true)

        assertEquals(IngestResult.CONTACT, result)
        // The provider owns the row; delivery receivers post the card.
        assertEquals(0, notifier.messages.size)
        assertEquals(0, notifier.codes.size + notifier.balances.size)
        assertEquals(1, revisions)
    }

    @Test
    fun `discards a contact number when contacts cannot be read`() = runBlocking {
        val result = ingestor.ingest("0912", "see you soon", now, notify = true)

        assertEquals(IngestResult.IGNORED, result)
    }

    @Test
    fun `duplicate delivery stores bank rows once`() = runBlocking {
        addBankSender()

        ingestor.ingest("9830", otp, now, notify = true)
        val second = ingestor.ingest("9830", otp, now, notify = true)

        assertEquals(IngestResult.CODE, second)
        assertEquals(1, charges.items.size)
        assertEquals(1, notifier.codes.size)
        assertEquals(1, revisions)
    }

    @Test
    fun `backfill stores rows without notifying`() = runBlocking {
        addBankSender()
        ingestor = SmsIngestor(
            senders, balances, codes, charges,
            FakeContacts(mapOf("0912" to "Ada")), notifier,
        ) { revisions++ }

        ingestor.ingest("9830", otp, now, notify = false)
        ingestor.ingest("9830", confirmation, now + 60_000, notify = false)

        assertEquals(1, balances.count())
        assertEquals(1, charges.items.size)
        assertEquals(0, notifier.codes.size + notifier.balances.size + notifier.messages.size)
    }

    @Test
    fun `re-ingesting the inbox repairs a stale code card`() = runBlocking {
        addBankSender()
        val bodies = (1..25).map { n ->
            "بانک ملی ایران\nخرید\nفروشگاه $n\nمبلغ ${n}000\nرمز ${1_000_000 + n}"
        }
        val times = bodies.indices.map { now + it * 60_000L }
        // The state after v0.1.0's second backfill: recent charges exist and
        // the card sits on the newest code outside the 20-charge window.
        for (i in 5 until 25) {
            charges.insert(
                NewCharge(
                    "bank-melli", (i + 1) * 1_000L, null, times[i],
                    rawHash("9830", bodies[i], times[i]),
                ),
            )
        }
        codes.replace(
            NewCode(
                "bank-melli", "Bank Melli", "1000005", null, 6_000, times[4],
                rawHash("9830", bodies[4], times[4]),
            ),
        )

        bodies.forEachIndexed { i, body ->
            ingestor.ingest("9830", body, times[i], notify = false)
        }

        assertEquals("1000025", codes.latestCode?.code)
    }

    @Test
    fun `an older code cannot replace the latest code`() = runBlocking {
        addBankSender()
        val newest = "بانک ملی ایران\nخرید\nفروشگاه 2\nمبلغ 2,000\nرمز 2000002"
        val older = "بانک ملی ایران\nخرید\nفروشگاه 1\nمبلغ 1,000\nرمز 1000001"

        ingestor.ingest("9830", newest, now, notify = false)
        ingestor.ingest("9830", older, now - 60_000, notify = false)

        assertEquals("2000002", codes.latestCode?.code)
    }

    @Test
    fun `an old OTP leaves the confirmation with the bank label`() = runBlocking {
        addBankSender()

        ingestor.ingest("9830", otp, now - 16 * 60_000, notify = false)
        ingestor.ingest("9830", confirmation, now, notify = false)

        assertEquals("Bank Melli", balances.items.single().merchant)
    }

    @Test
    fun `a malformed bank message changes nothing`() = runBlocking {
        addBankSender()

        val result = ingestor.ingest("9830", "بانک ملی ایران\nجشنواره وام", now, notify = true)

        assertEquals(IngestResult.IGNORED, result)
        assertEquals(0, balances.count())
        assertNull(codes.latestCode)
        assertEquals(0, revisions)
    }

    @Test
    fun `an unknown malformed Bank Melli message stores no sender`() = runBlocking {
        val result = ingestor.ingest("9831", "بانک ملی ایران\nجشنواره وام", now, notify = true)

        assertEquals(IngestResult.IGNORED, result)
        assertEquals(0, senders.items.size)
    }

    @Test
    fun `a saved contact code stores the code and the message`() = runBlocking {
        ingestor = SmsIngestor(
            senders, balances, codes, charges,
            FakeContacts(mapOf("0912" to "Ada")), notifier,
        ) { revisions++ }

        val result = ingestor.ingest("0912", "Your code is 445566", now, notify = true)

        assertEquals(IngestResult.CODE, result)
        assertEquals("445566", codes.latestCode?.code)
        assertEquals("Ada", codes.latestCode?.bankLabel)
        assertEquals("otp:0912", codes.latestCode?.bankId)
        assertEquals(1, notifier.codes.size)
        assertEquals(0, notifier.messages.size)
        assertEquals(0, senders.items.size)
    }

    @Test
    fun `an unknown sender code stores no sender and no message`() = runBlocking {
        val result = ingestor.ingest(
            "2000", "Your verification code is 998877", now, notify = true,
        )

        assertEquals(IngestResult.CODE, result)
        assertEquals("998877", codes.latestCode?.code)
        assertEquals("2000", codes.latestCode?.bankLabel)
        assertEquals("otp:2000", codes.latestCode?.bankId)
        assertEquals(0, senders.items.size)
        assertEquals(1, notifier.codes.size)
        assertEquals(0, notifier.messages.size + notifier.balances.size)
    }

    @Test
    fun `a newer unknown sender code takes the card from a bank code`() = runBlocking {
        addBankSender()
        ingestor.ingest("9830", otp, now, notify = false)

        val result = ingestor.ingest(
            "2000", "Your verification code is 998877", now + 60_000, notify = false,
        )

        assertEquals(IngestResult.CODE, result)
        assertEquals("998877", codes.latestCode?.code)
        assertEquals("2000", codes.latestCode?.bankLabel)
    }

    @Test
    fun `an alphanumeric sender id is the code source`() = runBlocking {
        val result = ingestor.ingest("DIGIKALA", "کد ورود شما 4567", now, notify = true)

        assertEquals(IngestResult.CODE, result)
        assertEquals("4567", codes.latestCode?.code)
        assertEquals("DIGIKALA", codes.latestCode?.bankLabel)
        assertEquals("otp:digikala", codes.latestCode?.bankId)
        assertEquals(0, senders.items.size)
        assertEquals(1, notifier.codes.size)
    }
}
