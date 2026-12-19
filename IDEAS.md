# Ideas

## 14:05 — 5 ideas (Unstoppable)

1. **Release APK for testnet with SHA-256 and one-line install.** rc1 is a debug build; add a `-PzcashTestnet=true` APK to the release, checksum in notes, README "Install in 1 minute" (adb install + open sample invoice link). ~1 h. Functionality: judges can try it without building.
2. **Invoice receipt screen after payment.** When the cashier/invoice sees the memo paid: receipt with amount ₸ and ZEC, invoice no., txid short, time; Share as image/PDF. ~2 h. Usefulness for shops, visible in the video.
3. **Partial payment / overpay handling on invoices.** Sum all txs with the same invoice memo; show "paid 0.6 of 1.0 ZEC", "overpaid by …". Unit tests with fixture memos. ~1.5 h. Correctness = Functionality and Zcash use.
4. **Kazakh number and date formatting audit.** Check ₸ grouping (1 234 ₸), decimal comma, dates in kk; fix any English formats on new screens; screenshot table in README. ~1 h. Polish that a Kazakh judge notices.
5. **Cashier privacy note on-screen.** On the cashier view: one line "this phone can see payments, cannot spend" + link to docs; test that no spending key is ever loaded in cashier mode. ~1 h. Privacy 15 %.


## 13:25 — 5 ideas (Unstoppable)

1. **Invoice screen with status.** Receive > "Invoice": amount in ₸ and ZEC, memo with invoice number, QR; the screen watches the wallet and flips to "Paid" when a shielded tx with that memo arrives (reuse the memo journal reader). Files: new InvoiceFragment/ViewModel in the receive module. Check: testnet pay from a second emulator, status turns Paid. ~3 h. Functionality + Zcash (end-to-end invoicing is literally the brief).
2. **Invoice history + CSV export for the shop.** List of invoices (number, ₸, ZEC, paid at, txid short) from the memo journal; Share as CSV. Check: 3 invoices, 2 paid, CSV opens in Sheets. ~2 h. Usefulness for a real merchant (Kazakh small shops keep books).
3. **Claim link (gift ZEC).** Send > "Claim link": wallet makes a one-time ephemeral shielded key, funds it, shares a link; receiver opens it and sweeps to own wallet. If the SDK cannot do ephemeral sweep in time — ship as clearly labelled design doc, not code. ~4 h (risky). Creativity, listed in the brief's ideas.
4. **Tenge amount on the ZIP-321 request.** When KZT is base currency, Set Amount accepts ₸ and writes the ZEC amount at the shown rate with the rate time in `message=`; guard: rate older than 10 min → warn. Check: unit test for rounding + screenshot. ~1.5 h. Usefulness for Kazakhstan, small and safe.
5. **Kazakh 30-second demo path in README.** "Try it in 3 steps" with exact adb commands: install APK, open the testnet invoice link, see Paid. Plus a GitHub Release with the APK and SHA-256. ~1 h. Code/docs 10 % + Functionality (judges can actually run it).
