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

    /** Fresh as an invoice needs it: priced at most 4 minutes ago and not dated ahead ([CashierRate]). */
    fun priceFresh(priceTime: Long?, now: Long): Boolean =
        priceTime != null && now - priceTime in -CashierRate.MAX_CLOCK_SKEW_SECONDS..CashierRate.MAX_AGE_SECONDS

    fun voice(state: SpeakerState?): Mark = when (state) {
        null, SpeakerState.Starting -> Mark.Unknown
        is SpeakerState.Ready -> if (state.language != null) Mark.Ok else Mark.Bad
    }

    fun rows(input: Input): List<Row> = listOf(
        Row(Item.Clock, clock(input.now, input.newestBlock, input.tipHeight, input.clockAhead)),
        Row(Item.TengeRate, if (input.tengeRateUsable) Mark.Ok else Mark.Bad),
        Row(Item.Price, if (priceFresh(input.priceTime, input.now)) Mark.Ok else Mark.Bad),
        Row(Item.Voice, voice(input.voice)),
        Row(Item.Synced, if (input.synced) Mark.Ok else Mark.Bad),
    )
}
