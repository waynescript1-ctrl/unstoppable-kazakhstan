package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * The journal search has one source: the text the search field keeps, which survives a reload of
 * the wallet's adapter and a restored process. A ViewModel made anew (it starts with no search)
 * takes that text over, so the field and the rows always agree.
 */
object JournalQuery {
    /** The search to give the ViewModel in use, or null when it already has the field's text. */
    fun reapply(fieldText: String, viewModelQuery: String): String? = fieldText.takeIf { it != viewModelQuery }
}
