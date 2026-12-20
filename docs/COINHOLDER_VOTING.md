# Coinholder voting by memo

A poll whose votes weigh the shielded ZEC each voter held at a snapshot height. No ZEC is locked
and none changes hands beyond the network fee of the ballot transaction; the notes stay
spendable, and moving them after the snapshot changes nothing.

Status: **the ballot format and the tally are written and unit-tested (JVM). No screen sends a
ballot or runs a tally, and nothing has been run on the emulator or on testnet.**

## How it works

1. The organiser publishes a poll: id, question, 2 to 9 options, the snapshot height, and the
   block heights when voting opens and closes (the snapshot must come before the opening). The
   poll has its own shielded address and publishes its viewing key, as the Ashyq Qor fund does.
2. A voter sends a ballot memo to the poll's address:

   ```
   ZV1|<poll id>|<option 1-9>|<voter tag>
   ```

   The voter tag is 16 hex characters of BLAKE2b-256 of the voter's viewing key (`voterTag`), so
   the memo ties the ballot to a key without containing it.
3. The voter gives the counter that viewing key (out of band). The counter reads, from it, the
   voter's notes with their nullifiers, mined height and spent height.
4. `CoinholderTally.count` adds up, per option, the zatoshi of each voter's notes that were mined
   at or before the snapshot and not spent at it.

## Rules (each with its test in `CoinholderVoteTest`)

- Weight is the balance at the snapshot: a note received after it, or spent at it, does not count
  (`weightIsTheBalanceAtTheSnapshot`).
- One voter, one ballot: the first ballot in chain order (height, then txid) stands; later ones are
  rejected as *SecondBallot*, whichever order the SDK lists them in (`theFirstBallotOfAVoterStands`,
  `sameHeightIsOrderedByTxid`). A rejected ballot (too early, no weight) does not use up the vote.
- One note, one count: a note seen under two viewing keys (for example two keys of the same
  account) counts once, for the earlier ballot (`aNoteCountsOnceAcrossTwoViewingKeys`).
- A ballot counts only if mined between opening and closing, both included; unmined, outside the
  window, for an option the poll does not have, without a viewing key, or with zero weight, it is
  rejected with that reason. Memos of other polls and plain memos are not ballots at all.
- The ballot memo is read strictly: exact prefix `ZV1`, four fields, lower-case hex tag, one-digit
  option (`otherMemosAreNotBallots`, 13 memos).

## What this does not give, honestly

- **The counter learns each voter's balance and choice.** A viewing key shows the voter's whole
  history to whoever holds it. The voting chain that Vizor and Zodl use encrypts ballots and proves
  the balance without showing it; this design does not. It suits a small community that trusts its
  counter (a fund's donors, a cooperative), not a network-wide vote.
- The poll's own viewing key is public, so the ballots (option and tag) are public; who stands
  behind a tag is known only to the counter.
- A ballot transaction costs the network fee; the challenge asks for voting without sending funds,
  and here a ballot does send a transaction, although it moves no ZEC to anyone.
- Nothing checks that the viewing key given really is the voter's own: a voter could submit a
  friend's key. The one-note-one-count rule stops the same notes from being counted twice, not this.
- Orchard and Sapling notes are treated alike if the SDK lists them; transparent funds are not
  counted.

Code: `walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashvote/`.
Tests: `./gradlew :walletkit-chain-zcash:testDebugUnitTest --tests 'io.horizontalsystems.walletkit.modules.zcashvote.*'`
(11 tests, JDK 21).

## Payroll and subscriptions (same branch)

`modules/zcashpayroll/`:

- `Payroll.build`: salaries in tenge, paid in ZEC at one rate, each rounded up to the zatoshi, memo
  `PAY|<month>|<name>`; shielded addresses only, no duplicate address, at most 50 lines. It gives
  both one ZIP 321 multi-payment request (`address.1`, `amount.1`, …) and one single link per
  person. The single links are the form to use: appliedzcash.com reported wallets that mishandle
  multi-payment links, and this fork's own Send screen refuses them on purpose (`Zip321Parser`).
- `SubscriptionPlan`: a weekly or monthly invoice with memo `SUB|<plan>|<period>`; month ends keep
  their anchor (31 Jan → 28 Feb → 31 Mar); status Active, Due or Lapsed after the grace days, from
  the memos the seller's viewing key received. Zcash has no pull payments: the subscriber's wallet
  pays each invoice.

Tests: `PayrollTest` (4), `SubscriptionTest` (4). No screen; not run on a device.
