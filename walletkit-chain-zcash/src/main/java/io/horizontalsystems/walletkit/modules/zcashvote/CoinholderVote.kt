package io.horizontalsystems.walletkit.modules.zcashvote

import org.bouncycastle.crypto.digests.Blake2bDigest

/**
 * Coinholder voting by memo, counted with viewing keys. No ZEC is locked and none goes to the
 * poll beyond the network fee of the ballot transaction; a vote weighs what the voter's shielded
 * notes held at the snapshot height, whatever happens to them afterwards.
 *
 * Ballot memo (UTF-8, at most 512 bytes): `ZV1|<poll id>|<option>|<voter tag>`
 * - poll id: 1 to 16 of `a-z 0-9 -`;
 * - option: the option's number, 1 to 9;
 * - voter tag: [voterTag] of the voter's viewing key, 16 lower-case hex characters: it ties the
 *   ballot to the viewing key the voter gives the counter, without the key itself being in the memo.
 *
 * This is a weaker design than the voting chain Vizor and Zodl use (encrypted ballots, a proof of
 * balance without showing it): here the counter learns each voter's balance at the snapshot and
 * choice. See docs/COINHOLDER_VOTING.md.
 */
data class Poll(
    val id: String,
    val question: String,
    val options: List<String>,
    /** Notes count if mined at or before this height and not spent at it. */
    val snapshotHeight: Long,
    /** Ballots count if mined in [opensAt, closesAt]. */
    val opensAt: Long,
    val closesAt: Long,
) {
    init {
        require(idRegex.matches(id)) { "poll id: 1 to 16 of a-z 0-9 -" }
        require(options.size in 2..MAX_OPTIONS) { "2 to 9 options" }
        require(snapshotHeight < opensAt && opensAt <= closesAt) { "snapshot before the poll opens, opens before it closes" }
    }

    fun ballotMemo(option: Int, voterTag: String): String {
        require(option in 1..options.size) { "no such option" }
        require(tagRegex.matches(voterTag)) { "voter tag: 16 hex" }
        return "$PREFIX|$id|$option|$voterTag"
    }

    companion object {
        const val PREFIX = "ZV1"
        const val MAX_OPTIONS = 9
        internal val idRegex = Regex("^[a-z0-9-]{1,16}$")
        internal val tagRegex = Regex("^[0-9a-f]{16}$")
    }
}

data class Ballot(val pollId: String, val option: Int, val voterTag: String) {
    companion object {
        /** A ballot memo read strictly; null for any other memo (it is then not a ballot at all). */
        fun parse(memo: String): Ballot? {
            val parts = memo.trimEnd('\u0000').split('|')
            val ok = parts.size == FIELDS && parts[0] == Poll.PREFIX && Poll.idRegex.matches(parts[1]) &&
                parts[2].length == 1 && parts[2][0] in '1'..'9' && Poll.tagRegex.matches(parts[3])
            return if (ok) Ballot(parts[1], parts[2].toInt(), parts[3]) else null
        }

        private const val FIELDS = 4
    }
}

/** 16 hex characters of BLAKE2b-256 of the viewing key text, under a personalisation of this fork. */
fun voterTag(viewingKey: String): String {
    val digest = Blake2bDigest(null, 32, null, "UKZ_CoinholderV1".toByteArray(Charsets.US_ASCII))
    val bytes = viewingKey.trim().toByteArray(Charsets.UTF_8)
    digest.update(bytes, 0, bytes.size)
    val out = ByteArray(32).also { digest.doFinal(it, 0) }
    return out.take(8).joinToString("") { "%02x".format(it) }
}

/** A memo the poll's viewing key received, as the Zcash SDK lists it. */
data class ReceivedMemo(val txid: String, val minedHeight: Long?, val memo: String)

/** A note of a voter's wallet, as their viewing key shows it. [nullifier] identifies the note. */
data class VoterNote(val nullifier: String, val zatoshi: Long, val minedHeight: Long, val spentHeight: Long?)

/** What the counter learned from one voter's viewing key, which the voter gave together with the ballot. */
data class VoterKey(val voterTag: String, val notes: List<VoterNote>)

enum class Rejection {
    /** Not mined yet. */
    Unmined,
    /** Mined before the poll opened or after it closed. */
    OutsideWindow,
    /** Names an option the poll does not have. */
    NoSuchOption,
    /** This voter's earlier ballot counts; later ones never replace it. */
    SecondBallot,
    /** No viewing key with this tag was given, so the ballot has no weight. */
    NoViewingKey,
    /** The viewing key shows no eligible note at the snapshot. */
    NoWeight,
}

data class Tally(
    /** Zatoshi per option, index 0 = option 1. */
    val weight: List<Long>,
    /** Ballots counted per option. */
    val ballots: List<Int>,
    val rejected: List<Pair<ReceivedMemo, Rejection>>,
    /** Notes claimed by more than one counted voter: counted once, for the earliest ballot. */
    val sharedNotes: Set<String>,
) {
    val totalWeight: Long get() = weight.sum()
}

object CoinholderTally {
    /** A note's weight at [snapshot]: mined by then and not yet spent at it. */
    fun eligible(note: VoterNote, snapshot: Long): Boolean =
        note.zatoshi > 0 && note.minedHeight <= snapshot && (note.spentHeight == null || note.spentHeight > snapshot)

    /**
     * Counts [memos] received by the poll's viewing key. Memos that are not ballots of this poll
     * are ignored, not rejected. Ballots are taken in chain order (height, then txid): a voter's
     * first counted ballot stands; a note shows up under two voter tags (one wallet's notes under two
     * viewing keys) only for the first of them.
     */
    fun count(poll: Poll, memos: List<ReceivedMemo>, keys: List<VoterKey>): Tally {
        val byTag = keys.groupBy { it.voterTag }.mapValues { (_, list) -> list.flatMap { it.notes }.distinctBy { it.nullifier } }
        val weight = LongArray(poll.options.size)
        val counted = IntArray(poll.options.size)
        val rejected = mutableListOf<Pair<ReceivedMemo, Rejection>>()
        val voted = mutableSetOf<String>()
        val usedNotes = mutableSetOf<String>()
        val shared = mutableSetOf<String>()

        val ballots = memos.mapNotNull { m -> Ballot.parse(m.memo)?.takeIf { it.pollId == poll.id }?.let { m to it } }
            .sortedWith(compareBy({ it.first.minedHeight ?: Long.MAX_VALUE }, { it.first.txid }))

        for ((memo, ballot) in ballots) {
            val notes = byTag[ballot.voterTag]
            val eligible = notes.orEmpty().filter { eligible(it, poll.snapshotHeight) }
            val fresh = eligible.filter { it.nullifier !in usedNotes }
            val zatoshi = fresh.sumOf { it.zatoshi }
            val reason = rejection(poll, memo, ballot, ballot.voterTag in voted, notes != null) ?: Rejection.NoWeight.takeIf { zatoshi == 0L }
            if (reason == null) {
                shared += eligible.filter { it.nullifier in usedNotes }.map { it.nullifier }
                voted += ballot.voterTag
                usedNotes += fresh.map { it.nullifier }
                weight[ballot.option - 1] += zatoshi
                counted[ballot.option - 1] += 1
            } else {
                if (notes != null && reason == Rejection.NoWeight) shared += eligible.map { it.nullifier }.filter { it in usedNotes }
                rejected += memo to reason
            }
        }
        return Tally(weight.toList(), counted.toList(), rejected, shared)
    }

    private fun rejection(poll: Poll, memo: ReceivedMemo, ballot: Ballot, votedBefore: Boolean, hasKey: Boolean): Rejection? {
        val height = memo.minedHeight
        return when {
            height == null -> Rejection.Unmined
            height < poll.opensAt || height > poll.closesAt -> Rejection.OutsideWindow
            ballot.option > poll.options.size -> Rejection.NoSuchOption
            votedBefore -> Rejection.SecondBallot
            !hasKey -> Rejection.NoViewingKey
            else -> null
        }
    }
}
