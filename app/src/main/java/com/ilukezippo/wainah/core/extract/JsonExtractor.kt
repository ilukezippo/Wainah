package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.price.PriceParser
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.ProductResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object JsonExtractor {
    fun extract(body: String, recipe: StoreRecipe): List<ProductResult> {
        val f = recipe.fields ?: return emptyList()
        val root = runCatching { Json.parseToJsonElement(body) }.getOrNull() ?: return emptyList()
        val items = path(root, f.items) as? JsonArray ?: return emptyList()
        return items.mapNotNull { item ->
            // Some feeds (WooCommerce) send names with HTML codes such as "&#8211;" and "&amp;".
            val name = text(item, f.name)?.let { if ('&' in it) org.jsoup.parser.Parser.unescapeEntities(it, false) else it }
                ?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val url = prefixed(f.linkPrefix ?: recipe.homepage, text(item, f.link))?.plus(f.linkSuffix.orEmpty()) ?: return@mapNotNull null
            // "a|b": the first field with a price above zero (e.g. sale price, else regular price).
            val price = f.price.split('|').firstNotNullOfOrNull { p ->
                PriceParser.parse(text(item, p))?.movePointLeft(f.priceScale)?.takeIf { it.signum() > 0 }
            } ?: PriceParser.parse(text(item, f.price.substringAfterLast('|')))?.movePointLeft(f.priceScale)
            ProductResult(
                storeId = recipe.id,
                name = name,
                price = price,
                oldPrice = f.oldPrice?.let { PriceParser.parse(text(item, it))?.movePointLeft(f.priceScale) }?.takeIf { price != null && it > price },
                currency = recipe.currency,
                imageUrl = f.image?.let { prefixed(f.imagePrefix ?: recipe.homepage, text(item, it)) },
                url = url,
                stock = stockOf(f.inStock?.let { text(item, it) }, f.inStock, f.inStockTrue),
            )
        }
    }

    /** Dot path; numeric segments index arrays; "" = the element itself. */
    fun path(el: JsonElement?, p: String): JsonElement? {
        var cur = el
        if (p.isEmpty()) return cur
        for (seg in p.split('.')) {
            cur = when (cur) {
                is JsonObject -> cur[seg]
                is JsonArray -> seg.toIntOrNull()?.let { cur.getOrNull(it) }
                else -> null
            } ?: return null
        }
        return cur
    }

    private fun text(el: JsonElement, p: String): String? = when (val v = path(el, p)) {
        null, JsonNull -> null
        is JsonPrimitive -> v.content
        is JsonArray -> (v.firstOrNull() as? JsonPrimitive)?.content
        else -> null
    }
}
