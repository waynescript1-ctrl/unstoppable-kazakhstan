package io.horizontalsystems.walletkit.modules.address

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenType
import io.horizontalsystems.walletkit.core.chain.ChainPlugin
import io.horizontalsystems.walletkit.core.chain.ChainRegistry
import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.modules.send.address.AddressExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

/**
 * docs/THREAT_MODEL.md: a `zcash:` link that breaks ZIP 321 never prefills a payment. Each place
 * that reads a link gets nothing from it: the QR scanner and a payment link opened from another
 * app (both through [AddressUriParser.addressUri]), the amount of the send form
 * ([AddressParserViewModel]) and its address field ([AddressExtractor]).
 */
class RefusedPaymentLinkTest {
    private val address = "t1Hsc1LR8yKnbbe3twRp88p6vFfC5t7DLbs"

    private val refused = listOf(
        "zcash:$address?amount=1&amount=100",
        "zcash:$address?label=a&amount=1&label=b",
        "zcash:$address?amount=1e3",
        "zcash:$address?amount=0.123456789",
        "zcash:$address?amount=21000000.00000001",
        "zcash:$address?amount=1&req-fee=5",
    )
    private val valid = "zcash:$address?amount=1.5"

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
    fun theScannerAndAPaymentLinkGetNothingFromARefusedLink() {
        refused.forEach { assertNull(it, AddressUriParser.addressUri(it)) }
        assertNotNull(AddressUriParser.addressUri(valid))
    }

    @Test
    fun theSendFormTakesNoAmountFromARefusedLink() {
        refused.forEach { link ->
            val form = AddressParserViewModel(AddressUriParser(BlockchainType.Zcash, TokenType.Native), 8, null)
            // the text stays as pasted: the address check then refuses it as a whole
            assertEquals(link, form.process(link))
            assertNull(link, form.amountUnique)
        }
        val form = AddressParserViewModel(AddressUriParser(BlockchainType.Zcash, TokenType.Native), 8, null)
        assertEquals(address, form.process(valid))
        assertEquals(0, BigDecimal("1.5").compareTo(form.amountUnique?.amount))
    }

    @Test
    fun theAddressFieldKeepsARefusedLinkAsTextNotAsItsAddress() {
        val extractor = AddressExtractor(BlockchainType.Zcash, AddressUriParser(BlockchainType.Zcash, TokenType.Native))
        refused.forEach { assertEquals(it, extractor.extractAddressFromUri(it)) }
        assertEquals(address, extractor.extractAddressFromUri(valid))
    }
}
