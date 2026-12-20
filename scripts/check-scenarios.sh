#!/usr/bin/env bash
# Runs exactly the tests docs/SCENARIOS.md names, one per row cell, and prints how many passed.
# Usage: scripts/check-scenarios.sh   (from the repository root; needs JDK 21 and the Android SDK)
# Gradle finds the SDK through ANDROID_HOME or sdk.dir in local.properties, e.g.
#   ANDROID_HOME=$HOME/Library/Android/sdk scripts/check-scenarios.sh
set -u
cd "$(dirname "$0")/.."

# Class.method, as docs/SCENARIOS.md lists them, in :walletkit-chain-zcash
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
  CashierShieldedOnlyTest.noShopLinkGoesToATexAddressWrittenInCapitals
  CashierShieldedOnlyTest.noInvoiceOrRemainderGoesToATexAddressWrittenInCapitals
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

# and in :walletkit (the wallet's own ZIP-321 reading and building)
WALLETKIT_TESTS=(
  Zip321EdgeTest.aMemoToATexAddressInCapitalsIsRefusedAsInLowerCase
  ZcashRequestUriTest.aMemoToATexAddressInCapitalsIsRejectedAsInLowerCase
)

STATUS=0
PASSED=0
TOTAL=0

# runs the named tests of one module, then counts each in the JUnit XML: passed when it has a
# testcase without a failure or error
run_module() {
  local module=$1; shift
  local filters=()
  for t in "$@"; do filters+=(--tests "*.$t"); done
  ./gradlew -q ":$module:testDebugUnitTest" "${filters[@]}" >/dev/null 2>&1 || STATUS=$?
  local results="$module/build/test-results/testDebugUnitTest"
  for t in "$@"; do
    local class=${t%%.*}
    local method=${t#*.}
    local file
    file=$(ls "$results"/TEST-*."$class".xml 2>/dev/null | head -1)
    TOTAL=$((TOTAL + 1))
    if [ -n "$file" ] && grep -q "<testcase name=\"$method\" classname=\"[^\"]*\.$class\" time=\"[^\"]*\"/>" "$file"; then
      PASSED=$((PASSED + 1))
    else
      echo "not passed: $t"
    fi
  done
}

run_module walletkit-chain-zcash "${TESTS[@]}"
run_module walletkit "${WALLETKIT_TESTS[@]}"
[ "$STATUS" -eq 0 ] || echo "gradle exited with $STATUS: run the gradle lines without -q to see why"
echo "$PASSED/$TOTAL scenario tests passed"
[ "$STATUS" -eq 0 ] && [ "$PASSED" -eq "$TOTAL" ]
