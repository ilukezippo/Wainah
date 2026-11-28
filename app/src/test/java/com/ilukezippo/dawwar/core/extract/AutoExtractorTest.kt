package com.ilukezippo.dawwar.core.extract

import com.ilukezippo.dawwar.core.recipe.Group
import com.ilukezippo.dawwar.core.recipe.Method
import com.ilukezippo.dawwar.core.recipe.StoreRecipe
import com.ilukezippo.dawwar.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AutoExtractorTest {
    private val recipe = StoreRecipe("s", "S", "S", "", "https://shop.com", Group.LOCAL, method = Method.WEBVIEW)
    private fun bd(s: String) = BigDecimal(s)

    // Trimmed from noon.com/kuwait-en search results (currency and amount in separate elements).
    private val noonLike = """
      <html><body><header><a href="/cart"><img src="/logo.svg"></a> Cart KWD 0.000</header>
      <div class="grid">
      ${listOf("391.67" to "464.55", "365.18" to "477.58", "388.60" to "477.58").mapIndexed { i, (p, o) -> """
        <div class="_linkWrapper_1ts6x_1" data-qa="plp-product-box"><a href="/kuwait-en/iphone-17-$i/N7021154${i}V/p/?o=b3">
          <div><img src="https://f.nooncdn.com/s/app/com/noon/images/media-placeholder.svg" alt="placeholder">
            <div><img src="https://f.nooncdn.com/p/pzsku/Z$i/1.jpg?width=800" alt="Apple iPhone 17 Pro Max $i - Image 1" loading="lazy"></div>
            <button><img src="https://f.nooncdn.com/s/app/com/noon/icons/wishlistV2.svg" alt="wishlist"></button></div>
          <div><h2 data-qa="plp-product-box-name" title="Apple iPhone 17 Pro Max 256 GB $i">Apple iPhone 17 Pro Max 256 GB $i</h2>
            <div><div>4.5</div><span>40.0K</span></div>
            <div data-qa="plp-product-box-price"><div><span>KWD</span><strong>$p</strong></div><div><span>$o</span><span>15% Off</span></div></div>
            <div><img alt="noon-express" src="https://f.nooncdn.com/s/app/com/noon/images/fulfilment_express_v3-en.svg"><div>Get it by <b>3 - 4 Dec</b></div></div>
          </div></a></div>""" }.joinToString("")}
      </div></body></html>
    """

    @Test fun noonLikeCards() {
        val out = AutoExtractor.extract(noonLike, "https://www.noon.com/kuwait-en/search/?q=iphone", recipe)
        assertEquals(3, out.size)
        assertEquals("Apple iPhone 17 Pro Max 256 GB 0", out[0].name)
        assertEquals(0, bd("391.67").compareTo(out[0].price))
        assertEquals("https://www.noon.com/kuwait-en/iphone-17-0/N70211540V/p/?o=b3", out[0].url)
        assertEquals("https://f.nooncdn.com/p/pzsku/Z0/1.jpg?width=800", out[0].imageUrl)
    }

    private val shopifyLike = """
      <ul class="grid">
        <li class="grid__item"><div class="card"><a class="card__link" href="/products/ps5-slim">
          <img class="card__img" src="data:image/gif;base64,R0" data-src="//cdn.shopify.com/ps5.jpg"></a>
          <h3 class="card__heading"><a href="/products/ps5-slim">PlayStation 5 Slim</a></h3>
          <div class="price"><s class="price--compare">KD 169.000</s> <span class="price-item">KD 149.900</span></div></div></li>
        <li class="grid__item"><div class="card"><a class="card__link" href="/products/ps5-pro">
          <img class="card__img" src="//cdn.shopify.com/ps5pro.jpg" alt="PS5 Pro"></a>
          <h3 class="card__heading"><a href="/products/ps5-pro">PlayStation 5 Pro</a></h3>
          <span class="badge">Sold out</span>
          <div class="price"><span class="price-item">249.000 د.ك</span></div></div></li>
      </ul>
    """

    @Test fun shopifyLikeCards() {
        val out = AutoExtractor.extract(shopifyLike, "https://gulfstore.com/search?q=ps5", recipe)
        assertEquals(2, out.size)
        assertEquals("PlayStation 5 Slim", out[0].name)
        assertEquals(0, bd("149.900").compareTo(out[0].price))
        assertEquals(0, bd("169.000").compareTo(out[0].oldPrice))
        assertEquals("https://cdn.shopify.com/ps5.jpg", out[0].imageUrl)
        assertEquals("https://gulfstore.com/products/ps5-slim", out[0].url)
        assertEquals(StockStatus.UNKNOWN, out[0].stock)
        assertEquals(StockStatus.OUT_OF_STOCK, out[1].stock)
        assertEquals(0, bd("249.000").compareTo(out[1].price))
    }

    @Test fun splitCurrencyOnSeparateLines() {
        val html = """<div class="list">
          <div class="p"><a href="/p/milk-1"><img src="/m1.png"></a><p class="t">Almarai Milk 1L</p><div class="pr"><span>KWD</span><br><span>0.450</span></div></div>
          <div class="p"><a href="/p/milk-2"><img src="/m2.png"></a><p class="t">KDD Milk 1L</p><div class="pr"><span>KWD</span><br><span>0.400</span></div></div>
        </div>"""
        val out = AutoExtractor.extract(html, "https://www.cityhyper.com/product-search/?q=milk", recipe)
        assertEquals(listOf("Almarai Milk 1L", "KDD Milk 1L"), out.map { it.name })
        assertEquals(0, bd("0.400").compareTo(out[1].price))
    }

    @Test fun htmlExtractorWithoutFieldsUsesAuto() {
        assertEquals(2, HtmlExtractor.extract(shopifyLike, "https://gulfstore.com/search?q=ps5", recipe).size)
    }

    @Test fun noProductsGivesEmpty() {
        assertTrue(AutoExtractor.extract("<html><body><p>No results for xyz</p></body></html>", "https://x.com", recipe).isEmpty())
    }

    @Test fun headerCartTotalIsNotAProduct() {
        val out = AutoExtractor.extract(noonLike, "https://www.noon.com/", recipe)
        assertTrue(out.none { it.url.endsWith("/cart") })
    }

    @Test fun oldPriceNullWhenNoStrike() {
        val out = AutoExtractor.extract(noonLike, "https://www.noon.com/", recipe)
        assertNull(out[0].oldPrice)
    }
}

class JsonExtractorExtrasTest {
    @Test fun linkSuffixAndZeroOldPrice() {
        val r = StoreRecipe("x", "X", "X", "", "https://www.xcite.com", Group.LOCAL, method = Method.API,
            fields = com.ilukezippo.dawwar.core.recipe.FieldMap(items = "hits", name = "name", price = "price", oldPrice = "was",
                link = "slug", linkPrefix = "https://www.xcite.com/", linkSuffix = "/p"))
        val out = JsonExtractor.extract("""{"hits":[{"name":"TV","price":99.9,"was":0,"slug":"lg-tv"},{"name":"TV2","price":50,"was":60,"slug":"tv2"}]}""", r)
        assertEquals("https://www.xcite.com/lg-tv/p", out[0].url)
        assertNull(out[0].oldPrice)
        assertEquals(0, BigDecimal("60").compareTo(out[1].oldPrice))
    }
}
