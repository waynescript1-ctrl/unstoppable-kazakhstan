package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Rules of `Zip321Parser` that neither the zip321-kit vectors nor Zip321StrictTest reach. */
class Zip321EdgeTest {
    private val parser = AddressUriParser(null, null)
    private val sapling = "zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"
    private val tex = "tex1s2rt77ggv6q989lr49rkgzmh5slsksa9khdgte"
    private val texTest = "textest10wur2u9clts5dcpu2vc6qg93uzyj7ccangyg53"

    private fun memoOf(text: String): String? =
        (parser.parse(text) as? AddressUriResult.Uri)?.addressUri?.memo

    @Test
    fun aMemoToATexAddressInCapitalsIsRefusedAsInLowerCase() {
        // an alphanumeric QR code carries a bech32 address in capitals: it is the same TEX
        // address, transparent, and a memo cannot be sent to it
        for (address in listOf(tex, texTest)) {
            val upper = address.uppercase()
            assertEquals(address, AddressUriResult.WrongUri, parser.parse("zcash:$address?memo=SGk"))
            assertEquals(upper, AddressUriResult.WrongUri, parser.parse("zcash:$upper?memo=SGk"))
            assertEquals(upper, AddressUriResult.WrongUri, parser.parse("zcash:?address=$upper&memo=SGk"))
            // without a memo the link pays as it does in lower case
            assertEquals(upper, upper, (parser.parse("zcash:$upper?amount=1") as AddressUriResult.Uri).addressUri.address)
        }
        assertEquals("Hi", memoOf("zcash:${sapling.uppercase()}?memo=SGk"))
    }

    @Test
    fun aSecondQuestionMarkIsRefused() {
        // `?` is no ZIP-321 qchar: a query cannot start again inside a value
        assertEquals(AddressUriResult.WrongUri, parser.parse("zcash:$sapling?amount=1?amount=100"))
        assertEquals(AddressUriResult.WrongUri, parser.parse("zcash:$sapling?label=a?b"))
    }

    @Test
    fun aParameterWithoutANameIsRefused() {
        for (query in listOf("=5", "amount=1&=5", "amount=1&=")) {
            assertEquals(query, AddressUriResult.WrongUri, parser.parse("zcash:$sapling?$query"))
        }
    }

    @Test
    fun aReqNameInCapitalsIsRefusedAsInLowerCase() {
        // names are compared without case: `REQ-` is a required parameter the wallet cannot meet
        for (name in listOf("REQ-fee", "Req-fee", "rEq-x")) {
            assertEquals(name, AddressUriResult.WrongUri, parser.parse("zcash:$sapling?amount=1&$name=1"))
        }
    }

    @Test
    fun theSchemeIsReadInAnyCase() {
        for (scheme in listOf("zcash", "Zcash", "zCaSh", "ZCASH")) {
            val result = parser.parse("$scheme:$sapling?amount=1") as AddressUriResult.Uri
            assertEquals(scheme, sapling, result.addressUri.address)
        }
    }

    @Test
    fun aMemoOfZeroBytesOnlyIsAnEmptyMemo() {
        // `AAAA` is three zero bytes, the padding of a memo field: the wallet drops trailing zeros
        assertEquals("", memoOf("zcash:$sapling?memo=AAAA"))
        assertEquals("Hi", memoOf("zcash:$sapling?memo=SGkAAA"))
    }

    @Test
    fun theLegacyNamesAloneSetNoAmount() {
        val result = parser.parse("zcash:$sapling?blockchain_uid=zcash&token_uid=native") as AddressUriResult.Uri
        assertEquals(sapling, result.addressUri.address)
        assertNull(result.addressUri.amount)
        assertEquals(emptyMap<Any, Any>(), result.addressUri.parameters)
    }

    @Test
    fun anOptionalNameWithDigitsAndDashesIsIgnored() {
        val result = parser.parse("zcash:$sapling?amount=1&x-2=a&flag-9") as AddressUriResult.Uri
        assertEquals(setOf(AddressUri.Field.Amount), result.addressUri.parameters.keys)
        assertEquals(emptyMap<String, String>(), result.addressUri.unhandledParameters)
    }
}
