# verifyPayments: every order of a shop checked against the chain

One command takes the cashier's journal of orders and the shop's viewing key, finds each order's
payments on chain, and says `PASS n/n` or `FAIL k/n`, with exit code 0, 1 (an order fails) or 2
(an input cannot be read).

```
scripts/verify-payments.sh <journal.csv> <ufvk-file> <birthday-height>
```

or, with a `list-tx` transcript already made:

```
./gradlew -q :walletkit-chain-zcash:verifyPayments -Pjournal=<journal.csv> -Pchain=<list-tx.txt> [-Ptip=<height>] [-PminConf=<n>]
```

## Inputs

- **Journal**: the cashier's Z-report CSV (`CashierZReport.HEADER`), its `order` rows; payment rows
  without an order are skipped. Read: `order`, `shop`, `code`, `status`, `amount_kzt`,
  `rate_kzt_per_zec`, `expected_zec`, `txids`. An extra column `mined_heights` (block heights
  separated by `;`) is read when present; the cashier does not write it.
- **Chain**: what the shop's viewing key sees, as `zcash-devtool wallet list-tx` prints it for a
  view-only wallet (`wallet init-fvk --fvk <UFVK>`, `sync`, `enhance`). Devtool (Zcash's developer
  CLI on librustzcash) decrypts the notes and memos; it talks to the public lightwalletd
  `testnet.zec.rocks:443`. Only outputs received by the wallet count, change does not.

Why devtool: the wallet decrypts notes with the Zcash Android SDK, which runs only on Android.
On a laptop, devtool is the independent decryptor; the Kotlin code here only reads its output.

## What is checked, per order

| Check | Fails when |
|---|---|
| Payments | found by the memo's shop and code, as the cashier matches them; another shop's memo with the same code is not counted |
| Amount | the sum of the received outputs is not the invoice within half a tenge at its rate (`CashierAmount.tolerance`) and the journal says `paid` |
| Status | the journal says `paid` / `underpaid` / `overpaid` and the chain says otherwise, or says `waiting` / `expired` while a payment is on chain, or names txids while none is |
| Memo | its note names another order number or another tenge amount, or is not the cashier's note |
| Txids | a txid of the journal does not pay the order, or a transaction pays it that the journal does not list |
| Blocks | a payment is not mined, has fewer than `minConf` confirmations at the tip, or a `mined_heights` entry has no payment |

A payment to the journal's shop with a code no order has is listed (`not in journal`), not failed.

## Live run on testnet, 20 Dec 2026

Journal: [runs/verify/journal-orders-7-12.csv](runs/verify/journal-orders-7-12.csv), the live
orders #7 to #12 of [HOW_WE_TESTED.md](HOW_WE_TESTED.md) written in the Z-report format, since the
Z-report rows of these orders were not saved on the emulator. Amounts, memos, txids and the blocks
HOW_WE_TESTED records (#7, #9, #11) come from there. The codes of #7 and #8 were not written
down at the time and were taken from the chain view, so for those two the memo check shows only
that the memo's number and tenge amount agree.

Chain: [runs/verify/list-tx-fund2.txt](runs/verify/list-tx-fund2.txt), zcash-devtool commit
`8bb13783`, view-only wallet of the published Ashyq Qor fund2 viewing key
(`infra/fund2.ufvk.txt` in the Ashyq Qor repository, birthday 4760773), the key the cashier
watched; synced to tip 4764943.

Result: **PASS 6/6**, exit 0 ([log](runs/verify/journal-orders-7-12.log)). A copy with three
changes ([tampered journal](runs/verify/journal-orders-7-12-tampered.csv): #8 txid's last digit,
#10 amount, #11 block) gives **FAIL 3/6**, exit 1, one reason per change
([log](runs/verify/journal-orders-7-12-tampered.log)).

Seen on chain: order #12's two payments were mined in blocks 4763356 (`785b650a…`) and
4763366 (`3bcf4a34…`), so `785b650a…` was mined first, although HOW_WE_TESTED calls `3bcf4a34…`
the first half. Both are 0.00064231 ZEC with the same memo, so nothing else changes.

## Tests

`CashierVerifyTest` (14 tests, made-up journals and transcripts): a matching journal passes;
change is no payment; a half paid recorded as paid, another amount, another order number or tenge
amount in the memo, a txid not on chain, an unmined payment, a wrong block and too few
confirmations fail; an expired order with nothing on chain passes and one with a payment fails;
an unknown code is listed, another shop's payment ignored; Rust memo escapes; exit codes 0, 1, 2.

```
./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests '*CashierVerifyTest'
```

## Limits

- The check trusts devtool's decryption and the lightwalletd server it syncs from; a lying server
  can hide a transaction (CASHIER.md). Run it against another server with devtool's `-s` to compare.
- It checks payments in, not refunds out, and does not judge lateness by expiry height: the
  Z-report has no issue height.
