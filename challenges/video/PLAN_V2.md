# PLAN_V2 — two demo videos (motion v2)

Pages: `motion/unstoppable_v2.html` and `motion/zingo_v2.html`, sharing `motion/v2.css` and `motion/v2.js`. All numbers come from `motion/facts.<video>.json`. Each shot's length comes from its line in `narration.<video>.json`: 2.3 words/s + 0.9 s, +1.1 s for a chapter card, with minimum lengths for the real clips. Real footage is in `motion/v2assets/`, made by `motion/v2_assets.sh`. Format: 1920×1080, 60 fps.

Look (owner's reference):
- Near-black background, corner brackets. No bokeh, rays, particles or glow (owner: must not look AI-made).
- White Golos 700 headlines; the key word in the accent colour with a metallic shimmer. Small spaced-caps labels.
- Bottom navigator with 6 segments; top-right caption “Screens: Android emulator, testnet”.
- Transitions: cross-zoom with blur (0.75 s, easeInOutCubic); headlines fly up word by word, blur to sharp, one sheen; phone flies in, slow push-in, short zoom-ins on key UI.
- Unstoppable: champagne gold #E2C27A / #F3DDA0, thin ornament line art. Orange only inside the app screens.
- Zingo: navy, teal #2EE6C5, violet #8B7CFF for names, gold for money, red #FF4D5E for fail closed.

Structure of both: problem → solution → how it works → proof (tests, scenarios, live testnet) → privacy → ending with “Voice: ElevenLabs via vidIQ. Code: with Claude.”

Left out on purpose:
- zns-name-lookup.mp4, zns-qr-label.mp4, Z-mainnet-aaron, Z-local-registry-send: they show a mainnet name that may belong to a real person.
- 11_watch_wallet_testnet.png: it shows part of a viewing key.

Audio:
- `motion/v2_sound.py <video> out.wav`: music and sound effects timed from `v2/timing.<video>.json`.
- `motion/v2_voice_mix.py <video> VOICE_DIR`: puts line01..NN.mp3 at each shot's voice_at, ducks the music, muxes the video, makes the share copy.

## unstoppable: 179.1 s, 334 words, 60 fps → `v2/unstoppable_v2.mp4`, share copy `v2/unstoppable_v2_share.mp4`

| # | id | start | voice at | len | chapter | visual | narration |
|---|---|---|---|---|---|---|---|
| 1 | cold | 0.0 | 0.8 | 5.3 | — | ₸ glyph dissolves into the real order #8 QR modules; typewriter memo of order #8; kinetic headline | A customer pays a shop in Kazakhstan with Zcash. |
| 2 | problem | 5.3 | 6.7 | 12.9 | Problem | Chapter card 01; three numbered cards fly up: ₸ price / #8 proof / lock | The shop needs three things. A price in tenge. Proof that this order was paid. And nobody at the till who can move the money. |
| 3 | solution | 18.2 | 19.5 | 11.1 | Solution | Chapter card 02; title + four icon boxes Cashier → ZIP-321 QR → Customer → Paid, dashed line with travelling dot | This is Unstoppable Wallet, Kazakhstan edition. A Zcash cashier for shops. |
| 4 | invoice | 29.3 | 30.6 | 11.1 | How it works | Chapter card 03; phone glides in, real clip s1.mp4 (order #10 issued, 2×) | The cashier types a price in tenge. The app turns it into ZEC and issues an order with its own number. |
| 5 | qr | 40.4 | 40.7 | 9.6 | How it works | Order #8 QR assembles from its real modules and flies into the phone (B1-invoice8); ZIP-321 link with decoded memo | One ZIP-321 link. One QR code. It carries the amount, and a memo that names the shop and the order. |
| 6 | pay | 50.0 | 50.3 | 9.5 | How it works | Real recording s2.mp4 (customer wallet: amount + memo filled, Confirm Send, 3.5×) | The customer scans it in a Zcash wallet. The amount and the memo are already filled in. |
| 7 | match | 59.5 | 59.8 | 9.6 | How it works | Two 300 ₸ payments cross to Order A / B by memo; phone P4-paid9 | The cashier matches each payment by its memo, not by its amount. Two orders of the same amount never mix. |
| 8 | status | 69.1 | 69.3 | 9.6 | How it works | Status chips; phone U53 partial → real cashier recording (cashier-e2e.mp4, order #10 receipt) | Underpaid, overpaid, late, or still in the mempool: each case gets its own status. Only a mined payment is Paid. |
| 9 | vkey | 78.7 | 79.0 | 8.3 | How it works | Two equal cards: eye “Sees payments” / send icon crossed in red “Cannot spend” | The cashier runs on a viewing key. It sees the payments. It cannot spend a single zatoshi. |
| 10 | voice | 87.0 | 87.2 | 9.6 | How it works | Waveform; ✓ amount in tenge, ✕ address, ✕ note; phone B7-cashier-8 | When an order is paid, the phone says the amount in tenge. Nothing else. Never an address, never a note. |
| 11 | kazakh | 96.6 | 96.8 | 11.0 | How it works | Real clip cashier-e2e-kk.mp4 (2×); “Қазақша” | The whole cashier also works in Kazakh. Here is a real testnet payment, from invoice to Paid. |
| 12 | zreport | 107.6 | 107.8 | 8.7 | How it works | Table of the six live orders (#7–#12, tenge, txid prefix) + SHA-256 and CSV cards | At the end of the day, a Z-report: orders, ZEC and tenge, transaction IDs, and the file's SHA-256. |
| 13 | tests | 116.3 | 117.7 | 10.7 | Proof | Chapter card 04; counter 1,819 + bars 855 / 930 / 34; card “537 of them test the cashier”; commit fd42e51df | Now the proof. 1,819 unit tests pass in one full run. 537 of them test the cashier. |
| 14 | scen | 127.0 | 127.3 | 9.6 | Proof | Counter 16, eight questions tick in, terminal types the script | Sixteen tricky questions, from a double payment to a lying server, each tied to its tests. One script runs them. |
| 15 | bugs | 136.6 | 136.8 | 13.1 | Proof | ACCEPTED struck → REFUSED | Today, an audit of our own tests found two real bugs, both fixed. One: a ZIP-321 link in capitals, with a memo for a transparent address, was accepted. |
| 16 | live | 149.7 | 149.9 | 8.5 | Proof | Six live orders #7–#12 (amount, tx prefix, block / note) + real #10 receipt lens | And six real orders, paid live on testnet: seven to twelve, each matched by its memo. |
| 17 | privacy | 158.2 | 159.5 | 11.6 | Privacy | Chapter card 05; three icon rows | Privacy stays where it belongs. No memo text reaches the Z-report. The viewing key cannot spend. The voice never says an address. |
| 18 | end | 169.7 | 170.0 | 9.3 | — | Ornament line, title, credits | Unstoppable Wallet, Kazakhstan edition. Zcash at the counter, in tenge, and in Kazakh. |

## zingo: 179.41 s, 350 words, 60 fps → `v2/zingo_v2.mp4`, share copy `v2/zingo_v2_share.mp4`

| # | id | start | voice at | len | chapter | visual | narration |
|---|---|---|---|---|---|---|---|
| 1 | cold | 0.0 | 0.8 | 7.9 | — | zingopaytest.zec typed, morphs into the testnet address, middle-truncates, morphs back | You want to send Zcash to a friend. You have a name, not an address. |
| 2 | problem | 7.9 | 9.3 | 12.4 | Problem | Chapter card 01; long address as blank blocks, one turns red; name.zec; two risk cards | Addresses are long. One wrong character, and the money is gone. Names are easier, but a name can move, or belong to someone else. |
| 3 | solution | 20.4 | 21.7 | 11.1 | Solution | Chapter card 02; title + five icon boxes Name → ZNS lookup → Zcash.me → Review → Send | This is Zingo with ZNS. It sends to a Zcash Name Service name, and checks that name before you pay. |
| 4 | lookup | 31.5 | 32.8 | 10.3 | How it works | Chapter card 03; real recording rec_Z1 (typing zingopaytest.zec → lookup row via Nym), zoom-in, lens on lookup row | Type a name in the To field. Zingo looks it up and shows the short address it points to. |
| 5 | nym | 41.7 | 42.0 | 10.5 | How it works | Nym route with 3 nodes and packets with blur trails; phone B3 review | With Private lookups on, the lookup goes over the Nym mixnet. The name servers see a Nym exit, not your IP address. |
| 6 | fail | 52.2 | 52.4 | 11.8 | How it works | Clearnet struck, red lock snaps shut, lens on real “Couldn’t send it” (B5a) | If Nym fails, Zingo never falls back to the open internet. Here a send did not get through Nym, so no coins left the wallet. |
| 7 | zme | 64.0 | 64.2 | 11.8 | How it works | ZNS address A vs Zcash.me address B, tick animates | Zingo also checks the Zcash.me profile with the same name. If it lists another address, the review shows both, and Send waits for your tick. |
| 8 | recent | 75.7 | 76.0 | 11.3 | How it works | Phone testnet-zt-review-checked; lens on “registered recently” | A name registered less than a day ago gets a warning on the review, with what was checked and where the answer came from. |
| 9 | moved | 87.1 | 87.3 | 13.1 | How it works | Ring timer 0:00→5:00; asked once more / moved → stops | Right before Review, the name is resolved again. If the review stays open five minutes or more, Zingo asks once more. A name that moved stops the payment. |
| 10 | qrlabel | 100.1 | 100.4 | 10.5 | How it works | Phone testnet-zt-qrlabel-send → review; lens on red line | A payment request that calls itself by a name is checked too. If that name points to another address, Zingo says so. |
| 11 | live | 110.6 | 110.8 | 9.0 | How it works | Real recording rec_Z2: Send to zingopaytest.zec → Review → Sending through NYM → Confirming → Sent, confirmed in 3 blocks; zoom-in | Here is a real testnet payment, sent through Nym: review, sent, and confirmed in three blocks. |
| 12 | buy | 119.6 | 119.8 | 9.0 | How it works | Phone: real Get a name sheet (almatyshop2012.zec is free, $18) → Sent, confirmed in 3 blocks → “is yours” list (failed-attempt line blurred); three names with claim blocks | Zingo can also buy a name. Three were bought on testnet today, each paid through Nym. |
| 13 | registry | 128.6 | 128.8 | 8.7 | How it works | Phone Z-local-registry-439 → status; counter 439 | Names can also be matched locally, against a downloaded registry. One older than five minutes is downloaded again. |
| 14 | tests | 137.3 | 138.7 | 8.1 | Proof | Chapter card 04; counters 4,194 / 473, commit 9ca145d | Now the proof. 4,194 Jest tests in 473 suites pass at commit 9ca145d. |
| 15 | scen | 145.4 | 145.7 | 10.5 | Proof | Eight hard cases tick in; terminal types npm run test:scenarios | The hard cases, from a lying indexer to a ten-megabyte answer, each name the tests behind them. One command runs them all. |
| 16 | privacy | 155.9 | 157.2 | 14.2 | Privacy | Chapter card 05; three icon rows | The amount and the memo never reach the name servers. Over Nym, they see an exit, not you. And when a lookup fails, Zingo stops instead of guessing. |
| 17 | end | 170.1 | 170.3 | 9.3 | — | Title, tagline, credits | Zingo with ZNS. Send to a name, and check it before you pay. |
