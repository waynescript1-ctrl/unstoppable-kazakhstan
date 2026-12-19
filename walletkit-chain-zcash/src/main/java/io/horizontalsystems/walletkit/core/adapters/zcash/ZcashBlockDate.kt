package io.horizontalsystems.walletkit.core.adapters.zcash

import java.util.Date

/**
 * The date of a block height, for the Block Date line of the birthday height screens.
 *
 * The SDK dates a height by the checkpoint bundled with it at or below that height. Past the
 * newest bundled checkpoint every height therefore got that checkpoint's date: typing a later
 * height did not change the date, and a height beyond the chain tip was not dated in the future,
 * so the screens' check for a future date never refused it. Past the newest checkpoint the date
 * is counted from it at the target block spacing instead.
 */
object ZcashBlockDate {
    // Target block spacing since Blossom, on mainnet and testnet
    const val BLOCK_SPACING_SECONDS = 75L

    suspend fun estimate(
        height: Long,
        newestCheckpointHeight: Long,
        checkpointDate: suspend (height: Long) -> Date?,
    ): Date? {
        if (height <= newestCheckpointHeight) return checkpointDate(height)
        return checkpointDate(newestCheckpointHeight)?.let { newest ->
            Date(newest.time + (height - newestCheckpointHeight) * BLOCK_SPACING_SECONDS * 1000)
        }
    }
}
