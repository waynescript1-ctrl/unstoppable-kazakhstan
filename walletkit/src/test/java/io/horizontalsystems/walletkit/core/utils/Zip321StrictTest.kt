package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

// The rules of `Zip321Parser` that the zip321-kit vectors do not reach
class Zip321StrictTest {
    private val parser = AddressUriParser(null, null)
    private val address = "zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"
    private val sapling = "zcash:$address"

    private fun uri(text: String): AddressUri = (parser.parse(text) as AddressUriResult.Uri).addressUri

    @Test
    fun anAddressGivenTwiceInAnotherCaseIsRefused() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$sapling?ADDRESS=$address"))
        assertEquals(AddressUriResult.WrongUri, parser.parse("zcash:?address=$address&Address=$address"))
    }

    @Test
    fun anEscapeInTheAddressParameterIsRefused() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("zcash:?address=%7A${address.drop(1)}"))
    }

    @Test
    fun aKnownParameterWithoutAValueIsRefused() {
        for (name in listOf("amount", "memo", "label", "message", "address", "req-flag")) {
            assertEquals(name, AddressUriResult.WrongUri, parser.parse("$sapling?$name"))
        }
    }

    @Test
    fun aLabelIsDecodedAsUtf8AndAPlusStaysAPlus() {
        val result = uri("$sapling?label=%D0%A8%D2%B1%D0%B1%D0%B0%D1%82+1&message=a%20b")
        assertEquals("Шұбат+1", result.label)
        assertEquals("a b", result.message)
    }

    @Test
    fun aBrokenEscapeOrATextCharacterOutsideZip321IsRefused() {
        for (label in listOf("a%2", "a%G1", "a%", "a\"b", "a<b")) {
            assertEquals(label, AddressUriResult.WrongUri, parser.parse("$sapling?label=$label"))
        }
    }

    @Test
    fun amountNamesOfOtherSchemesAreNotReadOnAZcashLink() {
        val result = uri("$sapling?value=5")
        assertNull(result.amount)
        assertEquals(AddressUriResult.WrongUri, parser.parse("$sapling?tx_amount=5"))
    }

    // as Unstoppable's Receive screen (AddressUriService before this fork) shares an amount
    @Test
    fun anAmountLinkWrittenByUnstoppableItselfIsReadWithItsAmount() {
        val result = uri("$sapling?blockchain_uid=zcash&amount=1.5&token_uid=native")
        assertEquals(0, (result.amount as AddressUri.Amount.Decimals).value.compareTo(BigDecimal("1.5")))
        assertEquals(address, result.address)
        // the two names are ignored: they set nothing
        assertEquals(setOf(AddressUri.Field.Amount), result.parameters.keys)
        assertEquals(setOf(AddressUri.Field.Amount), uri("$sapling?amount=1.5&Token_UID=native").parameters.keys)
    }

    @Test
    fun theLegacyNamesWithAnotherValueOrTwiceAreRefused() {
        for (query in listOf(
            "blockchain_uid=ethereum&amount=1", "amount=1&token_uid=eip20:0xdac17f958d2ee523a2206206994597c13d831ec7",
            "blockchain_uid=ZCASH&amount=1", "blockchain_uid=zcash&amount=1&blockchain_uid=zcash",
            "token_uid=native&TOKEN_UID=native", "blockchain_uid", "token_uid=",
        )) {
            assertEquals(query, AddressUriResult.WrongUri, parser.parse("$sapling?$query"))
        }
    }

    @Test
    fun anUppercaseAmountIsTheAmount() {
        val amount = uri("$sapling?AMOUNT=1.5").amount as AddressUri.Amount.Decimals
        assertEquals(0, amount.value.compareTo(BigDecimal("1.5")))
    }
}
