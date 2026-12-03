package com.ilukezippo.wainah.core.results

import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class GroupingTest {
    private fun r(store: String, name: String, price: String) =
        rank("iphone 17", ProductResult(store, name, BigDecimal(price), null, "KWD", null, "https://$store/${name.hashCode()}", StockStatus.IN_STOCK), CurrencyConverter.KWD_ONLY)

    @Test fun sameProductDifferentWordingIsOneProduct() {
        assertTrue(sameProduct("Apple iPhone 17 Pro 256GB Silver", "iPhone 17 Pro 256 GB - Silver"))
        assertTrue(sameProduct("Sony PlayStation 5 Slim Console", "PlayStation 5 Slim Console - Sony"))
    }

    @Test fun differentCapacityModelOrVariantIsNot() {
        assertFalse(sameProduct("iPhone 17 Pro 256GB Silver", "iPhone 17 Pro 512GB Silver"))
        assertFalse(sameProduct("iPhone 17 256GB", "iPhone 17 Pro 256GB"))
        assertFalse(sameProduct("iPhone 16 Pro 256GB", "iPhone 17 Pro 256GB"))
        assertFalse(sameProduct("Galaxy S25 Ultra 512GB", "Galaxy S25 512GB"))
    }

    @Test fun groupsKeepListOrderAndPutCheapestFirst() {
        val list = listOf(r("xcite", "Apple iPhone 17 Pro 256GB Silver", "330"), r("eureka", "iPhone 17 Pro Max 256GB", "380"),
            r("blink", "iPhone 17 Pro 256 GB - Silver", "319"), r("be3ah", "iPhone 17 Pro 256GB Silver (Apple)", "325"))
        val g = groupResults(list)
        assertEquals(2, g.size)
        assertEquals(listOf("blink", "be3ah", "xcite"), g[0].items.map { it.result.storeId })
        assertEquals(listOf("eureka"), g[1].items.map { it.result.storeId })
    }
}
