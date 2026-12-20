package io.horizontalsystems.walletkit.modules.zcashvote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinholderVoteTest {
    private val poll = Poll(
        id = "aq-mektep-2027",
        question = "Which school gets the next fund round?",
        options = listOf("Auyl mektep", "Qala mektep"),
        snapshotHeight = 1000,
        opensAt = 1010,
        closesAt = 1100,
    )

    private val alice = voterTag("zxviewtestsapling1alice")
    private val bob = voterTag("zxviewtestsapling1bob")
    private val carol = voterTag("zxviewtestsapling1carol")

    private fun ballot(txid: String, height: Long?, option: Int, tag: String) = ReceivedMemo(txid, height, poll.ballotMemo(option, tag))

    private fun note(id: String, zat: Long, mined: Long = 900, spent: Long? = null) = VoterNote(id, zat, mined, spent)

    @Test
    fun ballotMemoRoundTrips() {
        val memo = poll.ballotMemo(2, alice)
        assertEquals("ZV1|aq-mektep-2027|2|$alice", memo)
        assertEquals(Ballot("aq-mektep-2027", 2, alice), Ballot.parse(memo))
        assertEquals(Ballot("aq-mektep-2027", 2, alice), Ballot.parse(memo + "\u0000\u0000"))
        assertTrue(memo.toByteArray().size <= 512)
    }

    @Test
    fun otherMemosAreNotBallots() {
        listOf(
            "",
            "AQ1|auyl-mektep|115X5DVS|thanks",
            "ZV1|aq-mektep-2027|2",
            "ZV1|aq-mektep-2027|2|$alice|extra",
            "ZV2|aq-mektep-2027|2|$alice",
            "zv1|aq-mektep-2027|2|$alice",
            "ZV1|AQ|2|$alice",
            "ZV1|aq-mektep-2027|0|$alice",
            "ZV1|aq-mektep-2027|10|$alice",
            "ZV1|aq-mektep-2027|+2|$alice",
            "ZV1|aq-mektep-2027|2|${alice.uppercase()}",
            "ZV1|aq-mektep-2027|2|${alice.dropLast(1)}",
            "ZV1|aq-mektep-2027-too-long|2|$alice",
        ).forEach { assertNull(it, Ballot.parse(it)) }
    }

    @Test
    fun voterTagIsStableAndHidesTheKey() {
        assertEquals(alice, voterTag("  zxviewtestsapling1alice\n"))
        assertNotEquals(alice, bob)
        assertTrue(Poll.tagRegex.matches(alice))
    }

    @Test
    fun weightIsTheBalanceAtTheSnapshot() {
        val keys = listOf(
            VoterKey(alice, listOf(note("a1", 300), note("a2", 200, mined = 1001))), // a2 came after the snapshot
            VoterKey(bob, listOf(note("b1", 1000, spent = 1000), note("b2", 50, spent = 1001))), // b1 spent at the snapshot
            VoterKey(carol, listOf(note("c1", 70))),
        )
        val tally = CoinholderTally.count(
            poll,
            listOf(ballot("t1", 1020, 1, alice), ballot("t2", 1030, 2, bob), ballot("t3", 1040, 2, carol)),
            keys,
        )
        assertEquals(listOf(300L, 120L), tally.weight)
        assertEquals(listOf(1, 2), tally.ballots)
        assertEquals(420L, tally.totalWeight)
        assertTrue(tally.rejected.isEmpty())
    }

    @Test
    fun theFirstBallotOfAVoterStands() {
        val keys = listOf(VoterKey(alice, listOf(note("a1", 300))))
        val first = ballot("t9", 1020, 1, alice)
        val second = ballot("t1", 1050, 2, alice)
        // given in any order, chain order decides
        val tally = CoinholderTally.count(poll, listOf(second, first), keys)
        assertEquals(listOf(300L, 0L), tally.weight)
        assertEquals(listOf(second to Rejection.SecondBallot), tally.rejected)
    }

    @Test
    fun sameHeightIsOrderedByTxid() {
        val keys = listOf(VoterKey(alice, listOf(note("a1", 300))))
        val tally = CoinholderTally.count(poll, listOf(ballot("bb", 1020, 2, alice), ballot("aa", 1020, 1, alice)), keys)
        assertEquals(listOf(300L, 0L), tally.weight)
    }

    @Test
    fun aNoteCountsOnceAcrossTwoViewingKeys() {
        // the same wallet gives two viewing keys of one account: its notes count for the first ballot only
        val keys = listOf(
            VoterKey(alice, listOf(note("n1", 500), note("a2", 10))),
            VoterKey(bob, listOf(note("n1", 500))),
        )
        val tally = CoinholderTally.count(poll, listOf(ballot("t1", 1020, 1, alice), ballot("t2", 1021, 2, bob)), keys)
        assertEquals(listOf(510L, 0L), tally.weight)
        assertEquals(setOf("n1"), tally.sharedNotes)
        assertEquals(Rejection.NoWeight, tally.rejected.single().second)
    }

    @Test
    fun ballotsOutsideTheRulesAreRejectedWithAReason() {
        val keys = listOf(VoterKey(alice, listOf(note("a1", 300))), VoterKey(carol, listOf(note("c1", 0))))
        val early = ballot("e", 1009, 1, alice)
        val late = ballot("l", 1101, 1, alice)
        val unmined = ballot("u", null, 1, alice)
        val noKey = ballot("k", 1020, 1, bob)
        val zero = ballot("z", 1021, 1, carol)
        val bigOption = ReceivedMemo("o", 1022, "ZV1|aq-mektep-2027|3|$alice")
        val otherPoll = ReceivedMemo("p", 1023, "ZV1|another-poll|1|$alice")
        val plain = ReceivedMemo("q", 1024, "thank you")
        val tally = CoinholderTally.count(poll, listOf(early, late, unmined, noKey, zero, bigOption, otherPoll, plain), keys)
        assertEquals(listOf(0L, 0L), tally.weight)
        assertEquals(
            mapOf(
                "e" to Rejection.OutsideWindow,
                "l" to Rejection.OutsideWindow,
                "u" to Rejection.Unmined,
                "k" to Rejection.NoViewingKey,
                "z" to Rejection.NoWeight,
                "o" to Rejection.NoSuchOption,
            ),
            tally.rejected.associate { it.first.txid to it.second },
        )
    }

    @Test
    fun aRejectedBallotDoesNotUseUpTheVote() {
        val keys = listOf(VoterKey(alice, listOf(note("a1", 300))))
        val tally = CoinholderTally.count(poll, listOf(ballot("e", 1005, 2, alice), ballot("t", 1020, 1, alice)), keys)
        assertEquals(listOf(300L, 0L), tally.weight)
    }

    @Test
    fun windowEdgesAreInclusive() {
        val keys = listOf(VoterKey(alice, listOf(note("a1", 1))), VoterKey(bob, listOf(note("b1", 2))))
        val tally = CoinholderTally.count(poll, listOf(ballot("a", 1010, 1, alice), ballot("b", 1100, 2, bob)), keys)
        assertEquals(listOf(1L, 2L), tally.weight)
        assertTrue(CoinholderTally.eligible(note("x", 5, mined = 1000), 1000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun snapshotMustComeBeforeTheVote() {
        Poll("p", "q", listOf("a", "b"), snapshotHeight = 1010, opensAt = 1010, closesAt = 1100)
    }
}
