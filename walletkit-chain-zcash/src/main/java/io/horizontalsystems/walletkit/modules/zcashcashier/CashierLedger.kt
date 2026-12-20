package io.horizontalsystems.walletkit.modules.zcashcashier

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import java.math.BigDecimal

/**
 * One invoice the cashier issued. [rateKztPerZec] is the rate at the moment of issue: the
 * invoice's ZEC amount, its tolerance and the tenge value of what was paid all use it, whatever
 * the rate does later. Times are epoch seconds.
 *
 * [issuedHeight] is the chain tip the wallet knew at the moment of issue. The invoice holds its
 * rate for [CashierLedger.EXPIRY_BLOCKS] blocks after it, up to [expiryHeight]: the phone's clock
 * does not decide when it expires. [expiresAt] is only the clock's estimate of that moment, used
 * to put an unpaid order on the right day's book; it is the rule only for an order saved before
 * heights were kept ([issuedHeight] null).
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
    val issuedHeight: Long? = null,
    /** The product it was issued for, if one was tapped; it goes into the label, not the memo. */
    val item: String? = null,
    /** The tip included in [amountKzt] ([CashierTip]); null for none. The memo carries the total. */
    val tipKzt: BigDecimal? = null,
) {
    val memo: String
        get() = OrderMemo.build(shop, code, number, amountKzt)

    /** The last block a payment can be mined in and still be on time; null for an order without [issuedHeight]. */
    val expiryHeight: Long?
        get() = issuedHeight?.plus(CashierLedger.EXPIRY_BLOCKS)
}

/**
 * The cashier's book of one watch-only wallet: the shop's name as the memo carries it, the
 * number the next order gets, and the orders issued. Orders keep the shop they were issued for,
 * so renaming the shop does not break the matching of older orders. [products] is the shop's
 * short product list. [minKzt] is the smallest invoice the shop issues (null: no minimum).
 */
data class CashierLedger(
    val shop: String = "",
    val nextNumber: Int = 1,
    val orders: List<ShopOrder> = emptyList(),
    val products: List<CashierProduct> = emptyList(),
    val minKzt: BigDecimal? = null,
) {
    /**
     * A new order for [amountKzt] at [rateKztPerZec], numbered [nextNumber], with [code] as its
     * invoice code; null when the shop name, the amount or the rate does not allow one, or the
     * code is already taken, or when [tipHeight], the chain tip the wallet knows now, is not a
     * block height. [amountKzt] is the whole invoice; [tipKzt], the tip included in it, is at
     * most a tenth of it. The order may be paid at its rate in the [EXPIRY_BLOCKS] blocks after it.
     */
    fun issue(
        amountKzt: BigDecimal,
        rateKztPerZec: BigDecimal,
        code: String,
        now: Long,
        tipHeight: Long,
        item: String? = null,
        tipKzt: BigDecimal? = null,
    ): Pair<CashierLedger, ShopOrder>? {
        val zec = CashierAmount.zecFor(amountKzt, rateKztPerZec)
        val valid = zec != null && Aq1DonationMemo.isCampaign(shop) && Aq1DonationMemo.isDonorCode(code) &&
            validAmount(amountKzt, tipKzt) && canNumber(code) &&
            tipHeight > 0 && (item == null || CashierProducts.name(item) == item)
        if (!valid || zec == null) return null
        val order = ShopOrder(nextNumber, shop, code, amountKzt, rateKztPerZec, zec, now, now + TTL_SECONDS, tipHeight, item, tipKzt)
        return copy(nextNumber = nextNumber + 1, orders = orders + order) to order
    }

    // a tenge amount a typed one could be (above zero, at most the limit, whole tiyn), its tip at
    // most a tenth of it, and not below the shop's minimum
    private fun validAmount(amountKzt: BigDecimal, tipKzt: BigDecimal?): Boolean =
        amountKzt.signum() > 0 && amountKzt <= CashierAmount.MAX_KZT && CashierAmount.isTiyn(amountKzt) &&
            (tipKzt == null || CashierTip.fits(tipKzt, amountKzt)) && meetsMinimum(amountKzt)

    // a next number the memo can carry (the counter stops at MAX_NUMBER) and a code not yet taken
    private fun canNumber(code: String): Boolean = nextNumber in 1..MAX_NUMBER && orders.none { it.code == code }

    /** Whether an invoice of [amountKzt] (the total, tip included) is not below the shop's minimum. */
    fun meetsMinimum(amountKzt: BigDecimal): Boolean = minKzt == null || amountKzt >= minKzt

    /** The ledger with the minimum typed as [text]; blank turns it off; null when [text] is no valid amount. */
    fun withMinimum(text: String): CashierLedger? =
        if (text.isBlank()) copy(minKzt = null) else CashierAmount.parseKzt(text)?.let { copy(minKzt = it) }

    /** The ledger without orders issued before [cutoff]; the order counter keeps counting. */
    fun prune(cutoff: Long): CashierLedger = copy(orders = orders.filter { it.issuedAt >= cutoff })

    /**
     * Whether [now] is more than [CLOCK_JUMP_SECONDS] ([KEEP_SECONDS]) after the newest order:
     * pruning by this clock would drop even the newest order, so every order. The clock may have
     * jumped ahead; then nothing is pruned (and nothing dropped is saved).
     */
    fun clockLooksAhead(now: Long): Boolean = orders.isNotEmpty() && now - orders.maxOf { it.issuedAt } > CLOCK_JUMP_SECONDS

    /** The ledger as it is kept at [now]: orders older than [KEEP_SECONDS] dropped, unless [clockLooksAhead]. */
    fun pruneAt(now: Long): CashierLedger = if (clockLooksAhead(now)) this else prune(now - KEEP_SECONDS)

    /** The ledger with a product added; null when the name or price is not valid, the name is taken or the list is full. */
    fun withProduct(name: String, priceText: String): CashierLedger? =
        CashierProducts.add(products, name, priceText)?.let { copy(products = it) }

    /** The ledger without the product named [name]. */
    fun withoutProduct(name: String): CashierLedger = copy(products = products.filterNot { it.name == name })

    /** The shop as typed, in the form the memo needs. */
    fun withShop(input: String): CashierLedger = copy(shop = Aq1DonationMemo.normalizeCampaign(input))

    companion object {
        /** How long an invoice holds its rate, in blocks: 12 at Zcash's 75-second target, 15 minutes. */
        const val EXPIRY_BLOCKS = 12L

        /** The clock's estimate of [EXPIRY_BLOCKS], 15 minutes: which day's book an unpaid order is on. */
        const val TTL_SECONDS = 15 * 60L

        /** How long orders are kept on the phone: 35 days, enough for a monthly Z-report. */
        const val KEEP_SECONDS = 35 * 24 * 60 * 60L

        /**
         * A clock this far past the newest order is suspect: as far as orders are kept, so a clock
         * that would prune the newest order prunes nothing.
         */
        const val CLOCK_JUMP_SECONDS = KEEP_SECONDS

        /** The largest order number: nine digits, as the memo's note carries it. */
        const val MAX_NUMBER = 999_999_999
    }
}

/** The ledger as JSON, amounts as decimal strings so no digit is lost. */
object CashierLedgerJson {
    private const val VERSION = 1

    // 9999-12-31T23:59:59Z: later than any phone's clock, well inside what a date can hold
    private const val LAST_SECOND = 253_402_300_799L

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
                    order.issuedHeight?.let { addProperty("issuedHeight", it) }
                    order.item?.let { addProperty("item", it) }
                    order.tipKzt?.let { addProperty("tipKzt", it.toPlainString()) }
                }
            )
        }
        root.add("orders", orders)
        val products = JsonArray()
        ledger.products.forEach { product ->
            products.add(
                JsonObject().apply {
                    addProperty("name", product.name)
                    addProperty("priceKzt", product.priceKzt.toPlainString())
                }
            )
        }
        root.add("products", products)
        ledger.minKzt?.let { root.addProperty("minKzt", it.toPlainString()) }
        return root.toString()
    }

    /**
     * The ledger [text] holds; null when it is not a ledger this version wrote, a value has the
     * wrong type, or two different orders share a number or a code (which one is real cannot be
     * told, so neither is dropped: the store keeps the file aside).
     */
    @Suppress("SwallowedException", "TooGenericExceptionCaught")
    fun decode(text: String): CashierLedger? = try {
        ledger(JsonParser.parseString(text).asJsonObject)
    } catch (e: RuntimeException) {
        // a damaged or foreign file is not read; the caller starts a new ledger
        null
    }

    private fun ledger(root: JsonObject): CashierLedger? {
        if (exactInt(root.get("version")) != VERSION) return null
        // the same order written twice is read once: nothing is lost
        val orders = root.getAsJsonArray("orders").map { order(it.asJsonObject) }.filter(::isConsistent).distinct()
        val clash = orders.distinctBy { it.number }.size != orders.size ||
            orders.distinctBy { it.shop to it.code }.size != orders.size
        return if (clash) {
            null
        } else {
            CashierLedger(
                shop = text(root.get("shop")),
                // never below the orders kept, so no order number is given twice
                nextNumber = maxOf(exactInt(root.get("nextNumber")), (orders.maxOfOrNull { it.number } ?: 0) + 1, 1),
                orders = orders,
                // absent in a ledger saved before products were kept; a damaged product is dropped
                // alone, never the orders with it
                products = (root.get("products") as? JsonArray)?.mapNotNull(::product).orEmpty()
                    .filter { CashierProducts.isValid(it) },
                // absent before minimums; one that is no valid amount is dropped (no minimum)
                minKzt = root.get("minKzt")?.takeIf { !it.isJsonNull }?.asString?.let { CashierAmount.parseKzt(it) },
            )
        }
    }

    // a whole number exactly as written: a fraction or one past the type's range is refused,
    // never cut or wrapped into another number; a list or an object is never read as its element
    private fun exactInt(e: JsonElement): Int = e.asJsonPrimitive.asBigDecimal.intValueExact()

    private fun exactLong(e: JsonElement): Long = e.asJsonPrimitive.asBigDecimal.longValueExact()

    private fun text(e: JsonElement): String = e.asJsonPrimitive.asString

    private fun order(o: JsonObject): ShopOrder {
        val amountKzt = BigDecimal(text(o.get("amountKzt")))
        return ShopOrder(
            number = exactInt(o.get("number")),
            shop = text(o.get("shop")),
            code = text(o.get("code")),
            amountKzt = amountKzt,
            rateKztPerZec = BigDecimal(text(o.get("rateKztPerZec"))),
            amountZec = BigDecimal(text(o.get("amountZec"))),
            issuedAt = exactLong(o.get("issuedAt")),
            expiresAt = exactLong(o.get("expiresAt")),
            // absent in a ledger saved before heights were kept
            issuedHeight = o.get("issuedHeight")?.takeIf { !it.isJsonNull }?.let(::exactLong),
            // a name edited in the file to carry control or hidden characters is dropped
            item = o.get("item")?.takeIf { !it.isJsonNull }?.asString?.takeIf { CashierProducts.name(it) == it },
            // absent before tips; a tip edited in the file to more than a tenth of the order is dropped
            tipKzt = o.get("tipKzt")?.takeIf { !it.isJsonNull }?.asString?.toBigDecimalOrNull()
                ?.takeIf { CashierTip.fits(it, amountKzt) },
        )
    }

    /**
     * Whether [order], as read from the file, could have been issued by [CashierLedger.issue]: a
     * number and a memo it can build, a positive rate and tenge amount within the limit, and a ZEC
     * amount that is a valid ZIP-321 amount within one zatoshi of the tenge at the rate (ledgers
     * written before rounding up rounded to the nearest zatoshi), and an issue time a phone's
     * clock can show, which the day's book and the Z-report can turn into a date.
     */
    private fun isConsistent(order: ShopOrder): Boolean {
        val rate = order.rateKztPerZec
        val zec = order.amountZec
        return order.number in 1..CashierLedger.MAX_NUMBER && Aq1DonationMemo.isCampaign(order.shop) &&
            Aq1DonationMemo.isDonorCode(order.code) && rate.signum() > 0 &&
            order.amountKzt.signum() > 0 && order.amountKzt <= CashierAmount.MAX_KZT &&
            zec.signum() > 0 && ZcashRequestUri.isValidAmount(zec) &&
            (zec.multiply(rate) - order.amountKzt).abs() <= rate.multiply(CashierAmount.ZATOSHI) &&
            order.issuedAt in 0..LAST_SECOND
    }

    @Suppress("SwallowedException", "TooGenericExceptionCaught")
    private fun product(element: JsonElement): CashierProduct? = try {
        val p = element.asJsonObject
        CashierProduct(p.get("name").asString, BigDecimal(p.get("priceKzt").asString))
    } catch (e: RuntimeException) {
        null
    }
}
