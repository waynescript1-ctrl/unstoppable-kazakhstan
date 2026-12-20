package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Base64

/** A refund by the receipt of a paid order: request, sent, confirmed; partial; never twice. */
class CashierRefundBookTest {
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 1_000, 1_900, 100)

    private fun payment(id: String, amount: String, confirmed: Boolean = true, shared: Boolean = false) =
        OrderPayment(id, order.shop, order.code, BigDecimal(amount), confirmed, if (confirmed) 1_030 else 0, if (confirmed) 101L else null, shared)

    private fun state(vararg payments: OrderPayment) = CashierMatch.state(order, payments.toList(), 1_100, tipHeight = 110)

    private val paid = state(payment(TX_PAY, "0.02"))

    private fun ok(result: CashierRefundBook.Result) = result as CashierRefundBook.Result.Ok

    private fun query(uri: String): Map<String, String> =
        uri.substringAfter('?').split('&').associate { it.substringBefore('=') to it.substringAfter('=') }

    @Test
    fun aRefundIsAZip321RequestToTheBuyerNamingTheOrderAndItsTransaction() {
        val result = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.02"), 2_000, SHOP_ADDRESS))
        assertTrue(result.uri.startsWith("zcash:$BUYER?"))
        val q = query(result.uri)
        assertEquals("0.02", q["amount"])
        val memo = String(Base64.getUrlDecoder().decode(q.getValue("memo")), Charsets.UTF_8)
        assertEquals("Refund dukeni-almaty #42 R1 of tx $TX_PAY", memo)
        assertEquals(listOf(TX_PAY), result.refund.sourceTxIds)
        assertEquals(RefundStage.Requested, result.refund.stage)
        assertEquals(BigDecimal("5000.00"), result.refund.amountKzt)
        assertTrue(memo.toByteArray().size <= ZcashRequestUri.MAX_MEMO_BYTES)
    }

    @Test
    fun aPartialRefundLeavesTheRestAndANeverPassesWhatWasPaid() {
        val first = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.005"), 2_000, SHOP_ADDRESS))
        assertEquals(OrderRefund.Partial, first.book.refundOf(paid))
        assertEquals(BigDecimal("0.015"), first.book.left(paid))
        // the whole amount again: refused, the rest is said
        val again = first.book.request(paid, BUYER, BigDecimal("0.02"), 2_100, SHOP_ADDRESS)
        assertEquals(CashierRefundBook.Result.TooMuch(BigDecimal("0.015")), again)
        val rest = ok(first.book.request(paid, BUYER, BigDecimal("0.015"), 2_200, SHOP_ADDRESS))
        assertEquals(OrderRefund.Full, rest.book.refundOf(paid))
        assertEquals(2, rest.refund.id)
        // a fully refunded order: not even one zatoshi more
        assertEquals(CashierRefundBook.Result.TooMuch(BigDecimal.ZERO), rest.book.request(paid, BUYER, CashierAmount.ZATOSHI, 2_300, SHOP_ADDRESS))
    }

    @Test
    fun theExtraOfAnOverpaidOrderIsRefundedAsItsOwnPart() {
        val over = state(payment(TX_PAY, "0.02"), payment(TX_PAY2, "0.006"))
        val extra = CashierRefund.extra(over)!!
        val result = ok(CashierRefundBook().request(over, BUYER, extra, 2_000, SHOP_ADDRESS))
        assertEquals(BigDecimal("0.006"), result.refund.amountZec)
        assertEquals(listOf(TX_PAY, TX_PAY2), result.refund.sourceTxIds)
        assertEquals(BigDecimal("0.02"), result.book.left(over))
    }

    @Test
    fun onlyMinedPaymentsOfOneOrderCanBeRefunded() {
        val book = CashierRefundBook()
        assertEquals(CashierRefundBook.Result.NotRefundable, book.request(state(), BUYER, BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.NotRefundable, book.request(state(payment(TX_PAY, "0.02", confirmed = false)), BUYER, BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.NotRefundable, book.request(state(payment(TX_PAY, "0.02", shared = true)), BUYER, BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        // an underpaid order: what was mined may be returned, not more
        val under = state(payment(TX_PAY, "0.01"))
        assertEquals(CashierRefundBook.Result.TooMuch(BigDecimal("0.01")), book.request(under, BUYER, BigDecimal("0.02"), 2_000, SHOP_ADDRESS))
        // an unmined extra note is not refundable yet
        assertEquals(BigDecimal("0.02"), book.left(state(payment(TX_PAY, "0.02"), payment(TX_PAY2, "0.01", confirmed = false))))
    }

    @Test
    fun badAmountsAndAddressesAreRefused() {
        val book = CashierRefundBook()
        assertEquals(CashierRefundBook.Result.BadAmount, book.request(paid, BUYER, BigDecimal.ZERO, 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.BadAmount, book.request(paid, BUYER, BigDecimal("-0.01"), 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.BadAmount, book.request(paid, BUYER, BigDecimal("0.000000001"), 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.BadAddress, book.request(paid, "", BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        assertEquals(CashierRefundBook.Result.BadAddress, book.request(paid, "hello", BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        // a testnet address for a mainnet shop
        assertEquals(CashierRefundBook.Result.BadAddress, book.request(paid, BUYER_TEST, BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
    }

    @Test
    fun aTransparentAddressGetsARequestWithoutAMemo() {
        val result = ok(CashierRefundBook().request(paid, T_ADDRESS, BigDecimal("0.01"), 2_000, SHOP_ADDRESS))
        assertEquals(null, query(result.uri)["memo"])
        assertEquals("0.01", query(result.uri)["amount"])
    }

    @Test
    fun theAddressComesFromALinkAMemoOrIsTyped() {
        assertEquals(BUYER, CashierRefundAddress.read("  $BUYER ", SHOP_ADDRESS))
        assertEquals(BUYER, CashierRefundAddress.read("zcash:$BUYER?amount=1", SHOP_ADDRESS))
        // an alphanumeric QR carries it in capitals
        assertEquals(BUYER, CashierRefundAddress.read(BUYER.uppercase(), SHOP_ADDRESS))
        assertEquals(BUYER, CashierRefundAddress.fromMemo("thanks! reply-to: $BUYER", SHOP_ADDRESS))
        assertNull(CashierRefundAddress.fromMemo("AQ1|dukeni-almaty|7KQ2M9XD|#42 5000 KZT", SHOP_ADDRESS))
        assertNull(CashierRefundAddress.fromMemo("reply-to: $BUYER_TEST", SHOP_ADDRESS))
        assertEquals(BUYER_TEST, CashierRefundAddress.fromMemo("reply-to: $BUYER_TEST", "utest1shopshopshopshopshopshop"))
    }

    @Test
    fun aRefundGoesRequestedSentConfirmedWithItsFee() {
        val requested = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.005"), 2_000, SHOP_ADDRESS)).book
        val sent = requested.markSent(1, TX_REFUND.uppercase())!!
        assertEquals(RefundStage.Sent, sent.refunds.single().stage)
        assertEquals(TX_REFUND, sent.refunds.single().sentTxId)
        // not mined yet: still sent
        val unmined = MemoJournal.entry(TX_REFUND, null, 0, BigDecimal("0.00515"), emptyList(), incoming = false)
        assertEquals(RefundStage.Sent, sent.confirm(listOf(unmined)).refunds.single().stage)
        val mined = MemoJournal.entry(TX_REFUND, 130, 5_000, BigDecimal("0.00515"), emptyList(), incoming = false)
        val confirmed = sent.confirm(listOf(mined)).refunds.single()
        assertEquals(RefundStage.Confirmed, confirmed.stage)
        assertEquals(130L, confirmed.minedHeight)
        assertEquals(5_000L, confirmed.minedAt)
        assertEquals(BigDecimal("0.00015"), confirmed.feeZec)
        assertTrue(Zip317Fee.isConventional(confirmed.feeZec!!))
    }

    @Test
    fun aTransactionThatTookOutLessOrCameInDoesNotConfirm() {
        val sent = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.005"), 2_000, SHOP_ADDRESS)).book.markSent(1, TX_REFUND)!!
        val less = MemoJournal.entry(TX_REFUND, 130, 5_000, BigDecimal("0.004"), emptyList(), incoming = false)
        assertEquals(RefundStage.Sent, sent.confirm(listOf(less)).refunds.single().stage)
        val incoming = MemoJournal.entry(TX_REFUND, 130, 5_000, BigDecimal("0.006"), emptyList(), incoming = true)
        assertEquals(RefundStage.Sent, sent.confirm(listOf(incoming)).refunds.single().stage)
    }

    @Test
    fun oneTransactionIsNeverTwoRefundsNorThePaymentItself() {
        val one = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.005"), 2_000, SHOP_ADDRESS))
        val two = ok(one.book.request(paid, BUYER, BigDecimal("0.005"), 2_100, SHOP_ADDRESS)).book
        val sent = two.markSent(1, TX_REFUND)!!
        assertNull(sent.markSent(2, TX_REFUND))
        assertNull(two.markSent(2, TX_PAY))
        assertNull(two.markSent(2, "not-a-txid"))
        // sent twice: the second time is refused
        assertNull(sent.markSent(1, TX_PAY2))
        assertNull(two.markSent(9, TX_REFUND))
    }

    @Test
    fun onlyARequestedRefundCanBeCancelledAndItsAmountIsFreed() {
        val one = ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.02"), 2_000, SHOP_ADDRESS)).book
        assertEquals(BigDecimal.ZERO, one.left(paid))
        val cancelled = one.cancel(1)!!
        assertEquals(BigDecimal("0.02"), cancelled.left(paid))
        assertEquals(OrderRefund.None, cancelled.refundOf(paid))
        // the id is never given again
        assertEquals(2, ok(cancelled.request(paid, BUYER, BigDecimal("0.01"), 2_100, SHOP_ADDRESS)).refund.id)
        assertNull(one.markSent(1, TX_REFUND)!!.cancel(1))
    }

    @Test
    fun theBookSurvivesJsonAndRefusesABrokenOne() {
        val book = ok(ok(CashierRefundBook().request(paid, BUYER, BigDecimal("0.005"), 2_000, SHOP_ADDRESS)).book
            .request(paid, BUYER, BigDecimal("0.001"), 2_100, SHOP_ADDRESS)).book
            .markSent(1, TX_REFUND)!!
            .confirm(listOf(MemoJournal.entry(TX_REFUND, 130, 5_000, BigDecimal("0.0051"), emptyList(), incoming = false)))
        val text = CashierRefundBookJson.encode(book)
        assertEquals(book, CashierRefundBookJson.decode(text))
        assertNull(CashierRefundBookJson.decode("{}"))
        assertNull(CashierRefundBookJson.decode(text.replace("\"Confirmed\"", "\"Requested\"")))
        assertNotNull(CashierRefundBookJson.decode(CashierRefundBookJson.encode(CashierRefundBook())))
    }

    private companion object {
        const val TX_PAY = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
        const val TX_PAY2 = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
        const val TX_REFUND = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        const val SHOP_ADDRESS = "u1shopshopshopshopshopshopshopshop"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"
        const val BUYER_TEST = "utest1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"
        const val T_ADDRESS = "t1Rv4exT7bqhZqi2j7xz8bUHDMxwosrjADU"
    }
}
