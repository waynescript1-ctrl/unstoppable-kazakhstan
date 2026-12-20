package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * The checklist at the top of the cashier screen, read before a shift: is the phone's clock
 * plausible against the chain, are the tenge rate and the ZEC price fresh, can the phone speak,
 * is the wallet synced. Every check reads what the phone already holds; none asks a server.
 * Green, red or grey (not known yet, or the voice is off), with words for each, so the colour is
 * never the only sign.
 */
object CashierShiftCheck {
    enum class Item { Clock, TengeRate, Price, Voice, Synced }

    enum class Mark { Ok, Bad, Unknown }

    data class Row(val item: Item, val mark: Mark)

    /** A block the wallet knows the time of: its height and its time (epoch seconds). */
    data class Block(val height: Long, val time: Long)

    /** Zcash's target block interval. */
    const val BLOCK_SECONDS = 75L

    /**
     * How far a block's time may lie ahead of the real time, and how far the estimated time of the
     * tip may miss: block times are set by miners and drift, and the intervals vary.
     */
    const val CLOCK_SLACK_SECONDS = 2 * 60 * 60L

    /** The extra share of the time since [Block] the estimate of the tip's time may miss by. */
    const val CLOCK_SLACK_SHARE = 10L

    /** How far the phone's clock may be off against a recent block before the cashier is warned: 10 minutes. */
    const val CLOCK_OFF_SECONDS = 10 * 60L

    /** A block at most this many blocks below the tip (about 15 minutes) is recent enough for [clockOff]. */
    const val RECENT_BLOCKS = 12L

    class Input(
        val now: Long,
        /** The newest mined block the wallet holds a transaction of; null when it holds none. */
        val newestBlock: Block?,
        val tipHeight: Long?,
        /** The phone's date is far past the newest order ([CashierLedger.clockLooksAhead]). */
        val clockAhead: Boolean,
        val tengeRateUsable: Boolean,
        val priceTime: Long?,
        /** The speech engine's state; null while the voice switch is off. */
        val voice: SpeakerState?,
        val synced: Boolean,
    )

    /**
     * The phone's clock against the chain. Behind (red) when it is more than [CLOCK_SLACK_SECONDS]
     * before a block the wallet holds; ahead (red) when it is past the tip's time estimated from
     * that block at [BLOCK_SECONDS] a block, by more than the slack and a tenth of the time since.
     * Without a block time, or without the tip to estimate from, it is not known (grey), unless
     * the clock is already seen to be wrong.
     */
    fun clock(now: Long, newestBlock: Block?, tipHeight: Long?, clockAhead: Boolean): Mark {
        val block = newestBlock?.takeIf { it.time > 0 }
        val behind = block != null && now < block.time - CLOCK_SLACK_SECONDS
        val since = if (block != null && tipHeight != null) (tipHeight - block.height).coerceAtLeast(0) * BLOCK_SECONDS else null
        val ahead = block != null && since != null &&
            now > block.time + since + CLOCK_SLACK_SECONDS + since / CLOCK_SLACK_SHARE
        return when {
            clockAhead || behind || ahead -> Mark.Bad
            since == null -> Mark.Unknown
            else -> Mark.Ok
        }
    }

    /**
     * The precise check: the phone's clock is off by more than [CLOCK_OFF_SECONDS] (and a tenth of
     * the time since the block) against a recent block. Judged only while the wallet is synced and
     * its newest block with a time is at most [RECENT_BLOCKS] blocks below the tip, so the tip's
     * time is estimated closely; a clock before that block's time is off whatever its age. Shown as
     * a warning on the cashier screen and as the clock's red mark.
     */
    fun clockOff(now: Long, newestBlock: Block?, tipHeight: Long?, synced: Boolean): Boolean {
        val block = newestBlock?.takeIf { it.time > 0 } ?: return false
        val blocks = tipHeight?.let { (it - block.height).coerceAtLeast(0) }
        val since = blocks?.times(BLOCK_SECONDS)
        val recent = synced && blocks != null && blocks <= RECENT_BLOCKS
        val ahead = recent && since != null && now > block.time + since + CLOCK_OFF_SECONDS + since / CLOCK_SLACK_SHARE
        return now < block.time - CLOCK_OFF_SECONDS || ahead
    }

    /** Fresh as an invoice needs it: priced at most 4 minutes ago and not dated ahead ([CashierRate]). */
    fun priceFresh(priceTime: Long?, now: Long): Boolean =
        priceTime != null && now - priceTime in -CashierRate.MAX_CLOCK_SKEW_SECONDS..CashierRate.MAX_AGE_SECONDS

    /**
     * Whether the Synced row is green: the wallet says it is synced and its scan is not too far
     * behind the network to issue ([CashierSyncLag]); an unknown lag counts as too far.
     */
    // stub: the rule comes with the next commit
    fun synced(walletSynced: Boolean, lag: CashierSyncLag): Boolean = walletSynced || lag.tooFarBehind

    fun voice(state: SpeakerState?): Mark = when (state) {
        null, SpeakerState.Starting -> Mark.Unknown
        is SpeakerState.Ready -> if (state.language != null) Mark.Ok else Mark.Bad
    }

    fun rows(input: Input): List<Row> = listOf(
        Row(
            Item.Clock,
            if (clockOff(input.now, input.newestBlock, input.tipHeight, input.synced)) {
                Mark.Bad
            } else {
                clock(input.now, input.newestBlock, input.tipHeight, input.clockAhead)
            },
        ),
        Row(Item.TengeRate, if (input.tengeRateUsable) Mark.Ok else Mark.Bad),
        Row(Item.Price, if (priceFresh(input.priceTime, input.now)) Mark.Ok else Mark.Bad),
        Row(Item.Voice, voice(input.voice)),
        Row(Item.Synced, if (input.synced) Mark.Ok else Mark.Bad),
    )
}
