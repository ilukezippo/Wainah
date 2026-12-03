package com.ilukezippo.wainah.core.results

import com.ilukezippo.wainah.core.price.Converted
import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
import java.math.BigDecimal

enum class SortBy { RELEVANCE, PRICE_ASC, PRICE_DESC, STORE }

data class ResultsQuery(
    val sort: SortBy = SortBy.RELEVANCE,
    val inStockOnly: Boolean = false,
    val hideUnknownStock: Boolean = false,
    val minKwd: BigDecimal? = null,
    val maxKwd: BigDecimal? = null,
    val storeIds: Set<String>? = null,
    val group: Group? = null,
    val exactOnly: Boolean = false,
    /** Keep stores offering any of these pay-later services; empty = no filter. */
    val payLater: Set<String> = emptySet(),
    /** Hide cases, cables, chargers, screen protectors… unless the search itself is for one. */
    val hideAccessories: Boolean = false,
    /** Show one card per product sold by several stores. */
    val groupSame: Boolean = false,
)

/** [comparable] is false when the name is written in a different script from the query (e.g. Arabic query,
 *  English-only name): its relevance can't be judged, so the weak-match cut must not drop it. */
data class RankedResult(val result: ProductResult, val kwd: Converted?, val relevance: Double, val comparable: Boolean = true,
                        /** An accessory (case, cable…) while the search was not for accessories. */
                        val accessory: Boolean = false)

private val ACCESSORY_WORDS by lazy { listOf(
    "case", "cases", "cover", "covers", "cable", "cables", "charger", "chargers", "adapter", "adaptor", "protector",
    "protectors", "tempered", "glass", "strap", "straps", "band", "bands", "holder", "mount", "skin", "skins", "pouch",
    "sleeve", "film", "sticker", "keychain", "lanyard", "stylus", "dock", "cradle",
    "كفر", "كفرات", "جراب", "جرابات", "غطاء", "شاحن", "شواحن", "كيبل", "كابل", "سلك", "حمايه", "لاصقه", "لاصق",
    "حامل", "سوار", "حزام", "محول", "قلم",
).map { normalize(it) }.toSet() }

private fun isAccessoryName(query: List<String>, name: List<String>): Boolean =
    query.none { it in ACCESSORY_WORDS } && name.any { it in ACCESSORY_WORDS }

private fun hasArabic(s: String) = s.any { it in '\u0600'..'\u06FF' }
private fun hasLatin(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

/** True unless the query uses only one script and the name contains none of it. */
private fun sameScript(query: String, name: String): Boolean {
    val ar = hasArabic(query); val la = hasLatin(query)
    return when {
        ar && !la -> hasArabic(name)
        la && !ar -> hasLatin(name)
        else -> true
    }
}

private val tashkeel = Regex("[\\u064B-\\u0652\\u0640]")
private val splitter = Regex("[^\\p{L}\\p{N}]+")

fun normalize(text: String): String = westernDigits(text).lowercase()
    .replace(tashkeel, "")
    .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
    .replace('ة', 'ه').replace('ى', 'ي')

/** ٠١٢… and ۰۱۲… become 012… */
fun westernDigits(text: String): String = buildString(text.length) {
    for (c in text) append(when (c) { in '\u0660'..'\u0669' -> '0' + (c - '\u0660'); in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0'); else -> c })
}

fun tokens(text: String): List<String> = normalize(text).split(splitter).filter { it.isNotEmpty() }

fun rank(query: String, r: ProductResult, conv: CurrencyConverter): RankedResult {
    val q = tokens(query).distinct()
    val nameTokens = tokens(r.name).toSet()
    val joined = nameTokens.joinToString("")
    val hits = q.count { t -> t in nameTokens || (t.length >= 3 && joined.contains(t)) }
    val relevance = if (q.isEmpty()) 1.0 else hits.toDouble() / q.size
    val kwd = r.price?.let { conv.toKwd(it, r.currency) }
    return RankedResult(r, kwd, relevance, sameScript(query, r.name), isAccessoryName(q, nameTokens.toList()))
}

private val priceAsc = Comparator<RankedResult> { a, b ->
    val x = a.kwd?.kwd; val y = b.kwd?.kwd
    when {
        x == null && y == null -> 0
        x == null -> 1
        y == null -> -1
        else -> x.compareTo(y)
    }
}

fun List<RankedResult>.applyQuery(q: ResultsQuery, recipes: Map<String, StoreRecipe>): List<RankedResult> {
    val filtered = distinctBy { it.result.storeId to it.result.url }.filter { r ->
        val stock = r.result.stock
        (!q.inStockOnly || stock == StockStatus.IN_STOCK || (stock == StockStatus.UNKNOWN && !q.hideUnknownStock)) &&
            (q.storeIds == null || r.result.storeId in q.storeIds) &&
            (q.group == null || recipes[r.result.storeId]?.group == q.group) &&
            (!q.exactOnly || r.relevance >= 1.0) &&
            (q.payLater.isEmpty() || recipes[r.result.storeId]?.payLater.orEmpty().any { it in q.payLater }) &&
            (q.minKwd == null || (r.kwd != null && r.kwd.kwd >= q.minKwd)) &&
            (q.maxKwd == null || (r.kwd != null && r.kwd.kwd <= q.maxKwd)) &&
            (!q.hideAccessories || !r.accessory)
    }
    // Stores often return "popular" or loosely related items for unmatched searches; keep only decent matches
    // in every sort. If nothing matches well (e.g. English query vs Arabic-only names), keep everything.
    // Names in another script than the query can't be judged, so they are kept (and sort after real matches).
    val best = filtered.filter { it.comparable }.maxOfOrNull { it.relevance } ?: 0.0
    val relevant = if (best == 0.0) filtered else filtered.filter { !it.comparable || it.relevance >= minOf(0.6, best) }
    val cmp: Comparator<RankedResult> = when (q.sort) {
        SortBy.RELEVANCE -> compareByDescending<RankedResult> { it.relevance }.then(priceAsc)
        SortBy.PRICE_ASC -> priceAsc
        SortBy.PRICE_DESC -> Comparator { a, b ->
            val x = a.kwd?.kwd; val y = b.kwd?.kwd
            when {
                x == null && y == null -> 0
                x == null -> 1
                y == null -> -1
                else -> y.compareTo(x)
            }
        }
        SortBy.STORE -> compareBy<RankedResult> { recipes[it.result.storeId]?.nameEn?.lowercase() ?: it.result.storeId }.then(priceAsc)
    }
    return relevant.sortedWith(cmp)
}
