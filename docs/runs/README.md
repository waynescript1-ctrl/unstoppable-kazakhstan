# Device runs

Scripted checks to run by hand on an emulator or phone. Each says what it checks and whether it
has been run; a result is added here only after a run, with its date and the build.

## UW 11: the exported files match the hashes the app shows

**Status: steps 1 to 7 ran once on 20 Dec 2026 (below); steps 8 to 10 not run.** The script was only exercised against a stand-in
for `adb` on a laptop (a share text that matches, one that does not, and the hash read from a UI
dump), so the steps below are what a run will do, not a result.

What it checks: the CSV the app wrote is byte for byte the file whose SHA-256 the app shows on
screen and puts in the share text. It covers the cashier's Z-report (`z-report-<shop>-<date>.csv`)
and the memo journal's month report (`memo-journal-month-<yyyy-mm>.csv`).

Needs: a debuggable build such as the debug APK (`unstoppable-kazakhstan-debug-testnet.apk`; a
`baseDebug` build is `io.horizontalsystems.bankwallet.dev` by `app/build.gradle.kts`, which the
script looks for, or pass `-p <package>`; `run-as` cannot read a release build), `adb` on the PATH,
one device connected, and `shasum`. The script sends nothing anywhere; it only reads from the
device.

Steps, once per file (the app keeps one export at a time in its cache folder `memo-journal/`, each
export replaces the previous one, and the next app start deletes it):

1. In the cashier, tap the share button of the day's summary (Z-report), or in the memo journal,
   the month report's export. Pick **Copy** in the share sheet if the device offers it, and paste
   the text into a file on the laptop, for example `share-z.txt`.
2. Leave the hash on screen (under the day's summary, or under the month report line) and run
   `tools/verify-exports.sh -t share-z.txt` (without `-t`, it looks for the hash in a UI dump of
   the screen instead).
3. The script pulls the file with `adb exec-out run-as <package> cat cache/memo-journal/<file>`
   into `verify-exports-out/`, prints its SHA-256, and runs `shasum -a 256 -c` on the share text.
   The records line and a `rate_from` line are reported as improperly formatted lines; that is
   expected and does not fail the check.
4. Every line printed is `OK` or `FAIL`; the exit status is 1 on any `FAIL`.

Expected: `OK` for the pulled file, `<file>: OK` from `shasum`, and `OK share text … matches` (or
`OK the screen shows …`).

## Gift links: create, fund, open, take

**Status: steps 1–7 ran once on the emulator on testnet on 20 Dec 2026 (see *The run on 20 Dec 2026* below); steps 8–10 were not run.** The plan below was written before that run. The APK builds (`./gradlew :app:assembleBaseDebug
-PzcashTestnet=true`, 20 Dec 2026, JDK 21: `app/build/outputs/apk/base/debug/app-base-debug.apk`,
SHA-256 `efbc0b3b74a9cfaada7b60e81528ad6c310a0ee39ce100fd6e805822b936d9ed` on the PC; a rebuild
on the laptop gives its own hash); the screens' logic is covered by `GiftLinkTest`. Design and limits: [../CLAIM_LINKS.md](../CLAIM_LINKS.md).

Needs: the testnet debug APK on an ARM emulator or phone (Android 9+), two seed wallets with
Zcash enabled: **A** (sender, at least 0.003 TAZ shielded) and **B** (recipient), on two devices
or one device switching the active wallet in *Manage Wallets*; a chat app or `adb` to pass the link.

1. Wallet A, Balance > ZEC: two new rows, *Gift link* and *Open a gift link* (in Kazakh *Сыйлық
   сілтемесі*, *Сыйлық сілтемесін ашу*; in Russian *Подарочная ссылка*, *Открыть подарочную
   ссылку*). A watch wallet (viewing key) must not show them.
2. *Gift link*: amount `0.001`, message `test gift`. Expect: *Create link* enabled; after a tap, a
   QR, the link starting `https://pay.testzcash.com:65536/v1#amount=0.001&desc=test%20gift&key=…`
   (key cut), *The link will hold 0.0011 ZEC*, the red warning, *Fund the link* disabled.
   Also try `0`, `1.2.3`, `0.000000001` and an amount above the balance: each shows an error under
   the field and *Create link* stays disabled.
3. *Share link*: the share sheet opens. Pick a chat or *Copy*; keep the text (it is the whole
   link with the key). *Fund the link* becomes enabled.
4. *Fund the link*: the Send flow opens with the gift address, 0.0011 and the memo `test gift`.
   Confirm and send. Note the txid.
5. Wallet B: either open the link from the chat (Android should offer this app), or
   `adb shell am start -a android.intent.action.VIEW -d '<link>'`, or *Open a gift link* and paste.
   Expect: the page *Open a gift link* with *Gift: 0.001 ZEC*, the message marked as not checked,
   the field showing the link with `key=…`.
6. Before the funding is mined: *Check the link* shows the progress, then *Nothing to take yet*.
   After it is mined (1 to 3 minutes on testnet): *Check the link* again, expect *You will get
   0.001 ZEC*.
7. *Take it to my wallet*: expect *Moving it to your wallet*, then *Taken. Transaction <txid>*.
   Wallet B's balance gets 0.001 TAZ once mined; check the txid on a testnet explorer.
8. Open the same link again on B: expect *You already took this gift on this phone*. Open it on
   A (*Open a gift link*, paste): *Check the link* gives *Nothing to take yet* (already spent).
9. Paste a testnet link into a mainnet build if one is at hand: *This link is for another Zcash
   network*. Paste `zcash:...`: *This is not a gift link*.
10. Take-back: make a second link on A, fund it, then open it on A itself and take it: the money
    returns to A less two fees.

Record for each step: pass/fail, screenshot name, txids. If step 6 never finds the funding, note
the funding block and the APK's newest checkpoint height: the scan starts at that checkpoint.


### The run on 20 Dec 2026

Android emulator (ARM64), testnet debug APK built from `21e33dd84` (SHA-256 `c88f2686d1c488fd56c1b03fe1b4c7b27b633ff7cb43eb5b4a71e1f7466f547d` on the laptop), Kazakh interface. A = *Wallet 1*, B = a new wallet *Әмиян 1* on the same emulator, switched in *Manage Wallets*.

| Step | Result |
|---|---|
| 1 | Both rows on A's ZEC page: *Сыйлық сілтемесі*, *Сыйлық сілтемесін ашу* |
| 2 | 0.001, message `Pavlodar gift`: QR, link `https://pay.testzcash.com:65536/v1#amount=0.001&desc=Pavlodar%20gift&key=…`, "the link will hold 0.0011 ZEC", red warning |
| 3 | Share sheet, *Copy* |
| 4 | Send opened with the gift address, 0.0011 and the memo; sent 12:37, fee 0.0001. Funding txid `90f9e6…b3411c` (prefix and suffix as the app shows them) |
| 5 | On B, *Open a gift link*, paste: *Gift: 0.001 ZEC*, the message marked as not checked |
| 6 | Before the funding was mined: *Nothing to take yet*. About two minutes later: *You will get 0.001 ZEC* |
| 7 | *Take it to my wallet*: *Taken. Transaction `291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2`* |
| 8–10 | Not run |

B's balance after the take was not recorded.
