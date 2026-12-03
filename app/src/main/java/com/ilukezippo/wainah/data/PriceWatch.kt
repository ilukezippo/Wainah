package com.ilukezippo.wainah.data

import com.ilukezippo.wainah.core.results.normalize
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
import java.math.BigDecimal

/** Something worth a notification about a saved product. */
data class PriceAlert(val kind: Kind, val item: SavedItem, val now: BigDecimal?, val was: BigDecimal?) {
    enum class Kind { PRICE_DROP, BACK_IN_STOCK }
}

private fun linkKey(url: String): String =
    url.substringAfter("://").removePrefix("www.").substringBefore('?').substringBefore('#').trimEnd('/').lowercase()

private fun nameKey(name: String): String = normalize(name).split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

/** The saved product among a store's fresh search results: same link (ignoring www, query and trailing slash), else same name. */
fun findSaved(item: SavedItem, results: List<ProductResult>): ProductResult? {
    val k = linkKey(item.url)
    return results.firstOrNull { linkKey(it.url) == k } ?: nameKey(item.name).let { n -> results.firstOrNull { nameKey(it.name) == n } }
}

/** Updates [item] with what the check found and says whether to notify: cheaper than last known, or back in stock. */
fun checkSaved(item: SavedItem, found: ProductResult?, now: Long): Pair<SavedItem, PriceAlert?> {
    if (found == null) return item.copy(checkedAt = now) to null
    val before = (item.lastPrice ?: item.price)?.toBigDecimalOrNull()
    val price = found.price
    val updated = item.copy(lastPrice = price?.toPlainString() ?: item.lastPrice,
        lastStock = found.stock.takeIf { it != StockStatus.UNKNOWN }?.name ?: item.lastStock, checkedAt = now)
    val alert = when {
        item.lastStock == StockStatus.OUT_OF_STOCK.name && found.stock == StockStatus.IN_STOCK ->
            PriceAlert(PriceAlert.Kind.BACK_IN_STOCK, updated, price, before)
        before != null && price != null && price < before && found.stock != StockStatus.OUT_OF_STOCK ->
            PriceAlert(PriceAlert.Kind.PRICE_DROP, updated, price, before)
        else -> null
    }
    return updated to alert
}
