# Checking payment links without a phone

The cashier shows an invoice's QR code only after its link reads back, through the wallet's own
ZIP-321 parser, as exactly that order paid to this wallet. A pasted link is checked the same way
([CASHIER.md](CASHIER.md#swapped-qr-codes-and-links)). `CashierLinkCommandTest` runs that same
code on a file of example links, on a computer, with no emulator and no network:

```
./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests '*CashierLinkCommandTest'
# 4 tests pass (needs JDK 21 and the Android SDK)
```

The examples are in
[`cashierLinkExamples.tsv`](../walletkit-chain-zcash/src/test/resources/cashierLinkExamples.tsv),
one per line, tab-separated: name, the verdict the check must give, and for a link the wallet
reads, its amount, memo and label. A new line is a new case; the test needs no change.

## What the file holds

- **The cashier's address** is a Sapling testnet address the tests already use
  (`CashierLinkCheckTest`). The address of the live runs is not in the repository, so the links
  below are the live orders' links rebuilt on that address: same amount, memo and label.
- **Orders #9 to #12**, the live testnet orders of
  [HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026): number, invoice
  code, tenge and ZEC. Orders #7 and #8 are left out: their memos were not recorded.
- **What order #12 still missed** after its first half: 0.00064231 ZEC.

The tests:

| Test | What it asserts |
|---|---|
| `everyLinkGetsTheVerdictTheFileSays` | `CashierLinkCheck.check` gives each link the verdict of its line |
| `everyLinkTheWalletReadsHasTheAmountMemoAndLabelTheFileSays` | the wallet's parser reads the amount, memo and label of the line |
| `theOrderLinksAreTheLinksTheCashierBuilds` | each order's link in the file is exactly what `CashierInvoice.uri` builds for it |
| `theFileHoldsFourOrdersOneRemainderAndTenLinksTheWalletRefuses` | the file still holds the cases this page lists |

## The examples and their verdicts

Links that pass:

| Example | Verdict | Why |
|---|---|---|
| order #9 invoice (200 ₸, 0.0006524 ZEC) | Matches 9 | this address, the order's amount and memo `AQ1\|dukeni-almaty\|CS5ZNJHB\|#9 200 KZT` |
| order #10 invoice (150 ₸, 0.00048715 ZEC) | Matches 10 | the same, memo `…\|VHCV4E44\|#10 150 KZT` |
| order #11 invoice (500 ₸, 0.00160844 ZEC) | Matches 11 | the same, memo `…\|G0742JDA\|#11 500 KZT` |
| order #12 invoice (400 ₸, 0.00128462 ZEC) | Matches 12 | the same, memo `…\|1J8Z0GXX\|#12 400 KZT`; its memo parameter is the one decoded from the live remainder QR |
| order #12 remainder (0.00064231 ZEC) | Remainder 12 | exactly what the Underpaid order still misses, with its own memo |

Links that pay this cashier, or claim to, but are not an order's invoice. The cashier's *Check a payment link*
says *Do not use this link* (Changed, OtherAddress) or *Do not take it as a paid order* (NoOrder):

| Example | Verdict | Why |
|---|---|---|
| order #9 with its note edited to 20 KZT | Changed 9 | the code names order #9, but the memo is not the order's |
| order #11 with its amount lowered to 0.0016 | Changed 11 | the memo is the order's, the amount is not |
| order #11's code under another shop | NoOrder | no order of this shop has that code |
| order #10 to another address | OtherAddress | it pays someone else, whatever its amount and memo say |

Links the wallet's ZIP-321 parser refuses (the cashier says *Not a Zcash payment link this wallet accepts*):

| Example | Verdict | Why |
|---|---|---|
| plain text `hello` | NotALink | not a link |
| the address without `zcash:` | NotALink | an address is not an invoice |
| a `bitcoin:` link | NotALink | another scheme |
| order #10 with the amount given twice | NotALink | a parameter may appear once |
| order #10 with 9 decimals | NotALink | ZEC has at most 8 |
| order #10 with an exponent (`4.8715e-4`) | NotALink | only plain digits |
| order #10 with a plus sign | NotALink | no sign |
| order #10 with a `req-` parameter | NotALink | the wallet knows no required parameter |
| order #10 with a padded memo (`YQ==`) | NotALink | ZIP 321 memos are base64url without padding |
| order #10 with a broken escape in its label (`a%2`) | NotALink | not valid percent-encoding |

The same rules are tested one by one in `CashierLinkCheckTest`, `Zip321StrictTest`,
`ZcashUriAmountTest` and `ZcashUriRulesTest`, and against all 147 zip321-kit vectors in
`Zip321ConformanceTest`.

## The QR code holds the link

`CashierQrRoundTripTest` encodes each of the five links above that pass (four orders and the
remainder) at the error correction level the cashier screen sets: the screen asks its QR library,
qrose 1.1.2, for `MediumHigh`, which qrose encodes as level Q (read from qrose's bytecode). The
test encodes with ZXing at level Q, not with qrose, whose encoder is internal to it; black modules
on white with a quiet zone. ZXing, the decoder of the wallet's own scanner, reads the pixels back.
The text read must be byte for byte the link, at level Q, and the check must give it the same
verdict. ZXing was already in the build; the test adds no library.

```
./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests '*CashierQrRoundTripTest'
# 3 tests pass
```

## What this does not show

- That a real phone draws the QR only after this check: that is Compose code
  ([THREAT_MODEL.md](THREAT_MODEL.md), claim 51).
- That qrose draws the same symbol: the test checks the content at the screen's level, not qrose's own encoder.
- That a camera reads the QR off a screen: the test reads clean pixels, not a photo. In the live
  runs the order links were pasted, not scanned; of the cashier's QR codes, only order #12's
  remainder QR was decoded
  ([HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).
- Whether an address is valid for the network: the parser checks its alphabet; the Zcash SDK
  checks the rest on a device.
