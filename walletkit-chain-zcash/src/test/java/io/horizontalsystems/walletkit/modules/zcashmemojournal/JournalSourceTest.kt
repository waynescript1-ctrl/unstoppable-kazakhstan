package io.horizontalsystems.walletkit.modules.zcashmemojournal

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalSourceTest {

    @Test
    fun noAdapterYet_isWaiting() {
        assertEquals(JournalSource.Waiting, JournalSources.current<String> { null })
    }

    @Test
    fun adapterPresent_isReady() {
        assertEquals(JournalSource.Ready("zcash"), JournalSources.current { "zcash" })
    }

    @Test
    fun waitsThenShowsJournalOnceAdapterIsReady() = runBlocking {
        var adapter: String? = null
        val ready = MutableStateFlow(0)
        val states = async { JournalSources.of(ready) { adapter }.take(2).toList() }
        yield()
        adapter = "zcash"
        ready.value = 1
        assertEquals(listOf(JournalSource.Waiting, JournalSource.Ready("zcash")), states.await())
    }

    @Test
    fun adapterAlreadyReady_firstStateIsJournal() = runBlocking {
        val states = JournalSources.of(MutableStateFlow(0)) { "zcash" }.take(1).toList()
        assertEquals(listOf(JournalSource.Ready("zcash")), states)
    }

    @Test
    fun walletReload_goesBackToWaiting() = runBlocking {
        var adapter: String? = "old"
        val ready = MutableStateFlow(0)
        val states = async { JournalSources.of(ready) { adapter }.take(3).toList() }
        yield()
        adapter = null
        ready.value = 1
        yield()
        adapter = "new"
        ready.value = 2
        assertEquals(
            listOf(JournalSource.Ready("old"), JournalSource.Waiting, JournalSource.Ready("new")),
            states.await()
        )
    }
}
