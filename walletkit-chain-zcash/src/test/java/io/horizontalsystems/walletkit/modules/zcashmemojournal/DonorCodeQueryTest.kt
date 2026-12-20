package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DonorCodeQueryTest {

    @Test
    fun receiptFormReadsAsTheJournalCode() {
        assertEquals("E90QWA2D", DonorCodeQuery.key("E90Q-WA2D-Q"))
        assertEquals("7KQ2M9XD", DonorCodeQuery.key("7KQ2M9XDF"))
    }

    @Test
    fun caseSpacesAndDashesAreIgnored() {
        assertEquals("E90QWA2D", DonorCodeQuery.key(" e90q wa2d q "))
        assertEquals("E90QWA2D", DonorCodeQuery.key("e90q-wa2d"))
        assertEquals("E90QWA2D", DonorCodeQuery.key("E90Q\u2011WA2D\u2013Q"))
    }

    @Test
    fun lettersReadAsDigitsFollowTheParser() {
        assertEquals("E90QWA2D", DonorCodeQuery.key("E9OQ-WA2D"))
        assertEquals("05VA0QHP", DonorCodeQuery.key("o5va-oqhp-z"))
    }

    @Test
    fun aCodeTypedInLowerCaseIsFoundOnATurkishOrAzerbaijaniPhone() {
        // there a lower-case i capitalises to a dotted İ, which is no code letter: the code must still read
        val default = Locale.getDefault()
        try {
            for (language in listOf("tr", "az")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, "7KQ1M9XD", DonorCodeQuery.key("7kqi-m9xd"))
                assertEquals(language, "E90QWA2D", DonorCodeQuery.key("e9oq wa2d"))
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun aGroupOfFourIsEnough() {
        assertEquals("E90Q", DonorCodeQuery.key("e90q-"))
        assertNull(DonorCodeQuery.key("E90"))
    }

    @Test
    fun otherTextNamesNoCode() {
        assertNull(DonorCodeQuery.key("for the shelter"))
        assertNull(DonorCodeQuery.key("E90Q-WA2D-Q-1"))
        assertNull(DonorCodeQuery.key("Мысықтарға"))
        assertNull(DonorCodeQuery.key(""))
    }

    @Test
    fun wrongCheckSymbolNamesNoCodeAndIsReported() {
        assertNull(DonorCodeQuery.key("E90Q-WA2D-Z"))
        assertTrue(DonorCodeQuery.checkSymbolMismatch("E90Q-WA2D-Z"))
        assertTrue(DonorCodeQuery.checkSymbolMismatch("e90qwa2dz"))
        assertTrue(DonorCodeQuery.checkSymbolMismatch("ABCD EFGH J"))
    }

    @Test
    fun matchingOrMissingCheckSymbolIsNoMismatch() {
        assertFalse(DonorCodeQuery.checkSymbolMismatch("E90Q-WA2D-Q"))
        assertFalse(DonorCodeQuery.checkSymbolMismatch("E90QWA2D"))
        assertFalse(DonorCodeQuery.checkSymbolMismatch(""))
    }

    @Test
    fun wordsOfNineLettersAreNoMismatch() {
        // read as codes they would be D0NAT10NS and PRESCH001, but they are words being searched for
        assertFalse(DonorCodeQuery.checkSymbolMismatch("donations"))
        assertFalse(DonorCodeQuery.checkSymbolMismatch("pre-school"))
    }
}
