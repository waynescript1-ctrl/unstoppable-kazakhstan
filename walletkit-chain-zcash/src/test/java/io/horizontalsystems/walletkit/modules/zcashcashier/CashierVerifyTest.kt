package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal

/** verifyPayments on made-up journals and devtool transcripts: what passes, what fails and why. */
class CashierVerifyTest {
    private val a = "a".repeat(64)
    private val b = "b".repeat(64)
    private val c = "c".repeat(64)
    private val d = "d".repeat(64)

    private fun tx(txid: String, height: Long?, vararg outputs: String) = buildString {
        appendLine(txid)
        appendLine(if (height == null) "     Mined: Unmined" else "     Mined: $height (2026-12-19 16:48:09.0 +00:00:00)")
        appendLine("    Amount:   0.001 TAZ")
        appendLine("  Fee paid:   0.00010000 TAZ")
        outputs.forEachIndexed { i, o -> append("  Output $i (Ironwood)\n$o") }
    }

    private fun received(value: String, memo: String) =
        "    Value:   $value TAZ\n    Received by account: x (shop)\n    To: utest1x\n    Memo: Memo::Text(\"$memo\")\n"

    private fun change(value: String, memo: String) = "    Value:   $value TAZ (Change)\n    Memo: Memo::Text(\"$memo\")\n"

    private val header = CashierZReport.HEADER.joinToString(",") + ",mined_heights\r\n"

    private fun row(n: Int, code: String, kzt: String, zec: String, status: String, txids: String, heights: String = "") =
        "order,$n,dukeni-almaty,$code,2026-12-19T16:40:00Z,$status,$kzt,,$zec,$zec,,yes,$txids,,,$zec,$heights\r\n"

    private val chain = "Transactions:\n" +
        tx(a, 100, received("0.00323821", "AQ1|dukeni-almaty|BWFVC0VA|#7 1000 KZT")) +
        tx(b, 110, received("0.00064231", "AQ1|dukeni-almaty|1J8Z0GXX|#12 400 KZT")) +
        tx(c, 105, received("0.00064231", "AQ1|dukeni-almaty|1J8Z0GXX|#12 400 KZT"), change("0.5", "AQ1|dukeni-almaty|BWFVC0VA|#7 1000 KZT"))

    private val journal = header +
        row(7, "BWFVC0VA", "1000", "0.00323821", "paid", a, "100") +
        row(12, "1J8Z0GXX", "400", "0.00128462", "paid", "$c;$b", "105;110")

    private fun check(journal: String, chain: String, tip: Long? = 120) =
        CashierVerify.check(JournalCsv.parse(journal), DevtoolListTx.parse(chain), tip)

    @Test
    fun aJournalThatMatchesTheChainPasses() {
        val report = check(journal, chain)
        assertEquals(listOf(true, true), report.orders.map { it.pass })
        assertEquals("PASS 2/2", report.summary)
        assertEquals(BigDecimal("0.00128462"), report.orders[1].paid)
        assertEquals(listOf(c, b), report.orders[1].payments.map { it.txid })
    }

    @Test
    fun changeIsNotAPayment() {
        val report = check(journal, chain)
        assertEquals(BigDecimal("0.00323821"), report.orders[0].paid)
    }

    @Test
    fun aJournalThatSaysPaidForAHalfFails() {
        val half = header + row(12, "1J8Z0GXX", "400", "0.00128462", "paid", b)
        val report = check(half, chain)
        assertEquals("FAIL 0/1", report.summary)
        assertTrue(report.orders[0].problems.toString(), report.orders[0].problems.any { "pays it, not in journal" in it })
        val onlyB = chain.substringBefore(c)
        val underpaid = check(half, onlyB).orders[0]
        assertEquals(ChainStatus.Underpaid, underpaid.status)
        assertTrue(underpaid.problems.toString(), underpaid.problems.any { "chain underpaid" in it })
    }

    @Test
    fun aRecordedAmountThatIsNotWhatCameFails() {
        val more = header + row(7, "BWFVC0VA", "1000", "0.00423821", "paid", a)
        assertFalse(check(more, chain).pass)
    }

    @Test
    fun aMemoForAnotherOrderNumberFails() {
        val chain = tx(a, 100, received("0.00323821", "AQ1|dukeni-almaty|BWFVC0VA|#8 1000 KZT"))
        val problems = check(header + row(7, "BWFVC0VA", "1000", "0.00323821", "paid", a), chain).orders[0].problems
        assertEquals(listOf("memo names order #8"), problems)
    }

    @Test
    fun aMemoWithAnotherTengeAmountFails() {
        val chain = tx(a, 100, received("0.00323821", "AQ1|dukeni-almaty|BWFVC0VA|#7 100 KZT"))
        assertEquals(listOf("memo names 100 KZT"), check(header + row(7, "BWFVC0VA", "1000", "0.00323821", "paid", a), chain).orders[0].problems)
    }

    @Test
    fun aTxidNotOnChainFails() {
        val made = header + row(7, "BWFVC0VA", "1000", "0.00323821", "paid", d)
        val problems = check(made, chain).orders[0].problems
        assertTrue(problems.toString(), problems.any { "dddddddd..dddddddd not seen" in it })
    }

    @Test
    fun anUnminedPaymentFails() {
        val chain = tx(a, null, received("0.00323821", "AQ1|dukeni-almaty|BWFVC0VA|#7 1000 KZT"))
        val check = check(header + row(7, "BWFVC0VA", "1000", "0.00323821", "paid", a), chain).orders[0]
        assertNull(check.payments[0].minedHeight)
        assertTrue(check.problems.toString(), check.problems.any { "not mined" in it })
    }

    @Test
    fun aWrongBlockAndTooFewConfirmationsFail() {
        val wrongBlock = header + row(7, "BWFVC0VA", "1000", "0.00323821", "paid", a, "99")
        assertEquals(listOf("no payment in block 99"), check(wrongBlock, chain).orders[0].problems)
        val report = CashierVerify.check(JournalCsv.parse(journal), DevtoolListTx.parse(chain), tipHeight = 105, minConfirmations = 10)
        assertEquals("FAIL 0/2", report.summary)
    }

    @Test
    fun anExpiredOrderWithNothingOnChainPassesAndOneWithAPaymentFails() {
        val expired = header + row(9, "CS5ZNJHB", "200", "0.0006524", "expired", "")
        assertTrue(check(expired, chain).pass)
        val paidAnyway = header + row(7, "BWFVC0VA", "1000", "0.00323821", "expired", "")
        assertEquals(listOf("journal says expired, chain has 0.00323821 ZEC"), check(paidAnyway, chain).orders[0].problems)
    }

    @Test
    fun aPaymentWithACodeNoOrderHasIsListedNotFailed() {
        val chain = chain + tx(d, 111, received("0.001", "AQ1|dukeni-almaty|ZZZZ0000|#99 300 KZT"))
        val report = check(journal, chain)
        assertTrue(report.pass)
        assertEquals(listOf(d), report.strangers.map { it.first.txid })
        assertTrue(CashierVerify.table(report).contains("not in journal: dddddddd..dddddddd block 111"))
    }

    @Test
    fun anotherShopsPaymentIsNeitherCountedNorListed() {
        val chain = chain + tx(d, 111, received("0.00323821", "AQ1|other-shop|BWFVC0VA|#7 1000 KZT"))
        val report = check(journal, chain)
        assertEquals(BigDecimal("0.00323821"), report.orders[0].paid)
        assertTrue(report.strangers.isEmpty())
    }

    @Test
    fun rustEscapesInMemosAreUndone() {
        assertEquals("a\"b\\c\nd é", DevtoolListTx.memoText("Memo::Text(\"a\\\"b\\\\c\\nd \\u{e9}\")"))
        assertNull(DevtoolListTx.memoText("Memo::Empty"))
    }

    @Test
    fun theCommandSaysPassOrFailWithItsExitCode() {
        val dir = kotlin.io.path.createTempDirectory("verify").toFile()
        try {
            val j = File(dir, "j.csv").apply { writeText("\uFEFF" + journal) }
            val ch = File(dir, "c.txt").apply { writeText(chain) }
            val ok = VerifyPayments.run(listOf("--journal", j.path, "--chain", ch.path))
            assertEquals(ok.output, VerifyPayments.EXIT_PASS, ok.code)
            assertTrue(ok.output, ok.output.endsWith("PASS 2/2"))
            val bad = File(dir, "b.csv").apply { writeText(header + row(7, "BWFVC0VA", "1000", "0.01", "paid", a)) }
            val fail = VerifyPayments.run(listOf("--journal", bad.path, "--chain", ch.path))
            assertEquals(VerifyPayments.EXIT_FAIL, fail.code)
            assertTrue(fail.output, fail.output.endsWith("FAIL 0/1"))
            assertEquals(VerifyPayments.EXIT_INPUT, VerifyPayments.run(listOf("--journal", File(dir, "none").path, "--chain", ch.path)).code)
            assertEquals(VerifyPayments.EXIT_INPUT, VerifyPayments.run(listOf("--journal", ch.path, "--chain", ch.path)).code)
            assertEquals(VerifyPayments.EXIT_INPUT, VerifyPayments.run(emptyList()).code)
        } finally {
            dir.deleteRecursively()
        }
    }
}
