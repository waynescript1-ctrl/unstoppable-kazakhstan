# Unstoppable Wallet: Kazakhstan edition (Android fork)

Fork of Unstoppable Wallet for the Unstoppable Challenge question "What would you add to a Zcash wallet built for Kazakhstan?". Branch: `kazakhstan-edition`.

![One memo format, one name client, three wallets: the donor pays from this fork with an AQ1 memo, a payer in Zingo pays a ZNS name after a Zcash.me profile check, the Ashyq Qor fund counts the gift by its public viewing key, and anyone audits with a watch-only wallet](docs/kazakhstan-edition/pipeline.png)

This fork is one of three parts that share one memo format (`AQ1`) and one ZNS client: the [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor) fund, this wallet, and a Zingo branch that checks a Zcash.me profile before a payment to a name.

## What was added and why

| Feature | Why for Kazakhstan |
|---|---|
| Kazakh interface (`values-kk`, language list entry "Қазақша" with flag) | Users read prices, fees and warnings in their own language. |
| Tenge (KZT, ₸) as base currency, with the National Bank of Kazakhstan rate as a fallback | A shop or a donor thinks in tenge, not dollars. |
| Zcash payment request on Receive: amount, memo (up to 512 bytes, live byte counter) and label, encoded as a ZIP-321 link and QR | A shop or a fund can issue "pay 0.05 ZEC, memo = order number" and match the shielded payment by memo. |

The memo is the point for the Ashyq Qor fund: donations carry `AQ1|<campaign>|<donor_code>` (format in the Ashyq Qor `CONTRACT.md`), and the fund's page produces the same ZIP-321 link. A donor can scan it with this wallet or paste the link, and the memo reaches the fund unchanged. Any shop can use the same flow with its own order number.

## How to try each feature

Build: `./gradlew :app:assembleBaseDebug` (run it from a path without non-ASCII characters).

1. **Kazakh:** Settings > Appearance > Language > Қазақша.
2. **Tenge:** Settings > Appearance > Base Currency > KZT. Prices appear in ₸ after the first rate download (needs internet).
3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount. Enter amount, memo, optional label > Confirm. The QR and the Copy/Share link become `zcash:<address>?amount=...&memo=...&label=...` (memo base64url as ZIP-321 requires). A transparent address asks for the label only (no memos there).

## Screenshots (Android emulator, debug build, empty wallet)

| Screen | File |
|---|---|
| Base currency list with KZT and the flag | [01](docs/kazakhstan-edition/01_currency_list_kzt.png) |
| Balance in tenge | [02](docs/kazakhstan-edition/02_main_screen_tenge.png) |
| Receive ZEC, plain address | [03](docs/kazakhstan-edition/03_receive_zec_before.png) |
| Set Amount with Memo and Label | [04](docs/kazakhstan-edition/04_receive_memo_label_dialog.png) |
| Resulting request and QR | [05](docs/kazakhstan-edition/05_receive_payment_request_qr.png) |
| Language list with Қазақша | [06](docs/kazakhstan-edition/06_language_list_kazakh.png) |
| Settings in Kazakh | [07](docs/kazakhstan-edition/07_settings_kazakh.png) |
| Balance in Kazakh and tenge | [08](docs/kazakhstan-edition/08_main_screen_kazakh_tenge.png) |
| Set Amount in Kazakh | [09](docs/kazakhstan-edition/09_receive_dialog_kazakh.png) |
| Request in Kazakh | [10](docs/kazakhstan-edition/10_receive_request_kazakh.png) |

## Tests

Unit tests (`:walletkit:testDebugUnitTest`), all passing in the last run:

- `ZcashRequestUriTest`: 9 tests (ZIP-321 request building, memo encoding, byte limit)
- `ZcashPaymentUriTest`: 16 tests
- `ZcashUriDuplicateParamsTest`, `ZcashUriAmountTest`, `ZcashUriRulesTest`: `zcash:` link rules of ZIP 321 (duplicate parameters, amount grammar and 21 000 000 ZEC cap, `req-`, unpadded base64url memo)
- `AddressUriParserAmountTest`: 9 tests (amount and percent-encoded `&`/`=` in payment links)
- `FallbackFiatRatesTest`: 8 tests (National Bank RSS parsing, 12-hour cache, keeping the last good rate on failure)

The emulator run also found and fixed two real defects in this branch: the tenge rate was fetched only on a manual refresh (all prices read "n/a"), and the memo and label fields lost keyboard focus after each key.

## Known limits

- Tenge rates are a display fallback only: the official National Bank USD rate multiplies USD prices. It is not a market rate, and nothing in sending or swapping depends on it.
- Historical fiat values in tenge: the app keeps no dated rates, so converting an old price at today's rate would be wrong. Only prices from the last 24 hours are converted; for older transactions the fiat value is shown as unknown. Switch the base currency to USD to see history.
- If the tenge rate cannot be loaded the app retries three times (after 5 s, 30 s, 2 min); until it loads, tenge prices stay empty (`MarketKitWrapper.fallbackRateUnavailable` is true, not yet shown in the UI).
- Receive addresses of Zcash wallets are already unified addresses, reduced to the Orchard receiver on purpose: from NU8 ZIP 219 closes Sapling deposits, so a Sapling receiver would steer a sender into a transaction no block accepts, and a transparent receiver would leak the payment. The wallet has no other receiving pool (Ironwood is a migration target, not a deposit pool). The separate transparent address stays available in the Receive address-type switch. Nothing to change until the SDK exposes an Ironwood receiver.
- The memo journal shows the newest 1000 incoming transactions.
- The `ZCASH_TESTNET` build field exists in debug builds only; `./gradlew :app:checkReleaseHasNoTestnetSwitch` fails if a release BuildConfig contains it.
- The Kazakh translation covers part of the strings; the `values-kk` pluralization has one form only, as the language needs.
- Kazakh covers 578 strings, the core wallet screens. Other screens fall back to English (for example "Blockchain Settings", "About App", "Receive ZEC", "Shielded" are still English). The translation was machine-assisted and needs review by a native speaker before release.
- The amount field of the request dialog is a plain text field (inherited from upstream) and does not reject letters.
- Tested on an emulator with an empty wallet and no real payment; scanning the QR with a second wallet and receiving a memo on mainnet is not yet verified end to end.
- iOS is not touched. No upstream pull request yet.

## Memo journal (watch-only Zcash)

A wallet created from a Unified Full Viewing Key shows a **Memo journal** row on the ZEC balance page. The screen lists every incoming shielded transaction with its amount, date, confirmations and **all** memos (upstream kept only the first memo of a transaction). A search field filters by memo text, donor code or txid; the header shows the count and the sum of the rows currently visible.

Memos in the Ashyq Qor format (`AQ1|slug|CODE|note`, and the vote, anchor and spend variants of `docs/ZIP_DRAFT_PUBLIC_FUND_MEMOS.md`) get a badge (Donation, Vote, Anchor, Spend) with the parsed fields; any other memo is shown as plain text. The parser follows the reading rules of the draft: tolerant to case, spaces and `I/L/O` in donor codes, optional check symbol, 512-byte limit, invisible and control characters removed for display. Empty, broken or oversize memos never crash it.

Code: `walletkit-chain-zcash/.../modules/zcashmemojournal/` (`FundMemo` parser, `MemoJournal` filter and totals, view model, screen). Tests: `FundMemoTest` (15) and `MemoJournalTest` (5), `:walletkit-chain-zcash:testDebugUnitTest`.

Limits: the badge is a label, not proof. The draft counts spend and anchor memos only on outgoing rows and donation and vote memos only on incoming ones; the journal lists incoming transactions only and does not apply that direction rule, so anyone can make an incoming memo look like a spend. Not verified on a device: the wallet here is mainnet-only and the public Ashyq Qor fund key is a testnet key.

## Build

```
./gradlew :app:assembleBaseDebug          # debug APK; run from a path without non-ASCII characters
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
./gradlew detekt :architecture-tests:test # the static checks AGENTS.md requires before a pull request
```

JDK 17 or newer and the Android SDK are needed (the unit and architecture tests were run with JDK 21: 907 tests, all passing). Debug builds can watch a testnet viewing key with `-PzcashTestnet=true` (a TESTNET badge marks it).

## Use of AI

The code, tests and documentation of this fork were written with Claude Code (Anthropic) under the direction of the project's single author. Commits made from the second computer are signed "Wayne (laptop)".

---

<sub><i>«Адамшылықтың алды — махаббат, ғадаләт, сезім.»<br>The foremost of humanity is love, justice, feeling. (Abai, Qara sözder, Word 45; translation ours)</i></sub>
