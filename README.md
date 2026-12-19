# Unstoppable Wallet: Unstoppable Kazakhstan edition

> **What stays hidden:** who paid the shop or the fund. The payment is shielded Zcash, and its memo (order or campaign, donor code) travels encrypted inside it.\
> **What can be checked:** whoever holds the payee's viewing key sees every payment with its memo and the order or campaign it pays: the shop owner for the shop, and anyone for the Ashyq Qor fund, which publishes its key. A cashier phone with that key cannot spend.\
> **Why both:** [docs/ACCOUNTABLE_PRIVACY.md](docs/ACCOUNTABLE_PRIVACY.md).

**Step 2 of the path of one donation** ([docs/path-of-money.svg](docs/path-of-money.svg)): the wallet that pays in tenge terms. The other steps are separate submissions: 1 [zip321-kit](https://github.com/waynescript1-ctrl/zip321-kit), 3 [zingo-zns-profile](https://github.com/waynescript1-ctrl/zingo-zns-profile), 4 [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor), 5 [Mör](https://github.com/waynescript1-ctrl/mor). The fund's own link for its testnet donation (0.01 TAZ to `auyl-mektep`) is read by this wallet's strict ZIP-321 parser with its address, amount and memo (`CashierFundLinkTest`); that donation was paid from the fund's own donor wallet, not from this app.

## What is proven / what is not

Proven, each by the test or recorded run named:

- Payment links are read strictly: 127 of the 147 zip321-kit vectors agree, 8 more are refused on purpose, and a link like `amount=1%30` is refused instead of read as 10 ZEC (`Zip321ConformanceTest`, `Zip321StrictTest`; section 6).
- A cashier order is *Paid* only by a received note carrying its memo, at the rate of issue, and only *Paid ✓* once every payment is mined; a payment that a reorg removes sends the order back, and a transaction read once mined and once unmined never counts as mined (`CashierPaidOnlyByNotesTest`, `CashierMatchTest`, `CashierDetectionAdversarialTest`).
- An order expires by block height, 12 blocks after issue; moving the phone's clock neither expires nor revives it (`CashierBlockExpiryTest`).
- A swapped QR or an edited link (other address, other amount or memo) is flagged by *Check a payment link*, and an invoice's own link is shown only if it reads back as its order (`CashierLinkCheckTest`, `CashierAdversarialTest`).
- The same day gives the same Z-report bytes and SHA-256, no memo text reaches it, and no cell starts a spreadsheet formula (`CashierZReportTest`).
- The memo journal and the cashier open no network connection, and memo and rate code log only fixed text (`PrivacyRulesTest`).
- Release builds ignore the testnet switch (`./gradlew :app:checkReleaseHasNoTestnetSwitch`).
- Three live testnet payments of cashier invoices on the ARM emulator. With the build installed 19 Dec 14:50 (debug, testnet): order #7 (1 000 ₸ = 0.00323821 ZEC) paid from Unstoppable, txid `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`, turned *Paid ✓* in block 4763011; order #8 (300 ₸ = 0.00097291 ZEC) paid from Zingo, txid `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7`, turned *Paid ✓ · Paid after expiry* with a receipt citing the txid. With the rc4 APK, order #9 (200 ₸ = 0.0006524 ZEC, memo `AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT`) was paid with the rc4 APK by pasting its link into Send, which filled the amount and the memo: txid `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053`, *Paid ✓* in block 4763123 ([docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).
- On an ARM emulator with the testnet build and the fund's viewing key: sync, the rate, an order issued with its QR, the order turning *Expired*, and the Z-report export with its SHA-256 ([docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#emulator-runs-arm-emulator-debug-build)).

Not proven:

- The Z-report rows of the two paid orders were not recorded; the payments were made on an emulator, not between two phones.
- Not run on a physical phone; the talking cashier has not been heard on a device.
- Keep-screen-on, the remainder QR and the bilingual customer display are not covered by tests as drawn on screen: only the text they carry is (`CashierCustomerDisplayTest`, `CashierRemainderTest`); Compose drawing is not unit-tested.
- Of the features added on 19 Dec, only the receipt, the *Paid after expiry* mark and the pasted-link fill were seen on the emulator (live run above); the rest (rate source line, shift check, customer display and later) were not checked there.
- Addresses inside a link are checked by the Zcash SDK on the Send screen, which the JVM tests do not run (11 zip321-kit vectors whose address is written correctly but is not a valid address of the right network pass the URI parser).

### How to verify our claims

From a clone of `kazakhstan-edition`, with JDK 21 and the Android SDK (section 6):

```
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest   # ZIP-321, cashier, memo journal
./gradlew detekt :architecture-tests:test                                          # privacy rules, Paid only from notes
./gradlew :app:checkReleaseHasNoTestnetSwitch                                      # release builds cannot run testnet
python3 .github/scripts/check_translations.py                                      # every string in all 11 languages
shasum -a 256 unstoppable-kazakhstan-debug-testnet.apk                             # rc4: ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1
```

`scripts/verify-from-clone.sh` does the first two and the translation check from a fresh clone, builds the testnet APK and prints the tests per module and the APK's SHA-256 (a local build's hash differs from rc4's).

## Try the cashier (2 minutes after sync)

1. Download `unstoppable-kazakhstan-debug-testnet.apk` (156 MB) from [build-weekend-2026-rc4](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4) and check its SHA-256: `ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1`.
2. `adb install -r unstoppable-kazakhstan-debug-testnet.apk` on an ARM phone or emulator with Android 9 or later. It runs on Zcash testnet (a ZCASH TESTNET label is shown) and holds no real funds.
3. *Manage Wallets* > *Watch Wallet* with a testnet viewing key, for example the Ashyq Qor fund's (`infra/fund.ufvk.txt` in the [Ashyq Qor repository](https://github.com/waynescript1-ctrl/ashyq-qor), birthday 4752783). Wait until the wallet is synced.
4. *Balance* > ZEC > *Cashier*. Type the shop name `dukeni-almaty`.
5. Under *Products*, add `Шұбат 1 л` at price `1500` (*Add product*), then tap it: the amount shows `≈ … ZEC`, order #1 gets its QR, and *Show to customer* turns the screen to the buyer.
6. Leave the order unpaid: it shows *Waiting*, then *Expired* 12 blocks later.
7. Paste the order's link into *Check a payment link* with its amount changed: the warning turns red.
8. Pay the QR from another testnet wallet by scanning it or pasting its link into Send: the order turns *Waiting for confirmation*, then *Paid ✓*. This was done on the emulator for orders #7, #8 and #9; #9 by pasting its link (txids in *What is proven*).

rc4 is commit `5693d9d41` (156 485 069 bytes); it holds everything this README describes up to that commit, the pasted-link fix included.

An Android fork of [Unstoppable Wallet](https://github.com/horizontalsystems/unstoppable-wallet-android) for the Zcash Build Weekend ([buildz.cash](https://buildz.cash)). Branch: `kazakhstan-edition`. Only our changes: [compare `7427c0698...kazakhstan-edition`](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/compare/7427c0698...kazakhstan-edition). Full feature notes, screenshots and video: [FORK_README.md](FORK_README.md). The upstream README is kept in [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md). Who can use it, what it costs and what it protects: [docs/ADOPTER_VALUE.md](docs/ADOPTER_VALUE.md).

## 1. Team

- Begzat Amangeldi (Wayne), solo; role: developer.

## 2. Project Description

A Zcash wallet for Kazakhstan has to speak Kazakh, count in tenge, and let a shop or a charity fund match a shielded payment to an order or a campaign without publishing who paid. This fork adds that to Unstoppable Wallet for shoppers, shops, donors and the auditors of a public fund (the [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor) fund). It works on top of the wallet's existing Zcash support: the payee issues a ZIP-321 request with a memo, the payer's wallet carries the memo inside the shielded transaction, and a watch-only wallet that holds the payee's viewing key reads the memos back into a journal.

- **Kazakh and tenge.** The whole interface in Kazakh (1937 of 1937 strings); tenge (KZT, ₸) as base currency, written after the number (`12 461 ₸`), with the National Bank of Kazakhstan rate as the source of the conversion.
- **ZIP-321 request with memo.** Receive > Set Amount on a shielded Zcash address takes an amount (capped at 21 000 000 ZEC), a memo (512-byte counter) and a label and builds a `zcash:` link and QR.
- **AQ1 fund memos.** A "Fund campaign" field builds the memo `AQ1|<campaign>|<donor code>|<note>` with a fresh random donor code (format: [docs/AQ1.md](docs/AQ1.md)). A watch-only Zcash wallet can issue the same requests.
- **Memo journal** of a watch-only Zcash wallet: every memo of every shielded transaction, AQ1 badges (Donation, Vote, Spend, Anchor), search by memo text, txid or the donor code as the receipt writes it, kind filter, totals per campaign with a campaign filter, CSV export with its SHA-256.
- **Cashier with a viewing key** ([docs/CASHIER.md](docs/CASHIER.md)): a shop's cashier phone holds only the shop's viewing key, so it cannot spend. The cashier taps a product from the shop's list (its name goes into the request's label, not the memo) or types an amount in tenge; the phone fixes the ZEC amount at the current rate, numbers the order and shows a ZIP-321 QR whose memo is `AQ1|<shop>|<invoice code>|#<order> <amount> KZT`. Today's orders turn *Paid ✓* (within half a tenge at the rate of issue, every payment mined), *Underpaid*, *Overpaid* or *Expired* (12 blocks after issue, by block height, not the phone's clock); an order paid by a payment not mined yet shows *Waiting for confirmation*, never *Paid*; a second payment, an unconfirmed or late one is marked, and payments that match no order are listed with the reason. The end-of-day Z-report is a CSV (orders, ZEC and tenge at the rate of issue, txids) with its SHA-256.
- **Talking cashier** ([docs/CASHIER.md](docs/CASHIER.md#talking-cashier)): like the payment speakers next to a bank QR in Kazakh shops, the cashier phone says aloud "Төлем қабылданды. Бір мың бес жүз теңге." when an order turns *Paid* and its payment is mined (in Russian or English when the app is in that language or no Kazakh voice is installed); an unmined payment is never announced, since it can still drop out. It says only that and the invoice's tenge amount, never the address, memo, code or txid; it uses Android's offline text-to-speech while the cashier screen is open and stays silent for orders already paid and mined when the screen opened. It says each paid order once, while the cashier screen stays open: an order paid while the voice was starting or another screen was in front is said when the cashier screen is back, if that is within 2 minutes of the payment being mined (later, only the badge shows it), and an order is said again only if its payment dropped out and it was then paid and mined again. Orders paid while the cashier screen is closed are not announced. A switch on the cashier screen turns it off per shop.

## 3. Zcash Integration

- **SDK.** The app's Zcash support is upstream's: `zcash-android-sdk` from `horizontalsystems/zodl-android-wallet-sdk`, commit `c611f90700` (`zcashSdk` in [gradle/libs.versions.toml](gradle/libs.versions.toml); branch `hs/nu8-on-8.3.0`, built by JitPack). The fork did not change the SDK version.
- **ZIP-321.** Request links are built and read as ZIP 321 defines them: `amount`, `memo` (unpadded base64url), `label`, `message`, duplicate parameters refused, `req-` parameters, the amount grammar and the supply cap (`ZcashRequestUri`, `AddressUriParser` in `walletkit/.../core/utils/`).
- **Shielded memos.** The memo journal reads all memos of a transaction from the SDK (upstream kept only the first) and parses AQ1 memos (`walletkit-chain-zcash/.../modules/zcashmemojournal/`). Receive addresses of Zcash wallets are unified addresses with the Orchard receiver; a memo is only offered for shielded addresses.
- **AQ1.** `AQ1|campaign|DONORCODE|note` plus the vote, spend and anchor variants of the Ashyq Qor draft, summed up in [docs/AQ1.md](docs/AQ1.md); a spend on milestone n of a proposal (`OUT|P<id>|M<n>|receipt`) shows *Milestone n* in the memo journal, checked against 14 cases taken from the fund's own code (`aq1MilestoneVectors.json`). The parser is checked against the 72 reference vectors and 46 donor-search vectors shared with the fund and the Zingo fork.
- **Testnet.** Debug builds started with `-PzcashTestnet=true` run Zcash on testnet (lightwalletd `testnet.zec.rocks:443`) and show a ZCASH TESTNET label; release builds ignore the switch (`ZcashNetworkSelector`, `./gradlew :app:checkReleaseHasNoTestnetSwitch`).

**What stays private and who can see it**

Every claim below is listed with the observer it is about and the test that checks it in [docs/THREAT_MODEL.md](docs/THREAT_MODEL.md), which also lists what is not covered by tests and what the fork does not protect.

- A memo travels encrypted inside the shielded transaction. Only the sender and holders of the recipient's viewing key (or spending key) can read it. The Ashyq Qor fund publishes its viewing key on purpose so that anyone can audit it; a shop that keeps its key private keeps its memos private.
- The donor code is 40 random bits from `SecureRandom`, new for every request; it says nothing about the donor. Only the donor (from the receipt) and the key holders can tie a code to a payment.
- The memo journal is computed on the phone from the wallet's own data. Nothing is uploaded. The CSV is written to the app cache only when the user taps Export, and leaves the phone only through the Android share sheet the user picks.
- A ZIP-321 link or QR carries the address, amount, memo and label in clear text: whoever sees the QR sees them.
- **Cashier viewing key.** The cashier phone holds the shop's Unified Full Viewing Key and no spending key, so it cannot move money. The viewing key still shows everything of that account: every incoming payment with amount and memo, every outgoing payment (the UFVK includes the outgoing viewing key), and the balance. It does not show who paid. So the cashier account should be one used only to receive shop payments, its spending key kept by the owner on another device, and its viewing key treated as confidential. The cashier's orders stay in the app's private files; the Z-report leaves the phone only through the share sheet. Details: [docs/CASHIER.md](docs/CASHIER.md#security).
- Tenge rate: when KZT is the base currency and the saved rate is older than 12 hours, the app sends one HTTPS GET to `https://nationalbank.kz/rss/get_rates.cfm?fdate=<today>` (only the date as a parameter, a fixed User-Agent instead of Android's, which names the phone model) and reads the USD rate. Prices themselves still come from upstream's price server, requested in USD. The rate is used for display and to price cashier invoices; a transaction always carries the ZEC amount, and a tenge amount typed in Send is converted to ZEC at this rate. A rate loaded more than 3 days ago (every reload since failed, e.g. the phone stayed offline) is not used: prices in ₸ are then missing, the "rate unavailable" note shows under the balance, and the cashier issues no tenge invoice. The cashier refuses a price older than 4 minutes, checked at the moment of issue.
- No new servers: the fork adds no backend of its own.

**Security: payment links that are refused**

A `zcash:` link or QR that does not follow ZIP 321 is refused (`AddressUriResult.WrongUri`) instead of prefilling a different payment than the one the payee asked for:

- **Repeated parameter.** `?amount=1&amount=100` or two `label=` are refused, as in the ZIP 321 example; the wallet does not pick one of them. Tests: `ZcashUriDuplicateParamsTest` (5).
- **Amount outside the ZIP 321 grammar.** Only `1*DIGIT [ "." 1*8DIGIT ]` up to 21 000 000 ZEC is accepted: `1e3`, `0.123456789` (9 decimals), `+1`, `.5`, `5.`, non-ASCII digits such as Arabic-Indic `١`, an empty amount and amounts above the supply are refused. Tests: `ZcashUriAmountTest` (10), `ZcashRequestAmountTest`, `ZcashUriRulesTest`.
- Other links (`bitcoin:` and the rest) keep upstream's behaviour, except that a percent-encoded `&` or `=` inside a value no longer starts a new parameter.

**Upstream bugs fixed by the fork.** [docs/UPSTREAM_BUGS.md](docs/UPSTREAM_BUGS.md) lists 7 bugs in upstream's Zcash code paths. For each one there is a test that fails on upstream code (`214feb1d0`) and passes here, and the link or steps that show it in the app. They are: only the first memo of a transaction kept; amounts outside ZIP 321 and repeated parameters accepted; an encoded `&amount=` inside a value replacing the amount; the link's memo ignored; multi-payment and `req-` links paid in part; and Block Date frozen past the newest checkpoint.

## Category I: what is asked → where it is

Code paths are under `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/` (tests under the same path in `src/test`). Screen: Balance > ZEC of a wallet watched from a viewing key > **Cashier**.

| Step | Screen | Source | Tests |
|---|---|---|---|
| Pick a product | Cashier: *Products* under the issue form: tap a product (name, price in ₸; add and remove them there), or type any amount | `ZcashCashierProducts.kt`, `CashierProduct.kt`, `CashierLedger.kt` (`products`, `issue`), `CashierAmount.kt` | `CashierProductTest`, `CashierAmountTest` |
| Price in ZEC from tenge | Cashier: `≈ … ZEC · 1 ZEC = … ₸` under the amount; the rate is fixed in the order | `CashierAmount.kt` (`zecFor`), `CashierRate.kt` (price age), `CashierLedger.kt` (`issue`) | `CashierAmountTest`, `CashierRateTest`, `CashierLedgerTest`, `FallbackFiatRatesTest` |
| Payment request: ZIP-321 link and QR with memo | Cashier: optional tip (+5 % / +10 %), *Issue order #n* → QR, Copy, Share, invoice code | `CashierInvoice.kt`, `OrderMemo.kt` (`AQ1\|<shop>\|<code>\|#<n> <amount> KZT`), `CashierTip.kt`, `ZcashRequestUri.kt` (walletkit) | `CashierVectorsTest`, `CashierLinkCheckTest`, `ZcashPaymentUriTest`, `CashierTipTest` |
| Invoice expiry | Cashier: *Waiting* → *Expired* after 12 blocks (by block height, not the phone's clock) | `CashierMatch.kt` (`isExpired`, `isLate`), `CashierLedger.kt` (`EXPIRY_BLOCKS`) | `CashierBlockExpiryTest` |
| Swapped QR or link | Cashier: QR shown only when its link reads back as the order; *Check a payment link* | `CashierLinkCheck.kt`, `CashierInvoice.kt` (`verified`) | `CashierLinkCheckTest` |
| See the payment | Cashier: order turns *Waiting for confirmation*, then *Paid ✓* once mined (also *Underpaid*, *Overpaid*, *Paid after expiry*, payments without an order); the memo journal of the same wallet lists it; optional voice "Төлем қабылданды" and, apart from it, an optional quiet signal (vibration and a green flash) | `CashierMatch.kt`, `CashierZReport.kt` (`CashierDay`), `ZcashCashierRows.kt`, `CashierVoice.kt` (`CashierAnnouncer`, `CashierAlerts`), `ZcashCashierAlerts.kt`; journal: `modules/zcashmemojournal/` | `CashierMatchTest`, `CashierDayTest`, `CashierVectorsTest`, `CashierA11yTest`, `CashierAnnouncerTest`, `CashierVoiceTest`, `CashierAlertsTest` |
| Z-report | Cashier: share icon of the day's summary → `z-report-<shop>-<date>.csv` and its SHA-256 | `CashierZReport.kt`, `modules/zcashmemojournal/MemoJournalCsvShare.kt` | `CashierZReportTest`, `MemoJournalCsvShareTest` |
| The cashier cannot spend | only a wallet made from a viewing key has the Cashier entry | `CashierGate.kt` | `CashierCannotSpendTest` |

What ran: the JVM tests above; on the emulator with the testnet build and the Ashyq Qor fund's viewing key, sync, the rate, orders issued with their QR, an order turning *Expired*, the list of payments without an order, and the Z-report export with its SHA-256 (19 Dec 2026). Live testnet payments on the emulator: order #7 paid from Unstoppable (`29e605fd…`, *Paid ✓*, block 4763011) and order #8 paid from Zingo after it had expired by blocks (`7001c619…`, *Paid ✓ · Paid after expiry*, receipt), and with the rc4 APK order #9 paid by pasting its link into Send (`9ae84df8…`, *Paid ✓*, block 4763123); details in [docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026). The Z-report rows of these orders were not recorded. Block-height expiry and the link check are covered by unit tests only.

## Part of a pipeline

This fork is one of five separate projects by the same author. Each works alone and is submitted on its own. Together they follow one gift: Aigerim from Pavlodar helps an animal shelter.

1. Aigerim scans the shelter's QR. The link is checked before she pays (zip321-kit).
2. **She pays in tenge, and the shop or fund sees "paid" only after the payment is in a block (this fork, Unstoppable Kazakhstan, category I).**
3. She is sure she pays the real shelter: its name leads to its address, with a warning when that address changed (Zingo × ZNS, category II).
4. Her gift stays hidden, the fund's books stay open, and her vote is counted (Ashyq Qor, category IV).
5. The fund decides by rules: discussion, quorum, veto, milestone reports (ZIP 1016).
6. Reports and receipts are sealed in Zcash (Mor, category III).
7. Anyone buys an AI check "is the fund honest" for cents in ZEC, and the AI pays for its own model (Overpay).

What this fork does today, step by step:

- **Step 2.** The cashier with a viewing key turns a tenge amount into a ZIP-321 invoice at a fixed rate, and an order shows *Paid ✓* only once every payment for it is mined. Checked by JVM tests (see *Category I* above). It ran on an Android emulator with the testnet build: two invoices were paid on testnet and turned *Paid ✓* (orders #7 and #8). As step 2 of the path, Unstoppable scanned the fund's ZIP-321 QR from the gallery (0.002 TAZ, memo `AQ1|auyl-mektep|115X5DVS|path live: one donation`, both filled in) and sent it, txid `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019`.
- **Step 1.** The wallet refuses `zcash:` links that break ZIP 321 (see *Security* above), and the cashier shows a QR only when its link reads back as the order (`CashierLinkCheckTest`). The same links can be checked with zip321-kit.
- **Step 4.** Set Amount builds AQ1 donation memos with a donor code, and the memo journal of a watch-only wallet reads the fund's payments by its public viewing key. This ran on the emulator with the fund's testnet transactions.
- **Step 7.** The fund's AI brief can be paid from this wallet by a ZIP-321 link whose memo starts with `AQ1 BRF`. The wallet passes the memo through unchanged (`ZcashPaymentUriTest.fundBriefPaymentLink_keepsItsMemoWhole`) and does not read it as a donation.
- Steps 3, 5 and 6 are not in this fork.

The projects share formats, not code: the AQ1 memo shape and its 72 reference vectors (`aq1MemoVectors.json`, generated from the fund's parser and checked here by `Aq1ReferenceVectorsTest`), and ZIP-321.

## 4. Installation

**Option A: APK from the release (about a minute).** [build-weekend-2026-rc4](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4) (pre-release, debug-signed, Android 9+, Zcash testnet). File `unstoppable-kazakhstan-debug-testnet.apk`, built on 19 Dec 2026 from `5693d9d41` with `-PzcashTestnet=true`, SHA-256 `ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1`. Check it with `shasum -a 256 <file>`, install with `adb install -r <file>`, then add a watch wallet from a viewing key (Manage Wallets > Watch Wallet) and open Balance > ZEC > Cashier. It holds the cashier and everything in sections 2 and 3 up to that commit; later commits need a build from source. The older [rc1](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc1) (18 Dec, `0745f2dac`) also has a mainnet APK and no cashier.

**Option B: build from source.**

Prerequisites:

- JDK 21 (the last test run used JDK 21; the modules target Java 17).
- Android SDK with platform 37 (`compileSdk = 37`, `minSdk = 28` in [gradle/libs.versions.toml](gradle/libs.versions.toml)); set `ANDROID_HOME` or `sdk.dir` in `local.properties`.
- Gradle comes with the wrapper (9.6.0); dependencies, the Zcash SDK included, are downloaded by Gradle (Maven Central, Google, JitPack).
- An ARM device or ARM emulator (arm64-v8a or armeabi-v7a): the JitPack build of the Zcash SDK ships only ARM ABIs.
- A checkout path without non-ASCII characters.

```
git clone https://github.com/waynescript1-ctrl/unstoppable-kazakhstan.git
cd unstoppable-kazakhstan            # default branch: kazakhstan-edition
./gradlew :app:assembleBaseDebug     # APK in app/build/outputs/apk/base/debug/
adb install -r app/build/outputs/apk/base/debug/<apk file>
```

## 5. Running the Project

- **Mainnet (default).** `./gradlew :app:assembleBaseDebug`. Zcash runs on mainnet; no configuration needed.
- **Testnet (debug builds only).** `./gradlew :app:assembleBaseDebug -PzcashTestnet=true`. Zcash runs on testnet and shows a ZCASH TESTNET label. This is the build for the memo journal demo with the Ashyq Qor fund's public testnet key.
- Release builds are always mainnet. No API keys or `.env` files are needed.

## 6. Testing

```
./gradlew detekt :architecture-tests:test
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
./gradlew :app:assembleBaseDebug
python3 .github/scripts/check_translations.py
```

Expected results (last run 19 Dec 2026, JDK 21):

- `detekt`: no new findings (pre-existing ones are in `config/detekt/baseline.xml`); `BUILD SUCCESSFUL`.
- What ran where, and what never ran: [docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md).
- Optional, from scratch: `scripts/verify-from-clone.sh [--offline] [--keep] [URL [BRANCH]]` clones the repository (default: this fork, `kazakhstan-edition`) into a new temporary folder, runs the commands above (the APK with `-PzcashTestnet=true`), prints the tests per module and failures from the JUnit XML, the translation line and the APK's SHA-256, and deletes the folder. It needs the JDK, the Android SDK and several GB of disk and RAM; `--offline` only if the Gradle cache already holds the dependencies.
- Unit tests: `:walletkit:testDebugUnitTest` 834, `:walletkit-chain-zcash:testDebugUnitTest` 546, `:architecture-tests:test` 31; 1411 tests, all pass (one full run at `5693d9d41`). The fork's own test classes are listed in [FORK_README.md](FORK_README.md#tests).
- `assembleBaseDebug`: `BUILD SUCCESSFUL`, the APK in `app/build/outputs/apk/base/debug/`.
- `check_translations.py`: `1937 strings checked against 10 locales` and `All strings are translated.`
- ZIP-321 conformance: `Zip321ConformanceTest` (7 tests, counted in the 834 above) runs all 147 vectors of zip321-kit (`walletkit/src/test/resources/zip321-vectors.json`, copied unchanged from the `ideas` branch at `65ff5b623`) through `AddressUriParser`. **127 agree** (accepted with the same address, amount, memo, label and message, or refused). **8 are refused on purpose**: 4 multi-payment links, 2 with `req-asset`, 2 whose memo is not UTF-8 text. **11 invalid only because of the address** (checksum, receivers, network) pass the URI parser; such addresses are checked later on the Send screen by the Zcash SDK, which this JVM test does not run. **1 is a mismatch**: a memo to a `tutest1` address (a draft encoding of a transparent-only Unified Address that the parser does not know as transparent) is accepted by the URI parser. Zcash links are read by `Zip321Parser` from the text as written: no percent escape in the address, a parameter name, `amount` or `memo`; names compared without case; no empty address, `zcash://` or `#`; an address only in base58 or one-case bech32, never Sprout (`zc`, `zt`); canonical memo; strict UTF-8 in `label` and `message` (more cases in `Zip321StrictTest`). One deviation on purpose: the two names Unstoppable's own Receive screen writes into a Zcash amount link, `blockchain_uid=zcash` and `token_uid=native`, are accepted once each with exactly these values and ignored, so links shared from store builds still pay; any other value, and every other name with `_`, is refused. The test lists every vector outside the first group, so any change in the parser's answer to a vector fails it.

**ZIP 321 MUST violations: 17 → 0.** [zip321-kit's CONFORMANCE.md](https://github.com/waynescript1-ctrl/zip321-kit/blob/main/docs/CONFORMANCE.md) counted 17 vectors where Unstoppable's `AddressUriParser` (this branch at `13327a9`, before `Zip321Parser`) accepted what a MUST of ZIP 321 forbids. Each is now checked by `Zip321ConformanceTest.everyVector_hasItsListedOutcome` and `Zip321ConformanceTest.invalidVectors_areNotAcceptedUnlessListed`:

| vector | link (shortened) | MUST broken | now |
|---|---|---|---|
| `zip-invalid-pct-in-amount` | `?amount=1%30` | percent escape outside `qchar` | refused |
| `zip-invalid-pct-in-name` | `?%61mount=1` | percent escape outside `qchar` | refused |
| `zip-invalid-pct-in-address` | `zcash:%74m…` | percent escape outside `qchar` | refused |
| `memo-pct` | `?memo=SG%6B` | percent escape outside `qchar` | refused |
| `zip-invalid-authority` | `zcash://tm…` | grammar | refused |
| `empty-address-param` | `?address=&amount=1` | address needed for each index | refused |
| `amount-only` | `zcash:?amount=1` | address needed for each index | refused |
| `unknown-only` | `zcash:?foo=bar` | address needed for each index | refused |
| `index-empty` | `?address.=…` | grammar | refused |
| `index-nonnumeric` | `?address.a=…` | grammar | refused |
| `index-negative` | `?address.-1=…` | grammar | refused |
| `label-slash` | `?message=a/b` | grammar | refused |
| `fragment` | `?amount=1#x` | grammar | refused |
| `name-starts-digit` | `?1abc=2` | grammar | refused |
| `name-underscore` | `?a_b=2` | grammar | refused |
| `path-bad-char` | `zcash:zs1…-x?amount=1` | grammar (a `-` in the address) | refused (also `Zip321StrictTest.anAddressOutsideTheZcashAlphabetsOrASproutAddressIsRefused`) |
| `addr-sprout` | `zcash:zc8E7R…` | Sprout addresses MUST NOT be supported | refused (also `Zip321StrictTest.anAddressOutsideTheZcashAlphabetsOrASproutAddressIsRefused`) |

Manual steps (what you should see):

1. **Kazakh:** Settings > Appearance > Language > Қазақша. Every screen switches to Kazakh.
2. **Tenge:** Settings > Appearance > Base Currency > KZT. After the first rate download (needs internet) prices read like `12 461 ₸`, the sign after the number.
3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount; enter amount, memo, label > Confirm. The QR and Copy/Share give `zcash:<address>?amount=...&memo=...&label=...`. At 21 000 001 ZEC Confirm is grey.
4. **Donation request:** in the same dialog type a campaign, e.g. `baspana-almaty`. The dialog shows a donor code like `E90Q-WA2D-Q`; the memo becomes `AQ1|baspana-almaty|E90QWA2D|<note>` and the byte counter counts all of it.
5. **Memo journal:** testnet build (`-PzcashTestnet=true`). Manage Wallets > Watch Wallet with the fund's viewing key (`infra/fund.ufvk.txt` in the [Ashyq Qor repository](https://github.com/waynescript1-ctrl/ashyq-qor), birthday 4752783). After sync, Balance > ZEC > Memo journal lists the fund's testnet transactions with badges; on 18 Dec this was 4 incoming (0.0902 ZEC) and 2 outgoing (0.0502 ZEC).
6. **Journal tools:** type a donor code or one group of four in the search; tap the kind button to cycle All, Donations, Votes, Spends; tap a campaign row to narrow the list (a chip clears it); tap a row to copy its donor code; tap Share to export CSV: the share text is `<sha256>  memo-journal-<date>.csv` and the header shows the same hash.
7. **Request from a watch-only wallet:** in the watch wallet, ZEC > Receive > Set Amount with a Fund campaign gives the same AQ1 request.
8. **Cashier:** in a wallet watched from a viewing key, Balance > ZEC > Cashier (under Memo journal). Type a shop name (`dukeni-almaty`) and an amount in tenge: under the amount the ZEC value and `1 ZEC = … ₸` appear (needs the price, so internet); Issue order #1 shows the QR, the link (Copy/Share) and the invoice code. Under the form, *Products*: add a product with a name and a price (e.g. `Шұбат 1 л`, `1500`); a tap on it issues the next order at that price, with the name in the request's label. The order is listed as *Waiting* and turns *Expired* after 12 blocks (about 15 minutes; counted in blocks, not by the phone's clock). Paying the QR from another wallet (testnet build with the fund's key, or any shop key) shows *Waiting for confirmation* once the watch wallet sees the payment and turns it *Paid ✓* once the payment is mined; the share icon of the day's summary exports `z-report-<shop>-<date>.csv` and shows its SHA-256. The matching rules are checked by `CashierMatchTest` and `CashierVectorsTest` (`walletkit-chain-zcash/src/test/resources/cashierVectors.json`).

## 7. Project Limitations

**Incomplete features**

- The release APK `build-weekend-2026-rc4` is built from `5693d9d41`; commits after it are only in a build from source. The rc1 APK predates the cashier.
- Android only. The iOS Unstoppable Wallet is not covered.
- The cashier (added during the event, 19 Dec) is checked by JVM tests (237 tests in 35 classes under `walletkit-chain-zcash/src/test/.../zcashcashier/`, counted by `@Test`: memo vectors, products, the link check, expiry by block height, the journal read, amounts, the rate's age and the tenge rate's, matching, the day around midnight, Z-report, TalkBack labels, the viewing-key gate, the ledger file and its damage notice, the confirmation rule, the talking cashier's words, language, when it speaks and its queue, tips, the quiet signal's queue, the minimum invoice, the shop link, the shift QR, paid only from received notes, the 10-minute clock check, the remainder of an underpaid order, the two-language customer display, hiding the totals and the adversarial checks of the ledger file, the order counter and the clock). It was run on the emulator with the testnet build and a fund's viewing key (sync, rate, orders issued with their QR, an order turning *Expired*, the list of payments without an order, the Z-report export); paying an order end to end, the midnight carry-over and the TalkBack labels were not run on a device. The milestone label of the memo journal is checked by unit tests only. The talking cashier has not been heard on a device: its words, language choice and timing are unit-tested, the Android text-to-speech calls are not. Each cashier phone keeps its own orders: two phones of one shop see each other's orders as payments without an order.

**Known issues**

- Verified on the Android emulator (debug build; screenshots and recordings in [FORK_README.md](FORK_README.md#screenshots-android-emulator-debug-build-empty-wallet)): Kazakh interface, tenge, payment and donation requests, a request from a watch-only wallet, the supply cap, and the memo journal (list, search, kind filter, campaign filter, CSV export and its hash, tap to copy) on the fund's testnet transactions. Covered by unit tests only, not by a recorded emulator run: TalkBack reading, leaving out expired transactions, the check-symbol hint of donor search.
- Fixed after the live run and checked live: a `zcash:` link pasted into the recipient field of Send (the first step of a send) now fills the amount and the memo as a scanned one does; on the emulator it had kept only the address (upstream behaviour). With the rc4 APK, pasting order #9's link filled both and the order turned *Paid ✓* (txid `9ae84df8…`, block 4763123). A link the strict parser refuses still fills nothing (`PastedPaymentLinkTest`). Changing the recipient from the send screen itself still takes only the address of a link.
- The memo journal reads the newest 1000 transactions (`MemoJournal.MAX_ENTRIES`).
- Tenge prices depend on the National Bank of Kazakhstan rate; if it cannot be loaded, or the last rate was loaded more than 3 days ago, prices in ₸ are missing, a note under the balance says so and the cashier issues no tenge invoice.
- The testnet switch exists only in debug builds; the published APKs are debug-signed.
- The Zcash SDK build used by upstream ships only ARM ABIs, so x86_64 emulators cannot run the Zcash parts.
- [docs/UPSTREAM_BUGS.md](docs/UPSTREAM_BUGS.md): every upstream bug listed there is shown by a test that fails on upstream code. The app steps in its last column come from reading the code. On the emulator, only the refused payment links and the memo journal were recorded. Showing all memos in transaction details and the Block Date fix (19 Dec) were not run on a device.

## Before and during the event

The event started on Saturday 19 Dec 2026 at 11:00 UTC+5 (06:00 UTC). Dates below are commit dates in UTC, from `git log`.

- **Before:** the fork's work began on 17 Dec 2026 (first commit 16:18 UTC) on top of upstream `develop` at `214feb1d0` (later upstream commits up to `7427c0698` were not merged). The last commit before the boundary is `cb3fe950bcbdbf17b5e863d15390ac0ccd81a39e` (19 Dec 04:34 UTC, "Pin count and SHA-256 of shared vector files"). `7427c0698..cb3fe950b` holds 182 commits (176 plus 6 merges): 28 by "Wayne" and 154 by "Wayne (laptop)", the same author on a second computer.
  - 17 Dec: ZIP-321 reading and building with memo and label, tenge with the National Bank rate, the Set Amount memo and label fields, Kazakh in the language list and the first Kazakh strings.
  - 18 Dec: all memos of a transaction, the AQ1 parser and the memo journal, the debug testnet switch, stricter ZIP-321 rules, the kind filter, direction rule, CSV export and its SHA-256, the campaign filter, AQ1 donation memos, requests from a watch-only wallet, the supply-cap check on Confirm, the tenge sign after the number, the full Kazakh translation, emulator screenshots and recordings.
  - 19 Dec before 06:00 UTC: TalkBack labels, leaving out expired transactions, donor-code search as the receipt writes it, shared vector checks, test counts.
- **During:** every commit after `cb3fe950b` (`git log cb3fe950b..kazakhstan-edition`). The first one is this README, rewritten to the buildz.cash template.

So all features listed above existed before the event except the cashier with a viewing key, built during the event on 19 Dec; the event work is in the commits after `cb3fe950b`.

## Upstream contributions

Two changes from this fork were offered back to Unstoppable Wallet as pull requests to [horizontalsystems/unstoppable-wallet-android](https://github.com/horizontalsystems/unstoppable-wallet-android):

State as `gh pr view` showed it on 19 Dec 2026. No maintainer review is recorded on either pull request yet.

| PR | What it does | Status |
|---|---|---|
| [#10080](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10080) | Read ZIP-321 memo, label and message from `zcash:` payment links | open; the automated reviewer (CodeRabbit) asked for changes, a commit answering them was pushed on 19 Dec 09:21 UTC, waiting for a new review |
| [#10081](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10081) | Remove the unused Zcash memo decoder | open; approved by the automated reviewer (CodeRabbit), not merged |

The same pull request carries the fix for a link like `zcash:<addr>?amount=1%30`, which the upstream parser read as 10 ZEC because it decoded `%` before reading the amount. In this fork the fix goes further: `zcash:` links are read by `Zip321Parser` on the raw text (commit 2bb5b902d), and 127 of the 147 zip321-kit vectors agree (section 6).

## Challenge

- Submitted to the **Unstoppable Open-Source Challenge**, category **I Payments**. It is one of five separate projects by the same author (see Part of a pipeline), each submitted on its own.

## Existing work and AI assistance

- **Upstream (not ours):** Unstoppable Wallet (Horizontal Systems): the whole wallet, its Zcash support included; see License and credits.
- **Ours:** every commit on this branch after the upstream base named in *Before and during the event*.
- **AI:** The code, tests and documentation of this fork were written with Claude Code (Anthropic) under the direction of the project's single author. Commits made from the second computer are signed "Wayne (laptop)".

## License and credits

Unstoppable Wallet is by [Horizontal Systems](https://github.com/horizontalsystems/unstoppable-wallet-android), under the MIT License ([LICENSE](LICENSE)). Our changes are under the same MIT License. Our changes only: [compare `7427c0698...kazakhstan-edition`](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/compare/7427c0698...kazakhstan-edition). The upstream README: [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md).
