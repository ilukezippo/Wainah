package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.StockStatus
import java.net.URLEncoder

fun StoreRecipe.buildSearchUrl(query: String): String =
    (searchUrl ?: homepage).replace("{query}", encodeQuery(query))

fun encodeQuery(query: String): String =
    URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")

/** JSON-string-escapes the query for POST body templates. */
fun StoreRecipe.buildPostBody(query: String): String? =
    postBody?.replace("{query}", query.trim().replace("\\", "\\\\").replace("\"", "\\\""))

internal fun stockOf(value: String?, inStockField: String?, trueValues: List<String>): StockStatus {
    if (inStockField == null) return StockStatus.UNKNOWN
    val v = value?.trim()?.lowercase() ?: return StockStatus.UNKNOWN
    if (v.isEmpty()) return StockStatus.UNKNOWN
    // ">0": the field is a stock quantity.
    if (">0" in trueValues) v.toBigDecimalOrNull()?.let { return if (it.signum() > 0) StockStatus.IN_STOCK else StockStatus.OUT_OF_STOCK }
    val match = trueValues.any { t -> val tl = t.lowercase(); v == tl || v.startsWith(tl) }
    return if (match) StockStatus.IN_STOCK else StockStatus.OUT_OF_STOCK
}

internal fun prefixed(prefix: String?, value: String?): String? {
    if (value.isNullOrBlank()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("//")) return "https:$value"
    if (prefix == null) return null
    return prefix.trimEnd('/') + "/" + value.trimStart('/')
}
