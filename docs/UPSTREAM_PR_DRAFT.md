# Draft: upstream pull request for the cashier

**Not opened.** This is a draft for a possible pull request to
`horizontalsystems/unstoppable-wallet-android`. Whether to open it, and in what shape, is the
owner's decision. Nothing below has been sent upstream.

## Title

Add a watch-only Zcash cashier: tenge invoices, paid only when mined

## Description

**What it adds.** In a Zcash wallet made from a viewing key (UFVK), a new row under the token's
balance opens a cashier screen. The cashier types an amount in tenge (or taps a saved product);
the phone fixes the ZEC amount at the current ZEC price and the National Bank of Kazakhstan's
tenge rate, numbers the order and shows a standard ZIP-321 link and QR. The memo is
`AQ1|<shop>|<invoice code>|#<order> <amount> KZT`. Orders are matched to received notes carrying
that memo and show *Waiting*, *Waiting for confirmation*, *Paid ✓* (only once every payment is
mined), *Underpaid* (with a QR for the remainder), *Overpaid* (with the extra amount; refunds need
the spending key and are not part of the cashier), *Expired* (12 blocks after issue, by block
height) or *Paid after expiry*. Payments that match no order are listed with the reason. Other
parts: a receipt for the buyer (no address, no memo), an end-of-day Z-report CSV with its SHA-256,
a shift report QR, a check for a pasted payment link (other address, changed amount or memo), a
shift check (clock, rates, voice, sync), an optional spoken announcement of paid orders through
Android's offline text-to-speech, a quiet signal, tips, a minimum invoice and a shop link.

**What it cannot do.** The cashier exists only in a viewing-key wallet, so the phone cannot spend.

**Related fix.** A `zcash:` link pasted into the recipient field of Send kept only the address;
it now fills the amount and memo as a scanned link does, and a link the strict parser refuses fills
nothing (`PastedPaymentLinkTest`).

## Files and modules touched

Measured with `git diff --stat 214feb1d0..HEAD` (upstream `develop` at `214feb1d0` is the fork's
base). The fork as a whole changes 304 files (+25 228, -178): it also holds a memo journal, the rest of
the Kazakh locale, donation memos and documentation that this pull request would leave out. The
cashier part:

| Area | Files | Lines |
|---|---|---|
| `walletkit-chain-zcash/.../modules/zcashcashier/` (logic and Compose screens) | 42 new | +4 433 |
| `walletkit-chain-zcash/src/test/.../zcashcashier/` and `cashierVectors.json` | 36 + 1 new | +3 503, +132 |
| `ZcashChainPlugin.kt`: the balance-row entry, clearing a deleted wallet's orders, the testnet switch | 1 changed | +27 -5 (shared with other features) |
| `walletkit/.../core/managers/FallbackFiatRates.kt`, `MarketKitWrapper.kt`: the National Bank tenge rate | 1 new, 1 changed | +204; +110 -8 (shared) |
| `walletkit/src/main/res/values*/strings.xml`: cashier strings in 11 locales | 11 | +177 to +183 each; `values-kk` is a new full locale (+1 962) |
| `walletkit/src/test/...`: `FallbackFiatRatesTest`, `NationalBankRequestTest`, `PastedPaymentLinkTest` | 3 new | +375 |
| `architecture-tests/`: `CashierNetworkSurfaceTest`, `CashierPaymentRulesTest`, `PrivacyRulesTest` | 3 new | +300 |

`ZcashChainPlugin.kt`, `MarketKitWrapper.kt` and the strings files also carry changes for the
other features; a real pull request would need them split.

## Tests

- 470 cashier tests in 86 classes (counted by `@Test`):
  `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashcashier.*'`
- Network surface, payment rules and privacy rules: `./gradlew :architecture-tests:test`
- Tenge rate and pasted links: `./gradlew :walletkit:testDebugUnitTest --tests '*FallbackFiatRatesTest' --tests '*NationalBankRequestTest' --tests '*PastedPaymentLinkTest'`
- Last full run of the fork: 1693 tests, all pass, at `b44dfd00c` (851 walletkit, 808
  walletkit-chain-zcash, 34 architecture-tests).

## Screenshots

All from the testnet build on an Android emulator, in `docs/img/`:

- `live-u-cashier-invoice-qr.png`: order #7, its QR and invoice code, *Waiting*
- `live-p2-paste-filled.png`: order #9's link pasted into Send, amount and memo filled
- `live-p4-paid9.png`: orders #7 to #9 *Paid ✓*, #8 *Paid after expiry*
- `live-p5-paid10.png`: order #10 *Paid ✓* with its receipt
- `live-k1-invoice-kk.png` to `live-k4-paid11-kk.png`: order #11 in Kazakh, invoice to paid
- `live-u12-partial-kk.png`, `live-u12-rest-qr-kk.png`, `live-u12-paid-kk.png`: order #12
  underpaid, its remainder QR, then paid in parts
- Recording: `docs/video/cashier-e2e.mp4` (30 s, order #10)

## Known limits

- Run only on testnet and only on an Android emulator (ARM64 system image), not on a phone and
  not on mainnet.
- The tenge rate comes from the National Bank of Kazakhstan (`nationalbank.kz`, one HTTPS GET when
  the saved rate is older than 12 hours): a new host for upstream. The cashier invoices in
  tenge only.
- Kazakh and Russian strings, and the cashier strings in the other locales, were written for this
  fork; upstream may prefer its own translation process.
- The spoken announcement has not been heard on a device; screens drawn in Compose are not
  unit-tested; the Z-report rows of the live orders were not recorded.
- Each phone keeps its own orders: two cashier phones of one shop do not share a ledger.
