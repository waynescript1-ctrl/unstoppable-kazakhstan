package io.horizontalsystems.walletkit.modules.zcashpayroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Base64

class PayrollTest {
    private val zs1 = "zs1" + "q".repeat(75)
    private val zs2 = "zs1" + "p".repeat(75)
    private val zs3 = "zs1" + "z".repeat(75)
    private val rate = BigDecimal("311378")

    private fun lines() = listOf(
        PayrollLine("Aida", zs1, BigDecimal("150000")),
        PayrollLine("Bolat", zs2, BigDecimal("120000")),
        PayrollLine("Dana", zs3, BigDecimal("1")),
    )

    @Test
    fun salariesInTengeArePaidInZecRoundedUp() {
        val ready = Payroll.build("2026-12", lines(), rate) as PayrollResult.Ready
        assertEquals(listOf("0.48172961", "0.38538369", "0.00000322"), ready.payments.map { it.zec.toPlainString() })
        // rounded up: nobody gets less than the salary at the rate
        ready.payments.forEach { assertTrue(it.zec.multiply(rate) >= it.line.kzt) }
        assertEquals(BigDecimal("270001"), ready.totalKzt)
        assertEquals(BigDecimal("0.86711652"), ready.totalZec)
        assertEquals("PAY|2026-12|Aida", ready.payments[0].memo)
    }

    @Test
    fun multiPaymentUriFollowsZip321Indexes() {
        val ready = Payroll.build("2026-12", lines(), rate) as PayrollResult.Ready
        val uri = ready.multiPaymentUri()
        val params = uri.removePrefix("zcash:?").split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
        assertEquals(setOf("address", "amount", "memo", "address.1", "amount.1", "memo.1", "address.2", "amount.2", "memo.2"), params.keys)
        assertEquals(zs2, params["address.1"])
        assertEquals("0.38538369", params["amount.1"])
        assertEquals("PAY|2026-12|Bolat", String(Base64.getUrlDecoder().decode(params["memo.1"])))
    }

    @Test
    fun singleLinksAreAlwaysThere() {
        val ready = Payroll.build("2026-12", lines(), rate) as PayrollResult.Ready
        val singles = ready.singleUris()
        assertEquals(3, singles.size)
        assertTrue(singles[0], singles[0].startsWith("zcash:$zs1?amount=0.48172961&memo="))
        singles.forEach { assertTrue(it, !it.contains(".1=")) }
    }

    @Test
    fun badRunsAreRefusedWithTheLine() {
        fun refused(lines: List<PayrollLine>, r: BigDecimal? = rate) = Payroll.build("2026-12", lines, r) as PayrollResult.Refused
        assertEquals(PayrollResult.Reason.Empty, refused(emptyList()).reason)
        assertEquals(PayrollResult.Reason.NoRate, refused(lines(), null).reason)
        assertEquals(PayrollResult.Reason.NoRate, refused(lines(), BigDecimal.ZERO).reason)
        assertEquals(PayrollResult.Refused(1, PayrollResult.Reason.DuplicateAddress), refused(lines().take(1) + PayrollLine("Twin", zs1, BigDecimal.TEN)))
        assertEquals(PayrollResult.Refused(0, PayrollResult.Reason.TransparentAddress), refused(listOf(PayrollLine("T", "t1abc", BigDecimal.TEN))))
        assertEquals(PayrollResult.Refused(0, PayrollResult.Reason.BadAmount), refused(listOf(PayrollLine("Zero", zs1, BigDecimal.ZERO))))
        assertEquals(PayrollResult.Refused(0, PayrollResult.Reason.MemoTooLong), refused(listOf(PayrollLine("x".repeat(600), zs1, BigDecimal.TEN))))
        val many = (0..Payroll.MAX_LINES).map { PayrollLine("n$it", "zs1" + it.toString().padStart(75, 'q'), BigDecimal.TEN) }
        assertEquals(PayrollResult.Reason.TooManyLines, refused(many).reason)
    }
}

class SubscriptionTest {
    private val monthly = SubscriptionPlan("coffee-club", LocalDate.of(2027, 1, 31), SubscriptionPlan.Period.Monthly)

    @Test
    fun monthEndIsAnchored() {
        assertEquals(
            listOf("2027-01-31", "2027-02-28", "2027-03-31", "2027-04-30"),
            (0..3).map { monthly.dueDate(it).toString() },
        )
        val leap = SubscriptionPlan("p", LocalDate.of(2028, 1, 30), SubscriptionPlan.Period.Monthly)
        assertEquals(LocalDate.of(2028, 2, 29), leap.dueDate(1))
        assertEquals(LocalDate.of(2028, 3, 30), leap.dueDate(2))
    }

    @Test
    fun memosNameThePeriod() {
        assertEquals("SUB|coffee-club|2027-02", monthly.memo(1))
        val weekly = SubscriptionPlan("gym", LocalDate.of(2026, 12, 21), SubscriptionPlan.Period.Weekly)
        assertEquals("SUB|gym|2026-12-28", weekly.memo(1))
        assertEquals(listOf(0, 1, 2), weekly.dueUpTo(LocalDate.of(2027, 1, 4)))
        assertEquals(emptyList<Int>(), weekly.dueUpTo(LocalDate.of(2026, 12, 20)))
    }

    @Test
    fun statusFollowsPaidMemos() {
        assertEquals(SubscriptionPlan.Status.NotStarted, monthly.status(LocalDate.of(2027, 1, 30), emptyList()))
        assertEquals(SubscriptionPlan.Status.Due("2027-01"), monthly.status(LocalDate.of(2027, 1, 31), emptyList()))
        // within the 3 days of grace
        assertEquals(SubscriptionPlan.Status.Due("2027-01"), monthly.status(LocalDate.of(2027, 2, 3), emptyList()))
        assertEquals(SubscriptionPlan.Status.Lapsed(listOf("2027-01")), monthly.status(LocalDate.of(2027, 2, 4), emptyList()))
        val paidJan = listOf("SUB|coffee-club|2027-01")
        assertEquals(SubscriptionPlan.Status.Active, monthly.status(LocalDate.of(2027, 2, 27), paidJan))
        assertEquals(SubscriptionPlan.Status.Due("2027-02"), monthly.status(LocalDate.of(2027, 2, 28), paidJan))
        // a memo of another plan or a made-up period pays nothing
        val wrong = listOf("SUB|tea-club|2027-01", "SUB|coffee-club|2027-1", "SUB|coffee-club|2027-01 ")
        assertEquals(SubscriptionPlan.Status.Lapsed(listOf("2027-01", "2027-02")), monthly.status(LocalDate.of(2027, 3, 10), wrong))
    }

    @Test(expected = IllegalArgumentException::class)
    fun planIdIsShort() {
        SubscriptionPlan("Coffee Club", LocalDate.of(2027, 1, 1), SubscriptionPlan.Period.Monthly)
    }
}
