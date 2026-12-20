# Claim links (ZIP 324 draft)

A claim link sends ZEC to someone who may not have a wallet yet: the sender funds a one-time
shielded note whose spending key travels inside the link; whoever opens the link first can move
the note into their own wallet. Until then the sender can take it back.

Status: **the link format, the key handling, the state machine and the logic of the two gift
screens are unit-tested (JVM). The screens, funding through Send and the claim through the Zcash SDK ran once on the
emulator on testnet on 20 Dec 2026 (create, fund, open in a second wallet, take; take-back not run)** (steps: [runs/README.md](runs/README.md#gift-links-create-fund-open-take)).

## The link

```
https://pay.withzcash.com:65536/v1#amount=1.23&desc=Lunch&key=zkey1…
```

- As in the [ZIP 324 draft](https://zips.z.cash/zip-0324): port 65536 is not a valid TCP port,
  so a browser cannot open the link, and everything is in the fragment, which browsers never send.
- `amount` is what the recipient gets; the sender funds `amount + 0.0001` ZEC, the fee of the
  claim transaction (`ClaimLink.fundedAmount`).
- `desc` is optional text, percent-encoded; shown as the sender's unverified claim.
- `key` is 32 bytes in Bech32 (upper or lower case, never mixed). The draft does not fix its
  prefix yet; this fork uses `zkey` (mainnet) and `zkeytest` (testnet, host `pay.testzcash.com`).
  A testnet link never opens as a mainnet one.
- The draft writes the path both as `/v1` and `/payment/v1`; both are read, `/v1` is written.
- Parsing is strict: parameters in the draft's order, each once, nothing else; an amount with
  more than 8 decimals, a comma, zero or above the supply is refused (`ClaimLinkTest`, 27 bad links).

## The key

- `ClaimKey.random()`: 32 random bytes. Lost with the phone if the link is never claimed or swept.
- `ClaimKey.fromExtendedSpendingKey(xsk)`: ZIP 324's `BLAKE2b-256(xsk, "Zcash_PaymentURI")`, where
  `xsk` is the sender's ZIP 32 key at `m_Sapling/324'/coin_type'/payment_index'`. The wallet can then
  find its unclaimed links again from the seed. `ClaimIndexBook` never hands out a `payment_index`
  twice and lists the indexes a restored wallet should scan (gap limit 3, as in the draft).
  Deriving `xsk` itself needs the Zcash SDK and is not done here.

## Never logged

- `ClaimKey.toString()` prints `ClaimKey(hidden, fp=…)`; `ClaimLink.toString()` and
  `ClaimLink.redacted` print the link with `key=…`. Only `ClaimLink.uri` holds the key, for the
  share sheet (ZIP 324 asks for the platform share API rather than the clipboard).
- The fingerprint is 8 bytes of BLAKE2b-256 under this fork's own personalisation, not the key.
- `ClaimLinkTest.claimCodeHasNoLogging`: no `Log.`, `Timber.`, `println` in the package.
- The create and claim screens set `screenshotEnabled = false`, as the PIN and backup screens do: Android blocks screenshots and screen recording there (`GiftLinkTest.theGiftScreensCannotBeCapturedInAScreenshot`). E2E builds stay capturable. Not checked on a device.

## States

`ClaimLinkMachine` (pure; the wallet would feed it what the SDK reports):

| From | Event | To |
|---|---|---|
| Created | funding transaction sent | Funding |
| Funding | funding note mined | Funded |
| Funding, Funded, Expired | funding expired or reorged out | Created |
| Created | sender cancels | Cancelled |
| Funded, Expired | a spend by the recipient seen | Claiming |
| Funded, Expired | the sender's own sweep seen | Reclaiming |
| Claiming / Reclaiming | that spend has 10 confirmations | Claimed / Reclaimed |
| Claiming / Reclaiming | that spend expired or reorged out | Funded |
| Funded | tip reaches funding height + 8064 blocks (about a week) | Expired |

- **One-time.** After Claimed or Reclaimed no event changes the state (`aLinkIsOneTime`). The
  recipient's wallet remembers claimed links by fingerprint only and never claims one twice
  (`ClaimedLinks`).
- **Expiry is the sender's, not the chain's.** Nothing on chain stops a claim after the deadline;
  *Expired* means the wallet now offers *Take it back*, and a late claim still goes through.
- **Race.** The sender's sweep and the recipient's claim spend the same note; the first spend
  seen holds, and only if it is dropped can the other one take over.
- The key may be forgotten only after Claimed, Reclaimed or Cancelled (`keyCanBeForgotten`).

## In the wallet

On a Zcash wallet that can spend, the balance page has two rows under the cashier's place:

- **Gift link** (`ZcashGiftCreatePage`): amount in ZEC (point or comma, up to 8 decimals, the
  amount plus both fees must fit the balance) and an optional message (up to 512 bytes, one line).
  *Create link* makes a link with a fresh random key and shows its QR, the link with the key cut
  out, what the link will hold (amount + 0.0001 ZEC) and a warning that whoever has the link can
  take the money. *Share link* opens Android's share sheet. *Fund the link* is enabled only after
  sharing, because the link is not saved on the phone; it opens the ordinary Send flow with the
  link's address, `amount + 0.0001` and the message as memo, so the sender confirms it as any send.
- **Open a gift link** (`ZcashGiftClaimPage`): paste a link, or open one from a messenger: the
  app registers `https://pay.withzcash.com:65536` and `https://pay.testzcash.com:65536` and a QR
  scanned on the balance screen goes the same way. The screen shows the amount and the message
  (*not checked*), *Check the link* scans the link's wallet and shows what can be taken (what it
  holds less the 0.0001 ZEC claim fee), *Take it to my wallet* moves it to this wallet's own
  shielded address. A link of the other network, a text that is not a link, an empty or
  already-taken link and one this phone already took each get their own line.
- Strings in English, Russian and Kazakh.

How the key becomes a wallet: the 32 bytes of the link's key are the ZIP 32 seed of a one-account
wallet (`ZcashGiftWallet`, account 0). Its unified address is where the funding goes; the claim
opens that wallet in a temporary SDK synchronizer (named by the key's fingerprint, never the key),
scans from the newest checkpoint the build carries, spends everything to the recipient and
deletes the temporary database. ZIP 324 instead derives one Sapling note from the key with
`DerivePaymentNote`, which the draft leaves unfinished; links made here therefore open only in this
fork until the draft settles. The fee is 0.0001 ZEC, not the draft's 0.00001: under ZIP 317 a
one-note claim has 2 logical actions at 5 000 zatoshi.

Not kept: the link, the key, the gift address. The claim page's saved navigation state holds only
the wallet; a deep link waits in memory (`GiftLinkInbox`) until the page takes it. What the phone
keeps is the fingerprints of links it took (`ClaimedLinksStore`), so the same link is not taken
twice.

To take a gift back, the sender opens their own link on *Open a gift link* and takes it to their
own wallet; whichever spend is mined first wins.

## Not done

- Two runs on testnet. On the emulator: steps 1–7 of the run plan. On a real phone (Redmi Note 12
  Pro, 20 Dec): the form, the confirmed-balance guard, link creation, funding through Send and the
  claim (txid `ee9093824560fa66c4b61257c29a33196ee6ad0aac878e5a4a0e652137a8e460`), see
  [DEVICE_TEST.md](DEVICE_TEST.md). Opening a taken link again, a link for the other network and
  take-back (steps 8–10) were not run. The scan starts at the newest checkpoint of the build, so a link
  funded before that height would not be found.
- No list of the links a sender made, no reminder after a week, no recovery from the seed:
  the random key exists only in the shared link. `ClaimLinkMachine` and `ClaimIndexBook` are
  ready for that and not wired.
- Interoperability with Zillions, Vizor or Zodl links is not checked: their formats were not read
  from their code for this work, and the draft is not final.
- Whoever sees the link before the recipient can take the money. The link must go through a
  private channel; this is the nature of a bearer link, not something code can fix.

Code: `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim/`.
Tests: `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashclaim.*'`
(33 tests with `GiftLinkTest`, JDK 21).
