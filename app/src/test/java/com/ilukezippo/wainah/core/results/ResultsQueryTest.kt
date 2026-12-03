package com.ilukezippo.wainah.core.results

import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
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
        assertEquals(listOf("PS5 Pro", "PS5 Slim"), out.map { it.result.name })
    }

    @Test fun duplicatesCollapsed() {
        val out = ranked("tv", pr("tv", "1", url = "same"), pr("tv", "1", url = "same"))
            .applyQuery(ResultsQuery(), recipes)
        assertEquals(1, out.size)
    }

    @Test fun priceSortDropsWeakMatches() {
        // From a real search: City Hypermarket returns unrelated groceries; other stores return older phones' protectors.
        val q = "z fold 8 screen protector"
        val out = ranked(q,
            pr("KFM Sesame Burger Buns 8pcs", "0.220"),
            pr("Hoda Screen Protector for Samsung Galaxy SIII", "0.250"),
            pr("Screen Protector for Samsung Galaxy Z Fold 8 Ultra", "1.690"),
            pr("Amayra Glass Screen Protector for Galaxy Z Fold8", "1.610"),
        ).applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC), recipes)
        assertEquals(listOf("Amayra Glass Screen Protector for Galaxy Z Fold8", "Screen Protector for Samsung Galaxy Z Fold 8 Ultra"),
            out.map { it.result.name })
    }

    @Test fun priceSortKeepsEverythingWhenNothingMatchesWell() {
        // e.g. English query against Arabic-only product names: don't empty the list.
        val out = ranked("fridge", pr("ثلاجة سامسونج", "100"), pr("ثلاجة ال جي", "90"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC), recipes)
        assertEquals(2, out.size)
    }

    @Test fun bestMatchAlsoDropsWeakMatches() {
        val out = ranked("z fold 8 screen protector", pr("KFM Sesame Burger Buns", "0.2"),
            pr("Hoda Screen Protector for Galaxy SIII", "0.25"), pr("Z Fold 8 Screen Protector", "2"))
            .applyQuery(ResultsQuery(sort = SortBy.RELEVANCE), recipes)
        assertEquals(listOf("Z Fold 8 Screen Protector"), out.map { it.result.name })
    }

    @Test fun arabicQueryKeepsEnglishNamedResults() {
        // ايفون matches Arabic names; Xcite/Blink name everything in English and must not disappear.
        val out = ranked("ايفون", pr("ايفون 17 برو", "300"), pr("Apple iPhone 17 Pro", "290", store = "noon"),
            pr("كفر ايفون", "2"), pr("حليب نيدو", "3"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC), recipes)
        assertEquals(listOf("كفر ايفون", "Apple iPhone 17 Pro", "ايفون 17 برو"), out.map { it.result.name })
    }

    @Test fun englishQueryKeepsArabicNamedResultsButBestMatchesFirst() {
        val out = ranked("fridge", pr("Samsung Fridge 500L", "200"), pr("ثلاجة ال جي", "90"), pr("Burger Buns", "1"))
            .applyQuery(ResultsQuery(sort = SortBy.RELEVANCE), recipes)
        assertEquals(listOf("Samsung Fridge 500L", "ثلاجة ال جي"), out.map { it.result.name })
    }

    @Test fun arabicDigitsMatchWesternDigits() {
        assertEquals("ايفون 17", normalize("ايفون ١٧"))
        assertEquals(listOf("ايفون", "17"), tokens("ايفون ۱۷"))
    }

    @Test fun hideAccessoriesDropsCasesCablesAndProtectors() {
        val out = ranked("iphone 17", pr("Apple iPhone 17 256GB", "300"), pr("iPhone 17 Silicone Case", "9"),
            pr("كفر ايفون 17", "3"), pr("USB-C to Lightning Cable for iPhone", "4"), pr("iPhone 17 Screen Protector Glass", "2"),
            pr("لاصقة حماية ايفون 17", "1"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC, hideAccessories = true), recipes)
        assertEquals(listOf("Apple iPhone 17 256GB"), out.map { it.result.name })
    }

    @Test fun hideAccessoriesKeepsThemWhenYouSearchForOne() {
        val out = ranked("iphone 17 case", pr("iPhone 17 Silicone Case", "9"), pr("Apple iPhone 17 256GB", "300"))
            .applyQuery(ResultsQuery(sort = SortBy.PRICE_ASC, hideAccessories = true), recipes)
        assertEquals(listOf("iPhone 17 Silicone Case", "Apple iPhone 17 256GB"), out.map { it.result.name })
        val ar = ranked("شاحن", pr("شاحن انكر 20 واط", "4")).applyQuery(ResultsQuery(hideAccessories = true), recipes)
        assertEquals(1, ar.size)
    }

    @Test fun storeSortByName() {
        val out = ranked("tv", pr("tv a", "1"), pr("tv b", "1", store = "noon"))
            .applyQuery(ResultsQuery(sort = SortBy.STORE), recipes)
        assertEquals(listOf("noon", "xcite"), out.map { it.result.storeId })
    }

    @Test fun payLaterKeepsOnlyStoresOfferingAnyPickedProvider() {
        val r = recipes + mapOf(
            "levelup" to StoreRecipe("levelup", "Level Up", "", "", "", Group.LOCAL, method = Method.API, payLater = listOf("deema", "taly")),
            "wibi" to StoreRecipe("wibi", "WiBi", "", "", "", Group.LOCAL, method = Method.HTML, payLater = listOf("tabby")),
        )
        val all = ranked("ssd", pr("ssd a", "1", "levelup"), pr("ssd b", "2", "wibi"), pr("ssd c", "3", "xcite"))
        assertEquals(listOf("ssd a"), all.applyQuery(ResultsQuery(payLater = setOf("taly")), r).map { it.result.name })
        assertEquals(listOf("ssd a", "ssd b"), all.applyQuery(ResultsQuery(payLater = setOf("deema", "tabby")), r).map { it.result.name })
        assertEquals(3, all.applyQuery(ResultsQuery(), r).size)
    }
}
