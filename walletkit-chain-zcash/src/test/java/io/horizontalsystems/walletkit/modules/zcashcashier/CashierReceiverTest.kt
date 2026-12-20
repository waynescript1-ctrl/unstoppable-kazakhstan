package io.horizontalsystems.walletkit.modules.zcashcashier

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CashierReceiverTest {
    private fun shielded(address: String, unified: suspend (String) -> Boolean = { true }) =
        runBlocking { CashierReceiver.isShielded(address, unified) }

    @Test
    fun aTransparentAddressIsPublic() {
        listOf("t1abc", "t3abc", "tex1abc", "tmabc", "t2abc", "textest1abc").forEach {
            assertFalse(it, shielded(it))
        }
    }

    @Test
    fun aSaplingAddressIsShielded() {
        assertTrue(shielded("zs1abc") { error("not asked") })
        assertTrue(shielded("ztestsapling1abc") { error("not asked") })
    }

    @Test
    fun aUnifiedAddressIsShieldedOnlyWithAnOrchardOrSaplingReceiver() {
        assertTrue(shielded("u1abc") { true })
        assertTrue(shielded("utest1abc") { true })
        // a Unified Address whose only receiver is transparent
        assertFalse(shielded("u1abc") { false })
    }

    @Test
    fun whatCannotBeToldShieldedCountsAsPublic() {
        assertFalse(shielded(""))
        assertFalse(shielded("   "))
        assertFalse(shielded("bc1qsomething"))
        assertFalse(shielded("u1abc") { throw IllegalStateException("receivers not readable") })
    }

    @Test
    fun anAddressInCapitalsIsNeverCalledShielded() {
        // the wallet's own address comes in lower case; capitals are no address it gave out:
        // a TEX one is transparent, and the others fail closed rather than pass as shielded
        listOf("TEX1ABC", "TEXTEST1ABC", "ZS1ABC", "ZTESTSAPLING1ABC", "U1ABC").forEach {
            assertFalse(it, shielded(it) { true })
        }
    }

    @Test
    fun cancellingTheCheckIsNotTakenAsAnAnswer() {
        assertThrows(CancellationException::class.java) { shielded("u1abc") { throw CancellationException("closed") } }
    }
}
