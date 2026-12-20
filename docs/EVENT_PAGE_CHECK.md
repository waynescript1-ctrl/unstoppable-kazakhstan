# Event page check: Category I Payments and the Unstoppable challenge

Each idea, resource and criterion listed on the event pages for Category I (Payments) and the
Unstoppable challenge, with this fork's verdict: *Done*, *Partly*, *Not done* or *Not
applicable*. The proof is a test class, a screenshot, a txid or a document of this repository;
*Why* says in one line what the verdict rests on. *Not done* means not built here, and nothing
more.

## Category I Payments: ideas

| Item | Verdict | Proof | Why |
|---|---|---|---|
| Business accounting from a viewing key (income, expenses, balance) | Partly | memo journal CSV with its SHA-256 ([`MemoJournalCsvTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashmemojournal/MemoJournalCsvTest.kt), [`MemoJournalExportTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashmemojournal/MemoJournalExportTest.kt)); daily Z-report ([`CashierZReportTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierZReportTest.kt)); shift reconciliation ([`CashierReconcileTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierReconcileTest.kt)); monthly report: in, out and balance change ([`MemoJournalMonthTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashmemojournal/MemoJournalMonthTest.kt)); shop monthly accounts: sales, refunds and refund fees in ZEC and tenge, CSV for 1C and Excel ([`CashierMonthAccountsTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierMonthAccountsTest.kt)) | Income, expenses and the balance change of a month are in ZEC; tenge only for incoming payments of the shop's own cashier invoices, at their rate of issue ([`MemoJournalMonthKztTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashmemojournal/MemoJournalMonthKztTest.kt)): the app keeps no tenge rate for past dates. The shop accounts (each sale and refund at its order's dated rate of issue, ZIP-317 fees of refunds, `;` and decimal comma, BOM) are logic and JVM tests only, not exported from a screen yet. No cost basis or tax report. |
| Payment reconciliation | Done | [`CashierMatchTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierMatchTest.kt), [`CashierPaidOnlyByNotesTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierPaidOnlyByNotesTest.kt), [`CashierReconcileTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierReconcileTest.kt); live orders #7 to #12 with txids ([HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)) | Each payment is matched to its order by its memo; the day's paid orders are checked against the day's payments. |
| Refund management | Partly | [`CashierRefundBookTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierRefundBookTest.kt), [`CashierRefundTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierRefundTest.kt); [CASHIER.md](CASHIER.md#customer-display-fee-and-refunds) | A refund by receipt is a ZIP-321 request to the buyer's address (typed, their link, or a reply address in their memo) with a memo naming the order and its txid; partial refunds; status requested, sent (txid), confirmed (mined, with its fee); never more than the mined payments, one txid never two refunds. Sent by hand from the shop's spending wallet, since the cashier phone cannot spend. The refund book is on the cashier screen (record a refund of an overpaid order's extra; the order then shows *Refund requested*); JVM-tested, not run on a device. |
| Payroll (tenge to ZEC) | Partly | [COINHOLDER_VOTING.md](COINHOLDER_VOTING.md#payroll-and-subscriptions-same-branch), `PayrollTest` | Payroll in ₸ paid in ZEC: a ZIP 321 multi-payment request plus one single link per person. Logic and JVM tests only; no screen. |
| Merchant checkout for businesses in Kazakhstan | Done | [`CashierAmountTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierAmountTest.kt), [`CashierLinkCheckTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierLinkCheckTest.kt), [`CashierRateSourceTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierRateSourceTest.kt); live orders ([HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026), [live-p5-paid10.png](img/live-p5-paid10.png)) | A cashier inside the wallet: an amount in tenge, a ZIP-321 QR, *Paid ✓* once mined. |
| Treasury management (FROST) | Not done |  | Not built in this wallet. |
| Subscription management | Partly | [COINHOLDER_VOTING.md](COINHOLDER_VOTING.md#payroll-and-subscriptions-same-branch), `SubscriptionTest` | Recurring invoices with month-end anchoring and Due/Lapsed status read from memos. Logic and JVM tests only; no screen. |
| Merchant discovery | Not done |  | Not built. The shop link is a QR for a sign or social media, not a directory of shops. |

## Category I Payments: resources

| Item | Verdict | Proof | Why |
|---|---|---|---|
| CipherPay | Done (compared) | [COMPARISON.md](COMPARISON.md#merchant-and-accounting-tools-built-on-viewing-keys) | What its README states, next to what this fork has and lacks; we did not run it. |
| ZecLedger (viewing-key accounting) | Done (compared) | [COMPARISON.md](COMPARISON.md#merchant-and-accounting-tools-built-on-viewing-keys) | As above; the memo journal's monthly report is the nearest feature here. |
| BTCPay Server Zcash plugin | Done (compared) | [COMPARISON.md](COMPARISON.md#merchant-and-accounting-tools-built-on-viewing-keys) | As above. |
| ZEC Invoice (another Zcash invoice project) | Done (compared) | [COMPARISON.md](COMPARISON.md#merchant-and-accounting-tools-built-on-viewing-keys) | What its README states, next to what this fork has and lacks; we did not run it. |
| librustzcash | Not applicable | README section 3 (*SDK*) | Used only inside the Zcash Android SDK, not directly. |
| ZingoLib | Partly | order #8 paid from Zingo, txid `7001c619…` ([HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)) | A payment between two wallets on testnet, not an integration of ZingoLib. |
| Zcash wallet SDK (Kotlin) | Done | README section 3 (*SDK*): `zcash-android-sdk`, pinned in `gradle/libs.versions.toml` | Upstream's Zcash support, which every feature of the fork uses. |
| ZIP-321 | Done | [`Zip321ConformanceTest`](../walletkit/src/test/java/io/horizontalsystems/walletkit/core/utils/Zip321ConformanceTest.kt), [`Zip321StrictTest`](../walletkit/src/test/java/io/horizontalsystems/walletkit/core/utils/Zip321StrictTest.kt); [ZIP321_MUST.md](ZIP321_MUST.md) | Invoices are ZIP-321 links; the wallet's parser refuses what a MUST forbids. |
| Zcash testnet | Done | [HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) | Orders #7 to #12 paid on testnet, with txids. |
| Forum thread *Viewing Keys for Business Accounting* | Partly | [CASHIER.md](CASHIER.md) | Named by title and topic number, without a link; we did not read it. |
| Ecosystem discussion thread | Not applicable |  | Questions for grant candidates, not a feature. |
| Konclave | Not applicable |  | Treasury is not part of this wallet. |

## Unstoppable challenge

| Item | Verdict | Proof | Why |
|---|---|---|---|
| Build your own wallet (fork, brand, features) | Done | README *4. Installation*: release `build-weekend-2026-rc5` (from `3e70e99ca`) and the APKs' SHA-256 | A fork of Unstoppable Wallet Android with its own build and features. |
| Universal claim links (Zillions, Vizor, Zodl) | Done on testnet and mainnet (take-back and reopen not run) | [CLAIM_LINKS.md](CLAIM_LINKS.md), `ClaimLinkTest`, `ClaimLinkMachineTest`, `GiftLinkTest` | ZIP 324-style link, key handling and state machine in code with JVM tests; two screens (*Gift link*, *Open a gift link*) wired to Send and the Zcash SDK; one link created, funded (`90f9e6…b3411c`) and taken (`291c6f2f…b558c2`) on the emulator on testnet on 20 Dec 2026 ([run](runs/README.md#gift-links-create-fund-open-take)); on a real phone (Redmi Note 12 Pro, 20 Dec 2026) a link was created, funded and claimed on testnet (`ee909382…a8e460`) and on mainnet (0.005 ZEC, claim [`263f52b8…c36be2`](https://cipherscan.app/tx/263f52b8c9d90c5fb1f0f7f312ab4d08156407496ac9a88aea91446243c36be2), [DEVICE_TEST.md](DEVICE_TEST.md#mainnet-gift-link-20-dec-2026)); the links open only in this fork (the key is a ZIP 32 seed, not the draft's note derivation); take-back and reopen not run; other wallets' links not checked. |
| Merchant payments (accept ZEC, invoices) | Done in this fork | [CASHIER.md](CASHIER.md), [CASHIER_SCREEN.md](CASHIER_SCREEN.md) | See *Merchant checkout* above. The cashier is in this fork only; it has not been offered to the official app. Upstream got only the ZIP 321 changes, PRs #10080 and #10081. |
| Privacy features | Partly | [WHO_LEARNS_WHAT.md](WHO_LEARNS_WHAT.md), [THREAT_MODEL.md](THREAT_MODEL.md), [`CashierCannotSpendTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierCannotSpendTest.kt), [`PrivacyRulesTest`](../architecture-tests/src/test/kotlin/io/horizontalsystems/architecture/PrivacyRulesTest.kt), [`CashierNetworkSurfaceTest`](../architecture-tests/src/test/kotlin/io/horizontalsystems/architecture/CashierNetworkSurfaceTest.kt) | The cashier holds no spending key and its code names no host; the fork adds no network privacy of its own (upstream's Tor setting applies, as THREAT_MODEL says). |
| Wallet for Kazakhstan (Kazakh, tenge, payments) | Done | every string has a Kazakh translation (`.github/scripts/check_translations.py`); [`CashierRateSourceTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierRateSourceTest.kt); order #11 paid with the app in Kazakh ([live-k4-paid11-kk.png](img/live-k4-paid11-kk.png)) | Kazakh interface, tenge prices at the National Bank rate, a live payment with the app in Kazakh. |
| Coinholder voting (snapshot-weighted, no locking) | Partly | [COINHOLDER_VOTING.md](COINHOLDER_VOTING.md), `CoinholderVoteTest` | Memo ballots tallied by snapshot balance from viewing keys, in code with JVM tests; the counter sees balances (no ZK proof), a ballot costs a fee; no screen, not run on a device. |
| Resource: Unstoppable Android | Done | this repository | The fork's base. |
| Resource: Unstoppable iOS | Not applicable | README *7. Project Limitations* | Android only. |
| Resource: developer guides (AGENTS.md) | Done | `.github/scripts/check_translations.py`, `config/detekt/detekt.yml`, `architecture-tests` | New strings come in every locale; Detekt and the architecture tests run before a merge. |
| Resource: wallet SDKs | Done | *Zcash wallet SDK* above |  |
| Resource: ZIP-321 | Done | *ZIP-321* above |  |
| Resource: claim-link implementations | Partly | [CLAIM_LINKS.md](CLAIM_LINKS.md) | Our gift links follow the ZIP 324 draft's link format; links of Zillions, Vizor or Zodl were not opened here. |
| Resource: voting references (Vizor, Zodl Voting) | Partly | [COINHOLDER_VOTING.md](COINHOLDER_VOTING.md) | Read for the design; our memo ballots are weaker in privacy than their voting chain (the counter sees balances). |
| Resource: testnet | Done | *Zcash testnet* above |  |

## Criteria and submission template

| Item | Verdict | Proof | Why |
|---|---|---|---|
| Functionality | Done | [HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026), [30 s recording](video/cashier-e2e.mp4), [DEVICE_TEST.md](DEVICE_TEST.md) | Six cashier orders paid live on testnet on an Android emulator; on a real phone (Redmi Note 12 Pro) the wallet basics and the gift link ran on testnet and mainnet; the cashier itself was not run on the phone. |
| Use of Zcash | Done | [`Zip321ConformanceTest`](../walletkit/src/test/java/io/horizontalsystems/walletkit/core/utils/Zip321ConformanceTest.kt), [`CashierPaidOnlyByNotesTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierPaidOnlyByNotesTest.kt), [`CashierCannotSpendTest`](../walletkit-chain-zcash/src/test/java/io/horizontalsystems/walletkit/modules/zcashcashier/CashierCannotSpendTest.kt) | ZIP-321 requests, shielded memos, a cashier made from a viewing key, testnet. |
| Usefulness and creativity | Done | [SHOP_GUIDE.md](SHOP_GUIDE.md), [CASHIER.md](CASHIER.md#talking-cashier) | A shop cashier in tenge with a Z-report and a talking cashier (the voice not yet heard on a device). |
| Privacy and security | Done | [THREAT_MODEL.md](THREAT_MODEL.md), [CLAIMS_AUDIT.md](CLAIMS_AUDIT.md) | Every privacy claim names its test or says it has none. |
| Code and documentation | Done | README *6. Testing*, `scripts/verify-from-clone.sh` | JVM tests per module and a script that checks a fresh clone. |
| Template sections 1 to 8 | Done | README *1. Team* to *8. Demo* | The video link in *8. Demo* is added once the video is published. |
| Before and during the event, AI use, license | Done | README *Before and during the event*, *Existing work and AI assistance*, *License and credits* |  |
| Video of at most 3 minutes | Partly | [30 s](video/cashier-e2e.mp4) and [25 s](video/cashier-e2e-kk.mp4) clips | Two short clips without sound; the full video is not in the repository. |
| GitHub link and commit hash | Not applicable here |  | Given in the submission form, not in this repository. |
