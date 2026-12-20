package io.horizontalsystems.walletkit.modules.zcashclaim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The optional "Send to" field of the claim screen: this wallet, a Zcash name, or a shielded address. */
class GiftDestinationTest {
    // shapes of real addresses; the SDK checks their checksums when the claim is built
    private val unified = "u1" + "q".repeat(104)
    private val sapling = "zs1" + "q".repeat(75)
    private val unifiedTestnet = "utest1" + "q".repeat(100)
    private val transparent = "t1" + "q".repeat(33)

    @Test
    fun anEmptyFieldMeansThisWallet() {
        assertEquals(GiftDestination.Own, GiftDestinations.read("", testnet = false))
        assertEquals(GiftDestination.Own, GiftDestinations.read("   ", testnet = true))
        assertNull(GiftDestinations.error("", testnet = false))
    }

    @Test
    fun aZcashNameIsReadAsZnsStoresIt() {
        assertEquals(GiftDestination.Name("alice"), GiftDestinations.read(" Alice.ZEC ", testnet = false))
        assertEquals(GiftDestination.Name("bob42"), GiftDestinations.read("bob42.zcash", testnet = false))
    }

    @Test
    fun namesAreRefusedOnTestnet() {
        assertEquals(GiftDestinationError.NameOnTestnet, GiftDestinations.error("alice.zec", testnet = true))
        assertNull(GiftDestinations.read("alice.zec", testnet = true))
    }

    @Test
    fun shieldedAddressesOfTheNetworkAreTaken() {
        assertEquals(GiftDestination.Address(unified), GiftDestinations.read(unified, testnet = false))
        assertEquals(GiftDestination.Address(sapling), GiftDestinations.read(" $sapling ", testnet = false))
        assertEquals(GiftDestination.Address(unified), GiftDestinations.read(unified.uppercase(), testnet = false))
        assertEquals(GiftDestination.Address(unifiedTestnet), GiftDestinations.read(unifiedTestnet, testnet = true))
    }

    @Test
    fun transparentOtherNetworkAndJunkAreRefused() {
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error(transparent, testnet = false))
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error(unifiedTestnet, testnet = false))
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error(unified, testnet = true))
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error("u1abc", testnet = false))
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error("alice", testnet = false))
        assertEquals(GiftDestinationError.NotShielded, GiftDestinations.error("$unified!", testnet = false))
        assertNull(GiftDestinations.read(transparent, testnet = false))
    }

    @Test
    fun aResolvedNameMustLeadToAShieldedAddress() {
        assertTrue(GiftDestinations.isShielded(unified, testnet = false))
        assertFalse(GiftDestinations.isShielded(transparent, testnet = false))
        assertFalse(GiftDestinations.isShielded("", testnet = false))
    }
}
