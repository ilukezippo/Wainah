package com.ilukezippo.dawwar.core.extract

import com.ilukezippo.dawwar.core.price.PriceParser
import com.ilukezippo.dawwar.core.recipe.StoreRecipe
import com.ilukezippo.dawwar.core.search.ProductResult
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object HtmlExtractor {
    private val lazyAttrs = listOf("data-src", "data-lazy-src", "data-original", "data-srcset", "srcset")

    fun extract(html: String, baseUrl: String, recipe: StoreRecipe): List<ProductResult> {
        val f = recipe.fields ?: return AutoExtractor.extract(html, baseUrl, recipe)
        val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return emptyList()
        return doc.select(f.items).mapNotNull { card ->
            val name = value(card, f.name)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val link = value(card, f.link)?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
            ProductResult(
                storeId = recipe.id,
                name = name,
                price = PriceParser.parse(value(card, f.price)),
                oldPrice = f.oldPrice?.let { PriceParser.parse(value(card, it)) },
                currency = recipe.currency,
                imageUrl = f.image?.let { value(card, it) }?.takeIf { it.startsWith("http") },
                url = link,
                stock = stockOf(f.inStock?.let { value(card, it) }, f.inStock, f.inStockTrue),
            )
        }
    }

    /** "css" → element text; "css@attr" → absolute attribute value; "" selector = the card itself. */
    private fun value(card: Element, spec: String): String? {
        val at = spec.lastIndexOf('@')
        val sel = if (at >= 0) spec.substring(0, at) else spec
        val attr = if (at >= 0) spec.substring(at + 1) else null
        val el = if (sel.isBlank()) card else card.selectFirst(sel) ?: return null
        if (attr == null) return el.text()
        if (attr == "src" || attr == "srcset") {
            val src = el.attr(attr)
            if (src.isBlank() || src.startsWith("data:")) {
                for (a in lazyAttrs) {
                    val v = el.attr(a).trim().substringBefore(' ').substringBefore(',')
                    if (v.isNotBlank() && !v.startsWith("data:")) return el.absUrl(a).ifBlank { absolutize(el, v) }
                }
                return null
            }
        }
        val abs = el.absUrl(attr)
        return abs.ifBlank { el.attr(attr).takeIf { it.isNotBlank() } }
    }

    private fun absolutize(el: Element, v: String): String =
        if (v.startsWith("//")) "https:$v" else runCatching { java.net.URI(el.baseUri()).resolve(v).toString() }.getOrDefault(v)
}
