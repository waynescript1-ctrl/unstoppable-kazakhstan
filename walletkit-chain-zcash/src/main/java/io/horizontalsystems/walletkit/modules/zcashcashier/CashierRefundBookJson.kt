package io.horizontalsystems.walletkit.modules.zcashcashier

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.math.BigDecimal

/** The refund book as JSON, amounts as decimal strings so no digit is lost. */
object CashierRefundBookJson {
    private const val VERSION = 1

    fun encode(book: CashierRefundBook): String {
        val root = JsonObject()
        root.addProperty("version", VERSION)
        root.addProperty("nextId", book.nextId)
        val refunds = JsonArray()
        book.refunds.forEach { r ->
            refunds.add(
                JsonObject().apply {
                    addProperty("id", r.id)
                    addProperty("order", r.orderNumber)
                    addProperty("shop", r.shop)
                    addProperty("code", r.code)
                    add("sourceTxIds", JsonArray().apply { r.sourceTxIds.forEach { add(it) } })
                    addProperty("address", r.address)
                    addProperty("amountZec", r.amountZec.toPlainString())
                    addProperty("rateKztPerZec", r.rateKztPerZec.toPlainString())
                    addProperty("requestedAt", r.requestedAt)
                    addProperty("stage", r.stage.name)
                    r.sentTxId?.let { addProperty("sentTxId", it) }
                    r.minedHeight?.let { addProperty("minedHeight", it) }
                    r.minedAt?.let { addProperty("minedAt", it) }
                    r.feeZec?.let { addProperty("feeZec", it.toPlainString()) }
                }
            )
        }
        root.add("refunds", refunds)
        return root.toString()
    }

    /**
     * The book [text] holds; null when it is not one this version wrote, a value has the wrong type,
     * two refunds share an id or a sent txid, or a refund's state is impossible (sent without a
     * txid, confirmed without a block): the caller keeps the file aside rather than guess.
     */
    @Suppress("SwallowedException", "TooGenericExceptionCaught")
    fun decode(text: String): CashierRefundBook? = try {
        val root = JsonParser.parseString(text).asJsonObject
        if (exactInt(root.get("version")) != VERSION) {
            null
        } else {
            val refunds = root.getAsJsonArray("refunds").map { refund(it.asJsonObject) }
            val sent = refunds.mapNotNull { it.sentTxId }
            val clash = refunds.distinctBy { it.id }.size != refunds.size || sent.distinct().size != sent.size
            if (clash || !refunds.all(::isConsistent)) {
                null
            } else {
                CashierRefundBook(maxOf(exactInt(root.get("nextId")), Math.addExact(refunds.maxOfOrNull { it.id } ?: 0, 1)), refunds)
            }
        }
    } catch (e: RuntimeException) {
        null
    }

    private fun isConsistent(r: CashierRefundEntry): Boolean =
        r.amountZec.signum() > 0 && r.rateKztPerZec.signum() > 0 && r.sourceTxIds.isNotEmpty() &&
            when (r.stage) {
                RefundStage.Requested -> r.sentTxId == null && r.minedHeight == null
                RefundStage.Sent -> r.sentTxId != null && r.minedHeight == null
                RefundStage.Confirmed -> r.sentTxId != null && r.minedHeight != null && r.minedAt != null
            }

    // a whole number exactly as written: a fraction or one past the type's range is refused (the
    // book is then damaged), never cut or wrapped into another id or order number
    private fun exactInt(e: JsonElement): Int = e.asJsonPrimitive.asBigDecimal.intValueExact()

    private fun exactLong(e: JsonElement): Long = e.asJsonPrimitive.asBigDecimal.longValueExact()

    private fun opt(o: JsonObject, name: String): JsonElement? = o.get(name)?.takeIf { !it.isJsonNull }

    private fun refund(o: JsonObject) = CashierRefundEntry(
        id = exactInt(o.get("id")),
        orderNumber = exactInt(o.get("order")),
        shop = o.get("shop").asString,
        code = o.get("code").asString,
        sourceTxIds = o.getAsJsonArray("sourceTxIds").map { it.asString },
        address = o.get("address").asString,
        amountZec = BigDecimal(o.get("amountZec").asString),
        rateKztPerZec = BigDecimal(o.get("rateKztPerZec").asString),
        requestedAt = exactLong(o.get("requestedAt")),
        stage = RefundStage.valueOf(o.get("stage").asString),
        sentTxId = opt(o, "sentTxId")?.asString,
        minedHeight = opt(o, "minedHeight")?.let(::exactLong),
        minedAt = opt(o, "minedAt")?.let(::exactLong),
        feeZec = opt(o, "feeZec")?.asString?.let(::BigDecimal),
    )
}
