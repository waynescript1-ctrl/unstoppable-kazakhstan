# Proof: every txid in this repository

This table collects every Zcash transaction (three on mainnet: one receive on the emulator, a receive and a gift link claim on the phone; the rest on testnet) that the README and the docs already cite, each copied exactly as its source writes it, with the source next to it. The cashier itself (orders #7 to #12) ran only on an Android emulator; on the real phone (Redmi Note 12 Pro) only the wallet basics and a gift link ran.

| What | Network | Amount | Memo (if cited) | Txid, as cited | Block (if cited) | Where | Source |
|---|---|---|---|---|---|---|---|
| Mainnet receive (Wallet 1, not a cashier invoice) | **Zcash mainnet** | 0.0003 ZEC | not cited | `669486ac3ce4811520bb0dcae9faf82e72fb210e0f7f022aefa409f6d170011c` | 3696037 | emulator, mainnet build; sent by the owner from Zodl | [screenshot](img/mainnet-receive.png) |
| Order #7 | Zcash testnet | 1 000 ₸ = 0.00323821 ZEC | typed by hand, not cited | `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137` | 4763011 | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #8 (paid after expiry, from Zingo) | Zcash testnet | 300 ₸ = 0.00097291 ZEC | not cited | `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #9 (link pasted into Send) | Zcash testnet | 200 ₸ = 0.0006524 ZEC | `AQ1\|dukeni-almaty\|CS5ZNJHB\|#9 200 KZT` | `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053` | 4763123 | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #10 (the 30 s recording) | Zcash testnet | 150 ₸ = 0.00048715 ZEC | `AQ1\|dukeni-almaty\|VHCV4E44\|#10 150 KZT` | `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #11 (app in Kazakh) | Zcash testnet | 500 ₸ = 0.00160844 ZEC | `AQ1\|dukeni-almaty\|G0742JDA\|#11 500 KZT` | `7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f` | 4763232 | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #12, first half (underpaid) | Zcash testnet | 0.00064231 ZEC (of 400 ₸ = 0.00128462 ZEC) | `AQ1\|dukeni-almaty\|1J8Z0GXX\|#12 400 KZT` | `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Order #12, the rest (remainder QR) | Zcash testnet | 0.00064231 ZEC | `AQ1\|dukeni-almaty\|1J8Z0GXX\|#12 400 KZT` | `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Path donation (fund's QR scanned) | Zcash testnet | 0.002 TAZ | `AQ1\|auyl-mektep\|115X5DVS\|path live: one donation` | `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Test funds to Unstoppable (Wallet 1) | Zcash testnet | 0.01 TAZ | not cited | `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Test funds to Zingo (Wallet 2) | Zcash testnet | 0.01 TAZ | not cited | `0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0` | not cited | emulator | [HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026) |
| Gift link funding | Zcash testnet | 0.0011 TAZ, fee 0.0001 | not cited | `90f9e6…b3411c` (short form in source) | not cited | emulator | [runs/README](runs/README.md#the-run-on-20-dec-2026) |
| Gift link take (second wallet) | Zcash testnet | 0.001 TAZ | not cited | `291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2` | not cited | emulator | [runs/README](runs/README.md#the-run-on-20-dec-2026) |
| Phone receive | Zcash testnet | 0.02 TAZ | not cited | `cf9377054b4775b258f09c97b6abac640c05cc8f21a16911bdd98d4f1162225d` | not cited | Redmi Note 12 Pro | [DEVICE_TEST](DEVICE_TEST.md) |
| Phone gift link claim | Zcash testnet | 0.005 TAZ | not cited | `ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460` | not cited | Redmi Note 12 Pro | [DEVICE_TEST](DEVICE_TEST.md) |
| Phone receive (mainnet) | Zcash mainnet | 0.012 ZEC | not cited | `f45ff9ab8c56d21d3eeb7df4bf9ed654d8e3fbfc4bad277e7a1751094aca76c6` | 3696623 | Redmi Note 12 Pro | [DEVICE_TEST](DEVICE_TEST.md#mainnet-gift-link-20-dec-2026) |
| Phone gift link claim (mainnet) | Zcash mainnet | 0.005 ZEC | not cited | `263f52b8c9d90c5fb1f0f7f312ab4d08156407496ac9a88aea91446243c36be2` | 3696678 | Redmi Note 12 Pro | [DEVICE_TEST](DEVICE_TEST.md#mainnet-gift-link-20-dec-2026) |

The phone's gift link funding (0.0051 ZEC plus the network fee) has no txid in the docs, so it is not in the table.

## Explorer links

Links for the full txids above, on a public testnet explorer. We built these links from the txids; we did not open them.

- Order #7: https://testnet.zcashexplorer.app/transactions/29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137
- Order #8: https://testnet.zcashexplorer.app/transactions/7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7
- Order #9: https://testnet.zcashexplorer.app/transactions/9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053
- Order #10: https://testnet.zcashexplorer.app/transactions/370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370
- Order #11: https://testnet.zcashexplorer.app/transactions/7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f
- Order #12, first half: https://testnet.zcashexplorer.app/transactions/3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7
- Order #12, the rest: https://testnet.zcashexplorer.app/transactions/785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff
- Path donation: https://testnet.zcashexplorer.app/transactions/37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019
- Test funds to Unstoppable: https://testnet.zcashexplorer.app/transactions/e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210
- Test funds to Zingo: https://testnet.zcashexplorer.app/transactions/0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0
- Gift link take: https://testnet.zcashexplorer.app/transactions/291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2
- Phone receive: https://testnet.zcashexplorer.app/transactions/cf9377054b4775b258f09c97b6abac640c05cc8f21a16911bdd98d4f1162225d
- Phone gift link claim: https://testnet.zcashexplorer.app/transactions/ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460
- Phone receive (mainnet): https://cipherscan.app/tx/f45ff9ab8c56d21d3eeb7df4bf9ed654d8e3fbfc4bad277e7a1751094aca76c6
- Phone gift link claim (mainnet): https://cipherscan.app/tx/263f52b8c9d90c5fb1f0f7f312ab4d08156407496ac9a88aea91446243c36be2

The gift link funding has no link: only its short form is cited.

## Not in the table

- [COMPARISON.md](COMPARISON.md) quotes a txid of another project (`cb94a99c…`); it is their claim, not our payment.
- Other long hex strings in the docs are SHA-256 hashes of APKs and files, git commits, or test data, not transactions.
- Orders #7 to #12 can also be checked against the chain with the published viewing key: [VERIFY_PAYMENTS.md](VERIFY_PAYMENTS.md).
