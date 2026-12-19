# Claims audit

Every factual sentence of five documents, with where it is shown and how far that goes. Each document was split into bullets, table rows and paragraphs; headings, navigation, install steps and advice are left out. Line numbers are those of the commit that added or last changed this file. A claim is cut after about 170 characters; the line number leads to the whole sentence.

Status:

- **proven by test**: a JVM test of this repository checks the claim (named under *Where shown*). How a screen draws it (Compose) is not unit-tested anywhere in the fork.
- **proven live**: seen on the ARM emulator with a debug or the rc4 build: a testnet txid, a screenshot or a recording in the repository.
- **checked by command**: a fact about the repository or a build, checked with the command or file named (`git log`, `gh pr view`, the JUnit XML of the full run, `check_translations.py`, a release page).
- **states a limit**: the sentence itself says what is not proven or not done.
- **stated only; the doc says so**: no test or run of ours shows it (the Zcash protocol or SDK, the code as read, another project), and the sentence says that.

No sentence is left as plain "stated only": each one found was rewritten to say what is not proven, or removed (list below).

| Document | proven by test | proven live | checked by command | states a limit | stated only; the doc says so | All |
|---|---|---|---|---|---|---|
| README.md | 44 | 17 | 29 | 14 | 5 | 109 |
| FORK_README.md | 143 | 57 | 17 | 0 | 0 | 217 |
| docs/CASHIER.md | 102 | 0 | 0 | 8 | 13 | 123 |
| docs/HOW_WE_TESTED.md | 2 | 12 | 4 | 5 | 0 | 23 |
| docs/COMPARISON.md | 29 | 4 | 1 | 8 | 1 | 43 |
| All | 320 | 90 | 51 | 35 | 19 | 515 |

## Changed in this audit (50)

- README: the memo is encrypted on chain by the Zcash SDK (not tested by this fork), and the payment link or QR shows it in clear text; links WHO_LEARNS_WHAT.md.
- README: *cannot spend* now cites `CashierCannotSpendTest`.
- README: the Orchard receive address is marked as not tested; the memo-to-transparent refusal cites `ZcashRequestUriTest.memoToTransparentAddressRejected`.
- README: memo encryption (privacy bullet) is marked as the SDK's, not tested.
- README: *only the donor and key holders can tie a code* is marked as not testable.
- README: *does not show who paid* is marked as a Zcash property, not tested.
- README: *no new servers* says the only-new-request part was checked by reading the diff; `PrivacyRulesTest` covers the journal and cashier.
- README: *What ran* names orders #9 and #10 paid by a pasted link.
- README: step 2 said two invoices (#7, #8); now five (#7 to #11).
- README: limits said end-to-end payment did not run on a device; it ran on the emulator (#7 to #11), the midnight carry-over and TalkBack did not.
- README: the ARM-only SDK line names the AAR and its two `jni/` folders.
- README: the seven-step pipeline list (other projects' claims, two of them not among the five projects) became one paragraph saying they are not checked here (removed).
- README: *Step 7* relabelled *The fund's AI brief*; *Steps 3, 5 and 6* became *Steps 3 and 5* to match the five projects.
- README: one Category I table row, *Who learns what*, links docs/WHO_LEARNS_WHAT.md.
- FORK_README: 48 dp touch targets are Compose's minimum, not a test.
- FORK_README: the rate retry delays cite `MarketKitWrapper.RATE_RETRY_DELAYS_MS` and say they are not tested; the 12 hours cite `FallbackFiatRatesTest`.
- FORK_README: the Orchard receive address is marked as not tested; Sapling deposits cite `ZcashSaplingDepositTest`.
- CASHIER: two phones *cannot collide* became *unlikely* (about 1 in 10^12 per pair), one phone never reuses a code (`CashierLedgerTest`).
- CASHIER: *codes never collide in practice* became *unlikely but not excluded*.
- CASHIER: *does not reveal who paid* is marked as a Zcash property, not tested.
- CASHIER: *What the customer sees* says the link's memo is readable base64url, encrypted only on chain, and links WHO_LEARNS_WHAT.md.
- CASHIER: *the lines block nothing* is marked as read from the code.
- CASHIER: the receipt's share sheet, QR drawing and *nothing is saved* are marked as read from the code; the text cites `CashierReceiptPrivacyTest`.
- CASHIER: the voice switch default (on) is marked as read from the code.
- CASHIER: the `TextToSpeech` lifetime is marked as read from the code, not tested.
- CASHIER: what a full viewing key reveals is marked as how Zcash viewing keys work, not tested by this fork.
- COMPARISON: *runs no server of its own* says the repository holds no server code, not a test.
- README: the path donation was said to be paid from the fund's own donor wallet; it was paid from this app (txid `37dad241…`).
- README, CASHIER, HOW_WE_TESTED: *not run on a physical phone* / *no payment between two phones* became *checked on an Android emulator (ARM64 system image, testnet); not on a phone*; the AVD's `abi.type` is `arm64-v8a`.
- README, HOW_WE_TESTED: the list of 19 Dec features seen on the emulator now includes what the Kazakh run of order #11 shows (shift check, rate source line, fee hint, block line); tips and the customer display seen on rc3 are marked as not recorded in the repository.
- README, FORK_README, CASHIER: live orders read #7 to #11 (five) everywhere.
- FORK_README: the 93 s video is labelled as recorded on 18 Dec, before the cashier; the cashier recordings come first.
- README, FORK_README, CASHIER, COMPARISON, ADOPTER_VALUE, HOW_WE_TESTED: live orders now #7 to #12 (six); order #12 was underpaid, then paid through its remainder QR, late; its txids are only the receipt's short forms. *The remainder QR was not seen* became *seen in order #12*.
- COMPARISON: a fourth column, Prepaid Links (upstream PR #10082), with only what its PR description states, marked as their claim; one line says it is a different product. README's comparison line names it and says six live orders.
- README, CASHIER, HOW_WE_TESTED: order #12's full txids replace the receipt's short forms (read later in the sender's transaction details).
- COMPARISON: the ZecWaiter and ZecDesk columns now come from each project's own README (read with `gh api`), not the submission text; cells that said *Not stated* while the README states it (ZecWaiter's ZEC/KZT rate from CoinGecko, its viewing-key server, its txid on testnet, its kitchen screen and chat in Kazakh; ZecDesk's server, its wallet, invoice expiry, ZIP-321 tests) now repeat what it says, marked as their claim. Prepaid Links: fiat amounts and link keys kept only on the phone added.
- README, FORK_README, COMPARISON: Kazakh strings 1939 of 1939 (two cashier strings added); `check_translations.py` prints 1939.
- README, FORK_README, HOW_WE_TESTED, VIDEO_SCRIPT, UPSTREAM_PR_DRAFT: last full run now at `86d352c83`: 834 + 554 + 34 = 1422 tests, 245 of them for the cashier (two new `CashierLedgerStoreTest` tests, now 10).
- COMPARISON: new section *Where each claim is backed*: for each thing ZecWaiter, ZecDesk or Prepaid Links states, what this fork has with a link to its test, txid, screenshot or file, or *We do not have this* (AI waiter, 402 API, an address per invoice, top-ups, an upstream PR opened, mainnet, CrossPay, ZIP 324 links); then six things none of them states, each with its test.
- README: a 5-minute step runs `CashierLinkCommandTest` (links of live orders #9 to #12 checked without an emulator, docs/LINK_CHECK.md); the ZIP 321 MUST paragraph of section 6 is removed, its fact and link stay in *Found in Zcash, and fixed*.
- README, FORK_README, HOW_WE_TESTED, VIDEO_SCRIPT, UPSTREAM_PR_DRAFT: last full run now at `189bd6ca9`: 834 + 558 + 34 = 1426 tests, 249 of them for the cashier in 37 classes (`CashierLinkCommandTest`, 4 tests, added; FORK_README lists it).
- CASHIER: new section *Shift reconciliation* (`CashierReconcileTest`); its screen line is marked not seen on a device.
- README, FORK_README, HOW_WE_TESTED, VIDEO_SCRIPT, UPSTREAM_PR_DRAFT: last full run now at `42fd2c8a2`: 834 + 565 + 34 = 1433 tests, 256 of them for the cashier in 38 classes (`CashierReconcileTest`, 7 tests, added; FORK_README lists it).
- README: the cashier line links the new docs/CASHIER_SCREEN.md (every line, badge, warning and button of the cashier screen, with its exact English text, its tests and, where one exists, the screenshot that shows it).
- FORK_README: `CashierQrRoundTripTest` (3 tests) listed; LINK_CHECK: new section *The QR code holds the link* and a limit (clean pixels, not a camera).
- COMPARISON: new section *Merchant and accounting tools built on viewing keys* (CipherPay, ZecLedger, BTCPay Server Zcash plugin, from their READMEs); CASHIER names the forum thread *Viewing Keys for Business Accounting*; README: refunds are partial.
- FORK_README: new paragraph *Monthly report* and `MemoJournalMonthTest` (9 tests); THREAT_MODEL: claim 13 reworded (the journal's export function also serves its monthly report), new claim 68 (monthly report); COMPARISON: ZecLedger row names the monthly report.
- README: the Category I comparison line links the new docs/EVENT_PAGE_CHECK.md (each item of the event pages with a verdict and its proof).
- README, FORK_README, HOW_WE_TESTED, VIDEO_SCRIPT, UPSTREAM_PR_DRAFT: last full run now at `57b3135c3`: 834 + 577 + 34 = 1445 tests, 259 of them for the cashier in 39 classes.
- FORK_README: `ZcashMemoJournalMonthEntriesTest` (2 tests) listed; THREAT_MODEL claim 68 names it.

## [README.md](../README.md)

| Line | Claim | Where shown | Status |
|---|---|---|---|
| 5 | > **What stays hidden:** who paid the shop or the fund. The payment is shielded Zcash, and its memo (order or campaign, donor code) travels encrypted inside it on chain … | THREAT_MODEL claims 1, 2 (`ZcashRequestUriTest.memoToTransparentAddressRejected`, `CashierA11yTest.theInvoiceLinkCarriesAmountMemoAndLabel`); the encryption itself: not shown | stated only; the doc says so |
| 11 | 1. Watch the 30 s recorded payment: invoice, link pasted into Send, *Paid ✓* with the receipt (testnet, Android emulator). | video/cashier-e2e.mp4, txid 370056eb… | proven live |
| 16 | \| `curl -sLO https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/download/build-weekend-2026-rc4/unstoppable-kazakhstan-debug-testnet.apk && shasum -a …` | release asset digest `sha256:ac8711fc...` (`gh api repos/waynescript1-ctrl/unstoppable-kazakhstan/releases/tags/build-weekend-2026-rc4`) | checked by command |
| 17 | \| `python3 -c "import base64,sys;m=sys.argv[1];print(base64.urlsafe_b64decode(m+'='*(-len(m)%4)).decode())" QVExfGR1a2VuaS1hbG1hdHl8VkhDVjRFNDR8IzEwIDE1MCBLWlQ` \| … | the one-liner, run; memo of order #10 in HOW_WE_TESTED.md | checked by command |
| 18 | \| `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashcashier.*'` \| `BUILD SUCCESSFUL`; 324 cashier tests in … | the command named in the line | checked by command |
| 19 | \| `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests '*CashierLinkCommandTest'` \| 4 tests pass: the links of live orders #9 to #12, the #12 remainder link and … | the command named in the line | checked by command |
| 24 | **Step 2 of the path of one donation** (docs/path-of-money.svg): the wallet that pays in tenge terms. The other steps are separate submissions: 1 zip321-kit, 3 … | `CashierFundLinkTest` | proven by test |
| 28 | - **A pasted payment link lost its amount and memo.** Before: a `zcash:` link pasted into Send kept only the address (upstream behaviour, found on the emulator), so a … | `PastedPaymentLinkTest` | proven by test |
| 29 | - **ZIP 321 MUST violations, 17 → 0.** Before: the wallet's link parser (this branch at `13327a9`) accepted 17 zip321-kit vectors that a MUST of ZIP 321 forbids. After: … | `Zip321ConformanceTest`, `Zip321StrictTest` | proven by test |
| 30 | - **Payment detection in the fork's own cashier.** Before: a transaction listed twice could be read from the wrong copy, and a cashier screen left open on a deleted … | `CashierDetectionAdversarialTest` | proven by test |
| 36 | - Watch a 30 s recorded payment (testnet, emulator): with the rc4 APK the cashier issued order #10 (150 ₸ = 0.00048715 ZEC), Wallet 1 pasted its link into Send (amount … | txid 370056eb…; docs/video/cashier-e2e.mp4 | proven live |
| 37 | - Kazakh, end to end: order #11 (500 ₸ = 0.00160844 ZEC, memo `AQ1\|dukeni-almaty\|G0742JDA\|#11 500 KZT`) with the rc4 APK and the app in Қазақша: Wallet 1 pasted the … | txid 7e40ad37…; docs/img/live-k1-invoice-kk.png, docs/img/live-k2-paste-filled-kk.png, docs/img/live-k4-paid11-kk.png, docs/video/cashier-e2e-kk.mp4 | proven live |
| 38 | - Underpaid, then the remainder, in Kazakh: order #12 (400 ₸ = 0.00128462 ZEC) was paid half from Wallet 1 (pasted link, amount edited, memo kept); the cashier showed … | txid 3bcf4a34…, 785b650a…; docs/img/live-u12-paid-kk.png, docs/img/live-u12-partial-kk.png, docs/img/live-u12-rest-qr-kk.png | proven live |
| 39 | - Payment links are read strictly: 127 of the 147 zip321-kit vectors agree, 8 more are refused on purpose, and a link like `amount=1%30` is refused instead of read as 10 … | `Zip321ConformanceTest`, `Zip321StrictTest` | proven by test |
| 40 | - A cashier order is *Paid* only by a received note carrying its memo, at the rate of issue, and only *Paid ✓* once its mined payments reach the invoice (an unmined … | `CashierDetectionAdversarialTest`, `CashierMatchTest`, `CashierPaidOnlyByNotesTest` | proven by test |
| 41 | - An order expires by block height, 12 blocks after issue; moving the phone's clock neither expires nor revives it (`CashierBlockExpiryTest`). | `CashierBlockExpiryTest` | proven by test |
| 42 | - A swapped QR or an edited link (other address, other amount or memo) is flagged by *Check a payment link*, and an invoice's own link is shown only if it reads back as … | `CashierAdversarialTest`, `CashierLinkCheckTest` | proven by test |
| 43 | - The same day gives the same Z-report bytes and SHA-256, no memo text reaches it, and no cell starts a spreadsheet formula (`CashierZReportTest`). | `CashierZReportTest` | proven by test |
| 44 | - The memo journal and the cashier open no network connection, and memo and rate code log only fixed text (`PrivacyRulesTest`). | `PrivacyRulesTest` | proven by test |
| 45 | - Release builds ignore the testnet switch (`./gradlew :app:checkReleaseHasNoTestnetSwitch`). | the command named in the line | checked by command |
| 46 | - Live testnet payments of orders #7 to #9 on the Android emulator (ARM64 system image). With the build installed 19 Dec 14:50 (debug, testnet): order #7 (1 000 ₸ = … | txid 29e605fd…, 7001c619…, 9ae84df8… | proven live |
| 47 | - On an ARM emulator with the testnet build and the fund's viewing key: sync, the rate, an order issued with its QR, the order turning *Expired*, and the Z-report export … | HOW_WE_TESTED emulator runs; those screens are kept on the laptop, not in the repository | proven live |
| 53 | - The whole payment was checked on an Android emulator (ARM64 system image, testnet); not on a phone. The Z-report rows of the paid orders were not recorded. The talking … | emulator run (HOW_WE_TESTED.md) | states a limit |
| 54 | - Keep-screen-on, the remainder QR and the bilingual customer display are not covered by tests as drawn on screen: only the text they carry is … | `CashierCustomerDisplayTest`, `CashierRemainderTest` | states a limit |
| 55 | - Of the features added on 19 Dec, these were seen on the emulator with a record in the repository: the receipt, *Paid after expiry*, the pasted-link fill, and in the … | docs/video/cashier-e2e-kk.mp4 | states a limit |
| 56 | - Addresses inside a link are checked by the Zcash SDK on the Send screen, which the JVM tests do not run (11 zip321-kit vectors whose address is written correctly but … | `Zip321ConformanceTest` (lists the 11 vectors) | states a limit |
| 67 | `scripts/verify-from-clone.sh` does the first two and the translation check from a fresh clone, builds the testnet APK and prints the tests per module and the APK's … | the command named in the line | checked by command |
| 71 | 1. Download `unstoppable-kazakhstan-debug-testnet.apk` (156 MB) from build-weekend-2026-rc4 and check its SHA-256: … | txid ac8711fc… | proven live |
| 72 | 2. `adb install -r unstoppable-kazakhstan-debug-testnet.apk` on an ARM phone or emulator with Android 9 or later. It runs on Zcash testnet (a ZCASH TESTNET label is … | rc4 installed on the ARM emulator (orders #9 to #12) | proven live |
| 73 | 3. *Manage Wallets* > *Watch Wallet* with a testnet viewing key, for example the Ashyq Qor fund's (`infra/fund.ufvk.txt` in the Ashyq Qor repository, birthday 4752783). … | `HOW_WE_TESTED.md` emulator runs | proven live |
| 74 | 4. *Balance* > ZEC > *Cashier*. Type the shop name `dukeni-almaty`. | emulator runs (HOW_WE_TESTED) | proven live |
| 75 | 5. Under *Products*, add `Шұбат 1 л` at price `1500` (*Add product*), then tap it: the amount shows `≈ … ZEC`, order #1 gets its QR, and *Show to customer* turns the … | `CashierProductTest`, `CashierCustomerDisplayTest`; not recorded on the emulator | proven by test |
| 76 | 6. Leave the order unpaid: it shows *Waiting*, then *Expired* 12 blocks later. | `CashierBlockExpiryTest`; *Expired* seen on the emulator (HOW_WE_TESTED) | proven live |
| 77 | 7. Paste the order's link into *Check a payment link* with its amount changed: the warning turns red. | `CashierLinkCheckTest` | proven by test |
| 78 | 8. Pay the QR from another testnet wallet by scanning it or pasting its link into Send: the order turns *Waiting for confirmation*, then *Paid ✓*. This was done on the … | txids of orders #7 to #12 (What is proven) | proven live |
| 90 | - **Kazakh and tenge.** The whole interface in Kazakh (1939 of 1939 strings); tenge (KZT, ₸) as base currency, written after the number (`12 461 ₸`), with the National … | `check_translations.py` (1939 strings); `CurrencySymbolPlacementTest`, `FallbackFiatRatesTest`; screenshots in FORK_README | proven by test |
| 91 | - **ZIP-321 request with memo.** Receive > Set Amount on a shielded Zcash address takes an amount (capped at 21 000 000 ZEC), a memo (512-byte counter) and a label and … | `ZcashRequestAmountTest`, `ZcashMemoBytesTest`, `ZcashRequestUriTest`; emulator screenshots (FORK_README) | proven by test |
| 92 | - **AQ1 fund memos.** A "Fund campaign" field builds the memo `AQ1\|\|\|` with a fresh random donor code (format: docs/AQ1.md). A watch-only Zcash wallet can issue the … | `Aq1DonationMemoTest`, `ReceiveRequestGateTest` | proven by test |
| 93 | - **Memo journal** of a watch-only Zcash wallet: every memo of every shielded transaction, AQ1 badges (Donation, Vote, Spend, Anchor), search by memo text, txid or the … | `MemoJournalTest`, `MemoJournalExportTest`, `JournalA11yTest`; recordings in FORK_README | proven by test |
| 94 | - **Cashier with a viewing key** (docs/CASHIER.md): a shop's cashier phone holds only the shop's viewing key, so it cannot spend. The cashier taps a product from the … | `CashierMatchTest`, `CashierBlockExpiryTest`, `CashierZReportTest`, `CashierCannotSpendTest`; live orders #7 to #12 | proven by test |
| 95 | - **Talking cashier** (docs/CASHIER.md): like the payment speakers next to a bank QR in Kazakh shops, the cashier phone says aloud "Төлем қабылданды. Бір мың бес жүз … | `CashierVoiceTest`, `CashierAnnouncerTest`, `CashierAnnounceQueueTest`; not heard on a device (says so in section 7) | proven by test |
| 99 | - **SDK.** The app's Zcash support is upstream's: `zcash-android-sdk` from `horizontalsystems/zodl-android-wallet-sdk`, commit `c611f90700` (`zcashSdk` in … | the command named in the line | checked by command |
| 100 | - **ZIP-321.** Request links are built and read as ZIP 321 defines them: `amount`, `memo` (unpadded base64url), `label`, `message`, duplicate parameters refused, `req-` … | `ZcashRequestUriTest` | proven by test |
| 101 | - **Shielded memos.** The memo journal reads all memos of a transaction from the SDK (upstream kept only the first) and parses AQ1 memos … | `ZcashTransactionMemosTest`, `ZcashRequestUriTest.memoToTransparentAddressRejected`; the Orchard receive address: not shown | stated only; the doc says so |
| 102 | - **AQ1.** `AQ1\|campaign\|DONORCODE\|note` plus the vote, spend and anchor variants of the Ashyq Qor draft, summed up in docs/AQ1.md; a spend on milestone n of a … | the command named in the line | checked by command |
| 103 | - **Testnet.** Debug builds started with `-PzcashTestnet=true` run Zcash on testnet (lightwalletd `testnet.zec.rocks:443`) and show a ZCASH TESTNET label; release builds … | `ZcashNetworkSelectorTest` | proven by test |
| 109 | - A memo travels encrypted inside the shielded transaction. Only the sender and holders of the recipient's viewing key (or spending key) can read it; this is the Zcash … | THREAT_MODEL claim 1: not shown (Zcash SDK) | stated only; the doc says so |
| 110 | - The donor code is 40 random bits from `SecureRandom`, new for every request; it says nothing about the donor. Only the donor (from the receipt) and the key holders can … | `DonorCodeSourceTest`, `Aq1DonationMemoTest` (THREAT_MODEL 6 to 8); tying a code: not testable (claim 9) | proven by test |
| 111 | - The memo journal is computed on the phone from the wallet's own data. Nothing is uploaded. The CSV is written to the app cache only when the user taps Export, and … | `PrivacyRulesTest`, `MemoJournalCsvShareTest` (THREAT_MODEL 12 to 14) | proven by test |
| 112 | - A ZIP-321 link or QR carries the address, amount, memo and label in clear text: whoever sees the QR sees them. | `CashierA11yTest.theInvoiceLinkCarriesAmountMemoAndLabel`, `ZcashRequestUriTest` (THREAT_MODEL 2) | proven by test |
| 113 | - **Cashier viewing key.** The cashier phone holds the shop's Unified Full Viewing Key and no spending key, so it cannot move money. The viewing key still shows … | `CashierCannotSpendTest`, `CashierLedgerStoreTest`, `PrivacyRulesTest` (THREAT_MODEL 18 to 32); "does not show who paid": not shown | proven by test |
| 114 | - Tenge rate: when KZT is the base currency and the saved rate is older than 12 hours, the app sends one HTTPS GET to `https://nationalbank.kz/rss/get_rates.cfm?fdate=` … | `NationalBankRequestTest`, `FallbackFiatRatesTest`, `CashierRateTest` (THREAT_MODEL 33 to 39) | proven by test |
| 115 | - No new servers: the fork adds no backend of its own. That the National Bank request is the fork's only new network request was checked by reading the diff, not by a … | `PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection`; the rest: reading the diff | stated only; the doc says so |
| 119 | A `zcash:` link or QR that does not follow ZIP 321 is refused (`AddressUriResult.WrongUri`) instead of prefilling a different payment than the one the payee asked for: | `RefusedPaymentLinkTest`, `ZcashUriRulesTest` | proven by test |
| 121 | - **Repeated parameter.** `?amount=1&amount=100` or two `label=` are refused, as in the ZIP 321 example; the wallet does not pick one of them. Tests: … | `ZcashUriDuplicateParamsTest` | proven by test |
| 122 | - **Amount outside the ZIP 321 grammar.** Only `1*DIGIT [ "." 1*8DIGIT ]` up to 21 000 000 ZEC is accepted: `1e3`, `0.123456789` (9 decimals), `+1`, `.5`, `5.`, … | `ZcashRequestAmountTest`, `ZcashUriAmountTest`, `ZcashUriRulesTest` | proven by test |
| 123 | - Other links (`bitcoin:` and the rest) keep upstream's behaviour, except that a percent-encoded `&` or `=` inside a value no longer starts a new parameter. | `ZcashUriDuplicateParamsTest.otherSchemes_keepTheirRule`, `UriEncodedSeparatorTest` | proven by test |
| 125 | **Upstream bugs fixed by the fork.** docs/UPSTREAM_BUGS.md lists 7 bugs in upstream's Zcash code paths. For each one there is a test that fails on upstream code … | docs/UPSTREAM_BUGS.md: a test per bug that fails on `214feb1d0` | proven by test |
| 133 | \| Pick a product \| Cashier: *Products* under the issue form: tap a product (name, price in ₸; add and remove them there), or type any amount \| … | `CashierAmountTest`, `CashierProductTest` | proven by test |
| 134 | \| Price in ZEC from tenge \| Cashier: `≈ … ZEC · 1 ZEC = … ₸` under the amount; the rate is fixed in the order \| `CashierAmount.kt` (`zecFor`), `CashierRate.kt` (price … | `CashierAmountTest`, `CashierLedgerTest`, `CashierRateTest`, `FallbackFiatRatesTest` | proven by test |
| 135 | \| Payment request: ZIP-321 link and QR with memo \| Cashier: optional tip (+5 % / +10 %), *Issue order #n* → QR, Copy, Share, invoice code \| `CashierInvoice.kt`, … | `CashierLinkCheckTest`, `CashierTipTest`, `CashierVectorsTest`, `ZcashPaymentUriTest` | proven by test |
| 136 | \| Invoice expiry \| Cashier: *Waiting* → *Expired* after 12 blocks (by block height, not the phone's clock) \| `CashierMatch.kt` (`isExpired`, `isLate`), … | `CashierBlockExpiryTest` | proven by test |
| 137 | \| Swapped QR or link \| Cashier: QR shown only when its link reads back as the order; *Check a payment link* \| `CashierLinkCheck.kt`, `CashierInvoice.kt` (`verified`) … | `CashierLinkCheckTest` | proven by test |
| 138 | \| See the payment \| Cashier: order turns *Waiting for confirmation*, then *Paid ✓* once mined (also *Underpaid*, *Overpaid*, *Paid after expiry*, payments without an … | `CashierA11yTest`, `CashierAlertsTest`, `CashierAnnouncerTest`, `CashierDayTest`, `CashierMatchTest`, `CashierVectorsTest`, `CashierVoiceTest` | proven by test |
| 139 | \| Z-report \| Cashier: share icon of the day's summary → `z-report--.csv` and its SHA-256 \| `CashierZReport.kt`, `modules/zcashmemojournal/MemoJournalCsvShare.kt` \| … | `CashierZReportTest`, `MemoJournalCsvShareTest` | proven by test |
| 140 | \| The cashier cannot spend \| only a wallet made from a viewing key has the Cashier entry \| `CashierGate.kt` \| `CashierCannotSpendTest` \| | `CashierCannotSpendTest` | proven by test |
| 141 | \| Who learns what \| each party (servers, the shop's phone, the customer, anyone who sees the QR or the receipt): docs/WHO_LEARNS_WHAT.md \| `CashierReceipt.kt`, … | `CashierA11yTest`, `CashierReceiptPrivacyTest`, `NationalBankRequestTest` | proven by test |
| 143 | What ran: the JVM tests above; on the emulator with the testnet build and the Ashyq Qor fund's viewing key, sync, the rate, orders issued with their QR, an order turning … | txid 29e605fd…, 370056eb…, 3bcf4a34…, 7001c619…, 785b650a…, 7e40ad37…, 9ae84df8… | proven live |
| 145 | **Next to other category I projects** (docs/COMPARISON.md): this fork runs in the wallet on the shop's phone without the spending key, with the National Bank ₸ rate and … | docs/COMPARISON.md (each of our cells names a test or txid; theirs are their claims) | proven live |
| 149 | This fork is one of five separate projects by the same author, each submitted on its own, that follow one gift (Aigerim from Pavlodar helps an animal shelter) in the … | not shown here (other repositories) | stated only; the doc says so |
| 152 | - **Step 2.** The cashier with a viewing key turns a tenge amount into a ZIP-321 invoice at a fixed rate, and an order shows *Paid ✓* only once every payment for it is … | txid 37dad241… | proven live |
| 153 | - **Step 1.** The wallet refuses `zcash:` links that break ZIP 321 (see *Security* above), and the cashier shows a QR only when its link reads back as the order … | `CashierLinkCheckTest` | proven by test |
| 154 | - **Step 4.** Set Amount builds AQ1 donation memos with a donor code, and the memo journal of a watch-only wallet reads the fund's payments by its public viewing key. … | emulator run (HOW_WE_TESTED.md) | proven live |
| 155 | - **The fund's AI brief** can be paid from this wallet by a ZIP-321 link whose memo starts with `AQ1 BRF`. The wallet passes the memo through unchanged … | `ZcashPaymentUriTest` | proven by test |
| 158 | The projects share formats, not code: the AQ1 memo shape and its 72 reference vectors (`aq1MemoVectors.json`, generated from the fund's parser and checked here by … | `Aq1ReferenceVectorsTest` | proven by test |
| 162 | **Option A: APK from the release (about a minute).** build-weekend-2026-rc4 (pre-release, debug-signed, Android 9+, Zcash testnet). File … | txid ac8711fc… | proven live |
| 168 | - JDK 21 (the last test run used JDK 21; the modules target Java 17). | `walletkit/build.gradle.kts` (JVM_17); last run log | checked by command |
| 169 | - Android SDK with platform 37 (`compileSdk = 37`, `minSdk = 28` in gradle/libs.versions.toml); set `ANDROID_HOME` or `sdk.dir` in `local.properties`. | the command named in the line | checked by command |
| 170 | - Gradle comes with the wrapper (9.6.0); dependencies, the Zcash SDK included, are downloaded by Gradle (Maven Central, Google, JitPack). | `gradle/wrapper/gradle-wrapper.properties` (9.6.0) | checked by command |
| 180 | - Gradle stops on Java or cannot find the SDK: point `JAVA_HOME` at a JDK 21 and set `ANDROID_HOME` (or `sdk.dir` in `local.properties`); keep the checkout path free of … | `scripts/verify-from-clone.sh` header (JDK 21 in `JAVA_HOME`, `ANDROID_HOME`); `README` prerequisites | checked by command |
| 181 | - No network: add `--offline` to the Gradle commands; it works only once the dependencies are in `~/.gradle` (as in `scripts/verify-from-clone.sh --offline`). | `scripts/verify-from-clone.sh --offline` (its header: dependencies must already be in `~/.gradle`) | checked by command |
| 182 | - Memory: gradle.properties asks for an 8 GB heap (`-Xmx8192M`) for Gradle and for the Kotlin daemon; close other heavy programs first. | `grep jvmargs gradle.properties` (`-Xmx8192M`, Kotlin daemon `-Xmx8192M`) | checked by command |
| 183 | - Emulator: use an ARM device or ARM emulator (arm64-v8a or armeabi-v7a); the JitPack build of the Zcash SDK ships only ARM ABIs. `maestro/scripts/avd-create.sh` gives … | `unzip -l zcash-android-backend-c611f90700.aar` (only ARM ABIs); `maestro/scripts/avd-create.sh` (`hw.ramSize 4096`) | checked by command |
| 187 | - **Mainnet (default).** `./gradlew :app:assembleBaseDebug`. Zcash runs on mainnet; no configuration needed. | the command named in the line | checked by command |
| 188 | - **Testnet (debug builds only).** `./gradlew :app:assembleBaseDebug -PzcashTestnet=true`. Zcash runs on testnet and shows a ZCASH TESTNET label. This is the build for … | the command named in the line | checked by command |
| 189 | - Release builds are always mainnet. No API keys or `.env` files are needed. | `ZcashNetworkSelectorTest.releaseBuildIgnoresSwitch`, `:app:checkReleaseHasNoTestnetSwitch` | proven by test |
| 202 | - `detekt`: no new findings (pre-existing ones are in `config/detekt/baseline.xml`); `BUILD SUCCESSFUL`. | the command named in the line | checked by command |
| 204 | - Optional, from scratch: `scripts/verify-from-clone.sh [--offline] [--keep] [URL [BRANCH]]` clones the repository (default: this fork, `kazakhstan-edition`) into a new … | the command named in the line | checked by command |
| 205 | - Unit tests: `:walletkit:testDebugUnitTest` 834, `:walletkit-chain-zcash:testDebugUnitTest` 657, `:architecture-tests:test` 34; 1525 tests, all pass (one full run at … | full run at `474ef2b12` (JUnit XML) | checked by command |
| 206 | - `assembleBaseDebug`: `BUILD SUCCESSFUL`, the APK in `app/build/outputs/apk/base/debug/`. | build log; rc4 APK | checked by command |
| 207 | - `check_translations.py`: `1946 strings checked against 10 locales` and `All strings are translated.` | the command named in the line | checked by command |
| 208 | - ZIP-321 conformance: `Zip321ConformanceTest` (7 tests, counted in the 834 above) runs all 147 vectors of zip321-kit … | `Zip321ConformanceTest`, `Zip321StrictTest` | proven by test |
| 215 | - The release APK `build-weekend-2026-rc4` is built from `5693d9d41`; commits after it are only in a build from source. The rc1 APK predates the cashier. | GitHub release page, SHA-256 in README | states a limit |
| 216 | - Android only. The iOS Unstoppable Wallet is not covered. | not shown | states a limit |
| 217 | - The cashier (added during the event, 19 Dec) is checked by JVM tests (324 tests in 53 classes under `walletkit-chain-zcash/src/test/.../zcashcashier/`, counted by … | emulator run (HOW_WE_TESTED.md) | states a limit |
| 221 | - Verified on the Android emulator (debug build; screenshots and recordings in FORK_README.md): Kazakh interface, tenge, payment and donation requests, a request from a … | emulator run (HOW_WE_TESTED.md) | states a limit |
| 222 | - Fixed after the live run and checked live: a `zcash:` link pasted into the recipient field of Send (the first step of a send) now fills the amount and the memo as a … | `PastedPaymentLinkTest` | states a limit |
| 223 | - The memo journal reads the newest 1000 transactions (`MemoJournal.MAX_ENTRIES`). | `MemoJournalTest` | states a limit |
| 224 | - Tenge prices depend on the National Bank of Kazakhstan rate; if it cannot be loaded, or the last rate was loaded more than 3 days ago, prices in ₸ are missing, a note … | `FallbackRateStatusTest`, `FiatRateNoteTest`, `CashierRateTest` | states a limit |
| 225 | - The testnet switch exists only in debug builds; the published APKs are debug-signed. | `ZcashNetworkSelectorTest`, `:app:checkReleaseHasNoTestnetSwitch` | states a limit |
| 226 | - The Zcash SDK build used by upstream ships only ARM ABIs, so x86_64 emulators cannot run the Zcash parts (its `zcash-android-backend` AAR at `c611f90700` holds only … | `unzip -l` of the AAR | states a limit |
| 227 | - docs/UPSTREAM_BUGS.md: every upstream bug listed there is shown by a test that fails on upstream code. The app steps in its last column come from reading the code. On … | emulator run (HOW_WE_TESTED.md) | states a limit |
| 231 | The event started on Saturday 19 Dec 2026 at 11:00 UTC+5 (06:00 UTC). Dates below are commit dates in UTC, from `git log`. | the command named in the line | checked by command |
| 233 | - **Before:** the fork's work began on 17 Dec 2026 (first commit 16:18 UTC) on top of upstream `develop` at `214feb1d0` (later upstream commits up to `7427c0698` were … | `git log` | checked by command |
| 234 | - 17 Dec: ZIP-321 reading and building with memo and label, tenge with the National Bank rate, the Set Amount memo and label fields, Kazakh in the language list and the … | `git log` | checked by command |
| 235 | - 18 Dec: all memos of a transaction, the AQ1 parser and the memo journal, the debug testnet switch, stricter ZIP-321 rules, the kind filter, direction rule, CSV export … | `git log` | checked by command |
| 236 | - 19 Dec before 06:00 UTC: TalkBack labels, leaving out expired transactions, donor-code search as the receipt writes it, shared vector checks, test counts. | `git log` | checked by command |
| 237 | - **During:** every commit after `cb3fe950b` (`git log cb3fe950b..kazakhstan-edition`). The first one is this README, rewritten to the buildz.cash template. So all … | the command named in the line | checked by command |
| 241 | Two changes were offered back to Unstoppable Wallet as pull requests #10080 (read ZIP-321 memo, label and message, with the `amount=1%30` fix) and #10081 (remove the … | `gh pr view 10080`, `gh pr view 10081` (19 Dec) | checked by command |

## [FORK_README.md](../FORK_README.md)

| Line | Claim | Where shown | Status |
|---|---|---|---|
| 7 | This fork is one of three parts that share one memo format (`AQ1`) and one ZNS client: the Ashyq Qor fund, this wallet, and a Zingo branch that checks a Zcash.me profile … | `Aq1ReferenceVectorsTest`, `ZnsTest`; the other projects: not shown here | proven by test |
| 13 | \| Kazakh interface for the whole app: all 1939 strings in `values-kk`, language list entry "Қазақша" with flag \| Users read prices, fees, swaps, dApp requests and … | `check_translations.py`; screenshots (FORK_README) | proven live |
| 14 | \| Tenge (KZT, ₸) as base currency, written after the number (`12 461 ₸`), with the National Bank of Kazakhstan rate as a fallback \| A shop or a donor thinks in tenge, … | `CurrencySymbolPlacementTest`, `FallbackFiatRatesTest`; screenshots | proven by test |
| 15 | \| Zcash payment request on Receive: amount (up to the 21 000 000 ZEC supply), memo (up to 512 bytes, live byte counter) and label, encoded as a ZIP-321 link and QR; … | `ZcashRequestAmountTest`, `ZcashMemoBytesTest`, `RequestConfirmTest` | proven by test |
| 16 | \| Fund campaign field in the payment request: builds an AQ1 donation memo with a fresh donor code \| A donor gives to a named campaign and later finds the gift in the … | `Aq1DonationMemoTest` | proven by test |
| 17 | \| Memo journal for watch-only Zcash wallets: all memos, search by memo text, txid or the donor code as the receipt writes it, filter by kind, totals per campaign, CSV … | `MemoJournalTest`, `JournalQueryTest`, `MemoJournalExportTest`; recordings | proven by test |
| 18 | \| Donation requests from a watch-only Zcash wallet: Set Amount, memo, Fund campaign and label on Receive of a wallet that holds only the Unified Full Viewing Key \| A … | `ReceiveRequestGateTest`; screenshot | proven by test |
| 19 | \| Memo journal campaign rows: count, received and spent of each campaign; a tap narrows the journal to that campaign, a chip clears it \| A donor, a volunteer or an … | `MemoJournalTest`, `JournalLayoutTest`; recording | proven by test |
| 20 | \| SHA-256 of every journal CSV export, in the journal header and as the share text (`sha256sum` line) \| Two auditors who export the same rows compare one hash instead … | `MemoJournalExportTest`, `JournalLayoutTest.exportHashAppearsAfterAnExport` | proven by test |
| 21 | \| AQ1 parser checked against the 72 shared vectors of the fund's reference parser and the 46 shared donor-search vectors, also checked by the Zingo fork \| The fund, … | `Aq1ReferenceVectorsTest`, `DonorCodeQueryVectorsTest` | proven by test |
| 22 | \| TalkBack support in the memo journal and Set Amount: each row read as one sentence (`JournalA11yTest`), errors announced; touch targets of 48 dp come from Compose's … | `JournalA11yTest` | proven by test |
| 23 | \| Cashier with a viewing key (docs/CASHIER.md): on a wallet watched from a UFVK, tenge invoices as ZIP-321 QR with the memo `AQ1\|\|\|# KZT`, auto-numbered orders, … | docs/CASHIER.md rows below; live payments #7 to #12 | proven by test |
| 25 | The memo is the point for the Ashyq Qor fund: donations carry `AQ1\|\|` (format in the Ashyq Qor `CONTRACT.md`), and the fund's page produces the same ZIP-321 link. A … | `Aq1DonationMemoRoundTripTest`; the fund page: not shown here | proven by test |
| 29 | Build: `./gradlew :app:assembleBaseDebug` (see Build). | the command named in the line | checked by command |
| 31 | 1. **Kazakh:** Settings > Appearance > Language > Қазақша. Every screen switches to Kazakh: balance, send, receive, swap, market, WalletConnect, settings, security and … | screenshots (FORK_README) | proven live |
| 32 | 2. **Tenge:** Settings > Appearance > Base Currency > KZT. Prices appear in ₸ after the first rate download (needs internet). | screenshots | proven live |
| 33 | 3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount. Enter amount, memo, optional label > Confirm. The QR and the Copy/Share link become … | screenshots | proven live |
| 34 | 4. **Donation request:** in the same dialog type a campaign, for example `baspana-almaty`. The dialog shows the new donor code (`E90Q-WA2D-Q` style) and the memo becomes … | screenshots | proven live |
| 35 | 5. **Memo journal:** build with `-PzcashTestnet=true`, add a watch-only Zcash wallet from the public fund viewing key (`infra/fund.ufvk.txt` in the Ashyq Qor repository, … | emulator run (HOW_WE_TESTED.md) | proven live |
| 36 | 6. **Donation request from a watch-only wallet:** add a Watch Wallet from a Unified Full Viewing Key (Manage Wallets, then Watch Wallet), open ZEC > Receive Address > … | screenshots | proven live |
| 37 | 7. **Campaign filter:** in the Memo journal, tap a row under "By campaign". The list, the totals and the CSV export keep only that campaign, incoming and outgoing; tap … | recording (FORK_README) | proven live |
| 38 | 8. **Export hash:** in the Memo journal, tap the share icon. The share text is ` memo-journal-.csv`, and the journal header shows "SHA-256 of the last export" with the … | recording (FORK_README) | proven live |
| 39 | 9. **Cashier:** in a wallet watched from a viewing key, Balance > ZEC > Cashier. Type the shop name once and an amount in tenge, then Issue order #N: the QR, Copy/Share … | docs/video/cashier-e2e.mp4 | proven live |
| 45 | \| Base currency list with KZT and the flag \| 01 \| | docs/kazakhstan-edition/01_currency_list_kzt.png | proven live |
| 46 | \| Balance in tenge, sign after the number: BTC at `21,140,567 ₸` \| 02 \| | docs/kazakhstan-edition/02_main_screen_tenge.png | proven live |
| 47 | \| Receive ZEC, plain address \| 03 \| | docs/kazakhstan-edition/03_receive_zec_before.png | proven live |
| 48 | \| Set Amount with Memo and Label \| 04 \| | docs/kazakhstan-edition/04_receive_memo_label_dialog.png | proven live |
| 49 | \| Resulting request and QR \| 05 \| | docs/kazakhstan-edition/05_receive_payment_request_qr.png | proven live |
| 50 | \| Language list with Қазақша \| 06 \| | docs/kazakhstan-edition/06_language_list_kazakh.png | proven live |
| 51 | \| Settings in Kazakh \| 07 \| | docs/kazakhstan-edition/07_settings_kazakh.png | proven live |
| 52 | \| Balance in Kazakh and tenge: `21 148 574 ₸`, decimal comma and no-break-space groups \| 08 \| | docs/kazakhstan-edition/08_main_screen_kazakh_tenge.png | proven live |
| 53 | \| Set Amount in Kazakh \| 09 \| | docs/kazakhstan-edition/09_receive_dialog_kazakh.png | proven live |
| 54 | \| Request in Kazakh \| 10 \| | docs/kazakhstan-edition/10_receive_request_kazakh.png | proven live |
| 60 | \| Watch wallet "Ashyq Qor fund", ZCASH TESTNET badge \| 11 \| | docs/kazakhstan-edition/11_watch_wallet_testnet.png | proven live |
| 61 | \| ZEC page with the Memo journal row \| 12 \| | docs/kazakhstan-edition/12_zec_page_memo_journal_row.png | proven live |
| 62 | \| Journal: 4 incoming payments (2 donations, 2 votes), total 0.0902 ZEC \| 13 \| | docs/kazakhstan-edition/13_memo_journal_fund_testnet.png | proven live |
| 63 | \| Search "QMG4": one donor's donation and vote, 0.0601 ZEC \| 14 \| | docs/kazakhstan-edition/14_memo_journal_search.png | proven live |
| 64 | \| Screen recording, 30 s \| memo-journal-emulator.mp4 \| | docs/kazakhstan-edition/video/memo-journal-emulator.mp4 | proven live |
| 70 | \| Journal: 4 incoming (0.0902 ZEC received), 2 outgoing (0.0502 ZEC sent), campaign `baspana-almaty` with its sum and spending, Spend and Anchor rows \| 15 \| | docs/kazakhstan-edition/15_memo_journal_campaign_totals.png | proven live |
| 71 | \| Filter Votes: two votes (yes, no), totals and campaign row follow the filter \| 16 \| | docs/kazakhstan-edition/16_memo_journal_votes.png | proven live |
| 72 | \| Votes plus search `13h42` in lower case: the vote of donor `13H42PX3` \| 17 \| | docs/kazakhstan-edition/17_memo_journal_votes_search.png | proven live |
| 73 | \| Export: Android share sheet with `memo-journal-2026-12-18.csv` \| 18 \| | docs/kazakhstan-edition/18_memo_journal_csv_share_sheet.png | proven live |
| 74 | \| Tap on a vote row: the green Copied note and the Android clipboard preview with donor code `QMG4K8YH` \| 19 \| | docs/kazakhstan-edition/19_memo_journal_tap_copies_donor_code.png | proven live |
| 75 | \| Set Amount with campaign `baspana-almaty`, donor code `E90Q-WA2D-Q`, note, 43 / 512 bytes \| 20 \| | docs/kazakhstan-edition/20_receive_fund_campaign_donor_code.png | proven live |
| 76 | \| Resulting request: QR, 0.05 ZEC, memo `AQ1\|baspana-almaty\|E90QWA2D\|for the shelter` \| 21 \| | docs/kazakhstan-edition/21_receive_donation_request_qr.png | proven live |
| 77 | \| Amount field after typing `0.123456789x9`: it keeps `0.12345678` \| 22 \| | docs/kazakhstan-edition/22_receive_amount_input_rules.png | proven live |
| 78 | \| Watch wallet "Ashyq Qor fund" (viewing key only): request for 0.05 ZEC, memo `AQ1\|baspana-almaty\|XV3FY3YQ\|for the shelter`, label `Ashyq Qor` \| 23 \| | docs/kazakhstan-edition/23_watch_wallet_donation_request.png | proven live |
| 79 | \| Journal narrowed to `baspana-almaty`: the campaign chip above the list and the highlighted campaign row \| 24 \| | docs/kazakhstan-edition/24_memo_journal_campaign_chip.png | proven live |
| 80 | \| After an export: the header shows "SHA-256 of the last export" `f1a8281b…f7281293`, equal to `shasum -a 256` of the CSV pulled from the emulator \| 25 \| | docs/kazakhstan-edition/25_memo_journal_export_hash.png | proven live |
| 81 | \| 19 Dec: Set Amount with 21 000 001 ZEC, above the 21 000 000 ZEC supply cap: Confirm is grey and does nothing; at 21 000 000 it is orange again \| 37 \| | docs/kazakhstan-edition/37_receive_amount_above_cap.png | proven live |
| 82 | \| 19 Dec: export share sheet with `memo-journal-2026-12-18.csv`; behind it the header with "SHA-256 of the last export" `f1a8281b…f7281293`, the same hash as screen 25 … | docs/kazakhstan-edition/38_memo_journal_export_sheet_hash.png | proven live |
| 83 | \| Screen recording, 28 s: All, Donations, Votes, Spends, All \| journal-tools-emulator.mp4 \| | docs/kazakhstan-edition/video/journal-tools-emulator.mp4 | proven live |
| 89 | \| Language list in Kazakh, Қазақ тілі checked \| 26 \| | docs/kazakhstan-edition/26_kk_language_list.png | proven live |
| 90 | \| Markets: gainers, Top 100, market cap as `$1,43 млрд` \| 27 \| | docs/kazakhstan-edition/27_kk_markets.png | proven live |
| 91 | \| Coin page (UNI): chart, indicators, market cap, supply, Buy and Sell \| 28 \| | docs/kazakhstan-edition/28_kk_coin_page.png | proven live |
| 92 | \| Swap BTC → XMR: route score, rate, "Баланс жеткіліксіз" \| 29 \| | docs/kazakhstan-edition/29_kk_swap.png | proven live |
| 93 | \| Send ETH: amount, recipient, Standard and Private tabs \| 30 \| | docs/kazakhstan-edition/30_kk_send.png | proven live |
| 94 | \| Security: passcode, balance auto-hide, phishing check, scam and swap protection, robbery protection \| 31 \| | docs/kazakhstan-edition/31_kk_security.png | proven live |
| 95 | \| Manage wallets: Wallet 1 with "Сақтық көшірме қажет", the watch wallet Ashyq Qor fund \| 32 \| | docs/kazakhstan-edition/32_kk_manage_wallets.png | proven live |
| 96 | \| Wallet 1: manual and local backup, unlink wallet (the recovery phrase screen blocks screenshots by design) \| 33 \| | docs/kazakhstan-edition/33_kk_wallet_backup.png | proven live |
| 97 | \| Memo journal: totals, campaign `baspana-almaty`, Spend, Vote and Anchor rows \| 34 \| | docs/kazakhstan-edition/34_kk_memo_journal.png | proven live |
| 98 | \| Set Amount of the watch wallet: Fund campaign, donor code, note hint, label \| 35 \| | docs/kazakhstan-edition/35_kk_donation_dialog.png | proven live |
| 99 | \| Resulting donation request: 0,05 ZEC, AQ1 memo, label \| 36 \| | docs/kazakhstan-edition/36_kk_donation_request.png | proven live |
| 100 | \| Memo journal with the Donations filter (Қайырымдылықтар): 2 donations, 0,09 ZEC, campaign row and totals follow the filter \| 39 \| | docs/kazakhstan-edition/39_kk_memo_journal_donations.png | proven live |
| 101 | \| Balance in Kazakh with tenge after the amount: 12 461 ₸, ZEC price 311 533 ₸ \| 40 \| | docs/kazakhstan-edition/40_kk_balance_tenge_after_amount.png | proven live |
| 102 | \| Send ZEC in Kazakh, fiat amount typed in tenge: 5000 ₸, converted to ZEC \| 41 \| | docs/kazakhstan-edition/41_kk_send_fiat_input_tenge.png | proven live |
| 106 | **The cashier, 19 Dec 2026 (30 s, no sound):** docs/video/cashier-e2e.mp4: with the rc4 APK on the emulator the cashier issues order #10 (150 ₸), Wallet 1 pastes its … | txid 370056eb…; docs/video/cashier-e2e-kk.mp4, docs/video/cashier-e2e.mp4 | proven live |
| 108 | **The older overview video, recorded 18 Dec 2026, before the cashier existed (93 s):** it shows the Kazakh interface, tenge, payment and donation requests and the memo … | `git log` of the video file (ae8689aae, 18 Dec) | checked by command |
| 112 | Watch the 93-second video, with subtitles in English, Kazakh and Russian. Phone screens in it are recordings of the debug build on the Android emulator. | docs/kazakhstan-edition/video/unstoppable-kazakhstan-edition.mp4 | proven live |
| 116 | Last run on 20 Dec 2026 with JDK 21: `:walletkit:testDebugUnitTest` 834 tests, `:walletkit-chain-zcash:testDebugUnitTest` 657 tests, `:architecture-tests:test` 34 tests; … | full run at `474ef2b12` (JUnit XML) | checked by command |
| 120 | - `ZcashRequestUriTest`: 10 tests (ZIP-321 request building, memo encoding, byte limit, unreserved label characters) | `ZcashRequestUriTest` | proven by test |
| 121 | - `ZcashPaymentUriTest`: 20 tests | `ZcashPaymentUriTest` | proven by test |
| 122 | - `ZcashUriDuplicateParamsTest` (5), `ZcashUriAmountTest` (10), `ZcashUriRulesTest` (10): `zcash:` link rules of ZIP 321 (duplicate parameters, amount grammar and 21 000 … | `ZcashUriAmountTest`, `ZcashUriDuplicateParamsTest`, `ZcashUriRulesTest` | proven by test |
| 123 | - `Zip321ConformanceTest` (7): the 147 zip321-kit vectors, each outcome pinned; `Zip321StrictTest` (11): rules of `Zip321Parser` the vectors do not reach (every kind of … | `Zip321ConformanceTest`, `Zip321StrictTest` | proven by test |
| 124 | - `UriEncodedSeparatorTest`: 2 tests (a percent-encoded `&`/`=` inside a value does not replace the amount, `zcash:` and `bitcoin:`); `AddressUriParserAmountTest` (9) is … | `AddressUriParserAmountTest`, `UriEncodedSeparatorTest` | proven by test |
| 125 | - `FallbackFiatRatesTest`: 21 tests (National Bank RSS parsing, a zero quant refused, 12-hour cache, the 24-hour history boundary, a stored rate that is not positive, … | `FallbackFiatRatesTest` | proven by test |
| 126 | - `FallbackRateStatusTest`: 5 tests (the "rate unavailable" note belongs to the currency in use) | `FallbackRateStatusTest` | proven by test |
| 127 | - `FiatRateNoteTest`: 4 tests (the note under the balance total shows while the rate is missing and the balance is not hidden) | `FiatRateNoteTest` | proven by test |
| 128 | - `ReceiveRequestGateTest`: 4 tests (Set Amount for a Zcash viewing key, for wallets with keys, and not for other watch accounts) | `ReceiveRequestGateTest` | proven by test |
| 129 | - `Aq1DonationMemoTest`: 15 tests (donor code alphabet and length, check symbol, campaign slug rules, memo building and parsing) | `Aq1DonationMemoTest` | proven by test |
| 130 | - `RequestAmountInputTest`: 11 tests (digits, one separator, comma as dot, 8 decimals, leading zeros) | `RequestAmountInputTest` | proven by test |
| 131 | - `ZcashRequestAmountTest`: 5 tests (a request amount above 21 000 000 ZEC cannot be confirmed) | `ZcashRequestAmountTest` | proven by test |
| 132 | - `RequestConfirmTest`: 4 tests (the Set Amount Confirm button: enabled or grey for the cap, the memo limit and other coins) | `RequestConfirmTest` | proven by test |
| 133 | - `CurrencySymbolPlacementTest`: 6 tests (the tenge after the amount with a no-break space, `5 000 ₸`, other symbols in front, "< " and large-number words, the Kazakh … | `CurrencySymbolPlacementTest` | proven by test |
| 134 | - `FiatAmountSymbolTest`: 8 tests (the fiat amount typed in Send: the `0 ₸` hint, the tenge after the digits, other symbols in front, and cursor offsets that stay inside … | `FiatAmountSymbolTest` | proven by test |
| 135 | - `ZcashMemoBytesTest`: 8 tests (512-byte limit with Kazakh letters and emoji) | `ZcashMemoBytesTest` | proven by test |
| 136 | - `DebugZcashTestnetBadgeTest`: 2 tests (the TESTNET label appears for Zcash only, and only with the testnet switch on) | `DebugZcashTestnetBadgeTest` | proven by test |
| 137 | - `DonorCodeSourceTest`: 2 tests (a donor code is 8 draws of 5 bits from the `SecureRandom` given, and nothing else) | `DonorCodeSourceTest` | proven by test |
| 138 | - `NationalBankRequestTest`: 4 tests (the rate request: the date in Almaty as the only parameter, a fixed User-Agent, no redirect or cache, no request for another … | `NationalBankRequestTest` | proven by test |
| 139 | - `RefusedPaymentLinkTest`: 3 tests (a refused `zcash:` link prefills nothing: scanner and payment links, the send amount, the address field) | `RefusedPaymentLinkTest` | proven by test |
| 140 | - `PastedPaymentLinkTest`: 3 tests (a `zcash:` link pasted into the recipient field fills the same address, amount and memo as a scanned one; a refused link, a plain … | `PastedPaymentLinkTest` | proven by test |
| 144 | - `FundMemoTest`: 18 tests (AQ1 parser, reading rules, 512 UTF-8 bytes, NUL padding of the memo field) | `FundMemoTest` | proven by test |
| 145 | - `FundMemoParityTest`: 6 tests (edge cases read as the fund's reference Python parser reads them) | `FundMemoParityTest` | proven by test |
| 146 | - `MemoJournalTest`: 35 tests (search, expired transactions left out, donor code as the receipt writes it, kind filter, totals, campaign totals and campaign filter, copy … | `MemoJournalTest` | proven by test |
| 147 | - `JournalQueryTest`: 3 tests (the search field and a remade journal ViewModel agree on the search) | `JournalQueryTest` | proven by test |
| 148 | - `DonorCodeQueryTest`: 8 tests (a search read as a donor code: case, spaces, dashes, `I/L/O`, the check symbol, words that only look like codes) | `DonorCodeQueryTest` | proven by test |
| 149 | - `MemoJournalOutputValuesTest`: 11 tests (how a row's amount falls to the campaigns its memos name) | `MemoJournalOutputValuesTest` | proven by test |
| 150 | - `JournalSourceTest`: 5 tests (the journal waits for the Zcash wallet to start) | `JournalSourceTest` | proven by test |
| 151 | - `JournalA11yTest`: 9 tests (what TalkBack reads: a journal row as one sentence, a milestone spend, the copy and campaign actions) | `JournalA11yTest` | proven by test |
| 152 | - `JournalLayoutTest`: 9 tests (what the journal screen shows: campaign chip, empty wallet versus no match, sent totals, export hash, check symbol hint, row and memo … | `JournalLayoutTest` | proven by test |
| 153 | - `MemoDirectionTest`: 10 tests (direction rule, outgoing and to-self amounts) | `MemoDirectionTest` | proven by test |
| 154 | - `MemoJournalCsvTest`: 11 tests (columns, RFC 4180 quoting, formula guard) | `MemoJournalCsvTest` | proven by test |
| 155 | - `MemoJournalCsvInjectionTest`: 4 tests (a tab or carriage return in front neutralized too; the `'` kept inside a quoted cell; only the cell's first character decides; … | `MemoJournalCsvInjectionTest` | proven by test |
| 156 | - `MemoJournalExportTest`: 8 tests (exported bytes and SHA-256, vectors checked against Python's `hashlib`) | `MemoJournalExportTest` | proven by test |
| 157 | - `MemoJournalMonthFuzzTest`: 5 tests (an empty month is its header and three zero totals; 31 days of 40 random rows give each mined row of the month once, on its first … | `MemoJournalMonthFuzzTest` | proven by test |
| 158 | - `MemoJournalMonthTest`: 11 tests (the monthly report: an empty month, incoming only, incoming and outgoing with a negative change, the month from local midnight to … | `MemoJournalMonthTest` | proven by test |
| 159 | - `MonthExportHashTest`: 2 tests (the hash shown under the report line is the SHA-256 of the exact bytes written, computed in the test with `MessageDigest`; another … | `MonthExportHashTest` | proven by test |
| 160 | - `Aq1VectorsTest`: 3 tests (every test vector of `docs/AQ1.md`) | `Aq1VectorsTest` | proven by test |
| 161 | - `Aq1ReferenceVectorsTest`: 4 tests (the 72 shared vectors of the fund's reference parser, also checked by the Zingo fork) | `Aq1ReferenceVectorsTest` | proven by test |
| 162 | - `Aq1MilestoneVectorsTest`: 3 tests (14 milestone spends of `aq1MilestoneVectors.json`, results from the fund's `core/memo.py` and `core/governance.py`; labels that are … | `Aq1MilestoneVectorsTest` | proven by test |
| 163 | - `DonorCodeQueryVectorsTest`: 2 tests (the 46 shared donor-search vectors, also checked by the Zingo fork) | `DonorCodeQueryVectorsTest` | proven by test |
| 164 | - `SharedVectorFilesPinTest`: 2 tests (count and SHA-256 of both shared vector files, pinned to the same values as in the Zingo fork) | `SharedVectorFilesPinTest` | proven by test |
| 165 | - `Aq1DonationMemoRoundTripTest`: 3 tests (memos built on Receive read back by the journal parser) | `Aq1DonationMemoRoundTripTest` | proven by test |
| 166 | - `ZcashTransactionMemosTest`: 5 tests (transaction details show every memo, also when an empty one comes first; all memos kept for the journal) | `ZcashTransactionMemosTest` | proven by test |
| 167 | - `ZcashMemoJournalMonthEntriesTest`: 2 tests (what the monthly report reads from the wallet: mined transactions from local midnight to local midnight, an unmined one … | `ZcashMemoJournalMonthEntriesTest` | proven by test |
| 168 | - `ZcashBlockDateTest`: 5 tests (Block Date of a birthday height past the newest SDK checkpoint, and a height beyond the tip dated in the future) | `ZcashBlockDateTest` | proven by test |
| 169 | - `ZcashNetworkSelectorTest`: 3 tests (testnet only in a debug build with the switch on; mainnet otherwise, and release builds ignore the switch) | `ZcashNetworkSelectorTest` | proven by test |
| 170 | - `CashierVectorsTest`: 7 tests (every case of `cashierVectors.json`: invoice memos built and parsed, read by the memo journal as a donation of the shop, tenge to ZEC … | `CashierVectorsTest` | proven by test |
| 171 | - `CashierMatchTest`: 16 tests (expiry, late and unconfirmed payments, paid twice, a duplicate listing, underpaid, the rate of issue, code normalization, a renamed shop, … | `CashierMatchTest` | proven by test |
| 172 | - `CashierLedgerTest`: 13 tests (the shop name kept as the memo needs it, order numbers, the block height of issue and expiry 12 blocks later, no order without a height, … | `CashierLedgerTest` | proven by test |
| 173 | - `CashierAmountBoundaryTest`: 7 tests (0.01 and 100 000 000 taken, one step past each refused; no sign or zero in any spelling; comma and point the same separator; only … | `CashierAmountBoundaryTest` | proven by test |
| 174 | - `CashierAmountTest`: 8 tests (tenge as typed: spaces, comma, two decimals, the limit; ZEC rounded up to the zatoshi, an amount below one zatoshi refused, zero or … | `CashierAmountTest` | proven by test |
| 175 | - `CashierTipTest`: 8 tests (5 and 10 % to the tiyn, no other percent, the total within the largest invoice, the memo and amount carry the total, a tip above a tenth … | `CashierTipTest` | proven by test |
| 176 | - `CashierAlertsTest`: 4 tests (the quiet signal with or without the voice, each with its own queue, no replay when turned on, off by default) | `CashierAlertsTest` | proven by test |
| 177 | - `CashierShareTest`: 5 tests (no invoice or product below the shop's minimum, the tip counted; the minimum off by default, kept in the ledger file and dropped if … | `CashierShareTest` | proven by test |
| 178 | - `CashierPaidOnlyByNotesTest`: 3 tests (paid by a received note with the order's memo; never paid with nothing received, a sent transaction, no memo, another code or … | `CashierPaidOnlyByNotesTest` | proven by test |
| 179 | - `CashierZeroValueNoteTest`: 3 tests (a 0 ZEC note with an order's memo pays nothing: the order stays Waiting and expires, a real payment is not held back or called … | `CashierZeroValueNoteTest` | proven by test |
| 180 | - `CashierDustNoteTest`: 7 tests (an order is paid once its mined payments reach the invoice: an unmined dust note does not hold it back, a dust note mined after expiry … | `CashierDustNoteTest` | proven by test |
| 181 | - `CashierSettlementEdgeTest`: 3 tests (a paid order whose payment a reorg undoes while a second payment makes it Overpaid is said again once mined; the reconciliation … | `CashierSettlementEdgeTest` | proven by test |
| 182 | - `CashierRemainderTest`: 6 tests (two partial payments add up to Paid, marked paid in parts; a partial payment stays Underpaid after expiry and a late remainder still … | `CashierRemainderTest` | proven by test |
| 183 | - `CashierRemainderEdgeTest`: 5 tests (every amount received from one zatoshi to one and a half invoices, at two rates, leaves exactly the order's own shortfall and a … | `CashierRemainderEdgeTest` | proven by test |
| 184 | - `CashierTotalsTest`: 3 tests (totals shown until hidden, the choice kept per shop; forgotten with the shop's other switches; the mask hides every figure) | `CashierTotalsTest` | proven by test |
| 185 | - `CashierDetectionAdversarialTest`: 9 tests (the order of the listing never changes the book; a transaction listed twice counts once and an unmined copy is never called … | `CashierDetectionAdversarialTest` | proven by test |
| 186 | - `CashierFundLinkTest`: 3 tests (the fund's link read with its address, amount and memo; the cashier sees it as no order of its own; a changed copy of it refused) | `CashierFundLinkTest` | proven by test |
| 187 | - `CashierAdversarialTest`: 12 tests (5 bugs found and fixed: an edited ZEC amount settled by dust, an order that cannot build its memo, a counter edited below the … | `CashierAdversarialTest` | proven by test |
| 188 | - `CashierZReportTest`: 10 tests (an overpaid order with mined payments counted as paid, the Z-report CSV row by row, no payer text in it, no cell that starts a formula, … | `CashierZReportTest` | proven by test |
| 189 | - `CashierReconcileTest`: 7 tests (the shift reconciliation: every payment of the day a paid order, a payment without an order counted apart by its amount, a payment … | `CashierReconcileTest` | proven by test |
| 190 | - `CashierShiftHoursTest`: 5 tests (the local times of the day's first and last orders: none on a day without orders, one order both first and last, orders around local … | `CashierShiftHoursTest` | proven by test |
| 191 | - `CashierZReportShareTextTest`: 3 tests (the Z-report's share text: the checksum line, then its record count; records counted as the file holds them, a product name … | `CashierZReportShareTextTest` | proven by test |
| 192 | - `CashierZReportFuzzTest`: 2 tests (3000 seeded random product names with quotes, commas, line breaks and a leading `=`, `+`, `-`, `@`, tab or `'` parse back from the … | `CashierZReportFuzzTest` | proven by test |
| 193 | - `CashierDayTest`: 8 tests (an order issued before midnight and paid after it, an invoice open at midnight, a late payment for yesterday's order, an unmined payment for … | `CashierDayTest` | proven by test |
| 194 | - `CashierRateTest`: 5 tests (the price's age checked at use, not at arrival; a price dated ahead of a phone whose clock is behind; no or no positive price; a tenge rate … | `CashierRateTest` | proven by test |
| 195 | - `CashierA11yTest`: 5 tests (what TalkBack reads for an order; the invoice link with amount, memo and label; no link on a transparent address) | `CashierA11yTest` | proven by test |
| 196 | - `CashierCannotSpendTest`: 4 tests (the cashier only on a viewing-key wallet; that account holds the key and its birthday only, is a watch account, and does not print … | `CashierCannotSpendTest` | proven by test |
| 197 | - `CashierLedgerStoreTest`: 12 tests (deleting a wallet removes its ledger, leftovers and voice switch, a voice switch another wallet still uses is kept, the orders are … | `CashierLedgerStoreTest` | proven by test |
| 198 | - `CashierNumberWordsTest`: 6 tests (0 to 999 999 999 in Kazakh, Russian and English words: 0, 1, 2, 5, 11, 21, 100, 101, 1000, 1500, 2000, 4200, 21 000, a million, the … | `CashierNumberWordsTest` | proven by test |
| 199 | - `CashierVoiceTest`: 11 tests (an overpaid order said with the invoice amount, the talking cashier's sentences, rounding to the whole tenge, only Paid and mined is … | `CashierVoiceTest` | proven by test |
| 200 | - `CashierVoiceStatesTest`: 5 tests (paid on time, late or overpaid says the invoice in Kazakh, Russian and English; waiting, expired, underpaid or unmined says nothing … | `CashierVoiceStatesTest` | proven by test |
| 201 | - `CashierAnnouncerTest`: 13 tests (an order is announced once and only on a change to Paid and mined seen live: not on screen open, not before the journal is read, not … | `CashierAnnouncerTest` | proven by test |
| 202 | - `CashierAnnounceQueueTest`: 5 tests (an announcement waits until it is said, in order, only while the order stays paid, at most 2 minutes, and is forgotten when the … | `CashierAnnounceQueueTest` | proven by test |
| 203 | - `CashierProductTest`: 10 tests (a product name trimmed, kept short and plain; products added only with a valid price and a distinct name; a tapped product issues an … | `CashierProductTest` | proven by test |
| 204 | - `CashierLinkCheckTest`: 9 tests (the invoice link reads back as its order; a link to another address refused even with the order's amount and memo; the order's memo … | `CashierLinkCheckTest` | proven by test |
| 205 | - `CashierLinkEdgeTest`: 9 tests (the same invoice written another way ZIP-321 allows passes: an amount with leading or trailing zeros, names in capitals, the address in … | `CashierLinkEdgeTest` | proven by test |
| 206 | - `CashierLinkCommandTest`: 4 tests (the links of live orders #9 to #12 and the #12 remainder, four links to this cashier that are not an invoice and ten the parser … | `CashierLinkCommandTest` | proven by test |
| 207 | - `CashierQrRoundTripTest`: 3 tests (each order and remainder link of the example file, encoded by ZXing at level Q, the level the cashier screen's QR library uses, and … | `CashierQrRoundTripTest` | proven by test |
| 208 | - `CashierLegacyOrderLateTest`: 3 tests (an order saved before heights were kept: a payment whose block time is its `expiresAt` is on time and one second later late; … | `CashierLegacyOrderLateTest` | proven by test |
| 209 | - `CashierBlockExpiryTest`: 9 tests (an order waits until the tip reaches its expiry height; moving the phone clock forward or back neither expires nor revives an order; … | `CashierBlockExpiryTest` | proven by test |
| 210 | - `CashierJournalTest`: 3 tests (payments read from before the oldest order; an incoming payment read however many rows the wallet has; outgoing and older transactions … | `CashierJournalTest` | proven by test |
| 211 | - `CashierBlocksTest`: 5 tests (the blocks a waiting invoice has left; no more than twelve after a reorg below its issue height; a settled order's confirmations; nothing … | `CashierBlocksTest` | proven by test |
| 212 | - `CashierShiftCheckTest`: 9 tests (the phone clock against the estimated tip time: plausible, behind the newest block, far past the estimate, not known without a block … | `CashierShiftCheckTest` | proven by test |
| 213 | - `CashierRefreshTest`: 2 tests (Refresh waits 30 seconds after the last one; a clock set back does not hold it) | `CashierRefreshTest` | proven by test |
| 214 | - `CashierRateSourceTest`: 4 tests (the price's age in whole minutes then hours; a price dated ahead within the skew and beyond it; the rate's date as the day in Almaty; … | `CashierRateSourceTest` | proven by test |
| 215 | - `CashierReceiverTest`: 5 tests (a transparent address is public; Sapling is shielded; a Unified address is shielded only with an Orchard or Sapling receiver; what … | `CashierReceiverTest` | proven by test |
| 216 | - `CashierCustomerDisplayTest`: 3 tests (a waiting order shows its amounts, number and QR only; a settled order shows Paid without a QR; nothing without an order, a … | `CashierCustomerDisplayTest` | proven by test |
| 217 | - `CashierStringFormatTest`: 2 tests (each of the 172 cashier and memo journal strings in all 11 languages with the English placeholders; each of the 38 that take … | `CashierStringFormatTest` | proven by test |
| 218 | - `CashierFeeHintTest`: 2 tests (the fee hint in every language with no amount; the fee does not change the invoice amount or label) | `CashierFeeHintTest` | proven by test |
| 219 | - `CashierReceiptTest`: 8 tests (a mined payment gives the buyer a receipt; each transaction followed by the block that mined it; the time is the newest payment's block … | `CashierReceiptTest` | proven by test |
| 220 | - `CashierReceiptFuzzTest`: 2 tests (3000 seeded random product names with bidi overrides and isolates, zero-width characters, controls, line breaks, lone surrogate … | `CashierReceiptFuzzTest` | proven by test |
| 221 | - `CashierReceiptPrivacyTest`: 7 tests (the exact lines of a paid, a paid-after-expiry and an overpaid receipt, and of one with the screen's block lines, whose only … | `CashierReceiptPrivacyTest` | proven by test |
| 222 | - `CashierRefundTest`: 2 tests (the extra is what came in above the invoice; no refund amount unless overpaid and mined) | `CashierRefundTest` | proven by test |
| 223 | - `MemoJournalCsvShareTest`: 5 tests (exports left from an earlier run deleted at start, an export is one file in the cache's export folder, replaces the last one, … | `MemoJournalCsvShareTest` | proven by test |
| 227 | - `PrivacyRulesTest`: 5 tests (the memo journal and cashier open no network connection; memo, request and rate code logs fixed text only; exports are written by two … | `PrivacyRulesTest` | proven by test |
| 228 | - `CashierNetworkSurfaceTest`: 3 tests (the cashier's code names no host; its data sources name exactly the eleven listed hosts; the order, link, receipt and Z-report … | `CashierNetworkSurfaceTest` | proven by test |
| 229 | - `CashierPaymentRulesTest`: 1 test (an order's state is built only in `CashierMatch.state`; no other code makes a status Paid, copies an order with another status or … | `CashierPaymentRulesTest` | proven by test |
| 231 | The tenge rate loads when the app starts, not only on a manual refresh; the memo and label fields keep keyboard focus while typing; and the memo journal opened while the … | `JournalSourceTest` | proven by test |
| 235 | - Tenge prices use the National Bank of Kazakhstan USD rate as a display fallback; a transaction always carries the coin amount, and a tenge amount typed in Send is … | `FallbackFiatRatesTest`, `NationalBankRequestTest` | proven by test |
| 236 | - Historical fiat values in tenge convert prices from the last 24 hours only, so an old transaction never shows a tenge value computed at today's rate. | `FallbackFiatRatesTest.olderHistoricalValue_isUnknownNotRecalculatedAtTodaysRate` | proven by test |
| 237 | - The tenge rate loader retries after 5 s, 30 s and 2 min (`MarketKitWrapper.RATE_RETRY_DELAYS_MS`; the delays are not tested) and keeps the last good rate for 12 hours … | `FallbackFiatRatesTest` | proven by test |
| 238 | - Tenge amounts are written as in Kazakhstan, with the sign after the number: `12 461 ₸`, `1,43 млрд ₸`. The number follows the app language (in Kazakh: decimal comma, … | `CurrencySymbolPlacementTest`, `FiatAmountSymbolTest` | proven by test |
| 239 | - Receive addresses of Zcash wallets are unified addresses with the Orchard receiver (`ZcashAdapter`; not tested): from NU8, ZIP 219 closes Sapling deposits … | `ZcashSaplingDepositTest` | proven by test |
| 240 | - The memo journal reads the newest 1000 transactions, incoming and outgoing (`MemoJournal.MAX_ENTRIES`). | `MemoJournalTest` | proven by test |
| 241 | - The `ZCASH_TESTNET` build field exists in debug builds only; `./gradlew :app:checkReleaseHasNoTestnetSwitch` guards release builds. | the command named in the line | checked by command |
| 242 | - Kazakh covers every string of the app (1939 of 1939, `walletkit/src/main/res/values-kk/`, `LocaleType.Kk` in `LocaleHelper.kt`); `values-kk` uses the single plural … | `check_translations.py` | checked by command |
| 243 | - Every string the fork adds ships in English, Kazakh and all nine upstream languages (de, es, pt-BR, fa, fr, ko, ru, tr, zh); `.github/scripts/check_translations.py` … | the command named in the line | checked by command |
| 247 | - **AQ1 donation memo.** The Set Amount dialog of a shielded Zcash address has a "Fund campaign (optional)" field above the memo. With a valid campaign slug (1 to 48 … | `Aq1DonationMemoTest`, `RequestConfirmTest` | proven by test |
| 248 | - **Byte counter.** The counter under the memo counts the UTF-8 bytes of the memo as it will be sent, campaign and donor code included, against the 512-byte limit of a … | `ZcashMemoBytesTest` | proven by test |
| 249 | - **Amount input.** The amount field takes ASCII digits and one decimal separator; `,` is read as `.`. A Zcash request keeps at most 8 decimal places, the precision of a … | `RequestAmountInputTest` | proven by test |
| 250 | - **Tenge rate notice.** With tenge as the base currency, the app loads the National Bank of Kazakhstan rate with retries; if no rate can be loaded, a grey line with an … | `FallbackRateStatusTest`, `FiatRateNoteTest` | proven by test |
| 252 | Code: `walletkit/.../core/utils/` (`ZcashRequestUri`, `Aq1DonationMemo`, `RequestAmountInput`, `AddressUriParser`) and `walletkit/.../modules/receive/` … | `AddressUriParserAmountTest`, `Aq1DonationMemoTest`, `CurrencySymbolPlacementTest`, `FallbackFiatRatesTest`, `FallbackRateStatusTest`, `FiatAmountSymbolTest`, `FiatRateNoteTest`, `ReceiveRequestGateTest`, `RequestAmountInputTest`, `RequestConfirmTest`, `ZcashMemoBytesTest`, `ZcashPaymentUriTest`, `ZcashRequestAmountTest`, `ZcashRequestUriTest`, `ZcashUriAmountTest`, `ZcashUriDuplicateParamsTest`, `ZcashUriRulesTest` | proven by test |
| 256 | A wallet created from a Unified Full Viewing Key shows a **Memo journal** row on the ZEC balance page. The screen lists the wallet's shielded transactions, incoming and … | `MemoJournalTest`, `ZcashTransactionMemosTest`; screenshots 11 to 19 | proven by test |
| 258 | **By campaign** lists each AQ1 campaign among the visible rows: how many of them it has, what it received and what it spent, each amount shown only when it is not zero. … | `MemoJournalTest`, `JournalA11yTest.campaignTapNarrowsOrWidens` | proven by test |
| 260 | **Export CSV** writes the visible rows and computes SHA-256 of the exact bytes written. The share sheet text is the `sha256sum` line of the file, and the journal header … | `MemoJournalExportTest`, `MemoJournalCsvShareTest` | proven by test |
| 262 | **Monthly report** (the line under the totals) picks a month with its arrows (shown and read aloud by its name in the app language), up to the current one, and exports … | `MemoJournalMonthTest`, `ZcashMemoJournalMonthEntriesTest`; the screen line is not run in a test or on a device | proven by test |
| 264 | Once a month's report is shared, its SHA-256 appears under the line while that month is picked (the first and last 8 hex digits; a tap copies all 64), and the share text … | `MonthExportHashTest` (the hash and its month); the line on screen and the copy on tap are Compose code, not run by a test; `shasum -a 256 -c` on a checksum line run by hand | proven by test |
| 266 | The wallet that watches the journal also issues the requests: Receive of a watch-only Zcash wallet has Set Amount with the Fund campaign field, since a ZIP-321 request … | `ReceiveRequestGateTest` | proven by test |
| 268 | Memos in the Ashyq Qor format (`AQ1\|slug\|CODE\|note`, and the vote, anchor and spend variants of the Ashyq Qor draft `docs/ZIP_DRAFT_PUBLIC_FUND_MEMOS.md`, summed up … | `FundMemoTest`, `Aq1VectorsTest` | proven by test |
| 270 | - **Direction rule.** Anyone can send the fund a transaction with any memo, but only the spending key creates an outgoing one. So donations and votes count on incoming … | `MemoDirectionTest` | proven by test |
| 271 | - **Kind filter.** One button cycles All, Donations, Votes and Spends. It combines with the search, and the totals, the campaign rows and the CSV export follow the rows … | `MemoJournalTest.kindAndQueryAreCombined` | proven by test |
| 272 | - **Campaign totals.** Campaigns in "By campaign" are sorted by the sum received, then the sum spent. | `MemoJournalTest.campaignTotalsGroupBySlugLargestSumFirst` | proven by test |
| 273 | - **Several AQ1 memos in one transaction.** The row lists every memo with its own badge. Its amount counts once, under the campaign of its first fund memo, so the … | `MemoJournalTest`, `JournalLayoutTest.memoLinesOfEveryKind` | proven by test |
| 274 | - **Parity with the fund's parser.** `FundMemoParityTest` checks AQ1 edge cases (leading and trailing NUL bytes, control and non-ASCII whitespace around donor codes, … | `Aq1ReferenceVectorsTest`, `FundMemoParityTest` | proven by test |
| 275 | - **CSV export.** The share button writes the visible rows to `memo-journal-.csv` in the app cache and opens the Android share sheet. Columns: `txid, date, direction, …` | `MemoJournalCsvTest`, `MemoJournalCsvShareTest` | proven by test |
| 276 | - **Find my donation.** The search takes the donor code as the receipt writes it (`E90Q-WA2D-Q`), typed or pasted: case, spaces and dashes do not matter, the check … | the command named in the line | checked by command |
| 277 | - **Tap to copy.** A tap or long press on a row copies its donor code (the txid when the row has none) and shows "Copied". | `JournalA11yTest.tapCopiesTheDonorCodeOrTheTransactionId`; recording | proven by test |
| 278 | - **Accessibility.** TalkBack reads each journal row as one sentence ("Donation, baspana-almaty, 7KQ2M9XD, Received 0.05 ZEC, 3 confirmations") with its copy action … | `JournalA11yTest`; not run with TalkBack on a device | proven by test |
| 282 | Checked on the Android emulator with a debug testnet build and the public Ashyq Qor fund key (screenshots 11–19 and both recordings): the four incoming payments and the … | emulator run (HOW_WE_TESTED.md) | proven live |
| 292 | JDK 17 or newer and the Android SDK are needed (the last test run, with JDK 21, is recorded in Tests). Debug builds can watch a testnet viewing key with … | `walletkit/build.gradle.kts` | checked by command |
| 296 | Each `pr2/*` branch is cut from upstream `develop` at `7427c0698` (18 Dec 2026) and holds one part of this fork, ready to be proposed to upstream as its own pull … | the command named in the line | checked by command |
| 300 | \| `pr2/memo-journal` \| `b7380c7d9` \| 6 \| every memo of a Zcash transaction; the AQ1 fund memo parser with its direction rule and the 72 shared vectors … | `git log` of the branch | checked by command |
| 301 | \| `pr2/zcash-request` \| `da19e0f04` \| 2 \| `zcash:` links read as ZIP 321 defines them (memo, label, message, duplicate parameters, amount grammar and cap, `req-`); … | `git log` of the branch | checked by command |
| 302 | \| `pr2/tenge` \| `7ec82954d` \| 4 \| KZT as base currency with the National Bank of Kazakhstan rate as a fallback, retries and the rate notice under the balance; tenge … | `git log` of the branch | checked by command |
| 303 | \| `pr2/kazakh-locale` \| `e5bd7e2d2` \| 2 \| the Kazakh translation of every string, and Kazakh in the language list with its flag \| | `git log` of the branch | checked by command |
| 305 | The debug-only Zcash testnet switch stays in `kazakhstan-edition`. The `pr/memo-journal`, `pr/kazakh-locale` and `pr/debug-testnet` branches and the single-commit … | `git branch -a` | checked by command |
| 307 | `kazakhstan-edition` is the whole fork. The `night/*` branches are its work steps, all merged into it except `night/per-output`, an alternative split of donations by … | `git branch --merged` | checked by command |
| 315 | Debug build (pre-release): build-weekend-2026-rc4 | GitHub release page | checked by command |
| 317 | - `unstoppable-kazakhstan-debug-testnet.apk`: built on 19 Dec 2026 from `5693d9d41` with `-PzcashTestnet=true`. Zcash on testnet with a ZCASH TESTNET label; holds the … | txid ac8711fc… | proven live |
| 321 | The older rc1 (18 Dec, `0745f2dac`) also has a mainnet APK and no cashier. | GitHub release page | checked by command |

## [docs/CASHIER.md](CASHIER.md)

| Line | Claim | Where shown | Status |
|---|---|---|---|
| 3 | A shop's cashier phone runs a **watch-only** Zcash wallet, made from the shop's Unified Full Viewing Key (UFVK). On it the cashier types an amount in tenge, shows the … | `CashierCannotSpendTest`, `CashierMatchTest`; live payments #7 to #12 | proven by test |
| 13 | Using a viewing key to keep a business's books is the subject of the Zcash Community Forum thread "Viewing Keys for Business Accounting" (topic 56300). Other tools that … | names a forum thread by title and topic number; not linked, its content not checked | stated only; the doc says so |
| 20 | At the top of the cashier screen five lines say whether the phone is ready for a shift (`CashierShiftCheck`). Each is green (✓), red (✕) or grey (•, not known yet), … | `CashierShiftCheckTest` | proven by test |
| 27 | \| Phone clock \| within 2 hours of the newest mined transaction's block time, and not past the tip's time estimated from that block (75 s a block) by more than 2 hours … | `CashierShiftCheckTest` | proven by test |
| 28 | \| ₸ rate \| the National Bank rate is usable (at most 3 days old) \| missing or older \| | `CashierShiftCheckTest`, `CashierRateTest` | proven by test |
| 29 | \| ZEC price \| priced at most 4 minutes ago, not more than a minute ahead \| missing, older, or dated ahead \| | `CashierShiftCheckTest.thePriceIsFreshForFourMinutesAndNotDatedAhead` | proven by test |
| 30 | \| Voice \| the speech engine is ready with a Kazakh, Russian or English offline voice \| no such voice; grey while the switch is off or the engine starts \| | `CashierShiftCheckTest.theVoiceIsReadyOnlyWithALanguage` | proven by test |
| 31 | \| Synced \| the wallet reports *Synced* \| anything else \| | `CashierShiftCheckTest.theRowsComeInOrderWithTheirMarks` | proven by test |
| 33 | A closer clock check runs too (`CashierShiftCheck.clockOff`): while the wallet is synced and its newest block with a time is at most 12 blocks (about 15 minutes) below … | `CashierShiftCheckTest` | proven by test |
| 43 | The lines inform; they block nothing by themselves. What blocks an invoice stays as described below (no current rate, no known tip, a public address). That a red line … | not shown (says so: read from the code) | stated only; the doc says so |
| 49 | The invoice reuses the AQ1 donation shape (`docs/AQ1.md`) instead of a new format: | `CashierVectorsTest.theJournalReadsEveryInvoiceMemoAsADonationOfTheShop` | proven by test |
| 51 | AQ1\|\|\|# KZT AQ1\|dukeni-almaty\|7KQ2M9XD\|#42 1250.5 KZT | `CashierVectorsTest` | proven by test |
| 56 | \| shop \| the shop's name as an AQ1 slug: 1 to 48 characters of `a-z`, `0-9` and `-`, typed once on the cashier screen \| | `CashierLedgerTest.theShopIsKeptAsTheMemoNeedsIt` | proven by test |
| 57 | \| CODE \| the invoice code: 8 Crockford base32 characters (40 bits) from `SecureRandom`, new for every order, never reused in the wallet's ledger \| | `CashierLedgerTest.aCodeIsNeverUsedTwice`, `DonorCodeSourceTest` | proven by test |
| 58 | \| note \| `# KZT`, the amount with at most two decimals and no trailing zeros \| | `CashierVectorsTest` | proven by test |
| 62 | - The wallet's own parser (`FundMemo.parse`) already reads it, and so does every implementation that passes the shared AQ1 vectors (the fund's Python parser, the Zingo … | `FundMemoTest` | proven by test |
| 65 | - The memo journal of the same watch-only wallet shows every invoice payment with no extra code: the shop appears under *By campaign* with its total, the search finds a … | `CashierVectorsTest.theJournalReadsEveryInvoiceMemoAsADonationOfTheShop`, `MemoJournalTest` | proven by test |
| 69 | - The code, not the order number, is the match key. Order numbers are small and guessable; the code is 40 random bits, so a customer cannot pay "order 41" by typing a … | `CashierLedgerTest` | proven by test |
| 75 | `OrderMemo.build` / `OrderMemo.parse` are the builder and parser; the vectors are in `walletkit-chain-zcash/src/test/resources/cashierVectors.json`. | CashierVectorsTest | proven by test |
| 80 | Under the issue form the cashier keeps a short product list (up to 20): a name (1 to 40 characters, no control characters and none that hide or reorder text, no half of … | `CashierAmountBoundaryTest`, `CashierProductTest` | proven by test |
| 98 | Under the shop name the cashier may set the shop's minimum invoice in tenge (empty: none, the default). An invoice below it, tip included, is not issued: the amount … | `CashierShareTest` | proven by test |
| 108 | Below the link check, the shop's own link: a ZIP-321 request with the shop's shielded address and its name as the label, and nothing else (`zcash:?label=`), for social … | `CashierShareTest` | proven by test |
| 118 | An eye button next to the day's summary hides the day's totals while a customer may see the screen: the paid count and the tenge and ZEC totals show `•••`, and the shift … | `CashierTotalsTest` | proven by test |
| 128 | Before the invoice is issued the cashier can add a tip: *No tip*, *+5%* or *+10%* above the Issue button (`CashierTip`). The tip is a share of the typed amount or the … | `CashierTipTest` | proven by test |
| 143 | - The cashier types tenge (0.01 to 100 000 000 ₸, two decimals, `,` or `.`, the digits 0 to 9; thousands may be grouped with a space, a no-break or a narrow no-break … | `CashierAmountBoundaryTest`, `CashierAmountTest` | proven by test |
| 150 | - The ZEC amount is `tenge / rate`, rounded **up** to the next zatoshi, so rounding never pays the shop less than it asked; the line under the amount then says *rounded … | `CashierRateTest`, `FallbackFiatRatesTest` | proven by test |
| 163 | - **Where the rate comes from.** Under the amount a grey line names both sources and their age: *ZEC price: price server, 2 min ago; ₸ rate: National Bank of Kazakhstan, … | `CashierRefreshTest` | proven by test |
| 172 | - The rate is **fixed in the order at the moment of issue**. Matching, the tolerance and the tenge value of what came in all use that rate, whatever the rate does later. | `CashierMatchTest.theRateOfIssueDecidesNotTheRateOfToday`, `CashierDetectionAdversarialTest.aRateThatMovedAfterIssueChangesNothing` | proven by test |
| 174 | - An invoice holds its rate for **12 blocks**, about 15 minutes at Zcash's 75-second block target, counted from the chain tip the wallet knows at the moment of issue … | `CashierLedgerTest`, `CashierMatchTest` | proven by test |
| 180 | - A payment that still arrives pays the order and is marked *Paid after expiry*, so the cashier decides. *Late* is judged by the block the payment was mined in (after … | `CashierMatchTest` | proven by test |
| 184 | - While the wallet does not know the tip (after a restart offline, before the SDK has the height), the phone's clock decides instead: an unpaid order is *Expired* 15 … | `CashierBlockExpiryTest.whileTheTipIsUnknownTheClockDecidesExpiry` | proven by test |
| 194 | - **Blocks on the order row** (`CashierBlocks`): a waiting order says *blocks left: about 7 (~9 min)* (its expiry height minus the tip, at 75 s a block, never more than … | `CashierBlocksTest` | proven by test |
| 199 | - An unmined transaction has no block time; the wallet dates it with the phone's clock at every reading, a time that moves. The cashier takes no time for it at all: an … | `CashierMatchTest` | proven by test |
| 208 | Pure functions in `CashierMatch` (tests: `CashierMatchTest`, `CashierVectorsTest`). Input: the orders of the day and the memo journal's entries of the wallet. | `CashierMatchTest`, `CashierVectorsTest` | proven by test |
| 211 | **A screenshot is not a payment.** An order turns *Paid* only from a note this wallet received with the order's memo; nothing the cashier is shown or types can mark it … | `CashierPaidOnlyByNotesTest`, `CashierPaymentRulesTest` | proven by test |
| 219 | The orders of the day (`CashierDay.book`, tests: `CashierDayTest`) are those issued that day, and the earlier ones the day still has business with: an order with a … | `CashierDayTest` | proven by test |
| 229 | - Only **incoming** transactions count. A transaction listed twice counts once (by txid), and which copy counts does not depend on the order of the listing: if one copy … | `CashierDetectionAdversarialTest` | proven by test |
| 238 | - The cashier reads **every** incoming transaction mined since two days before its oldest kept order (and every unmined one), not the memo journal's newest 1 000 rows: … | `CashierJournalTest` | proven by test |
| 243 | - A note of **0 ZEC** with an order's memo is no payment of it. The memo is on the QR, and such a note costs only a fee to send; it changes nothing: the order is not … | `CashierZeroValueNoteTest` | proven by test |
| 249 | - **The mined payments decide.** An order is *Paid ✓* once its mined payments, in block order, reach the invoice (within half a tenge). A payment still unmined next to … | `CashierDustNoteTest` | proven by test |
| 259 | - A payment pays the order with **the same shop and code**. Codes are compared in the normalized form, so `7kq2-m9xd-f` pays `7KQ2M9XD`. | `CashierMatchTest.aPaymentNamingTheCodeInAnotherCaseOrWithTheCheckSymbolPays` | proven by test |
| 261 | - *Paid* when what came in is within half a tenge of the invoice at the rate of issue, and never less than one zatoshi (`CashierAmount.tolerance`); *Underpaid* / … | `CashierAmountTest` | proven by test |
| 264 | - **Paid twice**: two transactions for one order add up, so the order shows *Overpaid* and *Paid twice*. Two halves of one invoice add up to *Paid*, marked *Paid in … | `CashierMatchTest.paidTwiceIsOverpaidAndFlagged`, `CashierRemainderTest.twoPartialPaymentsAddUpToPaid` | proven by test |
| 266 | - **Remainder of an underpaid order.** An *Underpaid* order's card says *Short by X ZEC (≈ Y ₸). Do not hand over the goods yet.* (tenge at the rate of issue) and offers … | `CashierRemainderTest` | proven by test |
| 272 | invoice. A remainder paid after the invoice's blocks ran out still adds up and is marked late. The remainder is always the order's own shortfall, never more: for every … | `CashierRemainderEdgeTest`, `CashierRemainderTest` | proven by test |
| 278 | - **Overpaid counts as paid** once the mined payments reach the invoice: the customer paid at least the invoice, so the order shows *Overpaid ✓* (still red, with what … | `CashierVoiceTest`, `CashierZReportTest` | proven by test |
| 284 | - **Waiting for confirmation**: an order paid in full by a payment that is not mined yet shows *Waiting for confirmation* (yellow, no check mark), never *Paid*: an … | `CashierMatchTest.anUnminedPaymentIsPaidButNotConfirmed`; seen live (order #10 recording) | proven by test |
| 289 | - **Payment without an order** is listed under *Payments without an order*, with the reason: *No order with this code* (this shop, unknown code), *Memo names another … | `CashierMatchTest`, `CashierDayTest`; seen live (txid `37dad241…`) | proven by test |
| 295 | - One transaction that names several orders gives each order the value of its own outputs when the SDK knows them; otherwise the first order takes the whole amount. … | `CashierMatchTest` | proven by test |
| 308 | Once an order is paid in full (or more) and every payment of it is mined, the current invoice shows a receipt for the buyer (`CashierReceipt`): | `CashierReceiptTest` | proven by test |
| 321 | - One *Transaction* line per payment, the id shortened to its first and last 8 characters, then *Block* with the height of the block that mined it (the payment's height … | `CashierReceiptPrivacyTest.anOverpaidOrderWithATipAndAProductListsEachTransactionShortened` | proven by test |
| 328 | - **Share** sends this text through the system share sheet, as the invoice link is shared; **Show QR** draws a QR code of the same text for the buyer's camera. Nothing … | `CashierReceiptPrivacyTest` (text); share sheet and "nothing is saved": read from the code (says so) | stated only; the doc says so |
| 332 | - It never carries the shop's address, the payment link, the memo or the invoice code: it says what was paid, not where to pay or how to match a payment … | `CashierReceiptTest` | proven by test |
| 335 | - No receipt while a payment is unmined, for an underpaid order, or for an order paid together with other orders by one transaction (its split is a guess the cashier … | `CashierReceiptTest.noReceiptBeforeThePaymentIsMinedOrWhileUnderpaid`, `CashierReceiptTest.noReceiptForAPaymentSharedWithOtherOrders` | proven by test |
| 337 | - The product name is the one text on it the cashier typed. 3000 seeded random names mixing bidi overrides and isolates, zero-width characters, controls, line breaks, … | `CashierReceiptFuzzTest` | proven by test |
| 347 | - **Show to customer** under the current invoice turns the whole screen to the buyer (`CashierCustomerDisplay`): the order number and product, the tenge amount large, … | `CashierCustomerDisplayTest` | proven by test |
| 355 | - **Screen kept on** while the invoice QR, the remainder QR or the customer display is shown (`KeepScreenOn`: the view's keep-screen-on flag, no permission), so the … | says it is not covered by tests | states a limit |
| 358 | - **Network fee.** Under the QR: the customer's wallet adds a small network fee on top of the amount. No number is given: the app has no ZIP-317 fee constant of its own; … | `CashierFeeHintTest` | proven by test |
| 361 | - **Refund of an overpaid order.** Once an *Overpaid* order's payments are mined, the invoice shows how much came in above it (`CashierRefund.extra`) with *Copy amount*, … | `CashierRefundTest` | proven by test |
| 370 | A QR code taped over the cashier's screen, or an invoice link edited after it was shared in a chat, sends the customer's money elsewhere. Two checks (`CashierLinkCheck`, … | `CashierLinkCheckTest` | proven by test |
| 374 | - **The invoice's own link.** Before the QR is drawn, or the link can be copied or shared, the link the cashier built is read back with the wallet's own ZIP-321 parser … | `CashierLinkCheckTest.theInvoiceLinkReadsBackAsItsOrder`, `CashierAdversarialTest.aLinkForAnotherAddressOrAnEditedLinkIsNeverShown` | proven by test |
| 379 | - **Check a payment link.** Under the current invoice the cashier can paste a link said to be theirs (one a customer shows, or one sent earlier). The answer stays on … | `CashierLinkCheckTest` | proven by test |
| 382 | - *pays another address, not this cashier: the QR code or link may have been swapped*; | `CashierLinkCheckTest.aLinkToAnotherAddressIsRefusedEvenWithTheOrdersAmountAndMemo` | proven by test |
| 383 | - *names order #n, but its amount or memo differ from the order* (the memo is compared whole, so an edited note or tenge amount is caught too); | `CashierLinkCheckTest.aLinkWithTheOrdersCodeButAnotherNoteIsChanged` | proven by test |
| 385 | - *pays this cashier but names no order of this phone*; | `CashierLinkCheckTest.aLinkToThisCashierNamingNoOrderIsNoOrder` | proven by test |
| 386 | - *not a Zcash payment link this wallet accepts* (also every link the ZIP-321 rules refuse); | `CashierLinkCheckTest.whatIsNotAnAcceptedZcashLinkIsNotALink` | proven by test |
| 387 | - *this wallet's address is not ready yet, so the link cannot be checked* while the wallet has not given its address yet: still refused, only not called another address … | `CashierLinkCheckTest` | proven by test |
| 390 | - only an exact match says *order #n as issued*; a link asking exactly what an *Underpaid* order still misses, with that order's memo, says *the remainder of order #n* … | `CashierLinkCheckTest.theInvoiceLinkReadsBackAsItsOrder` | proven by test |
| 394 | What is compared is the address, the amount and the memo; the label and the message are text for people and change nothing that is paid, so they are not compared. The … | `CashierLinkEdgeTest` | proven by test |
| 402 | Limits: the cashier's own address is the wallet's receive address, which is the same on every invoice, so an older link of this wallet passes; only the orders kept on … | not shown | states a limit |
| 410 | The share button of the day's summary writes `z-report--.csv` with the memo journal's export code: UTF-8 with BOM, RFC 4180, CRLF, and the SHA-256 of the exact bytes in … | `CashierZReportTest.theSameDayGivesTheSameBytesAndHash`, `MemoJournalCsvShareTest`; export seen on the emulator | proven by test |
| 421 | \| row \| `order` or `unmatched` \| | `CashierZReportTest.theReportListsOrdersThenUnmatchedPayments` | proven by test |
| 422 | \| order, shop, code \| the order; for an unmatched payment, the shop and code its memo names, if any \| | `CashierZReportTest` | proven by test |
| 423 | \| issued_at \| ISO 8601 UTC; for an unmatched payment the block time \| | `CashierZReportTest` | proven by test |
| 424 | \| status \| `waiting`, `expired`, `paid`, `underpaid`, `overpaid`; for unmatched rows `unknown_order`, `wrong_shop`, `no_order_memo`, `shop_not_set` \| | `CashierZReportTest` | proven by test |
| 425 | \| amount_kzt, rate_kzt_per_zec, expected_zec \| the invoice and its rate of issue \| | `CashierZReportTest` | proven by test |
| 426 | \| paid_zec \| the sum of its payments \| | `CashierZReportTest` | proven by test |
| 427 | \| paid_kzt_at_issue_rate \| `paid_zec × rate_kzt_per_zec`, to the tiyn \| | `CashierZReportTest` | proven by test |
| 428 | \| confirmed \| `yes` when every payment is mined, or the mined ones already reach the invoice \| | `CashierZReportTest.anOrderPaidByAnUnminedPaymentIsNotCountedAsPaid` | proven by test |
| 429 | \| txids \| its payments, separated by `;` \| | `CashierZReportTest` | proven by test |
| 430 | \| product \| the product it was issued for, empty for a typed amount or an unmatched row; added after `txids` so the columns before it keep their places. A name … | `CashierZReportTest.theProductAndTheTipAreTheLastColumnsAndTheOldColumnsKeepTheirOrder` | proven by test |
| 431 | \| tip_kzt \| the tip included in `amount_kzt`, empty without one and for unmatched rows; the last column \| | `CashierTipTest.theZReportHasTheTipAsItsLastColumn` | proven by test |
| 433 | The report never contains memo text written by a payer, so nothing in it can start a spreadsheet formula. The day runs from local midnight on the phone. | `CashierZReportTest.theMemoTextNeverReachesTheReport`, `CashierZReportTest.theDayRunsFromLocalMidnight` | proven by test |
| 436 | **First and last order.** Under the day's summary the cashier shows *First order 09:12, last order 18:40*: when the day's first and last orders were issued (not paid), … | `CashierShiftHoursTest` (the times, the day, the order); the line under the summary is Compose code, not run by a test | proven by test |
| 442 | **Shift report QR.** Under the day's summary, *Show QR* builds one QR code for the accountant (`CashierShiftQr`), as text: | `CashierShareTest.theShiftQrHasTheDaysFiguresAndTheReportsHashButNoAddressMemoCodeOrTxid` | proven by test |
| 445 | Z-report shop: dukeni-almaty date: 2026-12-19 orders: 12 paid: 10 first_order: 09:12 last_order: 18:40 total_kzt: 25000 total_zec: 0.1 csv_sha256:  | `CashierShareTest` | proven by test |
| 456 | The figures are those of the day's summary (*paid*: orders paid and mined; the totals: what came in for the day's orders, at each order's rate of issue), and the hash is … | `CashierShareTest`, `CashierShiftHoursTest` | proven by test |
| 464 | Under the day's figures, one line compares the day's paid orders with the incoming payments the viewing key sees (`CashierReconcile`): | `CashierReconcileTest` | proven by test |
| 467 | Paid orders: 2 (0.03 ZEC) · Payments without an order: 1 (0.5 ZEC) | `CashierReconcileTest.everyPaymentOfTheDayIsAPaidOrder`, `CashierReconcileTest.aPaymentWithoutAnOrderIsCountedApartByItsAmount`; the screen line not seen on a device | stated only; the doc says so |
| 469 | - *Paid orders*: orders of the day's book that are paid and mined, each counted once however many payments it took (an Underpaid order paid up by its remainder is one), … | `CashierReconcileTest.anUnderpaidOrderPaidUpByItsRemainderIsOnePaidOrder`, `CashierReconcileTest.aWaitingOrUnderpaidOrderIsNotAPaidOrderAndItsPaymentIsNotAnOrdersStranger` | proven by test |
| 473 | - *Payments without an order*: incoming payments of the day that pay no order of the book, as a count and a ZEC total; no address, memo or txid (the Z-report rows list … | `CashierReconcileTest.aPaymentWithoutAnOrderIsCountedApartByItsAmount` (CashierReconciliation holds counts and amounts only) | proven by test |
| 475 | - A payment is the day's when it was mined between local midnight and the next; an unmined one is left out until mined, and a transaction listed twice counts once. | `CashierReconcileTest.aPaymentOfAnotherDayOrNotMinedYetIsLeftOut`, `CashierReconcileTest.aPaymentListedTwiceCountsOnce` | proven by test |
| 477 | - A paid order with a payment the wallet no longer sees is a red line, *Paid orders whose payment the wallet no longer sees*. An order turns paid only from a payment the … | `CashierReconcileTest.aPaidOrderWhosePaymentTheWalletNoLongerSeesIsMissing`; the red line is Compose code | stated only; the doc says so |
| 480 | - The amounts are masked by *Hide totals*; the red line is not, as it carries only a count. | `CashierReconcileLine` (Compose code, read; not covered by tests) | stated only; the doc says so |
| 482 | Tests: `CashierReconcileTest` (all match, a payment without an order, a duplicate listing, underpaid then its remainder, another day's and an unmined payment, an … | `CashierReconcileTest` | proven by test |
| 489 | Like the payment speakers Kazakh shops keep next to the bank QR, the phone says aloud that a payment came in and how much, so the cashier does not have to look at the … | `CashierVoiceTest`; not heard on a device | proven by test |
| 494 | \| Kazakh \| Төлем қабылданды. Бір мың бес жүз теңге. \| | `CashierVoiceTest.theSentencesOfTheExamples` | proven by test |
| 495 | \| Russian \| Оплата получена. Тысяча пятьсот тенге. \| | `CashierVoiceTest.theSentencesOfTheExamples` | proven by test |
| 496 | \| English \| Payment received. One thousand five hundred tenge. \| | `CashierVoiceTest.theSentencesOfTheExamples` | proven by test |
| 498 | - **When.** An order is announced when the open cashier screen sees it turn *Paid* with every payment mined, also when the payment came after the invoice expired (*Paid … | `CashierAnnouncerTest`, `CashierSettlementEdgeTest` | proven by test |
| 510 | - **Not lost, not late.** What settles while the speech engine is still starting, or while another screen covers the cashier, waits in a queue and is said when the … | `CashierAnnounceQueueTest` | proven by test |
| 517 | - **What.** "Payment received" and the invoice's amount in tenge, as the cashier typed it, rounded to the whole tenge and said in words: *Paid* means what came in is … | `CashierVoiceStatesTest`, `CashierVoiceTest` | proven by test |
| 525 | - **Numbers in words.** `CashierNumberWords` says 0 to 999 999 999 in Kazakh, Russian and English (Russian: *тысяча / тысячи / тысяч*, feminine *одна, две тысячи*; … | `CashierNumberWordsTest` | proven by test |
| 528 | - **Language.** The app's language when it is Kazakh, Russian or English and the phone has a voice for it; otherwise Kazakh, then Russian, then English, the first the … | `CashierVoiceTest.theAppLanguageWinsWhenItHasAVoice`, `CashierVoiceTest.otherwiseKazakhThenRussianThenEnglish` | proven by test |
| 532 | - **The switch.** *Announce payments aloud* under the Issue button, on by default, kept per shop name in the app's private preferences (`cashier_voice`). The default is … | `CashierLedgerStoreTest.theVoiceSwitchOfAShopAnotherWalletStillUsesIsKept`; "on by default": read from the code (says so) | stated only; the doc says so |
| 535 | - **Lifetime.** Android's `TextToSpeech` is created when the cashier screen opens with the switch on, and shut down when the screen closes or the switch is turned off … | not shown (`TextToSpeech` calls are not tested; says so under Not covered) | stated only; the doc says so |
| 543 | For a noisy market or a quiet café, the switch *Quiet signal* under the voice switch makes the phone vibrate briefly and the screen flash green once when an order is … | `CashierAlertsTest` | proven by test |
| 554 | Known limit: a payment that arrived while the screen was closed but that the wallet only finds while it catches up after the screen opened is announced then, since the … | not shown | states a limit |
| 561 | Orders live in the app's private files, `cashier/.json`, written through a temporary file and a rename; if a save stops after the old file was removed, the next start … | `CashierAdversarialTest`, `CashierLedgerStoreTest`, `CashierLedgerTest` | proven by test |
| 584 | When the wallet is deleted (Manage Wallets), its ledger file, a temporary file left by a crash and every `.damaged` copy are deleted with the wallet's Zcash data, and so … | `CashierDetectionAdversarialTest` | proven by test |
| 598 | **The cashier device cannot spend.** The Cashier entry exists only on a wallet of type `ZcashViewingKey`, a wallet imported from a UFVK (Manage Wallets > Watch Wallet). … | `CashierCannotSpendTest` | proven by test |
| 605 | **What the viewing key reveals.** A full viewing key shows everything of that account, not only the shop's invoices (this is how Zcash viewing keys work; the list is not … | THREAT_MODEL claim 20 (Zcash protocol; not tested by this fork) | stated only; the doc says so |
| 608 | - every incoming shielded payment, its amount, memo and time; | Zcash protocol; not tested by this fork | stated only; the doc says so |
| 609 | - every outgoing payment the account makes (recipient, amount, memo, fee), because the UFVK includes the outgoing viewing key; | Zcash protocol; not tested by this fork | stated only; the doc says so |
| 611 | - the balance, and the transparent part of the account if the key has a transparent component. | Zcash protocol; not tested by this fork | stated only; the doc says so |
| 613 | It does not reveal who paid: shielded senders stay hidden (a Zcash property, not tested by this fork), and an invoice code is random. | not shown (says so) | stated only; the doc says so |
| 624 | **Only a shielded address gets invoices.** Before the first state the screen checks the wallet's receive address (`CashierReceiver`): a Sapling address, or a Unified … | `CashierReceiverTest` | proven by test |
| 633 | **What the customer sees.** The QR and link carry the shop's address, the ZEC amount, the memo (shop, code, order number, tenge amount) and a label in clear text. They … | `CashierA11yTest.theInvoiceLinkCarriesAmountMemoAndLabel`; decode one-liner in README | proven by test |
| 641 | - The talking cashier has not been heard on a device: the words, the language choice and when an order is announced are unit-tested, the `TextToSpeech` calls are not. | not shown | states a limit |
| 643 | - On 19 Dec 2026 the cashier ran on an Android emulator with the testnet build and a fund's viewing key: sync, the rate, orders issued with their QR, an order turning … | txid 29e605fd…, 370056eb…, 37dad241…, 3bcf4a34…, 7001c619…, 785b650a…, 7e40ad37…, 9ae84df8…; video/cashier-e2e-kk.mp4, video/cashier-e2e.mp4 | states a limit |
| 655 | - Fixed after the live run and checked live: a `zcash:` link pasted into the recipient field of Send (the first step of a send) now fills the amount and the memo as a … | `PastedPaymentLinkTest` | states a limit |
| 656 | - One phone, one ledger: two cashier phones of one shop each keep their own orders and numbers. A code shared by both is unlikely (40 random bits) but not excluded, and … | `CashierDayTest.aPaymentWithThisShopAndACodeNoOrderHasIsStillUnknown` | states a limit |
| 659 | - Refunds are not part of the cashier: a refund needs the spending key. | `CashierRefundTest`, `CashierCannotSpendTest` | states a limit |

## [docs/HOW_WE_TESTED.md](HOW_WE_TESTED.md)

| Line | Claim | Where shown | Status |
|---|---|---|---|
| 10 | \| `walletkit` \| `./gradlew :walletkit:testDebugUnitTest` \| 834 tests, all pass \| | the command named in the line | checked by command |
| 11 | \| `walletkit-chain-zcash` \| `./gradlew :walletkit-chain-zcash:testDebugUnitTest` \| 657 tests, all pass \| | the command named in the line | checked by command |
| 12 | \| `architecture-tests` \| `./gradlew :architecture-tests:test` \| 34 tests, all pass \| | the command named in the line | checked by command |
| 14 | The last full run (20 Dec 2026, JDK 21), of all three modules at commit `474ef2b12`, gave 1525 tests, none failing, with `detekt` clean and every string translated. | full run at `474ef2b12` (JUnit XML) | checked by command |
| 17 | What the unit tests reach: everything the cashier decides (memo, amounts, rate age, matching, expiry by blocks, the Z-report bytes, the receipt text, what the customer … | `PrivacyRulesTest` | proven by test |
| 26 | The emulator is the AVD `wl_demo`: Android 14 (API 34), Google APIs, `arm64-v8a` system image (`abi.type = arm64-v8a` in its `config.ini`), on an Apple-silicon Mac. | emulator run (HOW_WE_TESTED.md) | proven live |
| 30 | - Kazakh interface, tenge after the number, payment and donation requests, a request from a watch-only wallet, the supply cap, refused payment links. | screenshots in FORK_README | proven live |
| 32 | - The memo journal on the Ashyq Qor fund's testnet transactions (testnet build, the fund's viewing key): list, search, kind and campaign filters, CSV export and its hash. | recordings in FORK_README | proven live |
| 34 | - The cashier with the testnet build and the fund's viewing key: sync, the rate, an order issued with its QR, an order turning *Expired*, the list of payments without an … | emulator screenshots (laptop); `docs/img/live-*.png` | proven live |
| 43 | - **Order #7**, 1 000 ₸ = 0.00323821 ZEC, paid from Unstoppable (Wallet 1) on the same emulator, memo typed by hand: txid … | txid 29e605fd… | proven live |
| 45 | - **Order #8**, 300 ₸ = 0.00097291 ZEC, paid from Zingo (another app, Wallet 2, sent through Nym after one Nym timeout): txid … | txid 7001c619…; img/live-b7-cashier-8.png | proven live |
| 48 | - **Test funds**: 0.01 TAZ was sent to each of the two emulator wallets, Unstoppable (txid `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210`) and Zingo … | txid 0010d1b0…, e83a3677… | proven live |
| 51 | - **Path step 2**: Unstoppable scanned the Ashyq Qor fund's ZIP-321 QR from the gallery; the amount 0.002 and the memo `AQ1\|auyl-mektep\|115X5DVS\|path live: one …` | txid 37dad241… | proven live |
| 57 | - **Found live, then fixed**: pasting a `zcash:` link into the recipient field of Send kept only the address, the amount and the memo were dropped (upstream behaviour), … | `PastedPaymentLinkTest` | proven by test |
| 58 | - **Order #9**, with the rc4 APK (`build-weekend-2026-rc4`, built from `5693d9d41`): 200 ₸ = 0.0006524 ZEC, memo `AQ1\|dukeni-almaty\|CS5ZNJHB\|#9 200 KZT`. Its link was … | txid 9ae84df8…; img/live-p2-paste-filled.png, img/live-p4-paid9.png | proven live |
| 59 | - **Order #10**, with the rc4 APK: 150 ₸ = 0.00048715 ZEC, memo `AQ1\|dukeni-almaty\|VHCV4E44\|#10 150 KZT`. The cashier wallet issued it and its link was copied; Wallet … | txid 370056eb…; img/live-p5-paid10.png, video/cashier-e2e.mp4 | proven live |
| 60 | - **Order #11, in Kazakh**, with the rc4 APK and the app language Қазақша: 500 ₸ = 0.00160844 ZEC, memo `AQ1\|dukeni-almaty\|G0742JDA\|#11 500 KZT`, invoice code … | txid 7e40ad37…; img/live-k1-invoice-kk.png, img/live-k2-paste-filled-kk.png, img/live-k3-confirm-kk.png, img/live-k4-paid11-kk.png, video/cashier-e2e-kk.mp4 | proven live |
| 61 | - **Order #12, in Kazakh, paid in two parts**, with the rc4 APK: 400 ₸ = 0.00128462 ZEC at 1 ZEC = 311 378 ₸, memo `AQ1\|dukeni-almaty\|1J8Z0GXX\|#12 400 KZT`, invoice … | txid 3bcf4a34…, 785b650a…; img/live-u12-invoice-kk.png, img/live-u12-paid-kk.png, img/live-u12-partial-kk.png, img/live-u12-rest-qr-kk.png | proven live |
| 67 | - The Z-report rows of the paid orders above were not recorded; the refund note (an overpaid order) was not seen on a device. The payments were checked on an Android … | not shown | states a limit |
| 69 | - Of the features added on 19 Dec, these have a record in the repository: the receipt, *Paid after expiry*, the pasted-link fill, and in the Kazakh run of order #11 the … | emulator run (HOW_WE_TESTED.md) | states a limit |
| 74 | - The talking cashier has not been heard on a device; TalkBack reading was not run on a device. | not shown | states a limit |
| 75 | - The midnight carry-over of an open order, a clock that jumped ahead, and a chain reorg were run only as unit tests. | `CashierDayTest`, `CashierAdversarialTest`, `CashierDetectionAdversarialTest` | states a limit |
| 77 | - No x86_64 emulator: the Zcash SDK build ships ARM ABIs only. | emulator run (HOW_WE_TESTED.md) | states a limit |

## [docs/COMPARISON.md](COMPARISON.md)

| Line | Claim | Where shown | Status |
|---|---|---|---|
| 7 | Prepaid Links is a different kind of product: prepaid or gift links that someone redeems later, not a cashier at a shop counter. It is listed because it is another Zcash … | upstream PR #10082 (`gh api`, opened 19 Dec 2026) | checked by command |
| 13 | \| What it is \| A cashier inside an Android wallet: tenge amount → ZIP-321 invoice → *Paid ✓* \| An AI café waiter (their claim, not checked by us) \| An HTTP 402 API … | ours: `CashierMatchTest`, live #7 to #12; theirs: their claim | proven by test |
| 14 | \| Where it runs \| The wallet on the shop's own phone; the fork runs no server of its own (the repository holds no server code; not a test) \| A Node server run by the … | ours: `PrivacyRulesTest`, diff read; theirs: their claim | stated only; the doc says so |
| 15 | \| Where the spending key is \| Not on the cashier phone: the cashier opens only in a wallet made from a viewing key (`CashierCannotSpendTest`) \| Not on the server: it … | `CashierCannotSpendTest` | proven by test |
| 16 | \| Tenge rate and its date \| National Bank of Kazakhstan rate; the screen shows its source and date, for example *₸ rate: National Bank of Kazakhstan, 19.12.2026* … | `CashierRateSourceTest` | proven by test |
| 17 | \| Invoice expiry \| By block height, 12 blocks after issue; the phone's clock does not move it (`CashierBlockExpiryTest`) \| Not stated \| Invoices carry an expiry … | `CashierBlockExpiryTest` | proven by test |
| 18 | \| End-of-day report \| Z-report CSV with its SHA-256, no memo text in it (`CashierZReportTest`) \| Not stated; the kitchen screen shows live paid orders with tx links, … | `CashierZReportTest` | proven by test |
| 19 | \| Kazakh interface \| 1939 of 1939 strings (`check_translations.py`); live: order #11 issued, paid and shown *Төленді ✓* with the app in Kazakh (txid `7e40ad37…`, 25 s … | txid 7e40ad37…; img/live-k4-paid11-kk.png, video/cashier-e2e-kk.mp4 | proven live |
| 20 | \| Live testnet payments with txids \| Orders #7 to #12 on an emulator, #10 also as a 30 s recording, #11 in Kazakh (clip), #12 underpaid then paid by its remainder QR, … | txids of orders #7 to #12 in HOW_WE_TESTED; video/cashier-e2e.mp4, video/cashier-e2e-kk.mp4 | proven live |
| 21 | \| ZIP 321 conformance \| All 147 zip321-kit vectors run: 127 agree, 8 refused on purpose, 11 left to the Zcash SDK's address check, 1 mismatch (a draft `tutest1` … | `Zip321ConformanceTest`, `Zip321StrictTest` | proven by test |
| 22 | \| Other \| Talking cashier, AQ1 donation memos, memo journal (README) \| An AI waiter paid per message from Overpay credits; the payment is matched to the order by its … | ours: README section 2; theirs: their claim | proven by test |
| 31 | \| A server that watches payments with a viewing key only and cannot spend \| ZecWaiter \| The cashier opens only in a wallet made from a viewing key; that wallet holds … | `CashierCannotSpendTest` | proven by test |
| 32 | \| Prices in ₸ with a ZEC/KZT rate from CoinGecko \| ZecWaiter \| No CoinGecko. The tenge rate is the National Bank of Kazakhstan's: the last good rate is kept when a … | `CashierRateSourceTest`, `FallbackFiatRatesTest` | proven by test |
| 33 | \| A ZIP-321 request and QR with a memo \| ZecWaiter, ZecDesk \| A ZIP-321 link and QR, shown only after it reads back through the wallet's own strict parser as exactly … | `CashierLinkCheckTest` | proven by test |
| 34 | \| A memo of at most 512 bytes \| ZecDesk \| 512 bytes accepted, Kazakh text and emoji included; 513 refused \| … | `ZcashMemoBytesTest`, `ZcashRequestUriTest` | proven by test |
| 35 | \| The payment matched to its order by the memo \| ZecWaiter \| Matched by the random code in the memo; a memo naming another shop pays nothing \| … | `CashierMatchTest` | proven by test |
| 36 | \| A txid used twice is refused \| ZecDesk \| A transaction listed twice counts once \| `CashierMatchTest.aDuplicateListingIsNotPaidTwice` \| | `CashierMatchTest` | proven by test |
| 37 | \| Seen in the mempool, then paid once mined \| ZecWaiter \| *Waiting for confirmation* while unmined, *Paid ✓* only once the mined payments reach the invoice \| … | `CashierMatchTest` | proven by test |
| 38 | \| Underpayments flagged \| ZecWaiter, ZecDesk \| *Underpaid* with the missing amount, and a remainder QR for exactly the missing ZEC with the order's memo; seen live in … | `CashierMatchTest`, `CashierRemainderTest` | proven by test |
| 39 | \| Invoice expiry by timestamp \| ZecDesk \| Expiry by block height, 12 blocks after issue; the phone's clock does not move it \| … | `CashierBlockExpiryTest` | proven by test |
| 40 | \| One testnet payment with its txid \| ZecWaiter \| Six live testnet orders, #7 to #12, with their txids \| HOW_WE_TESTED.md; 30 s recording \| | txids of orders #7 to #12 in HOW_WE_TESTED; video/cashier-e2e.mp4 | proven live |
| 41 | \| A kitchen screen with paid orders and revenue \| ZecWaiter \| **We do not have this.** No kitchen screen. Closest: a customer display (amount, number and QR, or … | `CashierCustomerDisplayTest`, `CashierZReportTest` | proven by test |
| 42 | \| Ordering in chat in Kazakh \| ZecWaiter \| No chat. The whole interface in Kazakh, 1939 of 1939 strings; order #11 issued and paid with the app in Kazakh \| … | img/live-k4-paid11-kk.png, video/cashier-e2e-kk.mp4 | proven live |
| 43 | \| An AI waiter paid per message from Overpay credits \| ZecWaiter \| **We do not have this.** \| none \| | says the fork does not have it | states a limit |
| 44 | \| An HTTP 402 API for agents, paid with ZIP-321 \| ZecDesk \| **We do not have this.** \| none \| | says the fork does not have it | states a limit |
| 45 | \| A fresh shielded address for each invoice \| ZecDesk \| **We do not have this.** One address per wallet; orders are told apart by the code in the memo \| none \| | says the fork does not have it | states a limit |
| 46 | \| Secrets stripped before a request reaches the AI; prompts kept only in RAM \| ZecDesk \| **We do not have this.** (no AI). Closest: the fork's memo, request and rate … | `CashierZReportTest`, `PrivacyRulesTest` | proven by test |
| 47 | \| The server's wallet sends ZEC to top up its own credits \| ZecDesk \| **We do not have this.** The cashier phone cannot send (first row) \| none \| | says the fork does not have it | states a limit |
| 48 | \| A pull request opened to upstream Unstoppable Wallet \| Prepaid Links \| **We do not have this.** Our upstream pull request is a draft, not opened \| … | says the fork does not have it | states a limit |
| 49 | \| Tested on mainnet \| Prepaid Links \| **We do not have this.** Every live payment of this fork was on testnet; the testnet APK runs on testnet only \| … | says the fork does not have it | states a limit |
| 50 | \| Paying with another coin through CrossPay (NEAR Intents) \| Prepaid Links \| **We do not have this.** \| none \| | says the fork does not have it | states a limit |
| 51 | \| Prepaid links (ZIP 324), redeeming other wallets' links, sending to a Zcash name \| Prepaid Links \| **We do not have this.** \| none \| | says the fork does not have it | states a limit |
| 52 | \| An amount entered in fiat \| Prepaid Links \| An amount entered in tenge; the rate of issue, not today's, decides what was paid \| … | `CashierMatchTest` | proven by test |
| 53 | \| Link keys kept only on the phone, encrypted \| Prepaid Links \| A different thing: the cashier phone holds no spending key at all (first row), and the app's files are … | `PrivacyRulesTest` | proven by test |
| 59 | \| A Z-report of the day with its SHA-256: the same day gives the same bytes and hash, and no memo text \| `CashierZReportTest.theSameDayGivesTheSameBytesAndHash`, … | `CashierZReportTest` | proven by test |
| 60 | \| All 147 zip321-kit vectors run with a listed outcome; the 17 links a MUST of ZIP 321 forbids are refused (ZIP321_MUST.md) \| … | `Zip321ConformanceTest` | proven by test |
| 61 | \| A swapped QR or an edited link is a red warning that cannot be accepted, even with the order's amount and memo \| … | `CashierLinkCheckTest` | proven by test |
| 62 | \| The cashier's code names no host; its data sources reach only the listed hosts (read from the source, not from traffic) \| … | `CashierNetworkSurfaceTest` | proven by test |
| 63 | \| A paid order is said aloud once, only when mined (not yet heard on a device) \| `CashierAnnouncerTest.anUnminedPaymentIsAnnouncedOnlyOnceMined` \| | `CashierAnnouncerTest` | proven by test |
| 64 | \| Orders that could not be saved, or a wallet address not ready yet, are said on screen, never silent (THREAT_MODEL claims 66 and 67) \| … | `CashierLedgerStoreTest`, `CashierLinkCheckTest` | proven by test |
| 74 | \| CipherPay \| A self-hostable payment gateway ("like Stripe, but for Zcash"): the merchant registers a UFVK; Orchard and Sapling trial decryption; mempool detection; … | ours: `CashierCannotSpendTest`, `CashierMatchTest`, `CashierPaidOnlyByNotesTest`, `CashierProductTest`, `CashierRefundTest`; theirs: their README (`gh api`, 19 Dec 2026) | proven by test |
| 75 | \| ZecLedger \| A read-only command-line accounting tool from a UFVK: balance per pool, history with decoded memos, an accounting report (monthly summary and full ledger … | ours: `CashierReconcileTest`, `CashierZReportTest`, `MemoJournalCsvTest`, `MemoJournalMonthTest`; theirs: their README (`gh api`, 19 Dec 2026) | proven by test |
| 76 | \| BTCPay Server Zcash plugin \| Each BTCPay store receives through its own watch-only zkool account: the store's UFVK is imported under *Wallets → ZEC*, spending keys … | ours: `CashierNetworkSurfaceTest`; theirs: their README (`gh api`, 19 Dec 2026) | proven by test |
