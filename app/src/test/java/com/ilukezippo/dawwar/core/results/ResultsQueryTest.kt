package com.ilukezippo.dawwar.core.results

import com.ilukezippo.dawwar.core.price.CurrencyConverter
import com.ilukezippo.dawwar.core.recipe.Group
import com.ilukezippo.dawwar.core.recipe.Method
import com.ilukezippo.dawwar.core.recipe.StoreRecipe
import com.ilukezippo.dawwar.core.search.ProductResult
import com.ilukezippo.dawwar.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ResultsQueryTest {
    private val conv = CurrencyConverter(mapOf("USD" to BigDecimal("3.25")))
    private val recipes = mapOf(
        "xcite" to StoreRecipe("xcite", "Xcite", "اكسايت", "", "", Group.LOCAL, method = Method.HTML),
        "noon" to StoreRecipe("noon", "Noon", "نون", "", "", Group.INTERNATIONAL, method = Method.API),
    )
    private fun pr(name: String, price: String?, store: String = "xcite", stock: StockStatus = StockStatus.IN_STOCK,
                   cur: String = "KWD", url: String = name) =
        ProductResult(store, name, price?.let(::BigDecimal), null, cur, null, "https://x/$url", stock)
    private fun ranked(q: String, vararg r: ProductResult) = r.map { rank(q, it, conv) }

    @Test fun priceAscNullsLast() {
        val out = ranked("tv", pr("tv a", null), pr("tv b", "20"), pr("tv c", "10"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC), recipes)
        assertEquals(listOf("tv c", "tv b", "tv a"), out.map { it.result.name })
    }

    @Test fun priceDescNullsLast() {
        val out = ranked("tv", pr("tv a", null), pr("tv b", "20"), pr("tv c", "10"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_DESC), recipes)
        assertEquals(listOf("tv b", "tv c", "tv a"), out.map { it.result.name })
    }

    @Test fun inStockOnlyKeepsUnknownByDefault() {
        val list = ranked("tv", pr("tv a", "1", stock = StockStatus.OUT_OF_STOCK), pr("tv b", "1", stock = StockStatus.UNKNOWN), pr("tv c", "1"))
        assertEquals(listOf("tv b", "tv c"), list.applyQuery(ResultsQuery(inStockOnly = true), recipes).map { it.result.name }.sorted())
        assertEquals(listOf("tv c"), list.applyQuery(ResultsQuery(inStockOnly = true, hideUnknownStock = true), recipes).map { it.result.name })
    }

    @Test fun groupFilter() {
        val list = ranked("tv", pr("tv a", "1"), pr("tv b", "1", store = "noon"))
        assertEquals(listOf("tv b"), list.applyQuery(ResultsQuery(group = Group.INTERNATIONAL), recipes).map { it.result.name })
    }

    @Test fun storeFilter() {
        val list = ranked("tv", pr("tv a", "1"), pr("tv b", "1", store = "noon"))
        assertEquals(listOf("tv a"), list.applyQuery(ResultsQuery(storeIds = setOf("xcite")), recipes).map { it.result.name })
    }

    @Test fun priceRangeUsesConvertedKwd() {
        // 100 USD ≈ 30.769 KWD
        val list = ranked("tv", pr("tv usd", "100", store = "noon", cur = "USD"), pr("tv kwd", "50"))
        val out = list.applyQuery(ResultsQuery(minKwd = BigDecimal("20"), maxKwd = BigDecimal("40")), recipes)
        assertEquals(listOf("tv usd"), out.map { it.result.name })
    }

    @Test fun exactOnly() {
        val list = ranked("iphone 16", pr("iPhone 16 case", "1"), pr("iPhone 15", "1"), pr("Apple iPhone 16 128GB", "1"))
        val out = list.applyQuery(ResultsQuery(exactOnly = true), recipes).map { it.result.name }.sorted()
        assertEquals(listOf("Apple iPhone 16 128GB", "iPhone 16 case"), out)
    }

    @Test fun arabicNormalisationMatches() {
        val r = rank("ايفون", pr("آيفون 16 برو", "1"), conv)
        assertEquals(1.0, r.relevance, 0.0)
    }

    @Test fun relevanceTiesBrokenByLowerPrice() {
        val out = ranked("ps5", pr("PS5 Slim", "150"), pr("PS5 Pro", "120"), pr("Xbox", "50"))
            .applyQuery(ResultsQuery(sort = SortBy.RELEVANCE), recipes)
        assertEquals(listOf("PS5 Pro", "PS5 Slim", "Xbox"), out.map { it.result.name })
    }

    @Test fun duplicatesCollapsed() {
        val out = ranked("tv", pr("tv", "1", url = "same"), pr("tv", "1", url = "same"))
            .applyQuery(ResultsQuery(), recipes)
        assertEquals(1, out.size)
    }

    @Test fun storeSortByName() {
        val out = ranked("tv", pr("tv a", "1"), pr("tv b", "1", store = "noon"))
            .applyQuery(ResultsQuery(sort = SortBy.STORE), recipes)
        assertEquals(listOf("noon", "xcite"), out.map { it.result.storeId })
    }
}
