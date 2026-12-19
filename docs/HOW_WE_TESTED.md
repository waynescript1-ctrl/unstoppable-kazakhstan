# How we tested

One page: what ran, where, and what never ran. Every claim in [THREAT_MODEL.md](THREAT_MODEL.md)
names its test; this page says how far those tests reach.

## Unit tests (JVM, JDK 21)

| Module | Command | Last full run |
|--------|---------|---------------|
| `walletkit` | `./gradlew :walletkit:testDebugUnitTest` | 811 tests, all pass |
| `walletkit-chain-zcash` | `./gradlew :walletkit-chain-zcash:testDebugUnitTest` | 445 tests, all pass |
| `architecture-tests` | `./gradlew :architecture-tests:test` | 30 tests, all pass |

The last full run (19 Dec 2026, commit `1f56cd2f9`) gave 1286 tests, none failing, with `detekt`
clean and `check_translations.py` reporting every string translated. Commits after it (the rate
line, receipt, address check, shift check, customer display, refund note, block line and the
hardening of expiry, the ledger file and link reading) were each run with their own test classes
and `detekt`; their new tests are not in the counts above until the next full run.

What the unit tests reach: everything the cashier decides (memo, amounts, rate age, matching,
expiry by blocks, the Z-report bytes, the receipt text, what the customer display carries, the
shift checks, TalkBack sentences, the voice's words), the ZIP-321 parsing and building, the
National Bank rate parsing and its cache, and the privacy rules (`PrivacyRulesTest`: the memo
journal and the cashier open no network connection, memo and rate code logs only fixed text).
They do not reach Compose drawing, Android services (text-to-speech, the share sheet, the file provider at run time) or the Zcash SDK.

## Emulator runs (ARM emulator, debug build)

As recorded in [README.md](../README.md) and [FORK_README.md](../FORK_README.md#screenshots-android-emulator-debug-build-empty-wallet):

- Kazakh interface, tenge after the number, payment and donation requests, a request from a
  watch-only wallet, the supply cap, refused payment links.
- The memo journal on the Ashyq Qor fund's testnet transactions (testnet build, the fund's
  viewing key): list, search, kind and campaign filters, CSV export and its hash.
- The cashier with the testnet build and the fund's viewing key: sync, the rate, an order issued
  with its QR, the list of payments without an order.

## What never ran

- **A live testnet payment of a cashier invoice, end to end**: pay the QR from another wallet →
  *Waiting for confirmation* → *Paid ✓* → its Z-report row. No txid of such a payment is recorded.
  The receipt, the refund note and the confirmation count follow from that payment and were
  therefore not seen on a device either.
- The features added on 19 Dec after the emulator run (rate source line, shift check, public
  address notice, receipt, customer display, fee hint, block line) were not run on the emulator.
- The talking cashier has not been heard on a device; TalkBack reading was not run on a device.
- The midnight carry-over of an open order, a clock that jumped ahead, and a chain reorg were
  run only as unit tests.
- No x86_64 emulator: the Zcash SDK build ships ARM ABIs only.
