package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.recipe.FieldMap
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

private fun recipe(method: Method, fields: FieldMap, url: String = "https://shop.com/search?q={query}") =
    StoreRecipe("s", "S", "S", "", "https://shop.com", Group.LOCAL, method = method, searchUrl = url, fields = fields)

class JsonExtractorTest {
    private val body = """
      {"data":{"products":[
        {"title":"iPhone 16 128GB","price":{"final":"289.900"},"images":[{"url":"/img/1.jpg"}],"url":"/p/1","stock":"in_stock"},
        {"title":"iPhone 16 Case","price":{"final":5},"images":[],"url":"https://shop.com/p/2","stock":"out"},
        {"title":"","price":{"final":"1"},"url":"/p/3"}
      ]}}
    """
    private val r = recipe(Method.API, FieldMap(items = "data.products", name = "title", price = "price.final",
        image = "images.0.url", link = "url", inStock = "stock", inStockTrue = listOf("in_stock"),
        linkPrefix = "https://shop.com", imagePrefix = "https://cdn.shop.com"))

    @Test fun readsItemsSkipsBlankNames() {
        val out = JsonExtractor.extract(body, r)
        assertEquals(2, out.size)
        assertEquals("iPhone 16 128GB", out[0].name)
        assertEquals(0, BigDecimal("289.900").compareTo(out[0].price))
        assertEquals("https://shop.com/p/1", out[0].url)
        assertEquals("https://cdn.shop.com/img/1.jpg", out[0].imageUrl)
        assertEquals("https://shop.com/p/2", out[1].url)
        assertNull(out[1].imageUrl)
    }

    @Test fun stockMapping() {
        val out = JsonExtractor.extract(body, r)
        assertEquals(StockStatus.IN_STOCK, out[0].stock)
        assertEquals(StockStatus.OUT_OF_STOCK, out[1].stock)
    }

    @Test fun noStockFieldIsUnknown() {
        val out = JsonExtractor.extract(body, r.copy(fields = r.fields!!.copy(inStock = null)))
        assertEquals(StockStatus.UNKNOWN, out[0].stock)
    }

    @Test fun booleanStock() {
        val b = """{"items":[{"n":"A","p":1,"u":"/a","s":true},{"n":"B","p":1,"u":"/b","s":false}]}"""
        val rr = recipe(Method.API, FieldMap("items", "n", "p", link = "u", inStock = "s", inStockTrue = listOf("true"), linkPrefix = "https://x.com"))
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.OUT_OF_STOCK), JsonExtractor.extract(b, rr).map { it.stock })
    }

    @Test fun rootArray() {
        val b = """[{"n":"A","p":"2.5","u":"https://x.com/a"}]"""
        val rr = recipe(Method.API, FieldMap("", "n", "p", link = "u"))
        assertEquals(1, JsonExtractor.extract(b, rr).size)
    }

    @Test fun wooFeedNamesDecodeHtmlCodes() {
        // WooCommerce's product feed (Lattafa) sends names with HTML codes: "&#8211;" is an en dash.
        val woo = recipe(Method.API, FieldMap(items = "", name = "name", price = "prices.price", link = "permalink"))
        val body = """[{"name":"Badee AL Oud &#8211; Air Freshener &amp; More","prices":{"price":"12"},"permalink":"https://shop.com/p/1"}]"""
        assertEquals("Badee AL Oud \u2013 Air Freshener & More", JsonExtractor.extract(body, woo).single().name)
    }

    @Test fun garbageGivesEmpty() = assertTrue(JsonExtractor.extract("<html>blocked</html>", r).isEmpty())
}

class HtmlExtractorTest {
    private val html = """
      <html><body>
        <div class="card"><a class="t" href="/p/1">iPhone 16</a><span class="pr">KD 289.900</span>
          <span class="old">KD 299.000</span><img class="im" data-src="/i/1.jpg" src="data:image/gif;base64,xx"><b class="st">In Stock</b></div>
        <div class="card"><a class="t" href="https://shop.com/p/2">iPhone 16 Pro</a><span class="pr">KD 399.000</span>
          <img class="im" src="//cdn.shop.com/2.jpg"><b class="st">Sold out</b></div>
        <div class="card"><span class="pr">KD 1</span></div>
      </body></html>
    """
    private val r = recipe(Method.HTML, FieldMap(items = "div.card", name = "a.t", price = ".pr", oldPrice = ".old",
        image = "img.im@src", link = "a.t@href", inStock = ".st", inStockTrue = listOf("in stock")))

    @Test fun readsCardsResolvesUrls() {
        val out = HtmlExtractor.extract(html, "https://shop.com/search?q=x", r)
        assertEquals(2, out.size)
        assertEquals("https://shop.com/p/1", out[0].url)
        assertEquals("https://shop.com/i/1.jpg", out[0].imageUrl)   // lazy data-src preferred over data: placeholder
        assertEquals("https://cdn.shop.com/2.jpg", out[1].imageUrl)
        assertEquals(0, BigDecimal("299.000").compareTo(out[0].oldPrice))
        assertEquals(StockStatus.IN_STOCK, out[0].stock)
        assertEquals(StockStatus.OUT_OF_STOCK, out[1].stock)
    }
}

class SearchUrlTest {
    @Test fun arabicQueryEncoded() {
        val r = recipe(Method.HTML, FieldMap("a", "a", "a", link = "a"))
        assertEquals("https://shop.com/search?q=%D8%A7%D9%8A%D9%81%D9%88%D9%86%2016", r.buildSearchUrl("ايفون 16"))
    }
    @Test fun ampersandEncoded() {
        val r = recipe(Method.HTML, FieldMap("a", "a", "a", link = "a"))
        assertEquals("https://shop.com/search?q=a%26b", r.buildSearchUrl("a&b"))
    }
}
