package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import io.horizontalsystems.walletkit.entities.AddressUri
import io.horizontalsystems.walletkit.modules.zcashmemojournal.FundMemo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/**
 * Step 2 of the path of one donation (README, docs/path-of-money.svg): the Ashyq Qor fund's
 * ZIP-321 link for its testnet donation, exactly as the fund's `python -m tools path` builds it
 * (`payment_uri` of a receive address of its fund2 watch-only wallet, 0.01 TAZ, the donation's
 * memo, from `docs/runs/live-run-2.wallet-export.json` and `tools/path.py` of
 * waynescript1-ctrl/ashyq-qor), read by this wallet's strict ZIP-321 parser and by the cashier's
 * link check.
 */
class CashierFundLinkTest {
    private val fund = "utest1y28lfjqqce8f6uurmlheazhftwkplamz2vdmvt2evkpdymd5lzh4eaawn5zqv9l0d99smzgx4fm4nd07d73k5vkdvqmdjq9d6ycnl8jg"
    private val memo = "AQ1|auyl-mektep|77S25X98|round Q4: school books"
    private val link = "zcash:$fund?amount=0.01&memo=QVExfGF1eWwtbWVrdGVwfDc3UzI1WDk4fHJvdW5kIFE0OiBzY2hvb2wgYm9va3M"

    @Test
    fun theFundsLinkIsReadWithItsAddressAmountAndMemo() {
        val uri = (AddressUriParser(null, null).parse(link) as AddressUriResult.Uri).addressUri
        assertEquals("zcash", uri.scheme)
        assertEquals(fund, uri.address)
        assertEquals(0, BigDecimal("0.01").compareTo((uri.amount as AddressUri.Amount.Decimals).value))
        assertEquals(memo, uri.memo)
        // the memo is the fund's AQ1 donation, which the memo journal reads as such
        assertEquals(FundMemo.Donation("auyl-mektep", "77S25X98", "round Q4: school books"), FundMemo.parse(uri.memo!!))
    }

    @Test
    fun theCashierSeesTheFundsLinkAsNoOrderOfItsOwn() {
        // A fund donation is not a shop invoice: its note is not `#<n> <amount> KZT`, so even a
        // cashier on the fund's own address names no order, and any other cashier sees another address.
        assertEquals(CashierLinkCheck.Result.NoOrder, CashierLinkCheck.check(link, fund, emptyList()))
        val order = ShopOrder(1, "auyl-mektep", "77S25X98", BigDecimal("2500"), BigDecimal("250000"), BigDecimal("0.01"), 0, 900, 3_000_000)
        assertEquals(CashierLinkCheck.Result.Changed(1), CashierLinkCheck.check(link, fund, listOf(order)))
        val other = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        assertEquals(CashierLinkCheck.Result.OtherAddress, CashierLinkCheck.check(link, other, emptyList()))
    }

    @Test
    fun aChangedCopyOfTheFundsLinkIsRefused() {
        val parser = AddressUriParser(null, null)
        // the `%30` trick: read raw, `1%30` is not an amount
        assertEquals(AddressUriResult.WrongUri, parser.parse(link.replace("amount=0.01", "amount=0.01%30")))
        // padding on the memo is not canonical base64url
        assertEquals(AddressUriResult.WrongUri, parser.parse("$link="))
    }
}
