package io.horizontalsystems.walletkit.modules.receive

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import org.junit.Assert.assertEquals
import org.junit.Test

class RequestConfirmTest {

    private val enabled = RequestConfirm(enabled = true)
    private val refused = RequestConfirm(enabled = false)
    private val zcash = ZcashRequestUri.MAX_AMOUNT_DECIMALS

    @Test
    fun anAmountAboveTheSupplyCapIsRefusedAndGrey() {
        val confirm = RequestConfirm.of(true, "AQ1|baspana-almaty|7KQ2M9XD|", zcash, "21000001")
        assertEquals(refused, confirm)
        assertEquals(true, confirm.grey)
    }

    @Test
    fun theCapItselfAndNoAmountAreAccepted() {
        assertEquals(enabled, RequestConfirm.of(true, "", zcash, "21000000"))
        assertEquals(false, RequestConfirm.of(true, "", zcash, "21000000").grey)
        assertEquals(enabled, RequestConfirm.of(true, "", zcash, ""))
        assertEquals(enabled, RequestConfirm.of(true, "", zcash, "0"))
        assertEquals(enabled, RequestConfirm.of(true, "", zcash, "0.00000001"))
    }

    @Test
    fun aMemoOverTheLimitOrAnInvalidCampaignIsRefused() {
        assertEquals(enabled, RequestConfirm.of(true, "ж".repeat(256), zcash, "1"))
        assertEquals(refused, RequestConfirm.of(true, "ж".repeat(257), zcash, "1"))
        // null: the campaign slug is not valid, so there is no memo to build
        assertEquals(refused, RequestConfirm.of(true, null, zcash, "1"))
    }

    @Test
    fun otherCoinsKeepTheirOwnRules() {
        // no memo field and no decimals limit: the dialog of other coins always confirms
        assertEquals(enabled, RequestConfirm.of(false, null, null, "21000001"))
        assertEquals(enabled, RequestConfirm.of(false, "ж".repeat(600), null, ""))
    }
}
