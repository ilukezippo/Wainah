package com.ilukezippo.wainah.data

import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class PriceWatchTest {
    private val saved = SavedItem("blink", "PS5 Slim", "149.900", "KWD", null, "https://blink.com.kw/products/ps5-slim?variant=1", 1L)
    private fun found(price: String?, stock: StockStatus = StockStatus.IN_STOCK, url: String = "https://www.blink.com.kw/products/ps5-slim/", name: String = "PS5 Slim") =
        ProductResult("blink", name, price?.let(::BigDecimal), null, "KWD", null, url, stock)

    @Test fun findsTheSavedProductByLinkIgnoringWwwQueryAndSlash() {
        assertEquals("139.900", findSaved(saved, listOf(found("99", url = "https://blink.com.kw/products/other"), found("139.900")))?.price?.toPlainString())
    }

    @Test fun fallsBackToTheExactName() {
        assertEquals("120", findSaved(saved, listOf(found("120", url = "https://blink.com.kw/p/123", name = "ps5  slim")))?.price?.toPlainString())
        assertNull(findSaved(saved, listOf(found("120", url = "https://blink.com.kw/p/123", name = "PS5 Slim Digital"))))
    }

    @Test fun lowerPriceIsADrop() {
        val (item, alert) = checkSaved(saved, found("139.900"), now = 5L)
        assertEquals(PriceAlert.Kind.PRICE_DROP, alert?.kind)
        assertEquals("149.900", alert?.was?.toPlainString())
        assertEquals("139.900", item.lastPrice); assertEquals(5L, item.checkedAt)
    }

    @Test fun samePriceOrHigherIsNoAlertButIsRemembered() {
        assertNull(checkSaved(saved, found("149.900"), 2L).second)
        val (item, alert) = checkSaved(saved, found("159.900"), 2L)
        assertNull(alert); assertEquals("159.900", item.lastPrice)
        // the next drop compares with the latest known price, not the saved one
        assertEquals(PriceAlert.Kind.PRICE_DROP, checkSaved(item, found("155"), 3L).second?.kind)
    }

    @Test fun backInStockAlerts() {
        val out = checkSaved(saved, found("149.900", StockStatus.OUT_OF_STOCK), 2L).first
        assertEquals("OUT_OF_STOCK", out.lastStock)
        assertEquals(PriceAlert.Kind.BACK_IN_STOCK, checkSaved(out, found("149.900"), 3L).second?.kind)
    }

    @Test fun notFoundChangesNothingButTheTime() {
        val (item, alert) = checkSaved(saved, null, 9L)
        assertNull(alert); assertEquals(saved.copy(checkedAt = 9L), item)
    }
}
