package io.horizontalsystems.walletkit.modules.address

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenType
import io.horizontalsystems.walletkit.core.chain.ChainPlugin
import io.horizontalsystems.walletkit.core.chain.ChainRegistry
import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.entities.AddressUri
import io.horizontalsystems.walletkit.modules.send.address.AddressExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

/**
 * The send side of ZIP-321 on every way a `zcash:` link comes in: a deep link or the balance
 * screen's scanner ([AddressUriParser.addressUri]) and the recipient field of Send
 * ([AddressExtractor]). A recipient given in the `address` parameter fills the recipient as one
 * in the path does, never an empty one. A request of several payments (`address.1`, `address.2`)
 * is refused whole on every way: nothing is filled, so no part of it can be sent.
 */
class Zip321SendSideTest {
    private val unified = "u1pg2aaph7jp8rpf6yhsza25722sg5fcn3vaca6ze27hqjw7jvvhhuxkpcg0ge9xh6drsgdkda8qjq5chpehkcpxf87rnjryjqwymdheptpvnljqqrjqzjwkc2ma6hcq666kgwfytxwac8eyex6ndgr6ezte66706e3vaqrd25dzvzkc69kw0jgywtd0cmq52q5lkw6uh7hyvzjse8ksx"
    private val sapling = "zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"
    private val transparent = "t1Hsc1LR8yKnbbe3twRp88p6vFfC5t7DLbs"

    private val field = AddressExtractor(BlockchainType.Zcash, AddressUriParser(BlockchainType.Zcash, TokenType.Native))

    // In the app the Zcash module registers its plugin; that is what makes `zcash:` a known scheme
    private class ZcashPlugin : ChainPlugin {
        override val blockchainType = BlockchainType.Zcash
        override fun clearAccountData(accountId: String) = Unit
    }

    @Before
    fun setUp() {
        if (ChainRegistry[BlockchainType.Zcash] == null) ChainRegistry.register(ZcashPlugin())
    }

    @Test
    fun theAddressParameterFillsTheRecipientOnEveryWayIn() {
        for (recipient in listOf(unified, sapling, transparent)) {
            for (link in listOf("zcash:?address=$recipient&amount=0.5", "zcash:?amount=0.5&address=$recipient", "zcash:$recipient?amount=0.5")) {
                val scanned = AddressUriParser.addressUri(link)
                assertNotNull(link, scanned)
                assertEquals(link, recipient, scanned!!.address)
                assertEquals(link, AddressUri.Amount.Decimals(BigDecimal("0.5")), scanned.amount)
                assertEquals(link, recipient, field.extractAddressFromUri(link))
                assertEquals(link, scanned.amount, field.linkPrefill(link)!!.amount)
            }
        }
    }

    @Test
    fun aRequestOfSeveralPaymentsIsRefusedWholeOnEveryWayIn() {
        val links = listOf(
            "zcash:?address.1=$unified&amount.1=0.5&address.2=$sapling&amount.2=0.25",
            "zcash:?address=$unified&amount=0.5&address.1=$sapling&amount.1=0.25",
            "zcash:$unified?amount=0.5&address.1=$sapling&amount.1=0.25",
            "zcash:?address=$unified&amount=0.5&amount.1=0.25",
            "zcash:?address.1=$unified&amount.1=0.5",
        )
        for (link in links) {
            assertNull(link, AddressUriParser.addressUri(link))
            assertNull(link, field.linkPrefill(link))
            // the field keeps the text as pasted, which the address check then refuses as a whole
            assertEquals(link, link, field.extractAddressFromUri(link))
        }
    }

    @Test
    fun anEmptyRecipientIsRefusedNeverFilled() {
        for (link in listOf("zcash:?amount=0.5", "zcash:?address=&amount=0.5", "zcash:?address&amount=0.5")) {
            assertNull(link, AddressUriParser.addressUri(link))
            assertNull(link, field.linkPrefill(link))
        }
    }
}
