package io.horizontalsystems.walletkit.modules.zcashmemojournal

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** What the memo journal page shows: a wait note until the wallet's adapter exists, then the journal. */
sealed interface JournalSource<out T> {
    data object Waiting : JournalSource<Nothing>
    data class Ready<T>(val adapter: T) : JournalSource<T>
}

object JournalSources {
    fun <T : Any> current(lookup: () -> T?): JournalSource<T> =
        lookup()?.let { JournalSource.Ready(it) } ?: JournalSource.Waiting

    /**
     * Looks the adapter up now and again each time [adaptersReady] fires, so a page opened while
     * the wallet is still starting (or reloading) switches to the journal as soon as it is ready.
     */
    fun <T : Any> of(adaptersReady: Flow<*>, lookup: () -> T?): Flow<JournalSource<T>> =
        adaptersReady
            .map { current(lookup) }
            .onStart { emit(current(lookup)) }
            .distinctUntilChanged()
}
