# Who can use this, and what it costs them

This page is for someone deciding whether to take the cashier and the rest of this fork into use. Numbers come from the repository at the commit that last edited this page. Details of the cashier: [CASHIER.md](CASHIER.md). Threat model: [THREAT_MODEL.md](THREAT_MODEL.md).

## For whom

| Who | Why it fits |
|---|---|
| A shop or a market stall in Kazakhstan | Prices are in tenge, the customer pays in ZEC, and the cashier phone cannot spend the shop's money. |
| A cafe | Orders are numbered, each one gets its own QR, and the phone can say aloud "Төлем қабылданды" with the amount once the payment is mined. |
| A charity fund in Kazakhstan | Donation requests carry an AQ1 memo with a donor code, and a watch-only wallet lists every donation by campaign. With a public viewing key, anyone can audit the fund. |
| Horizontal Systems (Unstoppable Wallet) | The Kazakh translation, tenge, ZIP-321 requests and the memo journal are split into `pr2/*` branches ready to propose upstream (see [FORK_README.md](../FORK_README.md#branches-for-upstream-pull-requests)). Two smaller changes are already open as pull requests (README, *Upstream contributions*). |

## What they get

- **A cashier in tenge.** The cashier types an amount in ₸ or taps a product. The phone fixes the ZEC amount at the current rate and numbers the order.
- **A ZIP-321 invoice.** The QR and link hold the shop's shielded address, the ZEC amount and the memo `AQ1|<shop>|<invoice code>|#<order> <amount> KZT`. Any Zcash wallet that reads ZIP 321 can pay it.
- **"Paid" only after a block.** An order paid by a payment that is not mined yet shows *Waiting for confirmation*. It turns *Paid ✓* once every payment for it is mined. Orders expire 12 blocks after issue, counted by block height, not by the phone's clock.
- **A Z-report** at the end of the day: a CSV of orders, ZEC and tenge at the rate of issue, and txids, with its SHA-256.

## What to do

**Try it.** Install the testnet APK of [build-weekend-2026-rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5) (built from `3e70e99ca`, SHA-256 `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb`). Add a watch wallet from a viewing key (Manage Wallets > Watch Wallet), then open Balance > ZEC > Cashier. This APK runs on Zcash testnet only. The same pre-release also has a mainnet APK (SHA-256 `34387f102bb4b37827d3ec7d3bd049b6d2d8ec4042c910f30a36bbca9d4c9e1b`); the cashier was checked on testnet only, so try it there before taking real ZEC.

**Merge it.** The size of the change, counted with `git diff --stat 214feb1d0..HEAD` at commit `9129a68fa`:

| Part | Files | Lines added | Lines removed |
|---|---|---|---|
| Whole fork | 271 | 23 543 | 164 |
| The same, without `.md` files, images and string resources (translations) | 205 | 18 008 | 140 |
| Cashier code (`walletkit-chain-zcash/.../modules/zcashcashier/`) | 42 | 4 400 | 0 |
| Cashier tests and `cashierVectors.json` | 34 | 3 251 | 0 |

The cashier is a module of its own. Its entry point appears only on a wallet watched from a viewing key (`CashierGate.kt`). It needs no server and no API key.

## What it costs

- **Network fee.** The customer's wallet pays the Zcash fee of the payment. Under ZIP 317 a simple payment costs at least 0.0001 ZEC. The shop pays nothing to receive.
- **The rate.** The ZEC price comes from Unstoppable's price server in USD. The tenge rate comes from the National Bank of Kazakhstan (`nationalbank.kz/rss/get_rates.cfm`, one HTTPS request with only the date). No paid data feed is used.
- **No processor.** No payment processor, no monthly fee, no server of the fork's own.

## What they gain

- Customers who hold ZEC can pay without converting first.
- The money goes straight to the shop's own address, with no processor in between that holds it or takes a share.
- The memo ties each payment to its order, so the shop does not have to match amounts by hand.

What is not measured: how many shops or customers would use it, the time saved at the till, and any sales figure. No such data was collected.

## Security

| Risk | What the fork does | Test class |
|---|---|---|
| The cashier phone is lost or misused | It holds the viewing key only, no spending key. Only a wallet made from a viewing key shows the Cashier entry | `CashierCannotSpendTest` |
| A stale rate prices the order wrong | No tenge invoice when the tenge rate was loaded more than 3 days ago, or when the price is older than 4 minutes at the moment of issue | `CashierRateTest`, `FallbackFiatRatesTest` |
| The customer pays twice | The order shows as overpaid and the second payment is flagged. The same payment listed twice is not counted twice | `CashierMatchTest` (`paidTwiceIsOverpaidAndFlagged`, `aDuplicateListingIsNotPaidTwice`) |
| A swapped QR or a changed amount | The QR is shown only when its link reads back as the order. A link to another address is refused even with the order's amount and memo, and a link with the order's memo and another amount is reported as changed | `CashierLinkCheckTest` |
| A payment not mined yet is taken as paid | It shows *Waiting for confirmation*, is not counted as paid in the Z-report, and is never announced aloud | `CashierMatchTest`, `CashierZReportTest`, `CashierVoiceTest` |
| The phone's clock is moved to expire or revive an order | Expiry follows block height | `CashierBlockExpiryTest` |
| A `zcash:` link with repeated parameters or a malformed amount | Refused, nothing is prefilled | `ZcashUriDuplicateParamsTest`, `ZcashUriAmountTest`, `RefusedPaymentLinkTest` |

What the viewing key still shows: every incoming and outgoing payment of that account with amount and memo, and the balance. The shop should use the account only for receiving and keep its spending key on another device ([CASHIER.md](CASHIER.md#security)).

Six testnet invoices were paid on an emulator (orders #7 to #12, the last four by pasting the link into Send, #12 in two parts through its remainder QR, [HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)). Not covered: their Z-report rows were not recorded, and the talking cashier has not been heard on a device. Two cashier phones of one shop each keep their own orders. Refunds need the spending key and are not part of the cashier.
