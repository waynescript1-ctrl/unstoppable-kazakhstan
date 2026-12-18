package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Edge cases where the journal must read a memo exactly as the fund's reference parser
 * (`parse_memo` in the Ashyq Qor `core/memo.py`) does, so an auditor's ledger and the wallet's
 * journal agree. Expected values were taken from running that parser on the same strings.
 */
class FundMemoParityTest {
    private val key = "ABCDEFGHJKMNPQRS"
    private val digest = "a".repeat(64)

    @Test
    fun leadingNulIsNotTrimmed() {
        // memo_to_text drops trailing NULs only; str.strip() keeps a leading one
        assertEquals(
            FundMemo.Plain("AQ1|baspana-almaty|ABCDEFGH|x"),
            FundMemo.parse("\u0000AQ1|baspana-almaty|ABCDEFGH|x")
        )
    }

    @Test
    fun trailingNulsAreTrimmed() {
        assertEquals(
            FundMemo.Donation("baspana-almaty", "ABCDEFGH", "x"),
            FundMemo.parse("AQ1|baspana-almaty|ABCDEFGH|x\u0000\u0000")
        )
    }

    @Test
    fun donorCodeWithAsciiControlSpaceAround() {
        // normalize_donor_code strips every whitespace character, not only space and tab
        assertEquals(
            FundMemo.Donation("baspana-almaty", "ABCDEFGH", "note"),
            FundMemo.parse("AQ1|baspana-almaty|ABCDEFGH\r|note")
        )
        assertEquals(
            FundMemo.Donation("baspana-almaty", "ABCDEFGH", "note"),
            FundMemo.parse("AQ1|baspana-almaty|ABCDEFGH\u000b|note")
        )
    }

    @Test
    fun voteFieldsWithAsciiControlSpaceAround() {
        assertEquals(
            FundMemo.Vote("baspana-almaty", 1, "ABCDEFGH", true, 1, key),
            FundMemo.parse("AQ1|baspana-almaty|VOTE|P1|ABCDEFGH\u000b|yes|1.$key")
        )
        assertEquals(
            FundMemo.Vote("baspana-almaty", 1, "ABCDEFGH", true, 1, key),
            FundMemo.parse("AQ1|baspana-almaty|VOTE|P1\r|ABCDEFGH|yes|1.$key")
        )
    }

    @Test
    fun anchorProposalWithAsciiControlSpaceAround() {
        assertEquals(
            FundMemo.Anchor("baspana-almaty", 1, digest),
            FundMemo.parse("AQ1|baspana-almaty|PROP|P1\r|$digest")
        )
    }

    @Test
    fun nonAsciiSpaceInADonorCodeIsForeign() {
        // U+0085 is whitespace to Python too, but the first three fields must be ASCII
        assertEquals(
            FundMemo.Plain("AQ1|baspana-almaty|ABCDEFGH|x"),
            FundMemo.parse("AQ1|baspana-almaty|ABCDEFGH\u0085|x")
        )
    }
}
