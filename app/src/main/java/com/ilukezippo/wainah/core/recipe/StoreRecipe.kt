package com.ilukezippo.wainah.core.recipe

import kotlinx.serialization.Serializable

enum class Method { API, HTML, WEBVIEW, LINK_ONLY }
enum class Group { LOCAL, INTERNATIONAL }

/**
 * How to read a store's search response.
 * API: dot paths (e.g. "price.final", "images.0.url"); [items] is the path to the product array.
 * HTML/WEBVIEW: CSS selectors with optional "@attr" (e.g. "img.product@src"); [items] selects each card.
 */
@Serializable
data class FieldMap(
    val items: String,
    val name: String,
    val price: String,
    val oldPrice: String? = null,
    val image: String? = null,
    val link: String,
    val inStock: String? = null,
    val inStockTrue: List<String> = emptyList(),
    /** Prefix for relative links/images when the response has no base URL (API responses). */
    val linkPrefix: String? = null,
    val imagePrefix: String? = null,
    /** Appended to API links (e.g. Xcite slug + "/p"). */
    val linkSuffix: String? = null,
    /** Prices given in minor units (e.g. WooCommerce: 3 → "3999" means 3.999). */
    val priceScale: Int = 0,
)

@Serializable
data class StoreRecipe(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val logo: String,
    val homepage: String,
    val group: Group,
    val currency: String = "KWD",
    val method: Method,
    val searchUrl: String? = null,
    val headers: Map<String, String> = emptyMap(),
    /** Optional POST body template (e.g. GraphQL / Algolia); "{query}" is replaced, JSON-escaped. */
    val postBody: String? = null,
    val fields: FieldMap? = null,
    val enabled: Boolean = true,
    val categories: List<String> = emptyList(),
    /** Buy-now-pay-later services the store offers, by id: deema, taly, tabby, tamara… */
    val payLater: List<String> = emptyList(),
    /** WEBVIEW only: scroll through the page before reading it, for sites that draw cards only as they come into view. */
    val scroll: Boolean = false,
    /** WEBVIEW only: open the homepage first (sites whose search page errors without the session the homepage sets). */
    val warmUp: Boolean = false,
)

@Serializable
data class Category(val id: String, val nameEn: String, val nameAr: String, val icon: String)

@Serializable
data class RecipeFile(val version: Int, val categories: List<Category> = emptyList(), val stores: List<StoreRecipe>)

/** null = All. */
fun List<StoreRecipe>.inCategory(id: String?): List<StoreRecipe> =
    if (id == null) this else filter { id in it.categories }

/** Store search: matches English or Arabic name, or web address. Blank query = all. */
fun List<StoreRecipe>.matchingName(query: String): List<StoreRecipe> {
    val q = com.ilukezippo.wainah.core.results.normalize(query.trim())
    if (q.isEmpty()) return this
    return filter { s ->
        listOf(s.nameEn, s.nameAr, s.homepage).any { com.ilukezippo.wainah.core.results.normalize(it).contains(q) }
    }
}
