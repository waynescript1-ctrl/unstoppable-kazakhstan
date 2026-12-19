package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JournalQueryTest {

    @Test
    fun aNewViewModelGetsTheTextTheFieldKept() {
        // the adapter reloaded (or the process was restored): the field still shows the search
        assertEquals("E90Q-WA2D", JournalQuery.reapply(fieldText = "E90Q-WA2D", viewModelQuery = ""))
    }

    @Test
    fun aViewModelThatAgreesIsLeftAlone() {
        assertNull(JournalQuery.reapply(fieldText = "asar", viewModelQuery = "asar"))
        assertNull(JournalQuery.reapply(fieldText = "", viewModelQuery = ""))
    }

    @Test
    fun aClearedFieldClearsTheViewModel() {
        assertEquals("", JournalQuery.reapply(fieldText = "", viewModelQuery = "asar"))
    }
}
