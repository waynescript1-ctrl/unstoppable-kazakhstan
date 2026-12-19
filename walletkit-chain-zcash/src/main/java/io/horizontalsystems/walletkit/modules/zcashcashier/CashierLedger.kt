package io.horizontalsystems.walletkit.modules.zcashcashier

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import java.math.BigDecimal

/**
 * One invoice the cashier issued. [rateKztPerZec] is the rate at the moment of issue: the
 * invoice's ZEC amount, its tolerance and the tenge value of what was paid all use it, whatever
 * the rate does later. Times are epoch seconds.
 */
data class ShopOrder(
    val number: Int,
    val shop: String,
    val code: String,
    val amountKzt: BigDecimal,
    val rateKztPerZec: BigDecimal,
    val amountZec: BigDecimal,
    val issuedAt: Long,
    val expiresAt: Long,
) {
    val memo: String
        get() = OrderMemo.build(shop, code, number, amountKzt)
}

/**
 * The cashier's book of one watch-only wallet: the shop's name as the memo carries it, the
 * number the next order gets, and the orders issued. Orders keep the shop they were issued for,
 * so renaming the shop does not break the matching of older orders.
 */
data class CashierLedger(
    val shop: String = "",
    val nextNumber: Int = 1,
    val orders: List<ShopOrder> = emptyList(),
) {
    /**
     * A new order for [amountKzt] at [rateKztPerZec], numbered [nextNumber], with [code] as its
     * invoice code; null when the shop name, the amount or the rate does not allow one, or the
     * code is already taken. The order may be paid at its rate until [ttlSeconds] have passed.
     */
    fun issue(amountKzt: BigDecimal, rateKztPerZec: BigDecimal, code: String, now: Long, ttlSeconds: Long = TTL_SECONDS): Pair<CashierLedger, ShopOrder>? {
        val zec = CashierAmount.zecFor(amountKzt, rateKztPerZec)
        val valid = zec != null && Aq1DonationMemo.isCampaign(shop) && Aq1DonationMemo.isDonorCode(code) &&
            amountKzt.signum() > 0 && amountKzt <= CashierAmount.MAX_KZT && orders.none { it.code == code }
        if (!valid || zec == null) return null
        val order = ShopOrder(nextNumber, shop, code, amountKzt, rateKztPerZec, zec, now, now + ttlSeconds)
        return copy(nextNumber = nextNumber + 1, orders = orders + order) to order
    }

    /** The ledger without orders issued before [cutoff]; the order counter keeps counting. */
    fun prune(cutoff: Long): CashierLedger = copy(orders = orders.filter { it.issuedAt >= cutoff })

    /** The shop as typed, in the form the memo needs. */
    fun withShop(input: String): CashierLedger = copy(shop = Aq1DonationMemo.normalizeCampaign(input))

    companion object {
        /** How long an invoice holds its rate: 15 minutes. */
        const val TTL_SECONDS = 15 * 60L

        /** How long orders are kept on the phone: 35 days, enough for a monthly Z-report. */
        const val KEEP_SECONDS = 35 * 24 * 60 * 60L
    }
}

/** The ledger as JSON, amounts as decimal strings so no digit is lost. */
object CashierLedgerJson {
    private const val VERSION = 1

    fun encode(ledger: CashierLedger): String {
        val root = JsonObject()
        root.addProperty("version", VERSION)
        root.addProperty("shop", ledger.shop)
        root.addProperty("nextNumber", ledger.nextNumber)
        val orders = JsonArray()
        ledger.orders.forEach { order ->
            orders.add(
                JsonObject().apply {
                    addProperty("number", order.number)
                    addProperty("shop", order.shop)
                    addProperty("code", order.code)
                    addProperty("amountKzt", order.amountKzt.toPlainString())
                    addProperty("rateKztPerZec", order.rateKztPerZec.toPlainString())
                    addProperty("amountZec", order.amountZec.toPlainString())
                    addProperty("issuedAt", order.issuedAt)
                    addProperty("expiresAt", order.expiresAt)
                }
            )
        }
        root.add("orders", orders)
        return root.toString()
    }

    /** The ledger [text] holds; null when it is not a ledger this version wrote. */
    @Suppress("SwallowedException", "TooGenericExceptionCaught")
    fun decode(text: String): CashierLedger? = try {
        val root = JsonParser.parseString(text).asJsonObject
        if (root.get("version").asInt != VERSION) {
            null
        } else {
            CashierLedger(
                shop = root.get("shop").asString,
                nextNumber = root.get("nextNumber").asInt,
                orders = root.getAsJsonArray("orders").map { element ->
                    val o = element.asJsonObject
                    ShopOrder(
                        number = o.get("number").asInt,
                        shop = o.get("shop").asString,
                        code = o.get("code").asString,
                        amountKzt = BigDecimal(o.get("amountKzt").asString),
                        rateKztPerZec = BigDecimal(o.get("rateKztPerZec").asString),
                        amountZec = BigDecimal(o.get("amountZec").asString),
                        issuedAt = o.get("issuedAt").asLong,
                        expiresAt = o.get("expiresAt").asLong,
                    )
                },
            )
        }
    } catch (e: RuntimeException) {
        // a damaged or foreign file is not read; the caller starts a new ledger
        null
    }
}
