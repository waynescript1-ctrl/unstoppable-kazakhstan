#!/usr/bin/env bash
# Pulls the CSV the app last exported (the cashier's Z-report or the memo journal's month report)
# from an emulator or phone over adb, and checks its SHA-256 against the share text and the screen.
#
#   tools/verify-exports.sh [-p package] [-o out_dir] [-t share_text_file]...
#
# Needs a debuggable build (the debug APK: `run-as` reads the app's cache), adb on PATH, one
# device connected, and the export just made: the app keeps one export at a time in
# cache/memo-journal/ (each export replaces the previous one, and app start removes it).
# Run it once after each export. Sends nothing anywhere; it only reads from the device.
#
# Checks, each printed as OK or FAIL (exit status 1 on any FAIL):
#   1. the SHA-256 of each pulled file, computed here;
#   2. with -t, each saved share text (its first line is "<sha256>  <file>") against the pulled
#      file with `shasum -a 256 -c`; the records and rate_from lines are reported by shasum as
#      improperly formatted and do not fail the check;
#   3. without -t, the hash on the screen: a UI dump (uiautomator) must contain the same 64 hex
#      digits (the cashier shows the last Z-report's hash, the journal the month report's).
set -euo pipefail

pkg=""
out="verify-exports-out"
texts=()
while getopts "p:o:t:" opt; do
  case "$opt" in
    p) pkg="$OPTARG" ;;
    o) out="$OPTARG" ;;
    t) texts+=("$OPTARG") ;;
    *) echo "usage: $0 [-p package] [-o out_dir] [-t share_text_file]..." >&2; exit 2 ;;
  esac
done

command -v adb >/dev/null || { echo "adb not found on PATH" >&2; exit 2; }
[ "$(adb devices | awk 'NR>1 && $2=="device"' | wc -l | tr -d ' ')" = "1" ] || { echo "connect exactly one device" >&2; exit 2; }

if [ -z "$pkg" ]; then
  # the debug build's id; a release build cannot be read with run-as
  pkg=$(adb shell pm list packages io.horizontalsystems.bankwallet | tr -d '\r' | sed 's/^package://' | grep '\.dev$' | head -n 1 || true)
  [ -n "$pkg" ] || { echo "no debuggable io.horizontalsystems.bankwallet*.dev package; pass -p" >&2; exit 2; }
fi
echo "package: $pkg"

files=$(adb exec-out run-as "$pkg" ls cache/memo-journal 2>/dev/null | tr -d '\r' || true)
[ -n "$files" ] || { echo "FAIL no export in cache/memo-journal (export again, then run this at once)"; exit 1; }

mkdir -p "$out"
fail=0
hashes=()
while IFS= read -r name; do
  [ -n "$name" ] || continue
  case "$name" in */*|..|.) echo "FAIL odd file name: $name"; fail=1; continue ;; esac
  adb exec-out run-as "$pkg" cat "cache/memo-journal/$name" > "$out/$name"
  sum=$(shasum -a 256 "$out/$name" | cut -d ' ' -f 1)
  hashes+=("$sum")
  echo "OK   pulled $name ($(wc -c < "$out/$name" | tr -d ' ') bytes) sha256 $sum"
done <<< "$files"

if [ "${#texts[@]}" -gt 0 ]; then
  for text in ${texts[@]+"${texts[@]}"}; do
    if (cd "$out" && shasum -a 256 -c) < "$text"; then
      echo "OK   share text $text matches"
    else
      echo "FAIL share text $text does not match the pulled file"
      fail=1
    fi
  done
else
  adb shell uiautomator dump /sdcard/verify-exports-ui.xml >/dev/null
  ui=$(adb exec-out cat /sdcard/verify-exports-ui.xml)
  adb shell rm -f /sdcard/verify-exports-ui.xml
  for sum in ${hashes[@]+"${hashes[@]}"}; do
    if printf '%s' "$ui" | grep -qi "$sum"; then
      echo "OK   the screen shows $sum"
    else
      echo "FAIL the screen does not show $sum (scroll it into view, or pass the share text with -t)"
      fail=1
    fi
  done
fi

exit "$fail"
