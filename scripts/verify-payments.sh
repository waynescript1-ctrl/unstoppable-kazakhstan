#!/usr/bin/env bash
# verifyPayments in one command: a view-only wallet of the shop's viewing key in zcash-devtool,
# then every order of the cashier's journal (a Z-report CSV) checked against it.
#
#   scripts/verify-payments.sh <journal.csv> <ufvk-file> <birthday-height> [out-dir]
#
# Needs zcash-devtool (https://github.com/zcash/zcash-devtool, `cargo build --release --locked`)
# as $ZCASH_DEVTOOL or on the PATH, Linux or WSL, and JDK 17+ for Gradle. Talks only to the public
# testnet lightwalletd testnet.zec.rocks:443 (devtool's `-s zecrocks`). The viewing key is read from
# the file and never printed; no seed or spending key is used.
set -euo pipefail
journal=$1; ufvk_file=$2; birthday=$3; out=${4:-build/verify-payments}
D=${ZCASH_DEVTOOL:-zcash-devtool}
mkdir -p "$out"; rm -rf "$out/wallet"
"$D" wallet -w "$out/wallet" init-fvk --name shop --fvk "$(tr -d '\r\n ' < "$ufvk_file")" --birthday "$birthday" -s zecrocks > "$out/init.log" 2>&1
"$D" wallet -w "$out/wallet" sync -s zecrocks > "$out/sync.log" 2>&1
"$D" wallet -w "$out/wallet" enhance -s zecrocks > "$out/enhance.log" 2>&1
"$D" wallet -w "$out/wallet" list-tx > "$out/list-tx.txt" 2>&1
tip=$(grep -o 'ChainTip([0-9]*\.\.[0-9]*)' "$out/sync.log" | tail -1 | sed -E 's/.*\.\.([0-9]+)\)/\1/')
./gradlew -q :walletkit-chain-zcash:verifyPayments -Pjournal="$journal" -Pchain="$out/list-tx.txt" ${tip:+-Ptip=$tip}
