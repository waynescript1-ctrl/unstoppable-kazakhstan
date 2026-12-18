package io.horizontalsystems.walletkit.modules.balance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The "tenge rate unavailable" note under the balance total
class FiatRateNoteTest {

    private fun state(unavailable: Boolean, hidden: Boolean) = BalanceUiState(
        balanceViewItems = emptyList(),
        viewState = null,
        isRefreshing = false,
        nonStandardAccount = false,
        errorMessage = null,
        balanceTabButtonsEnabled = true,
        networkAvailable = true,
        loading = false,
        balanceHidden = hidden,
        totalUiState = TotalUIState("", "", false),
        fiatRateUnavailable = unavailable,
    )

    @Test
    fun shownWhileTheRateIsMissing() {
        assertTrue(state(unavailable = true, hidden = false).showsFiatRateUnavailableNote)
    }

    @Test
    fun hiddenOnceTheRateLoads() {
        assertFalse(state(unavailable = false, hidden = false).showsFiatRateUnavailableNote)
    }

    @Test
    fun hiddenWithTheBalance() {
        // a hidden balance shows no prices, so there is nothing for the note to explain
        assertFalse(state(unavailable = true, hidden = true).showsFiatRateUnavailableNote)
    }

    @Test
    fun theDefaultStateHasNoNote() {
        val default = BalanceUiState(
            balanceViewItems = emptyList(),
            viewState = null,
            isRefreshing = false,
            nonStandardAccount = false,
            errorMessage = null,
            balanceTabButtonsEnabled = true,
            networkAvailable = true,
            loading = false,
            balanceHidden = false,
            totalUiState = TotalUIState("", "", false),
        )
        assertFalse(default.showsFiatRateUnavailableNote)
    }
}
