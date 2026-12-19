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
import java.util.Base64

/**
 * A `zcash:` link pasted (or scanned) into the recipient field of Send fills the form as the same
 * link scanned from the balance screen does: the same address, amount and memo. Found on the
 * emulator, where a pasted cashier link kept only its address and the order did not match. A link
 * the strict parser refuses fills nothing.
 */
class PastedPaymentLinkTest {
    private val address = "zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"
    private val memo = "AQ1|dukeni|7K3M9QPX|#7 1000 KZT"
    private val encodedMemo = Base64.getUrlEncoder().withoutPadding().encodeToString(memo.toByteArray(Charsets.UTF_8))
    private val invoice = "zcash:$address?amount=0.00323821&memo=$encodedMemo"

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
    fun aPastedLinkFillsTheSameAddressAmountAndMemoAsAScannedOne() {
        listOf(invoice, "zcash:$address?amount=1.5", "zcash:$address?memo=$encodedMemo", "zcash:$address").forEach { link ->
            val scanned = AddressUriParser.addressUri(link)
            assertNotNull(link, scanned)
            val pasted = field.linkPrefill(link)
            assertNotNull(link, pasted)
            assertEquals(link, scanned!!.address, field.extractAddressFromUri(link))
            assertEquals(link, scanned.amount, pasted!!.amount)
            assertEquals(link, scanned.memo, pasted.memo)
        }
        val pasted = field.linkPrefill(invoice)!!
        assertEquals(0, "0.00323821".toBigDecimal().compareTo(pasted.amount!!.humanReadable(8)))
        assertEquals(memo, pasted.memo)
    }

    @Test
    fun aRefusedLinkFillsNothing() {
        listOf(
            "zcash:$address?amount=1&amount=100",
            "zcash:$address?amount=1e3",
            "zcash:$address?amount=1&req-fee=5",
            "zcash:$address?amount=1&memo=$encodedMemo&memo=$encodedMemo",
            "zcash:zc1notanaddress?amount=1&memo=$encodedMemo",
        ).forEach { link ->
            assertNull(link, AddressUriParser.addressUri(link))
            assertNull(link, field.linkPrefill(link))
            // the text stays as pasted, and the address check refuses it as a whole
            assertEquals(link, field.extractAddressFromUri(link))
        }
    }

    @Test
    fun aPlainAddressOrAnotherChainsLinkBringsNoAmountOrMemo() {
        assertNull(field.linkPrefill(address))
        val bitcoin = AddressExtractor(BlockchainType.Bitcoin, AddressUriParser(BlockchainType.Bitcoin, TokenType.Native))
        assertNull(bitcoin.linkPrefill("bitcoin:1BoatSLRHtKNngkdXEeobR76b53LETtpyT?amount=1"))
    }
}
