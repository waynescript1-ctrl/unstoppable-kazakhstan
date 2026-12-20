package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId
import java.util.Locale

/**
 * What a customer's wallet may do to the memo of an invoice. Words in any script and emoji in
 * the note, spaces and tabs around the fields, a lower-case or hyphenated code still pay the
 * order: only shop and code are matched. A code that only looks like the order's (Cyrillic or
 * full-width letters, a letter outside the code's alphabet, one symbol off) pays nothing and is
 * listed as money without an order, never lost. The Latin O, I and L read as 0, 1 and 1 on
 * purpose: they are the same symbol in the code's alphabet (Crockford base32).
 */
class CashierMemoTextTest {
    private val rate = BigDecimal("250000")
    private val issued = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), rate, CODE, ISSUED, HEIGHT)!!
    private val ledger = issued.first
    private val order = issued.second

    private fun bookFor(memo: String): CashierBook {
        val entries = listOf(MemoJournal.entry("t", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf(memo)))
        return CashierDay.book(ledger, entries, ISSUED + 60, ALMATY, HEIGHT + 2)
    }

    @Test
    fun aMemoWithEmojiCyrillicOrKazakhLettersInTheNoteStillPaysItsOrder() {
        for (note in listOf("#1 5000 KZT 🙏😊", "рахмет, дүкен! Қазақстан", "спасибо 🇰🇿", "ұлы ғ қ ң ө ү һ і")) {
            val book = bookFor("AQ1|$SHOP|$CODE|$note")
            assertEquals(note, OrderStatus.Paid, book.orders.single().status)
            assertEquals(note, emptyList<UnmatchedPayment>(), book.unmatched)
        }
    }

    @Test
    fun onAPhoneInTurkishOrAzerbaijaniAMemoInCapitalsStillPaysItsOrder() {
        // there a capital I lowers to a dotless ı: the shop's name must be compared without the phone's language
        val default = Locale.getDefault()
        try {
            for (language in listOf("tr", "az")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                val book = bookFor("AQ1|DUKENI-ALMATY|$CODE|#1 5000 KZT")
                assertEquals(language, OrderStatus.Paid, book.orders.single().status)
                assertEquals(language, emptyList<UnmatchedPayment>(), book.unmatched)
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun spacesTabsCaseAndHyphensAroundTheCodeStillPayItsOrder() {
        val memos = listOf(
            "  AQ1 | $SHOP |  $CODE  | #1 5000 KZT",
            "aq1|DUKENI-ALMATY|\t7kq2m9xd\t|рахмет",
            "AQ1|$SHOP|7KQ2-M9XD|",
            "\nAQ1|$SHOP|7KQ2 M9XD|😊\n",
        )
        for (memo in memos) {
            val book = bookFor(memo)
            assertEquals(memo, OrderStatus.Paid, book.orders.single().status)
            assertEquals(memo, emptyList<UnmatchedPayment>(), book.unmatched)
        }
    }

    @Test
    fun aCodeThatOnlyLooksLikeTheOrdersPaysNothingAndIsListed() {
        val lookAlikes = mapOf(
            // Cyrillic К and М in the code, Cyrillic А in the prefix, full-width 7
            "AQ1|$SHOP|7\u041aQ2\u041c9XD|" to UnmatchedReason.NoOrderMemo,
            "\u0410Q1|$SHOP|$CODE|" to UnmatchedReason.NoOrderMemo,
            "AQ1|$SHOP|\uff17KQ2M9XD|" to UnmatchedReason.NoOrderMemo,
            // U is not in the code's alphabet; a no-break space makes the field not plain text
            "AQ1|$SHOP|7KQ2M9XU|" to UnmatchedReason.NoOrderMemo,
            "AQ1|$SHOP|\u00a0$CODE|" to UnmatchedReason.NoOrderMemo,
            // a well-formed code one symbol off is another order of this shop
            "AQ1|$SHOP|7KQ2M9XE|" to UnmatchedReason.UnknownOrder,
            // the order's own note without its code names no order
            "#1 5000 KZT" to UnmatchedReason.NoOrderMemo,
        )
        for ((memo, reason) in lookAlikes) {
            val book = bookFor(memo)
            assertEquals(memo, OrderStatus.Waiting, book.orders.single().status)
            val listed = book.unmatched.single()
            assertEquals(memo, reason, listed.reason)
            assertEquals(memo, 0, BigDecimal("0.02").compareTo(listed.amount))
        }
    }

    @Test
    fun theLatinLettersOIAndLAreTheSameSymbolsAsTheDigitsInACode() {
        // 05VA0QHP written with the letter O pays the order with that code
        val (withB, b) = ledger.issue(BigDecimal("5000"), rate, "05VA0QHP", ISSUED, HEIGHT)!!
        val entries = listOf(MemoJournal.entry("t", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf("AQ1|$SHOP|o5vaOqhp|")))
        val book = CashierDay.book(withB, entries, ISSUED + 60, ALMATY, HEIGHT + 2)
        assertEquals(OrderStatus.Paid, book.orders.single { it.order.code == b.code }.status)
        assertEquals(OrderStatus.Waiting, book.orders.single { it.order.code == order.code }.status)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val CODE = "7KQ2M9XD"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
