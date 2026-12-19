package io.horizontalsystems.walletkit.core.adapters.zcash

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.FirstClassByteArray
import cash.z.ecc.android.sdk.model.TransactionId
import cash.z.ecc.android.sdk.model.TransactionOverview
import cash.z.ecc.android.sdk.model.TransactionState
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.Zip318Kind
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * What the memo journal's monthly report reads from the wallet: ZcashMemoJournalSource.monthEntries
 * over a transactions provider fed with SDK transaction overviews, as ZcashTransactionMemosTest
 * does, without a synchronizer behind it.
 */
class ZcashMemoJournalMonthEntriesTest {
    private val account = AccountUuid.new(ByteArray(16) { 1 })
    private val almaty = ZoneOffset.ofHours(5)
    private val december = YearMonth.of(2026, 12)

    // A synchronizer that answers only what the provider asks while storing a transaction
    private val synchronizer: Synchronizer =
        Proxy.newProxyInstance(Synchronizer::class.java.classLoader, arrayOf(Synchronizer::class.java)) { _, method, args ->
            when {
                method.name == "getMemos" -> emptyFlow<String>()
                method.name == "getRecipients" && args?.firstOrNull() is TransactionOverview -> emptyFlow<Any>()
                method.name == "getTransactionOutputs" && args?.firstOrNull() is TransactionOverview -> emptyList<Any>()
                else -> throw UnsupportedOperationException(method.name)
            }
        } as Synchronizer

    private fun at(utc: String) = Instant.parse(utc).epochSecond

    // A received transaction; [time] is its block time, null with [mined] false
    private fun received(n: Int, time: Long?, mined: Boolean = true) = TransactionOverview(
        TransactionId.new(FirstClassByteArray(ByteArray(32) { i -> if (i < 4) (n shr (8 * i)).toByte() else 9 })),
        if (mined) BlockHeight.new(3_000_000L + n) else null,
        null,
        if (mined) n.toLong() else null,
        null,
        false,
        Zatoshi(100_000),
        Zatoshi(0),
        Zatoshi(100_000),
        null,
        false,
        1,
        0,
        0,
        time,
        if (mined) TransactionState.Confirmed else TransactionState.Pending,
        false,
        0,
        Zatoshi(0),
        true,
        Zip318Kind.NOT_CLASSIFIED,
    )

    private fun source(overviews: List<TransactionOverview>): ZcashMemoJournalSource {
        val provider = ZcashTransactionsProvider(account, CoroutineScope(Dispatchers.Unconfined), synchronizer, { false })
        provider.onTransactions(overviews)
        return ZcashMemoJournalSource(provider, { 3_100_000L }, emptyFlow(), 8)
    }

    @Test
    fun theMonthHoldsItsMinedTransactionsFromLocalMidnightToLocalMidnight() {
        val source = source(
            listOf(
                received(1, at("2026-11-30T18:59:59Z")),
                received(2, at("2026-11-30T19:00:00Z")),
                received(3, at("2026-12-31T18:59:59Z")),
                received(4, at("2026-12-31T19:00:00Z")),
                received(5, null, mined = false),
            )
        )
        val times = source.monthEntries(december, almaty).map { it.timestamp }.toSet()
        assertEquals(setOf(at("2026-11-30T19:00:00Z"), at("2026-12-31T18:59:59Z")), times)
    }

    @Test
    fun aBusyMonthIsNotCutAtTheJournalsRowLimit() {
        val count = MemoJournal.MAX_ENTRIES + 1
        val first = at("2026-12-01T00:00:00Z")
        val source = source((1..count).map { received(it, first + it * 60L) })
        assertEquals(MemoJournal.MAX_ENTRIES, source.entries().size)
        assertEquals(count, source.monthEntries(december, almaty).size)
    }
}
