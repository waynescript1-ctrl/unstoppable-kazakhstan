package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FundMemoTest {

    private val digest = "fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419"

    @Test
    fun donationWithNote() {
        assertEquals(
            FundMemo.Donation("baspana-almaty", "7KQ2M9XD", "for the shelter"),
            FundMemo.parse("AQ1|baspana-almaty|7KQ2M9XD|for the shelter")
        )
    }

    @Test
    fun donationWithEmptyOrMissingNote() {
        val expected = FundMemo.Donation("baspana-almaty", "7KQ2M9XD", "")
        assertEquals(expected, FundMemo.parse("AQ1|baspana-almaty|7KQ2M9XD|"))
        assertEquals(expected, FundMemo.parse("AQ1|baspana-almaty|7KQ2M9XD"))
    }

    @Test
    fun donationToleratesCaseDashesAndConfusableLetters() {
        assertEquals(
            FundMemo.Donation("auyl-mektep", "05VA0QHP", "Мысықтарға сәлем"),
            FundMemo.parse(" aq1 | Auyl-Mektep | o5va-oqhp | Мысықтарға   сәлем ")
        )
    }

    @Test
    fun donationNoteMayContainSeparator() {
        assertEquals(
            FundMemo.Donation("a", "7KQ2M9XD", "x | y"),
            FundMemo.parse("AQ1|a|7KQ2M9XD|x | y")
        )
    }

    @Test
    fun donorCodeCheckSymbolIsVerified() {
        assertEquals(FundMemo.Donation("baspana-almaty", "7KQ2M9XD", "x"), FundMemo.parse("AQ1|baspana-almaty|7KQ2M9XDF|x"))
        assertTrue(FundMemo.parse("AQ1|baspana-almaty|7KQ2M9XDZ|x") is FundMemo.Plain)
    }

    @Test
    fun spendWithAndWithoutProposal() {
        assertEquals(
            FundMemo.Spend("auyl-mektep", null, "invoice 118, 40 books"),
            FundMemo.parse("AQ1|auyl-mektep|OUT|invoice 118, 40 books")
        )
        assertEquals(
            FundMemo.Spend("baspana-almaty", 1, "receipt 12, dog food 10 kg"),
            FundMemo.parse("AQ1|baspana-almaty|OUT|P1|receipt 12, dog food 10 kg")
        )
        assertEquals(FundMemo.Spend("baspana-almaty", 7, "receipt"), FundMemo.parse("AQ1|baspana-almaty|OUT|p7 | receipt"))
        assertEquals(FundMemo.Spend("baspana-almaty", null, "P1"), FundMemo.parse("AQ1|baspana-almaty|OUT|P1"))
    }

    @Test
    fun vote() {
        assertEquals(
            FundMemo.Vote("baspana-almaty", 1, "05VA0QHP", true, 0, "7NS9NANXQWWV3HWA"),
            FundMemo.parse("AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA")
        )
        assertEquals(
            FundMemo.Vote("baspana-almaty", 1, "05VA0QHP", false, 1, "N287TZHAERKN66K9"),
            FundMemo.parse("AQ1|baspana-almaty|VOTE|1|05VA0QHP|NO|1.n287tzhaerkn66k9")
        )
    }

    @Test
    fun malformedVotesArePlain() {
        listOf(
            "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|maybe|0.7NS9NANXQWWV3HWA",
            "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA|extra",
            "AQ1|baspana-almaty|VOTE|P0|05VA0QHP|yes|0.7NS9NANXQWWV3HWA",
            "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|1000.7NS9NANXQWWV3HWA",
            "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.SHORT",
        ).forEach { assertTrue(it, FundMemo.parse(it) is FundMemo.Plain) }
    }

    @Test
    fun anchor() {
        assertEquals(FundMemo.Anchor("baspana-almaty", 1, digest), FundMemo.parse("AQ1|baspana-almaty|PROP|P1|$digest"))
    }

    @Test
    fun malformedAnchorsArePlain() {
        assertTrue(FundMemo.parse("AQ1|baspana-almaty|PROP|P1|abc") is FundMemo.Plain)
        assertTrue(FundMemo.parse("AQ1|baspana-almaty|PROP|P1|${digest.uppercase()}") is FundMemo.Plain)
    }

    @Test
    fun plainText() {
        assertEquals(FundMemo.Plain("Thanks for lunch"), FundMemo.parse("Thanks for lunch"))
        assertEquals(FundMemo.Plain("AQ2|a|7KQ2M9XD|x"), FundMemo.parse("AQ2|a|7KQ2M9XD|x"))
        assertTrue(FundMemo.parse("AQ1|Bad Slug|7KQ2M9XD|x") is FundMemo.Plain)
        assertTrue(FundMemo.parse("AQ1|a") is FundMemo.Plain)
    }

    @Test
    fun emptyAndBlankMemos() {
        assertEquals(FundMemo.Empty, FundMemo.parse(null))
        assertEquals(FundMemo.Empty, FundMemo.parse(""))
        assertEquals(FundMemo.Empty, FundMemo.parse("  \u0000\u0000 \n"))
    }

    @Test
    fun replacementAndControlCharactersNeverCrash() {
        val text = "bad � bytes \u0007 ​‮ end"
        val memo = FundMemo.parse(text)
        assertEquals(FundMemo.Plain("bad � bytes end"), memo)
        // A lone surrogate, as a broken decoder may leave
        assertTrue(FundMemo.parse("x\uD800y") is FundMemo.Plain)
    }

    @Test
    fun oversizeTextIsPlainEvenWhenItLooksLikeAq1() {
        val big = "AQ1|a|7KQ2M9XD|" + "я".repeat(300)
        assertTrue(big.toByteArray().size > 512)
        val memo = FundMemo.parse(big)
        assertTrue(memo is FundMemo.Plain)
    }

    @Test
    fun displayCollapsesWhitespace() {
        assertEquals("a b c", FundMemo.display("  a \t b\n\nc  "))
    }

    @Test
    fun aq1MemoOfExactly512BytesWithKazakhNoteIsRead() {
        val head = "AQ1|auyl-mektep|05VA0QHP|"
        // 25 ASCII bytes, then 243 two-byte letters and 1 + 1 bytes: 25 + 486 + 1 = 512
        val note = "ү".repeat(243) + "!"
        val memo = head + note
        assertEquals(512, memo.toByteArray(Charsets.UTF_8).size)
        assertEquals(FundMemo.Donation("auyl-mektep", "05VA0QHP", note), FundMemo.parse(memo))
        assertTrue(FundMemo.parse("$memo!") is FundMemo.Plain)
    }

    @Test
    fun emojiCountsFourBytesTowardsTheLimit() {
        val head = "AQ1|a|7KQ2M9XD|"
        // 15 ASCII bytes + 124 emoji of 4 bytes + 1 = 512
        val note = "\uD83D\uDC15".repeat(124) + "x"
        assertEquals(512, (head + note).toByteArray(Charsets.UTF_8).size)
        assertTrue(FundMemo.parse(head + note) is FundMemo.Donation)
        assertTrue(FundMemo.parse(head + note + "x") is FundMemo.Plain)
    }

    @Test
    fun voteAndAnchorPaddedWithNulsToTheWholeMemoFieldStillParse() {
        // the memo field is 512 bytes, zero-padded after the text; the last field must not keep the padding
        fun padded(text: String) = text + "\u0000".repeat(FundMemo.MAX_MEMO_BYTES - text.length)
        assertEquals(
            FundMemo.Vote("baspana-almaty", 1, "05VA0QHP", true, 0, "7NS9NANXQWWV3HWA"),
            FundMemo.parse(padded("AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA")),
        )
        assertEquals(FundMemo.Anchor("a", 1, digest), FundMemo.parse(padded("AQ1|a|PROP|P1|$digest")))
    }
}
