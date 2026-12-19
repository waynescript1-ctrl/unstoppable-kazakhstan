package io.horizontalsystems.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "A screenshot is not a payment", read off the source: an order's state (Paid among them) is
 * made in one place, `CashierMatch.state`, from the payments the wallet received with the order's
 * memo. No other code builds an `OrderState`, copies one with another status, or turns a value into
 * Paid, so no button, field or saved file can mark an order paid.
 */
class CashierPaymentRulesTest {
    private val production = Konsist.scopeFromProject()
        .slice { !it.projectPath.startsWith("/.claude/") && !TEST_SOURCE_SET.containsMatchIn(it.projectPath.replace('\\', '/')) }

    @Test
    fun anOrderIsMadePaidOnlyWhereTheWalletsReceivedNotesAreMatched() {
        val files = production.files.toList()
        assertTrue("found ${files.size} files", files.size > 100)
        val builders = files.filter { BUILD_STATE.containsMatchIn(it.text.withoutComments()) }.map { it.name }.toSet()
        assertEquals(setOf("CashierMatch"), builders)
        val makesPaid = files.filter { MAKE_STATUS.containsMatchIn(it.text.withoutComments()) }.map { it.name }.toSet()
        assertEquals(setOf("CashierMatch"), makesPaid)
        // every file that handles an order's state: none copies one with another status or reads one from text
        val orderFiles = files.filter { "OrderStat" in it.text }
        assertTrue("found ${orderFiles.size} files", orderFiles.size >= 5)
        orderFiles.forEach { file ->
            assertTrue(file.name, !COPY_STATUS.containsMatchIn(file.text.withoutComments()))
            assertTrue(file.name, !STATUS_FROM_TEXT.containsMatchIn(file.text.withoutComments()))
        }
        // in CashierMatch, once: the state of an order from its received payments
        val match = files.single { it.name == "CashierMatch" }.text.withoutComments()
        assertEquals(1, BUILD_STATE.findAll(match).count())
        assertTrue(Regex("""fun state\(order: ShopOrder, payments: List<OrderPayment>""").containsMatchIn(match))
    }

    private companion object {
        val TEST_SOURCE_SET = Regex("""/src/(test|androidTest)[A-Za-z]*/""")

        // a call of the constructor, not the class declaration
        val BUILD_STATE = Regex("""(?<!class )\bOrderState\s*\(""")

        // a value turned into a paid status: `-> OrderStatus.Paid` or `= OrderStatus.Paid`, not a `when` key or `==`
        val MAKE_STATUS = Regex("""(->|(?<![=!<>])=(?!=))\s*OrderStatus\.(Paid|Overpaid|Underpaid)\b""")
        val COPY_STATUS = Regex("""\.copy\([^)]*\bstatus\s*=""")
        val STATUS_FROM_TEXT = Regex("""OrderStatus\.(valueOf|entries|values)\b""")
    }
}
