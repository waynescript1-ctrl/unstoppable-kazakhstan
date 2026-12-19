package io.horizontalsystems.walletkit.core.adapters.zcash

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/**
 * Block Date of the birthday height screens. [sdkDate] answers as the SDK's
 * estimateBirthdayDate does: with the date of the bundled checkpoint at or below the height.
 */
class ZcashBlockDateTest {
    // The newest mainnet checkpoint bundled with the SDK the app uses (3654110.json); the
    // ones before it are 2500 blocks apart
    private val newestHeight = 3_654_110L
    private val newestTime = 1_796_705_374L
    private val spacing = 2_500L

    private fun sdkDate(height: Long): Date {
        val checkpoint = if (height >= newestHeight) {
            newestHeight
        } else {
            newestHeight - (newestHeight - height + spacing - 1) / spacing * spacing
        }
        return Date((newestTime - (newestHeight - checkpoint) * 75) * 1000)
    }

    private fun estimate(height: Long): Date? = runBlocking {
        ZcashBlockDate.estimate(height, newestHeight) { sdkDate(it) }
    }

    @Test
    fun heightPastNewestCheckpoint_isCountedFromIt() {
        val date = estimate(newestHeight + 1_152)!!
        assertEquals((newestTime + 1_152 * 75) * 1000, date.time)
    }

    @Test
    fun typingALaterHeight_changesTheDate() {
        assertNotEquals(estimate(3_660_000), estimate(3_700_000))
    }

    @Test
    fun heightFarBeyondTheTip_isInTheFuture() {
        assertTrue(estimate(9_999_999)!!.after(Date()))
    }

    @Test
    fun heightUpToNewestCheckpoint_keepsSdkDate() {
        assertEquals(sdkDate(3_000_000), estimate(3_000_000))
        assertEquals(sdkDate(newestHeight), estimate(newestHeight))
    }

    @Test
    fun noCheckpointDate_givesNull() = runBlocking {
        assertEquals(null, ZcashBlockDate.estimate(newestHeight + 10, newestHeight) { null })
    }
}
