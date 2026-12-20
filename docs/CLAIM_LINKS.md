# Claim links (ZIP 324 draft)

A claim link sends ZEC to someone who may not have a wallet yet: the sender funds a one-time
shielded note whose spending key travels inside the link; whoever opens the link first can move
the note into their own wallet. Until then the sender can take it back.

Status: **the link format, the key handling and the state machine are written and unit-tested
(JVM). Funding and claiming on chain are not wired to the Zcash SDK and have not been run on the
emulator or testnet.**

## The link

```
https://pay.withzcash.com:65536/v1#amount=1.23&desc=Lunch&key=zkey1…
```

- As in the [ZIP 324 draft](https://zips.z.cash/zip-0324): port 65536 is not a valid TCP port,
  so a browser cannot open the link, and everything is in the fragment, which browsers never send.
- `amount` is what the recipient gets; the sender funds `amount + 0.00001` ZEC, the fee of the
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

## Not done

- No screen: no *Send as link*, no *Open link*, no sweep. The funding transaction, the Sapling note
  derivation from the key (the draft's `DerivePaymentNote` is unfinished, `0xFIXME`) and the claim
  transaction all need the Zcash SDK and have not been run, on the emulator or on testnet.
- Interoperability with Zillions, Vizor or Zodl links is not checked: their formats were not read
  from their code for this work, and the draft is not final.
- Whoever sees the link before the recipient can take the money. The link must go through a
  private channel; this is the nature of a bearer link, not something code can fix.

Code: `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim/`.
Tests: `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashclaim.*'`
(23 tests, JDK 21).
