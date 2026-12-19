# ZIP 321 MUST violations: 17 → 0

[zip321-kit's CONFORMANCE.md](https://github.com/waynescript1-ctrl/zip321-kit/blob/main/docs/CONFORMANCE.md) counted 17 vectors where Unstoppable's `AddressUriParser` (this branch at `13327a9`, before `Zip321Parser`) accepted what a MUST of ZIP 321 forbids. Each is now checked by `Zip321ConformanceTest.everyVector_hasItsListedOutcome` and `Zip321ConformanceTest.invalidVectors_areNotAcceptedUnlessListed`:

| vector | link (shortened) | MUST broken | now |
|---|---|---|---|
| `zip-invalid-pct-in-amount` | `?amount=1%30` | percent escape outside `qchar` | refused |
| `zip-invalid-pct-in-name` | `?%61mount=1` | percent escape outside `qchar` | refused |
| `zip-invalid-pct-in-address` | `zcash:%74m…` | percent escape outside `qchar` | refused |
| `memo-pct` | `?memo=SG%6B` | percent escape outside `qchar` | refused |
| `zip-invalid-authority` | `zcash://tm…` | grammar | refused |
| `empty-address-param` | `?address=&amount=1` | address needed for each index | refused |
| `amount-only` | `zcash:?amount=1` | address needed for each index | refused |
| `unknown-only` | `zcash:?foo=bar` | address needed for each index | refused |
| `index-empty` | `?address.=…` | grammar | refused |
| `index-nonnumeric` | `?address.a=…` | grammar | refused |
| `index-negative` | `?address.-1=…` | grammar | refused |
| `label-slash` | `?message=a/b` | grammar | refused |
| `fragment` | `?amount=1#x` | grammar | refused |
| `name-starts-digit` | `?1abc=2` | grammar | refused |
| `name-underscore` | `?a_b=2` | grammar | refused |
| `path-bad-char` | `zcash:zs1…-x?amount=1` | grammar (a `-` in the address) | refused (also `Zip321StrictTest.anAddressOutsideTheZcashAlphabetsOrASproutAddressIsRefused`) |
| `addr-sprout` | `zcash:zc8E7R…` | Sprout addresses MUST NOT be supported | refused (also `Zip321StrictTest.anAddressOutsideTheZcashAlphabetsOrASproutAddressIsRefused`) |

The 11 vectors invalid only by their address, the 8 refused on purpose and the 1 mismatch are described in [README.md](../README.md#6-testing) (ZIP-321 conformance).
