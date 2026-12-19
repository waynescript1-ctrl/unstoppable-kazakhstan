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
import io.horizontalsystems.walletkit.modules.transactions.FilterTransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * The memo transaction details show for a Zcash transaction, read through the transactions
 * provider from what the SDK reports. Upstream kept only the SDK's first memo.
 */
class ZcashTransactionMemosTest {
    private val account = AccountUuid.new(ByteArray(16) { 1 })

    // A synchronizer that answers only what the provider asks while storing a transaction.
    private fun synchronizer(memos: List<String>): Synchronizer =
        Proxy.newProxyInstance(Synchronizer::class.java.classLoader, arrayOf(Synchronizer::class.java)) { _, method, args ->
            when {
                method.name == "getMemos" -> flowOf(*memos.toTypedArray())
                method.name == "getRecipients" && args?.firstOrNull() is TransactionOverview -> emptyFlow<Any>()
                method.name == "getTransactionOutputs" && args?.firstOrNull() is TransactionOverview -> emptyList<Any>()
                else -> throw UnsupportedOperationException(method.name)
            }
        } as Synchronizer

    private fun overview(sent: Boolean) = TransactionOverview(
        TransactionId.new(FirstClassByteArray(ByteArray(32) { 7 })),
        BlockHeight.new(3_000_000),
        null,
        0L,
        null,
        sent,
        Zatoshi(if (sent) 0 else 100_000),
        Zatoshi(if (sent) 110_000 else 0),
        Zatoshi(if (sent) 0 else 100_000),
        if (sent) Zatoshi(10_000) else null,
        false,
        if (sent) 1 else 2,
        if (sent) 1 else 0,
        2,
        1_700_000_000L,
        TransactionState.Confirmed,
        false,
        if (sent) 1 else 0,
        Zatoshi(0),
        true,
        Zip318Kind.NOT_CLASSIFIED,
    )

    private fun stored(memos: List<String>, sent: Boolean = false): ZcashTransaction = runBlocking {
        val provider = ZcashTransactionsProvider(account, CoroutineScope(Dispatchers.Unconfined), synchronizer(memos), { false })
        provider.onTransactions(listOf(overview(sent)))
        provider.getTransactions(null, FilterTransactionType.All, null, 10).single()
    }

    private fun shownMemo(memos: List<String>, sent: Boolean = false): String? = stored(memos, sent).memo

    // What the memo journal reads
    @Test
    fun everyMemo_isKeptInOutputOrder() {
        assertEquals(listOf("AQ1|a|QMG4K8YH|", "AQ1|b|E90QWA2D|"), stored(listOf("AQ1|a|QMG4K8YH|", "AQ1|b|E90QWA2D|")).memos)
    }

    @Test
    fun twoMemos_bothShown() {
        assertEquals("Order 17\n\nThank you", shownMemo(listOf("Order 17", "Thank you")))
    }

    @Test
    fun emptyMemoFirst_nextOneShown() {
        // A sent transaction's change output may come first, with no memo
        assertEquals("AQ1|baspana-almaty|QMG4K8YH|", shownMemo(listOf("", "AQ1|baspana-almaty|QMG4K8YH|"), sent = true))
    }

    @Test
    fun oneMemo_shownAsIs() {
        assertEquals("Order 17", shownMemo(listOf("Order 17")))
    }

    @Test
    fun noMemo_nothingShown() {
        assertNull(shownMemo(emptyList()))
        assertNull(shownMemo(listOf("", " ")))
    }
}
