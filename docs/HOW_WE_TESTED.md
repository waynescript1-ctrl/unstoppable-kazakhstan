# How we tested

One page: what ran, where, and what never ran. Every claim in [THREAT_MODEL.md](THREAT_MODEL.md)
names its test; this page says how far those tests reach.

## Unit tests (JVM, JDK 21)

| Module | Command | Last full run |
|--------|---------|---------------|
| `walletkit` | `./gradlew :walletkit:testDebugUnitTest` | 855 tests, all pass |
| `walletkit-chain-zcash` | `./gradlew :walletkit-chain-zcash:testDebugUnitTest` | 933 tests, all pass |
| `architecture-tests` | `./gradlew :architecture-tests:test` | 34 tests, all pass |

The last full run (20 Dec 2026, JDK 21), of all three modules at commit `3e70e99ca`, gave 1822
tests (855 + 933 + 34), none failing; every string is translated at `3e70e99ca` (1989 strings,
10 locales), and `scripts/check-scenarios.sh` gave 52/52 at `78c42c43e`.

What the unit tests reach: everything the cashier decides (memo, amounts, rate age, matching,
expiry by blocks, the Z-report bytes, the receipt text, what the customer display carries, the
shift checks, TalkBack sentences, the voice's words), the ZIP-321 parsing and building, the
National Bank rate parsing and its cache, and the privacy rules (`PrivacyRulesTest`: the memo
journal and the cashier open no network connection, memo and rate code logs only fixed text).
They do not reach Compose drawing, Android services (text-to-speech, the share sheet, the file provider at run time) or the Zcash SDK.

## Emulator runs (ARM emulator, debug build)

The emulator is the AVD `wl_demo`: Android 14 (API 34), Google APIs, `arm64-v8a` system image (`abi.type = arm64-v8a` in its `config.ini`), on an Apple-silicon Mac.

As recorded in [README.md](../README.md) and [FORK_README.md](../FORK_README.md#screenshots-android-emulator-debug-build-empty-wallet):

- Kazakh interface, tenge after the number, payment and donation requests, a request from a
  watch-only wallet, the supply cap, refused payment links.
- The memo journal on the Ashyq Qor fund's testnet transactions (testnet build, the fund's
  viewing key): list, search, kind and campaign filters, CSV export and its hash.
- The cashier with the testnet build and the fund's viewing key: sync, the rate, an order issued
  with its QR, an order turning *Expired*, the list of payments without an order, and the
  Z-report export with its SHA-256.

## Live testnet payments (emulator, 19 Dec 2026)

The build on the emulator (debug, testnet, installed 19 Dec 14:50), on an ARM emulator; the
cashier watched a testnet viewing key.

- **Order #7**, 1 000 ₸ = 0.00323821 ZEC, paid from Unstoppable (Wallet 1) on the same emulator,
  memo typed by hand: txid `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`. The cashier showed *Paid ✓*, block 4763011.
- **Order #8**, 300 ₸ = 0.00097291 ZEC, paid from Zingo (another app, Wallet 2, sent through Nym
  after one Nym timeout): txid `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7`. Testnet blocks came fast and the order had expired by
  blocks; the cashier showed *Paid ✓ · Paid after expiry* and a receipt citing the txid. Screen: [live-b7-cashier-8.png](img/live-b7-cashier-8.png).
- **Test funds**: 0.01 TAZ was sent to each of the two emulator wallets, Unstoppable (txid
  `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210`) and Zingo Wallet 2 (txid
  `0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0`).
- **Path step 2**: Unstoppable scanned the Ashyq Qor fund's ZIP-321 QR from the gallery; the
  amount 0.002 and the memo `AQ1|auyl-mektep|115X5DVS|path live: one donation` were filled in,
  and it sent txid `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019`. In this test setup the fund's address belongs to the same testnet
  wallet the cashier watches, so the cashier listed the payment under *Payments without an order*
  as *Memo names another shop*; it was not counted as an order. For step 3, Zingo (Wallet 2)
  opened the same link and showed its Review screen through Nym; it did not send.
- **Found live, then fixed**: pasting a `zcash:` link into the recipient field of Send kept only the address, the amount and the memo were dropped (upstream behaviour), while scanning kept them. The fix came after this run: a pasted link now fills the amount and memo as a scanned one does, and a refused link fills nothing (`PastedPaymentLinkTest`). It was then checked on the emulator, see order #9.
- **Order #9**, with the rc4 APK (`build-weekend-2026-rc4`, built from `5693d9d41`): 200 ₸ = 0.0006524 ZEC, memo `AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT`. Its link was pasted into Send, which filled the amount and the memo; sent as txid `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053`. The cashier showed *Paid ✓*, block 4763123. Screens: [the filled Send form](img/live-p2-paste-filled.png), [orders #7 to #9 paid](img/live-p4-paid9.png).
- **Order #10**, with the rc4 APK: 150 ₸ = 0.00048715 ZEC, memo `AQ1|dukeni-almaty|VHCV4E44|#10 150 KZT`. The cashier wallet issued it and its link was copied; Wallet 1 pasted it into Send, which filled the amount and the memo; Confirm, Send: txid `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370`. The cashier showed *Paid ✓* and the receipt. Recording: [video/cashier-e2e.mp4](video/cashier-e2e.mp4) (30 s, 540 px, no sound, cut from three screen recordings with the switch between wallets left out); screen: [live-p5-paid10.png](img/live-p5-paid10.png).
- **Order #11, in Kazakh**, with the rc4 APK and the app language Қазақша: 500 ₸ = 0.00160844 ZEC, memo `AQ1|dukeni-almaty|G0742JDA|#11 500 KZT`, invoice code G074-2JDA-J. Wallet 1 pasted the link (*Қою*, *Келесі*, *ZEC жіберу*), which filled the amount and the memo; sent as txid `7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f`. The cashier showed *Төленді ✓*, block 4763232. Clip: [video/cashier-e2e-kk.mp4](video/cashier-e2e-kk.mp4) (25.6 s, no sound; the first 9 s are a screen recording, the QR, Confirm and Paid parts are stills from screenshots). Screens: [invoice](img/live-k1-invoice-kk.png), [Send filled](img/live-k2-paste-filled-kk.png), [Confirm](img/live-k3-confirm-kk.png), [orders #7 to #11 paid](img/live-k4-paid11-kk.png).
- **Order #12, in Kazakh, paid in two parts**, with the rc4 APK: 400 ₸ = 0.00128462 ZEC at 1 ZEC = 311 378 ₸, memo `AQ1|dukeni-almaty|1J8Z0GXX|#12 400 KZT`, invoice code 1J8Z-0GXX-K. Wallet 1 pasted the link and changed the amount to half, 0.00064231 ZEC, keeping the memo. The cashier showed *Кем төленді* (Underpaid) and «0,00064231 ZEC жетпейді (≈ 200 ₸). Тауарды әзірге бермеңіз.» Its *Қалған сомаға QR* (QR for the remainder) decoded to a link to the same address with `amount=0.00064231`, the same memo (`memo=QVExfGR1a2VuaS1hbG1hdHl8MUo4WjBHWFh8IzEyIDQwMCBLWlQ`) and `label=dukeni-almaty #12`. Wallet 1 paid that amount. The order then showed *Төленді ✓* with *Мерзімнен кейін төленді · Бөліп төленді* (Paid after expiry · Paid in parts): the two payments together took longer than the order's 12 blocks, so the second one came after expiry. The receipt read *Төленді: 0,00128462 ZEC*, two transactions `3bcf4a34…2d6f94a7` and `785b650a…fc26e5ff`, *Блокта: 19.12.2026 21:21*; the receipt lines are not in the saved screenshots. The full txids, copied from Wallet 1's transaction details and matching those short forms: `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7` (the half) and `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff` (the rest), each 0.00064231 ZEC plus a 0.0001 fee, with the memo above. Screens: [invoice](img/live-u12-invoice-kk.png), [underpaid](img/live-u12-partial-kk.png), [remainder QR](img/live-u12-rest-qr-kk.png), [paid](img/live-u12-paid-kk.png).

Other screens and clips of these runs are kept on the laptop, not in the repository.

## What never ran

- The Z-report rows of the paid orders above were not recorded; the refund note (an
  overpaid order) was not seen on a device. The payments were checked on an Android emulator (ARM64 system image, testnet); not on a phone.
- Of the features added on 19 Dec, these have a record in the repository: the receipt, *Paid after
  expiry*, the pasted-link fill, and in the Kazakh run of order #11 the shift check (five green lines),
  the rate source line, the fee hint under the QR and the block line (`растау саны: 9 · блок 4763232`).
  Tips (2 000 ₸ + 10 % = 2 200 ₸) and the customer display were seen on the rc3 build; that clip is
  kept on the laptop. The remainder QR was seen in order #12 (above); the public address notice was not seen on the emulator.
- The talking cashier has not been heard on a device; TalkBack reading was not run on a device.
- The midnight carry-over of an open order, a clock that jumped ahead, and a chain reorg were
  run only as unit tests.
- No x86_64 emulator: the Zcash SDK build ships ARM ABIs only.
- That an exported Z-report or month report is byte for byte the file whose hash the app shows
  was not checked on a device; the script for it, `tools/verify-exports.sh`, and its steps are in
  [docs/runs](runs/README.md#uw-11-the-exported-files-match-the-hashes-the-app-shows) (UW 11, not run yet).
