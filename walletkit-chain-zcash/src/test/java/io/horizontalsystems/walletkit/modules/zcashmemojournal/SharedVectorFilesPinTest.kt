package io.horizontalsystems.walletkit.modules.zcashmemojournal

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.MessageDigest

/**
 * Pins the two vector files shared with the Zingo fork by size and SHA-256. The Zingo fork pins the
 * same numbers in `__tests__/sharedVectorFiles.unit.test.ts`, so a change to one copy fails here
 * until both copies and both pins are updated together.
 */
class SharedVectorFilesPinTest {

    private fun bytes(name: String): ByteArray =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "$name not found" }.use { it.readBytes() }

    private fun sha256(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

    @Test
    fun aq1MemoVectorsArePinned() {
        val data = bytes("aq1MemoVectors.json")
        assertEquals(72, JsonParser.parseString(data.toString(Charsets.UTF_8)).asJsonArray.size())
        assertEquals("bc337d642ba9df0996f9ce651ee4012915d5fdf9426c88ad9a17b55a72e10b3c", sha256(data))
    }

    @Test
    fun donorSearchVectorsArePinned() {
        val data = bytes("donorSearchVectors.json")
        val root = JsonParser.parseString(data.toString(Charsets.UTF_8)).asJsonObject
        assertEquals(46, root.getAsJsonArray("cases").size())
        assertEquals(3, root.getAsJsonArray("codes").size())
        assertEquals("f02203acc7da132603e604b377339d8ded16024b82b4cedc92f1386b9963e43f", sha256(data))
    }
}
