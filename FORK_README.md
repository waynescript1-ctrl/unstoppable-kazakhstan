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
| Donation requests from a watch-only Zcash wallet: Set Amount, memo, Fund campaign and label on Receive of a wallet that holds only the Unified Full Viewing Key | A fund keeps its spending key offline and still issues campaign requests from the phone that watches the donations arrive. |
| Memo journal campaign rows: count, received and spent of each campaign; a tap narrows the journal to that campaign, a chip clears it | A donor, a volunteer or an auditor sees one campaign's money in and out on one screen. |
| SHA-256 of every journal CSV export, in the journal header and as the share text (`sha256sum` line) | Two auditors who export the same rows compare one hash instead of two spreadsheets. |

The memo is the point for the Ashyq Qor fund: donations carry `AQ1|<campaign>|<donor_code>` (format in the Ashyq Qor `CONTRACT.md`), and the fund's page produces the same ZIP-321 link. A donor can scan it with this wallet or paste the link, and the memo reaches the fund unchanged. Any shop can use the same flow with its own order number.

## How to try each feature

Build: `./gradlew :app:assembleBaseDebug` (run it from a path without non-ASCII characters).

1. **Kazakh:** Settings > Appearance > Language > Қазақша.
2. **Tenge:** Settings > Appearance > Base Currency > KZT. Prices appear in ₸ after the first rate download (needs internet).
3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount. Enter amount, memo, optional label > Confirm. The QR and the Copy/Share link become `zcash:<address>?amount=...&memo=...&label=...` (memo base64url as ZIP-321 requires). A transparent address asks for the label only (no memos there).
4. **Donation request from a watch-only wallet:** add a Watch Wallet from a Unified Full Viewing Key (Manage Wallets, then Watch Wallet), open ZEC > Receive Address > Set Amount. Enter a Fund campaign (for example `baspana-almaty`): the memo becomes `AQ1|baspana-almaty|<donor code>|<note>` and the donor code is shown under the field. Other watch wallets show the plain address as before.
5. **Campaign filter:** in the Memo journal, tap a row under "By campaign". The list, the totals and the CSV export keep only that campaign, incoming and outgoing; tap the row again or the chip above the list to clear it. With the Spends filter a campaign row counts the spends shown and reads only "Spent …", with no "0 ZEC" received beside it.
6. **Export hash:** in the Memo journal, tap the share icon. The share text is `<sha256>  memo-journal-<date>.csv`, and the journal header shows "SHA-256 of the last export" with the first and last 8 digits; tap it to copy all 64. `sha256sum -c` on a computer checks the received file against that line.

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

Memo journal, debug build with `-PzcashTestnet=true`, watch-only wallet from the public Ashyq Qor fund viewing key (testnet), filmed on 18 Dec 2026:

| Screen | File |
|---|---|
| Watch wallet "Ashyq Qor fund", ZCASH TESTNET badge | [11](docs/kazakhstan-edition/11_watch_wallet_testnet.png) |
| ZEC page with the Memo journal row | [12](docs/kazakhstan-edition/12_zec_page_memo_journal_row.png) |
| Journal: 4 incoming payments (2 donations, 2 votes), total 0.0902 ZEC | [13](docs/kazakhstan-edition/13_memo_journal_fund_testnet.png) |
| Search "QMG4": one donor's donation and vote, 0.0601 ZEC | [14](docs/kazakhstan-edition/14_memo_journal_search.png) |
| Screen recording, 30 s | [memo-journal-emulator.mp4](docs/kazakhstan-edition/video/memo-journal-emulator.mp4) |

## Video

[![Unstoppable Wallet · Kazakhstan edition](docs/kazakhstan-edition/video/poster.jpg)](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.mp4)

[Watch the 93-second video](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.mp4), with subtitles in [English](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.en.srt), [Kazakh](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.kk.srt) and [Russian](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.ru.srt). Phone screens in it are recordings of the debug build on the Android emulator.

## Tests

Unit tests (`:walletkit:testDebugUnitTest`), all passing in the last run:

- `ZcashRequestUriTest`: 9 tests (ZIP-321 request building, memo encoding, byte limit)
- `ZcashPaymentUriTest`: 16 tests
- `ZcashUriDuplicateParamsTest`, `ZcashUriAmountTest`, `ZcashUriRulesTest`: `zcash:` link rules of ZIP 321 (duplicate parameters, amount grammar and 21 000 000 ZEC cap, `req-`, unpadded base64url memo)
- `AddressUriParserAmountTest`: 9 tests (amount and percent-encoded `&`/`=` in payment links)
- `FallbackFiatRatesTest`: 8 tests (National Bank RSS parsing, 12-hour cache, keeping the last good rate on failure)
- `ReceiveRequestGateTest`: 4 tests (Set Amount for a Zcash viewing key, for wallets with keys, and not for other watch accounts)
- `Aq1DonationMemoTest`: 15 tests (donor codes in the Crockford alphabet with the reference check symbol, campaign slugs, building and parsing the request memo)

The emulator run also found and fixed two real defects in this branch: the tenge rate was fetched only on a manual refresh (all prices read "n/a"), and the memo and label fields lost keyboard focus after each key.

## Design notes

- Tenge prices use the National Bank of Kazakhstan USD rate as a display fallback; sending and swapping never depend on it.
- Historical fiat values in tenge convert prices from the last 24 hours only, so an old transaction never shows a tenge value computed at today's rate.
- The tenge rate loader retries after 5 s, 30 s and 2 min and keeps the last good rate for 12 hours.
- Receive addresses of Zcash wallets are unified addresses with the Orchard receiver: from NU8, ZIP 219 closes Sapling deposits, and a transparent receiver would leak the payment. The separate transparent address stays available in the Receive address-type switch.
- The memo journal shows the newest 1000 incoming transactions.
- The `ZCASH_TESTNET` build field exists in debug builds only; `./gradlew :app:checkReleaseHasNoTestnetSwitch` guards release builds.
- Kazakh covers 578 strings of the core wallet screens; `values-kk` uses the single plural form the language needs.

## Memo journal (watch-only Zcash)

A wallet created from a Unified Full Viewing Key shows a **Memo journal** row on the ZEC balance page. The screen lists the wallet's shielded transactions, incoming and outgoing, with amount, date, confirmations and **all** memos (upstream kept only the first memo of a transaction). A search field filters by memo text, donor code or txid, and a switch keeps all rows, donations, votes or spends; the header shows the count and the sum of the rows currently visible, received and sent apart.

**By campaign** lists each AQ1 campaign among the visible rows: how many of them it has, what it received and what it spent, each amount shown only when it is not zero. A tap on a campaign narrows the journal to it (rows of both directions, together with the switch and the search); a chip above the list names the campaign and clears it.

**Export CSV** writes the visible rows (RFC 4180, UTF-8 with BOM, formula-like memos neutralized) and computes SHA-256 of the exact bytes written. The share sheet text is the `sha256sum` line of the file, and the journal header shows the hash of the last export (tap copies it), so two exports of the same rows can be compared by hash.

The wallet that watches the journal also issues the requests: Receive of a watch-only Zcash wallet has Set Amount with the Fund campaign field, since a ZIP-321 request is built from a receive address and needs no spending key.

Memos in the Ashyq Qor format (`AQ1|slug|CODE|note`, and the vote, anchor and spend variants of `docs/ZIP_DRAFT_PUBLIC_FUND_MEMOS.md`) get a badge (Donation, Vote, Anchor, Spend) with the parsed fields; any other memo is shown as plain text. The parser follows the reading rules of the draft: tolerant to case, spaces and `I/L/O` in donor codes, optional check symbol, 512-byte limit, invisible and control characters removed for display. Empty, broken or oversize memos never crash it.

Code: `walletkit-chain-zcash/.../modules/zcashmemojournal/` (`FundMemo` parser, `MemoDirection` rule, `MemoJournal` filter and totals, `MemoJournalCsv`, `MemoJournalExport` hash, view model, screen). Tests (`:walletkit-chain-zcash:testDebugUnitTest`): `FundMemoTest` (17), `MemoJournalTest` (30), `MemoDirectionTest` (10), `MemoJournalCsvTest` (10), `MemoJournalExportTest` (7, SHA-256 vectors checked against Python's `hashlib`), `Aq1VectorsTest` (3), `Aq1DonationMemoRoundTripTest` (3).

Checked on the Android emulator with a debug testnet build and the public Ashyq Qor fund key (screenshots 11–14): the four incoming payments of the fund's 17 Dec test run appear with their memos and badges.

## Build

```
./gradlew :app:assembleBaseDebug          # debug APK; run from a path without non-ASCII characters
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
./gradlew detekt :architecture-tests:test # the static checks AGENTS.md requires before a pull request
```

JDK 17 or newer and the Android SDK are needed (the unit and architecture tests were run with JDK 21 on 18 Dec 2026: 1004 tests, all passing: 755 in `walletkit`, 224 in `walletkit-chain-zcash`, 25 in `architecture-tests`). Debug builds can watch a testnet viewing key with `-PzcashTestnet=true` (a TESTNET badge marks it).

## Use of AI

The code, tests and documentation of this fork were written with Claude Code (Anthropic) under the direction of the project's single author. Commits made from the second computer are signed "Wayne (laptop)".

---

<sub><i>«Адамшылықтың алды — махаббат, ғадаләт, сезім.»<br>The foremost of humanity is love, justice, feeling. (Abai, Qara sözder, Word 45; translation ours)</i></sub>

## Try it

Debug builds (private release): https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc1

- `unstoppable-kazakhstan-debug.apk`: the normal wallet. SHA-256 `a8c3ec8f8af6ae711f3113481ff7bc0cf7eccfb5aa30da85b21e5319e86e0fd6`
- `unstoppable-kazakhstan-debug-testnet.apk`: Zcash on testnet with a ZCASH TESTNET label, for demoing the memo journal; no real funds. SHA-256 `9d28738e117ced3fb3f9369be4155fbb771d33c6f18286972afcb78ffdb0d15c`

Install: `adb install -r <file>.apk`, or copy it to the phone and open it (allow installs from this source). Android 9+ (minSdk 28). Both are signed with the debug key.
