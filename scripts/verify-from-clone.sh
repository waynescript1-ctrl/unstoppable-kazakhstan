#!/usr/bin/env bash
# Builds and tests a fresh clone exactly as README section 6 says, and prints a summary.
#
#   scripts/verify-from-clone.sh [--offline] [--keep] [URL [BRANCH]]
#   scripts/verify-from-clone.sh --summary-only DIR
#
# URL defaults to this fork, BRANCH to kazakhstan-edition. The clone goes into a new temporary
# folder, which is deleted at the end (with --keep it is left, and its path printed).
# --offline passes --offline to Gradle (dependencies must already be in ~/.gradle).
# --summary-only prints the summary of a checkout that was already built and tested.
#
# Needs git, a JDK 21 (JAVA_HOME), the Android SDK (ANDROID_HOME) and python3. The full run
# downloads dependencies on first use and needs several GB of disk and RAM.
set -uo pipefail

URL_DEFAULT="https://github.com/waynescript1-ctrl/unstoppable-kazakhstan.git"
BRANCH_DEFAULT="kazakhstan-edition"

usage() {
  sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'
}

# Tests per module from the JUnit XML results, the APK's SHA-256.
summarize() {
  local dir="$1"
  local module results tests failures total=0 failed=0
  echo "== Summary of $dir"
  for module in walletkit walletkit-chain-zcash architecture-tests; do
    results="$dir/$module/build/test-results"
    if [ ! -d "$results" ]; then
      echo "$module: no test results"
      continue
    fi
    tests=$(find "$results" -name 'TEST-*.xml' -exec sed -n 's/.*<testsuite [^>]*tests="\([0-9]*\)".*/\1/p' {} + | awk '{s+=$1} END {print s+0}')
    failures=$(find "$results" -name 'TEST-*.xml' -exec sed -n 's/.*<testsuite [^>]*failures="\([0-9]*\)" errors="\([0-9]*\)".*/\1 \2/p' {} + | awk '{s+=$1+$2} END {print s+0}')
    echo "$module: $tests tests, $failures failed"
    total=$((total + tests))
    failed=$((failed + failures))
  done
  echo "all modules: $total tests, $failed failed"
  local apk
  apk=$(find "$dir/app/build/outputs/apk/base/debug" -name '*.apk' 2>/dev/null | head -n 1)
  if [ -n "$apk" ]; then
    echo "APK: ${apk#"$dir"/}"
    echo "SHA-256: $(shasum -a 256 "$apk" | cut -d ' ' -f 1)"
  else
    echo "APK: not built"
  fi
}

OFFLINE=""
KEEP=0
SUMMARY_ONLY=""
POSITIONAL=()
while [ $# -gt 0 ]; do
  case "$1" in
    --offline) OFFLINE="--offline" ;;
    --keep) KEEP=1 ;;
    --summary-only)
      [ $# -ge 2 ] || { usage; exit 2; }
      SUMMARY_ONLY="$2"
      shift
      ;;
    -h|--help) usage; exit 0 ;;
    -*) echo "unknown option: $1" >&2; usage; exit 2 ;;
    *) POSITIONAL+=("$1") ;;
  esac
  shift
done

if [ -n "$SUMMARY_ONLY" ]; then
  summarize "$SUMMARY_ONLY"
  exit 0
fi

URL="${POSITIONAL[0]:-$URL_DEFAULT}"
BRANCH="${POSITIONAL[1]:-$BRANCH_DEFAULT}"
WORK=$(mktemp -d "${TMPDIR:-/tmp}/verify-clone.XXXXXX") || exit 1
CLONE="$WORK/repo"

cleanup() {
  if [ "$KEEP" = 1 ]; then
    echo "Clone kept in $CLONE"
  else
    rm -rf "$WORK"
  fi
}
trap cleanup EXIT

echo "== Cloning $URL ($BRANCH) into $CLONE"
git clone --depth 1 --branch "$BRANCH" -- "$URL" "$CLONE" || exit 1
cd "$CLONE" || exit 1
echo "commit: $(git rev-parse HEAD)"

STATUS=0
step() {
  echo "== $*"
  "$@" || { echo "FAILED: $*"; STATUS=1; }
}

# the commands of README section 6, in its order
step ./gradlew $OFFLINE detekt :architecture-tests:test
step ./gradlew $OFFLINE :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
step ./gradlew $OFFLINE :app:assembleBaseDebug -PzcashTestnet=true
echo "== python3 .github/scripts/check_translations.py"
TRANSLATIONS=$(python3 .github/scripts/check_translations.py 2>&1) || STATUS=1
echo "$TRANSLATIONS"

summarize "$CLONE"
echo "translations: $(echo "$TRANSLATIONS" | grep -E 'strings checked|translation problem|All strings' | tr '\n' ' ')"
if [ "$STATUS" = 0 ]; then echo "RESULT: all steps passed"; else echo "RESULT: a step failed (see above)"; fi
exit "$STATUS"
