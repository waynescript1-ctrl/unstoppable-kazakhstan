# Cashier with a viewing key

A shop's cashier phone runs a **watch-only** Zcash wallet, made from the shop's Unified Full
Viewing Key (UFVK). On it the cashier types an amount in tenge, shows the customer a ZIP-321 QR
code, and sees the order turn *Paid ✓* when the shielded payment arrives. At the end of the day
the phone exports a Z-report (CSV with its SHA-256). The phone can never spend: it holds no
spending key.

Code: `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier/`.
Entry: Balance > ZEC of a wallet made from a viewing key > **Cashier**, the row under *Memo
journal*. Wallets with a recovery phrase or a spending key do not have it.

Using a viewing key to keep a business's books is the subject of the Zcash Community Forum
thread "Viewing Keys for Business Accounting" (topic 56300). Other tools that take payments or
keep accounts from a viewing key, and what each states it does:
[COMPARISON.md](COMPARISON.md#merchant-and-accounting-tools-built-on-viewing-keys).

## Shift check

At the top of the cashier screen five lines say whether the phone is ready for a shift
(`CashierShiftCheck`). Each is green (✓), red (✕) or grey (•, not known yet), always with its
own words, so the colour is never the only sign. Every check reads what the phone already holds;
none asks a server.

| Line | Green | Red |
|------|-------|-----|
| Phone clock | within 2 hours of the newest mined transaction's block time, and not past the tip's time estimated from that block (75 s a block) by more than 2 hours plus a tenth of the time since | earlier than that block by more than 2 hours, past the estimate, or the ledger already saw the date far ahead; grey without a block time or a known tip |
| ₸ rate | the National Bank rate is usable (at most 3 days old) | missing or older |
| ZEC price | priced at most 4 minutes ago, not more than a minute ahead | missing, older, or dated ahead |
| Voice | the speech engine is ready with a Kazakh, Russian or English offline voice | no such voice; grey while the switch is off or the engine starts |
| Synced | the wallet reports *Synced* and its scan is less than 12 blocks behind the network (`CashierShiftCheck.synced`, `CashierShiftCheckTest.aWalletTooFarBehindTheNetworkIsNotSyncedWhateverItSays`) | anything else, an unknown lag included |

A closer clock check runs too (`CashierShiftCheck.clockOff`): while the wallet is synced and its
newest block with a time is at most 12 blocks (about 15 minutes) below the tip, a clock more than
10 minutes (plus a tenth of the time since that block) past the tip's estimated time, or more than
10 minutes before any such block, turns the clock line red and shows *Phone clock is off by more
than 10 minutes against the latest block: invoice expiry times and the day's report may be wrong*.
With an older newest block the tip's time cannot be estimated to 10 minutes and only the 2-hour
check above applies (tests: `CashierShiftCheckTest`). An invoice still expires by blocks, not by
the clock; the clock decides the shown expiry time, the day an order is on, and expiry while the
tip is unknown.

The lines inform; they block nothing by themselves. What blocks an invoice stays as described
below (no current rate, no known tip, a public address). That a red line blocks nothing is read
from the code; no test checks it.

## Invoice memo

The invoice reuses the AQ1 donation shape (`docs/AQ1.md`) instead of a new format:

    AQ1|<shop>|<CODE>|#<order> <amount> KZT
    AQ1|dukeni-almaty|7KQ2M9XD|#42 1250.5 KZT

| Field   | What it holds |
|---------|---------------|
| shop    | the shop's name as an AQ1 slug: 1 to 48 characters of `a-z`, `0-9` and `-`, typed once on the cashier screen |
| CODE    | the invoice code: 8 Crockford base32 characters (40 bits) from `SecureRandom`, new for every order, never reused in the wallet's ledger |
| note    | `#<order number> <amount in tenge> KZT`, the amount with at most two decimals and no trailing zeros |

Why this shape and not a new `ORDER|…` prefix:

- The wallet's own parser (`FundMemo.parse`) already reads it, and so does every implementation
  that passes the shared AQ1 vectors (the fund's Python parser, the Zingo fork). No parser was
  changed, so the 72 reference vectors still hold.
- The memo journal of the same watch-only wallet shows every invoice payment with no extra code:
  the shop appears under *By campaign* with its total, the search finds a payment by the invoice
  code as the customer's receipt writes it (`7KQ2-M9XD-F`), and the journal CSV lists it. The badge
  says *Donation*: the journal names the AQ1 shape, not the purpose.
- The code, not the order number, is the match key. Order numbers are small and guessable; the
  code is 40 random bits, so a customer cannot pay "order 41" by typing a number, and two
  cashiers' phones of the same shop are unlikely to draw the same code (about 1 in 10^12 per
  pair of orders; one phone never reuses a code, `CashierLedgerTest.aCodeIsNeverUsedTwice`). The note is for people and is
  never trusted (a vector checks that a note naming order 1 pays the order whose code it carries).
- What a wallet does to the memo text does not change the match: emoji, Cyrillic or Kazakh words
  in the note, spaces or tabs around the fields, a lower-case or hyphenated code still pay the
  order. A code that only looks like it (Cyrillic or full-width letters, a letter outside the
  alphabet, a no-break space beside it, one symbol off) pays nothing and is listed as money
  without an order; the Latin O, I and L are read as 0, 1 and 1, as Crockford base32 defines
  (`CashierMemoTextTest`). Two orders of the same amount issued in the same minute each take only
  the payment whose memo names them, and a payment of exactly that amount without an order memo
  is put on neither (`CashierSameAmountSameMinuteTest`).

`OrderMemo.build` / `OrderMemo.parse` are the builder and parser; the vectors are in
`walletkit-chain-zcash/src/test/resources/cashierVectors.json`.

## Products

Under the issue form the cashier keeps a short product list (up to 20): a name (1 to 40
characters, no control characters and none that hide or reorder text, no half of a surrogate
pair on its own, at most three combining marks on one letter) and a price in tenge
(as typed amounts: 0.01 to 100 000 000 ₸, at most two decimals). A tap on a product issues the next order at its price,
exactly as typing the amount and pressing *Issue* does: a product whose price (with the chosen
tip) is worth less than one zatoshi at the current rate cannot be tapped, as that typed amount
cannot be issued (`CashierAmount.sellable`, tests: `CashierAmountBoundaryTest`). The product's name goes into the payment
request's **label** (`dukeni-almaty #42 · Шұбат 1 л`), which the customer's wallet shows, and is
kept with the order for the cashier's list; it never goes into the **memo**, so the invoice memo
and its matching are unchanged. The list is kept in the ledger file (`products`), and removed
with the *Remove* button next to each product (`CashierProducts`, tests: `CashierProductTest`).
A product edited in the file to a price no typed amount can have (a third decimal, zero, above
the limit) or a name the list refuses is dropped; `CashierLedger.issue` also refuses a tenge
amount with a third decimal, so the invoice and its memo always name the same amount.
The Z-report lists the product in its `product` column.

A product's QR is issued fresh for each sale: every tap is a new order with a new random code at
the rate of that moment. There is no static counter QR per product, on purpose. With one order's
code in it, every customer would pay that same order (the second payment makes it *Overpaid*,
later ones *Paid after expiry*, and its rate would drift from the tenge price); without a code,
the payment would match no order and land under *payments without an order*, with no *Paid*,
receipt or announcement for the cashier (tests: `CashierLedgerTest.aCodeIsNeverUsedTwice`,
`CashierMatchTest.paidTwiceIsOverpaidAndFlagged`).

## Minimum invoice

Under the shop name the cashier may set the shop's minimum invoice in tenge (empty: none, the
default). An invoice below it, tip included, is not issued: the amount field turns red with
*Below the shop's minimum of 100 ₸*, and products whose price (with the chosen tip) is below it
cannot be tapped. The minimum is kept in the ledger file (`minKzt`), so it is removed with the
wallet; one edited in the file to something that is no amount is dropped (no minimum), never the
ledger (`CashierLedger.withMinimum`, `meetsMinimum`, `CashierAmount.sellable`; tests:
`CashierShareTest`).

## Shop link

Below the link check, the shop's own link: a ZIP-321 request with the shop's shielded address and
its name as the label, and nothing else (`zcash:<address>?label=<shop>`), for social media or a
sign, with a QR code on request, Copy and Share. The payer types the amount; such a payment has no
order and is listed under payments without an order (`no_order_memo` in the Z-report). Like an
invoice, it is shown only after it reads back, through the wallet's own parser, as exactly that
address and name with no amount, memo or message, and only for a shielded address and a valid
shop name (`CashierShopLink`; tests: `CashierShareTest`).

## Hide totals

An eye button next to the day's summary hides the day's totals while a customer may see the
screen: the paid count and the tenge and ZEC totals show `•••`, and the shift report's QR is not
offered (it carries the totals); a tap on the mask or the eye shows them again. Shown by default;
kept per shop in the cashier's preferences and removed with the wallet. The Z-report file and its
hash are not affected (`CashierTotals`; tests: `CashierTotalsTest`). That the shift QR is not
offered while they are hidden is screen code (`ZcashCashierScreen`), read, not tested. The times of the day's first
and last orders stay visible: they are times, not amounts.

## Tips

Before the invoice is issued the cashier can add a tip: *No tip*, *+5%* or *+10%* above the Issue
button (`CashierTip`). The tip is a share of the typed amount or the tapped product's price, to
the tiyn, and the line under the buttons shows it and the total. The invoice is for the total:
its tenge amount, ZEC amount, QR and memo (`#42 1575 KZT`, the memo's shape unchanged) all carry
the price and the tip together, so matching, the voice, the customer display and the day's
figures work on the total as for any invoice. The tip is kept apart on the order (`tipKzt` in
the ledger file) only for the Z-report's `tip_kzt` column, the line *Tip: …* under the current
invoice and the buyer's receipt. Only 0, 5 and 10 % are offered; a tip is never more than a
tenth of the invoice (a tip edited in the file to more is dropped, the order kept), and the
choice goes back to *No tip* after each invoice, so the next customer never pays a tip they did
not ask for (`ZcashCashierViewModel.issue`; that reset is read from the code, not tested). Tests:
`CashierTipTest`.

## Amounts and the rate

- The cashier types tenge (0.01 to 100 000 000 ₸, two decimals, `,` or `.`, the digits 0 to 9;
  thousands may be grouped with a space, a no-break or a narrow no-break space). Arabic-Indic,
  Persian or Devanagari digits are refused, not read (tests: `CashierAmountBoundaryTest`). Zero, a sign, a third
  decimal or more than the limit (also once a tip is added) turns the field red with *Enter an
  amount from 0.01 to 100 000 000 ₸ with at most two decimals*; an amount worth less than one
  zatoshi at the rate with *Too small: worth less than 1 zatoshi*. Neither can be issued
  (`CashierAmount.check`, `CashierAmount.preview`; tests: `CashierAmountTest`). An amount worth
  exactly one zatoshi, 0.00000001 ZEC, is the smallest invoice (`CashierSmallestOrderTest`).
- The ZEC amount is `tenge / rate`, rounded **up** to the next zatoshi, so rounding never pays the
  shop less than it asked; the line under the amount then says *rounded up to the zatoshi*. An
  amount worth less than one zatoshi is refused, not rounded up to one. *Rate* is the price of
  one ZEC in tenge that the wallet shows at that moment (the app's price server, converted with the
  National Bank of Kazakhstan rate when needed). An expired price does not count: without a
  current rate no invoice can be issued. The price's age is checked whenever the screen updates
  and at the moment of issue (`CashierRate`, 4 minutes as the market kit counts it), so a phone
  that went offline with the screen open stops issuing instead of using the last price it saw.
  A price dated more than a minute ahead of the phone's clock is refused too: the clock is behind,
  so the price's age cannot be told (`CashierRate.MAX_CLOCK_SKEW_SECONDS`).
  The National Bank rate the price was converted with must be usable too: one loaded more than
  3 days ago (every reload since failed) counts as no rate (`FallbackFiatRates.MAX_RATE_AGE_MS`),
  so the screen shows *rate unavailable* and no tenge invoice is issued.
  A National Bank answer that is no plausible rate is refused and the last good rate kept: no
  number (NaN, infinity), zero or below, outside 50 to 5000 tenge per dollar (a value a thousand
  times off), or more than twice or less than half the rate still in use
  (`FallbackFiatRates.plausible`, `FallbackRateAbsurdTest`). A ZEC price of zero or below is no
  rate and issues nothing (`CashierRateRefusedTest`).
  A ZEC price in tenge more than twice, or less than half, the rate of the last order issued
  within the hour is not used either: no preview, no invoice typed or tapped, and the line under
  the amount says *The ZEC price is more than twice or less than half the rate of the last order,
  issued within the hour: it is not used and no invoice is issued.* A price a thousand times off
  from the price server is caught this way; with no order in the last hour nothing is compared
  and the price is used as before. An order dated after the phone's clock counts as recent, so
  the check fails closed (`CashierRateJump`, tests: `CashierRateJumpTest`). **Deliberate change:**
  before 20 Dec any fresh, positive price was used; now such a price is refused while a recent
  order says it is off by more than twofold. A real move of more than twofold within an hour also
  stops invoices until an hour has passed since the last order.
  The hour ends at the same second for the amount line, the product buttons and the issue: they
  take one rate, the price unless it jumped against the ledger's orders, refused up to and
  including an hour after the last order and taken by all three a second later
  (`CashierRateJumpCallersTest`; the view model's wiring is read, not run). An invoice already
  issued keeps its own rate whatever the price does after: it is paid by its ZEC amount within its
  blocks, its remainder and its row in the Z-report are in tenge at its rate of issue, and so is
  the day's tenge total (`CashierIssuedRateKeptTest`).
- **Where the rate comes from.** Under the amount a grey line names both sources and their age:
  *ZEC price: price server, 2 min ago; ₸ rate: National Bank of Kazakhstan, 19.12.2026*
  (`CashierRateSource`). The age is the price's own time against the phone's clock, in minutes,
  then hours; a price dated more than a minute ahead says so instead of an age. The date is the
  Almaty day the saved National Bank rate was loaded, shown even when that rate is too old to
  use, so the cashier sees why there is no invoice. **Refresh** asks for a new price through the
  wallet's usual path (`MarketKitWrapper.refreshCoinPrices`: the price server, and the National
  Bank only when its saved rate is older than 12 hours); no other server is asked, and it can be
  tapped once every 30 seconds (`CashierRefresh`, tests: `CashierRefreshTest`).
  When the saved National Bank rate was loaded more than 24 hours ago, a red line under it adds
  *₸ rate from 19.12, not updated for over a day* (the Almaty day, `CashierRateAge`, tests:
  `CashierRateAgeTest`). It only informs: issuing still stops at the 3-day limit above. The
  invoice memo carries no rate, and an order keeps its rate but not the day that rate was loaded,
  so the Z-report file has no rate day per order; its share text and the shift QR name the day of
  the rate in use at export (see below).
- The rate is **fixed in the order at the moment of issue**. Matching, the tolerance and the tenge
  value of what came in all use that rate, whatever the rate does later.
- An invoice holds its rate for **12 blocks**, about 15 minutes at Zcash's 75-second block
  target, counted from the chain tip the wallet knows at the moment of issue (stored in the order
  as `issuedHeight`). The phone's clock does not decide it: once the tip reaches
  `issuedHeight + 12` an unpaid order shows *Expired*, and moving the clock forward or back changes
  nothing (`CashierLedger.EXPIRY_BLOCKS`, `CashierMatch.isExpired`). Without a known chain tip no
  invoice is issued: the screen says *Waiting for the block height*. Nor is one issued while the
  wallet's scan is 12 blocks or more behind the network height its synchronizer last heard of, or
  while either height is not known yet: a payment would only be seen after the invoice expired.
  The line under the amount says *Wallet is N blocks behind the network; wait for sync before
  issuing.* (or that the sync position is not known yet), the Issue and product buttons are off,
  and the check is made again at the moment of issue (`CashierSyncLag`, tests:
  `CashierSyncLagTest`; the screen wiring is read from the code, not tested).
- A payment that still arrives pays the order and is marked *Paid after expiry*, so the cashier
  decides. *Late* is judged by the block the payment was mined in (after `issuedHeight + 12`),
  never by its timestamp; an unmined payment is late once the tip has reached the expiry height,
  since it can only be mined after it (`CashierMatch.isLate`).
- While the wallet does not know the tip (after a restart offline, before the SDK has the
  height), the phone's clock decides instead: an unpaid order is *Expired* 15 minutes after issue
  (`expiresAt`), so an hours-old order never comes back as *Waiting* with its stale rate, and the
  current invoice shows no QR, link, Copy or Share until the height is known (it says it waits
  for the block height). Once the tip is known, blocks decide again. A payment is still judged by
  its block once mined, and never called late while the tip is unknown. Orders saved before heights were
  kept (no `issuedHeight` in the file) keep the old 15-minute clock rule, lateness included: a
  payment mined with a block time after `expiresAt` is late (`CashierLegacyOrderLateTest`). The clock still decides
  which day's book an order is on (the day runs from local midnight on the phone), and an unpaid
  order still open by blocks stays on today's book whatever the clock says.
- **Blocks on the order row** (`CashierBlocks`): a waiting order says *blocks left: about 7
  (~9 min)* (its expiry height minus the tip, at 75 s a block, never more than 12, also after a
  reorg below its issue height); a settled order says *paid · confirmations: 3 · block H* (H the
  newest payment's block, confirmations = tip − H + 1). Nothing is said while the tip is unknown,
  or while the tip is below the payment's block. The open invoice says the same count under its
  QR: *Rate held · blocks left: 7 (~9 min)*, from 12 at issue to 1 in its last block, and nothing
  at its expiry height, once paid or while the tip is unknown (`CashierBlocks.holding`, test:
  `CashierBlocksTest.theOpenInvoiceSaysHowManyBlocksItStillHoldsItsRate`).
- An unmined transaction has no block time; the wallet dates it with the phone's clock at every
  reading, a time that moves. The cashier takes no time for it at all: an unmined payment is on
  the day's book because it is unmined, judged late only by heights, and its Z-report row (as a
  payment without an order) has an empty time until it is mined
  (`CashierMatchTest.anUnminedPaymentCarriesNoTimeSoTwoReadingsGiveTheSameBook`). No first-seen
  time is stored: with expiry in blocks nothing needs it, and the phone keeps less.

## Matching

Pure functions in `CashierMatch` (tests: `CashierMatchTest`, `CashierVectorsTest`). Input: the
orders of the day and the memo journal's entries of the wallet.

**A screenshot is not a payment.** An order turns *Paid* only from a note this wallet received
with the order's memo; nothing the cashier is shown or types can mark it paid, and the order card
always says so: *Paid appears here only when the money reaches this wallet. Do not accept a
screenshot of a transfer.* An order's state is made in one place, `CashierMatch.state`, from the
wallet's incoming transactions; no other code builds one, copies one with another status, or reads
a status from text, and the ledger file keeps no status (tests: `CashierPaidOnlyByNotesTest`,
architecture rule `CashierPaymentRulesTest`).

The orders of the day (`CashierDay.book`, tests: `CashierDayTest`) are those issued that day, and
the earlier ones the day still has business with: an order with a payment that came that day (or
is still unmined), and an unpaid order whose invoice was still open at local midnight. An order
issued at 23:55 and paid at 00:02 is paid on the new day, with its QR still on screen; it is never
an "unknown order". A payment for an order of the ledger that belongs to another day's book is not
listed as a payment without an order. An order dated after today (issued while the phone's clock
was ahead, then set right) stays on today's book while its invoice is open by blocks or once a
payment for it comes. Known limit: an order paid before midnight and topped up
after it appears on both days' reports with all its payments.

- Only **incoming** transactions count. A transaction listed twice counts once (by txid), and
  which copy counts does not depend on the order of the listing: if one copy is unmined (a reorg
  between two readings), the payment counts as unmined, so the order is not *Paid ✓*; otherwise the
  copy in the highest block counts. The book is computed again at every reading and nothing of an
  earlier reading is kept: a payment that a reorg takes out sends its order back to *Waiting* (or
  *Expired*), and one sent back to the mempool to *Waiting for confirmation*
  (tests: `CashierDetectionAdversarialTest`). Known limit: what was already done with the earlier
  reading stays done: a "paid" already said aloud, a signal already given or a Z-report already
  shared is not taken back.
- The cashier reads **every** incoming transaction mined since two days before its oldest kept
  order (and every unmined one), not the memo journal's newest 1 000 rows: on a busy shop's wallet
  the outgoing and older rows would push an order's payment out, and a day's Z-report exported
  again later would change (`CashierJournal`, tests: `CashierJournalTest`). The memo journal
  screen keeps its 1 000-row limit.
- A note of **0 ZEC** with an order's memo is no payment of it. The memo is on the QR, and such
  a note costs only a fee to send; it changes nothing: the order is not *Underpaid, 0 received*
  and still expires, a real payment is not held back until the note is mined nor called paid in
  parts, and the note does not make the order late (tests: `CashierZeroValueNoteTest`). The 0
  share of a payment naming several orders with unknown outputs still flags the order as paid
  together (see below).
- **The mined payments decide.** An order is *Paid ✓* once its mined payments, in block order,
  reach the invoice (within half a tenge). A payment still unmined next to them is extra: it does
  not keep the order *Waiting for confirmation*, and while unmined it shows as more received
  (*Overpaid*, if it is more than the tolerance) as any extra does. A payment mined after the one
  that completed the invoice is extra too and never makes the order late; lateness is judged on
  the payments up to that one (`CashierMatch.covering`). So a note of a few zatoshi that anyone
  who read the QR can send cannot hold a paid order back or make it late; alone, it does make an
  unpaid order *Underpaid*, since something did arrive. The receipt lists and sums the mined
  payments only, and the amount to give back of an extra is shown only once every payment is
  mined (tests: `CashierDustNoteTest`). The same rules hold over 4000 seeded random payment sets
  (mined or not, before and after expiry, a few zatoshi around the tolerance, some shared with
  another order): a mined payment added never turns *Paid* into *Underpaid*; a settled order is
  covered by mined payments and stays settled with an unmined note on top; once covered, it is
  late exactly when the completing payment came after expiry; the amount to give back is positive
  and only for a settled order with every payment mined; a remainder plus what came in is the
  invoice (`CashierMatchPropertyTest`).
- A payment pays the order with **the same shop and code**. Codes are compared in the normalized
  form, so `7kq2-m9xd-f` pays `7KQ2M9XD`.
- *Paid* when what came in is within half a tenge of the invoice at the rate of issue, and never
  less than one zatoshi (`CashierAmount.tolerance`); *Underpaid* / *Overpaid* otherwise, with the
  amount received shown.
- **Paid twice**: two transactions for one order add up, so the order shows *Overpaid* and *Paid
  twice*. Two halves of one invoice add up to *Paid*, marked *Paid in parts* (not *Paid twice*).
- **Remainder of an underpaid order.** An *Underpaid* order's card says *Short by X ZEC (≈ Y ₸).
  Do not hand over the goods yet.* (tenge at the rate of issue) and offers *QR for the remainder*:
  a ZIP-321 request to this wallet for exactly the missing ZEC with the order's own memo, so the
  second payment adds up with the first (`CashierRemainder`). Like an invoice, the link is shown
  only after it reads back as that remainder: the link check accepts it as *the remainder of order
  #n* only while that order is short by exactly that amount, and calls any other amount a changed
  invoice. A remainder paid after the invoice's blocks ran out still adds up and is marked late.
  The remainder is always the order's own shortfall, never more: for every amount received from
  one zatoshi up, an order already expired or paid late, and an order paid in one transaction
  with another whose share of each output is known (another order's extra does not shorten it).
  No remainder is offered for an order paid together with others when the split is not known
  (it is a guess) (tests: `CashierRemainderTest`, `CashierRemainderEdgeTest`).
- **Overpaid counts as paid** once the mined payments reach the invoice: the customer paid at least the
  invoice, so the order shows *Overpaid ✓* (still red, with what came in), counts in the day's
  *paid* orders and is announced (`OrderState.settled`, tests:
  `CashierZReportTest.anOverpaidOrderWhosePaymentsAreMinedCountsAsPaid`,
  `CashierVoiceTest.anOverpaidOrderWhosePaymentIsMinedIsSaidWithTheInvoiceAmount`). The extra is
  not refunded by the cashier (a refund needs the spending key).
- **Waiting for confirmation**: an order paid in full by a payment that is not mined yet shows
  *Waiting for confirmation* (yellow, no check mark), never *Paid*: an unmined transaction can
  still expire and drop out. It turns *Paid ✓* (green) only when its mined payments reach the
  invoice (an unmined note on top is extra, see above), and only then counts in the day's *paid*
  figure (`OrderState.confirmed`, `CashierDustNoteTest.anUnminedDustNoteNextToAMinedFullPaymentDoesNotHoldItBack`). Other statuses with an unmined payment
  show *Unconfirmed* under them.
- **Payment without an order** is listed under *Payments without an order*, with the reason:
  *No order with this code* (this shop, unknown code), *Memo names another shop* (another slug,
  including an order code of this wallet under another shop name), *No order memo* (plain memo or
  none). While no shop name is set, an AQ1 memo is listed as *AQ1 memo, no shop name set yet*
  (`shop_not_set`) instead of *another shop*: the cashier has no shop to compare it with. Only
  payments of the day are listed there, and unmined ones.
- One transaction that names several orders gives each order the value of its own outputs when
  the SDK knows them; otherwise the first order takes the whole amount. Today the wallet's
  journal source does not pass output values yet (`ZcashMemoJournalSource` calls
  `MemoJournal.entry` without `memoValues`: the SDK lists a transaction's memos, not which
  output's value each belongs to), so on a device the first order always takes it; the split is
  covered by unit tests only. **One invoice, one transaction** is the rule to give customers.
  When it is broken, every order of that transaction is marked *One payment for several orders:
  check the split by hand*, and an order left with 0 of it stays *Waiting* (or *Expired*) instead
  of showing *Underpaid, received 0*
  (`CashierMatchTest.aPaymentForTwoOrdersWithUnknownOutputsIsFlaggedAndNeverShowsTheSecondAsUnderpaid`).

## Buyer receipt

Once an order's mined payments reach the invoice (`OrderState.settled`), the current invoice
shows a receipt for the buyer (`CashierReceipt`):

```
Receipt · dukeni-almaty
Order #42 · Шұбат 1 л
1 500 ₸ · 0.006 ZEC
Paid: 0.006 ZEC
Transaction: a1b2c3d4…6d7e8f90
Block: 4763011
Mined: 19.12.2026 14:05
```

- One *Transaction* line per payment, the id shortened to its first and last 8 characters, then
  *Block* with the height of the block that mined it (the payment's height the wallet already
  holds; no request); the time is the newest payment's block time on the phone's time zone.
  The order's own issue and expiry heights are not on it
  (`CashierReceiptTest.eachTransactionIsFollowedByTheBlockThatMinedIt`,
  `CashierReceiptTest.theTimeIsTheNewestPaymentsBlockTimeInTheGivenZone`,
  `CashierReceiptPrivacyTest.withTheBlockLineTheOnlyHeightsAreThoseOfThePaymentsBlocks`).
- **Share** sends this text through the system share sheet, as the invoice link is shared;
  **Show QR** draws a QR code of the same text for the buyer's camera. Nothing is saved.
  The share sheet, the QR drawing and that nothing is saved are read from the code, not tested;
  the text is (`CashierReceiptPrivacyTest`).
- It never carries the shop's address, the payment link, the memo or the invoice code: it says
  what was paid, not where to pay or how to match a payment
  (`CashierReceiptTest.theReceiptCarriesNoAddressNoMemoAndNoCode`).
- No receipt while the payment that pays the invoice is unmined, for an underpaid order, or for
  an order paid together with other orders by one transaction (its split is a guess the cashier
  checks first). An extra note not mined yet on a paid order is left off it: neither listed nor
  in *Paid* (`CashierReceiptTest.anExtraNoteNotMinedYetIsNotOnTheReceipt`).
- The product name is the one text on it the cashier typed. 3000 seeded random names mixing bidi
  overrides and isolates, zero-width characters, controls, line breaks, lone surrogate halves and
  combining marks with Kazakh, Arabic and emoji text give, whenever the list accepts the name, a
  receipt of the same six lines with the name only on the order line and none of those characters
  (`CashierReceiptFuzzTest`). The marks right-to-left text and emoji need (U+200C, U+200D, U+200E,
  U+200F, U+061C) stay allowed; under the Unicode bidi rules a line break ends their reach, so
  they cannot move another line of the receipt (a rule of Unicode, not tested on a device).

## Customer display, fee and refunds

- **Show to customer** under the current invoice turns the whole screen to the buyer
  (`CashierCustomerDisplay`): the order number and product, the tenge amount large, the ZEC below,
  the QR, and once the order settles *✓ Paid* without a QR; never for an order paid together with
  other orders whose split is not known, which the cashier checks by hand first: the cashier screen
  comes back instead (`CashierEndToEndHolesTest`). It draws nothing else: no balance, no
  history, no other order, no day's total. Back returns to the cashier. It is offered only while
  the order waits with a verified link (shielded address, known height) or has settled; when the
  order expires or the link is withdrawn the cashier screen comes back by itself. Its words are
  in Kazakh and then Russian, whatever the app's language (the amounts once; *Back* stays in the
  app's language for the cashier).
- **Screen kept on** while the invoice QR, the remainder QR or the customer display is shown
  (`KeepScreenOn`: the view's keep-screen-on flag, no permission), so the phone does not go dark
  while the buyer scans. Not covered by tests: it is a Compose effect.
- **Network fee.** Under the QR: the customer's wallet adds a small network fee on top of the
  amount. No number is given: the app has no ZIP-317 fee constant of its own; the payer's wallet
  computes the fee. The invoice amount and label do not change.
- **Refund of an overpaid order.** Once an *Overpaid* order's payments are mined, the invoice
  shows how much came in above it (`CashierRefund.extra`) with *Copy amount*, and says that this
  phone cannot send: it holds only a viewing key, and a shielded payment carries no address to
  reply to. The owner sends the extra from the shop's spending wallet to an address the buyer
  gives. Nothing is sent on its own, and no Send screen is opened from the cashier (a watch-only
  wallet has none). No amount is offered for an order paid together with others.
- **Refund by receipt** (`CashierRefundBook`, `CashierRefundBookTest`). Any order whose payments
  are mined can be refunded, in full or in parts: the overpaid extra, or the whole sale when goods
  come back. A refund names its order and the order's mined payments (their txids), and goes to an
  address the buyer gives: typed or pasted, read from the buyer's own `zcash:` link, or from a
  memo of theirs that names a reply address (`CashierRefundAddress`); an address of the other
  network (testnet against mainnet) is refused. The refund is a ZIP-321 request for the shop's
  spending wallet, with the memo `Refund <shop> #<order> R<n> of tx <txid>` (none to a transparent
  address, which cannot carry one). Its status goes *requested* → *sent* (the txid the spending
  wallet gives, recorded by hand) → *confirmed* (that txid seen outgoing and mined by the viewing
  key, with its fee: what left the wallet beyond the refund). Together the refunds of an order never
  pass what its mined payments brought, so a second full refund is refused with the amount left;
  one txid is never two refunds' nor the refunded payment's; only a refund not yet sent can be
  cancelled. On the cashier screen, under an overpaid and mined order, the cashier types the
  buyer's address and taps *Request Refund*: the refund of the extra not refunded yet is recorded
  and its ZIP-321 request copied. The book is kept in `cashier-refunds/<account>.json`
  (`CashierRefundBookStore`), apart from the ledgers, deleted with the wallet and never saved
  over when unreadable. Once the book's refunds cover the extra, the order row, the invoice and
  the TalkBack label show *Refund requested*, not *Overpaid*, and no second refund is offered
  (`CashierRefund.extra(state, book)`, `CashierRefund.shown`, `CashierRefundTest`); *Refunded*
  only once every refund of the order is confirmed mined. Marking a refund sent or confirmed has
  no screen yet, so the screen does not show *Refunded* today. A refund that could not be
  recorded (nothing left, the book not saved or unreadable) shows a generic failure, an address
  that is not one *Invalid Address* (`CashierRefund.record`). JVM-tested only, not seen on a device.
- **Monthly accounts** (`CashierMonthAccounts`, `CashierMonthCsv`, `CashierMonthAccountsTest`). A
  shop's month by block time in the phone's zone: each mined payment of a cashier order as a sale,
  each confirmed refund as a return, in ZEC and in tenge at the order's rate of issue (the rate
  and its date are columns: the only dated rate the app holds; it keeps no tenge rate for past
  dates), and the fee each refund cost the shop, flagged when it is not a ZIP-317 fee
  (`Zip317Fee`: 5 000 zatoshi per logical action, at least 2). Each tenge total is the sum of its
  rounded column. The CSV is for 1C and Excel with Russian or Kazakh settings: UTF-8 with a BOM,
  `;`, a decimal comma, dd.MM.yyyy, refunds and fees negative so a column's sum is the net. Payments
  without an order are not sales here; they stay in the memo journal's monthly report. Not on a
  screen yet: the logic and its tests only.

## Swapped QR codes and links

A QR code taped over the cashier's screen, or an invoice link edited after it was shared in a
chat, sends the customer's money elsewhere. Two checks (`CashierLinkCheck`, tests:
`CashierLinkCheckTest`), both on the phone, with no network:

- **The invoice's own link.** Before the QR is drawn, or the link can be copied or shared, the
  link the cashier built is read back with the wallet's own ZIP-321 parser and must be exactly
  that order paid to this wallet's address: same address, same amount, same memo. Otherwise no QR
  and no Copy/Share is shown, only *This invoice's link did not read back as this order paid to
  this wallet* in red (fail closed; there is no button to show it anyway).
- **Check a payment link.** Under the current invoice the cashier can paste a link said to be
  theirs (one a customer shows, or one sent earlier). The answer stays on screen while the link is
  pasted, and anything but an exact match is red with no way to accept it:
  - *pays another address, not this cashier: the QR code or link may have been swapped*;
  - *names order #n, but its amount or memo differ from the order* (the memo is compared whole,
    so an edited note or tenge amount is caught too);
  - *pays this cashier but names no order of this phone*;
  - *not a Zcash payment link this wallet accepts* (also every link the ZIP-321 rules refuse);
  - *this wallet's address is not ready yet, so the link cannot be checked* while the wallet has
    not given its address yet: still refused, only not called another address
    (`CashierLinkCheckTest.withoutAnAddressOfItsOwnTheCashierPassesNoLink`);
  - only an exact match says *order #n as issued*; a link asking exactly what an *Underpaid*
    order still misses, with that order's memo, says *the remainder of order #n* (see the
    remainder above).

  What is compared is the address, the amount and the memo; the label and the message are text
  for people and change nothing that is paid, so they are not compared. The same invoice written
  another way ZIP-321 allows still passes (an amount with leading or trailing zeros, parameter
  names in capitals, the address in an `address=` parameter, the memo padded with NULs to the
  whole 512-byte field); the order's code with any other memo text (a trailing space, another
  note, the shop in capitals) is a changed invoice; a parameter given twice, a ninth decimal, a
  line break or a space inside the link makes it no link (`CashierLinkEdgeTest`).

Limits: the cashier's own address is the wallet's receive address, which is the same on every
invoice, so an older link of this wallet passes; only the orders kept on the phone (35 days) can
match. A customer's wallet cannot run this check, since it does not know the shop's address; the
cashier phone can, and the customer can compare the order number and amount the cashier says.
Scanning a QR into the check is not built: the link is pasted (no camera permission is used).

## Z-report

The share button of the day's summary writes `z-report-<shop>-<date>.csv`, `<date>` being the
day of the report in the phone's time zone (in Almaty, 00:30 is already the new day though UTC is
still on the old one; the month report's `memo-journal-month-<month>.csv` follows the same zone,
`CashierReportFileNameTest`; only the memo journal's full export, `memo-journal-<date>.csv`, keeps
the UTC date, `MemoJournalExport.fileName`, so every auditor exporting the same rows gets the same
name wherever they are), with the memo journal's export code: UTF-8 with BOM, RFC 4180, CRLF, and the SHA-256 of the exact bytes in the screen
header and as the first line of the share text, `<sha256>  <file>`. The second line counts the
file's records after the header, `records: 12 (orders: 10, unmatched: 2)`, so an accountant sees
at once whether the file arrived whole; a product name with a line break is one record, not two
(`CashierZReportShareTextTest`). While the National Bank rate is more than a day old, a third line
names the day it was loaded, `rate_from: 19.12` (`CashierRateAge`, tests: `CashierRateAgeTest`).
Saved to a file, the share text is checked with `shasum -a 256 -c` (or `sha256sum -c`): the file is
reported `OK` and the records line (and a `rate_from` line) as improperly formatted lines, exit
status 0 (run by hand with macOS `shasum` and `sha256sum`, with one and with both lines).
A day without orders still gives a file: the header alone, `records: 0 (orders: 0, unmatched: 0)`,
zero totals and a shift QR without order times; on a day whose orders all expired unpaid, each is
an `expired` row with `paid_zec` 0 and the totals stay zero (`CashierZReportEmptyDayTest`).

| Column | Value |
|--------|-------|
| row | `order` or `unmatched` |
| order, shop, code | the order; for an unmatched payment, the shop and code its memo names, if any |
| issued_at | ISO 8601 UTC; for an unmatched payment the block time |
| status | `waiting`, `expired`, `paid`, `underpaid`, `overpaid`; for unmatched rows `unknown_order`, `wrong_shop`, `no_order_memo`, `shop_not_set` |
| amount_kzt, rate_kzt_per_zec, expected_zec | the invoice and its rate of issue |
| paid_zec | the sum of its payments, mined or not |
| paid_kzt_at_issue_rate | `paid_zec × rate_kzt_per_zec`, to the tiyn |
| confirmed | `yes` when every payment is mined, or the mined ones already reach the invoice |
| txids | its payments, separated by `;` |
| product | the product it was issued for, empty for a typed amount or an unmatched row; added after `txids` so the columns before it keep their places. A name starting with `=`, `+`, `-`, `@`, a tab or a carriage return gets a `'` in front, so a spreadsheet does not read it as a formula; one starting with `'` gets one too, so removing the one leading `'` always gives the name back (`CashierZReportFuzzTest`: 3000 random names with quotes, commas, line breaks and those characters parse back as RFC 4180, one record per order, no cell starting a formula) |
| tip_kzt | the tip included in `amount_kzt`, empty without one and for unmatched rows |
| mined_zec | the part of `paid_zec` mined on the report's day, empty for unmatched rows; the last column. The order rows' `mined_zec` add up to the day's ZEC total and the shift QR's `total_zec`, while `paid_zec` also holds payments not mined yet and, for an order with payments on two days, the other day's (`CashierZReportMinedTest`, `CashierAcrossMidnightTotalsTest`) |

The report never contains memo text written by a payer, so nothing in it can start a spreadsheet
formula. The day runs from local midnight on the phone.

**Orders paid across midnight.** An order with payments on two days is on both days' books. Each
day's totals (screen, Z-report, shift QR) count only the payments mined that day, and the order
counts as paid on the day the payment with which its mined payments reached the invoice was mined:
an order paid in parts across midnight is paid on the second day, and a second payment the next
day adds its money then but not the order again. Added up, the daily reports give what came in,
each payment and each paid order once (`CashierAcrossMidnightTotalsTest`).

**A busy day.** With 1000 paid orders of mixed amounts at seven rates (some in two parts, some
overpaid, some late, some two by one transaction split by its outputs) and payments without an
order next to them, the day's summary, the Z-report's `paid_zec`, `mined_zec` and
`paid_kzt_at_issue_rate` columns, the shift QR and the reconciliation give the same money to the
zatoshi as the payments themselves (`CashierThousandOrdersTest`).

**If the phone's time zone changes.** The ledger keeps instants and no zone, so a change rewrites
nothing; the day is only cut at the new zone's midnight. In either zone each order and each tenge
is on exactly one day's book, and changing back gives the same book and the same Z-report bytes.
After a change from Almaty to UTC at 14:00, the orders sold before 05:00 Almaty (UTC midnight)
are on UTC's previous day, not on today's report, so set the zone back before sharing the
day's report (`CashierZoneChangeTest`).

**First and last order.** Under the day's summary the cashier shows *First order 09:12, last order
18:40*: when the day's first and last orders were issued (not paid), by issue time, in the phone's
time zone, HH:mm. An order issued at 23:59 belongs to its own day, one at 00:00 to the next. On a
day without orders the line is not shown. The CSV is unchanged: each order row already has its
`issued_at` (tests: `CashierShiftHoursTest`).

**How the paid orders came in.** Once an order of the day is paid, two lines under *paid of* say
how (`CashierPaymentMix`, `CashierMixLine`): *By one payment: 8 · in parts: 1* in grey, counting
orders paid by one transaction of their own and those paid by several (a remainder, or a second
payment on top), and, when there are any, *Paid together with other orders: 1. Check the split by
hand.* in yellow: one transaction named several orders and how it splits among them is not known.
Only paid and mined orders count, so the numbers add up to *paid*. Both lines are masked while
*Hide totals* is on (tests: `CashierPaymentMixTest`, `CashierMixLineTest`).

**Shift report QR.** Under the day's summary, *Show QR* builds one QR code for the accountant
(`CashierShiftQr`), as text:

    Z-report
    shop: dukeni-almaty
    date: 2026-12-19
    orders: 12
    paid: 10
    paid_by: one 8, parts 1, together 1
    first_order: 09:12
    last_order: 18:40
    total_kzt: 25000
    total_zec: 0.1
    csv_sha256: <64 hex digits>

The figures are those of the day's summary (*paid*: orders paid and mined; the totals: the money
mined for the day's orders, at each order's rate of issue: the mined part of an underpaid order is
in it, a payment not mined yet is not, as it may still drop out; `CashierShiftTotalsTest`), and the hash is the SHA-256 of the
Z-report file the export writes at that moment, so the CSV sent later can be checked against it.
The `first_order` and `last_order` lines are left out on a day without orders. The `paid_by` line
is left out when every paid order came in one payment of its own, so the QR of such a day is as it
was before the line existed (`CashierMixLineTest`). While the National Bank rate is more than a
day old, a last line `rate_from: 19.12` names the day it was loaded (`CashierRateAgeTest`).
It carries no address, memo, invoice code or txid (tests: `CashierShareTest`, `CashierShiftHoursTest`).

### Shift reconciliation

Under the day's figures, one line compares the day's paid orders with the incoming payments the
viewing key sees (`CashierReconcile`):

    Paid orders: 2 (0.03 ZEC) · Payments without an order: 1 (0.5 ZEC)

- *Paid orders*: orders of the day's book that are paid and mined, each counted once however many
  payments it took (an Underpaid order paid up by its remainder is one), with the ZEC their
  payments brought that day; of a transaction that also pays an order still short, only the
  paid orders' own share counts (`CashierSettlementEdgeTest`).
- An order of the day before paid after midnight is on the new day's book, so one transaction
  paying it and an order of the new day counts once, with both orders, or, when the split is not
  known, with the order that took it (`CashierCrossDayPaymentTest`).
- *Payments without an order*: incoming payments of the day that pay no order of the book, as a
  count and a ZEC total; no address, memo or txid (the Z-report rows list them). When one
  transaction pays several orders by outputs of known value, what it brings in an output no order
  memo names is counted here too, and the Z-report lists it as `no_order_memo`; so is another
  shop's share of a transaction that also pays one of ours (`wrong_shop`). This line and the
  Z-report's unmatched rows then agree, and no part of a transaction is lost
  (`CashierEndToEndHolesTest`).
- A payment is the day's when it was mined between local midnight and the next; an unmined one is
  left out until mined, and a transaction listed twice counts once.
- A paid order with a payment the wallet no longer sees is a red line, *Paid orders whose payment
  the wallet no longer sees*. An order turns paid only from a payment the wallet sees, so this is
  not expected; it is there so that such a day is never closed in silence.
- The amounts are masked by *Hide totals*; the red line is not, as it carries only a count.

Tests: `CashierReconcileTest` (all match, a payment without an order, a duplicate listing,
underpaid then its remainder, another day's and an unmined payment, an underpaid order alone, a
paid order whose payment is gone, what the shop sent out, a payment listed once mined and once
unmined, a payment at local midnight and one a second before). The line on screen is Compose code (`CashierReconcileLine`);
it was not seen on a device yet.

## Talking cashier

Like the payment speakers Kazakh shops keep next to the bank QR, the phone says aloud that a
payment came in and how much, so the cashier does not have to look at the screen:

| Voice | What it says for 1 500 ₸ |
|-------|--------------------------|
| Kazakh | Төлем қабылданды. Бір мың бес жүз теңге. |
| Russian | Оплата получена. Тысяча пятьсот тенге. |
| English | Payment received. One thousand five hundred tenge. |

- **When.** An order is announced when the open cashier screen sees it turn *Paid* by mined
  payments that reach the invoice (an unmined note on top is extra and holds nothing back), also when the payment came after the invoice expired (*Paid after expiry*).
  Nothing is said while the payment is unmined: the screen shows *Waiting for confirmation* and
  stays silent, since an unmined transaction can still drop out. Orders already paid and mined
  when the screen opens are not announced; one whose payment was still unmined then is announced
  once it is mined. An order is announced once; if its payment later drops out (an unmined
  transaction expired, or a block was undone), it stops being *Paid* and is announced again only
  when it is paid and mined again, also if a second payment meanwhile made it *Overpaid*
  (`CashierAnnouncer`, tests: `CashierAnnouncerTest`, `CashierSettlementEdgeTest`).
  *Overpaid* whose mined payments reach the invoice is announced like *Paid*, with the invoice's amount (the
  customer paid at least that; the screen keeps *Overpaid* in red with what came in, so the cashier
  sees the extra). *Underpaid* is not announced: the cashier has to look. Nor is an order paid
  together with others by one transaction whose split is not known (*check the split by hand*):
  which order took the payment depends only on the order of its memos, so neither is said or
  signalled, also when one was issued before midnight and the other after
  (`CashierCrossDayPaymentTest`).
- **Not lost, not late.** What settles while the speech engine is still starting, or while
  another screen covers the cashier, waits in a queue and is said when the cashier screen can
  speak again; it leaves the queue only once the engine reports it said (an utterance cut off
  because the screen closed is said again). If it cannot be said within 2 minutes of settling it
  is dropped: the badge has told the cashier by then, and a late "payment received" could be taken
  for the customer now at the till (`CashierAnnounceQueue`, tests: `CashierAnnounceQueueTest`).
  Turning the switch off empties the queue.
- **What.** "Payment received" and the invoice's amount in tenge, as the cashier typed it, rounded
  to the whole tenge and said in words: *Paid* means what came in is within half a tenge of it.
  An amount that rounds to zero tenge is not said at all. Nothing else: no address, memo, invoice
  code, shop name, order number or txid (`CashierVoice`, tests: `CashierVoiceTest`). In each of
  Kazakh, Russian and English the sentence is the same for an order paid on time, paid late,
  overpaid, paid in two parts or paid in one transaction with another order: that order's own
  invoice, never the last part or the transaction's whole amount; a waiting, expired, underpaid
  or unmined order says nothing (`CashierVoiceStatesTest`).
- **Numbers in words.** `CashierNumberWords` says 0 to 999 999 999 in Kazakh, Russian and English
  (Russian: *тысяча / тысячи / тысяч*, feminine *одна, две тысячи*; *миллион / миллиона /
  миллионов*, masculine *двадцать два миллиона*; *тенге* does not change),
  tests: `CashierNumberWordsTest`.
- **Language.** The app's language when it is Kazakh, Russian or English and the phone has a
  voice for it; otherwise Kazakh, then Russian, then English, the first the phone has. Only
  installed voices that work without the network are used. Without one, the switch shows *No
  Kazakh, Russian or English voice is installed for offline speech* and nothing is said.
- **The switch.** *Announce payments aloud* under the Issue button, on by default, kept per shop
  name in the app's private preferences (`cashier_voice`): on until turned off, the quiet signal
  off until turned on, neither changing the other (`CashierVoicePrefs`, test:
  `CashierTotalsTest.theVoiceIsOnAndTheQuietSignalOffUntilTheCashierSwitchesThem`).
- **Lifetime.** Android's `TextToSpeech` is created when the cashier screen opens with the switch
  on, and shut down when the screen closes or the switch is turned off (read from the code; the
  `TextToSpeech` calls are not tested). Nothing is said while
  another screen is in front; what settled meanwhile is said on return (see *Not lost, not late*).
  Closing the cashier ends its watch: an order paid while it is closed is not announced.
  Nothing of the watch is saved, so after the app restarts (or the cashier is opened again) an
  order said before is not said twice, one still queued when the cashier closed is not said
  later, and one still unmined is said once when it is mined (`CashierAnnouncerRestartTest`).

### Quiet signal

For a noisy market or a quiet café, the switch *Quiet signal* under the voice switch makes the
phone vibrate briefly and the screen flash green once when an order is paid. It follows the same
rule as the voice (paid in full by mined payments, seen turning so by the open screen,
within 2 minutes) but has a queue of its own (`CashierAlerts`, tests: `CashierAlertsTest`):
it works with the voice or instead of it, and signalling an order never takes it off the voice's
queue. It shows and says nothing about the order. Off by default, kept per shop name next to the
voice switch (`cashier_voice`, key `signal:<shop>`, removed with the wallet); turning it on does
not replay earlier payments, and it never changes the voice switch. It uses the `VIBRATE`
permission the app already holds; a phone without a vibrator only flashes. The vibration and the
flash are Android and Compose code, not unit-tested, and have not been seen on a device.

Known limit: a payment that arrived while the screen was closed but that the wallet only finds
while it catches up after the screen opened is announced then, since the screen sees it turn
*Paid*. The speech has been checked by unit tests only; it has not been heard on a device yet,
and the engine's callbacks that report an utterance said are Android code, not unit-tested.

## Storage

Orders live in the app's private files, `cashier/<account id>.json`, written through a
temporary file and a rename; if a save stops after the old file was removed, the next start
reads the orders back from the temporary file (`CashierLedgerStoreTest`). Orders older than 35 days are dropped; the order counter keeps
counting. Pruning changes no Z-report of a day still kept; a payment that comes later for a
dropped order is an unknown order, and the month report gives its payments no rate
(`CashierShopMonthPruneTest`: 36 days of a shop). If the phone's date is more than 35 days after the newest order, pruning by it would
drop even the newest order, so every order; its clock may have jumped ahead: then nothing is dropped and the cashier
screen says to check the date (`CashierLedgerTest.aClockThatJumpedFarAheadDropsNoOrder`). A file that cannot be read is renamed `.damaged` (`.damaged-2`, `-3`… when one is
already there, so an earlier one is never replaced) and a new ledger starts; the cashier screen
then says in red that the saved orders could not be read, that their file was kept, and that
numbering starts again from 1. If the file cannot be moved aside, nothing is saved over it.
A file is read exactly or not at all: one cut short anywhere, a number with a fraction or past
its type (never cut or wrapped into another order number), a list where a value belongs, or two
different orders with one number or one code (which is real cannot be told, so neither is
dropped) is not read and is kept aside as above. The same order written twice is read once; a
gap in the order numbers is read as it is and the counter goes past it; an order issued in the
future is kept and on the book while open; one whose issue time no clock can show (before 1970
or after 9999) is dropped like any order that could not have been issued
(`CashierLedgerLoadTest`).
The memo journal's monthly report of the same wallet reads this file only to value its incoming
transactions at the rates of issue (`CashierLedgerStore.peek`); it moves, renames and writes
nothing (`CashierLedgerStoreTest.theMonthReportReadingAMissingOrDamagedBookChangesNoFile`).
If a save fails (a full disk, a folder that cannot be written), the cashier screen says in red
that orders could not be saved and that the latest ones are lost if the app is closed, until a
later save works (`CashierLedgerStoreTest.aLedgerThatCouldNotBeSavedIsReportedUntilASaveWorks`);
the screen's own wiring of that line is read from the code, not tested.
An order in a readable file that the app could not have issued is dropped alone, never read as
it is: a ZEC amount of zero, below zero or not worth its tenge at its rate (beyond one zatoshi),
a rate or tenge amount out of range, a shop, code or number no memo can carry, or a second order
with a number or code already taken. Otherwise a dust payment with its memo could settle it, or
it could not be drawn. The order counter read from the file is never below the highest order
kept plus one, so no number is handed out twice; it stops at 999 999 999, the nine digits the
memo's note carries (tests: `CashierAdversarialTest`).
Nothing is sent
anywhere: the Z-report leaves the phone only through the Android share sheet.

Nothing the cashier writes or shows to another device depends on the phone's language: the
ledger file, the invoice link, the Z-report CSV and its hash, the shift QR and the receipt's
time keep a decimal point and Western digits, and memos and donor codes in capitals are read the
same on a Turkish or Azerbaijani phone, where *I* and *i* do not pair (tests:
`CashierLedgerTest.aLedgerSavedInOnePhoneLanguageIsReadTheSameInAnother`,
`CashierLinkCheckTest.theInvoiceLinkIsTheSameWhateverThePhonesLanguage`,
`CashierZReportTest.theReportIsTheSameFileWhateverThePhonesLanguage`,
`CashierShiftHoursTest.theShiftQrIsTheSameTextWhateverThePhonesLanguage`,
`CashierReceiptTest.theMinedTimeIsInWesternDigitsWhateverThePhonesLanguage`,
`CashierMemoTextTest.onAPhoneInTurkishOrAzerbaijaniAMemoInCapitalsStillPaysItsOrder`).

When the wallet is deleted (Manage Wallets), its ledger file, a temporary file left by a crash
and every `.damaged` copy are deleted with the wallet's Zcash data, and so are the voice, quiet signal and *Hide totals* switches of
its shop unless another wallet's ledger uses the same shop name
(`CashierLedgerStore.clearAccount`). A cashier screen still open on the deleted wallet (left
in the back stack) can no longer save: its orders are never written back
(`CashierDetectionAdversarialTest`). A journal CSV or Z-report written to the app's cache for the
share sheet is deleted at the next app start, not right after sharing, since the app picked in
the share sheet may still be reading it.

## Security

Each claim of this section, with the observer it is about and the test that checks it, is in
[THREAT_MODEL.md](THREAT_MODEL.md#cashier-with-a-viewing-key).

**The cashier device cannot spend.** The Cashier entry exists only on a wallet of type
`ZcashViewingKey`, a wallet imported from a UFVK (Manage Wallets > Watch Wallet). Such a wallet
holds no recovery phrase and no spending key; the SDK imports it with `importAccountByUfvk`, and
a Zcash transaction cannot be signed without the spending key. A stolen cashier phone, or a
cashier who misuses it, cannot move the shop's money. The cashier screen only builds payment
requests (addresses derived from the viewing key) and reads the wallet's transactions.

**What the viewing key reveals.** A full viewing key shows everything of that account, not only
the shop's invoices (this is how Zcash viewing keys work; the list is not tested by this fork):

- every incoming shielded payment, its amount, memo and time;
- every outgoing payment the account makes (recipient, amount, memo, fee), because the UFVK
  includes the outgoing viewing key;
- the balance, and the transparent part of the account if the key has a transparent component.

It does not reveal who paid: shielded senders stay hidden (a Zcash property, not tested by this
fork), and an invoice code is random.

**Who should hold it.** Give the cashier phone the UFVK of an account used **only for receiving
shop payments**. The owner keeps the spending key (recovery phrase) on a separate device, ideally
offline, and moves the takings from there. Do not use an account whose outgoing payments are
private (salaries, suppliers) as the cashier account: anyone with the cashier phone sees them.
Treat the UFVK as confidential (unlike a public fund such as Ashyq Qor, which publishes its key on
purpose): whoever has it sees the shop's sales. If a cashier phone is lost, the money is safe but
the sales history is not; move to a new account and a new viewing key.

**Only a shielded address gets invoices.** Before the first state the screen checks the wallet's
receive address (`CashierReceiver`): a Sapling address, or a Unified Address with an Orchard or
Sapling receiver, is shielded; a transparent address, a Unified Address whose only receiver is
transparent, or anything that cannot be told, counts as public. Then a red notice says payments
to it are public, Issue and the products are disabled, `issue` itself refuses, and no invoice
link or QR is shown, since such a payment would show sender and amount to everyone and carry no
memo to match. The wallet's own receive address is reduced to its Orchard receiver when it has
one, so a normal viewing key always passes. The links refuse a transparent address on their own
too, whatever the screen decided: the invoice and the remainder carry a memo, which ZIP-321 does
not allow to a transparent address, and the shop's own link checks the address itself, for
`t1`, `t3`, `tm`, `tex1` and `textest1` addresses, a TEX address written in capitals (as an
alphanumeric QR code carries it) included (`CashierShieldedOnlyTest`).

**What the customer sees.** The QR and link carry the shop's address, the ZEC amount, the memo
(shop, code, order number, tenge amount) and a label in clear text. They are meant for the paying
customer; anyone who photographs the screen sees the same. The memo in the link is base64url, readable by
anyone who has the link; it is encrypted only inside the transaction on chain. Party by party:
[WHO_LEARNS_WHAT.md](WHO_LEARNS_WHAT.md).

**Who sees what of one sale.** Each cell names the code, test or claim it rests on; "Zcash, not
tested here" marks what is the protocol's or the SDK's, as THREAT_MODEL says. *Owner* means
someone with the viewing key only, without the cashier phone's ledger. *Rate sources* are the
price server and nationalbank.kz.

| | Customer (link / QR) | Cashier phone | Owner (viewing key) | lightwalletd server | Rate sources | Public chain |
|---|---|---|---|---|---|---|
| Shop address | yes, in clear (THREAT_MODEL claim 2) | yes, its receive address (`CashierInvoice.uri`) | the account the key belongs to (Zcash, not tested by this fork) | not from the cashier: its code opens no connection (`PrivacyRulesTest.memoJournalAndCashierOpenNoNetworkConnection`) | no, none is sent (`NationalBankRequestTest`, `CashierNetworkSurfaceTest`) | not for the Orchard payment (THREAT_MODEL, *Not protected*); a transparent address gets no invoice at all (`CashierShieldedOnlyTest`) |
| ZEC amount | yes, in clear (claim 2, `CashierA11yTest.theInvoiceLinkCarriesAmountMemoAndLabel`) | yes, matched to the order (`CashierMatch`) | yes, every incoming payment (*What the viewing key reveals*; Zcash, not tested by this fork) | no, encrypted (claim 1; Zcash, not tested by this fork) | no (`NationalBankRequestTest`, `CashierNetworkSurfaceTest`) | no, encrypted (claim 1; Zcash, not tested by this fork) |
| Memo: shop name, order code, order number, tenge | yes, base64url in the link (claim 2) | yes, the code is the match key (`CashierMatch`, `CashierLedgerTest.aCodeIsNeverUsedTwice`) | yes, the memo (*What the viewing key reveals*) | no, encrypted (claim 1) | no (claim 65) | no, encrypted (claim 1) |
| Which order a code is, its rate of issue | its own order only (`CashierCustomerDisplayTest.aWaitingOrderShowsItsAmountsNumberAndQrOnly`) | yes, the ledger in the app's private folder, 35 days (`CashierLedgerStore`) | no: the ledger stays on the phone; only a Z-report the cashier shares shows it (`CashierLedgerStore`) | no, nothing is uploaded (claim 12) | no (claim 65) | no |
| Product | yes, in the label (claim 53, `CashierProductTest.aTappedProductIssuesAnOrderAtItsPriceWithItsNameInTheLabelNotTheMemo`) | yes, label and ledger (claim 53) | no, never in the memo (claim 53) | no (claim 53) | no (claim 53, claim 65) | no (claim 53) |
| Who paid | the customer's own wallet | no: shielded senders stay hidden (Zcash, not tested by this fork) | no, the same | not from the cashier | no | no (Zcash, not tested by this fork) |
| The phone's IP address and timing | no | — | no | yes: sync and fetched transactions (THREAT_MODEL, *Not protected*) | yes: IP, time and today's date (claim 34, `NationalBankRequestTest.theDateIsTheOnlyParameter`) | no |


**If the lightwalletd server lies.** The cashier trusts the server for blocks and heights as
upstream does (THREAT_MODEL, claim 50). What a server that lies or withholds can do, what the
cashier then shows, and what backs it:

| The server | The cashier shows | Backed by |
|---|---|---|
| hides a payment | the order stays *Waiting*, then *Expired* once the tip passes its 12 blocks; nothing is said | `CashierDetectionAdversarialTest.aReorgThatRemovesTheNoteTakesTheOrderBackFromPaid`, `CashierVoiceStatesTest.waitingExpiredUnderpaidOrUnminedSaysNothingInAnyLanguage` |
| shows it later | it still pays the order, marked *Paid after expiry* when mined after the expiry height | `CashierBlockExpiryTest.aPaymentMinedAfterTheExpiryHeightStillPaysButIsLateWhateverItsTimestamp` |
| undoes the block of a payment | the order leaves *Paid*; back unmined it is *waiting for confirmation*, never *Paid* | `CashierDetectionAdversarialTest.aReorgThatRemovesTheNoteTakesTheOrderBackFromPaid` |
| lists a transaction twice or in another order | the book is the same; an unmined copy is never called mined | `CashierDetectionAdversarialTest.theOrderOfTheListingNeverChangesTheBook`, `aTransactionListedTwiceCountsOnceAndAnUnminedCopyIsNeverCalledMined` |
| reports a tip too high | open orders turn *Expired* early | `CashierBlockExpiryTest.waitingUntilTheTipReachesTheExpiryHeight` |
| reports a tip too low | orders stay *Waiting* past their 15 minutes: the clock does not expire them | `CashierBlockExpiryTest.movingThePhoneClockForwardDoesNotExpireAnOrder` |
| reports a network height far ahead of the wallet | no invoice is issued (*Wallet is N blocks behind*) and the shift check marks *Synced* bad | `CashierSyncLagTest.behindByAsManyBlocksAsAnInvoiceHoldsItsRateMayNot`, `CashierShiftCheckTest.aWalletTooFarBehindTheNetworkIsNotSyncedWhateverItSays` |
| gives block times that do not fit the phone's clock | the shift check marks *Clock* bad | `CashierShiftCheckTest.aClockBehindTheNewestBlockIsWrong`, `aClockFarPastTheEstimatedTipIsWrong` |
| invents a payment to the shop | it cannot make one the viewing key decrypts without sending real ZEC (Zcash, not tested by this fork) | THREAT_MODEL claim 1 |

The cashier sends nothing (it holds a viewing key, `CashierCannotSpendTest`), so the wallet's
retry of a send through other servers (`ZcashSendFlow`, `ZcashSendFlowTest`) is the customer's
side, not the cashier's. What the shop can do: choose another server in the wallet's settings
(upstream's list, or one the user adds; THREAT_MODEL claim 65), and treat *Synced* or *Clock*
marked bad in the shift check as a reason to stop issuing. Comparing with a second server is a
check by hand; the fork does not do it.

## Not covered

- The talking cashier has not been heard on a device: the words, the language choice and when
  an order is announced are unit-tested, the `TextToSpeech` calls are not.
- On 19 Dec 2026 the cashier ran on an Android emulator with the testnet build and a fund's
  viewing key: sync, the rate, orders issued with their QR, an order turning *Expired*, payments
  without an order, and the Z-report export with its SHA-256. Later that day, with the build on
  the emulator (installed 19 Dec 14:50), six invoices were paid on testnet (#7 to #12), each with its txid: order #7 from
  Unstoppable (txid `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`, *Paid ✓*, block 4763011) and order #8 from Zingo (txid
  `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7`, mined after the order had expired by blocks: *Paid ✓ · Paid after expiry*, with a
  receipt citing the txid). A donation to the fund whose address belongs to the same testnet
  wallet (txid `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019`) was listed under *Payments without an order* as *Memo names another
  shop*, not counted as an order. With the rc4 APK, order #10 (150 ₸ = 0.00048715 ZEC) was paid
  by pasting its link into Send, txid `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370`, *Paid ✓* with the receipt
  ([recording](video/cashier-e2e.mp4)); before it, order #9 (200 ₸ = 0.0006524 ZEC, memo `AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT`) was paid with the rc4 APK by pasting its link into Send, which filled the amount and the memo: txid `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053`, *Paid ✓* in block 4763123. Order #11 (500 ₸) was paid the same way with the app in Kazakh: txid `7e40ad37…`, *Төленді ✓* in block 4763232 ([clip](video/cashier-e2e-kk.mp4)). Order #12 (400 ₸, in Kazakh) was first paid half: *Кем төленді* with the missing 0,00064231 ZEC (≈ 200 ₸); its remainder QR asked exactly that with the same memo, and once it was paid the order turned *Төленді ✓ · Мерзімнен кейін төленді · Бөліп төленді*, late because the two payments took longer than 12 blocks (txids `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7` and `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff`). The Z-report rows of these orders were not recorded. The payments were
  checked on an Android emulator (ARM64 system image, testnet); not on a phone.
- Fixed after the live run and checked live: a `zcash:` link pasted into the recipient field of Send (the first step of a send) now fills the amount and the memo as a scanned one does; on the emulator it had kept only the address (upstream behaviour). With the rc4 APK, pasting order #9's link filled both and the order turned *Paid ✓* (txid `9ae84df8…`, block 4763123). A link the strict parser refuses still fills nothing (`PastedPaymentLinkTest`). Changing the recipient from the send screen itself still takes only the address of a link.
- One phone, one ledger: two cashier phones of one shop each keep their own orders and numbers.
  A code shared by both is unlikely (40 random bits) but not excluded, and each Z-report covers only its own
  phone's orders. What the shop owner sees with two phones on one viewing key: both number from
  #1, so each has an order #1; a payment pays the order whose code it carries, so it turns *Paid*
  only on the phone that issued it, and the other phone lists it under payments without an order
  as an unknown order, never as its own order of the same number. Each phone's reconciliation
  agrees with its own Z-report: the other phone's sales are its "payments without an order". The
  shop's day is the two Z-reports together, each phone's paid orders once
  (`CashierTwoPhonesTest`).
- The cashier never sends a refund: it needs the spending key. It prepares the request and
  tracks its status (*Refund by receipt* above); the owner sends it from the spending wallet.
