# Unstoppable Wallet: Kazakhstan edition (Android fork)

Fork of Unstoppable Wallet for the Unstoppable Challenge question "What would you add to a Zcash wallet built for Kazakhstan?". Branch: `kazakhstan-edition`.

## What was added and why

| Feature | Why for Kazakhstan |
|---|---|
| Kazakh interface (`values-kk`, language list entry "Қазақша" with flag) | Users read prices, fees and warnings in their own language. |
| Tenge (KZT, ₸) as base currency, with the National Bank of Kazakhstan rate as a fallback | A shop or a donor thinks in tenge, not dollars. |
| Zcash payment request on Receive: amount, memo (up to 512 bytes, live byte counter) and label, encoded as a ZIP-321 link and QR | A shop or a fund can issue "pay 0.05 ZEC, memo = order number" and match the shielded payment by memo. |

The memo is the point for the Ashyq Qor fund: donations carry `AQ1|<campaign>|<donor_code>` (format in the Ashyq Qor `CONTRACT.md`), and the fund's page produces the same ZIP-321 link. A donor can scan it with this wallet or paste the link, and the memo reaches the fund unchanged. Any shop can use the same flow with its own order number.

## How to try each feature

Build: `./gradlew :app:assembleBaseDebug` (run it from a path without non-ASCII characters).

1. **Kazakh:** Settings > Appearance > Language > Қазақша.
2. **Tenge:** Settings > Appearance > Base Currency > KZT. Prices appear in ₸ after the first rate download (needs internet).
3. **Payment request:** Balance > ZEC > Receive > Shielded > Set Amount. Enter amount, memo, optional label > Confirm. The QR and the Copy/Share link become `zcash:<address>?amount=...&memo=...&label=...` (memo base64url as ZIP-321 requires). A transparent address asks for the label only (no memos there).

## Screenshots (Android emulator, debug build, empty wallet)

| Screen | File |
|---|---|
| Base currency list with KZT and the flag | [01](docs/kazakhstan-edition/01_currency_list_kzt.png) |
| Balance in tenge | [02](docs/kazakhstan-edition/02_main_screen_tenge.png) |
| Receive ZEC, plain address | [03](docs/kazakhstan-edition/03_receive_zec_before.png) |
| Set Amount with Memo and Label | [04](docs/kazakhstan-edition/04_receive_memo_label_dialog.png) |
| Resulting request and QR | [05](docs/kazakhstan-edition/05_receive_payment_request_qr.png) |
| Language list with Қазақша | [06](docs/kazakhstan-edition/06_language_list_kazakh.png) |
| Settings in Kazakh | [07](docs/kazakhstan-edition/07_settings_kazakh.png) |
| Balance in Kazakh and tenge | [08](docs/kazakhstan-edition/08_main_screen_kazakh_tenge.png) |
| Set Amount in Kazakh | [09](docs/kazakhstan-edition/09_receive_dialog_kazakh.png) |
| Request in Kazakh | [10](docs/kazakhstan-edition/10_receive_request_kazakh.png) |

## Tests

Unit tests (`:walletkit:testDebugUnitTest`), all passing in the last run:

- `ZcashRequestUriTest`: 9 tests (ZIP-321 request building, memo encoding, byte limit)
- `ZcashPaymentUriTest`: 16 tests
- `AddressUriParserAmountTest`: 9 tests (amount and percent-encoded `&`/`=` in payment links)
- `FallbackFiatRatesTest`: 8 tests (National Bank RSS parsing, 12-hour cache, keeping the last good rate on failure)

The emulator run also found and fixed two real defects in this branch: the tenge rate was fetched only on a manual refresh (all prices read "n/a"), and the memo and label fields lost keyboard focus after each key.

## Known limits

- Tenge rates are a display fallback only: the official National Bank USD rate multiplies USD prices. It is not a market rate, and nothing in sending or swapping depends on it.
- Kazakh covers 578 strings, the core wallet screens. Other screens fall back to English (for example "Blockchain Settings", "About App", "Receive ZEC", "Shielded" are still English). The translation was machine-assisted and needs review by a native speaker before release.
- The amount field of the request dialog is a plain text field (inherited from upstream) and does not reject letters.
- Tested on an emulator with an empty wallet and no real payment; scanning the QR with a second wallet and receiving a memo on mainnet is not yet verified end to end.
- iOS is not touched. No upstream pull request yet.
