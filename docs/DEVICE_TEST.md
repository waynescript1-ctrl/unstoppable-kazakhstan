# Test on a real phone

On 20 December 2026 this build ran on a Redmi Note 12 Pro (256 GB), Android, on the Zcash testnet.

APK: `app-base-debug`, built from branch `pc/verify-gift`. Every step below was done by hand on the phone and captured in the screenshots in [`docs/device/`](device/).

| Step | Result | Screenshot |
|---|---|---|
| First launch, Russian onboarding | works | [01](device/01-onboarding-ru.jpg) |
| Switch the interface to Kazakh | every visible label translated (Нарықтар, Монеталар, Өскендер) | [02](device/02-kazakh-ui.jpg) |
| Receive with an amount set in the QR | works | [03](device/03-receive-amount-qr.jpg) |
| Zcash testnet receive address | shielded `utest1…` address | [04](device/04-testnet-shielded-address.jpg) |
| Zcash card shows the gift link and claim entries | both present | [05](device/05-zcash-card-gift-menu.jpg) |
| Gift link form and claim form open | both open | [06](device/06-gift-create-form.jpg), [07](device/07-gift-claim-form.jpg) |
| Receive 0.02 TAZ | arrived, txid `cf9377054b4775b258f09c97b6abac640c05cc8f21a16911bdd98d4f1162225d` | [08](device/08-received-0.02-taz.jpg) |
| Gift link before the funds confirm | refused with "Больше баланса с учётом комиссий": the form uses the confirmed balance only | [09](device/09-gift-unconfirmed-guard.jpg) |
| Gift link after confirmation | link and QR created; the screen states the 0.0001 ZEC claim fee and warns that the link is not stored on the phone | [10](device/10-gift-link-created.jpg) |
| Fund the gift link | the app filled the link's own address, 0.0051 ZEC and the memo; sent | [11](device/11-gift-fund-confirm.jpg), [12](device/12-gift-funded-sent.jpg) |
| Open the link on the phone before the funding confirms | the link is read (0.005 ZEC, sender's message marked *not checked*); *nothing to take yet* | [07](device/07-gift-claim-form.jpg) |
| Open it again after the funding confirms | *You will receive 0.005 ZEC*, *Take it to my wallet* | [13](device/13-claim-ready.jpg) |
| Claim | *Moving it to your wallet*, then *Claimed*, txid `ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460` | [14](device/14-claim-in-progress.jpg), [15](device/15-claimed-txid.jpg) |
| Wallet history | +0.02 received, −0.0052 funding the link (0.0051 + network fee), +0.005 claimed; balance 0.0198 | [16](device/16-history-full-cycle.jpg) |

There were no crashes or freezes during the session.

One thing to improve: before the funds confirm, the error says "more than the balance", even though the balance shows 0.02. A clearer message would say the funds are not confirmed yet.

The whole gift link cycle ran on the phone in 15 minutes: create (15:36), fund (15:39), claim (15:51).
