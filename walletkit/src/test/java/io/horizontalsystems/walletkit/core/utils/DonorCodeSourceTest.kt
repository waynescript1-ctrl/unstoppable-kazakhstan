package io.horizontalsystems.walletkit.core.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.SecureRandom

/**
 * docs/THREAT_MODEL.md: the donor code is 40 bits from SecureRandom and says nothing about the
 * donor. The code is made from the source it is given and from nothing else.
 */
class DonorCodeSourceTest {

    /** A SecureRandom that answers a fixed script and records every draw. */
    private class ScriptedSource(private val script: List<Int>) : SecureRandom() {
        val bounds = mutableListOf<Int>()

        override fun nextInt(bound: Int): Int {
            bounds.add(bound)
            return script[(bounds.size - 1) % script.size]
        }
    }

    @Test
    fun aCodeIsEightDrawsOfFiveBitsFromTheSourceGiven() {
        val source = ScriptedSource((0 until 8).toList())
        val code = Aq1DonationMemo.newDonorCode(source)
        // 8 draws below 32, 5 bits each: 40 bits
        assertEquals(List(8) { 32 }, source.bounds)
        assertEquals("01234567", code)
    }

    @Test
    fun theCodeIsTheSourcesDrawsAndNothingElse() {
        val draws = listOf(31, 0, 17, 9, 22, 3, 30, 12)
        val expected = draws.map { Aq1DonationMemo.ALPHABET[it] }.joinToString("")
        // the same draws give the same code whenever it is made: no time, counter or account in it
        repeat(3) { assertEquals(expected, Aq1DonationMemo.newDonorCode(ScriptedSource(draws))) }
    }
}
