# Video script: the tenge cashier (about 2 min 40 s)

Plain words, one scenario, real screens only. Each scene has the English line for subtitles and the Russian voice-over line. Anything marked TODO must be filled from a recorded run before the video is published. If a shot was not recorded, cut it; do not replace it with a mock-up.

## Shots to record in advance

| # | Shot | Device | Notes |
|---|---|---|---|
| S1 | A shop counter or a market stall in Kazakhstan, a QR stand beside the till | camera or stock footage with a free licence | no faces needed |
| S2 | Cashier screen: shop name `dukeni-almaty`, the *Products* list with `Шұбат 1 л · 1500 ₸` | Android emulator or phone, testnet build rc3 | watch wallet from a viewing key |
| S3 | Tap on the product: `≈ … ZEC · 1 ZEC = … ₸` under the amount, *Issue order #n* | same | rate must be loaded (internet) |
| S4 | The order's QR, the invoice code, Copy / Share | same | |
| S5 | A second wallet (testnet, with TAZ) scans the QR and shows the amount and memo before sending | second phone or emulator | TODO: needs a testnet wallet with funds |
| S6 | The cashier order turns *Waiting for confirmation* | cashier device | screen recording, keep the clock visible |
| S7 | The order turns *Paid ✓* and the phone says "Төлем қабылданды. Бір мың бес жүз теңге." | cashier device, sound on | TODO: the voice has not been heard on a device yet |
| S8 | Z-report export: `z-report-dukeni-almaty-<date>.csv` and its SHA-256 | cashier device | was recorded on 19 Dec without a paid order |
| S9 | Terminal: `shasum -a 256 unstoppable-kazakhstan-debug-testnet.apk` | laptop | must print the SHA-256 below |
| S10 | Browser: the testnet explorer page of the payment's txid | laptop | TODO: txid of S5 |
| S11 | The path-of-money scheme (the seven steps of README, *Part of a pipeline*) | slide | |

## 0:00–0:30 The problem

| Time | Picture | English line | Russian voice-over |
|---|---|---|---|
| 0:00 | S1 | In Kazakhstan a shop cannot simply take ZEC. | В Казахстане магазин не может просто так принимать ZEC. |
| 0:08 | S1, three words on screen: rate, confirmation, fraud | The price is in tenge, the coin moves every minute, a payment can still drop out, and a swapped QR sends money elsewhere. | Цена в тенге, курс меняется каждую минуту, платёж может ещё не попасть в блок, а подменённый QR уведёт деньги. |
| 0:20 | S2 | This fork of Unstoppable Wallet turns a phone into a cashier that cannot spend. | Этот форк Unstoppable Wallet превращает телефон в кассу, которая не может тратить деньги. |

## 0:30–1:45 Live demo: one order

| Time | Picture | English line | Russian voice-over |
|---|---|---|---|
| 0:30 | S2 | The cashier phone holds only the shop's viewing key. | В телефоне кассы только ключ просмотра магазина. |
| 0:40 | S3 | The cashier taps a product. The price in tenge becomes ZEC at today's National Bank rate, fixed in the order. | Кассир нажимает на товар. Цена в тенге переводится в ZEC по курсу Нацбанка и фиксируется в заказе. |
| 0:55 | S4 | The phone shows a standard ZIP-321 QR with the order number in an encrypted memo. | Телефон показывает обычный QR по ZIP-321, номер заказа в зашифрованной заметке. |
| 1:05 | S5 | The customer pays from any Zcash wallet. | Покупатель платит из любого кошелька Zcash. |
| 1:15 | S6 | The cashier sees the payment, but it says "waiting", not "paid": it is not in a block yet. | Касса видит платёж, но пишет «ожидание», а не «оплачено»: он ещё не в блоке. |
| 1:30 | S7 | Once it is mined, the order turns paid, and the phone says it aloud in Kazakh. | Как только платёж в блоке, заказ становится оплаченным, и телефон говорит это вслух по-казахски. |

## 1:45–2:30 Proof

| Time | Picture | English line | Russian voice-over |
|---|---|---|---|
| 1:45 | S10 | The payment on the testnet explorer: txid TODO. | Этот платёж в обозревателе testnet: txid TODO. |
| 1:55 | S8 | The end of the day: a Z-report with its SHA-256. | Конец дня: Z-отчёт и его SHA-256. |
| 2:05 | README test section | 1411 unit tests pass, 237 of them for the cashier: expiry by block, swapped links, paying twice, a stale rate. | Проходят 1411 модульных тестов, из них 237 для кассы: истечение по блокам, подменённые ссылки, двойная оплата, устаревший курс. |
| 2:15 | GitHub PR pages #10080 and #10081 | Two changes were offered back to Unstoppable Wallet. | Два изменения предложены в сам Unstoppable Wallet. |
| 2:22 | S9 | Try it: the testnet APK from release rc3, SHA-256 50255348…5164. | Попробуйте: testnet APK из релиза rc3, SHA-256 50255348…5164. |

Full hash for the screen: `502553482937105c85e09c1fe633e90588387205bf01af0b5aa0e9d176db5164`.

## 2:30–2:40 The path of money

| Time | Picture | English line | Russian voice-over |
|---|---|---|---|
| 2:30 | S11, step 2 lit | This is step two of one path: a checked link, a cashier in tenge, a checked name, an open fund, sealed reports, and an AI check paid in ZEC. | Это второй шаг одного пути: проверенная ссылка, касса в тенге, проверенное имя, открытый фонд, запечатанные отчёты и ИИ-проверка за ZEC. |
| 2:36 | S11, the five names | zip321-kit, Unstoppable Kazakhstan, Zingo × ZNS, Ashyq Qor, Mor. | zip321-kit, Unstoppable Kazakhstan, Zingo × ZNS, Ashyq Qor, Mor. |

## Before publishing

- Fill the three TODOs (S5, S7, S10) from a real testnet payment, or cut those shots and say in the video that the end-to-end payment is not recorded yet.
- Check the test numbers against the README on the day of recording.
