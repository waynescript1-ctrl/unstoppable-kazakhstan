# Unstoppable Wallet: Kazakhstan edition (Android fork)

Fork of Unstoppable Wallet for the Unstoppable Open-Source Challenge, category I Payments, on the question "What would you add to a Zcash wallet built for Kazakhstan?". Branch: `kazakhstan-edition`.

![One memo format, one name client, three wallets: the donor pays from this fork with an AQ1 memo, a payer in Zingo pays a ZNS name after a Zcash.me profile check, the Ashyq Qor fund counts the gift by its public viewing key, and anyone audits with a watch-only wallet](docs/kazakhstan-edition/pipeline.png)

This fork is one of three parts that share one memo format (`AQ1`) and one ZNS client: the [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor) fund, this wallet, and a Zingo branch that checks a Zcash.me profile before a payment to a name. These three, with zip321-kit and Mor, are five separate projects by the same author, each submitted on its own (README, *Part of a pipeline*).

## What was added and why

| Feature | Why for Kazakhstan |
|---|---|
| Kazakh interface for the whole app: all 1939 strings in `values-kk`, language list entry "Қазақша" with flag | Users read prices, fees, swaps, dApp requests and security warnings in their own language, on every screen. |
| Tenge (KZT, ₸) as base currency, written after the number (`12 461 ₸`), with the National Bank of Kazakhstan rate as a fallback | A shop or a donor thinks in tenge, not dollars. |
| Zcash payment request on Receive: amount (up to the 21 000 000 ZEC supply), memo (up to 512 bytes, live byte counter) and label, encoded as a ZIP-321 link and QR; Confirm stays grey for a request that cannot be built | A shop or a fund can issue "pay 0.05 ZEC, memo = order number" and match the shielded payment by memo. |
| Fund campaign field in the payment request: builds an AQ1 donation memo with a fresh donor code | A donor gives to a named campaign and later finds the gift in the fund's public journal by a code that says nothing about them. |
| Memo journal for watch-only Zcash wallets: all memos, search by memo text, txid or the donor code as the receipt writes it, filter by kind, totals per campaign, CSV export, tap to copy | Anyone with the fund's public viewing key checks what came in and what went out, without trusting the fund's own report. |
| Donation requests from a watch-only Zcash wallet: Set Amount, memo, Fund campaign and label on Receive of a wallet that holds only the Unified Full Viewing Key | A fund keeps its spending key offline and still issues campaign requests from the phone that watches the donations arrive. |
| Memo journal campaign rows: count, received and spent of each campaign; a tap narrows the journal to that campaign, a chip clears it | A donor, a volunteer or an auditor sees one campaign's money in and out on one screen. |
| SHA-256 of every journal CSV export, in the journal header and as the share text (`sha256sum` line) | Two auditors who export the same rows compare one hash instead of two spreadsheets. |
| AQ1 parser checked against the 72 shared vectors of the fund's reference parser and the 46 shared donor-search vectors, also checked by the Zingo fork | The fund, this wallet and the Zingo fork read every memo and every donor code the same way. |
| TalkBack support in the memo journal and Set Amount: each row read as one sentence (`JournalA11yTest`), errors announced; touch targets of 48 dp come from Compose's minimum, not from a test | Donors and auditors who use a screen reader check the same journal. |
| Cashier with a viewing key ([docs/CASHIER.md](docs/CASHIER.md)): on a wallet watched from a UFVK, tenge invoices as ZIP-321 QR with the memo `AQ1\|<shop>\|<invoice code>\|#<order> <amount> KZT`, auto-numbered orders, today's orders as Waiting / Paid ✓ / Underpaid / Overpaid / Expired, payments without an order, and an end-of-day Z-report CSV with SHA-256 | A shop takes Zcash at the till in tenge, and the cashier's phone can never spend the takings. |

The memo is the point for the Ashyq Qor fund: donations carry `AQ1|<campaign>|<donor_code>` (format in the Ashyq Qor `CONTRACT.md`), and the fund's page produces the same ZIP-321 link. A donor can scan it with this wallet or paste the link, and the memo reaches the fund unchanged. Any shop can use the same flow with its own order number.

## How to try each feature

Build: `./gradlew :app:assembleBaseDebug` (see [Build](#build)).

1. **Kazakh:** Settings > Appearance > Language > Қазақша. Every screen switches to Kazakh: balance, send, receive, swap, market, WalletConnect, settings, security and backup.
2. **Tenge:** Settings > Appearance > Base Currency > KZT. Prices appear in ₸ after the first rate download (needs internet).
3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount. Enter amount, memo, optional label > Confirm. The QR and the Copy/Share link become `zcash:<address>?amount=...&memo=...&label=...` (memo base64url as ZIP-321 requires). A transparent address asks for the label only (no memos there). Above 21 000 000 ZEC the Confirm button stays grey.
4. **Donation request:** in the same dialog type a campaign, for example `baspana-almaty`. The dialog shows the new donor code (`E90Q-WA2D-Q` style) and the memo becomes `AQ1|baspana-almaty|E90QWA2D|<note>`; the byte counter counts the whole memo.
5. **Memo journal:** build with `-PzcashTestnet=true`, add a watch-only Zcash wallet from the public fund viewing key (`infra/fund.ufvk.txt` in the Ashyq Qor repository, birthday 4752783), then Balance > ZEC > Memo journal. Type a donor code in the search field (`E90Q-WA2D-Q`, or one group of four); tap the kind button to cycle All, Donations, Votes and Spends; the share button exports CSV; a tap on a row copies its donor code, or the txid when it has none.
6. **Donation request from a watch-only wallet:** add a Watch Wallet from a Unified Full Viewing Key (Manage Wallets, then Watch Wallet), open ZEC > Receive Address > Set Amount. Enter a Fund campaign (for example `baspana-almaty`): the memo becomes `AQ1|baspana-almaty|<donor code>|<note>` and the donor code is shown under the field. Other watch wallets show the plain address as before.
7. **Campaign filter:** in the Memo journal, tap a row under "By campaign". The list, the totals and the CSV export keep only that campaign, incoming and outgoing; tap the row again or the chip above the list to clear it. With the Spends filter a campaign row counts the spends shown and reads only "Spent …", with no "0 ZEC" received beside it.
8. **Export hash:** in the Memo journal, tap the share icon. The share text is `<sha256>  memo-journal-<date>.csv`, and the journal header shows "SHA-256 of the last export" with the first and last 8 digits; tap it to copy all 64. `sha256sum -c` on a computer checks the received file against that line.
9. **Cashier:** in a wallet watched from a viewing key, Balance > ZEC > Cashier. Type the shop name once and an amount in tenge, then Issue order #N: the QR, Copy/Share and the invoice code appear, and the order is listed as Waiting. Its payment shows Waiting for confirmation until mined, then Paid ✓; the share icon of the day's line exports the Z-report and shows its SHA-256. Rules and the security statement: [docs/CASHIER.md](docs/CASHIER.md). Run on the emulator with the testnet build and the fund's viewing key (sync, rate, an order with its QR, payments without an order); later, with the build on the emulator, six invoices were paid on testnet and turned *Paid ✓* (orders #7 to #12, the last four with the rc4 APK by pasting the link (#11 and #12 with the app in Kazakh; #12 underpaid first, then paid through its remainder QR); #10 is also a [30 s recording](docs/video/cashier-e2e.mp4); txids in [docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).

## Screenshots (Android emulator, debug build, empty wallet)

| Screen | File |
|---|---|
| Base currency list with KZT and the flag | [01](docs/kazakhstan-edition/01_currency_list_kzt.png) |
| Balance in tenge, sign after the number: BTC at `21,140,567 ₸` | [02](docs/kazakhstan-edition/02_main_screen_tenge.png) |
| Receive ZEC, plain address | [03](docs/kazakhstan-edition/03_receive_zec_before.png) |
| Set Amount with Memo and Label | [04](docs/kazakhstan-edition/04_receive_memo_label_dialog.png) |
| Resulting request and QR | [05](docs/kazakhstan-edition/05_receive_payment_request_qr.png) |
| Language list with Қазақша | [06](docs/kazakhstan-edition/06_language_list_kazakh.png) |
| Settings in Kazakh | [07](docs/kazakhstan-edition/07_settings_kazakh.png) |
| Balance in Kazakh and tenge: `21 148 574 ₸`, decimal comma and no-break-space groups | [08](docs/kazakhstan-edition/08_main_screen_kazakh_tenge.png) |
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

Journal tools and the donation request, same debug testnet build on the Android emulator, filmed on 18 Dec 2026; the journal lists the fund's outgoing transactions as well:

| Screen | File |
|---|---|
| Journal: 4 incoming (0.0902 ZEC received), 2 outgoing (0.0502 ZEC sent), campaign `baspana-almaty` with its sum and spending, Spend and Anchor rows | [15](docs/kazakhstan-edition/15_memo_journal_campaign_totals.png) |
| Filter Votes: two votes (yes, no), totals and campaign row follow the filter | [16](docs/kazakhstan-edition/16_memo_journal_votes.png) |
| Votes plus search `13h42` in lower case: the vote of donor `13H42PX3` | [17](docs/kazakhstan-edition/17_memo_journal_votes_search.png) |
| Export: Android share sheet with `memo-journal-2026-12-18.csv` | [18](docs/kazakhstan-edition/18_memo_journal_csv_share_sheet.png) |
| Tap on a vote row: the green Copied note and the Android clipboard preview with donor code `QMG4K8YH` | [19](docs/kazakhstan-edition/19_memo_journal_tap_copies_donor_code.png) |
| Set Amount with campaign `baspana-almaty`, donor code `E90Q-WA2D-Q`, note, 43 / 512 bytes | [20](docs/kazakhstan-edition/20_receive_fund_campaign_donor_code.png) |
| Resulting request: QR, 0.05 ZEC, memo `AQ1\|baspana-almaty\|E90QWA2D\|for the shelter` | [21](docs/kazakhstan-edition/21_receive_donation_request_qr.png) |
| Amount field after typing `0.123456789x9`: it keeps `0.12345678` | [22](docs/kazakhstan-edition/22_receive_amount_input_rules.png) |
| Watch wallet "Ashyq Qor fund" (viewing key only): request for 0.05 ZEC, memo `AQ1\|baspana-almaty\|XV3FY3YQ\|for the shelter`, label `Ashyq Qor` | [23](docs/kazakhstan-edition/23_watch_wallet_donation_request.png) |
| Journal narrowed to `baspana-almaty`: the campaign chip above the list and the highlighted campaign row | [24](docs/kazakhstan-edition/24_memo_journal_campaign_chip.png) |
| After an export: the header shows "SHA-256 of the last export" `f1a8281b…f7281293`, equal to `shasum -a 256` of the CSV pulled from the emulator | [25](docs/kazakhstan-edition/25_memo_journal_export_hash.png) |
| 19 Dec: Set Amount with 21 000 001 ZEC, above the 21 000 000 ZEC supply cap: Confirm is grey and does nothing; at 21 000 000 it is orange again | [37](docs/kazakhstan-edition/37_receive_amount_above_cap.png) |
| 19 Dec: export share sheet with `memo-journal-2026-12-18.csv`; behind it the header with "SHA-256 of the last export" `f1a8281b…f7281293`, the same hash as screen 25 for the same rows | [38](docs/kazakhstan-edition/38_memo_journal_export_sheet_hash.png) |
| Screen recording, 28 s: All, Donations, Votes, Spends, All | [journal-tools-emulator.mp4](docs/kazakhstan-edition/video/journal-tools-emulator.mp4) |

Kazakh interface, same debug testnet build on the Android emulator, filmed on 19 Dec 2026 with the full translation:

| Screen | File |
|---|---|
| Language list in Kazakh, Қазақ тілі checked | [26](docs/kazakhstan-edition/26_kk_language_list.png) |
| Markets: gainers, Top 100, market cap as `$1,43 млрд` | [27](docs/kazakhstan-edition/27_kk_markets.png) |
| Coin page (UNI): chart, indicators, market cap, supply, Buy and Sell | [28](docs/kazakhstan-edition/28_kk_coin_page.png) |
| Swap BTC → XMR: route score, rate, "Баланс жеткіліксіз" | [29](docs/kazakhstan-edition/29_kk_swap.png) |
| Send ETH: amount, recipient, Standard and Private tabs | [30](docs/kazakhstan-edition/30_kk_send.png) |
| Security: passcode, balance auto-hide, phishing check, scam and swap protection, robbery protection | [31](docs/kazakhstan-edition/31_kk_security.png) |
| Manage wallets: Wallet 1 with "Сақтық көшірме қажет", the watch wallet Ashyq Qor fund | [32](docs/kazakhstan-edition/32_kk_manage_wallets.png) |
| Wallet 1: manual and local backup, unlink wallet (the recovery phrase screen blocks screenshots by design) | [33](docs/kazakhstan-edition/33_kk_wallet_backup.png) |
| Memo journal: totals, campaign `baspana-almaty`, Spend, Vote and Anchor rows | [34](docs/kazakhstan-edition/34_kk_memo_journal.png) |
| Set Amount of the watch wallet: Fund campaign, donor code, note hint, label | [35](docs/kazakhstan-edition/35_kk_donation_dialog.png) |
| Resulting donation request: 0,05 ZEC, AQ1 memo, label | [36](docs/kazakhstan-edition/36_kk_donation_request.png) |
| Memo journal with the Donations filter (Қайырымдылықтар): 2 donations, 0,09 ZEC, campaign row and totals follow the filter | [39](docs/kazakhstan-edition/39_kk_memo_journal_donations.png) |
| Balance in Kazakh with tenge after the amount: 12 461 ₸, ZEC price 311 533 ₸ | [40](docs/kazakhstan-edition/40_kk_balance_tenge_after_amount.png) |
| Send ZEC in Kazakh, fiat amount typed in tenge: 5000 ₸, converted to ZEC | [41](docs/kazakhstan-edition/41_kk_send_fiat_input_tenge.png) |

## Video

**The cashier, 19 Dec 2026 (30 s, no sound):** [docs/video/cashier-e2e.mp4](docs/video/cashier-e2e.mp4): with the rc4 APK on the emulator the cashier issues order #10 (150 ₸), Wallet 1 pastes its link into Send, and the order turns *Paid ✓* with the receipt (txid `370056eb…`). In Kazakh, order #11: [docs/video/cashier-e2e-kk.mp4](docs/video/cashier-e2e-kk.mp4). The GIF at the top of the README, [docs/video/cashier-issue-to-paid.gif](docs/video/cashier-issue-to-paid.gif) (16 s, 360 px, 10 fps), is cut from cashier-e2e.mp4 at 2–9 s (the amount, *Issue order #10*, the QR), 19–23 s (Wallet 1's *Send ZEC* and *Confirm Send*) and 25–30 s (*Paid ✓* and the receipt), with `ffmpeg` (trim, concat, `fps=10`, `scale=360:-1`, a 128-colour palette); nothing else is changed, and the minutes between *Send* and the mined block are not in it.

**The older overview video, recorded 18 Dec 2026, before the cashier existed (93 s):** it shows the Kazakh interface, tenge, payment and donation requests and the memo journal; it has no cashier in it.

[![Unstoppable Wallet · Kazakhstan edition](docs/kazakhstan-edition/video/poster.jpg)](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.mp4)

[Watch the 93-second video](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.mp4), with subtitles in [English](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.en.srt), [Kazakh](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.kk.srt) and [Russian](docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.ru.srt). Phone screens in it are recordings of the debug build on the Android emulator.

## Tests

Last run on 20 Dec 2026 with JDK 21: `:walletkit:testDebugUnitTest` 843 tests, `:walletkit-chain-zcash:testDebugUnitTest` 794 tests, `:architecture-tests:test` 34 tests; all 1671 pass, in one full run at `168052e29`. The per-class counts below are the `@Test` methods in each file; the module totals counted the same way are 843, 794 and 34. The fork's own test classes:

`walletkit`:

- `ZcashRequestUriTest`: 10 tests (ZIP-321 request building, memo encoding, byte limit, unreserved label characters)
- `ZcashPaymentUriTest`: 20 tests
- `ZcashUriDuplicateParamsTest` (5), `ZcashUriAmountTest` (10), `ZcashUriRulesTest` (10): `zcash:` link rules of ZIP 321 (duplicate parameters, amount grammar and 21 000 000 ZEC cap, `req-`, unpadded base64url memo)
- `Zip321ConformanceTest` (7): the 147 zip321-kit vectors, each outcome pinned; `Zip321StrictTest` (11): rules of `Zip321Parser` the vectors do not reach (every kind of Zcash address, Sprout refused), and Unstoppable's own amount links; `Zip321EdgeTest` (7): more such rules (a memo to a TEX address in capitals is refused as in lower case; a second question mark is refused; a parameter without a name is refused; a req- name in capitals is refused as in lower case; the scheme is read in any case; a memo of zero bytes only is an empty memo; the legacy names alone set no amount)
- `UriEncodedSeparatorTest`: 2 tests (a percent-encoded `&`/`=` inside a value does not replace the amount, `zcash:` and `bitcoin:`); `AddressUriParserAmountTest` (9) is upstream's
- `FallbackFiatRatesTest`: 21 tests (National Bank RSS parsing, a zero quant refused, 12-hour cache, the 24-hour history boundary, a stored rate that is not positive, keeping the last good rate on failure, a saved time ahead of the clock, a rate older than 3 days or saved ahead of the clock is no rate)
- `FallbackRateAbsurdTest`: 6 tests (a National Bank answer of NaN, infinity, zero or below, a thousand times off, or more than twice or less than half the rate in use is refused and the old rate kept; an ordinary move, and a jump from a rate older than 3 days, are taken)
- `FallbackRateStatusTest`: 5 tests (the "rate unavailable" note belongs to the currency in use)
- `FiatRateNoteTest`: 4 tests (the note under the balance total shows while the rate is missing and the balance is not hidden)
- `ReceiveRequestGateTest`: 4 tests (Set Amount for a Zcash viewing key, for wallets with keys, and not for other watch accounts)
- `Aq1DonationMemoTest`: 15 tests (donor code alphabet and length, check symbol, campaign slug rules, memo building and parsing)
- `RequestAmountInputTest`: 11 tests (digits, one separator, comma as dot, 8 decimals, leading zeros)
- `ZcashRequestAmountTest`: 5 tests (a request amount above 21 000 000 ZEC cannot be confirmed)
- `RequestConfirmTest`: 4 tests (the Set Amount Confirm button: enabled or grey for the cap, the memo limit and other coins)
- `CurrencySymbolPlacementTest`: 6 tests (the tenge after the amount with a no-break space, `5 000 ₸`, other symbols in front, "< " and large-number words, the Kazakh large-number format)
- `FiatAmountSymbolTest`: 8 tests (the fiat amount typed in Send: the `0 ₸` hint, the tenge after the digits, other symbols in front, and cursor offsets that stay inside the typed digits)
- `ZcashMemoBytesTest`: 8 tests (512-byte limit with Kazakh letters and emoji)
- `DebugZcashTestnetBadgeTest`: 2 tests (the TESTNET label appears for Zcash only, and only with the testnet switch on)
- `DonorCodeSourceTest`: 2 tests (a donor code is 8 draws of 5 bits from the `SecureRandom` given, and nothing else)
- `NationalBankRequestTest`: 4 tests (the rate request: the date in Almaty as the only parameter, a fixed User-Agent, no redirect or cache, no request for another currency)
- `RefusedPaymentLinkTest`: 3 tests (a refused `zcash:` link prefills nothing: scanner and payment links, the send amount, the address field)
- `Zip321SendSideTest`: 3 tests (`address=` in the query fills the recipient and amount as the path does, from a deep link, the scanner and the Send field; a request of several payments is refused whole on all three; an empty recipient is refused)
- `PastedPaymentLinkTest`: 3 tests (a `zcash:` link pasted into the recipient field fills the same address, amount and memo as a scanned one; a refused link, a plain address or another chain's link fills nothing)

`walletkit-chain-zcash`:

- `FundMemoTest`: 18 tests (AQ1 parser, reading rules, 512 UTF-8 bytes, NUL padding of the memo field)
- `FundMemoParityTest`: 6 tests (edge cases read as the fund's reference Python parser reads them)
- `MemoJournalTest`: 35 tests (search, expired transactions left out, donor code as the receipt writes it, kind filter, totals, campaign totals and campaign filter, copy value)
- `JournalQueryTest`: 3 tests (the search field and a remade journal ViewModel agree on the search)
- `DonorCodeQueryTest`: 8 tests (a search read as a donor code: case, spaces, dashes, `I/L/O`, the check symbol, words that only look like codes)
- `MemoJournalOutputValuesTest`: 11 tests (how a row's amount falls to the campaigns its memos name)
- `JournalSourceTest`: 5 tests (the journal waits for the Zcash wallet to start)
- `JournalA11yTest`: 9 tests (what TalkBack reads: a journal row as one sentence, a milestone spend, the copy and campaign actions)
- `JournalLayoutTest`: 9 tests (what the journal screen shows: campaign chip, empty wallet versus no match, sent totals, export hash, check symbol hint, row and memo lines)
- `MemoDirectionTest`: 10 tests (direction rule, outgoing and to-self amounts)
- `MemoJournalCsvTest`: 11 tests (columns, RFC 4180 quoting, formula guard)
- `MemoJournalCsvInjectionTest`: 4 tests (a tab or carriage return in front neutralized too; the `'` kept inside a quoted cell; only the cell's first character decides; the wallet's own columns never start a formula)
- `MemoJournalExportTest`: 8 tests (exported bytes and SHA-256, vectors checked against Python's `hashlib`)
- `MemoJournalMonthKztTest`: 5 tests (a shop wallet's monthly report: a payment of an invoice worth its ZEC at the invoice's rate; an unknown code, no memo or an outgoing transaction has no rate and stays out of the tenge total; two invoices of one day each with its own rate, one transaction naming both with none; the same code under another shop has none; without a book the file is as before)
- `MemoJournalMonthFuzzTest`: 5 tests (an empty month is its header and three zero totals; 31 days of 40 random rows give each mined row of the month once, on its first and last second but not one second outside, with its totals and dates in order; the same file for 20 shuffles of a listing with copies in different blocks; the leap day of February 2028; a month with a clock change in Europe/Berlin)
- `MemoJournalMonthTest`: 11 tests (the monthly report: an empty month, incoming only, incoming and outgoing with a negative change, the month from local midnight to local midnight, a transaction listed twice counted once, an unmined one left out, rows oldest first with no memo in the file, the file name, no month after the current one, every date with its seconds, the month shown by its name in the app language)
- `MonthExportHashTest`: 2 tests (the hash shown under the report line is the SHA-256 of the exact bytes written, computed in the test with `MessageDigest`; another month's hash is not shown under this one)
- `Aq1VectorsTest`: 3 tests (every test vector of `docs/AQ1.md`)
- `Aq1ReferenceVectorsTest`: 4 tests (the 72 shared vectors of the fund's reference parser, also checked by the Zingo fork)
- `Aq1MilestoneVectorsTest`: 3 tests (14 milestone spends of `aq1MilestoneVectors.json`, results from the fund's `core/memo.py` and `core/governance.py`; labels that are no milestone; the journal line)
- `DonorCodeQueryVectorsTest`: 2 tests (the 46 shared donor-search vectors, also checked by the Zingo fork)
- `SharedVectorFilesPinTest`: 2 tests (count and SHA-256 of both shared vector files, pinned to the same values as in the Zingo fork)
- `Aq1DonationMemoRoundTripTest`: 3 tests (memos built on Receive read back by the journal parser)
- `ZcashTransactionMemosTest`: 5 tests (transaction details show every memo, also when an empty one comes first; all memos kept for the journal)
- `ZcashMemoJournalMonthEntriesTest`: 2 tests (what the monthly report reads from the wallet: mined transactions from local midnight to local midnight, an unmined one left out; a month of 1001 transactions read whole while the journal's list stops at 1000)
- `ZcashBlockDateTest`: 5 tests (Block Date of a birthday height past the newest SDK checkpoint, and a height beyond the tip dated in the future)
- `ZcashNetworkSelectorTest`: 3 tests (testnet only in a debug build with the switch on; mainnet otherwise, and release builds ignore the switch)
- `CashierVectorsTest`: 7 tests (every case of `cashierVectors.json`: invoice memos built and parsed, read by the memo journal as a donation of the shop, tenge to ZEC and the tolerance, 12 matching scenarios)
- `CashierMatchTest`: 17 tests (expiry, late and unconfirmed payments, paid twice, a duplicate listing, underpaid, the rate of issue, code normalization, a renamed shop, wrong shop, unmatched payments of the day, several orders in one transaction with known and unknown output values, order; a payment for two orders with one output value unknown is not split and is flagged)
- `CashierMatchPropertyTest`: 5 tests over the same 4000 seeded random payment sets (a mined payment added never turns Paid into Underpaid; settled means covered by mined payments, and an unmined note on top keeps it settled; once covered, late exactly when the completing payment came after expiry; the amount to give back positive and only when settled with every payment mined; remainder plus received is the invoice)
- `CashierLedgerTest`: 14 tests (the shop name kept as the memo needs it, order numbers, the block height of issue and expiry 12 blocks later, no order without a height, a clock that jumped ahead, a ledger saved before heights were kept, no order without shop, rate or amount, unique codes, pruning, JSON round trip, a damaged file; renaming the shop keeps an order issued before it payable under its own name)
- `CashierAmountBoundaryTest`: 7 tests (0.01 and 100 000 000 taken, one step past each refused; no sign or zero in any spelling; comma and point the same separator; only ASCII digits and the spaces that group thousands; a product takes the same prices; one worth less than a zatoshi at the rate cannot be tapped; the largest price cannot take a tip)
- `CashierAmountTest`: 9 tests (tenge as typed: spaces, comma, two decimals, the limit; ZEC rounded up to the zatoshi, an amount below one zatoshi refused, zero or unreadable amounts, the preview with a tip; the tolerance is half a tenge rounded up to the zatoshi, one zatoshi without a usable rate)
- `CashierTipTest`: 9 tests (5 and 10 % to the tiyn, every tip offered fits its own total even rounded up, no other percent, the total within the largest invoice, the memo and amount carry the total, a tip above a tenth refused or dropped from the file, the `tip_kzt` column, the voice says the total and the receipt the tip)
- `CashierAlertsTest`: 4 tests (the quiet signal with or without the voice, each with its own queue, no replay when turned on, off by default)
- `CashierShareTest`: 7 tests (no invoice or product below the shop's minimum, the tip counted; the minimum off by default, kept in the ledger file and dropped if damaged; the shop link with the address and name only; a shop link pasted with spaces or a newline still reads back; a shop link with another address, an amount, a memo or a message, or without the shop's name, refused; the shift QR with the day's figures and the Z-report's hash and no address, memo, code or txid)
- `CashierPaidOnlyByNotesTest`: 3 tests (paid by a received note with the order's memo; never paid with nothing received, a sent transaction, no memo, another code or another shop; a note for less is underpaid and an unmined one not settled)
- `CashierZeroValueNoteTest`: 3 tests (a 0 ZEC note with an order's memo pays nothing: the order stays Waiting and expires, a real payment is not held back or called paid in parts, and the note does not make it late; bug found and fixed)
- `CashierDustNoteTest`: 7 tests (an order is paid once its mined payments reach the invoice: an unmined dust note does not hold it back, a dust note mined after expiry does not make it late, an unmined second payment is extra and refunded only once mined, the shift reconciliation counts the order; a dust note alone is Underpaid, the completing payment decides lateness, an unmined full payment still waits)
- `CashierSettlementEdgeTest`: 3 tests (a paid order whose payment a reorg undoes while a second payment makes it Overpaid is said again once mined; the reconciliation counts only the paid order's share of a transaction paying two orders; overpaid by the tolerance is Paid, one zatoshi more Overpaid with that extra to give back; 2 bugs found and fixed)
- `CashierRemainderTest`: 6 tests (two partial payments add up to Paid, marked paid in parts; a partial payment stays Underpaid after expiry and a late remainder still adds up; the remainder link with exactly the missing ZEC and the order's memo; another amount, memo or address refused; a remainder only for an Underpaid order paid by its own payments; the customer display in Kazakh then Russian)
- `CashierRemainderEdgeTest`: 5 tests (every amount received from one zatoshi to one and a half invoices, at two rates, leaves exactly the order's own shortfall and a link that pays it up; one zatoshi either side of the tolerance; a short payment mined after expiry asks only the rest at the rate of issue; a transaction paying two orders leaves each only its own remainder; no remainder link when the split is not known)
- `CashierThousandOrdersTest`: 1 test (1000 paid orders, some in parts, overpaid, late or two by one split transaction, and payments without an order: summary, Z-report columns, shift QR and reconciliation agree to the zatoshi)
- `CashierTotalsTest`: 4 tests (totals shown until hidden, the choice kept per shop; forgotten with the shop's other switches; the mask hides every figure; the voice on and the quiet signal off by default, each its own switch, per shop and kept)
- `CashierDetectionAdversarialTest`: 9 tests (the order of the listing never changes the book; a transaction listed twice counts once and an unmined copy is never called mined; a reorg that removes the note takes the order back from paid; a memo in another case, with spaces or look-alike letters pays the same order only; codes one character apart never confused; a note mined at the expiry height is on time and one block later late; a rate that moved after issue changes nothing; another wallet never sees this wallet's orders; a cashier left open on a deleted wallet never writes its orders back)
- `CashierFundLinkTest`: 3 tests (the fund's link read with its address, amount and memo; the cashier sees it as no order of its own; a changed copy of it refused)
- `CashierAdversarialTest`: 12 tests (5 bugs found and fixed: an edited ZEC amount settled by dust, an order that cannot build its memo, a counter edited below the orders, the counter past nine digits, an order dated ahead of a corrected clock; 7 attempts already safe: odd typed amounts, less than the invoice, another shop's or order's memo, emoji, right-to-left text and hidden controls, 10 000 orders, an edited or foreign link, a damaged file)
- `CashierZReportEmptyDayTest`: 2 tests (a day without orders: header alone, records: 0, zero totals, a QR without order times; a day of expired orders: one `expired` row each with nothing paid, totals zero)
- `CashierZReportTest`: 10 tests (an overpaid order with mined payments counted as paid, the Z-report CSV row by row, no payer text in it, no cell that starts a formula, same bytes and hash, the day's summary, an unmined payment not counted as paid, local midnight)
- `CashierShiftTotalsTest`: 3 tests (an unmined payment is not in the day's tenge and ZEC totals; the mined part of an underpaid order is and an unmined extra is not; the shift QR carries the mined totals; 1 bug found and fixed)
- `CashierZReportMinedTest`: 2 tests (the Z-report's paid_zec holds every payment, mined or not; mined_zec only the mined ones and adds up to the day's total)
- `CashierShopWeekTest`: 2 tests (one week of a shop, 7 days of 50 orders paid exactly, short, not at all, in two parts or too much, with notes and a payment for an unknown code, all mined: each day's Z-report records, summary and reconciliation agree; the month report's total in is the seven days' paid and unmatched ZEC, its rated rows are exactly the order payments, and its tenge total is within a tiyn per two-part order of the days' paid tenge)
- `CashierEdgeCasesTest`: 3 tests (the extra of an order paid in parts waits while a block under either part is undone and comes back once mined again; the receipt's mined time in the shop's zone across the UTC/Almaty date line; an invoice memo in other letter case, with spaces or a dash still pays the order, one letter off pays nothing)
- `CashierRestartMidShiftTest`: 2 tests (the ledger written and read back between orders leaves the orders, their states, the open invoice's link, the day's summary and reconciliation unchanged and the numbering goes on; an order paid while the app was closed is paid after it opens)
- `CashierSyncLagTest`: 4 tests (in step or a few blocks behind may issue; 12 blocks behind, as long as an invoice holds its rate, may not; a wallet past the tip it last heard of is not behind; an unknown height counts as too far behind)
- `CashierReconcileTest`: 10 tests (the shift reconciliation: every payment of the day a paid order, a payment without an order counted apart by its amount, a payment listed twice counted once, an underpaid order paid up by its remainder is one order, another day's or an unmined payment left out, an underpaid order alone is not paid, a paid order whose payment is gone is missing; what the shop sent out that day not counted; a payment listed once mined and once unmined not counted yet; a payment mined at local midnight is the new day's, a second before or at the next midnight is not)
- `CashierShiftHoursTest`: 5 tests (the local times of the day's first and last orders: none on a day without orders, one order both first and last, orders around local midnight in UTC+5 on their own day, by issue time not order number, in the shift QR only when there are orders)
- `CashierZReportShareTextTest`: 3 tests (the Z-report's share text: the checksum line, then its record count; records counted as the file holds them, a product name with a line break being one; without a count line the memo journal's exports keep the checksum line alone)
- `CashierZReportFuzzTest`: 2 tests (3000 seeded random product names with quotes, commas, line breaks and a leading `=`, `+`, `-`, `@`, tab or `'` parse back from the Z-report as RFC 4180, one record per order, no product cell starting a formula, each name given back by removing one leading `'`; a name starting with `'` never shares a cell with a formula-shaped one)
- `CashierDayTest`: 10 tests (an order issued before midnight and paid after it, an invoice open at midnight, a late payment for yesterday's order, an unmined payment for an older order, yesterday's settled orders, an unknown code, no shop name set, another shop; an unpaid invoice that ran out exactly at midnight stays on the old day, one a second later is on the new; on a daylight-saving day the book spans 23 or 25 hours)
- `CashierRateRefusedTest`: 2 tests (a ZEC price of zero or below is no rate; no invoice is issued, typed or tapped at it)
- `CashierIssuedRateKeptTest`: 2 tests (a refused thousandfold jump after issue leaves the invoice payable at its own rate, in the Z-report and the day's total too; a new rate used later changes no earlier order, its remainder included)
- `CashierRateJumpCallersTest`: 3 tests (the hour of the price-jump rule ends at the same second for the amount line, the product buttons and the issue; the invoice is for the ZEC amount the line showed; the new order is the next hour's reference)
- `CashierRateJumpTest`: 6 tests (a new ZEC price more than twice or less than half the rate of the last order of the hour is refused, a thousandfold rise or fall included; up to twofold either way is used; with no order, or one older than an hour, nothing is compared)
- `CashierRateTest`: 5 tests (the price's age checked at use, not at arrival; a price dated ahead of a phone whose clock is behind; no or no positive price; a tenge rate older than 3 days)
- `CashierA11yTest`: 9 tests (what TalkBack reads for an order: the product name, paid in parts, paid together, a short unmined payment; the invoice link with amount, memo and label; no link on a transparent address)
- `CashierCannotSpendTest`: 4 tests (the cashier only on a viewing-key wallet; that account holds the key and its birthday only, is a watch account, and does not print the key)
- `CashierEndToEndHolesTest`: 4 tests (3 holes found and fixed following one sale end to end: what a transaction split by its outputs brings beyond its order memos was in no order and no unmatched row; another shop's share of a transaction paying one of our orders was left out of the reconciliation; the customer screen said Paid for an order paid together with others; already safe: one order taking a whole transaction)
- `CashierAcrossMidnightTotalsTest`: 2 tests (1 hole found and fixed: an order with payments on two days was counted, money and order, on both days' totals; now each day counts the payments mined that day and the order on the day its payments reached the invoice)
- `CashierReportFileNameTest`: 2 tests (the Z-report and month report files are named by the Almaty day and month they cover, at 23:30 and at 00:30 when UTC is still on the day before; the 00:30 order is on the book the name says)
- `CashierMemoTextTest`: 4 tests (emoji, Cyrillic and Kazakh words in the note, spaces, tabs, case and hyphens around the code still pay the order; Cyrillic or full-width look-alikes, a letter outside the alphabet, a no-break space or a code one symbol off pay nothing and are listed; Latin O, I, L read as 0, 1, 1)
- `CashierSameAmountSameMinuteTest`: 3 tests (two orders of the same amount in the same minute each take the payment their memo names, in either order of arrival; a payment of that amount without an order memo goes to neither and is listed)
- `CashierSmallestOrderTest`: 4 tests (0 ₸ is refused as no amount and an amount worth less than one zatoshi as too small, typed or as a product, never issued; exactly one zatoshi is the smallest invoice, issued with its link; the shop's minimum refuses below it)
- `CashierStringSamplesTest`: 1 test (every cashier and journal string with arguments, formatted in all 11 languages with sample values: no placeholder left over, no "null", no empty part between separators or brackets)
- `CashierTwoPhonesTest`: 3 tests (two cashier phones of one shop on one viewing key: both number from 1 with different codes; a payment pays the issuing phone's order and is an unknown order on the other, never its order of the same number; each phone's reconciliation agrees with its own Z-report, and together they count every payment once)
- `CashierZoneChangeTest`: 3 tests (Almaty to UTC and back mid-shift: in each zone every order and tenge is on one day's book; back in Almaty the same book and Z-report bytes; after the change the orders before UTC midnight are on UTC's previous day)
- `CashierShopMonthPruneTest`: 4 tests (36 days of a shop, one order a day, pruned at 35 days: only the oldest order goes and the counter goes on; every kept day's Z-report is unchanged; a late payment for the pruned order is an unknown order; the month reports give its payments no rate; nothing throws)
- `CashierLedgerLoadTest`: 7 tests (3 bugs found and fixed: a number with a fraction or past Int read as another order number, two different orders with one code or number read with one dropped, an issue time no clock can show crashing the Z-report; already safe: a file cut short at every length, a gap in the order numbers, an order issued in the future; a file it cannot read kept aside by the store)
- `CashierLedgerStoreTest`: 14 tests (deleting a wallet removes its ledger, leftovers and voice switch, a voice switch another wallet still uses is kept, the orders are one file in `cashier/`, an account id cannot lead elsewhere, a damaged file is kept aside and reported, never replaces an earlier one, is never saved over; a good file is not damaged; a save that fails is reported until a save works, and one that works is never reported; a ledger left only in its temporary file is read back, a half-written one is not; the monthly report sees the saved book, and reading a missing or damaged one changes no file)
- `CashierNumberWordsTest`: 7 tests (0 to 999 999 999 in Kazakh, Russian and English words: 0, 1, 2, 5, 11, 21, 100, 101, 1000, 1500, 2000, 4200, 21 000, a million, the largest; Russian тысяча/тысячи/тысяч and одна/две; words only, the range; Russian millions masculine in their three forms, 11 to 14 million included)
- `CashierVoiceTest`: 11 tests (an overpaid order said with the invoice amount, the talking cashier's sentences, rounding to the whole tenge, only Paid and mined is spoken, the invoice's amount, never zero tenge, nothing but "payment received" and the amount, the voice's language, offline voices only)
- `CashierVoiceStatesTest`: 5 tests (paid on time, late or overpaid says the invoice in Kazakh, Russian and English; waiting, expired, underpaid or unmined says nothing in any; a remainder paid late says the whole invoice, not the last part; two orders paid in one transaction each say their own invoice; each language its own word for tenge, never ZEC or KZT)
- `CashierSpokenAmountsTest`: 4 tests (the whole Kazakh and Russian sentences for 1, 11, 21, 100, 1 000, 21 500, 1 000 000 and 99 999 999 tenge, with no digit, "null" or empty amount; zero tenge not said; an invoice priced to the zatoshi said by its tenge only, a one-zatoshi invoice not at all)
- `CashierAnnouncerTest`: 14 tests (an order is announced once and only on a change to Paid and mined seen live: not on screen open, not before the journal is read, not while unmined, a payment that drops out, a block undone, a late payment, a top-up, overpaid, two at once, an order that comes back; an order paid together with others is never announced)
- `CashierAnnouncerRestartTest`: 4 tests (after a restart an order said before is not said again, also after a second payment; one still queued when the cashier closed is not said after it opens again; one unmined at the restart is said once when mined; orders that look waiting before the journal is read are not said)
- `CashierCrossDayPaymentTest`: 3 tests (one transaction paying an order of 23:55 and one of 00:00:30: with known shares both are on the new day, counted once in the Z-report and the reconciliation and both announced; with unknown shares the first memo's order takes it all and it still counts once; then neither is said nor signalled; 1 bug found and fixed)
- `CashierAnnounceQueueTest`: 8 tests (an announcement waits until it is said, in order, only while the order stays paid, at most 2 minutes, and is forgotten when the voice is turned off; queuing an order again does not restart its two minutes; a clock set back while queued drops the announcement; an order found paid together with others while queued is not said)
- `CashierProductTest`: 11 tests (a product name trimmed, kept short and plain; a line break or tab inside it made one space; products added only with a valid price and a distinct name; a tapped product issues an order at its price with its name in the label, not the memo; an item that is no valid product name issues no order; products saved with the ledger and removed; a product tampered with in the file is dropped, also at a price of zero or above the limit or with a name the list refuses; a price edited to a third decimal dropped, and such an amount never issued)
- `CashierLinkCheckTest`: 13 tests (the invoice link reads back as its order; a link to another address refused even with the order's amount and memo; the order's memo with another amount, or its code with another note, reported as changed; a link to this cashier naming no order; what is not an accepted `zcash:` link; no link without an address of the cashier's own; a link with the order's memo but no amount is changed; the same amount written with trailing zeros is the same invoice; an address carrying link parameters, a space or another recipient gives no invoice link and says it failed; every shielded address form, Unified and Sapling on main and test net, matches its all-capitals QR form)
- `CashierLinkEdgeTest`: 9 tests (the same invoice written another way ZIP-321 allows passes: an amount with leading or trailing zeros, names in capitals, the address in its parameter, the memo padded with NULs to 512 bytes, any label, message or unknown parameter; amounts the wallet cannot read, a 513-byte memo, a parameter or address given twice, a line break, a space or a fragment make no link; the order's code with any other memo text is changed; an empty, all-NUL or plain memo names no order)
- `CashierLinkCommandTest`: 4 tests (the links of live orders #9 to #12 and the #12 remainder, four links to this cashier that are not an invoice and ten the parser refuses, read from `cashierLinkExamples.tsv`: each verdict, each amount, memo and label, and the order links equal what the cashier builds; [docs/LINK_CHECK.md](docs/LINK_CHECK.md))
- `CashierQrRoundTripTest`: 3 tests (each order and remainder link of the example file, encoded by ZXing at level Q, the level the cashier screen's QR library uses, and read back by ZXing, is the same bytes at error correction level Q and gets the same link-check verdict)
- `CashierLegacyOrderLateTest`: 3 tests (an order saved before heights were kept: a payment whose block time is its `expiresAt` is on time and one second later late; heights do not decide; an unmined payment is never called late)
- `CashierBlockExpiryTest`: 9 tests (an order waits until the tip reaches its expiry height; moving the phone clock forward or back neither expires nor revives an order; a payment mined after the expiry height pays but is late, one mined in time is not, whatever its timestamp; an unmined payment is late only once the tip reached the height; an unknown tip keeps the order waiting; an order saved before heights were kept follows its clock time; the day keeps an order open by blocks)
- `CashierJournalTest`: 3 tests (payments read from before the oldest order; an incoming payment read however many rows the wallet has; outgoing and older transactions not read)
- `CashierBlocksTest`: 8 tests (the blocks a waiting invoice has left; no more than twelve after a reorg below its issue height; a settled order's confirmations, from its newest part when paid in parts, none when its block is not known; nothing counted without a tip or below the payment's block; no block line for an underpaid order or one without a height; the open invoice's blocks left under its QR: 12, 1, none at expiry, without a tip or once paid)
- `CashierShiftCheckTest`: 12 tests (the phone clock against the estimated tip time: plausible, behind the newest block, far past the estimate, not known without a block time or tip; the 10-minute check against a recent block of a synced wallet and when it judges; the price fresh for four minutes and not dated ahead; the voice ready only with a language; the rows in order; a wallet 12 or more blocks behind, or behind by an unknown number, not synced whatever it says; a tip below the newest block counts as no time since it; the rows grey for a wallet without a transaction yet and the voice switched off)
- `CashierRefreshTest`: 2 tests (Refresh waits 30 seconds after the last one; a clock set back does not hold it)
- `CashierRateSourceTest`: 5 tests (the price's age in whole minutes then hours; a price dated ahead within the skew and beyond it; the rate's date as the day in Almaty; the line naming both sources; the line says just now for a fresh price and whole hours, rounded down, for an old one)
- `CashierRateAgeTest`: 4 tests (a National Bank rate at most 24 hours old shows no day; one older shows the Almaty day it was loaded; an unknown or future-dated load time shows none; the shift QR and the Z-report share text end with `rate_from: dd.MM` only then)
- `CashierReceiverTest`: 5 tests (a transparent address is public; Sapling is shielded; a Unified address is shielded only with an Orchard or Sapling receiver; what cannot be told counts as public; a cancelled check is no answer)
- `CashierShieldedOnlyTest`: 3 tests (no invoice, remainder or shop link is built for a t1, t3, tex1, tm or textest1 address; a Sapling or Unified address gets all three; 1 bug found and fixed; a transparent address shows no invoice and is not called a failed link)
- `CashierPaymentMixTest`: 6 tests (the day's paid orders by how they were paid: one payment, in parts, together with another order; only paid orders count and they add up to the summary's paid orders; an unmined extra note does not make an order paid in parts, nor do two notes of one transaction; a short order paid together is not counted; known shares are one payment each, an unknown split is paid together)
- `CashierCustomerDisplayTest`: 6 tests (a waiting order shows its amounts, number and QR only; a settled order, overpaid too, shows Paid without a QR; nothing without an order, a link, or a waiting or settled state; an order paid together with others is not shown as paid; a settled order is shown as paid even without a verified link)
- `CashierMixLineTest`: 3 tests (the shift screen shows the payment mix once an order is paid; the shift QR's `paid_by` line counts all three and is left out when every paid order came in one payment; it comes right after the paid count)
- `CashierStringFormatTest`: 2 tests (each of the 180 cashier and memo journal strings in all 11 languages with the English placeholders; each of the 44 that take arguments formats in every language with the arguments the code passes)
- `CashierFeeHintTest`: 2 tests (the fee hint in every language with no amount; the fee does not change the invoice amount or label)
- `CashierReceiptTest`: 10 tests (a mined payment gives the buyer a receipt; each transaction followed by the block that mined it; the time is the newest payment's block time in the phone's zone; no address, memo or code in it; none before mining or while underpaid; none for a payment shared with other orders; an overpaid order lists every transaction; a short id kept whole; an extra note not mined yet is neither in what was paid nor listed; no Mined line for a payment without a block time)
- `CashierReceiptFuzzTest`: 3 tests (3000 seeded random product names with bidi overrides and isolates, zero-width characters, controls, line breaks, lone surrogate halves and combining marks: every accepted name gives the same six receipt lines, the name only on the order line, none of those characters; a lone surrogate half or more than three marks on one letter is no product name; three marks on each letter are kept)
- `CashierReceiptPrivacyTest`: 7 tests (the exact lines of a paid, a paid-after-expiry and an overpaid receipt, and of one with the screen's block lines, whose only heights are its payments' blocks; fields off the list do not change it; no memo, code, full txid, address or key on it; the classes it reads have no address or key field)
- `CashierRefundTest`: 2 tests (the extra is what came in above the invoice; no refund amount unless overpaid and mined)
- `CashierSameMemoTwiceTest`: 2 tests (one transaction naming an order on two outputs is one payment of the whole amount, not paid in parts or together; with known outputs an order named twice next to another takes both of its outputs)
- `CashierRefundScenariosTest`: 2 tests (the amount offered back is exactly what came in above the invoice, for one or two payments, and nothing for an exact or short order; a refund sent partly, wholly or twice changes no order and not the extra shown)
- `MemoJournalCsvShareTest`: 5 tests (exports left from an earlier run deleted at start, an export is one file in the cache's export folder, replaces the last one, cannot leave the folder; the file provider shares that folder only and is not exported)

`architecture-tests`:

- `PrivacyRulesTest`: 5 tests (the memo journal and cashier open no network connection; memo, request and rate code logs fixed text only; exports are written by two functions only, the journal's (also used by its monthly report) and the Z-report's; no module allows backups; every test named in [docs/THREAT_MODEL.md](docs/THREAT_MODEL.md) exists)
- `CashierNetworkSurfaceTest`: 3 tests (the cashier's code names no host; its data sources name exactly the eleven listed hosts; the order, link, receipt and Z-report code reaches no network; THREAT_MODEL claim 65)
- `CashierPaymentRulesTest`: 1 test (an order's state is built only in `CashierMatch.state`; no other code makes a status Paid, copies an order with another status or reads a status from text)

The tenge rate loads when the app starts, not only on a manual refresh; the memo and label fields keep keyboard focus while typing; and the memo journal opened while the wallet is still starting waits for it (`JournalSourceTest`).

## Design notes

- Tenge prices use the National Bank of Kazakhstan USD rate as a display fallback; a transaction always carries the coin amount, and a tenge amount typed in Send is converted at this rate. The rate request carries only the date and a fixed User-Agent.
- Historical fiat values in tenge convert prices from the last 24 hours only, so an old transaction never shows a tenge value computed at today's rate.
- The tenge rate loader retries after 5 s, 30 s and 2 min (`MarketKitWrapper.RATE_RETRY_DELAYS_MS`; the delays are not tested) and keeps the last good rate for 12 hours (`FallbackFiatRatesTest.cachesRateForTwelveHours`). A rate list with a zero quant is refused, and the last good rate stays; so is a rate outside 50 to 5000 tenge per dollar or more than twice or less than half the one in use (`FallbackRateAbsurdTest`).
- Tenge amounts are written as in Kazakhstan, with the sign after the number: `12 461 ₸`, `1,43 млрд ₸`. The number follows the app language (in Kazakh: decimal comma, groups split by a no-break space), and no-break spaces keep the number, the word and the sign on one line. The fiat amount typed in Send follows the same rule: `5000 ₸` as it is typed, with the cursor kept inside the digits.
- Receive addresses of Zcash wallets are unified addresses with the Orchard receiver (`ZcashAdapter`; not tested): from NU8, ZIP 219 closes Sapling deposits (`ZcashSaplingDepositTest`), and a transparent receiver would leak the payment. The separate transparent address stays available in the Receive address-type switch.
- The memo journal reads the newest 1000 transactions, incoming and outgoing (`MemoJournal.MAX_ENTRIES`).
- The `ZCASH_TESTNET` build field exists in debug builds only; `./gradlew :app:checkReleaseHasNoTestnetSwitch` guards release builds.
- Kazakh covers every string of the app (1939 of 1939, `walletkit/src/main/res/values-kk/`, `LocaleType.Kk` in `LocaleHelper.kt`); `values-kk` uses the single plural form the language needs and keeps crypto terms consistent (әмиян, комиссия, айырбастау, қалпына келтіру фразасы).
- Every string the fork adds ships in English, Kazakh and all nine upstream languages (de, es, pt-BR, fa, fr, ko, ru, tr, zh); `.github/scripts/check_translations.py` reports "All strings are translated" for all ten locales.

## Payment request details

- **AQ1 donation memo.** The Set Amount dialog of a shielded Zcash address has a "Fund campaign (optional)" field above the memo. With a valid campaign slug (1 to 48 characters of `a-z`, `0-9` and `-`; typed text is trimmed and lower-cased) the memo becomes `AQ1|<campaign>|<donor code>` with the memo text as an optional fourth field, the note to the fund. The donor code is 8 Crockford base32 characters (40 bits) from `SecureRandom`, new for every request, so it says nothing about the donor. The dialog shows it as people read it, two groups of four and a mod-37 check symbol (`E90Q-WA2D-Q`), and tells the donor that the fund's memo journal finds the payment by it. An invalid slug shows the rule under the field and the request cannot be confirmed. Every memo built this way is checked in tests against the journal's own parser.
- **Byte counter.** The counter under the memo counts the UTF-8 bytes of the memo as it will be sent, campaign and donor code included, against the 512-byte limit of a Zcash memo; Kazakh letters take two bytes each, emoji four.
- **Amount input.** The amount field takes ASCII digits and one decimal separator; `,` is read as `.`. A Zcash request keeps at most 8 decimal places, the precision of a zatoshi, so typing `0.123456789` leaves `0.12345678`. Letters and a second separator are refused keystroke by keystroke, leading zeros collapse (`007` reads `7`) and a leading separator gets its zero (`.5` reads `0.5`). Reopening the dialog shows the amount in plain digits, never in scientific notation.
- **Tenge rate notice.** With tenge as the base currency, the app loads the National Bank of Kazakhstan rate with retries; if no rate can be loaded, a grey line with an info icon under the total balance says "Tenge rate unavailable: prices in ₸ appear once it loads". It goes away as soon as the rate arrives or the base currency is switched to one the price server serves directly, and it stays hidden while the balance is hidden. The text ships in all ten locales.

Code: `walletkit/.../core/utils/` (`ZcashRequestUri`, `Aq1DonationMemo`, `RequestAmountInput`, `AddressUriParser`) and `walletkit/.../modules/receive/` (`ReceiveRequestGate`, `RequestConfirm`, the Set Amount dialog in `ui/ReceiveAddressScreen.kt` and `ui/ReceiveRequestMemoFields.kt`); tenge: `walletkit/.../core/managers/` (`FallbackFiatRates` with `FallbackRateStatus`, the retries in `MarketKitWrapper`, `CurrencySymbolPlacement`), `walletkit/.../uiv3/components/controls/FiatAmountSymbol.kt`, and the KZT entry in `app/.../core/providers/AppConfigProvider.kt`. Tests (`:walletkit:testDebugUnitTest`): `ZcashRequestUriTest`, `ZcashPaymentUriTest`, `ZcashUriDuplicateParamsTest`, `ZcashUriAmountTest`, `ZcashUriRulesTest`, `AddressUriParserAmountTest`, `Aq1DonationMemoTest`, `RequestAmountInputTest`, `ZcashRequestAmountTest`, `RequestConfirmTest`, `ReceiveRequestGateTest`, `ZcashMemoBytesTest`, `FallbackFiatRatesTest`, `FallbackRateAbsurdTest`, `FallbackRateStatusTest`, `FiatRateNoteTest`, `CurrencySymbolPlacementTest`, `FiatAmountSymbolTest`; counts in [Tests](#tests).

## Memo journal (watch-only Zcash)

A wallet created from a Unified Full Viewing Key shows a **Memo journal** row on the ZEC balance page. The screen lists the wallet's shielded transactions, incoming and outgoing, with amount, date, confirmations and **all** memos (upstream kept only the first memo of a transaction); transactions that expired unmined are left out. A search field filters by memo text, donor code or txid, and a switch keeps all rows, donations, votes or spends; the header shows the count and the sum of the rows currently visible, received and sent apart. The search stays in place when the wallet reloads or the app process is restored.

**By campaign** lists each AQ1 campaign among the visible rows: how many of them it has, what it received and what it spent, each amount shown only when it is not zero. A tap on a campaign narrows the journal to it (rows of both directions, together with the switch and the search); a chip above the list names the campaign and clears it.

**Export CSV** writes the visible rows and computes SHA-256 of the exact bytes written. The share sheet text is the `sha256sum` line of the file, and the journal header shows the hash of the last export (tap copies it), so two exports of the same rows can be compared by hash.

**Monthly report** (the line under the totals) picks a month with its arrows (shown and read aloud by its name in the app language), up to the current one, and exports that month as CSV with its SHA-256, the same way: one record per mined transaction of the month (local date and time with seconds and its offset, txid, direction, amount in ZEC), each once, then the total in, the total out and the balance change. A transaction the wallet lists more than once counts by its copy in the highest block (then the latest time), so the file and its hash do not depend on the order of the listing. The month runs from local midnight on its first day to the next month's, in the phone's time zone: an hour shorter or longer in a month with a clock change, 29 days in a leap February. It reads every transaction of the month, not only the journal's newest 1000 rows. The file holds no memo text. A wallet without cashier orders gets no tenge amounts: the app keeps no tenge rate for past dates, and the report fetches none. A shop wallet (one whose cashier book holds orders) gets two more columns: `amount_kzt`, the incoming transaction's ZEC at the rate of issue of the one invoice its memos name (by shop and code), half up to the tiyn, and `kzt_per_zec`, that rate; a transaction naming no invoice of the book, or several, and every outgoing one, says `no rate`. A last record, `total_in_with_rate`, adds up the ZEC and tenge of the rows with a rate only. The book keeps orders for 35 days, so in an older month most rows say `no rate`. The file names no shop or code, only the rate.

Once a month's report is shared, its SHA-256 appears under the line while that month is picked (the first and last 8 hex digits; a tap copies all 64), and the share text carries the line `<hash>  memo-journal-month-2026-12.csv`. The bookkeeper checks the file received with `shasum -a 256 memo-journal-month-2026-12.csv` (or `sha256sum` on Linux) and compares the hash with the one the shop sends, or saves that line to a file and runs `shasum -a 256 -c` on it. The hash covers the exact bytes written, the UTF-8 BOM included (`MonthExportHashTest`).

The wallet that watches the journal also issues the requests: Receive of a watch-only Zcash wallet has Set Amount with the Fund campaign field, since a ZIP-321 request is built from a receive address and needs no spending key.

Memos in the Ashyq Qor format (`AQ1|slug|CODE|note`, and the vote, anchor and spend variants of the Ashyq Qor draft `docs/ZIP_DRAFT_PUBLIC_FUND_MEMOS.md`, summed up in [`docs/AQ1.md`](docs/AQ1.md)) get a badge (Donation, Vote, Anchor, Spend) with the parsed fields; any other memo is shown as plain text. The parser follows the reading rules of the draft: tolerant to case, spaces and `I/L/O` in donor codes, optional check symbol, 512-byte limit, invisible and control characters removed for display. Empty, broken or oversize memos never crash it.

- **Direction rule.** Anyone can send the fund a transaction with any memo, but only the spending key creates an outgoing one. So donations and votes count on incoming rows only, spends and proposal anchors on outgoing rows only. A fund memo on the other direction counts as nothing: the row shows its text as plain text with the note "Not counted: wrong direction". An outgoing row's amount is everything that left the account, fee included; a transaction the account sends only to itself (an anchor) counts as its fee.
- **Votes are donor votes.** A vote memo counts on an incoming row, its code and voting key checked for format only; the journal does not tally yes against no, weigh by ZEC held or check one vote per code, so it is not coinholder voting ([COMPARISON.md](docs/COMPARISON.md#memo-votes-are-not-coinholder-voting); `FundMemoTest.malformedVotesArePlain`).
- **Kind filter.** One button cycles All, Donations, Votes and Spends. It combines with the search, and the totals, the campaign rows and the CSV export follow the rows on screen.
- **Campaign totals.** Campaigns in "By campaign" are sorted by the sum received, then the sum spent.
- **Several AQ1 memos in one transaction.** The row lists every memo with its own badge. Its amount counts once, under the campaign of its first fund memo, so the campaign sums add up to the journal totals; the CSV `campaign` column names every campaign of the row, separated by `;`.
- **Parity with the fund's parser.** `FundMemoParityTest` checks AQ1 edge cases (leading and trailing NUL bytes, control and non-ASCII whitespace around donor codes, vote and anchor fields) against the results of the fund's reference Python parser. The same 72 reference vectors, written from that parser by `scripts/aq1-vectors/generate.py` of the Zingo fork, are checked by the Kotlin parser of this fork (`Aq1ReferenceVectorsTest`) and the TypeScript parser of the Zingo fork; for the one vector whose slug ends in a newline (`fund\n`) the Kotlin parser applies the slug rule of `docs/AQ1.md` and reads plain text, and the test names that vector.
- **CSV export.** The share button writes the visible rows to `memo-journal-<date>.csv` in the app cache and opens the Android share sheet. Columns: `txid, date, direction, amount_zec, type, campaign, donor_code, memo`; `date` is ISO 8601 UTC, `direction` is `in` or `out`, `type` is donation, vote, spend, anchor, text, none or other (a fund memo on the wrong direction). The file follows RFC 4180: CRLF line ends, fields with a comma, quote or line break quoted, quotes doubled. A memo that starts with `=`, `+`, `-`, `@`, tab or CR gets a leading `'`, so a spreadsheet never runs it as a formula; one that starts with `'` gets one too, so removing the one leading `'` gives the memo back. The file starts with a UTF-8 BOM, so spreadsheet apps read Kazakh and Russian text correctly.
- **Find my donation.** The search takes the donor code as the receipt writes it (`E90Q-WA2D-Q`), typed or pasted: case, spaces and dashes do not matter, the check symbol may be left out, `I`, `L` and `O` read as `1`, `1` and `0`, and a group of four is enough. The donation rows of that code, and the donor's votes, stay in the list. When the check symbol does not match the code, a red line under the filter bar says "Check symbol does not match". The same 46 donor-search vectors (`donorSearchVectors.json`) are checked by both forks.
- **Tap to copy.** A tap or long press on a row copies its donor code (the txid when the row has none) and shows "Copied".
- **Accessibility.** TalkBack reads each journal row as one sentence ("Donation, baspana-almaty, 7KQ2M9XD, Received 0.05 ZEC, 3 confirmations") with its copy action named, campaign rows say whether they are selected, the type filter names itself and its value, the check symbol hint and the errors of Set Amount are read out as they appear, and small controls keep 48 dp touch targets.

Code: `walletkit-chain-zcash/.../modules/zcashmemojournal/` (`FundMemo` parser, `MemoDirection` rule, `MemoJournal` filter and totals with `CampaignShares`, `DonorCodeQuery`, `JournalA11y`, `MemoJournalCsv`, `MemoJournalExport` hash, `JournalLayout`, view model, screen). Tests (`:walletkit-chain-zcash:testDebugUnitTest`): `FundMemoTest`, `FundMemoParityTest`, `MemoJournalTest`, `DonorCodeQueryTest`, `JournalA11yTest`, `MemoJournalOutputValuesTest`, `JournalSourceTest`, `JournalLayoutTest`, `MemoDirectionTest`, `MemoJournalCsvTest`, `MemoJournalCsvInjectionTest`, `MemoJournalExportTest`, `Aq1VectorsTest`, `Aq1ReferenceVectorsTest`, `DonorCodeQueryVectorsTest`, `Aq1DonationMemoRoundTripTest`; counts in [Tests](#tests).

Checked on the Android emulator with a debug testnet build and the public Ashyq Qor fund key (screenshots 11–19 and both recordings): the four incoming payments and the two outgoing transactions of the fund's 17 Dec test run appear with their memos and badges; the exported CSV holds the same six rows.

## Build

```
./gradlew :app:assembleBaseDebug          # debug APK; run from a path without non-ASCII characters
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
./gradlew detekt :architecture-tests:test # the static checks AGENTS.md requires before a pull request
```

JDK 17 or newer and the Android SDK are needed (the last test run, with JDK 21, is recorded in [Tests](#tests)). Debug builds can watch a testnet viewing key with `-PzcashTestnet=true` (a TESTNET badge marks it).

## Branches for upstream pull requests

Each `pr2/*` branch is cut from upstream `develop` at `7427c0698` (18 Dec 2026) and holds one part of this fork, ready to be proposed to upstream as its own pull request. Each builds on its own and passes `detekt`, `:architecture-tests:test`, the unit tests of `walletkit` and `walletkit-chain-zcash`, and `check_translations.py`. Each appends its new strings to the end of the same `strings.xml` files. `night/pr2-all` (`6115100f9`) merges the four `pr2/*` branches on `develop` and passes `detekt`, all unit tests and the build; the Kazakh strings of the other three pull requests land with whichever of them merges last (`adc8fb7ed`, and `c61d47ad3` for the donor code hint).

| Branch | Head | Commits | What it adds to upstream |
|---|---|---|---|
| `pr2/memo-journal` | `b7380c7d9` | 6 | every memo of a Zcash transaction; the AQ1 fund memo parser with its direction rule and the 72 shared vectors (`docs/AQ1.md`); the memo journal of watch-only Zcash wallets: kind filter, campaign rows and filter, CSV export with SHA-256, tap to copy; search by the donor code as the receipt writes it, with a hint for a wrong check symbol; expired transactions left out |
| `pr2/zcash-request` | `da19e0f04` | 2 | `zcash:` links read as ZIP 321 defines them (memo, label, message, duplicate parameters, amount grammar and cap, `req-`); Set Amount on Receive of a Zcash wallet with amount rules, memo byte counter, label and AQ1 donation memo, also for a watch-only Zcash wallet; the Confirm button greys out for a request that cannot be built |
| `pr2/tenge` | `7ec82954d` | 4 | KZT as base currency with the National Bank of Kazakhstan rate as a fallback, retries and the rate notice under the balance; tenge amounts written with the sign after the number; the same in the fiat amount typed in Send; a rate list with a zero quant refused |
| `pr2/kazakh-locale` | `e5bd7e2d2` | 2 | the Kazakh translation of every string, and Kazakh in the language list with its flag |

The debug-only Zcash testnet switch stays in `kazakhstan-edition`. The `pr/memo-journal`, `pr/kazakh-locale` and `pr/debug-testnet` branches and the single-commit `zcash-uri-duplicate-params` and `zcash-uri-amount-strict` are earlier drafts, which the `pr2/*` set replaces. `zcash-remove-dead-memo-decoder` stays a separate one-commit cleanup.

`kazakhstan-edition` is the whole fork. The `night/*` branches are its work steps, all merged into it except `night/per-output`, an alternative split of donations by output kept for comparison.

## Use of AI

The code, tests and documentation of this fork were written with Claude Code (Anthropic) under the direction of the project's single author. Commits made from the second computer are signed "Wayne (laptop)".

## Try it

Debug build (pre-release): [build-weekend-2026-rc4](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4)

- `unstoppable-kazakhstan-debug-testnet.apk`: built on 19 Dec 2026 from `5693d9d41` with `-PzcashTestnet=true`. Zcash on testnet with a ZCASH TESTNET label; holds the cashier and the memo journal; no real funds. SHA-256 `ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1`

For the cashier, add a watch wallet from a viewing key (Manage Wallets > Watch Wallet), then open Balance > ZEC > Cashier.

The older [rc1](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc1) (18 Dec, `0745f2dac`) also has a mainnet APK and no cashier.

Install: `adb install -r <file>.apk`, or copy it to the phone and open it (allow installs from this source). Android 9+ (minSdk 28). Signed with the debug key.

---

<sub><i>«Адамшылықтың алды – махаббат, ғадаләт, сезім.»<br>The foremost of humanity is love, justice, feeling. (Abai, Qara sözder, Word 45; translation ours)</i></sub>
