# Video storyboard: the tenge cashier (2:55)

A motion-design presentation built around real screen recordings. Nothing in the phone frame is a
mock-up: every clip and still below is a recording or screenshot of the rc4 testnet build (latest release: rc5) on an
Android emulator (ARM64 system image), made on 19 Dec 2026. Every sentence of the voice-over is
stated in the README; where a picture does not show what the voice says, the shot notes say so.

## Look

- Dark background (near black), gold accents for chapter numbers, labels and thin rules.
- Numbered chapters: a gold number and a short gold label (for example `03 · ONE LINK, ONE QR`).
- Text on the left, a phone frame on the right with the real recording inside it.
- Caption in small grey type under the phone on every app shot: **Android emulator, testnet**.
- Voice: English, at most 2.3 words a second; all lines together are 1,407 characters.
- Sources of the clips: `docs/video/` and `docs/img/` in this repository, and the raw screen
  recordings in `~/Desktop/видео-кадры/живые-оплаты/` (not in the repository). Seconds below are
  positions in those files. Cut only; do not speed up a recording without a "sped up" mark.

## Part 1: the problem (0:00–0:15)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 0:00–0:07 | A shop prices in tenge | Text card, no phone. Gold words appear one by one: *tenge*, *ZEC*, *every minute* | none | A shop in Almaty prices everything in tenge. Zcash moves every minute. |
| 0:07–0:15 | A screenshot is not money | Text card. Gold words: *screenshot*, *swapped QR* | none | And a screenshot of a transfer, or a swapped QR code, is not money. |

## Part 2: the solution (0:15–0:30)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 0:15–0:23 | A cashier that cannot spend | Still `docs/img/live-u-cashier-invoice-qr.png` (order #7, 1 000 ₸, its QR, *Waiting*) | Android emulator, testnet | This Unstoppable Wallet fork turns an Android wallet into a cashier holding only the shop's viewing key. |
| 0:23–0:30 | It sees, never spends | `~/Desktop/видео-кадры/живые-оплаты/s1.mp4` 0.0–7.0 (the shift check, five green lines, shop name) | Android emulator, testnet | It sees the shop's payments. It cannot move money. |

## Part 3: how it works (0:30–1:50)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 0:30–0:43 | `01` Prices in tenge | `s1.mp4` 0.0–11.0 (150 typed, `≈ 0.00048715 ZEC`, `1 ZEC = 307,914 ₸`, the price source line, *Issue order #10*) | Android emulator, testnet | Type a price in tenge. It becomes ZEC at the current price and the National Bank rate. |
| 0:43–0:56 | `02` One link, one QR | `s1.mp4` 11.0–21.9 (order #10, its QR, *Waiting*, *Copy* and *Share*, the share sheet with the `zcash:` link) | Android emulator, testnet | One standard payment link and QR carry the amount and the order's memo. The order shows Waiting. |
| 0:56–1:10 | `03` Paste fills amount and memo | `~/Desktop/видео-кадры/живые-оплаты/s2.mp4` 6.0–20.0 (the link pasted into *Enter Address*, then *Send ZEC* with 0.00048715 and the memo `AQ1\|dukeni-almaty\|VHCV4E44\|#10 150 KZT`) | Android emulator, testnet | The customer pastes the link into Send. Before our fix, only the address came through; now amount and memo fill in. |
| 1:10–1:25 | `04` Paid only when money arrives | `docs/video/cashier-e2e.mp4` 21.0–30.0 (*Confirm Send*, then the cashier: order #10 *Paid ✓* and the receipt with txid `370056eb…4464b370`), then still `docs/img/live-p5-paid10.png` for 2 s, then 4 s of order #12 in Kazakh: still `docs/img/live-u12-partial-kk.png` (*Кем төленді*, "0,00064231 ZEC жетпейді (≈ 200 ₸). Тауарды әзірге бермеңіз.") for 2 s, cut to `docs/img/live-u12-paid-kk.png` (*Төленді ✓ · Мерзімнен кейін төленді · Бөліп төленді*) for 2 s | Android emulator, testnet | Paid appears only once the payment is mined. Until then, it says waiting. The receipt names the transaction. |
| 1:25–1:38 | `05` The same cashier in Kazakh | `docs/video/cashier-e2e-kk.mp4` 4.0–12.0 (500 ₸, *№11 тапсырысқа шот шығару*, the QR, *Күтуде*), then 17.0–21.0 (the link pasted, then *Жіберуді растау* with the memo `#11 500 KZT`) | Android emulator, testnet | The same cashier in Kazakh: order eleven, five hundred tenge, paid end to end on testnet. |
| 1:38–1:50 | `06` End of day | `docs/video/cashier-e2e-kk.mp4` 21.5–25.6 (the day's orders #3 to #11, *Төленді ✓* with blocks, #8 *Мерзімнен кейін төленді*, the *Ауысым есебінің QR-коды* header), then hold its last frame | Android emulator, testnet | At closing: every order with its block. The app also exports a Z-report CSV with its SHA-256, and a shift QR. |

Notes on part 3:
- Shot `06`: Z-report export: not in this recording. The shot shows the order list and the shift
  QR header; the export with its SHA-256 was run on the emulator (README, *What is proven*) but not
  recorded, so the voice says the app "also exports" it. If a recording is made before the edit, put it here.
- The talking cashier is not in the video: its voice was not recorded on a device.

## Part 4: proof (1:50–2:20)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 1:50–2:02 | Six live testnet payments | Card with six rows in gold mono type: `#7 1 000 ₸ 29e605fd… block 4763011`, `#8 300 ₸ 7001c619… paid after expiry`, `#9 200 ₸ 9ae84df8… block 4763123`, `#10 150 ₸ 370056eb…`, `#11 500 ₸ 7e40ad37… block 4763232`, `#12 400 ₸ 3bcf4a34… + 785b650a… in two parts, late`; small lines: *#7 from Unstoppable, #8 from Zingo, #9 to #12 by pasted link* | Android emulator, testnet | Six orders paid live on testnet; the README lists their transactions. |
| 2:02–2:12 | 1825 tests, all pass | Card: `855 + 936 + 34 = 1825`, *one full run at ddd42ac5e*, *540 cashier tests* | none | 1825 unit tests pass, 540 of them for the cashier, in one full run at a named commit. |
| 2:12–2:20 | Check it in 5 minutes | Screenshot of the README block *Check it in 5 minutes* (the three commands and their expected output) | none | Check it yourself: hash the APK, decode a memo, run the 540 cashier tests. |

Full txids for the card's small print (from the README): `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`,
`7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7`,
`9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053`,
`370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370`,
`7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f`,
`3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7`, `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff`.

## Part 5: privacy (2:20–2:40)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 2:20–2:30 | Viewing key only | Still `docs/img/live-k1-invoice-kk.png` (order #11 in Kazakh) | Android emulator, testnet | The cashier holds only a viewing key. The memo travels encrypted by Zcash itself; the QR shows it in clear. |
| 2:30–2:40 | Who learns what | Screenshot of the table in `docs/WHO_LEARNS_WHAT.md`, then a gold list of the eleven hosts from its *Which hosts* paragraph | none | A source test lists the eleven hosts the cashier relies on, plus any server you add. |

## Part 6: ending (2:40–2:55)

| Time | On-screen title | Picture | Caption | Voice-over |
|---|---|---|---|---|
| 2:40–2:55 | Unstoppable Kazakhstan | End card: name, repository link, small lines *Cashier: testnet, Android emulator only; not run on a phone or on mainnet. Gift link: also run on a real phone, on testnet and mainnet.*, *Recorded with rc4; latest APK rc5.* and *Voice: ElevenLabs via vidIQ. Code: with Claude.* | none | Unstoppable Kazakhstan. Take Zcash in tenge. Hand over the goods only when the money is there. |

## Checks before export

- Voice-over: 16 lines, 1,407 characters (counted from the tables above).
- Every app shot carries *Android emulator, testnet*.
- No frame shows a recovery phrase or a mainnet address; all addresses in the clips start with `utest`.
- Order #12 shot in chapter `04`: its underpaid and paid states are stills, not a recording; the line "Until then, it says waiting" is about order #10.
- Recount the tests against the README on the day of the edit; if the README number changed, change part 4.
