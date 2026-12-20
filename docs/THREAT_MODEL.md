# Threat model

Who sees what in the features this fork adds to Unstoppable Wallet, and which test checks each
privacy or security claim made in [README.md](../README.md#3-zcash-integration) (section 3) and
[docs/CASHIER.md](CASHIER.md). Upstream's own features (seed storage, PIN, Tor, the Zcash SDK)
are outside it, except where a claim of the fork rests on them; those places say so.

The rule of this document: **every claim names its test**, written as `TestClass.testMethod`.
A claim that a JVM unit test cannot check says so in the *Check* column and is listed again under
[Not covered by tests](#not-covered-by-tests). `PrivacyRulesTest.theThreatModelNamesOnlyTestsThatExist`
reads this file and fails when a test it names does not exist, so the table cannot point at a
test that was renamed or removed.

Where the tests run: `walletkit` and `walletkit-chain-zcash` tests with
`./gradlew :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest`;
`PrivacyRulesTest` and `CashierNetworkSurfaceTest` (rules read off the source code) with `./gradlew :architecture-tests:test`.

## Observers

| Observer | Who it is | What it starts with |
|---|---|---|
| Payer | the customer or donor who pays a request | the QR or link they were given |
| Anyone who sees the QR | a person next to the till, a camera, a chat where the link was pasted | the QR or link |
| Cashier with the UFVK | the person using the shop's cashier phone | the shop's Unified Full Viewing Key on that phone |
| Phone thief | someone holding a lost or stolen phone | the phone, locked or not |
| Holder of a published key | anyone, when a fund publishes its viewing key (Ashyq Qor does) | the fund's UFVK |
| Network observer | Wi-Fi owner, mobile operator, ISP | the phone's traffic, TLS-encrypted |
| lightwalletd server | the Zcash server the wallet syncs from (upstream's list; `testnet.zec.rocks` on testnet) | the wallet's sync and send requests |
| nationalbank.kz | the National Bank of Kazakhstan's web server | the tenge rate request |
| Price server | upstream's market data server | the price requests |
| Other apps | apps on the same phone | what Android lets them read |
| Bystander | anyone within earshot of the cashier phone | what the talking cashier says aloud |

## Who sees what, per feature

| Feature | What it handles | Who can see it |
|---|---|---|
| ZIP-321 request with memo (Receive > Set Amount) | address, amount, memo, label | everyone who sees the QR or link: it is clear text. On chain, the memo is encrypted (shielded address only). |
| AQ1 donation memo | campaign, random donor code, note | as above in the QR; after payment, the fund and every holder of the fund's key, which Ashyq Qor publishes |
| AQ1 vote, spend and anchor memos | read by the journal only, never built by the fork | the holders of the viewing key of the account that received or sent them |
| Memo journal | every memo of every transaction of the wallet | the phone's user; computed on the phone, nothing is sent |
| Journal CSV export | all rows the journal shows, memo text included | the app the user picks in the share sheet, and whoever that app passes it to |
| Tenge rate | today's date | nationalbank.kz (also the phone's IP address and the time); a network observer sees a connection to nationalbank.kz |
| Cashier | shop name, order numbers, tenge amounts, invoice codes, rate of issue | the cashier; the customer (the QR); the holders of the shop's viewing key, once paid (the memo) |
| Z-report | the day's orders, amounts, rates, txids | the app picked in the share sheet |
| Talking cashier | "payment received" and the tenge amount of an order that turned Paid | everyone within earshot; the phone's text-to-speech engine, which runs on the phone |
| Watch-only requests | requests built from addresses the viewing key derives | as for any request |
| Supply-cap check | the amount typed | the phone only |
| Refused payment links | a `zcash:` link that breaks ZIP 321 | the phone only: nothing is prefilled |

## Claims and their checks

*About* names the observer the claim protects against or informs. Tests marked *(new)* were added
with this document.

### Shielded memos and requests

| # | Claim | About | Check |
|---|---|---|---|
| 1 | A memo travels encrypted inside the shielded transaction; only the sender and the holders of the recipient's viewing or spending key can read it. | network observer, lightwalletd server, anyone reading the chain | Not covered by tests: the encryption is the Zcash SDK's. The fork's part, never putting a memo on a transparent address, is checked by `ZcashRequestUriTest.memoToTransparentAddressRejected`, `ZcashPaymentUriTest.memoToTransparentAddress_isRejected`, `ZcashUriRulesTest.memoOnEveryTransparentForm_isRejected`, `CashierA11yTest.noLinkOnATransparentAddress`. |
| 2 | A ZIP-321 link or QR carries the address, amount, memo and label in clear text: whoever sees the QR sees them. | anyone who sees the QR | A disclosure, checked so it stays true to what the link holds: `ZcashRequestUriTest.memoOnly_matchesSpecVector`, `ZcashRequestUriTest.labelIsPercentEncoded`, `CashierA11yTest.theInvoiceLinkCarriesAmountMemoAndLabel`. |
| 3 | A request amount above the 21 000 000 ZEC supply cannot be confirmed or built. | payer (a request no wallet can pay) | `ZcashRequestAmountTest.aboveTheSupplyCapCannotBeRequested`, `RequestConfirmTest.anAmountAboveTheSupplyCapIsRefusedAndGrey`, `ZcashUriRulesTest.buildRejectsAmountAboveSupply`. |
| 4 | A memo over 512 bytes is refused when the request is built, counted in UTF-8 (Kazakh letters 2 bytes, emoji 4). | payer (a memo cut short) | `ZcashRequestUriTest.memoOf513BytesRejected`, `ZcashMemoBytesTest.kazakhMemoOneByteOverIsRejected`, `RequestConfirmTest.aMemoOverTheLimitOrAnInvalidCampaignIsRefused`. |
| 5 | A Zcash viewing key builds payment requests only for Zcash; other watch accounts keep the plain address. A request needs no spending key. | none | `ReceiveRequestGateTest.zcashViewingKeyBuildsZcashRequests`, `ReceiveRequestGateTest.otherWatchAccountsKeepThePlainAddress`, `ReceiveRequestGateTest.viewingKeyGivesNoRequestOnAnotherChain`. |

### AQ1 donor codes

| # | Claim | About | Check |
|---|---|---|---|
| 6 | The donor code is 40 random bits from `SecureRandom`: 8 symbols of the 32-symbol Crockford alphabet. | holders of the fund's key (everyone, for a public fund) | `DonorCodeSourceTest.aCodeIsEightDrawsOfFiveBitsFromTheSourceGiven` *(new)*, `Aq1DonationMemoTest.donorCodeIsEightCrockfordCharacters`, `Aq1DonationMemoTest.alphabetLeavesOutConfusableLetters`. |
| 7 | The code says nothing about the donor: it is made from the random source alone, with no time, counter, account or address in it. | holders of the fund's key | `DonorCodeSourceTest.theCodeIsTheSourcesDrawsAndNothingElse` *(new)*. |
| 8 | The code is new for every request. | holders of the fund's key (linking two donations of one donor) | `Aq1DonationMemoTest.donorCodesUseTheWholeAlphabetAndDoNotRepeat` (2000 codes, none repeated). The dialog draws a new code each time Set Amount opens for a new request and keeps the code of a request it reopens, so the QR on screen does not change: Compose code (`AmountInputDialog`), not covered by tests. |
| 9 | Only the donor (from the receipt) and the key holders can tie a code to a payment. | everyone else | Not covered by tests: it rests on claim 1, and on the QR not being seen by others (claim 2 and [Not protected](#what-the-fork-does-not-protect)). |
| 10 | A memo built on Receive reads back as the same donation in the journal, so the donor finds it by the code on the receipt. | none | `Aq1DonationMemoRoundTripTest.generatedMemosParseAsTheSameDonation`, `Aq1DonationMemoRoundTripTest.displayedCodeIsFoundBySearch`, `MemoJournalTest.searchFindsDonationByCodeAsTheReceiptWritesIt`. |
| 11 | A spend or anchor memo on an incoming payment, or a donation memo on an outgoing one, is shown as plain text and marked, not counted: a payer cannot forge a fund spend by writing its memo. | payer | `MemoDirectionTest.forgedIncomingSpendIsPlainAndMarked`, `MemoDirectionTest.forgedIncomingAnchorIsPlainAndMarked`, `MemoDirectionTest.outgoingDonationAndVoteArePlainAndMarked`. |

### Memo journal and its CSV

| # | Claim | About | Check |
|---|---|---|---|
| 12 | The memo journal is computed on the phone from the wallet's own data; nothing is uploaded. | network observer, any server | `PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection` *(new)*: no file of the memo journal, the cashier or the journal's data source imports a network package or opens a connection. The data come from the SDK's local database, which the SDK fills from lightwalletd (see [Not protected](#what-the-fork-does-not-protect)). |
| 13 | The CSV is written only when the user taps Export (the journal's, or its monthly report's), and only to the app's cache. | other apps, phone thief | `PrivacyRulesTest.exportsAreWrittenOnlyByTheExportActions` *(new)*: an export is written by two functions only, the journal's (which its monthly report also calls) and the Z-report's. `MemoJournalCsvShareTest.anExportIsOneFileInTheExportFolderOfTheCache` *(new)*, `MemoJournalCsvShareTest.aNewExportReplacesThePreviousOne` *(new)*, `MemoJournalCsvShareTest.aNameCannotLeadOutOfTheExportFolder` *(new)*. |
| 14 | The file leaves the phone only through the Android share sheet the user picks; no other app can read the cache. | other apps | `MemoJournalCsvShareTest.theFileProviderSharesOnlyTheExportFolderAndIsNotExported` *(new)*: the file provider is not exported, grants read access per share, and covers the export folder only. Which app receives the file is the user's choice in Android's share sheet: not covered by tests. |
| 15 | The exported bytes and their SHA-256 are the same for the same rows, so two auditors can compare exports. | holders of a published key | `MemoJournalExportTest.sameRowsGiveTheSameHashAndOneChangedByteAnother`, `MemoJournalExportTest.checksumLineIsWhatSha256sumChecks`. |
| 16 | A memo that looks like a spreadsheet formula cannot run as one when the CSV is opened. | payer (memo text is the payer's) | `MemoJournalCsvTest.formulaLikeMemoIsNeutralized`, `MemoJournalCsvTest.fieldsWithCommaQuoteOrLineBreakAreQuoted`. |
| 17 | Memo text, keys and addresses are never written to the log by the fork's memo, request and rate code: a log line is a fixed text and the exception. | other apps and anyone reading a bug report | `PrivacyRulesTest.memoAndRateCodeLogsOnlyFixedText` *(new)*, `CashierCannotSpendTest.theViewingKeyIsNotPrintedWhenTheAccountIs` *(new)*. |

### Cashier with a viewing key

| # | Claim | About | Check |
|---|---|---|---|
| 18 | The Cashier entry exists only on a wallet made from a Zcash viewing key; a wallet with a recovery phrase or a spending key does not have it. | cashier | `CashierCannotSpendTest.onlyAViewingKeyWalletHasTheCashier` *(new)*. |
| 19 | The cashier phone holds the shop's UFVK and no spending key, so it cannot move money. | cashier, phone thief | `CashierCannotSpendTest.aViewingKeyAccountHoldsTheKeyAndItsBirthdayOnly` *(new)*, `CashierCannotSpendTest.aViewingKeyAccountIsAWatchAccount` *(new)*. Not covered by tests: that `ZcashAdapter` stops a send without a seed ("A Zcash viewing key cannot spend") and that the SDK cannot sign without the spending key; both need the SDK on a device. |
| 20 | The viewing key shows everything of that account: every incoming payment with amount and memo, every outgoing payment, and the balance. | cashier, phone thief | A disclosure. The journal of a viewing-key wallet lists both directions: `MemoJournalTest.totalsSplitReceivedAndSent`, `MemoDirectionTest.spendsAndAnchorsCountOnOutgoingRowsOnly`. That the UFVK includes the outgoing viewing key is ZIP 316: not covered by tests. |
| 21 | The viewing key does not show who paid; an invoice code is random. | cashier, holders of the shop's key | Not covered by tests for the sender (protocol property). The code: `CashierLedgerTest.aCodeIsNeverUsedTwice` and claims 6 and 7 (the cashier draws its codes with the same `Aq1DonationMemo.newDonorCode`). |
| 22 | The code, not the order number, decides which order a payment pays; the note is never trusted. A customer cannot pay another order by writing its number. | payer | `CashierVectorsTest.ordersEndInTheStatusTheVectorsSay` (vector *the order number in the note is not trusted*), `CashierMatchTest.aPaymentNamingTheCodeInAnotherCaseOrWithTheCheckSymbolPays`. |
| 23 | Only incoming transactions pay an order; a transaction listed twice counts once. Every incoming transaction since the oldest kept order is read, however many rows the wallet has. | payer | `CashierJournalTest.anIncomingPaymentIsReadHoweverManyRowsTheWalletHas` *(new)*, `CashierJournalTest.outgoingAndOlderTransactionsAreNotRead` *(new)*, `CashierJournalTest.paymentsAreReadFromBeforeTheOldestOrder` *(new)*, `CashierMatchTest.aDuplicateListingIsNotPaidTwice`, `CashierVectorsTest.ordersEndInTheStatusTheVectorsSay` (vectors *an outgoing transaction pays nothing*, *the same transaction listed twice counts once*). |
| 24 | An order is *Paid* only within half a tenge of the invoice at the rate of issue; less is *Underpaid* with what is missing shown. | payer | `CashierVectorsTest.amountsAndTolerances`, `CashierMatchTest.underpaidShowsWhatIsMissing`, `CashierMatchTest.theRateOfIssueDecidesNotTheRateOfToday`. |
| 25 | A memo naming another shop does not pay this shop's order. | payer | `CashierMatchTest.aCodeOfThisWalletUnderAnotherShopIsTheWrongShop`, `CashierDayTest.onceTheShopIsSetAnotherSlugIsAnotherShop`. |
| 26 | An order paid in full by an unmined payment shows *Waiting for confirmation*, never *Paid*, and is not counted as paid in the day's figures; the badge turns *Paid ✓* (green) only when the mined payments, in block order, reach the invoice. A payment still unmined next to them, or mined after them, is extra: it neither holds the order back nor makes it late, so a dust note with the order's memo cannot delay a paid order. | payer (a payment that may still fail); anyone who read the QR (a dust note) | `CashierMatchTest.anUnminedPaymentIsPaidButNotConfirmed`, `CashierA11yTest.paidButUnconfirmed`, `CashierZReportTest.anOrderPaidByAnUnminedPaymentIsNotCountedAsPaid` *(new)*, `CashierDustNoteTest.anUnminedDustNoteNextToAMinedFullPaymentDoesNotHoldItBack` *(new)*, `CashierDustNoteTest.aDustNoteMinedAfterExpiryDoesNotMakeAnOnTimePaymentLate` *(new)*, `CashierDustNoteTest.aFullPaymentNotMinedYetStillWaitsForConfirmation` *(new)*, `CashierZeroValueNoteTest.aNoteOfZeroZecWithTheOrdersMemoPaysNothing` *(new)*. |
| 27 | Without a current price no invoice is issued: a price older than 4 minutes, or one converted with a National Bank rate loaded more than 3 days ago, is refused at the moment of issue; a rate that old prices nothing in tenge, and the "rate unavailable" note shows. | payer, cashier (a stale rate) | `CashierRateTest.aPriceThatAgedWhileTheScreenWasOpenIsNotUsable`, `CashierRateTest.noPriceOrNoPositivePriceIsNotUsable`, `CashierRateTest.aFreshPriceWithAStaleTengeRateIsNotUsable` *(new)*, `CashierRateTest.aPriceDatedAheadOfAPhoneWhoseClockIsBehindIsNotTakenAsFresh` *(new)* (a price dated more than a minute ahead of the phone's clock is refused), `FallbackFiatRatesTest.aRateOlderThanThreeDaysIsNoRate` *(new)*, `FallbackFiatRatesTest.aRateSavedAheadOfTheClockIsNoRate` *(new)*. That the note follows (`MarketKitWrapper.loadFallbackRate` reports the rate as missing) is not covered by tests. |
| 28 | The cashier's orders stay in one file of the app's private files, `cashier/<account id>.json`; no account id can place it elsewhere. | other apps | `CashierLedgerStoreTest.theLedgerIsOneFileInTheCashierFolder` *(new)*, `CashierLedgerStoreTest.anAccountIdCannotLeadOutOfTheCashierFolder` *(new)*, `PrivacyRulesTest.exportsAreWrittenOnlyByTheExportActions` *(new)* (in the journal and cashier code, files are written in three places only: the CSV share, the ledger and the refund book, `cashier-refunds/<account id>.json`, `CashierRefundBookStoreTest.theBookIsOneFileOutsideTheLedgerFolder`). That the folder given is `Context.filesDir` (private to the app) is Android code: not covered by tests. |
| 29 | The app's files are not copied to a cloud backup. | anyone with access to the user's backups | `PrivacyRulesTest.theAppKeepsItsFilesOutOfBackups` *(new)*: `android:allowBackup="false"` (upstream's setting), and no module turns it on. |
| 30 | A file that cannot be read is kept aside as `.damaged` and a new ledger starts, instead of being overwritten; an earlier damaged file is never replaced, a file that cannot be moved aside is never saved over, and the cashier screen says that the saved orders could not be read. | none (integrity), cashier (numbering restarts) | `CashierLedgerStoreTest.aDamagedFileIsKeptAsideAndANewLedgerStarts` *(new)*, `CashierLedgerStoreTest.aDamagedFileNeverReplacesAnEarlierOne` *(new)*, `CashierLedgerStoreTest.aDamagedFileThatCannotBeMovedAsideIsNeverOverwritten` *(new)*, `CashierLedgerTest.aDamagedOrForeignFileIsNotRead`; a phone clock that jumped more than 35 days past the newest order (so far that even the newest order would go) prunes nothing: `CashierLedgerTest.aClockThatJumpedFarAheadDropsNoOrder` *(new)*, `CashierLedgerTest.aClockFortyDaysAheadDropsNoOrder` *(new)*, `CashierLedgerTest.ordersOlderThan35DaysAreDroppedAsBefore` *(new)*. That the screen shows the notice when `CashierLedgerStore.damaged` is set is Compose code: not covered by tests. |
| 31 | The Z-report never contains memo text written by a payer, and a product name the shop typed is written so that it cannot start a spreadsheet formula and reads back unchanged once its one leading `'` is removed. | payer | `CashierZReportTest.theMemoTextNeverReachesTheReport`, `CashierZReportTest.aPayersMemoShapedLikeAFormulaNeverStartsACell` *(new)*; the product names the shop types: `CashierZReportFuzzTest.everyProductNameComesBackAndNoneStartsAFormula` *(new)*. |
| 32 | The Z-report leaves the phone only through the share sheet. | other apps | The same writer and file provider as the journal CSV (claims 13 and 14): `PrivacyRulesTest.exportsAreWrittenOnlyByTheExportActions` *(new)*, `MemoJournalCsvShareTest.theFileProviderSharesOnlyTheExportFolderAndIsNotExported` *(new)*. The app that receives it: not covered by tests. |

### Tenge rate

| # | Claim | About | Check |
|---|---|---|---|
| 33 | The rate is requested only when KZT is the base currency and the saved rate is older than 12 hours (or dated in the future). | nationalbank.kz, network observer | `NationalBankRequestTest.noOtherCurrencyEverCallsTheBank` *(new)*, `FallbackFiatRatesTest.cachesRateForTwelveHours`, `FallbackFiatRatesTest.rateFromTheFutureIsStale`. |
| 34 | It is one HTTPS GET to `https://nationalbank.kz/rss/get_rates.cfm?fdate=<today>`, with the date as the only parameter. | nationalbank.kz | `NationalBankRequestTest.theDateIsTheOnlyParameter` *(new)*, `NationalBankRequestTest.theDateIsTodayInAlmaty` *(new)*. While no rate is saved, a failed request is retried after 5 s, 30 s and 2 min (`MarketKitWrapper`): not covered by tests. |
| 35 | The request carries a fixed User-Agent, not Android's default (which names the phone model and system build), follows no redirect and is not cached. | nationalbank.kz | `NationalBankRequestTest.theRequestHasAFixedUserAgentNoCacheAndNoRedirect` *(new)*. |
| 36 | Prices still come from upstream's price server, requested in USD: that server is not told that the user counts in tenge. | price server | `FallbackFiatRatesTest.usesUsdForServerAndLeavesOtherCurrenciesAlone`. |
| 37 | An answer that is not a rate list (too large, malformed, zero quant, zero or negative rate) sets no rate, and the last good rate stays. | nationalbank.kz, or whoever answers in its name | `FallbackFiatRatesTest.oversizedResponse_isRefused`, `FallbackFiatRatesTest.malformedRate_keepsTheOldOne`, `FallbackFiatRatesTest.zeroQuant_isMalformedAndKeepsTheOldRate`, `FallbackFiatRatesTest.savedRateOfZeroOrBelowIsNoRate`. |
| 38 | A transaction older than 24 hours never shows a tenge value computed at today's rate. | none (a misleading figure) | `FallbackFiatRatesTest.olderHistoricalValue_isUnknownNotRecalculatedAtTodaysRate`. |
| 39 | The rate is used for display and to price cashier invoices; the transaction itself always carries the ZEC amount. A tenge amount typed in Send is converted to ZEC at this rate. | nationalbank.kz (a wrong rate) | Not covered by tests (upstream's send and swap code). The cashier's part: claims 24 and 27. |
| 40 | No new servers: the fork adds no backend of its own. | none | Partly: `PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection` *(new)* covers the journal and the cashier, and `CashierNetworkSurfaceTest.theCashiersSourcesReachOnlyTheListedHosts` *(new)* pins the hosts of the cashier's data sources (claim 65). That the fork's only new network request is the National Bank one (`FallbackFiatRates.fetchFromNationalBank`) was checked by reading the fork's diff, not by a test. |

### Payment links that are refused

| # | Claim | About | Check |
|---|---|---|---|
| 41 | A `zcash:` link with a repeated parameter (`?amount=1&amount=100`, two `label=`, also when percent-encoded) is refused. | whoever wrote the link | `ZcashUriDuplicateParamsTest.duplicateAmount_isRejected`, `ZcashUriDuplicateParamsTest.duplicateLabel_isRejected`, `ZcashUriDuplicateParamsTest.zip321DuplicateAmountExample_isRejected`, `ZcashUriRulesTest.duplicateKeyWrittenWithPercentEncoding_isRejected`. |
| 42 | An amount outside the ZIP 321 grammar or above the supply is refused: exponents, 9 decimals, sign, bare dot, non-ASCII digits, empty. | whoever wrote the link | `ZcashUriAmountTest.exponent_isRejected`, `ZcashUriAmountTest.nineDecimals_isRejected`, `ZcashUriAmountTest.signOrBareDot_isRejected`, `ZcashUriAmountTest.nonAsciiDigitsOrEmpty_isRejected`, `ZcashUriAmountTest.aboveSupply_isRejected`. |
| 43 | A link with a `req-` parameter, several payments, two addresses or a malformed memo is refused. So is a memo with any format character (Unicode Cf, read by code point: bidi embeddings, overrides and isolates, zero-width space, word joiner, BOM, invisible operators U+2061–U+2064, soft hyphen, the tag characters U+E0000–U+E007F), a line or paragraph separator (U+2028/2029) or a blank-looking filler (U+115F, U+1160, U+3164, U+FFA0, U+180E), which could show the memo otherwise than it is sent; the joiners and marks Persian text and emoji need (U+200C, U+200D, U+200E, U+200F, U+061C) are kept. The scheme is read case-insensitively (`ZCASH:`). | whoever wrote the link | `ZcashUriRulesTest.reqParameter_isRejected`, `ZcashPaymentUriTest.unknownRequiredParameter_isRejected`, `ZcashPaymentUriTest.multiplePayments_areRejected`, `ZcashPaymentUriTest.addressInPathAndQuery_isRejected`, `ZcashPaymentUriTest.paddedOrStandardBase64Memo_isRejected`, `ZcashPaymentUriTest.nonUtf8Memo_isRejected`, `ZcashPaymentUriTest.memoOverMaxSize_isRejected`, `ZcashPaymentUriTest.memoWithBidiOverrideOrHiddenCharacters_isRejected` *(new)*, `ZcashPaymentUriTest.memoWithTagCharactersFillersSeparatorsOrInvisibleOperators_isRejected` *(new)*, `ZcashPaymentUriTest.memoWithPersianJoinersOrEmojiSequences_isKept` *(new)*. |
| 44 | A refused link never prefills a payment: the QR scanner and a link opened from another app get nothing from it, the send form takes no amount or memo from it, and the address field keeps it as text, which the address check refuses. | whoever wrote the link | `RefusedPaymentLinkTest.theScannerAndAPaymentLinkGetNothingFromARefusedLink` *(new)*, `RefusedPaymentLinkTest.theSendFormTakesNoAmountFromARefusedLink` *(new)*, `RefusedPaymentLinkTest.theAddressFieldKeepsARefusedLinkAsTextNotAsItsAddress` *(new)*, `PastedPaymentLinkTest.aRefusedLinkFillsNothing` *(new)*. |
| 45 | Other links (`bitcoin:` and the rest) keep upstream's behaviour. | none | `ZcashUriDuplicateParamsTest.otherSchemes_keepTheirRules`, `ZcashUriAmountTest.otherSchemes_keepTheirRules`, `ZcashPaymentUriTest.otherSchemes_doNotReadMemo`. |
| 46 | A release build always runs Zcash on mainnet: the testnet switch works in debug builds only. | anyone handing out a build | `ZcashNetworkSelectorTest.releaseBuildIgnoresSwitch`, `ZcashNetworkSelectorTest.debugBuildWithoutSwitchUsesMainnet`; also the build task `./gradlew :app:checkReleaseHasNoTestnetSwitch` (not a unit test). |

### Talking cashier

| # | Claim | About | Check |
|---|---|---|---|
| 47 | The voice says "payment received" and the invoice's tenge amount in words, nothing else: never the address, the memo, the invoice code, the shop, the order number or a txid, and never "zero tenge". | bystander, cashier (a wrong amount said) | `CashierVoiceTest.theVoiceSaysNothingButPaymentReceivedAndTheTengeAmount`, `CashierVoiceTest.theSentencesOfTheExamples`, `CashierVoiceTest.theInvoiceAmountIsSaidNotTheZecReceivedTurnedBackIntoTenge` *(new)*, `CashierVoiceTest.zeroTengeIsNeverSaid` *(new)*. |
| 48 | The speech is made on the phone: only an installed voice that needs no network is used, and the cashier code opens no network connection. | network observer, any server | `CashierVoiceTest.aVoiceThatNeedsTheNetworkOrIsNotInstalledDoesNotCount`, `PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection`. That the engine keeps to what `Voice.isNetworkConnectionRequired` says is the engine's: not covered by tests. |
| 49 | "Payment received" is said only when the open cashier screen sees an order turn *Paid* (or *Overpaid*: at least the invoice came in) with mined payments that reach the invoice (a late payment included), never for an unmined payment that may still drop out; orders already paid and mined when the screen opens stay silent. An order is announced once; if its payment drops out it is announced again only once paid and mined again. An announcement that could not be said yet (the engine starting, another screen in front) waits until it is said, but at most 2 minutes, and only while the order stays paid. | cashier (a "paid" said for an unpaid or the wrong order) | `CashierVoiceTest.anUnminedPaymentIsNeverSaidToBePaid` *(new)*, `CashierAnnouncerTest.waitingThenPaidIsAnnouncedOnce`, `CashierAnnouncerTest.anOrderAlreadyPaidWhenTheScreenOpensIsNotAnnounced`, `CashierAnnouncerTest.nothingIsWatchedBeforeTheLedgerAndJournalAreRead`, `CashierAnnouncerTest.aLatePaymentOfAnExpiredOrderIsAnnounced`, `CashierAnnouncerTest.anUnminedPaymentIsAnnouncedOnlyOnceMined` *(new)*, `CashierAnnouncerTest.aPaymentThatDropsOutIsNeverAnnouncedAndTheOrderIsAnnouncedWhenReallyPaid` *(new)*, `CashierAnnouncerTest.anOrderWhoseMinedPaymentIsUndoneIsAnnouncedAgainOnlyOnceMinedAgain` *(new)*, `CashierAnnounceQueueTest.anOrderPaidWhileNothingCouldSpeakIsKeptUntilSaid` *(new)*, `CashierAnnounceQueueTest.anOrderNoLongerSettledIsNotSaid` *(new)*, `CashierAnnounceQueueTest.anAnnouncementNotSaidWithinTwoMinutesIsDropped` *(new)*. Overpaid and mined: `CashierVoiceTest.anOverpaidOrderWhosePaymentIsMinedIsSaidWithTheInvoiceAmount` *(new)*, `CashierAnnouncerTest.overpaidAndMinedIsAnnouncedAndAPaidOrderThatTurnsOverpaidIsNotAnnouncedAgain`, `CashierZReportTest.anOverpaidOrderWhosePaymentsAreMinedCountsAsPaid` *(new)*. That the engine reports an utterance said (`UtteranceProgressListener`) is Android code: not covered by tests. |

### Cashier invoices: expiry and swapped links

| # | Claim | About | Check |
|---|---|---|---|
| 50 | An invoice expires by block height, 12 blocks after the chain tip known at issue, never by the phone's clock: moving the clock forward does not expire an order and moving it back does not revive one. A payment is *late* when mined after the expiry height (an unmined one once the tip is there), whatever its timestamp; it still pays the order and is flagged. Without a known tip no invoice is issued, the clock's 15 minutes decide expiry instead (so an old order is not *Waiting* again after a restart offline) and no QR or link is shown. An unmined payment carries no time, so the clock-dated time the wallet gives it at each reading decides nothing. | cashier or payer who moves a phone's clock (a stale rate accepted, or a valid invoice refused) | `CashierBlockExpiryTest.waitingUntilTheTipReachesTheExpiryHeight` *(new)*, `CashierBlockExpiryTest.movingThePhoneClockForwardDoesNotExpireAnOrder` *(new)*, `CashierBlockExpiryTest.movingThePhoneClockBackDoesNotReviveAnExpiredOrder` *(new)*, `CashierBlockExpiryTest.aPaymentMinedAfterTheExpiryHeightStillPaysButIsLateWhateverItsTimestamp` *(new)*, `CashierBlockExpiryTest.aPaymentMinedInTimeIsNotLateWhateverItsTimestamp` *(new)*, `CashierBlockExpiryTest.anUnminedPaymentIsLateOnlyOnceTheTipReachedTheExpiryHeight` *(new)*, `CashierBlockExpiryTest.whileTheTipIsUnknownTheClockDecidesExpiry` *(new)*, `CashierLedgerTest.anOrderKeepsTheBlockHeightOfIssueAndExpiresTwelveBlocksLater` *(new)*, `CashierLedgerTest.noOrderWithoutABlockHeight` *(new)*. `CashierMatchTest.anUnminedPaymentCarriesNoTimeSoTwoReadingsGiveTheSameBook` *(new)*. Orders saved before heights were kept follow the old clock rule (`CashierBlockExpiryTest.anOrderSavedBeforeHeightsWereKeptStillFollowsItsClockTime` *(new)*). That the tip given is the SDK's `latestHeight` is Android code: not covered by tests. |
| 51 | A cashier invoice's QR and link are shown, copied or shared only after the link reads back, through the wallet's own ZIP-321 parser, as exactly that order paid to this wallet's address (address, amount, memo); otherwise nothing is shown. A pasted link is checked the same way: one paying another address, or naming an order with another amount or memo, or naming no order, or refused by the ZIP-321 rules, is a red warning with no way to accept it. | whoever swaps the cashier's QR code or edits a shared link (payment sent elsewhere or for less) | `CashierLinkCheckTest.theInvoiceLinkReadsBackAsItsOrder` *(new)*, `CashierLinkCheckTest.aLinkToAnotherAddressIsRefusedEvenWithTheOrdersAmountAndMemo` *(new)*, `CashierLinkCheckTest.aLinkWithTheOrdersMemoButAnotherAmountIsChanged` *(new)*, `CashierLinkCheckTest.aLinkWithTheOrdersCodeButAnotherNoteIsChanged` *(new)*, `CashierLinkCheckTest.aLinkToThisCashierNamingNoOrderIsNoOrder` *(new)*, `CashierLinkCheckTest.whatIsNotAnAcceptedZcashLinkIsNotALink` *(new)*, `CashierLinkCheckTest.withoutAnAddressOfItsOwnTheCashierPassesNoLink` *(new)*; the same link written in capitals (`ZCASH:` and an all-capitals bech32 address, as an alphanumeric QR carries it) matches, mixed case or a transparent address in another case never does: `CashierLinkCheckTest.anUppercaseSchemeAndAnAllCapitalsAddressAreTheSameInvoice` *(new)*, `CashierLinkCheckTest.aTransparentAddressIsNeverMatchedInAnotherCase` *(new)*. That the screen hides the QR when the check fails and shows the warning is Compose code: not covered by tests. A customer's wallet does not run this check (it does not know the shop's address). |

### Cashier leftovers on the phone

| # | Claim | About | Check |
|---|---|---|---|
| 52 | Deleting a wallet deletes the cashier's files of it (the ledger, a crash's temporary file, every `.damaged` copy) and the voice, quiet signal and *Hide totals* switches of its shop when no other wallet's ledger uses that shop name; a cashier screen still open on the deleted wallet can no longer save its orders. Exported CSV files (journal and Z-report) left in the app's cache are deleted at the next app start. | whoever gets the phone after the wallet was deleted | `CashierLedgerStoreTest.deletingAWalletRemovesItsLedgerItsLeftoversAndItsVoiceSwitch` *(new)*, `CashierLedgerStoreTest.theVoiceSwitchOfAShopAnotherWalletStillUsesIsKept` *(new)*, `CashierDetectionAdversarialTest.aCashierStillOpenOnADeletedWalletNeverWritesItsOrdersBack` *(new)*, `MemoJournalCsvShareTest.exportsLeftFromAnEarlierRunAreDeletedAtStart` *(new)*. That the app calls them (`ZcashChainPlugin.clearAccountData` when an account is deleted, `ZcashChainPlugin.onAppStart`) is app code: not covered by tests. An export stays in the cache until the next start, while the receiving app may read it. |

### Cashier products

| # | Claim | About | Check |
|---|---|---|---|
| 53 | A product's name goes only into the payment request's label and the order kept on the phone, never into the memo; the memo and the matching are those of a typed amount. A name is at most 40 characters with no control character, none that hides or reorders text, no half of a surrogate pair alone and at most three combining marks on one letter; a product read from a tampered ledger file with an invalid name or price is dropped, alone (a damaged product never makes the whole ledger unreadable), and an order's product name edited in the file to hide characters is dropped from the order. | customer (a misleading label), whoever edits the ledger file | `CashierProductTest.aTappedProductIssuesAnOrderAtItsPriceWithItsNameInTheLabelNotTheMemo` *(new)*, `CashierProductTest.aProductNameIsTrimmedAndKeptShortAndPlain` *(new)*, `CashierProductTest.anOrderWithAnItemThatIsNoValidProductNameIsNotIssued` *(new)*, `CashierProductTest.aProductTamperedInTheFileIsDropped` *(new)*, `CashierProductTest.productsAreAddedWithAValidPriceAndADistinctName` *(new)*, `CashierProductTest.aDamagedProductInTheFileIsDroppedAloneAndTheOrdersAreKept` *(new)*, `CashierProductTest.anOrdersItemEditedInTheFileToHideCharactersIsDropped` *(new)*, `CashierReceiptFuzzTest.aLoneSurrogateOrAPileOfMarksIsNoProductName` *(new)*. The label is clear text in the QR and link, like the rest of the request (see *What the fork does not protect*). |

### Cashier receipt, address and customer display

| # | Claim | About | Check |
|---|---|---|---|
| 54 | The buyer's receipt carries the shop name, order number and product, the amounts, what was paid, shortened txids with the height of the block that mined each, and the block time, never the shop's address, the payer's address, the payment link, the memo, the invoice code, a full txid or any key; the shared text and the receipt's QR code are the same text; it exists only for an order paid in full and mined, not shared with other orders. Whatever product name the list accepts, the receipt keeps its lines and carries no control, bidi override or isolate, zero-width space or lone surrogate half. | buyer, anyone the receipt is shared with | `CashierReceiptTest.theReceiptCarriesNoAddressNoMemoAndNoCode` *(new)*, `CashierReceiptTest.noReceiptBeforeThePaymentIsMinedOrWhileUnderpaid` *(new)*, `CashierReceiptTest.noReceiptForAPaymentSharedWithOtherOrders` *(new)*, `CashierReceiptTest.aMinedPaymentGivesTheBuyerAReceipt` *(new)*, `CashierReceiptPrivacyTest.aPaidOrdersReceiptHasExactlyTheAllowedLines` *(new)*, `CashierReceiptPrivacyTest.anOrderPaidAfterExpiryGetsTheSameLinesAndNoMore` *(new)*, `CashierReceiptPrivacyTest.anOverpaidOrderWithATipAndAProductListsEachTransactionShortened` *(new)*, `CashierReceiptPrivacyTest.fieldsOffTheAllowedListDoNotChangeTheReceipt` *(new)*, `CashierReceiptPrivacyTest.noMemoCodeFullTxidAddressOrKeyIsOnAnyReceipt` *(new)*, `CashierReceiptPrivacyTest.theBuilderIsGivenNoAddressOrKey` *(new)*, `CashierReceiptPrivacyTest.withTheBlockLineTheOnlyHeightsAreThoseOfThePaymentsBlocks` *(new)*, `CashierReceiptFuzzTest.whateverTheNameNothingOnTheReceiptHidesOrMovesText` *(new)*. |
| 55 | No invoice is issued, and no invoice link or QR shown, for a receive address without a shielded receiver (transparent, or a Unified Address whose only receiver is transparent); an address that cannot be told shielded counts as public. | payer (a public payment), cashier (a payment without a memo) | `CashierReceiverTest.aTransparentAddressIsPublic` *(new)*, `CashierReceiverTest.aUnifiedAddressIsShieldedOnlyWithAnOrchardOrSaplingReceiver` *(new)*, `CashierReceiverTest.whatCannotBeToldShieldedCountsAsPublic` *(new)*. The invoice, remainder and shop links are refused for a transparent address by their builders as well: `CashierShieldedOnlyTest.noInvoiceRemainderOrShopLinkGoesToATransparentAddress` *(new)*, `CashierShieldedOnlyTest.aSaplingOrUnifiedAddressGetsEachLink` *(new)*; a TEX address written in capitals is refused the same way (`CashierShieldedOnlyTest.noShopLinkGoesToATexAddressWrittenInCapitals` *(new)*, `CashierShieldedOnlyTest.noInvoiceOrRemainderGoesToATexAddressWrittenInCapitals` *(new)*) and never counts as shielded (`CashierReceiverTest.anAddressInCapitalsIsNeverCalledShielded` *(new)*). Reading a Unified Address's receivers (`ZcashNu8.hasShieldedReceiver`, the SDK's native code) and the disabled buttons are not covered by tests. |
| 56 | The customer display shows only the current order (number, product, tenge, ZEC, the verified QR, or *Paid*): no balance, history, other order or day's total; it is offered only while the order waits with a verified link or has settled. | anyone looking at the screen turned to the customer | `CashierCustomerDisplayTest.aWaitingOrderShowsItsAmountsNumberAndQrOnly` *(new)*, `CashierCustomerDisplayTest.aSettledOrderShowsPaidWithoutAQr` *(new)*, `CashierCustomerDisplayTest.nothingIsShownWithoutAnOrderALinkOrAWaitingOrSettledState` *(new)*. That the Compose screen draws only these fields is not covered by tests. |

### ZIP-321 links are parsed strictly

| # | Claim | About | Check |
|---|---|---|---|
| 57 | ZIP-321 links are parsed strictly, from the text as written: a percent escape in the address, a parameter name, `amount` or `memo` is refused (so `amount=1%30` is never read as 10 ZEC); parameter names are compared without case (`amount=1&Amount=2` is refused, `AMOUNT=1` is the amount); a link with no address, with `zcash://` or with `#` is refused, as is a malformed indexed name (`address.`, `address.-1`); a non-canonical memo, a `label` or `message` that is not UTF-8, a character outside ZIP-321's set or an invalid parameter name is refused. Two legacy names written by Unstoppable itself are ignored: `blockchain_uid=zcash` and `token_uid=native`, once each and with exactly these values (any other value is refused). An address is read only in base58 or one-case bech32, and a Sprout address (`zc`, `zt`) is refused. Of the 147 zip321-kit vectors, 127 agree with ZIP-321, 8 are refused on purpose, 11 are invalid only by their address (written correctly, but a bad checksum, receivers or network; left to the Send screen) and 1 differs (a memo to a draft `tutest1` address). | whoever wrote the link (a payment of another amount, to another address, or with a memo the payer did not see) | `Zip321ConformanceTest.everyVector_hasItsListedOutcome` *(new)*, `Zip321ConformanceTest.invalidVectors_areNotAcceptedUnlessListed` *(new)*, `Zip321ConformanceTest.lists_coverEveryVectorOnce` *(new)*, `Zip321StrictTest.anAddressGivenTwiceInAnotherCaseIsRefused` *(new)*, `Zip321StrictTest.anEscapeInTheAddressParameterIsRefused` *(new)*, `Zip321StrictTest.aKnownParameterWithoutAValueIsRefused` *(new)*, `Zip321StrictTest.aLabelIsDecodedAsUtf8AndAPlusStaysAPlus` *(new)*, `Zip321StrictTest.anAmountLinkWrittenByUnstoppableItselfIsReadWithItsAmount` *(new)*, `Zip321StrictTest.theLegacyNamesWithAnotherValueOrTwiceAreRefused` *(new)*, `Zip321StrictTest.everyKindOfZcashAddressTheWalletPaysIsRead` *(new)*, `Zip321StrictTest.anAddressOutsideTheZcashAlphabetsOrASproutAddressIsRefused` *(new)*. That the Send screen's SDK refuses the 11 bad addresses is not covered by tests (native code). |

### Cashier tips and quiet signal

| # | Claim | About | Check |
|---|---|---|---|
| 58 | A tip is 0, 5 or 10 % of the price and never more than a tenth of the invoice; the invoice's amount, ZEC and memo carry the total in the memo's usual shape, so the customer pays exactly what the QR asks and the matching is that of any invoice. A tip edited in the ledger file to more is dropped, the order kept. | customer (an amount not asked for), whoever edits the ledger file | `CashierTipTest.theInvoiceAndItsMemoCarryTheTotalAndTheTipIsKeptApart` *(new)*, `CashierTipTest.noTipOrAPercentNotOfferedAddsNothing` *(new)*, `CashierTipTest.aTipOfMoreThanATenthOfTheInvoiceIsNotIssued` *(new)*, `CashierTipTest.theTipIsSavedAndATipEditedInTheFileIsDropped` *(new)*. That the choice goes back to *No tip* after each invoice is ViewModel code: not covered by tests. |
| 59 | The quiet signal (vibration and a green flash) tells only that an order was paid and mined: no amount, order or address; it is off until turned on, has its own queue, and never changes or empties the voice's. | anyone near the till | `CashierAlertsTest.theQuietSignalWorksWithoutTheVoice` *(new)*, `CashierAlertsTest.withBothOnEachWayTellsTheOrderOnceAndNeverTakesItFromTheOther` *(new)*, `CashierAlertsTest.aWayTurnedOnLaterDoesNotReplayEarlierPayments` *(new)*, `CashierAlertsTest.theQuietSignalIsOffUntilTurnedOnAndApartFromTheVoice` *(new)*. The vibration and the flash (Compose) are not covered by tests. |
| 60 | The shop link carries only the shop's shielded address and its name: no amount, memo or message, and it is shown only after it reads back as exactly that through the wallet's parser. The shift report's QR code carries the day's counts (with how its paid orders came in when not every one came in one payment), the local times of its first and last orders, its totals, the Z-report's SHA-256 and, while the tenge rate is more than a day old, the day it was loaded, never an address, memo, invoice code or txid. An invoice below the shop's minimum is not issued. | anyone who sees the shop link or the shift QR | `CashierShareTest.theShopLinkCarriesTheAddressAndTheNameOnly` *(new)*, `CashierShareTest.aShopLinkWithAnotherAddressAnAmountOrAMemoIsNotTheShopLink` *(new)*, `CashierShareTest.theShiftQrHasTheDaysFiguresAndTheReportsHashButNoAddressMemoCodeOrTxid` *(new)*, `CashierShiftHoursTest.theShiftQrCarriesTheHoursOnlyWhenThereAreSome` *(new)*, `CashierShareTest.noInvoiceBelowTheShopsMinimumIsIssued` *(new)*. That the screen shows the shop link only for a shielded address is ViewModel code: not covered by tests. |
| 61 | An order turns Paid only from a note the wallet received with the order's memo: a screenshot, a typed value or the ledger file cannot mark it paid, and the order card says so. A phone clock more than 10 minutes off against a recent block is warned about on the cashier screen. | a buyer showing a fake transfer; a phone with a wrong clock | `CashierPaidOnlyByNotesTest.withoutAReceivedNoteForItTheOrderIsNeverPaid` *(new)*, `CashierPaidOnlyByNotesTest.anOrderIsPaidByAReceivedNoteWithItsMemo` *(new)*, `CashierPaymentRulesTest.anOrderIsMadePaidOnlyWhereTheWalletsReceivedNotesAreMatched` *(new, architecture)*, `CashierShiftCheckTest.aClockOffByMoreThanTenMinutesAgainstARecentBlockIsWarnedAbout` *(new)*, `CashierShiftCheckTest.theTenMinuteCheckJudgesOnlyARecentBlockOfASyncedWallet` *(new)*. The card's line and the warning shown on screen: not covered by tests. |
| 62 | The remainder link of an Underpaid order pays only this wallet's address, exactly the missing ZEC, with the order's own memo, and is shown only after it reads back as that; the link check accepts it only while the order is short by that amount. | a swapped or edited remainder link | `CashierRemainderTest.theRemainderLinkAsksExactlyTheMissingAmountWithTheOrdersMemo` *(new)*, `CashierRemainderTest.aRemainderLinkWithAnotherAmountMemoOrAddressIsRefused` *(new)*, `CashierRemainderTest.twoPartialPaymentsAddUpToPaid` *(new)* |
| 63 | An order read from the ledger file is used only if the app could have issued it: an edited ZEC amount (zero, negative, or not worth its tenge) is dropped rather than settled by a dust payment, and no order number is handed out twice. An order issued while the clock was ahead stays on the book while open by blocks. | someone who edits the app's files (root, a backup tool); a phone clock set back | `CashierAdversarialTest.anOrderWithAZeroOrNegativeAmountInTheFileIsDroppedNotPaidByDust` *(new)*, `CashierAdversarialTest.aCounterEditedBelowTheOrdersNeverReusesAnOrderNumber` *(new)*, `CashierAdversarialTest.anOrderIssuedWhileTheClockWasAheadStaysOnTodaysBookAndItsPaymentIsSeen` *(new)* |

### A payment link pasted into Send

| # | Claim | About | Check |
|---|---|---|---|
| 64 | A `zcash:` link pasted (or scanned) into the recipient field on the first step of Send fills the same address, amount and memo as the same link scanned from the balance screen, read by the same strict parser; a link that parser refuses fills nothing, and a plain address or another chain's link brings no amount or memo. | a payer who pastes an invoice (a dropped memo leaves the order unmatched) | `PastedPaymentLinkTest.aPastedLinkFillsTheSameAddressAmountAndMemoAsAScannedOne` *(new)*, `PastedPaymentLinkTest.aRefusedLinkFillsNothing` *(new)*, `PastedPaymentLinkTest.aPlainAddressOrAnotherChainsLinkBringsNoAmountOrMemo` *(new)*. That the send form then shows them is Compose code: not covered by tests; seen on the emulator with order #9. |

### The cashier's network surface

| # | Claim | About | Check |
|---|---|---|---|
| 65 | The cashier's code names no host and no URL. The sources it takes data from name only these hosts: lightwalletd `zec.rocks`, `na.`, `sa.`, `eu.`, `ap.zec.rocks`, `us.` and `eu.zec.stardust.rest` (upstream's list) and `testnet.zec.rocks` (testnet builds); the ZEC price from the market API `api-dev.blocksdecoded.com` (debug builds, the rc4 APK included) or `api.blocksdecoded.com` (release); the tenge rate from `nationalbank.kz`. Issuing an order, its memo and link, the amount and rate, tips, products, the link check, matching, the receipt, the Z-report and the shift QR are computed by code (and the project files it imports) that imports no network package, uses none of the app's network services and has no suspend function. | network observer, any server | `CashierNetworkSurfaceTest.theCashierCodeNamesNoHost` *(new)*, `CashierNetworkSurfaceTest.theCashiersSourcesReachOnlyTheListedHosts` *(new)*, `CashierNetworkSurfaceTest.orderLinkReceiptAndZReportAreComputedWithoutTheNetwork` *(new)*. Partly: the tests read the source, not the traffic; see below. |

### Cashier warnings that are never silent

| # | Claim | About | Check |
|---|---|---|---|
| 66 | While the wallet's own address is not known yet, no link passes the cashier's check, its own invoice link included, and the warning says the wallet's address is not ready instead of saying the link pays another address; text that is no Zcash link at all is still called no link. | the cashier, who would otherwise be told that a good QR code was swapped | `CashierLinkCheckTest.withoutAnAddressOfItsOwnTheCashierPassesNoLink`. Partly: the warning's text on screen is Compose code; see below. |
| 67 | When the cashier's orders cannot be written to the app's files, the cashier screen shows a red line, *Orders could not be saved on this phone*, until a save works again; a save that works never reports a failure. | the shop, whose orders not saved would be gone after a restart | `CashierLedgerStoreTest.aLedgerThatCouldNotBeSavedIsReportedUntilASaveWorks` *(new)*, `CashierLedgerStoreTest.aSaveThatWorksNeverReportsAFailure` *(new)*. Partly: the red line is Compose code; see below. |

### Memo journal monthly report

| # | Claim | About | Check |
|---|---|---|---|
| 68 | The monthly report counts each mined transaction of the month once (a transaction listed more than once by its copy in the highest block, whatever the order of the listing), from local midnight to local midnight, and its file holds no memo text; the hash shown after its export is the SHA-256 of the exact bytes written, for the month exported only. Only a shop wallet's file has tenge columns: an incoming transaction naming exactly one invoice of its cashier book is valued at that invoice's rate of issue, every other row says *no rate* and the tenge total counts rated rows only; the book is read without changing any file; the app keeps no tenge rate for past dates and fetches none for it. | holders of the exported file, network observer | `MemoJournalMonthTest.theRowsComeOldestFirstAndTheFileCarriesNoMemo`, `MemoJournalMonthTest.aTransactionListedTwiceCountsOnce`, `MemoJournalMonthFuzzTest.theFileDoesNotDependOnTheOrderTheWalletListsItsTransactionsIn`, `MemoJournalMonthTest.anUnminedTransactionIsLeftOut`, `MemoJournalMonthTest.theMonthStartsAtLocalMidnightNotAtUtcMidnight`, `MemoJournalMonthKztTest.aPaymentOfAnInvoiceIsWorthItsZecAtTheInvoicesRate`, `MemoJournalMonthKztTest.aTransactionNamingNoInvoiceOfTheBookHasNoRateAndStaysOutOfTheTengeTotal`, `MemoJournalMonthKztTest.twoInvoicesOfOneDayEachUseTheirOwnRateAndOneTransactionNamingBothHasNone`, `MemoJournalMonthKztTest.theSameCodeUnderAnotherShopHasNoRate`, `MemoJournalMonthKztTest.withoutABookTheFileIsAsBefore`, `CashierLedgerStoreTest.theMonthReportReadingAMissingOrDamagedBookChangesNoFile`, `ZcashMemoJournalMonthEntriesTest.theMonthHoldsItsMinedTransactionsFromLocalMidnightToLocalMidnight`, `MonthExportHashTest.theHashShownIsTheSha256OfTheExactBytesWritten`, `MonthExportHashTest.theHashOfAnotherMonthIsNotShownUnderThisOne`; no new request: `PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection`. |

### Price jumps

| # | Claim | About | Check |
|---|---|---|---|
| 69 | While an order was issued within the last hour, a new ZEC price more than twice or less than half its rate fixes no invoice; the cashier says so. With no such order the price is used as before. | price server (a wrong price) | `CashierRateJumpTest.aThousandfoldRiseWithinAnHourOfAnOrderIsRefused`, `CashierRateJumpTest.aThousandfoldFallWithinAnHourOfAnOrderIsRefused`, `CashierRateJumpTest.aChangeOfUpToTwofoldEitherWayIsUsed`, `CashierRateJumpTest.withoutAnOrderAnyPriceIsUsedAsBefore`, `CashierRateJumpTest.anOrderOlderThanAnHourIsNotAReference`, `CashierRateJumpTest.theNewestOrderOfTheHourIsTheReference`. |

**Count:** 69 claims. 38 are checked by unit tests in full and 29 in part (claims 1, 8, 14, 19,
20, 21, 27, 28, 30, 32, 34, 40, 48, 49, 50, 51, 52, 55, 56, 57, 58, 59, 60, 61, 64, 65, 66, 67 and 69: the rest of each is listed below); 2 have no unit test
(claims 9 and 39). 26 tests were added with this document: 9 in `walletkit`, 12 in `walletkit-chain-zcash`
and 5 in `architecture-tests` (`PrivacyRulesTest`); the talking cashier's claims (47 to 49), the
expiry claim (50), the swapped-link claim (51), the leftovers claim (52), the products claim (53), the receipt, address and customer
display claims (54 to 56), the strict ZIP-321 claim (57) and the tips and quiet signal claims
(58 and 59), the shop link, shift QR and minimum claim (60) and the screenshot and clock claim
(61), the remainder claim (62), the ledger file claim (63), the pasted-link claim (64), the network surface claim (65), the claim on orders not saved (67), the monthly report claim (68) and the price jump claim (69) came with their own tests; the claim on an address not ready (66) came with a test changed to expect it.

## Not covered by tests

These claims, or the named part of them, cannot be checked by a JVM unit test of this project.
They were checked by reading the code; a device run or the SDK's own tests would be needed.

- **Claim 1**, memo encryption: done by the Zcash SDK (librustzcash) when it builds the
  transaction.
- **Claim 8**, the dialog's code: a new code per new request, the same code when a request is
  reopened (`AmountInputDialog`, Compose).
- **Claim 9**, only the donor and the key holders tie a code to a payment: rests on claim 1 and
  on the QR not being seen.
- **Claims 14 and 32**, the app that receives an export: picked by the user in Android's share
  sheet.
- **Claim 19**, the send refusal: `ZcashAdapter.send` throws "A Zcash viewing key cannot spend"
  without a seed, and the SDK needs the spending key to sign. Both need the SDK on a device.
- **Claim 20**, the outgoing viewing key inside a UFVK: ZIP 316.
- **Claim 21**, the sender stays hidden: a protocol property of shielded transactions.
- **Claim 27**, the note: when the saved rate is too old and no reload succeeds,
  `MarketKitWrapper.loadFallbackRate` reports the rate missing, which shows the "rate
  unavailable" note under the balance.
- **Claim 28**, the folder: the cashier page passes `applicationContext.filesDir`, private to the
  app on Android.
- **Claim 30**, the notice: the cashier screen shows it when `CashierLedgerStore.damaged` is set
  (Compose).
- **Claim 34**, the retries after 5 s, 30 s and 2 min (`MarketKitWrapper`).
- **Claim 39**, send and swap: upstream code. Note the correction to the README: a tenge amount
  typed in Send *is* converted at this rate; the ZEC amount it gives is what the transaction
  carries.
- **Claim 40**, no other new network request in the whole fork: checked by reading the diff.
- **Claim 48**, the engine: the voice is picked among those whose `isNetworkConnectionRequired`
  is false and that are installed; that the engine then synthesises on the phone is the
  engine's own behaviour. Nothing was heard on a device yet.
- **Claim 49**, the engine's report: an announcement leaves the queue when the engine's
  `UtteranceProgressListener` reports it done (or failed); one cut off because the screen closed
  is not reported and is said again. `CashierSpeaker` is Android code.
- **Claim 50**, the tip: the cashier reads the chain tip from the SDK's `latestHeight`
  (`ZcashMemoJournalSource.tipHeight`), refreshed with every new block; that it is the real tip
  is the SDK's and the lightwalletd server's. Heights, like the blocks themselves, come from that
  server, which the wallet trusts for them as upstream does: a server that lies about heights can
  move *Expired* and *late*, as it can already hide or delay a payment. What the change removes is
  the phone's own clock as a way to do it.
- **Claim 51**, the screen: `ZcashCashierScreen` draws the QR and the Copy/Share buttons only
  from `currentUri`, which the ViewModel sets only when `CashierInvoice.verified` passes
  (Compose and ViewModel code). The check runs on the phone and sends nothing.
- **Claim 52**, the calls: `AccountManager` passes deleted account ids to `AccountCleaner`, which
  calls each chain's `clearAccountData`; the Zcash plugin's `onAppStart` runs at app start.
- **Claim 55**, the receivers: `ZcashNu8.hasShieldedReceiver` asks the SDK's native code whether
  a Unified Address has an Orchard or Sapling receiver; the ViewModel runs the check before its
  first state and disables Issue and the products while it fails (ViewModel and Compose code).
- **Claim 56**, the screen: `CustomerDisplayScreen` draws only the fields of
  `CashierCustomerDisplay.Display` (Compose code).
- **Claim 57**, the 11 vectors invalid only by their address: the URI parser checks only the
  alphabet and refuses Sprout, not checksums, receivers or the network; the Send screen does with the Zcash SDK (native code, not run in a JVM test).
- **Claim 58**, the reset: `ZcashCashierViewModel.issue` sets the tip back to none after each
  invoice (ViewModel code).
- **Claim 61**, the screen: that the order card always shows the screenshot line and the cashier
  screen shows the clock warning is Compose code (`ZcashCashierScreen`, `ZcashCashierShift`); the
  rule and the check behind them are tested.
- **Claim 60**, the screen: the shop link is offered only when the address was checked shielded
  (`ZcashCashierViewModel`).
- **Claim 59**, the device: `SignalFlash` vibrates and flashes the screen (Android and Compose
  code); not seen on a device yet.
- **Claim 64**, the form: `EnterAddressScreen` hands the link's amount and memo to
  `SendRecipientPage`, which opens the send form with them (Compose code). Seen on the emulator
  with the rc4 APK (order #9). Changing the recipient from the send screen itself takes only the
  address.
- **Claim 65**, what the tests cannot see: they read the source of the fork, not the traffic of
  a running phone. Hosts named inside the libraries (the market kit, the Zcash SDK) are not read;
  a lightwalletd server the user adds in the settings is reached as well; and the price and the
  rate reach their servers through the wallet's own loaders, which run for the whole app, not only
  while the cashier is open.
- **Claim 66**, the screen: `ZcashCashierLinkCheck` turns the check's result into the red line
  under the pasted link (Compose code).
- **Claim 67**, the screen: `ZcashCashierScreen` shows the red line while
  `CashierLedgerStore.saveFailed` is set, and a screen reader announces it at once (Compose code).
- **Claim 69**, the wiring: `ZcashCashierViewModel` passes the kept orders to `CashierRateJump`
  for the preview, the product buttons and `issue`, and the screen shows the line when
  `rateJumped` is set (ViewModel and Compose code that reads the app's market kit).

## What the fork does not protect

- **The QR and the link are clear text.** Address, amount, memo (campaign, donor or invoice code,
  order number and tenge amount) and label are readable by anyone who sees the screen, photographs
  it, or reads the chat where the link was pasted. A messenger keeps that copy.
- **A donor code seen in a QR identifies the donation.** For a fund that publishes its viewing
  key, whoever saw a donor's QR can find that donation (amount and time) in the public journal by
  the code. The code protects the donor from the public, not from someone who saw the QR.
- **A viewing key reveals the whole account and cannot be revoked.** The UFVK shows every incoming
  and outgoing payment (recipient, amount, memo, fee), the balance, and the transparent part if the
  key has one, for the past and the future. A leaked key keeps seeing new payments to that account;
  the only remedy is moving to a new account and a new key. This is why the cashier account must
  be one used only for shop payments.
- **The cashier phone shows the same address on every invoice.** `CashierInvoice.uri` uses the
  wallet's receive address; customers who compare two invoices see the same shop address. On chain
  the Orchard payment does not reveal it.
- **The lightwalletd server sees the phone's IP address and timing.** It sees when the wallet syncs
  and sends. The SDK fetches full transactions from it to read memos, so the server can learn which
  transactions belong to the wallet. This is upstream's SDK behaviour; the fork adds no lightwalletd
  request. Upstream's Tor setting is passed to the SDK.
- **nationalbank.kz sees the phone's IP address and the time of the request**, and the TLS
  fingerprint of the phone. A network observer sees a connection to nationalbank.kz (TLS hides the
  date asked, not the host), which hints that the user counts in tenge. With upstream's Tor setting
  on, `TorManager` routes `HttpURLConnection` traffic, this request included, through Tor; the fork
  does not test that.
- **nationalbank.kz is trusted for the rate.** HTTPS stops others from changing it, but the bank's
  server (or anyone who controls it) can serve a wrong rate. A wrong rate shows wrong tenge values
  and prices cashier invoices wrong; the cashier screen shows the ZEC amount and the rate before an
  order is issued, and matching uses the rate fixed at issue.
- **A phone thief with the app unlocked sees everything the wallet shows**: the journal, the
  cashier's orders and the viewing key (Manage Wallets shows it). The cashier's ledger is plain JSON
  in the app's private files, protected by Android's file encryption and the app's PIN (upstream),
  not encrypted by the fork. The last export stays in the cache until the next export replaces it.
  The thief cannot spend (claim 19).
- **Bystanders hear the amount.** With *Announce payments aloud* on, everyone near the till hears
  that a payment came in and its tenge amount, as with the payment speakers of Kazakh shops. They
  do not hear who paid, the code or the address (claim 47). The switch is on by default; turn it
  off where the amount should stay private.
- **An export, once shared, is out of the app's hands.** The journal CSV holds every memo text,
  including what payers wrote; the Z-report holds the day's sales. Whoever receives them keeps them.
- **The payer's own wallet.** What the payer's wallet stores or sends about the payment (the memo,
  the address, the time) is outside this fork.
