package io.horizontalsystems.walletkit.uiv3.components.controls

import org.junit.Assert.assertEquals
import org.junit.Test

class FiatAmountSymbolTest {

    private val nbsp = '\u00A0'

    @Test
    fun hintPutsTheTengeAfterTheZeroWhenPlacementIsFollowed() {
        assertEquals("0${nbsp}₸", FiatAmountSymbol.hint("₸", followsPlacement = true))
        assertEquals("$0", FiatAmountSymbol.hint("$", followsPlacement = true))
    }

    @Test
    fun hintKeepsTheSymbolInFrontOtherwise() {
        assertEquals("₸0", FiatAmountSymbol.hint("₸", followsPlacement = false))
        assertEquals("$0", FiatAmountSymbol.hint("$", followsPlacement = false))
    }

    @Test
    fun tengeIsShownAfterTheTypedAmount() {
        val shown = FiatAmountSymbol.transform("5000", "₸", followsPlacement = true)
        assertEquals("5000${nbsp}₸", shown.text.text)
    }

    @Test
    fun aSuffixLeavesCursorOffsetsAsTyped() {
        val mapping = FiatAmountSymbol.transform("5000", "₸", followsPlacement = true).offsetMapping
        (0..4).forEach { assertEquals(it, mapping.originalToTransformed(it)) }
        (0..4).forEach { assertEquals(it, mapping.transformedToOriginal(it)) }
    }

    @Test
    fun aTapOnTheSuffixPutsTheCursorAtTheEndOfTheAmount() {
        val mapping = FiatAmountSymbol.transform("5000", "₸", followsPlacement = true).offsetMapping
        assertEquals(4, mapping.transformedToOriginal(5))
        assertEquals(4, mapping.transformedToOriginal(6))
    }

    @Test
    fun aPrefixShiftsCursorOffsetsByTheSymbol() {
        val shown = FiatAmountSymbol.transform("12,5", "$", followsPlacement = true)
        assertEquals("$12,5", shown.text.text)
        assertEquals(1, shown.offsetMapping.originalToTransformed(0))
        assertEquals(5, shown.offsetMapping.originalToTransformed(4))
        assertEquals(0, shown.offsetMapping.transformedToOriginal(0))
        assertEquals(0, shown.offsetMapping.transformedToOriginal(1))
        assertEquals(4, shown.offsetMapping.transformedToOriginal(5))
    }

    @Test
    fun withoutPlacementTheTengeStaysInFront() {
        val shown = FiatAmountSymbol.transform("5000", "₸", followsPlacement = false)
        assertEquals("₸5000", shown.text.text)
        assertEquals(5, shown.offsetMapping.originalToTransformed(4))
    }

    @Test
    fun anEmptyFieldShowsNoSymbol() {
        val shown = FiatAmountSymbol.transform("", "₸", followsPlacement = true)
        assertEquals("", shown.text.text)
        assertEquals(0, shown.offsetMapping.originalToTransformed(0))
        assertEquals(0, shown.offsetMapping.transformedToOriginal(0))
    }
}
