# AQ1 memo format

AQ1 is the memo format of the Ashyq Qor public fund. A fund address publishes its viewing key;
anyone who imports it as a watch-only Zcash wallet sees every incoming shielded transaction with
its memo. The wallet's memo journal reads each memo as AQ1 and shows what it records: a donation,
a vote, a spend receipt or a proposal anchor.

The parser is `FundMemo.parse` in
`walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashmemojournal/FundMemo.kt`.
This document describes what it accepts, and its last section is the parser's test vector table.

## Shape

A memo is fields separated by `|`. The first three fields are:

| # | Field   | Rule |
|---|---------|------|
| 1 | version | `AQ1`, any case |
| 2 | slug    | the campaign: 1 to 48 characters of `a-z`, `0-9` and `-`, starting and ending with a letter or digit; read in lower case |
| 3 | marker  | `OUT`, `VOTE`, `PROP`, or a donor code |

Spaces and tabs around a field are ignored. The first three fields are ASCII.

| Type     | Form |
|----------|------|
| donation | `AQ1\|slug\|DONORCODE\|note` |
| spend    | `AQ1\|slug\|OUT\|receipt`, `AQ1\|slug\|OUT\|P<id>\|receipt` or `AQ1\|slug\|OUT\|P<id>\|M<n>\|receipt` |
| vote     | `AQ1\|slug\|VOTE\|P<id>\|DONORCODE\|yes or no\|<level>.<key>` |
| anchor   | `AQ1\|slug\|PROP\|P<id>\|<sha256 hex>` |

### Donation

The marker is the donor code. The note (field 4) is optional and free text: it may contain `|`
and any Unicode; whitespace in it is collapsed and invisible characters are removed.

### Donor code

Eight Crockford base32 characters (`0-9`, `A-Z` without `I L O U`), optionally followed by a ninth
check symbol: the 8-character value modulo 37, written with the alphabet
`0123456789ABCDEFGHJKMNPQRSTVWXYZ*~$=U`. Case is ignored, `-` and spaces are dropped, and the
letters `I`, `L` and `O` are read as `1`, `1` and `0`. The journal shows the eight-character form.

### Spend

`OUT` marks money leaving the fund. When the field after it is `P<id>` followed by another field,
it names the proposal the spend pays for; the rest is the receipt text.

A spend under a proposal may name one of its milestones (tranches): `AQ1|slug|OUT|P<id>|M<n>|receipt`,
`n` from 1 to 99, no leading zero (`M`/`m`, spaces and tabs around the `|` allowed). As the fund's
`core/memo.py` does, the parser leaves the `M<n>|` label in the receipt text, so the shared vectors
read the same; the milestone is read from that text as the fund's `core/governance.py` reads it.
The memo journal shows it as *Milestone n* beside the proposal and the receipt without the label.
`M<n>|` without a proposal (`AQ1|slug|OUT|M2|x`), `M0`, `M05` or `M100` is no milestone: the
text stays the receipt. These cases, with the fund's results, are in
`walletkit-chain-zcash/src/test/resources/aq1MilestoneVectors.json` (`Aq1MilestoneVectorsTest`),
apart from the 72 shared vectors, which are unchanged. The journal's CSV has no proposal column, so
the milestone is in its `memo` column only, as part of the memo text.

### Vote

Exactly four fields after `VOTE`, all ASCII: the proposal (`P<id>` or `<id>`, 1 to 999 999 999),
the donor code, `yes` or `no` (any case), and the voting key: a level of 1 to 3 digits, a dot and
16 Crockford base32 characters. The journal keeps the level.

### Anchor

Exactly two fields after `PROP`: the proposal and the SHA-256 digest of the proposal text, 64
lower-case hex digits.

### Anything else

A memo that does not match is shown as plain text, with invisible characters removed and
whitespace collapsed. A memo over 512 bytes of UTF-8 is never read as AQ1. An empty memo, or one
of zero bytes and spaces only, is no memo.

## Direction

The journal lists incoming and outgoing transactions of the account and reads a memo by the
direction of its transaction (`MemoDirection`):

| Memo type          | Counts on      | On the other direction |
|--------------------|----------------|------------------------|
| donation, vote     | incoming rows  | plain text, marked *Not counted* |
| spend, anchor      | outgoing rows  | plain text, marked *Not counted* |

Anyone can send the fund an incoming transaction with any memo; only the spending key creates an
outgoing one. A spend receipt or an anchor arriving from outside therefore never shows as the
fund's own. The amount of an outgoing row is everything that left the account, fee included; a
transaction the account sends only to itself, such as an anchor, is one outgoing row whose amount
is the fee. The CSV export names the direction (`in`, `out`) and exports an uncounted memo as type
`other`.

## Test vectors

Every row is parsed by `Aq1VectorsTest`, which reads this table from this file. In the memo
column `\|` stands for `|`. Columns that do not apply to a type are empty.

The same 72 reference vectors (`aq1MemoVectors.json`, written by `scripts/aq1-vectors/generate.py` of the Zingo fork from the fund's reference parser `core/memo.py`) are checked by the Kotlin parser of this fork (`Aq1ReferenceVectorsTest`) and by the TypeScript parser of the Zingo fork.

| Memo | Type | Slug | Proposal | Code | Vote | Text |
|------|------|------|----------|------|------|------|
| `AQ1\|baspana-almaty\|7KQ2M9XD\|for the shelter` | donation | baspana-almaty | | 7KQ2M9XD | | for the shelter |
| `AQ1\|baspana-almaty\|7KQ2M9XD` | donation | baspana-almaty | | 7KQ2M9XD | | |
| ` aq1 \| Auyl-Mektep \| o5va-oqhp \| Мысықтарға   сәлем ` | donation | auyl-mektep | | 05VA0QHP | | Мысықтарға сәлем |
| `AQ1\|a\|7KQ2M9XD\|x \| y` | donation | a | | 7KQ2M9XD | | x \| y |
| `AQ1\|baspana-almaty\|7KQ2M9XDF\|x` | donation | baspana-almaty | | 7KQ2M9XD | | x |
| `AQ1\|auyl-mektep\|OUT\|invoice 118, 40 books` | spend | auyl-mektep | | | | invoice 118, 40 books |
| `AQ1\|baspana-almaty\|OUT\|P1\|receipt 12, dog food 10 kg` | spend | baspana-almaty | 1 | | | receipt 12, dog food 10 kg |
| `AQ1\|baspana-almaty\|OUT\|P3\|M2\|roof sheets` | spend | baspana-almaty | 3 | | | M2\|roof sheets |
| `AQ1\|baspana-almaty\|OUT\|P1` | spend | baspana-almaty | | | | P1 |
| `AQ1\|baspana-almaty\|VOTE\|P1\|05VA0QHP\|yes\|0.7NS9NANXQWWV3HWA` | vote | baspana-almaty | 1 | 05VA0QHP | yes | |
| `AQ1\|baspana-almaty\|VOTE\|1\|05VA0QHP\|NO\|1.n287tzhaerkn66k9` | vote | baspana-almaty | 1 | 05VA0QHP | no | |
| `AQ1\|baspana-almaty\|PROP\|P1\|fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419` | anchor | baspana-almaty | 1 | | | fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419 |
| `AQ1\|baspana-almaty\|7KQ2M9XDZ\|x` | plain | | | | | AQ1\|baspana-almaty\|7KQ2M9XDZ\|x |
| `AQ1\|baspana-almaty\|VOTE\|P1\|05VA0QHP\|maybe\|0.7NS9NANXQWWV3HWA` | plain | | | | | AQ1\|baspana-almaty\|VOTE\|P1\|05VA0QHP\|maybe\|0.7NS9NANXQWWV3HWA |
| `AQ1\|baspana-almaty\|PROP\|P1\|abc` | plain | | | | | AQ1\|baspana-almaty\|PROP\|P1\|abc |
| `AQ1\|Bad Slug\|7KQ2M9XD\|x` | plain | | | | | AQ1\|Bad Slug\|7KQ2M9XD\|x |
| `AQ2\|a\|7KQ2M9XD\|x` | plain | | | | | AQ2\|a\|7KQ2M9XD\|x |
| `Thanks for lunch` | plain | | | | | Thanks for lunch |
| `   ` | empty | | | | | |
