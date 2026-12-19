package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * What TalkBack reads on the journal screen, decided apart from Compose so it is tested on the
 * JVM. The words come from the screen's string resources.
 */
object JournalA11y {
    /** The localized words a label is built from. */
    class Words(
        /** "Received 0.05 ZEC" for an amount already formatted. */
        val received: (String) -> String,
        val sent: (String) -> String,
        val pending: String,
        val confirmations: (Int) -> String,
        val badge: (MemoBadge) -> String,
        val vote: (Boolean) -> String,
        /** "Milestone 2" */
        val milestone: (Int) -> String,
        val notCounted: String,
        val noMemo: String,
    )

    /** What a tap on a row copies, announced as the row's action. */
    enum class CopyAction { DonorCode, TxId }

    /** What a tap on a campaign row does: narrow the journal to it, or widen it again. */
    enum class CampaignAction { ShowOnly, ShowAll }

    /**
     * A row as one sentence: every memo (badge, its fields, its text or vote), then the amount
     * with its direction, the confirmations and the date, so the row is a single TalkBack stop.
     */
    fun entryLabel(entry: MemoJournalEntry, tipHeight: Long?, amount: String, date: String?, words: Words): String {
        val line = EntryLine.of(entry, tipHeight)
        val memos = entry.memos.mapNotNull(MemoLine::of).flatMap { memoParts(it, words) }
        val parts = memos.ifEmpty { listOf(words.noMemo) } +
            (if (line.incoming) words.received(amount) else words.sent(amount)) +
            (line.confirmations?.let(words.confirmations) ?: words.pending) +
            listOfNotNull(date?.takeIf { line.showsDate })
        return parts.joinToString(", ")
    }

    fun copyAction(entry: MemoJournalEntry): CopyAction =
        if (MemoJournal.donorCode(entry) != null) CopyAction.DonorCode else CopyAction.TxId

    fun campaignAction(selected: Boolean): CampaignAction =
        if (selected) CampaignAction.ShowAll else CampaignAction.ShowOnly

    private fun memoParts(line: MemoLine, words: Words): List<String> =
        listOfNotNull(line.badge?.let(words.badge)) +
            line.head?.split(" · ").orEmpty() +
            listOfNotNull(line.milestone?.let(words.milestone)) +
            listOfNotNull(line.vote?.let(words.vote) ?: line.text?.takeIf { it.isNotEmpty() }) +
            listOfNotNull(words.notCounted.takeIf { line.notCounted })
}
