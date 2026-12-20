# Device runs

Scripted checks to run by hand on an emulator or phone. Each says what it checks and whether it
has been run; a result is added here only after a run, with its date and the build.

## UW 11: the exported files match the hashes the app shows

**Status: prepared, not run yet on a device.** The script was only exercised against a stand-in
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
