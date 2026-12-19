package io.horizontalsystems.walletkit.modules.zcashmemojournal

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import org.junit.Assert.assertEquals
import org.junit.Test

/** The memo a payment request builds is the donation the memo journal reads. */
class Aq1DonationMemoRoundTripTest {

    @Test
    fun generatedMemosParseAsTheSameDonation() {
        repeat(500) { i ->
            val code = Aq1DonationMemo.newDonorCode()
            val note = if (i % 2 == 0) "" else "note $i, Мысықтарға сәлем"
            assertEquals(
                FundMemo.Donation("baspana-almaty", code, note),
                FundMemo.parse(Aq1DonationMemo.build("baspana-almaty", code, note))
            )
        }
    }

    @Test
    fun checkSymbolIsTheOneTheParserVerifies() {
        repeat(500) {
            val code = Aq1DonationMemo.newDonorCode()
            assertEquals(code, FundMemo.normalizeCode(code + Aq1DonationMemo.checkSymbol(code)))
            // the code as displayed, dashes and check symbol included, reads back too
            assertEquals(code, FundMemo.normalizeCode(Aq1DonationMemo.displayCode(code).replace("-", "")))
        }
    }

    @Test
    fun displayedCodeIsFoundBySearch() {
        val code = Aq1DonationMemo.newDonorCode()
        val entry = MemoJournal.entry("tx", 1, 1, java.math.BigDecimal.ONE, listOf(Aq1DonationMemo.build("a", code)))
        assertEquals(listOf(entry), MemoJournal.filter(listOf(entry), code.lowercase()))
        assertEquals(code, MemoJournal.copyValue(entry))
    }
}
