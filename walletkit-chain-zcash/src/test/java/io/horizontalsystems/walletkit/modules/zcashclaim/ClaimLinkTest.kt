package io.horizontalsystems.walletkit.modules.zcashclaim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.security.SecureRandom

class ClaimLinkTest {
    private val fixedKey = ClaimKey.of(ByteArray(32) { it.toByte() })!!

    private fun link(amount: String = "1.23", desc: String? = "Lunch", key: ClaimKey = fixedKey, network: ClaimNetwork = ClaimNetwork.Mainnet) =
        ClaimLink.create(network, BigDecimal(amount), desc, key)

    @Test
    fun bech32MatchesBip173Vectors() {
        // BIP 173 valid strings: checksum and empty data
        assertNotNull(ClaimBech32.decode("A12UEL5L"))
        assertNotNull(ClaimBech32.decode("abcdef1qpzry9x8gf2tvdw0s3jn54khce6mua7lmqqqxw"))
        assertEquals("a", ClaimBech32.decode("a12uel5l")!!.first)
        // BIP 173 invalid strings: mixed case, bad checksum, no separator
        assertNull(ClaimBech32.decode("A12uEL5L"))
        assertNull(ClaimBech32.decode("a12uel5m"))
        assertNull(ClaimBech32.decode("pzry9x0s0muk"))
        assertNull(ClaimBech32.decode("1pzry9x0s0muk"))
    }

    @Test
    fun bech32RoundTripsTheKey() {
        val text = ClaimBech32.encode("zkey", fixedKey.bytes())
        assertTrue(text.startsWith("zkey1"))
        val (hrp, bytes) = ClaimBech32.decode(text)!!
        assertEquals("zkey", hrp)
        assertTrue(bytes.contentEquals(fixedKey.bytes()))
    }

    @Test
    fun linkHasTheZip324Shape() {
        val uri = link().uri
        assertTrue(uri, uri.startsWith("https://pay.withzcash.com:65536/v1#amount=1.23&desc=Lunch&key=zkey1"))
        assertTrue(link(network = ClaimNetwork.Testnet).uri.startsWith("https://pay.testzcash.com:65536/v1#"))
        assertTrue(link(network = ClaimNetwork.Testnet).uri.contains("&key=zkeytest1"))
        // the key is in the fragment, which a browser never sends; nothing in a query
        assertFalse(uri.contains('?'))
    }

    @Test
    fun linkRoundTrips() {
        listOf(link(), link(desc = null), link(desc = "Той / сыйлық 100%"), link(amount = "0.00000001"), link(network = ClaimNetwork.Testnet))
            .forEach { original ->
                val read = ClaimLink.parse(original.uri)!!
                assertEquals(original.uri, read.uri)
                assertEquals(original.key, read.key)
                assertEquals(original.desc, read.desc)
                assertEquals(0, original.amount.compareTo(read.amount))
                assertEquals(original.network, read.network)
            }
    }

    @Test
    fun theDraftsSecondPathIsRead() {
        val uri = link().uri.replace(":65536/v1#", ":65536/payment/v1#")
        assertNotNull(ClaimLink.parse(uri))
        // Bech32 in upper case is valid (BIP 173) and fits a QR's alphanumeric mode; mixed case is not
        val upper = link().uri.let { it.substringBefore("&key=") + "&key=" + it.substringAfter("&key=").uppercase() }
        assertEquals(fixedKey, ClaimLink.parse(upper)!!.key)
    }

    @Test
    fun malformedLinksAreRefused() {
        val good = link().uri
        val key = good.substringAfter("&key=")
        val bad = listOf(
            good.replace("65536", "443"),
            good.replace("https://", "http://"),
            good.replace("pay.withzcash.com", "pay.withzcash.com.evil.example"),
            good.replace("/v1#", "/v2#"),
            good.replace("/v1#", "/v1?x=1#"),
            good.replace("#amount=1.23&", "#"),
            good.replace("amount=1.23", "amount=1,23"),
            good.replace("amount=1.23", "amount=1.123456789"),
            good.replace("amount=1.23", "amount=0"),
            good.replace("amount=1.23", "amount=.5"),
            good.replace("amount=1.23", "amount=1."),
            good.replace("amount=1.23", "amount=21000000"),
            good.replace("amount=1.23", "amount=-1"),
            good.replace("desc=Lunch&", "desc=&"),
            good.replace("desc=Lunch&", "desc=Lun+ch&"),
            good.replace("desc=Lunch&", "desc=%0A&"),
            good.replace("desc=Lunch&", "desc=%zz&"),
            // order of the draft: amount, desc, key
            "https://pay.withzcash.com:65536/v1#key=$key&amount=1.23",
            "$good&key=$key",
            "$good&extra=1",
            good.replace(key, key.dropLast(1) + if (key.last() == 'q') 'p' else 'q'),
            good.replace(key, key.take(10) + key.drop(10).uppercase()),
            good.replace("zkey1", "zkeytest1"),
            good.replace(key, ClaimBech32.encode("zkey", ByteArray(31))),
            good.replace(key, ClaimBech32.encode("zkey", ByteArray(33))),
            "zcash:zs1abc?amount=1",
            "",
        )
        bad.forEach { assertNull(it, ClaimLink.parse(it)) }
    }

    @Test
    fun aTestnetKeyNeverOpensOnMainnet() {
        val testnet = link(network = ClaimNetwork.Testnet).uri
        val swapped = testnet.replace("pay.testzcash.com", "pay.withzcash.com")
        assertNull(ClaimLink.parse(swapped))
    }

    @Test
    fun theKeyIsNeverPrinted() {
        val l = link()
        val keyText = l.uri.substringAfter("&key=")
        assertFalse(l.toString().contains(keyText))
        assertFalse(l.redacted.contains(keyText))
        assertFalse(l.key.toString().contains(keyText))
        assertTrue(l.redacted.endsWith("&key=…"))
        // no hex dump of the key either
        val hex = l.key.bytes().joinToString("") { "%02x".format(it) }
        assertFalse(l.toString().contains(hex))
        assertFalse(l.key.toString().contains(hex))
        assertNotEquals(hex.take(16), l.key.fingerprint)
    }

    @Test
    fun theSenderFundsTheAmountPlusTheClaimFee() {
        assertEquals(0, BigDecimal("1.23001").compareTo(link().fundedAmount))
    }

    @Test
    fun keysAreRandomAndDerivedKeysAreStable() {
        val r = SecureRandom()
        val keys = List(50) { ClaimKey.random(r) }
        assertEquals(50, keys.toSet().size)
        val xsk = ByteArray(169) { (it * 7).toByte() }
        assertEquals(ClaimKey.fromExtendedSpendingKey(xsk), ClaimKey.fromExtendedSpendingKey(xsk.copyOf()))
        val other = xsk.copyOf().also { it[0] = 1 }
        assertNotEquals(ClaimKey.fromExtendedSpendingKey(xsk), ClaimKey.fromExtendedSpendingKey(other))
    }

    @Test
    fun personalisationIsZip324s() {
        // BLAKE2b-256 with the 16-byte personalisation "Zcash_PaymentURI" differs from the plain hash
        val xsk = ByteArray(169)
        val plain = ClaimKey.blake2b256(xsk, ByteArray(16))
        assertFalse(plain.contentEquals(ClaimKey.fromExtendedSpendingKey(xsk).bytes()))
    }

    @Test
    fun keyBytesAreACopy() {
        val k = ClaimKey.random()
        k.bytes()[0] = (k.bytes()[0] + 1).toByte()
        assertEquals(k, ClaimKey.of(k.bytes()))
    }

    @Test
    fun claimCodeHasNoLogging() {
        val dir = File("src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim")
        assertTrue(dir.absolutePath, dir.isDirectory)
        val calls = Regex("""\b(Log\.[a-z]|Timber\.|println\(|print\(|printStackTrace)""")
        dir.listFiles()!!.filter { it.extension == "kt" }.forEach { file ->
            assertFalse(file.name, calls.containsMatchIn(file.readText()))
        }
    }
}
