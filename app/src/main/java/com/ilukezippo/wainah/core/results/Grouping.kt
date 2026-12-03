package com.ilukezippo.wainah.core.results

/** Results for one product sold by one or more stores; [items] cheapest first. */
data class ProductGroup(val items: List<RankedResult>) {
    val best: RankedResult get() = items.first()
    val storeCount: Int get() = items.map { it.result.storeId }.distinct().size
}

private val VARIANTS = setOf("pro", "max", "plus", "mini", "ultra", "lite", "air", "fe", "se", "slim", "digital", "neo", "prime", "edge", "fold", "flip")
private val UNITS = setOf("gb", "tb", "mb", "mm", "cm", "ml", "l", "w", "mah", "hz", "inch", "in", "kg", "g", "جيجا", "تيرا")
private val STOP = setOf("the", "and", "with", "for", "new", "by", "of", "و", "مع", "من", "جديد")

private data class Key(val nums: Set<String>, val variants: Set<String>, val words: Set<String>)

private fun keyOf(name: String): Key {
    val t = tokens(name)
    val merged = mutableListOf<String>()
    var i = 0
    while (i < t.size) {   // "256 gb" -> "256gb"
        if (i + 1 < t.size && t[i].all { it.isDigit() } && t[i + 1] in UNITS) { merged += t[i] + t[i + 1]; i += 2 } else { merged += t[i]; i++ }
    }
    val nums = merged.filter { tok -> tok.any { it.isDigit() } }.toSet()
    val variants = merged.filter { it in VARIANTS }.toSet()
    val words = merged.filter { tok -> tok.none { it.isDigit() } && tok !in VARIANTS && tok !in STOP && tok.length > 1 }.toSet()
    return Key(nums, variants, words)
}

private fun same(a: Key, b: Key): Boolean {
    if (a.nums != b.nums || a.variants != b.variants || a.words.isEmpty() || b.words.isEmpty()) return false
    val inter = a.words.intersect(b.words).size.toDouble()
    return inter / a.words.union(b.words).size >= 0.6
}

/** True when two product names very likely describe the same item (same numbers, same variant, similar words). */
fun sameProduct(a: String, b: String): Boolean = same(keyOf(a), keyOf(b))

/** Groups the same product across stores, keeping the list's order (a group sits where its first item was). */
fun groupResults(list: List<RankedResult>): List<ProductGroup> {
    val groups = mutableListOf<Pair<Key, MutableList<RankedResult>>>()
    for (r in list) {
        val k = keyOf(r.result.name)
        val g = groups.firstOrNull { same(it.first, k) }
        if (g != null) g.second += r else groups += k to mutableListOf(r)
    }
    return groups.map { (_, items) ->
        ProductGroup(items.sortedWith(compareBy(nullsLast()) { it.kwd?.kwd }))
    }
}
