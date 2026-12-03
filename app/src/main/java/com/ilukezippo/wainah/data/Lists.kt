package com.ilukezippo.wainah.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Newest search first, no duplicates (case-insensitive), at most [max]. Blank queries are ignored. */
fun pushHistory(list: List<String>, query: String, max: Int = 12): List<String> {
    val q = query.trim()
    if (q.isEmpty()) return list
    return (listOf(q) + list.filterNot { it.equals(q, ignoreCase = true) }).take(max)
}

/** A product the user saved, as it was when saved. */
@Serializable
data class SavedItem(
    val storeId: String,
    val name: String,
    val price: String?,
    val currency: String,
    val imageUrl: String?,
    val url: String,
    val savedAt: Long,
    /** Latest price / stock seen by the daily check (null = not checked yet). */
    val lastPrice: String? = null,
    val lastStock: String? = null,
    val checkedAt: Long = 0,
)

/** Adds [item], or removes it if one with the same link is already saved. Newest first. */
fun toggleSaved(list: List<SavedItem>, item: SavedItem): List<SavedItem> =
    if (list.any { it.url == item.url }) list.filterNot { it.url == item.url } else listOf(item) + list

private val json = Json { ignoreUnknownKeys = true }
fun encodeSaved(list: List<SavedItem>): String = json.encodeToString(ListSerializer(SavedItem.serializer()), list)
fun decodeSaved(text: String?): List<SavedItem> =
    runCatching { json.decodeFromString(ListSerializer(SavedItem.serializer()), text.orEmpty()) }.getOrDefault(emptyList())

/** Stores in the user's chosen order; names compare in the app's language. */
fun sortStores(stores: List<com.ilukezippo.wainah.core.recipe.StoreRecipe>, sort: StoreSort, arabic: Boolean): List<com.ilukezippo.wainah.core.recipe.StoreRecipe> {
    if (sort == StoreSort.DEFAULT) return stores
    val collator = java.text.Collator.getInstance(java.util.Locale(if (arabic) "ar" else "en")).apply { strength = java.text.Collator.PRIMARY }
    val byName = stores.sortedWith { a, b -> collator.compare(if (arabic) a.nameAr else a.nameEn, if (arabic) b.nameAr else b.nameEn) }
    return if (sort == StoreSort.NAME_ZA) byName.reversed() else byName
}

/** A typed amount: accepts Arabic-Indic / Persian digits and "," or "٫" as the decimal point. Null if not a number. */
fun parseAmount(text: String): java.math.BigDecimal? {
    val t = text.trim().map { c ->
        when (c) {
            in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
            in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
            '\u066B', ',' -> '.'
            else -> c
        }
    }.joinToString("")
    return t.toBigDecimalOrNull()
}
