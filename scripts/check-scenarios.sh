#!/usr/bin/env bash
# Runs exactly the tests docs/SCENARIOS.md names, one per row cell, and prints how many passed.
# Usage: scripts/check-scenarios.sh   (from the repository root; needs JDK 21 and the Android SDK)
# Gradle finds the SDK through ANDROID_HOME or sdk.dir in local.properties, e.g.
#   ANDROID_HOME=$HOME/Library/Android/sdk scripts/check-scenarios.sh
set -u
cd "$(dirname "$0")/.."

# Class.method, as docs/SCENARIOS.md lists them (all in :walletkit-chain-zcash)
TESTS=(
  CashierMatchTest.paidTwiceIsOverpaidAndFlagged
  CashierAnnouncerTest.overpaidAndMinedIsAnnouncedAndAPaidOrderThatTurnsOverpaidIsNotAnnouncedAgain
  CashierRefundTest.theExtraIsWhatCameInAboveTheInvoice
  CashierMatchTest.aDuplicateListingIsNotPaidTwice
  CashierReconcileTest.aPaymentListedTwiceCountsOnce
  CashierDetectionAdversarialTest.aTransactionListedTwiceCountsOnceAndAnUnminedCopyIsNeverCalledMined
  CashierMatchTest.underpaidShowsWhatIsMissing
  CashierAdversarialTest.lessThanTheInvoiceBeyondHalfATengeIsNeverPaid
  CashierRemainderTest.twoPartialPaymentsAddUpToPaid
  CashierRemainderTest.theRemainderLinkAsksExactlyTheMissingAmountWithTheOrdersMemo
  CashierReceiptTest.anOverpaidOrderListsEveryTransactionAndWhatWasPaid
  CashierMatchTest.aPaymentAfterExpiryStillPaysButIsLate
  CashierBlockExpiryTest.aPaymentMinedAfterTheExpiryHeightStillPaysButIsLateWhateverItsTimestamp
  CashierDetectionAdversarialTest.aNoteMinedExactlyAtTheExpiryHeightIsOnTimeAndOneBlockLaterIsLate
  CashierAnnouncerTest.aLatePaymentOfAnExpiredOrderIsAnnounced
  CashierPaidOnlyByNotesTest.withoutAReceivedNoteForItTheOrderIsNeverPaid
  CashierAdversarialTest.aMemoOfAnotherShopOrOrderNeverPaysThisOne
  CashierMatchTest.aCodeOfThisWalletUnderAnotherShopIsTheWrongShop
  CashierMemoTextTest.aCodeThatOnlyLooksLikeTheOrdersPaysNothingAndIsListed
  ZcashEndpointPingerTest.serverOfAnotherNetwork_isUnreachableEvenWhenCatchingUp
  ZcashNetworkSelectorTest.releaseBuildIgnoresSwitch
  CashierLinkCheckTest.aLinkToAnotherAddressIsRefusedEvenWithTheOrdersAmountAndMemo
  CashierDetectionAdversarialTest.aReorgThatRemovesTheNoteTakesTheOrderBackFromPaid
  CashierMatchTest.anUnminedPaymentIsPaidButNotConfirmed
  CashierAnnouncerTest.anUnminedPaymentIsAnnouncedOnlyOnceMined
  CashierReceiptTest.noReceiptBeforeThePaymentIsMinedOrWhileUnderpaid
  CashierBlocksTest.afterAReorgBelowTheIssueHeightNoMoreThanTwelveBlocksAreShown
  CashierSameAmountSameMinuteTest.eachPaymentGoesToTheOrderItsMemoNamesInEitherOrderOfArrival
  CashierSameAmountSameMinuteTest.aPaymentWithoutAnOrderMemoIsGuessedOntoNeither
  CashierDetectionAdversarialTest.theOrderOfTheListingNeverChangesTheBook
  CashierBlockExpiryTest.waitingUntilTheTipReachesTheExpiryHeight
  CashierBlockExpiryTest.movingThePhoneClockForwardDoesNotExpireAnOrder
  CashierSyncLagTest.behindByAsManyBlocksAsAnInvoiceHoldsItsRateMayNot
  CashierShiftCheckTest.aClockBehindTheNewestBlockIsWrong
  CashierCannotSpendTest.onlyAViewingKeyWalletHasTheCashier
  CashierCannotSpendTest.aViewingKeyAccountIsAWatchAccount
  CashierCannotSpendTest.theViewingKeyIsNotPrintedWhenTheAccountIs
  CashierRestartMidShiftTest.aRestartBetweenOrdersChangesNothingTheCashierSees
  CashierRestartMidShiftTest.anOrderPaidWhileTheAppWasClosedIsPaidAfterTheRestart
  CashierAnnouncerRestartTest.anOrderSaidBeforeARestartIsNotSaidAgainAfterIt
  CashierRefundScenariosTest.theAmountToSendBackIsExactlyWhatCameInAboveTheInvoice
  CashierRefundScenariosTest.aRefundSentPartlyWhollyOrTwiceChangesNoOrderAndNotTheExtraShown
  CashierRefundTest.noRefundAmountUnlessOverpaidAndMined
  CashierLedgerStoreTest.aDamagedFileIsKeptAsideAndANewLedgerStarts
  CashierLedgerTest.aDamagedOrForeignFileIsNotRead
  CashierLedgerLoadTest.aFileCutShortAnywhereIsNotReadAndNeverThrows
  CashierAdversarialTest.aDamagedFileIsNotReadAndGarbageNeverCrashes
  CashierProductTest.aDamagedProductInTheFileIsDroppedAloneAndTheOrdersAreKept
)

FILTERS=()
for t in "${TESTS[@]}"; do FILTERS+=(--tests "*.$t"); done

./gradlew -q :walletkit-chain-zcash:testDebugUnitTest "${FILTERS[@]}" >/dev/null 2>&1
STATUS=$?

# count each named test in the JUnit XML: passed when it has a testcase without a failure or error
RESULTS=walletkit-chain-zcash/build/test-results/testDebugUnitTest
PASSED=0
for t in "${TESTS[@]}"; do
  class=${t%%.*}
  method=${t#*.}
  file=$(ls "$RESULTS"/TEST-*."$class".xml 2>/dev/null | head -1)
  if [ -n "$file" ] && grep -q "<testcase name=\"$method\" classname=\"[^\"]*\.$class\" time=\"[^\"]*\"/>" "$file"; then
    PASSED=$((PASSED + 1))
  else
    echo "not passed: $t"
  fi
done
[ "$STATUS" -eq 0 ] || echo "gradle exited with $STATUS: run the gradle line without -q to see why"
echo "$PASSED/${#TESTS[@]} scenario tests passed"
[ "$STATUS" -eq 0 ] && [ "$PASSED" -eq "${#TESTS[@]}" ]
