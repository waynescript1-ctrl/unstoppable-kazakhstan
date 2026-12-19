# Comparison with other Zcash payment projects (category I)

Three Zcash payment projects side by side. The column for this fork names the test or the
recorded run behind each line. The other two columns repeat only what each project says about
itself in its submission text; we did not check any of it. *Not stated* means its submission
text does not say.

| | Unstoppable Kazakhstan (this fork) | ZecWaiter | ZecDesk |
|---|---|---|---|
| What it is | A cashier inside an Android wallet: tenge amount → ZIP-321 invoice → *Paid ✓* | An AI café waiter (their claim, not checked by us) | An HTTP 402 API with ZIP-321 payment (their claim, not checked by us) |
| Where it runs | The wallet on the shop's own phone; the fork runs no server of its own (the repository holds no server code; not a test) | Not stated | Behind an HTTP 402 API (their claim, not checked by us); the host is not stated |
| Where the spending key is | Not on the cashier phone: the cashier opens only in a wallet made from a viewing key (`CashierCannotSpendTest`) | Payments are watched with a viewing key and zcash-devtool (their claim, not checked by us); where the spending key is kept: not stated | Not stated |
| Tenge rate and its date | National Bank of Kazakhstan rate; the screen shows its source and date, for example *₸ rate: National Bank of Kazakhstan, 19.12.2026* (`CashierRateSourceTest`) | Prices in ₸ (their claim, not checked by us); rate source: not stated | Not stated |
| Invoice expiry | By block height, 12 blocks after issue; the phone's clock does not move it (`CashierBlockExpiryTest`) | Not stated | Not stated |
| End-of-day report | Z-report CSV with its SHA-256, no memo text in it (`CashierZReportTest`) | Not stated (a kitchen screen is claimed, not checked by us) | Not stated |
| Kazakh interface | 1937 of 1937 strings (`check_translations.py`); live: order #11 issued, paid and shown *Төленді ✓* with the app in Kazakh (txid `7e40ad37…`, [25 s clip](video/cashier-e2e-kk.mp4), [paid](img/live-k4-paid11-kk.png)) | Not stated | Not stated |
| Live testnet payments with txids | Orders #7 to #12 on an emulator, #10 also as a [30 s recording](video/cashier-e2e.mp4), #11 in Kazakh ([clip](video/cashier-e2e-kk.mp4)), #12 underpaid then paid by its remainder QR, txids in [HOW_WE_TESTED.md](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) | A recorded end-to-end payment (their claim, not checked by us); txids: not stated | Not stated |
| ZIP 321 conformance | All 147 zip321-kit vectors run: 127 agree, 8 refused on purpose, 11 left to the Zcash SDK's address check, 1 mismatch (a draft `tutest1` address); MUST violations 17 → 0 (`Zip321ConformanceTest`, `Zip321StrictTest`) | ZIP-321 QR (their claim, not checked by us); conformance: not stated | ZIP-321 payment (their claim, not checked by us); conformance: not stated |
| Other | Talking cashier, AQ1 donation memos, memo journal ([README](../README.md#2-project-description)) | A kitchen screen (their claim, not checked by us) | Secrets scrubbed before a request reaches the AI (their claim, not checked by us) |

Sources for the other two columns: the projects' submission texts as summarised above. If either
project publishes more, this table should be updated from it.
