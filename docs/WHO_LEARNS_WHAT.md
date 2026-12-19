# Who learns what: the cashier

What each party can learn when a shop uses the cashier ([CASHIER.md](CASHIER.md)) for one sale.
Cashier code is under `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/`
(below: `zcashcashier/`). Each claim's test, where one exists, is in
[THREAT_MODEL.md](THREAT_MODEL.md); what is not covered by a test is said here as well.

Which hosts can be reached at all (THREAT_MODEL claim 65, `CashierNetworkSurfaceTest`): the
cashier's own code names no host. Its data comes from lightwalletd (upstream's list: `zec.rocks`,
`na.`, `sa.`, `eu.`, `ap.zec.rocks`, `us.` and `eu.zec.stardust.rest`; `testnet.zec.rocks` on
testnet; or a server the user added), the market API for the ZEC price (`api-dev.blocksdecoded.com`
in debug builds such as the rc4 APK, `api.blocksdecoded.com` in release builds) and `nationalbank.kz`
for the tenge rate. Issuing an order, its link and QR, the receipt and the Z-report are computed on
the phone by code that cannot reach the network. The test reads the source, not the traffic.

Two facts first, plainly:

- **The memo in a payment link is not secret.** A `zcash:` link or its QR carries the memo as
  base64url text, which anyone can decode (README, *How to verify our claims*, has a one-line
  decoder). Whoever sees the link or the QR reads the shop, the invoice code, the order number and
  the tenge amount. The memo is encrypted only once it is inside the shielded transaction on chain.
- **The cashier phone holds a viewing key, not a spending key.** It sees every payment to the
  shop's account (and the account's outgoing payments and balance), but it cannot spend
  (`CashierCannotSpendTest`; the Cashier entry exists only on a viewing-key wallet, `zcashcashier/CashierGate.kt`).

| Party | What it learns | What it does not learn | Code |
|---|---|---|---|
| lightwalletd server (upstream's list; `testnet.zec.rocks` on testnet) | The phone's IP address and when it syncs; the full transactions the SDK fetches to read memos, so it can guess which transactions belong to the wallet; when a customer's wallet sends, that a transaction was sent. This is the Zcash SDK's behaviour, as in upstream; the cashier code opens no connection of its own (`PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection`). What the server can infer is not tested by this fork. | The memo text and amounts of shielded outputs (encrypted for the viewing key); not covered by a test of this fork (Zcash protocol and SDK). | `walletkit/.../core/managers/ZcashLightWalletEndpointManager.kt`, `walletkit-chain-zcash/.../chain/zcash/ZcashNetworkSelector.kt` |
| ZEC price server (upstream's market API: `api-dev.blocksdecoded.com` in debug builds, `api.blocksdecoded.com` in release) | The phone's IP address, the time, and that ZEC (with the wallet's other coins) is priced; the cashier's *Refresh* asks through the wallet's usual price path, at most once every 30 seconds. | Any order, amount, address or memo: none is sent. | `zcashcashier/ZcashCashierViewModel.kt` (`onRefreshRates` calls `MarketKitWrapper.refreshCoinPrices`) |
| National Bank of Kazakhstan (`nationalbank.kz`) | The phone's IP address, the time and today's date (the only parameter), with a fixed User-Agent; a network observer sees a connection to that host. Sent when tenge is the base currency and the saved rate is older than 12 hours. | Any order, amount, address or memo (`NationalBankRequestTest`). | `walletkit/.../core/managers/FallbackFiatRates.kt` |
| The shop's cashier phone | Every incoming payment to the shop's account with amount, memo and block; the account's outgoing payments and balance (what a full viewing key shows); the orders, their codes and the rate of issue, kept in the app's private folder for 35 days. | The payer's address: shielded senders stay hidden (a Zcash property, not tested by this fork). It cannot spend. | `zcashcashier/CashierLedgerStore.kt`, `zcashcashier/CashierMatch.kt`, `zcashcashier/CashierGate.kt` |
| The customer's wallet | What the link carries: the shop's address, the ZEC amount, the memo (shop, invoice code, order number, tenge amount) and the label (shop name, order number and the product, if one was tapped). | Other orders, the shop's balance or its other payments. | `zcashcashier/CashierInvoice.kt` |
| Anyone who sees the QR or the link (next to the till, a photo, a chat it was pasted into) | The same as the customer's wallet: address, amount, memo and label in clear text. | Whether and when it was paid; that is on chain, encrypted. | `zcashcashier/CashierInvoice.kt` (THREAT_MODEL claim 2) |
| Anyone who gets the receipt (shared text or its QR) | The shop name and product, the order number, the invoice in tenge and ZEC, the tip, what was paid, each transaction id shortened to its first and last 8 characters with the height of the block that mined it, and the block time. | The shop's address, the payer's address, the memo, the invoice code, a full transaction id or any key (`CashierReceiptPrivacyTest`). With the shortened id, the block height and the time, the transaction can be found in an explorer; its shielded contents stay encrypted. | `zcashcashier/CashierReceipt.kt` |
| Anyone who gets the Z-report or the shift QR | The day's orders with amounts, rates, statuses and transaction ids (Z-report); the day's counts, totals and the Z-report's SHA-256 (shift QR). | Memo text written by a payer (`CashierZReportTest`); the shift QR carries no address, memo, code or txid (`CashierShareTest`). | `zcashcashier/CashierZReport.kt`, `zcashcashier/CashierShiftQr.kt` |
| Anyone within earshot | That a payment came in and its tenge amount (talking cashier, if on). | Anything else (`CashierVoiceTest`); not heard on a device yet. | `zcashcashier/CashierVoice.kt`, `zcashcashier/CashierSpeaker.kt` |
