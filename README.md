# Unstoppable Wallet: Kazakhstan edition

1. **What it is:** an Android Zcash wallet, a fork of Unstoppable Wallet, with gift links, a cashier priced in tenge (a ZIP-321 QR with the order's memo, *Paid ✓* once the shielded payment is mined) and the whole interface in Kazakh (2009 of 2009 strings, 11 languages).
2. **Who it is for:** a shop in Kazakhstan that takes ZEC at a tenge price, with the cashier holding only a viewing key; and families who send ZEC as a gift link (a grandmother in Pavlodar to her grandson).
3. **Proven on chain:** mainnet gift link on a real phone (Redmi Note 12 Pro, 20 Dec 2026), funded [`f45ff9ab…aca76c6`](https://cipherscan.app/tx/f45ff9ab8c56d21d3eeb7df4bf9ed654d8e3fbfc4bad277e7a1751094aca76c6) (block 3,696,623) and claimed [`263f52b8…c36be2`](https://cipherscan.app/tx/263f52b8c9d90c5fb1f0f7f312ab4d08156407496ac9a88aea91446243c36be2) (block 3,696,678), one person on both ends ([DEVICE_TEST](docs/DEVICE_TEST.md#mainnet-gift-link-20-dec-2026)); the same cycle on testnet, same phone ([`ee909382…a8e460`](https://testnet.cipherscan.app/tx/ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460), block 4,765,606); six testnet cashier orders #7 to #12 paid from other wallets, *Paid ✓* on the emulator, `verifyPayments`: `PASS 6/6`. All txids: [docs/PROOF.md](docs/PROOF.md).
4. **Build and run:** install the rc5 APK (steps just below) or build it: `./gradlew :app:assembleBaseDebug` (mainnet; add `-PzcashTestnet=true` for testnet), JDK 21 and Android SDK 37 ([4. Installation](#4-installation)); no phone: [Check it in 5 minutes](#check-it-in-5-minutes-no-phone-needed).
5. **Unit-tested only:** 1865 unit tests pass (855 + 976 + 34, one full run at `1765bd6b2`; 558 of them for the cashier, in 92 classes; the 147 zip321-kit vectors included). Refunds of an overpaid order, the half-year draft of form 910.00 and redeeming prepaid links of other wallets have only these tests behind them; the cashier did not run on the phone or on mainnet ([what ran where](#what-ran-where)).
6. **Upstream:** three PRs to Unstoppable Wallet, all open: [#10080](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10080) (read ZIP-321 memo, label and message), [#10081](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10081) (remove the unused Zcash memo decoder), [#10084](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10084) (redeem ZIP 324 gift links made by other Zcash wallets).

**Try it in 2 minutes**
1. From the pre-release [build-weekend-2026-rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5) download `unstoppable-kazakhstan-rc5-testnet.apk` (Android 9+, ARM, debug-signed) and check it: `shasum -a 256` gives `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb`. The mainnet APK of the same release: `34387f102bb4b37827d3ec7d3bd049b6d2d8ec4042c910f30a36bbca9d4c9e1b`.
2. `adb install -r unstoppable-kazakhstan-rc5-testnet.apk`, create a wallet, Settings → Language → Қазақша, base currency KZT.
3. Gift link: Balance → ZEC → *Gift link*, amount and message → *Create link* → share, then *Fund the link*; the receiver pastes it into *Open a gift link* → *Take it to my wallet* (needs a little TAZ; two later claim fixes are not in rc5).
4. Cashier: *Watch Wallet* with a viewing key, then Balance → ZEC → *Cashier*, a price in ₸ → QR → *Paid ✓* ([full steps](#try-the-cashier-2-minutes-after-sync)).

**Submitted to** Category I Payments and the Unstoppable Open-Source Challenge: [Category I ideas](#category-i-what-is-asked--where-it-is) · [Challenge items](#challenge-items-status) · [Existing work and AI assistance](#existing-work-and-ai-assistance) · [8. Demo](#8-demo)

<div align="center">

**A Zcash cashier for shops in Kazakhstan: priced in tenge, matched by memo, spoken in Kazakh.**

<img src="docs/img/readme/hero.jpg" width="100%" alt="Title card: Unstoppable Wallet · Kazakhstan edition. Cashier with a viewing key only, a ZIP-321 QR with amount and memo, the customer pays from any Zcash wallet, Paid ✓ matched by memo">

[Check it in 5 minutes](#check-it-in-5-minutes-no-phone-needed) · [Try the cashier](#try-the-cashier-2-minutes-after-sync) · [What ran where](#what-ran-where) · [What is proven](#what-is-proven--what-is-not) · [Txids](docs/PROOF.md) · [Shop guide](docs/SHOP_GUIDE.md) · [Release rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5)

</div>

<details>
<summary><b>Contents</b></summary>

- [Check it in 5 minutes (no phone needed)](#check-it-in-5-minutes-no-phone-needed) · [Found in Zcash, and fixed](#found-in-zcash-and-fixed) · [What ran where](#what-ran-where) · [What is proven / what is not](#what-is-proven--what-is-not) · [Try the cashier](#try-the-cashier-2-minutes-after-sync)
- [1. Team](#1-team) · [2. Project Description](#2-project-description) · [3. Zcash Integration](#3-zcash-integration) · [4. Installation](#4-installation) · [5. Running the Project](#5-running-the-project) · [6. Testing](#6-testing) · [7. Project Limitations](#7-project-limitations) · [8. Demo](#8-demo)
- [Category I: what is asked → where it is](#category-i-what-is-asked--where-it-is) · [Part of a pipeline](#part-of-a-pipeline) · [Before and during the event](#before-and-during-the-event) · [Upstream contributions](#upstream-contributions) · [Challenge items: status](#challenge-items-status) · [Existing work and AI assistance](#existing-work-and-ai-assistance) · [License and credits](#license-and-credits)

</details>

A Zcash cashier for shops in Kazakhstan, built into an Android fork of Unstoppable Wallet: prices in tenge (₸), a ZIP-321 QR per order, each payment matched to its order by the memo, the whole app in Kazakh, a cashier phone that holds only a watch-only viewing key, and an end-of-day Z-report.

<p align="center"><img src="docs/video/cashier-issue-to-paid.gif" width="270" alt="The cashier on an Android emulator: order #10 issued with its QR, the link sent from another wallet, then Paid with the receipt"><br><sub>Android emulator, testnet, rc4 APK: order #10 issued, its QR, the link sent from Wallet 1, then <i>Paid ✓</i> with the receipt. Three cuts of <a href="docs/video/cashier-e2e.mp4">docs/video/cashier-e2e.mp4</a> (2–9 s, 19–23 s, 25–30 s); the wait for the block is cut.</sub></p>

**Proven live on testnet** (Android emulator, testnet build; details in [What is proven](#what-is-proven--what-is-not)):

Six cashier orders, #7 to #12, were paid from other wallets and turned *Paid ✓*:

| Order | Tenge | How it was paid | Tx | Block |
|:-----:|------:|-----------------|----|------:|
| #7 | 1 000 ₸ | from Unstoppable | `29e605fd…` | 4763011 |
| #8 | 300 ₸ | from Zingo, after it expired | `7001c619…` | |
| #9 | 200 ₸ | its link pasted into Send | `9ae84df8…` | 4763123 |
| #10 | 150 ₸ | its link pasted into Send | `370056eb…` | |
| #11 | 500 ₸ | its link pasted into Send, the app in Kazakh | `7e40ad37…` | 4763232 |
| #12 | 400 ₸ | underpaid, then paid in full through its remainder QR | `3bcf4a34…`, `785b650a…` | |

- A gift link of 0.001 TAZ was created, funded (`90f9e6…b3411c`) and taken by a second wallet (`291c6f2f…b558c2`) on 20 Dec 2026 ([run](docs/runs/README.md#gift-links-create-fund-open-take)).

**Real phone and mainnet:** the gift link ran on a Redmi Note 12 Pro on testnet and on mainnet; per feature, with txids: [What ran where](#what-ran-where).

<p align="center">
<img src="docs/kazakhstan-edition/08_main_screen_kazakh_tenge.png" width="200" alt="Main screen in Kazakh with balances in tenge, Wallet 1 on Zcash testnet">&nbsp;
<img src="docs/img/live-k1-invoice-kk.png" width="200" alt="Cashier in Kazakh: order #11, 500 ₸ = 0.00160844 ZEC, its QR, Waiting">&nbsp;
<img src="docs/img/live-k2-paste-filled-kk.png" width="200" alt="Send ZEC in Kazakh: the pasted link of order #11 filled 0.00160844 ZEC, a testnet address and the memo">&nbsp;
<img src="docs/img/live-k4-paid11-kk.png" width="200" alt="Cashier in Kazakh: orders #7 to #11 Paid ✓ with their blocks">
<br>
<sub>Kazakh, end to end on testnet: the balance in tenge → order #11 with its QR → its link pasted into Send → <i>Төленді ✓</i> in block 4763232.</sub>
</p>

**Not done, or only in tests:** coinholder voting has no screen (code and JVM tests only); gift link steps 8 to 10 (reopen, wrong network, take-back) were not run; a recorded refund shows *Refund requested* (JVM-tested, not run on a device); the cashier never ran on a real phone ([what ran where](#what-ran-where)). Full list: [7. Project Limitations](#7-project-limitations).

**Try it:** [check it in 5 minutes without a phone](#check-it-in-5-minutes-no-phone-needed), or [install the APK and run the cashier](#try-the-cashier-2-minutes-after-sync).

An Android fork of [Unstoppable Wallet](https://github.com/horizontalsystems/unstoppable-wallet-android) for the Zcash Build Weekend ([buildz.cash](https://buildz.cash)). Branch: `kazakhstan-edition`. Only our changes: [compare `7427c0698...kazakhstan-edition`](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/compare/7427c0698...kazakhstan-edition). Full feature notes, screenshots and video: [FORK_README.md](FORK_README.md). The upstream README is kept in [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md). Who can use it, what it costs and what it protects: [docs/ADOPTER_VALUE.md](docs/ADOPTER_VALUE.md).

> **What stays hidden:** who paid the shop or the fund. The payment is shielded Zcash, and its memo (order or campaign, donor code) travels encrypted inside it on chain (the Zcash SDK's encryption, not tested by this fork). The payment link or QR itself shows the memo in clear text to whoever sees it: [who learns what](docs/WHO_LEARNS_WHAT.md).\
> **What can be checked:** whoever holds the payee's viewing key sees every payment with its memo and the order or campaign it pays: the shop owner for the shop, and anyone for the Ashyq Qor fund, which publishes its key. A cashier phone with that key cannot spend (`CashierCannotSpendTest`).\
> **Why both:** [docs/ACCOUNTABLE_PRIVACY.md](docs/ACCOUNTABLE_PRIVACY.md).

## Check it in 5 minutes (no phone needed)

1. Watch the [2-minute demo video](https://t.me/zcashkz/595/1742), or the [30 s recorded payment](docs/video/cashier-e2e.mp4): invoice, link pasted into Send, *Paid ✓* with the receipt (testnet, Android emulator).
2. Run these and compare:

| Command | What you see |
|---------|--------------|
| `curl -sLO https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/download/build-weekend-2026-rc5/unstoppable-kazakhstan-rc5-testnet.apk && shasum -a 256 unstoppable-kazakhstan-rc5-testnet.apk` | `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb  unstoppable-kazakhstan-rc5-testnet.apk` |
| `python3 -c "import base64,sys;m=sys.argv[1];print(base64.urlsafe_b64decode(m+'='*(-len(m)%4)).decode())" QVExfGR1a2VuaS1hbG1hdHl8VkhDVjRFNDR8IzEwIDE1MCBLWlQ` (on Windows: `py` instead of `python3`) | `AQ1\|dukeni-almaty\|VHCV4E44\|#10 150 KZT`: order #10's memo, readable in its link; encrypted only on chain |
| `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashcashier.*'` | `BUILD SUCCESSFUL`; 558 cashier tests in `walletkit-chain-zcash/build/test-results/testDebugUnitTest/` (needs JDK 21 and the Android SDK) |
| `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests '*CashierLinkCommandTest'` | 4 tests pass: the links of live orders #9 to #12, the #12 remainder link and 14 links that must not pass ([docs/LINK_CHECK.md](docs/LINK_CHECK.md)) |
| `./gradlew -q :walletkit-chain-zcash:verifyPayments -Pjournal=docs/runs/verify/journal-orders-7-12.csv -Pchain=docs/runs/verify/list-tx-fund2.txt -Ptip=4764943` | one line per live order #7 to #12 against the chain seen by zcash-devtool with the published viewing key, then `PASS 6/6`, exit 0; the tampered copy of the journal gives `FAIL 3/6`, exit 1 ([docs/VERIFY_PAYMENTS.md](docs/VERIFY_PAYMENTS.md)) |

3. Read: [What is proven / what is not](#what-is-proven--what-is-not) · [Who learns what](docs/WHO_LEARNS_WHAT.md) · [Claims audit](docs/CLAIMS_AUDIT.md) (every factual sentence with its test, txid or limit).
4. Run a shop with it: [one-page shop guide](docs/SHOP_GUIDE.md) in Kazakh, Russian and English (setup, a sale, end of day, underpaid, overpaid, late, a stranger's link).

**Step 2 of the path of one donation** ([docs/path-of-money.svg](docs/path-of-money.svg)): the wallet that pays in tenge terms. The other steps are separate submissions: 1 [zip321-kit](https://github.com/waynescript1-ctrl/zip321-kit), 3 [zingo-zns-profile](https://github.com/waynescript1-ctrl/zingo-zns-profile), 4 [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor), 5 [Mör](https://github.com/waynescript1-ctrl/mor). The path donation was paid from this app: Wallet 1 scanned the fund's ZIP-321 QR from the gallery and sent 0.002 TAZ with the memo `AQ1|auyl-mektep|115X5DVS|path live: one donation`, txid `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019` ([HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)). The fund's own link (0.01 TAZ to `auyl-mektep`) is read by this wallet's strict ZIP-321 parser with its address, amount and memo (`CashierFundLinkTest`).

## Found in Zcash, and fixed

- **A pasted payment link lost its amount and memo.** Before: a `zcash:` link pasted into Send kept only the address (upstream behaviour, found on the emulator), so a pasted invoice could not match its order. After: it fills the same address, amount and memo as a scanned one, and order #9 was paid that way (`a1db3fede`, `PastedPaymentLinkTest`).
- **ZIP 321 MUST violations, 17 → 0.** Before: the wallet's link parser (this branch at `13327a9`) accepted 17 zip321-kit vectors that a MUST of ZIP 321 forbids. After: all 17 are refused (`667bbfdfd`, `Zip321StrictTest`, `Zip321ConformanceTest`; [docs/ZIP321_MUST.md](docs/ZIP321_MUST.md)).
- **Payment detection in the fork's own cashier.** Before: a transaction listed twice could be read from the wrong copy, and a cashier screen left open on a deleted wallet could write its orders back. After: an unmined copy wins, otherwise the copy in the highest block, and nothing is written once the wallet is deleted (`1b1cf08b8`, `CashierDetectionAdversarialTest`).

## What ran where

Unit tests: the 1865 of section 6 (one full run at `1765bd6b2`). Emulator: Android emulator, ARM64 system image, testnet build unless marked. Real phone: Redmi Note 12 Pro, 20 Dec 2026 ([docs/DEVICE_TEST.md](docs/DEVICE_TEST.md)); the mainnet runs used a debug-signed mainnet APK built from `0364ec2e5`, tiny amounts, the same person on both ends: they show the cycle works on mainnet, not that anyone else used it.

| Feature | Unit tests | Emulator | Real phone (testnet) | Real phone (mainnet) |
|---|---|---|---|---|
| Wallet basics: onboarding, receive, shielded address | upstream's code | mainnet build: 0.0003 ZEC from Zodl, *Received, Completed* in block 3,696,037, `669486ac3ce4811520bb0dcae9faf82e72fb210e0f7f022aefa409f6d170011c` ([screenshot](docs/img/mainnet-receive.png)) | onboarding, receive with an amount, the shielded address, 0.02 TAZ received `cf9377054b4775b258f09c97b6abac640c05cc8f21a16911bdd98d4f1162225d` ([DEVICE_TEST](docs/DEVICE_TEST.md)) | 0.012 ZEC received [`f45ff9ab…aca76c6`](https://cipherscan.app/tx/f45ff9ab8c56d21d3eeb7df4bf9ed654d8e3fbfc4bad277e7a1751094aca76c6), block 3696623 ([DEVICE_TEST](docs/DEVICE_TEST.md#mainnet-gift-link-20-dec-2026)) |
| Kazakh interface, tenge | `check_translations.py`, `CashierRateSourceTest`, `FallbackFiatRatesTest` | throughout; order #11 paid in Kazakh, block 4763232 ([HOW_WE_TESTED](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)) | Kazakh interface ([DEVICE_TEST](docs/DEVICE_TEST.md)) | not recorded |
| Payment and donation requests, memo journal and its CSV | `ZcashRequestUriTest`, `MemoJournalTest`, `MemoJournalCsvShareTest` | on the fund's testnet transactions ([FORK_README](FORK_README.md#screenshots-android-emulator-debug-build-empty-wallet)); the exported file against its on-screen hash not run ([UW 11](docs/runs/README.md#uw-11-the-exported-files-match-the-hashes-the-app-shows)) | receive with an amount; journal not run | not run |
| Gift link: create, fund, claim | `ClaimLinkTest` (13), `ClaimLinkMachineTest` (10), `GiftLinkTest` (13) | 0.001 TAZ, build of `21e33dd84`: funded `90f9e6…b3411c`, taken by a second wallet `291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2` ([run](docs/runs/README.md#gift-links-create-fund-open-take)) | the form and its confirmed-balance guard; created, funded through Send, claimed [`ee909382…a8e460`](https://testnet.cipherscan.app/tx/ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460), block 4765606 | 0.005 ZEC link created and funded (−0.0052 ZEC with fees; funding txid not recorded), claimed [`263f52b8…c36be2`](https://cipherscan.app/tx/263f52b8c9d90c5fb1f0f7f312ab4d08156407496ac9a88aea91446243c36be2), block 3696678 ([DEVICE_TEST](docs/DEVICE_TEST.md#mainnet-gift-link-20-dec-2026)) |
| Prepaid links of other wallets (ZIP 324 `zgift1…` links, legacy `/payment-links/open#v1=…` links, `zgift1…:<height>` codes) on *Open a gift link* | `OtherWalletLinkTest` (16) | not run | not run | not run |
| *Open a gift link*: take it to a Zcash name (ZNS, mainnet) or a typed shielded address instead of this wallet | `GiftDestinationTest` (6); ZNS lookup: upstream's `ZnsTest` | not run | not run | not run |
| Gift link steps 8 to 10 (reopen, wrong network, take-back) | `ClaimLinkMachineTest` (take-back by the sender) | not run | not run | not run |
| Cashier: sync, rate, order with QR, *Expired*, payments without an order, Z-report export and SHA-256 | 558 tests in `zcashcashier/` | fund's viewing key ([HOW_WE_TESTED](docs/HOW_WE_TESTED.md#emulator-runs-arm-emulator-debug-build)) | not run | not run |
| Cashier: paid orders #7 to #12 | `CashierMatchTest`, `CashierPaidOnlyByNotesTest`, `CashierDetectionAdversarialTest` | six orders, txids in the table at the top; `verifyPayments` `PASS 6/6` ([HOW_WE_TESTED](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)) | not run | not run |
| Pasted link fills amount and memo | `PastedPaymentLinkTest` | order #9, `9ae84df8…`, block 4763123 | not run | not run |
| Refund book (*Refund requested*) | `CashierRefundBookTest`, `CashierRefundTest` | not run | not run | not run |
| Check before handing over: order number or pasted receipt → hand over / not mined / paid in part (with what is still due) / not paid / receipt of another order (unit tests only, not run on a device) | `CashierPickupTest` (12) | not run | not run | not run |
| Talking cashier | `CashierVoiceTest`, `CashierAnnouncerTest` | not heard | not heard | not heard |
| TalkBack, midnight carry-over, all memos in transaction details, Block Date fix | `CashierA11yTest`, `CashierCrossDayPaymentTest`, [UPSTREAM_BUGS](docs/UPSTREAM_BUGS.md) | not run | not run | not run |
| Monthly accounts, coinholder voting, payroll, subscriptions (no screen) | `CashierMonthAccountsTest`, `CoinholderVoteTest`, `PayrollTest`, `SubscriptionTest` | not run | not run | not run |

## What is proven / what is not

Every txid cited in this repository, in one table: [docs/PROOF.md](docs/PROOF.md).

Proven, each by the test or recorded run named:

- [Watch a 30 s recorded payment (testnet, emulator)](docs/video/cashier-e2e.mp4): with the rc4 APK the cashier issued order #10 (150 ₸ = 0.00048715 ZEC), Wallet 1 pasted its link into Send (amount and memo filled) and sent txid `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370`, and the cashier showed *Paid ✓* with the receipt. Cut from three screen recordings, with the switch between wallets left out; no sound.
- Kazakh, end to end: order #11 (500 ₸ = 0.00160844 ZEC, memo `AQ1|dukeni-almaty|G0742JDA|#11 500 KZT`) with the rc4 APK and the app in Қазақша: Wallet 1 pasted the link (*Қою*, *Келесі*, *ZEC жіберу*), amount and memo filled, txid `7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f`, the cashier showed *Төленді ✓* in block 4763232 ([25 s clip](docs/video/cashier-e2e-kk.mp4): the first 9 s are a screen recording, the QR, Confirm and Paid parts are stills from screenshots; [invoice](docs/img/live-k1-invoice-kk.png), [Send filled](docs/img/live-k2-paste-filled-kk.png), [paid](docs/img/live-k4-paid11-kk.png)).
- Underpaid, then the remainder, in Kazakh: order #12 (400 ₸ = 0.00128462 ZEC) was paid half from Wallet 1 (pasted link, amount edited, memo kept); the cashier showed *Кем төленді* and «0,00064231 ZEC жетпейді (≈ 200 ₸). Тауарды әзірге бермеңіз.», its *Қалған сомаға QR* asked exactly the rest with the same memo, and after that payment the order turned *Төленді ✓ · Мерзімнен кейін төленді · Бөліп төленді* (late: the two payments took longer than 12 blocks). Txids `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7` (half) and `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff` (rest), read in the sender's transaction details ([underpaid](docs/img/live-u12-partial-kk.png), [remainder QR](docs/img/live-u12-rest-qr-kk.png), [paid](docs/img/live-u12-paid-kk.png); [HOW_WE_TESTED](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).
- Payment links are read strictly: 127 of the 147 zip321-kit vectors agree, 8 more are refused on purpose, and a link like `amount=1%30` is refused instead of read as 10 ZEC (`Zip321ConformanceTest`, `Zip321StrictTest`; section 6).
- A cashier order is *Paid* only by a received note carrying its memo, at the rate of issue, and only *Paid ✓* once its mined payments reach the invoice (an unmined extra note cannot hold it back); a payment that a reorg removes sends the order back, and a transaction read once mined and once unmined never counts as mined (`CashierPaidOnlyByNotesTest`, `CashierMatchTest`, `CashierDetectionAdversarialTest`).
- An order expires by block height, 12 blocks after issue; moving the phone's clock neither expires nor revives it (`CashierBlockExpiryTest`).
- A swapped QR or an edited link (other address, other amount or memo) is flagged by *Check a payment link*, and an invoice's own link is shown only if it reads back as its order (`CashierLinkCheckTest`, `CashierAdversarialTest`).
- The same day gives the same Z-report bytes and SHA-256, no memo text reaches it, and no cell starts a spreadsheet formula (`CashierZReportTest`).
- The memo journal and the cashier open no network connection, and memo and rate code log only fixed text (`PrivacyRulesTest`).
- Release builds ignore the testnet switch (`./gradlew :app:checkReleaseHasNoTestnetSwitch`).
- Live testnet payments of orders #7 to #9 on the Android emulator (ARM64 system image). With the build installed 19 Dec 14:50 (debug, testnet): order #7 (1 000 ₸ = 0.00323821 ZEC) paid from Unstoppable, txid `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`, turned *Paid ✓* in block 4763011; order #8 (300 ₸ = 0.00097291 ZEC) paid from Zingo, txid `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7`, turned *Paid ✓ · Paid after expiry* with a receipt citing the txid. With the rc4 APK, order #9 (200 ₸ = 0.0006524 ZEC, memo `AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT`) was paid by pasting its link into Send, which filled the amount and the memo: txid `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053`, *Paid ✓* in block 4763123 ([docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).
- On an ARM emulator with the testnet build and the fund's viewing key: sync, the rate, an order issued with its QR, the order turning *Expired*, and the Z-report export with its SHA-256 ([docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#emulator-runs-arm-emulator-debug-build)).

<p align="center"><img src="docs/img/live-u-cashier-invoice-qr.png" width="230" alt="Cashier: order #7, 1,000 ₸ = 0.00323821 ZEC, its QR and invoice code, Waiting"> <img src="docs/img/live-p2-paste-filled.png" width="230" alt="Send ZEC: the pasted link of order #9 filled 0.0006524 ZEC, a testnet address and the memo AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT"> <img src="docs/img/live-p4-paid9.png" width="230" alt="Cashier: orders #9, #8 and #7 Paid ✓ with their blocks; #8 Paid after expiry"><br>QR of order #7 → order #9's link pasted into Send, amount and memo filled → orders #7 to #9 <i>Paid ✓</i> (testnet, emulator).</p>

Not proven:

- The whole cashier payment was checked on the emulator only, not on the real phone ([what ran where](#what-ran-where)). The Z-report rows of the paid orders were not recorded. The talking cashier has not been heard on the emulator or a phone.
- Keep-screen-on, the remainder QR and the bilingual customer display are not covered by tests as drawn on screen: only the text they carry is (`CashierCustomerDisplayTest`, `CashierRemainderTest`); Compose drawing is not unit-tested.
- Of the features added on 19 Dec, these were seen on the emulator with a record in the repository: the receipt, *Paid after expiry*, the pasted-link fill, and in the Kazakh run of order #11 the shift check, the rate source line, the fee hint and the block line ([clip](docs/video/cashier-e2e-kk.mp4)). Tips and the customer display were seen on the rc3 build, but that clip is not in the repository. The remainder QR was seen in order #12; the public address notice was not seen there.
- Addresses inside a link are checked by the Zcash SDK on the Send screen, which the JVM tests do not run (11 zip321-kit vectors whose address is well-formed but invalid: checksum, receivers or network pass the URI parser).

### How to verify our claims (from a clone of `kazakhstan-edition`, JDK 21, Android SDK; section 6)

```
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest   # ZIP-321, cashier, memo journal
./gradlew detekt :architecture-tests:test                                          # privacy rules, Paid only from notes
./gradlew :app:checkReleaseHasNoTestnetSwitch                                      # release builds cannot run testnet
python3 .github/scripts/check_translations.py                                      # every string in all 11 languages (on Windows: py)
```

`scripts/verify-from-clone.sh` does the first two and the translation check from a fresh clone, builds the testnet APK and prints the tests per module and the APK's SHA-256 (a local build's hash differs from rc5's).

## Try the cashier (2 minutes after sync)

1. Download `unstoppable-kazakhstan-rc5-testnet.apk` (160 MB) from [build-weekend-2026-rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5) and check its SHA-256: `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb`.
2. `adb install -r unstoppable-kazakhstan-rc5-testnet.apk` on an ARM phone or emulator with Android 9 or later. It runs on Zcash testnet (a ZCASH TESTNET label is shown) and holds no real funds.
3. *Manage Wallets* > *Watch Wallet* with a testnet viewing key, for example the Ashyq Qor fund's (`infra/fund.ufvk.txt` in the [Ashyq Qor repository](https://github.com/waynescript1-ctrl/ashyq-qor), birthday 4752783). Wait until the wallet is synced.
4. *Balance* > ZEC > *Cashier*. Type the shop name `dukeni-almaty`.
5. Under *Products*, add `Шұбат 1 л` at price `1500` (*Add product*), then tap it: the amount shows `≈ … ZEC`, order #1 gets its QR, and *Show to customer* turns the screen to the buyer.
6. Leave the order unpaid: it shows *Waiting*, then *Expired* 12 blocks later.
7. Paste the order's link into *Check a payment link* with its amount changed: the warning turns red.
8. Pay the QR from another testnet wallet by scanning it or pasting its link into Send: the order turns *Waiting for confirmation*, then *Paid ✓*. This was done on the emulator for orders #7 to #12; #9 to #12 by pasting the link (txids in *What is proven*).

## 1. Team

- Begzat Amangeldi (Wayne), solo; role: developer.

## 2. Project Description

**What problem does it solve?** A Zcash wallet for Kazakhstan has to speak Kazakh, count in tenge, and let a shop or a charity fund match a shielded payment to an order or a campaign without publishing who paid.

**Who is it for?** Shoppers, shops, donors and the auditors of a public fund (the [Ashyq Qor](https://github.com/waynescript1-ctrl/ashyq-qor) fund).

**How does it work?** This fork adds the above to Unstoppable Wallet. It works on top of the wallet's existing Zcash support: the payee issues a ZIP-321 request with a memo, the payer's wallet carries the memo inside the shielded transaction, and a watch-only wallet that holds the payee's viewing key reads the memos back into a journal.

- **Kazakh and tenge.** The whole interface in Kazakh (2009 of 2009 strings at `1765bd6b2`); tenge (KZT, ₸) as base currency, written after the number (`12 461 ₸`), with the National Bank of Kazakhstan rate as the source of the conversion.
- **ZIP-321 request with memo.** Receive > Set Amount on a shielded Zcash address takes an amount (capped at 21 000 000 ZEC), a memo (512-byte counter) and a label and builds a `zcash:` link and QR.
- **AQ1 fund memos.** A "Fund campaign" field builds the memo `AQ1|<campaign>|<donor code>|<note>` with a fresh random donor code (format: [docs/AQ1.md](docs/AQ1.md)). A watch-only Zcash wallet can issue the same requests.
- **Memo journal** of a watch-only Zcash wallet: every memo of every shielded transaction, AQ1 badges (Donation, Vote, Spend, Anchor), search by memo text, txid or the donor code as the receipt writes it, kind filter, totals per campaign with a campaign filter, CSV export with its SHA-256.
- **Cashier with a viewing key** ([docs/CASHIER.md](docs/CASHIER.md)): a shop's cashier phone holds only the shop's viewing key, so it cannot spend. The cashier taps a product from the shop's list (its name goes into the request's label, not the memo) or types an amount in tenge; the phone fixes the ZEC amount at the current rate, numbers the order and shows a ZIP-321 QR whose memo is `AQ1|<shop>|<invoice code>|#<order> <amount> KZT`. Today's orders turn *Paid ✓* (within half a tenge at the rate of issue, by mined payments), *Underpaid*, *Overpaid* or *Expired* (12 blocks after issue, by block height, not the phone's clock); an order paid by a payment not mined yet shows *Waiting for confirmation*, never *Paid*; a second payment, an unconfirmed or late one is marked, and payments that match no order are listed with the reason. The end-of-day Z-report is a CSV (orders, ZEC and tenge at the rate of issue, txids) with its SHA-256. Refunds are partial: for an overpaid order, once mined, the cashier shows the extra amount to copy, and it is sent back by hand from the shop's spending wallet, since the cashier phone cannot spend; the cashier can record the refund with the buyer's address (its ZIP-321 request is copied), after which the order shows *Refund requested* (*Refunded* only once the refund is confirmed mined) and no second refund of it is offered (JVM-tested, not run on a device). Every line, badge and warning the screen can show, with its tests: [docs/CASHIER_SCREEN.md](docs/CASHIER_SCREEN.md).
- **Talking cashier** ([docs/CASHIER.md](docs/CASHIER.md#talking-cashier)): like the payment speakers next to a bank QR in Kazakh shops, the cashier phone says aloud "Төлем қабылданды. Бір мың бес жүз теңге." when an order turns *Paid* and its payment is mined (in Russian or English when the app is in that language or no Kazakh voice is installed); an unmined payment is never announced, since it can still drop out. It says only that and the invoice's tenge amount, never the address, memo, code or txid; it uses Android's offline text-to-speech while the cashier screen is open and stays silent for orders already paid and mined when the screen opened. It says each paid order once, while the cashier screen stays open: an order paid while the voice was starting or another screen was in front is said when the cashier screen is back, if that is within 2 minutes of the payment being mined (later, only the badge shows it), and an order is said again only if its payment dropped out and it was then paid and mined again. Orders paid while the cashier screen is closed are not announced. A switch on the cashier screen turns it off per shop.

## 3. Zcash Integration

**Which Zcash features, tools and SDKs are used, and how they are integrated:**

- **SDK.** The app's Zcash support is upstream's: `zcash-android-sdk` from `horizontalsystems/zodl-android-wallet-sdk`, commit `c611f90700` (`zcashSdk` in [gradle/libs.versions.toml](gradle/libs.versions.toml); branch `hs/nu8-on-8.3.0`, built by JitPack). The fork did not change the SDK version.
- **ZIP-321.** Request links are built and read as ZIP 321 defines them: `amount`, `memo` (unpadded base64url), `label`, `message`, duplicate parameters refused, `req-` parameters, the amount grammar and the supply cap (`ZcashRequestUri`, `AddressUriParser` in `walletkit/.../core/utils/`).
- **Shielded memos.** The memo journal reads all memos of a transaction from the SDK (upstream kept only the first) and parses AQ1 memos (`walletkit-chain-zcash/.../modules/zcashmemojournal/`). Receive addresses of Zcash wallets are unified addresses with the Orchard receiver (`ZcashAdapter`; not tested by this fork); a memo to a transparent address is refused (`ZcashRequestUriTest.memoToTransparentAddressRejected`).
- **AQ1.** `AQ1|campaign|DONORCODE|note` plus the vote, spend and anchor variants of the Ashyq Qor draft, summed up in [docs/AQ1.md](docs/AQ1.md); a spend on milestone n of a proposal (`OUT|P<id>|M<n>|receipt`) shows *Milestone n* in the memo journal, checked against 14 cases taken from the fund's own code (`aq1MilestoneVectors.json`). The parser is checked against the 72 reference vectors and 46 donor-search vectors shared with the fund and the Zingo fork.
- **Testnet.** Debug builds started with `-PzcashTestnet=true` run Zcash on testnet (lightwalletd `testnet.zec.rocks:443`) and show a ZCASH TESTNET label; release builds ignore the switch (`ZcashNetworkSelector`, `./gradlew :app:checkReleaseHasNoTestnetSwitch`).

**What stays private and who can see it** (the template's *What remains private?* and *Who can access what information?*)

Every claim below is listed with the observer it is about and the test that checks it in [docs/THREAT_MODEL.md](docs/THREAT_MODEL.md), which also lists what is not covered by tests and what the fork does not protect.

- A memo travels encrypted inside the shielded transaction. Only the sender and holders of the recipient's viewing key (or spending key) can read it; this is the Zcash SDK's encryption and is not tested by this fork. The Ashyq Qor fund publishes its viewing key on purpose so that anyone can audit it; a shop that keeps its key private keeps its memos private.
- The donor code is 40 random bits from `SecureRandom`, new for every request; it says nothing about the donor. Only the donor (from the receipt) and the key holders can tie a code to a payment (follows from the random code; not testable).
- The memo journal is computed on the phone from the wallet's own data. Nothing is uploaded. The CSV is written to the app cache only when the user taps Export, and leaves the phone only through the Android share sheet the user picks.
- A ZIP-321 link or QR carries the address, amount, memo and label in clear text: whoever sees the QR sees them.
- **Cashier viewing key.** The cashier phone holds the shop's Unified Full Viewing Key and no spending key, so it cannot move money. The viewing key still shows everything of that account: every incoming payment with amount and memo, every outgoing payment (the UFVK includes the outgoing viewing key), and the balance. It does not show who paid (a Zcash property, not tested by this fork). So the cashier account should be one used only to receive shop payments, its spending key kept by the owner on another device, and its viewing key treated as confidential. The cashier's orders stay in the app's private files; the Z-report leaves the phone only through the share sheet. Details: [docs/CASHIER.md](docs/CASHIER.md#security).
- Tenge rate: when KZT is the base currency and the saved rate is older than 12 hours, the app sends one HTTPS GET to `https://nationalbank.kz/rss/get_rates.cfm?fdate=<today>` (only the date as a parameter, a fixed User-Agent instead of Android's, which names the phone model) and reads the USD rate. Prices themselves still come from upstream's price server, requested in USD. The rate is used for display and to price cashier invoices; a transaction always carries the ZEC amount, and a tenge amount typed in Send is converted to ZEC at this rate. A rate loaded more than 3 days ago (every reload since failed, e.g. the phone stayed offline) is not used: prices in ₸ are then missing, the "rate unavailable" note shows under the balance, and the cashier issues no tenge invoice. The cashier refuses a price older than 4 minutes, checked at the moment of issue.
- No new servers: the fork adds no backend of its own. That the National Bank request is the fork's only new network request was checked by reading the diff, not by a test; `PrivacyRulesTest` covers the journal and the cashier.

**Privacy features, each with its code and the test that proves it**

- The cashier phone cannot spend: the cashier opens only on a wallet made from a viewing key, an account that holds the key and its birthday and nothing that can sign ([CashierGate.kt](walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierGate.kt), [Account.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/entities/Account.kt); `CashierCannotSpendTest`).
- The viewing key is not printed when its account is ([Account.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/entities/Account.kt); `CashierCannotSpendTest.theViewingKeyIsNotPrintedWhenTheAccountIs`).
- Invoices, remainder QRs and the shop link go only to a shielded address; every transparent form is refused, a TEX address written in capitals included ([CashierReceiver.kt](walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierReceiver.kt), [CashierShopLink.kt](walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierShopLink.kt), [ZcashRequestUri.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/core/utils/ZcashRequestUri.kt); `CashierShieldedOnlyTest`, `ZcashRequestUriTest.aMemoToATexAddressInCapitalsIsRejectedAsInLowerCase`).
- A memo is never put on a link to a transparent address, and a link that carries one is refused, in any letter case ([ZcashRequestUri.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/core/utils/ZcashRequestUri.kt), [Zip321Parser.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/core/utils/Zip321Parser.kt); `ZcashRequestUriTest.memoToTransparentAddressRejected`, `Zip321EdgeTest`).
- The talking cashier says only that a payment came and its tenge amount: never an address, a memo, what the buyer wrote, the product or the tip ([CashierVoice.kt](walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierVoice.kt); `CashierVoiceTest.theVoiceSaysNothingButPaymentReceivedAndTheTengeAmount`, `CashierVoiceTest.whatTheBuyerWroteTheProductAndTheTipAreNeverSaid`).
- The memo journal and the cashier open no network connection, and their logs are fixed text only: no memo, key or address; files are written only by the export actions, and the app's files are kept out of Android backups ([PrivacyRulesTest.kt](architecture-tests/src/test/kotlin/io/horizontalsystems/architecture/PrivacyRulesTest.kt)).
- The National Bank request carries only the date, with a fixed User-Agent, no cache and no redirect, and is made only for tenge ([FallbackFiatRates.kt](walletkit/src/main/java/io/horizontalsystems/walletkit/core/managers/FallbackFiatRates.kt); `NationalBankRequestTest`).
- A gift link's key is never printed: logs and `toString` show the link with `key=…` ([ClaimLink.kt](walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim/ClaimLink.kt); `ClaimLinkTest.theKeyIsNeverPrinted`).
- The two gift link screens block screenshots and screen recording, as the PIN and backup screens do (`GiftLinkTest.theGiftScreensCannotBeCapturedInAScreenshot`). Not in the rc5 APK (added after it); not checked on a device.

Not a privacy feature of this fork: network privacy (no Tor or Nym of its own) and the memo's encryption, which is the Zcash SDK's.

**Security: payment links that are refused**

A `zcash:` link or QR that does not follow ZIP 321 is refused (`AddressUriResult.WrongUri`) instead of prefilling a different payment than the one the payee asked for:

- **Repeated parameter.** `?amount=1&amount=100` or two `label=` are refused, as in the ZIP 321 example; the wallet does not pick one of them. Tests: `ZcashUriDuplicateParamsTest` (5).
- **Amount outside the ZIP 321 grammar.** Only `1*DIGIT [ "." 1*8DIGIT ]` up to 21 000 000 ZEC is accepted: `1e3`, `0.123456789` (9 decimals), `+1`, `.5`, `5.`, non-ASCII digits such as Arabic-Indic `١`, an empty amount and amounts above the supply are refused. Tests: `ZcashUriAmountTest` (10), `ZcashRequestAmountTest`, `ZcashUriRulesTest`.
- Other links (`bitcoin:` and the rest) keep upstream's behaviour, except that a percent-encoded `&` or `=` inside a value no longer starts a new parameter.

**Upstream bugs fixed by the fork.** [docs/UPSTREAM_BUGS.md](docs/UPSTREAM_BUGS.md) lists 7 bugs in upstream's Zcash code paths. For each one there is a test that fails on upstream code (`214feb1d0`) and passes here, and the link or steps that show it in the app. They are: only the first memo of a transaction kept; amounts outside ZIP 321 and repeated parameters accepted; an encoded `&amount=` inside a value replacing the amount; the link's memo ignored; multi-payment and `req-` links paid in part; and Block Date frozen past the newest checkpoint.

## 4. Installation
**Option A: APK from the release (about a minute).** [build-weekend-2026-rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5) (pre-release, debug-signed, Android 9+, Zcash testnet). File `unstoppable-kazakhstan-rc5-testnet.apk`, built on 20 Dec 2026 from `3e70e99ca` with `-PzcashTestnet=true`, SHA-256 `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb`. The same release has a mainnet build. The earlier [rc4](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4) (`5693d9d41`, SHA-256 `ac8711fc…ee472c1`) is the build the emulator runs above used. Check it with `shasum -a 256 <file>`, install with `adb install -r <file>`, then add a watch wallet from a viewing key (Manage Wallets > Watch Wallet) and open Balance > ZEC > Cashier. rc5 holds the cashier and everything in sections 2 and 3 up to that commit; later commits need a build from source. The older [rc1](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc1) (18 Dec, `0745f2dac`) also has a mainnet APK and no cashier.

**Option B: build from source.**

Prerequisites:

- JDK 21 (the last test run used JDK 21; the modules target Java 17).
- Android SDK with platform 37 (`compileSdk = 37`, `minSdk = 28` in [gradle/libs.versions.toml](gradle/libs.versions.toml)); set `ANDROID_HOME` or `sdk.dir` in `local.properties`.
- Gradle comes with the wrapper (9.6.0); dependencies, the Zcash SDK included, are downloaded by Gradle (Maven Central, Google, JitPack).

```
git clone https://github.com/waynescript1-ctrl/unstoppable-kazakhstan.git
cd unstoppable-kazakhstan            # default branch: kazakhstan-edition
./gradlew :app:assembleBaseDebug     # APK in app/build/outputs/apk/base/debug/
adb install -r app/build/outputs/apk/base/debug/<apk file>
```

**If it does not run:**
- Gradle stops on Java or cannot find the SDK: point `JAVA_HOME` at a JDK 21 and set `ANDROID_HOME` (or `sdk.dir` in `local.properties`); keep the checkout path free of non-ASCII characters.
- No network: add `--offline` to the Gradle commands; it works only once the dependencies are in `~/.gradle` (as in `scripts/verify-from-clone.sh --offline`).
- Memory: [gradle.properties](gradle.properties) asks for an 8 GB heap (`-Xmx8192M`) for Gradle and for the Kotlin daemon; close other heavy programs first.
- Emulator: use an ARM device or ARM emulator (arm64-v8a or armeabi-v7a); the JitPack build of the Zcash SDK ships only ARM ABIs. `maestro/scripts/avd-create.sh` gives its AVD 4096 MB of RAM (`hw.ramSize`). The live payments ran on a testnet build: add `-PzcashTestnet=true` (debug builds only, see the next section).

## 5. Running the Project
- **Mainnet (default).** `./gradlew :app:assembleBaseDebug`. Zcash runs on mainnet; no configuration needed.
- **Testnet (debug builds only).** `./gradlew :app:assembleBaseDebug -PzcashTestnet=true`. Zcash runs on testnet and shows a ZCASH TESTNET label. This is the build for the memo journal demo with the Ashyq Qor fund's public testnet key.
- Release builds are always mainnet. No API keys or `.env` files are needed.

## 6. Testing
```
./gradlew detekt :architecture-tests:test
./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
./gradlew :app:assembleBaseDebug
python3 .github/scripts/check_translations.py   # on Windows: py
```

Expected results (last run 20 Dec 2026, JDK 21):

- `detekt`: no new findings (pre-existing ones are in `config/detekt/baseline.xml`); `BUILD SUCCESSFUL`.
- What ran where, and what never ran: [docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md); each factual sentence of the main docs with its test, txid or limit: [docs/CLAIMS_AUDIT.md](docs/CLAIMS_AUDIT.md).
- Optional, from scratch: `scripts/verify-from-clone.sh [--offline] [--keep] [URL [BRANCH]]` clones the repository (default: this fork, `kazakhstan-edition`) into a new temporary folder, runs the commands above (the APK with `-PzcashTestnet=true`), prints the tests per module and failures from the JUnit XML, the translation line and the APK's SHA-256, and deletes the folder. It needs the JDK, the Android SDK and several GB of disk and RAM; `--offline` only if the Gradle cache already holds the dependencies.
- Unit tests: `:walletkit:testDebugUnitTest` 855, `:walletkit-chain-zcash:testDebugUnitTest` 976, `:architecture-tests:test` 34; 1865 tests, all pass (one full run at `1765bd6b2`). The fork's own test classes are listed in [FORK_README.md](FORK_README.md#tests).
- Fixed on 20 Dec, each with a test and inside the counts above: the refund book is recovered from its temporary file; the refund book refuses fractional and overflowing numbers; the reconciliation counts a mined payment without a block time as the Z-report does.
- `assembleBaseDebug`: `BUILD SUCCESSFUL`, the APK in `app/build/outputs/apk/base/debug/`.
- `check_translations.py`: `2009 strings checked against 10 locales` (English plus 10 translations, 11 languages) and `All strings are translated.` (at `1765bd6b2`)
- ZIP-321 conformance: `Zip321ConformanceTest` (7 tests, counted in the 855 above) runs all 147 vectors of zip321-kit (`walletkit/src/test/resources/zip321-vectors.json`, copied unchanged from the `ideas` branch at `65ff5b623`) through `AddressUriParser`. **127 agree** (accepted with the same address, amount, memo, label and message, or refused). **8 are refused on purpose**: 4 multi-payment links, 2 with `req-asset`, 2 whose memo is not UTF-8 text. **11 invalid only because of the address** (checksum, receivers, network) pass the URI parser; such addresses are checked later on the Send screen by the Zcash SDK, which this JVM test does not run. **1 is a mismatch**: a memo to a `tutest1` address (a draft encoding of a transparent-only Unified Address that the parser does not know as transparent) is accepted by the URI parser. Zcash links are read by `Zip321Parser` from the text as written: no percent escape in the address, a parameter name, `amount` or `memo`; names compared without case; no empty address, `zcash://` or `#`; an address only in base58 or one-case bech32, never Sprout (`zc`, `zt`); canonical memo; strict UTF-8 in `label` and `message` (more cases in `Zip321StrictTest`). One deviation on purpose: the two names Unstoppable's own Receive screen writes into a Zcash amount link, `blockchain_uid=zcash` and `token_uid=native`, are accepted once each with exactly these values and ignored, so links shared from store builds still pay; any other value, and every other name with `_`, is refused. The test lists every vector outside the first group, so any change in the parser's answer to a vector fails it.
- ZIP-321 send side, verified against what a public wallet-compatibility table lists for upstream Unstoppable (the `address` parameter ignored, an empty recipient; multi-payment requests mishandled): in this fork `zcash:?address=<address>&amount=…` fills the recipient and amount as `zcash:<address>?amount=…` does, from a deep link, the scanner and the Send field alike, and a request of several payments (`address.1=…&address.2=…`) is refused whole on all three, never sent in part (`Zip321SendSideTest`).
- Check it yourself:
  - [docs/SCENARIOS.md](docs/SCENARIOS.md) answers the tricky questions about the cashier (paid twice, under/overpaid, expiry, no memo, wrong network, reorg, lying server, leaked viewing key, restart, refunds, broken data), each with its test.
  - `scripts/check-scenarios.sh` runs exactly those tests and prints `N/N scenario tests passed`: `52/52` at `78c42c43e`.
  - `scripts/verify-payments.sh <journal.csv> <ufvk-file> <birthday-height>` checks every order of a cashier journal (a Z-report CSV) against what the shop's viewing key sees on chain and prints `PASS n/n` or `FAIL k/n` ([docs/VERIFY_PAYMENTS.md](docs/VERIFY_PAYMENTS.md)). It needs `zcash-devtool` (Rust) on Linux or WSL and talks to `testnet.zec.rocks:443`. On the live orders #7 to #12 it gave `PASS 6/6`, and `FAIL 3/6` on a copy with three changes (`docs/runs/verify/`). Without devtool, the `verifyPayments` Gradle task in the table at the top reads the saved chain view.
- Manual steps for each feature (what you should see): [FORK_README.md](FORK_README.md#how-to-try-each-feature).

## 7. Project Limitations
**Incomplete features**

- The latest release APK, `build-weekend-2026-rc5`, is built from `3e70e99ca`; later commits (the gift link screenshot block and two gift claim fixes) are only in a build from source. The live cashier payments used the earlier rc4 (`5693d9d41`). The rc1 APK predates the cashier.
- Android only. The iOS Unstoppable Wallet is not covered.
- The cashier (added during the event, 19 Dec) is checked by JVM tests (558 tests in 92 classes under `walletkit-chain-zcash/src/test/.../zcashcashier/`, counted by `@Test`: memo vectors, products, the link check, expiry by block height, the journal read, amounts, the rate's age and the tenge rate's, matching, the day around midnight, Z-report, TalkBack labels, the viewing-key gate, the ledger file and its damage notice, the confirmation rule, the talking cashier's words, language, when it speaks and its queue, tips, the quiet signal's queue, the minimum invoice, the shop link, the shift QR, paid only from received notes, the 10-minute clock check, the remainder of an underpaid order, the two-language customer display, hiding the totals and the adversarial checks of the ledger file, the order counter and the clock). It was run on the emulator with the testnet build and a fund's viewing key (sync, rate, orders issued with their QR, an order turning *Expired*, the list of payments without an order, the Z-report export); paying an order end to end was run on the emulator only (orders #7 to #12); the midnight carry-over and the TalkBack labels were not run on a device or the emulator. The milestone label of the memo journal is checked by unit tests only. The talking cashier has not been heard on a device: its words, language choice and timing are unit-tested, the Android text-to-speech calls are not. Each cashier phone keeps its own orders: two phones of one shop see each other's orders as payments without an order.

**What ran on a real phone and on mainnet, and what did not**

Per feature, with every txid: [What ran where](#what-ran-where). In short: the cashier ran on the emulator (testnet) only, never on a phone or on mainnet; the real phone ran the wallet basics and the gift link, on testnet and on mainnet; the refund book, the talking cashier's speech, TalkBack, the midnight carry-over, the exported file against its on-screen hash, all memos in transaction details, the Block Date fix, redeeming prepaid links of other wallets and claiming to a Zcash name ran on no device; the monthly accounts, coinholder voting, payroll and subscriptions have no screen yet (logic and JVM tests only).

**Known issues**

- Verified on the Android emulator (debug build; screenshots and recordings in [FORK_README.md](FORK_README.md#screenshots-android-emulator-debug-build-empty-wallet)): Kazakh interface, tenge, payment and donation requests, a request from a watch-only wallet, the supply cap, and the memo journal (list, search, kind filter, campaign filter, CSV export and its hash, tap to copy) on the fund's testnet transactions. Covered by unit tests only, not by a recorded emulator run: TalkBack reading, leaving out expired transactions, the check-symbol hint of donor search.
- Fixed after the live run and checked live: a `zcash:` link pasted into the recipient field of Send (the first step of a send) now fills the amount and the memo as a scanned one does; on the emulator it had kept only the address (upstream behaviour). With the rc4 APK, pasting order #9's link filled both and the order turned *Paid ✓* (txid `9ae84df8…`, block 4763123). A link the strict parser refuses still fills nothing (`PastedPaymentLinkTest`). Changing the recipient from the send screen itself still takes only the address of a link.
- The memo journal reads the newest 1000 transactions (`MemoJournal.MAX_ENTRIES`).
- The gift link form compares the amount with the spendable balance only. Right after a receive, funds still waiting for confirmations do not count, and the form shows *More than the balance with the fees* until they confirm.
- Tenge prices depend on the National Bank of Kazakhstan rate; if it cannot be loaded, or the last rate was loaded more than 3 days ago, prices in ₸ are missing, a note under the balance says so and the cashier issues no tenge invoice.
- The testnet switch exists only in debug builds; the published APKs are debug-signed.
- The Zcash SDK build used by upstream ships only ARM ABIs, so x86_64 emulators cannot run the Zcash parts (its `zcash-android-backend` AAR at `c611f90700` holds only `jni/arm64-v8a` and `jni/armeabi-v7a`).
- **Real phone, 20 Dec:** what ran on the Redmi Note 12 Pro, testnet and mainnet: [What ran where](#what-ran-where); steps and screenshots: [docs/DEVICE_TEST.md](docs/DEVICE_TEST.md).
- [docs/UPSTREAM_BUGS.md](docs/UPSTREAM_BUGS.md): every upstream bug listed there is shown by a test that fails on upstream code. The app steps in its last column come from reading the code. On the emulator, only the refused payment links and the memo journal were recorded. Showing all memos in transaction details and the Block Date fix (19 Dec) were not run on a device.

## 8. Demo

- **Video:** [2-minute demo](https://t.me/zcashkz/595/1742)
- **APK:** [build-weekend-2026-rc5](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5) (testnet and mainnet builds, debug-signed); install steps in [4. Installation](#4-installation).
- **Recorded runs:** [30 s cashier payment](docs/video/cashier-e2e.mp4) (testnet, emulator), [Kazakh run](docs/video/cashier-e2e-kk.mp4), [real phone screenshots](docs/DEVICE_TEST.md) (testnet and mainnet gift link).

## Category I: what is asked → where it is

**The eight ideas of the Category I page**, each with where it is in the app or *not done* (full list with proofs: [docs/EVENT_PAGE_CHECK.md](docs/EVENT_PAGE_CHECK.md)):

| Idea | Status | Where |
|---|---|---|
| Business accounting from a viewing key | Partly | Memo journal CSV and its SHA-256, the cashier's daily Z-report (on screen); monthly shop accounts for 1C/Excel are logic and JVM tests only (`CashierMonthAccountsTest`) |
| Payment reconciliation | Done | Each payment matched to its order by memo on the cashier screen; `verifyPayments` checks the journal against the chain, `PASS 6/6` on orders #7 to #12 ([docs/VERIFY_PAYMENTS.md](docs/VERIFY_PAYMENTS.md)) |
| Refund management | Partly | Refund book on the cashier screen (*Refund requested*); JVM-tested, not run on a device |
| Payroll | Partly | ZIP 321 payroll requests in ₸ paid in ZEC; logic and JVM tests only, no screen (`PayrollTest`) |
| Merchant checkout for businesses in Kazakhstan | Done | Cashier: ₸ amount → ZIP-321 QR → *Paid ✓*; six testnet orders paid on the emulator; not run on the phone |
| Treasury management (FROST) | Not done | — |
| Subscription management | Partly | Recurring invoices with Due/Lapsed status from memos; logic and JVM tests only, no screen (`SubscriptionTest`) |
| Merchant discovery | Not done | The shop link is a QR for a sign, not a directory of shops |

**Upstream status.** The cashier, the gift links and everything above live in this fork only; they have not been offered to the official Unstoppable app. What went upstream are the ZIP 321 changes, as PRs [#10080](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10080) and [#10081](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10081). Redeeming prepaid links of other wallets was offered as PR [#10084](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10084).

**The cashier, step by step:**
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
| Half-year tax draft, form 910.00 | Cashier: *Half-year draft of form 910.00* under the day's summary → `form-910-draft-<shop>-<year>-H<n>.csv` and a short text: income in ₸ from each day's Z-report figures at that day's rate, refunds taken off, tax at a rate that is a parameter (`ratePercent`, default 3 %: 1.5 % IPN + 1.5 % social tax; the screen uses the default, and the 2026 Tax Code may set 4 %, so the accountant checks the rate), marked DRAFT for the accountant. It covers only about the last 35 days, the days the cashier still keeps (`CashierLedger.KEEP_SECONDS`), not a whole half-year, and says which days it counted | `CashierTaxDraft.kt` (uses `CashierDay.book`, `CashierZReport.summary`, `CashierMonthCsv`) | `CashierTaxDraftTest`; unit-tested; not filed with the tax authority |
| The cashier cannot spend | only a wallet made from a viewing key has the Cashier entry | `CashierGate.kt` | `CashierCannotSpendTest` |
| Who learns what | each party (servers, the shop's phone, the customer, anyone who sees the QR or the receipt): [docs/WHO_LEARNS_WHAT.md](docs/WHO_LEARNS_WHAT.md) | `CashierReceipt.kt`, `CashierInvoice.kt`, `FallbackFiatRates.kt` (walletkit) | `CashierReceiptPrivacyTest`, `NationalBankRequestTest`, `CashierA11yTest` |

What ran: the JVM tests above, and on the emulator with the testnet build and the Ashyq Qor fund's viewing key (19 Dec 2026): sync, the rate, orders issued with their QR, an order turning *Expired*, the list of payments without an order, and the Z-report export with its SHA-256. The six live paid orders #7 to #12, with txids and blocks, are in [What is proven](#what-is-proven--what-is-not) and [docs/HOW_WE_TESTED.md](docs/HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026). The Z-report rows of these orders were not recorded. Block-height expiry and the link check are covered by unit tests only.

**Next to other category I projects** ([docs/COMPARISON.md](docs/COMPARISON.md)): this fork runs in the wallet on the shop's phone without the spending key, with the National Bank ₸ rate and its date, expiry by block height, a Z-report, a Kazakh interface (order #11 paid with the app in Kazakh), six live testnet orders with txids and the zip321-kit vectors; for ZecWaiter (AI café waiter), ZecDesk (HTTP 402 API) and Prepaid Links (prepaid links, upstream PR #10082) the table repeats only their own claims, not checked by us. Each idea, resource and criterion of the event pages for Category I and the Unstoppable challenge, with a verdict and its proof: [docs/EVENT_PAGE_CHECK.md](docs/EVENT_PAGE_CHECK.md).

## Part of a pipeline
This fork is one of five separate projects by the same author, each submitted on its own, that follow one gift (Aigerim from Pavlodar helps an animal shelter) in the order of the steps listed in this section: the link is checked (1), she pays in tenge and the shop or fund sees *Paid* only once the payment is mined (2, this fork), the shelter's name leads to its address (3), her gift stays hidden while the fund's books stay open (4), and reports are sealed in Zcash (5). Only step 2 is in this repository; what the other projects do is not checked here.

What this fork does today, step by step:
- **Step 2.** The cashier with a viewing key turns a tenge amount into a ZIP-321 invoice at a fixed rate, and an order shows *Paid ✓* only once every payment for it is mined. Checked by JVM tests (see *Category I* above). It ran on an Android emulator with the testnet build: six invoices were paid on testnet and turned *Paid ✓* (orders #7 to #12). The path donation paid from this wallet (the fund's QR scanned from the gallery, its 0.002 TAZ and memo filled in, txid `37dad241…`) is described [at the top](#check-it-in-5-minutes-no-phone-needed).
- **Step 1.** The wallet refuses `zcash:` links that break ZIP 321 (see *Security* above), and the cashier shows a QR only when its link reads back as the order (`CashierLinkCheckTest`). The same links can be checked with zip321-kit.
- **Step 4.** Set Amount builds AQ1 donation memos with a donor code, and the memo journal of a watch-only wallet reads the fund's payments by its public viewing key. This ran on the emulator with the fund's testnet transactions.
- **The fund's AI brief** can be paid from this wallet by a ZIP-321 link whose memo starts with `AQ1 BRF`. The wallet passes the memo through unchanged (`ZcashPaymentUriTest.fundBriefPaymentLink_keepsItsMemoWhole`) and does not read it as a donation.
- Steps 3 and 5 are not in this fork.

The projects share formats, not code: the AQ1 memo shape and its 72 reference vectors (`aq1MemoVectors.json`, generated from the fund's parser and checked here by `Aq1ReferenceVectorsTest`), and ZIP-321.

## Before and during the event
The event started on Saturday 19 Dec 2026 at 11:00 UTC+5 (06:00 UTC). Dates below are commit dates in UTC, from `git log`.

- **Before:** the fork's work began on 17 Dec 2026 (first commit 16:18 UTC) on top of upstream `develop` at `214feb1d0` (later upstream commits up to `7427c0698` were not merged). The last commit before the boundary is `cb3fe950bcbdbf17b5e863d15390ac0ccd81a39e` (19 Dec 04:34 UTC, "Pin count and SHA-256 of shared vector files"). `7427c0698..cb3fe950b` holds 182 commits (176 plus 6 merges): 28 by "Wayne" and 154 by "Wayne (laptop)", the same author on a second computer.
  - 17 Dec: ZIP-321 reading and building with memo and label, tenge with the National Bank rate, the Set Amount memo and label fields, Kazakh in the language list and the first Kazakh strings.
  - 18 Dec: all memos of a transaction, the AQ1 parser and the memo journal, the debug testnet switch, stricter ZIP-321 rules, the kind filter, direction rule, CSV export and its SHA-256, the campaign filter, AQ1 donation memos, requests from a watch-only wallet, the supply-cap check on Confirm, the tenge sign after the number, the full Kazakh translation, emulator screenshots and recordings.
  - 19 Dec before 06:00 UTC: TalkBack labels, leaving out expired transactions, donor-code search as the receipt writes it, shared vector checks, test counts.
- **During:** every commit after `cb3fe950b` (`git log cb3fe950b..kazakhstan-edition`). The first one is this README, rewritten to the buildz.cash template. So all features listed above existed before the event except the cashier with a viewing key, built during the event on 19 Dec; the event work is in the commits after `cb3fe950b`.

## Upstream contributions
Two changes were offered back to Unstoppable Wallet as pull requests [#10080](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10080) (read ZIP-321 memo, label and message, with the `amount=1%30` fix) and [#10081](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10081) (remove the unused Zcash memo decoder); both open on 19 Dec 2026, no maintainer review yet. A third, [#10084](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10084) (redeem ZIP 324 gift links made by other Zcash wallets), was opened on 20 Dec 2026 and is open. Status and details: [docs/UPSTREAM_BUGS.md](docs/UPSTREAM_BUGS.md#pull-requests-to-upstream).

## Challenge items: status
Submitted to the **Unstoppable Open-Source Challenge**, category **I Payments**; one of five separate projects by the same author (see Part of a pipeline), each submitted on its own. Each item of the challenge page, with its proof; the full list is [docs/EVENT_PAGE_CHECK.md](docs/EVENT_PAGE_CHECK.md).

| Item | Status | Why |
|---|---|---|
| Own wallet (fork, brand, features) | Done | A fork of Unstoppable Wallet Android with its own build (*4. Installation*). |
| Merchant payments and invoices | Done | The cashier issues an invoice per order in ₸; six testnet orders paid, with txids (`CashierAmountTest`, `CashierMatchTest`). |
| ZIP-321 requests with a memo | Done | A link and QR shown only when they read back as the order (`Zip321ConformanceTest`, `CashierLinkCheckTest`). |
| Memos | Done | An order memo per invoice and a memo journal for a viewing-key wallet (`MemoJournalTest`). |
| Kazakh interface and tenge | Done | Every string in Kazakh; ₸ at the National Bank rate (`CashierRateSourceTest`); order #11 paid with the app in Kazakh. |
| Privacy features | Partly | The cashier holds no spending key (`CashierCannotSpendTest`), links go only to shielded addresses (`CashierShieldedOnlyTest`), the voice and the logs never name an address or memo (`CashierVoiceTest`, `PrivacyRulesTest`); list with code in *What stays private*. No network privacy of the fork's own. |
| Universal claim links | Yes on testnet and mainnet (testnet: emulator and a real phone; mainnet: one run on a real phone; take-back and reopen not run) | Link format, key and one-time state machine, plus the two screens. ZIP 324-style link (`https://pay.withzcash.com:65536/v1#amount=…&desc=…&key=zkey1…`): create, strict parse, key never printed (`ClaimLinkTest`, 13 tests; `ClaimLinkMachineTest`, 10). Screens *Gift link* (amount, message → link, QR, share, fund through Send) and *Open a gift link* (paste or deep link → check → take to my wallet), from the ZEC balance page, translated into every app language (`GiftLinkTest`, 13; 36 claim tests in all). Runs on the emulator and the phone, testnet and mainnet, with txids: [What ran where](#what-ran-where); the key is a ZIP 32 seed, not the draft's unfinished note derivation, so links open only in this fork ([docs/CLAIM_LINKS.md](docs/CLAIM_LINKS.md)). |
| Prepaid links made by other wallets | Partly (code and unit tests only; not run on a device) | *Open a gift link* also reads a ZIP 324 link of another wallet (`https://<host>/#v=1&key=zgift1…&height=…`), a legacy payment link (`/payment-links/open#v1=…`, `v2=`, `v3=`) and a `zgift1…:<height>` code, from a paste, a scan or a deep link. The `zgift` key's Bech32m checksum and length are checked before any wallet is opened; the key is never printed (`OtherWalletLink.kt`, `OtherWalletLinkTest`, 16 tests). Checking and taking go through the Zcash SDK's own `GiftCard.parse` and `GiftCardRedeemer`, which open the link's wallet from its birthday and sweep it to this wallet's shielded address (`OtherWalletRedeemer.kt`); that path compiles but has not run on a phone or the emulator, and no link of another wallet has been redeemed yet. Offered upstream on its own, without the fork's gift screen, as PR [#10084](https://github.com/horizontalsystems/unstoppable-wallet-android/pull/10084) (open, 20 Dec 2026; `GiftCardLinkTest`, 14 tests, pass on upstream `develop` 7427c0698). |
| Claim to a Zcash name | Partly (code and unit tests only; not run on a device) | *Open a gift link* has an optional *Send to* field: empty takes the gift to this wallet as before; a Zcash name (`alice.zec`) is resolved with the app's ZNS resolver when *Take* is tapped, and a typed address must be a shielded address of the network; transparent addresses, names on testnet and names that lead to no shielded address are refused (`GiftDestinations` in `GiftLink.kt`, `GiftDestinationTest`, 6 tests). Works for this fork's links and for links of other wallets. Not run on a phone or the emulator. |
| Pickup check at the counter | Partly (unit tests only, not run on a device) | *Check before handing over* on the cashier screen: the cashier types the order number the buyer names, or pastes the receipt this phone gave, and sees *Hand over* only for an order paid in full by mined payments; an order paid in parts shows what is still due in ZEC and ₸, a payment not mined yet says wait, and a receipt whose transaction is not a payment of that order is refused (`CashierPickup.kt`, `ZcashCashierPickup.kt`, `CashierPickupTest`, 12 tests). It does not remember which orders were already handed over. |
| Coinholder voting | Partly (code and JVM tests; on-device run pending) | Ballot memo `ZV1\|poll\|option\|voter tag`, tally weighted by the shielded balance at a snapshot height read with each voter's viewing key, first ballot stands, a note counts once (`CoinholderVoteTest`, 11 tests). Weaker privacy than the Vizor/Zodl voting chain: the counter sees each voter's balance; a ballot costs a fee. No screen, not run on a device ([docs/COINHOLDER_VOTING.md](docs/COINHOLDER_VOTING.md)). |
| Payroll and subscriptions (category I ideas) | Partly (code and JVM tests; on-device run pending) | Payroll in ₸ paid in ZEC: a ZIP 321 multi-payment request plus one single link per person, since some wallets mishandle multi-payment links; recurring invoices with month-end anchoring and Due/Lapsed status from memos (`PayrollTest`, `SubscriptionTest`, 8 tests). No screen ([docs/COINHOLDER_VOTING.md](docs/COINHOLDER_VOTING.md#payroll-and-subscriptions-same-branch)). |

## Existing work and AI assistance
**What existed before (not ours)**

- Unstoppable Wallet Android by Horizontal Systems: the whole wallet, its Zcash support included, from upstream `develop` (see *Before and during the event* and License and credits).
- The Zcash Android SDK as upstream uses it: Horizontal Systems' build of the Zodl wallet SDK at `c611f90700` (`gradle/libs.versions.toml`), which does the shielded sync, decryption and sending.
- The 147 ZIP-321 test vectors in `walletkit/src/test/resources/zip321-vectors.json`, copied unchanged from zip321-kit (a separate project by the same author, `ideas` branch at `65ff5b623`).

**What we built**

Every commit on this branch after the upstream base: the cashier, the tenge rate, strict ZIP-321 reading and building, the memo journal, the Kazakh translation, and the gift links, coinholder voting, payroll, refund book and `verifyPayments`, built on a second computer and merged here. The diff: [compare `7427c0698...kazakhstan-edition`](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/compare/7427c0698...kazakhstan-edition).

**AI tools and what for**

- Claude Code (Anthropic): code, tests and documentation. Each of the fork's 680 non-merge commits up to `b36b986d7` carries a `Co-Authored-By: Claude` line (`git log --no-merges 7427c0698..b36b986d7`). Commits made from the second computer are signed "Wayne (laptop)".
- ElevenLabs, through vidIQ: the voice-over of the video (its end card says so, [VIDEO_SCRIPT.md](VIDEO_SCRIPT.md)).

**What a person did**

The project's single author chose the scope and the order of work, merged the branches of both computers and decided what was published. The repository does not record which lines a person read, so treat each claim as backed only by the test, txid or file named for it ([docs/CLAIMS_AUDIT.md](docs/CLAIMS_AUDIT.md)).

## License and credits
Unstoppable Wallet is by [Horizontal Systems](https://github.com/horizontalsystems/unstoppable-wallet-android), under the MIT License ([LICENSE](LICENSE)). Our changes are under the same MIT License. Our changes only: [compare `7427c0698...kazakhstan-edition`](https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/compare/7427c0698...kazakhstan-edition). The upstream README: [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md).
