package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.StockStatus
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

    // Shapes taken from chipsorders.com and sheeel.com search results.
    private val chipsLike = """<div class="grid">${(1..2).joinToString("") { i -> """
      <div class="rounded-xl"><a href="/kw-en/product/uniq-optix-$i"><img src="/img/$i.webp"></a>
        <span>40% off</span><a href="/kw-en/product/uniq-optix-$i"><h3>Uniq Optix Glass for Galaxy Z Fold 8 $i</h3></a>
        <span class="block text-sm text-brand line-through">7.750 KWD</span><span class="text-lg font-extrabold">4.650 KWD</span>
        <button class="rounded-full bg-brand">Add to cart</button><span class="font-medium">Available in 12 branches</span></div>""" }}</div>"""

    private val sheeelLike = """<ol class="UNX-grid-block">${(1..2).joinToString("") { i -> """
      <li class="item product product-item"><span class="discount-percent-item">Save 84%</span><a href="/en/cable-$i.html"><img src="/m/$i.jpg"></a>
        <a href="/en/cable-$i.html">5A Type-C Cable $i by Samsung</a><span class="time">83 h : 9 m</span>
        <span class="UNX-strike-price price">KD6.000</span><span class="product-deal-price price">KD0.990</span><span>Buy now</span></li>""" }}</ol>"""

    @Test fun chipsInStockAndStruckOldPrice() {
        val out = AutoExtractor.extract(chipsLike, "https://chipsorders.com/kw-en/search?q=fold", recipe)
        assertEquals(2, out.size)
        assertEquals(StockStatus.IN_STOCK, out[0].stock)
        assertEquals(0, bd("4.650").compareTo(out[0].price))
        assertEquals(0, bd("7.750").compareTo(out[0].oldPrice))
    }

    @Test fun sheeelBuyNowIsInStock() {
        val out = AutoExtractor.extract(sheeelLike, "https://www.sheeel.com/en/catalogsearch/result/?q=samsung", recipe)
        assertEquals(2, out.size)
        assertEquals(StockStatus.IN_STOCK, out[0].stock)
        assertEquals(0, bd("0.990").compareTo(out[0].price))
        assertEquals(0, bd("6.000").compareTo(out[0].oldPrice))
    }

    @Test fun unavailableIsOutOfStockNotIn() {
        val html = chipsLike.replace("Available in 12 branches", "Unavailable").replace("Add to cart", "Notify me")
        assertEquals(StockStatus.OUT_OF_STOCK, AutoExtractor.extract(html, "https://chipsorders.com/", recipe)[0].stock)
    }

    @Test fun arabicAddToCartIsInStock() {
        val html = chipsLike.replace("Add to cart", "أضف إلى السلة").replace("Available in 12 branches", "")
        assertEquals(StockStatus.IN_STOCK, AutoExtractor.extract(html, "https://chipsorders.com/", recipe)[0].stock)
    }

    @Test fun geekaySaleLabelIsNotTheProductImage() {
        // From geekay.com search results: a transparent "save" label image comes before the product photo.
        val html = """<ol>${(1..2).joinToString("") { i -> """<li class="item product product-item">
          <a href="https://www.geekay.com/kuwait_en/dual-sense-gta-$i"><img src="https://cdn.geekay.com/media/wysiwyg/pc-upload/campaign/save-label-new.png" alt="">
          <img class="product-image-photo" src="https://www.geekay.com/media/catalog/product/cache/x/2/0/$i.jpg" alt="Dual Sense GTA VI Controller $i"></a>
          <a href="https://www.geekay.com/kuwait_en/dual-sense-gta-$i">Dual Sense GTA VI Controller $i</a><span class="price">KD 30.500</span></li>""" }}</ol>"""
        val out = AutoExtractor.extract(html, "https://www.geekay.com/kuwait_en/catalogsearch/result/?q=gta", recipe)
        assertEquals("https://www.geekay.com/media/catalog/product/cache/x/2/0/1.jpg", out[0].imageUrl)
    }

    @Test fun maxIconsAreNotTheProductImage() {
        // From maxfashion.com / centrepointstores.com: "add to list" and "compare" icons (with alt text) come first.
        val html = """<div class="grid">${(1..2).joinToString("") { i -> """<div class="product">
          <a href="/kw/en/buyshirt-$i/p/$i"><img src="https://max.a.bigcontent.io/v1/static/max_v2" alt="add to list">
          <img src="https://lmg.a.bigcontent.io/v1/static/similarItemIcon" alt="compare">
          <img width="100%" loading="lazy" src="https://media.maxfashion.com/i/max/SHIRT$i.jpg?fmt=auto&sm=c" srcset="https://media.maxfashion.com/i/max/SHIRT$i.jpg?w=400 400w"></a>
          <a href="/kw/en/buyshirt-$i/p/$i">Solid Oxford Shirt $i</a><span>KWD 5.000</span></div>""" }}</div>"""
        val out = AutoExtractor.extract(html, "https://www.maxfashion.com/kw/en/search?q=shirt", recipe)
        assertEquals("https://media.maxfashion.com/i/max/SHIRT1.jpg?fmt=auto&sm=c", out[0].imageUrl)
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

    private fun card(i: Int, extra: String, cls: String = "item") = """
      <div class="$cls"><a href="/p/$i"><img src="https://cdn.shop.com/products/$i.jpg"><span class="t">Phone Case Model $i</span>
      <span class="pr">KWD 1.50$i</span></a>$extra</div>"""
    private fun grid(vararg cards: String) = "<html><body><div class=\"grid\">${cards.joinToString("")}</div></body></html>"

    @Test fun bareAddButtonIsInStock() {
        val out = AutoExtractor.extract(grid(card(1, "<button>Add</button>"), card(2, "<button> + </button>")), "https://drops.me/", recipe)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }

    @Test fun iconAddToCartButtonByAttributeIsInStock() {
        val out = AutoExtractor.extract(grid(card(1, """<button class="btn" aria-label="Add to cart"><svg></svg></button>"""),
            card(2, """<a class="product-add-to-cart" href="#"><i></i></a>""")), "https://shop.com/", recipe)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }

    @Test fun wooCommerceOutOfStockClass() {
        val out = AutoExtractor.extract(grid(card(1, "", "product type-product outofstock"), card(2, "", "product type-product instock")),
            "https://shop.com/", recipe)
        assertEquals(listOf(StockStatus.OUT_OF_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }

    @Test fun disabledAddButtonIsOutOfStock() {
        val out = AutoExtractor.extract(grid(card(1, """<button class="add-to-cart" disabled>Add to cart</button>"""),
            card(2, """<button class="add-to-cart">Add to cart</button>""")), "https://shop.com/", recipe)
        assertEquals(listOf(StockStatus.OUT_OF_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }

    @Test fun cardWithoutSignalsStaysUnknownEvenIfNeighbourHasButton() {
        val out = AutoExtractor.extract(grid(card(1, ""), card(2, "<button>Add</button>")), "https://shop.com/", recipe)
        assertEquals(listOf(StockStatus.UNKNOWN, StockStatus.IN_STOCK), out.map { it.stock })
    }

    @Test fun addLabelOnPlainDivIsInStock() {
        val out = AutoExtractor.extract(grid(card(1, """<div class="cta"><div class="x">Add</div></div>"""),
            card(2, """<div class="cta"><span>أضف للسلة</span></div>""")), "https://drops.me/", recipe)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }
    @Test fun dropsRealCardIsInStock() {
        val html = """<html><body><div class="grid"><div class="relative h-full"><a class="block h-full" href="/en-kw/p/KWP24941_EA"><div class="border flex flex-col bg-white rounded-lg"><span class="absolute top-1"><img alt="affiliate" src="https://cdn.drops.me/r?f=images/affiliates/levelup.png&amp;w=36&amp;h=36"></span><button class="inline-flex absolute"><img alt="favourite" src="https://cdn.drops.me/images/icons/favourite-prod.svg"></button><div class="p-1 flex-1 flex flex-col pb-0"><div class="relative w-full aspect-square"><img alt="Backbone One Controller 1" class="object-contain" src="https://cdn.drops.me/r?f=kwt/p/KWP24941_1.png&amp;w=300&amp;h=300"></div><div class=" sm:px-2 "><p class="text-xs">1 pc</p><h3 class="text-label-lg">Backbone One Controller 1 for iPhone</h3><div class="min-h-[28px]"></div><div class="flex justify-between"><span class="text-bg-blue font-semibold" dir="ltr">KWD<!-- --> <!-- -->24.901</span></div></div></div><div class="flex items-center p-0 bg-bg-blue"><button class="inline-flex shadow h-9 px-4 w-full">Add</button></div></div></a></div><div class="relative h-full"><a class="block h-full" href="/en-kw/p/KWP24942_EA"><div class="border flex flex-col bg-white rounded-lg"><span class="absolute top-1"><img alt="affiliate" src="https://cdn.drops.me/r?f=images/affiliates/levelup.png&amp;w=36&amp;h=36"></span><button class="inline-flex absolute"><img alt="favourite" src="https://cdn.drops.me/images/icons/favourite-prod.svg"></button><div class="p-1 flex-1 flex flex-col pb-0"><div class="relative w-full aspect-square"><img alt="Backbone One Controller 2" class="object-contain" src="https://cdn.drops.me/r?f=kwt/p/KWP24942_1.png&amp;w=300&amp;h=300"></div><div class=" sm:px-2 "><p class="text-xs">1 pc</p><h3 class="text-label-lg">Backbone One Controller 2 for iPhone</h3><div class="min-h-[28px]"></div><div class="flex justify-between"><span class="text-bg-blue font-semibold" dir="ltr">KWD<!-- --> <!-- -->24.902</span></div></div></div><div class="flex items-center p-0 bg-bg-blue"><button class="inline-flex shadow h-9 px-4 w-full">Add</button></div></div></a></div></div></body></html>"""
        val out = AutoExtractor.extract(html, "https://drops.me/en-kw/s?q=iphone", recipe)
        assertEquals(2, out.size)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }
    @Test fun addIconClassIsInStockButWishlistIsNot() {
        val out = AutoExtractor.extract(grid(card(1, """<span class="ap-add" aria-hidden="true"><svg></svg></span>"""),
            card(2, """<span class="add-to-wishlist"><svg></svg></span>""")), "https://kw.sanamstore.net/", recipe)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.UNKNOWN), out.map { it.stock })
    }
    @Test fun cityHyperRealCardIsInStock() {
        val html = """<html><body><div class="grid"><div class="pbox" data-testid="product-box" data-pid="67321"><div class="relative w-full"><a class="block w-full h-max" href="/home-living/cable-1/"><div class="relative w-full block"><img alt="Earldom Cable 1" src="https://ed0f1e.cdn.akinoncloud.com/products/c1_size384x384.png"></div></a><div class="x"></div><div class="y"><button data-testid="product-item-add-to-cart" class="b"><i class="flex pz-icon-plus"></i></button></div><button type="button" class="f" data-testid="favourites-icon"><i class="flex pz-icon-heart"></i></button></div><div class="t"><div class="min-h-10 w-full"><a class="n" href="/home-living/cable-1/">Earldom Nylon Cable 1 iPhone 30W</a></div><div class="p"><div class="q"><span class="r" data-testid="price">1.251</span><span class="s"> KWD</span></div><div class="flex"></div></div></div></div><div class="pbox" data-testid="product-box" data-pid="67322"><div class="relative w-full"><a class="block w-full h-max" href="/home-living/cable-2/"><div class="relative w-full block"><img alt="Earldom Cable 2" src="https://ed0f1e.cdn.akinoncloud.com/products/c2_size384x384.png"></div></a><div class="x"></div><div class="y"><button data-testid="product-item-add-to-cart" class="b"><i class="flex pz-icon-plus"></i></button></div><button type="button" class="f" data-testid="favourites-icon"><i class="flex pz-icon-heart"></i></button></div><div class="t"><div class="min-h-10 w-full"><a class="n" href="/home-living/cable-2/">Earldom Nylon Cable 2 iPhone 30W</a></div><div class="p"><div class="q"><span class="r" data-testid="price">1.252</span><span class="s"> KWD</span></div><div class="flex"></div></div></div></div></div></body></html>"""
        val out = AutoExtractor.extract(html, "https://www.cityhyper.com/product-search/?q=iphone", recipe)
        assertEquals(2, out.size)
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.IN_STOCK), out.map { it.stock })
    }
    @Test fun headingRepeatingTitleInSpanIsNotDoubled() {
        // Deal at City: <h2>Name<span>Name</span></h2>
        val c = { i: Int -> """<div class="c"><a href="/en/products/v$i"><img src="/i$i.png"><h2 class="t">Xiaomi Diffuser Refill $i<span class="s">Xiaomi Diffuser Refill $i</span></h2><p>3.90$i KD</p></a></div>""" }
        val out = AutoExtractor.extract("<html><body><div class=\"g\">${c(1)}${c(2)}</div></body></html>", "https://dealatcity.com/en/products", recipe)
        assertEquals(listOf("Xiaomi Diffuser Refill 1", "Xiaomi Diffuser Refill 2"), out.map { it.name })
    }
    @Test fun shopifyCollectionProductLinksStillCount() {
        val c = { i: Int -> """<div class="card"><a href="/collections/all/products/fan-$i"><img src="/f$i.jpg"><h3>Desk Fan $i</h3></a><span>KD 5.00$i</span></div>""" }
        val out = AutoExtractor.extract("<html><body><div class=\"grid\">${c(1)}${c(2)}</div></body></html>", "https://tbarkstore.com/search?q=fan", recipe)
        assertEquals(listOf("https://tbarkstore.com/collections/all/products/fan-1", "https://tbarkstore.com/collections/all/products/fan-2"), out.map { it.url })
    }

    @Test fun unionElectronicsSpacedDinarAndPriceNextToOldPrice() {
        // Union Electronics (Salesforce): "11.500 د ك" written beside the crossed-out "15 د ك" in the same <p>.
        val tile = { id: String, price: String -> """<a class="chakra-link" data-testid="sf-product-tile-$id" href="/kw/ar/product/$id"><div class="product product-tile">
            <figure><picture><img alt="Fan $id" src="https://bmcg.example/$id.jpg"></picture></figure>
            <div class="pdp-link"><span>FAKIR</span><span>فاكير $id</span></div>
            <p class="chakra-text product-price" aria-label="price">$price</p></div></a>""" }
        val html = "<html><body><div class=\"grid\">" + tile("SAP00000074", "<s class=\"line-through\">15 د ك</s>11.500 د ك") +
            tile("SAP00000125", "48 د ك") + "</div></body></html>"
        val out = AutoExtractor.extract(html, "https://www.unionelectronics.store/kw/ar/search?q=fan", recipe)
        assertEquals(listOf("11.500", "48"), out.map { it.price?.stripTrailingZeros()?.toPlainString()?.let { p -> if (p == "11.5") "11.500" else p } })
        assertEquals("15", out[0].oldPrice?.stripTrailingZeros()?.toPlainString())
        assertEquals("https://www.unionelectronics.store/kw/ar/product/SAP00000074", out[0].url)
    }

    @Test fun categoryLinksBeforeTheProductLinkAreSkipped() {
        // PC Kuwait (WooCommerce/Electro): each card starts with "View All, Accessories…" category tags.
        val c = { i: Int -> """<li class="product type-product instock"><div class="product-outer"><span class="loop-product-categories">
            <a href="https://pckuwait.com/product-category/view-all/" rel="tag">View All</a>, <a href="https://pckuwait.com/product-category/deema/" rel="tag">Deema</a></span>
            <a href="https://pckuwait.com/product/thermaltake-n00$i/" class="woocommerce-LoopProduct-link"><h2 class="woocommerce-loop-product__title">Thermaltake N00$i Laptop Cooler</h2>
            <img src="https://pckuwait.com/wp-content/uploads/n00$i.webp"></a>
            <span class="price"><bdi><span class="woocommerce-Price-currencySymbol">KD</span>&nbsp;1$i.000</bdi></span>
            <a href="/?s=laptop+fan&add-to-cart=64091$i" class="button add_to_cart_button">Add to cart</a></div></li>""" }
        val out = AutoExtractor.extract("<html><body><ul class=\"products\">${c(1)}${c(2)}</ul></body></html>", "https://pckuwait.com/?s=laptop+fan", recipe)
        assertEquals(listOf("https://pckuwait.com/product/thermaltake-n001/", "https://pckuwait.com/product/thermaltake-n002/"), out.map { it.url })
    }

    @Test fun arabicWordsContainingDalKafAreNotPrices() {
        // "عندك" / "دكان" contain د+ك but are words, not the dinar sign.
        val tile = { id: String, extra: String -> """<a href="/p/$id"><img src="https://x.example/$id.jpg"><h3>Item $id</h3><p>$extra</p><span>5 KD</span></a>""" }
        val html = "<html><body>" + tile("a", "عندك 3 ألوان") + tile("b", "4 دكاكين") + "</body></html>"
        val out = AutoExtractor.extract(html, "https://x.example/search?q=item", recipe)
        assertEquals(listOf("5", "5"), out.map { it.price?.stripTrailingZeros()?.toPlainString() })
    }

    @Test fun dinarSignWithDotOrSpace() {
        listOf("7 د.ك", "7 د ك", "7 د. ك", "د.ك 7").forEach { label ->
            val html = """<html><body><a href="/p/1"><img src="https://x.example/1.jpg"><h3>Thing</h3><span>$label</span></a><a href="/p/2"><img src="https://x.example/2.jpg"><h3>Other</h3><span>$label</span></a></body></html>"""
            val out = AutoExtractor.extract(html, "https://x.example/search?q=t", recipe)
            assertEquals(label, "7", out.firstOrNull()?.price?.stripTrailingZeros()?.toPlainString())
        }
    }

    @Test fun jarirSkipsYouSavedAndKeepsPhotoUrlWithCommas() {
        // Jarir (2026-12-05): "You saved KD 1.400" comes before the price; photo URLs contain commas.
        val photo = "https://www.jarir.com/cdn-cgi/image/fit=contain,width=380,height=380,quality=85,metadata=none,format=auto/https://ak-asset.jarir.com/1/d/c/8/x_658045.jpg"
        val tile = { id: String, saved: String, now: String, old: String -> """<a href="/kw-en/anker-zolo-$id.html" class="product-tile__link">
            <div class="product-tile__image"><img src="$photo" alt="Anker Zolo Power Bank 10K" class="image image--contain"></div>
            <div class="product-name__main">Anker Zolo Power Bank 10K $id</div>
            <div class="j-price-box j-price-box--saved"><div class="j-price-box__label">You saved<span class="j-price-box__saved"><div class="price"><span class="price_alignment"><span class="price__currency">KD</span> $saved</span></div></span></div>
            <div class="j-price-box__row"><span class="j-price-box__current"><div class="price"><span class="price_alignment"><span class="price__currency">KD</span> $now</span></div></span>
            <span class="j-price-box__old"><div class="price"><span class="price_alignment"><span class="price__currency">KD</span> $old</span></div></span></div></div>
            <img src="https://www.jarir.com/brands/anker.png" alt="Anker" class="image"></a>""" }
        val html = "<html><body>" + tile("658045", "1.400", "6.300", "7.700") + tile("647449", "1.000", "9.990", "10.990") + "</body></html>"
        val out = AutoExtractor.extract(html, "https://www.jarir.com/kw-en/catalogsearch/result?search=anker", recipe)
        assertEquals(listOf("6.3", "9.99"), out.map { it.price?.stripTrailingZeros()?.toPlainString() })
        assertEquals(listOf("7.7", "10.99"), out.map { it.oldPrice?.stripTrailingZeros()?.toPlainString() })
        assertEquals(photo, out[0].imageUrl)
    }


    @Test fun mobicrownSaleBadgeWithMinusIsNotThePrice() {
        // MobiCrown (OSOSS, 2026-12-07): a "-1.000 د.ك" sale badge comes before the price.
        val tile = { slug: String, badge: String, now: String -> """<div class="new-product-box-small"><a href="/products/$slug"><img src="https://cdn.ososs.com/$slug.jpg">
            <span class="product-badge product-badge--sale"><span class="product-badge__label">$badge</span></span></a>
            <a href="/products/$slug"><h3 class="product-name">شاحن $slug</h3></a>
            <div class="p-0 d-flex"><span class="product-price">$now</span><span class="product-currency">د.ك</span></div></div>""" }
        val html = "<html><body><div class=\"grid\">" + tile("car-38w", "-1.000 د.ك", "2.000") + tile("samsung-45w", "−4.000 د.ك", "9.000") +
            tile("fitbit", "", "4.950") + "</div></body></html>"
        val out = AutoExtractor.extract(html, "https://mobicrownkw.com/search?q=charger", recipe)
        assertEquals(listOf("2", "9", "4.95"), out.map { it.price?.stripTrailingZeros()?.toPlainString() })
    }


    @Test fun snoonuSpaceInsteadOfDecimalPoint() {
        // Snoonu (2026-12-07): "35 000 KWD" is 35.000 KD (AirPods 4), "4 500 KWD" is 4.500; "0.99 KWD" also appears.
        val tile = { slug: String, price: String -> """<a href="/product/$slug/6afb07"><img src="https://cdn.snoonu.com/$slug.jpg">
            <div class="info"><h5>$price</h5><p>Apple $slug</p></div></a>""" }
        val html = "<html><body><div>" + tile("airpods-4", "35 000 KWD") + tile("airpods-max-2", "150 000 KWD") +
            tile("case", "4 500 KWD") + tile("charger", "0.99 KWD") + "</div></body></html>"
        val out = AutoExtractor.extract(html, "https://kwt.snoonu.com/search?q=airpods", recipe)
        assertEquals(listOf("35", "150", "4.5", "0.99"), out.map { it.price?.stripTrailingZeros()?.toPlainString() })
    }


    @Test fun jarirBrandLogoAndNewArrivalBadgeAreNeverTheProductPhoto() {
        // Jarir (2026-12-07): each card has the photo, a "New Arrival" badge and the brand logo (alt "Anker").
        // On a phone the photo may not be drawn yet; then show no picture rather than the logo or the badge.
        val photo = "https://www.jarir.com/cdn-cgi/image/fit=contain,width=380/https://ak-asset.jarir.com/akeneo-prod/asset/saas/693074.jpg"
        val tile = { id: String, drawn: Boolean -> """<div class="product-tile"><a href="/kw-en/anker-$id.html" class="product-tile__link"></a>
            <div class="product-tile__image"><img src="https://www.jarir.com/media/NewArrivals_EN.png" alt="New Arrival">
            <div class="lazyload-wrapper">${if (drawn) "<img src=\"$photo\" alt=\"Anker Zolo 10000 mAh $id\">" else ""}</div></div>
            <div class="product-name__main">Anker Zolo 10000 mAh $id</div>
            <span class="j-price-box__current"><span class="price__currency">KD</span> 6.300</span>
            <img src="https://www.jarir.com/brands/f47029d1_anker.png" alt="Anker" class="image"></div>""" }
        val html = "<html><body>" + tile("1", true) + tile("2", false) + "</body></html>"
        val out = AutoExtractor.extract(html, "https://www.jarir.com/kw-en/catalogsearch/result?search=anker", recipe)
        assertEquals(listOf(photo, null), out.map { it.imageUrl })
    }


    private val NBSP = "\u00A0"

    @Test fun odooPagesWithRegularInASectionClass() {
        // WiFi Games (Odoo, 2026-12-07): "<span class=oe_currency_value>195.000</span>&nbsp;KD" — a non-breaking space.
        val tile = { slug: String, p: String -> """<div class="oe_product"><a href="/shop/$slug"><img src="/web/image/$slug.jpg"></a>
            <h6><a href="/shop/$slug">PlayStation $slug</a></h6>
            <span class="wifi-games-product-price-from">From</span><span class="mb-0"><span class="oe_currency_value">$p</span>${NBSP}KD</span></div>""" }
        // The whole grid sits in <section class="o_wsale_products_opt_name_color_regular">: "regular" there is a display
        // option, not an old (regular) price.
        val html = "<html><body><section class=\"o_wsale_products_opt_name_color_regular\"><div class=\"grid\">" +
            tile("ps5-slim-3921", "195.000") + tile("pulse-elite-5016", "45.000") + "</div></section></body></html>"
        val out = AutoExtractor.extract(html, "https://www.wifi-games-kw.com/shop?search=ps5", recipe)
        assertEquals(listOf("195", "45"), out.map { it.price?.stripTrailingZeros()?.toPlainString() })
    }

    /** Stardust (WooCommerce, Woodmart theme), card copied from the live page on 7 Dec: the photo is a plain lazy img. */
    @Test fun stardustPhotoIsRead() {
        val html = """<html><body><div class="products"><div class="wd-product wd-with-labels product-grid-item product type-product instock sale" data-id="14412"> <div class="product-wrapper"> <div class="product-element-top wd-quick-shop"> <a href="https://stardustperfume.com/product/9-pm-night-out/" class="product-image-link" aria-label="9 PM Night Out"> <div class="wd-product-grid-slider wd-fill"> <div class="wd-product-grid-slide" data-image-url="https://stardustperfume.com/wp-content/uploads/2026/02/9-pm-night-out-400x457.webp" data-image-id="0"></div> </div> <div class="product-labels labels-rounded-sm"><span class="onsale product-label">-23%</span><span class="featured product-label">Hot</span></div><img loading="lazy" width="400" height="457" src="https://stardustperfume.com/wp-content/uploads/2026/02/9-pm-night-out-400x457.webp" class="attachment-400x457 size-400x457" alt="9 PM Night Out by Afnan" decoding="async"> </a> </div> <div class="product-element-bottom"> <div class="wd-product-header"> <h3 class="wd-entities-title"><a href="https://stardustperfume.com/product/9-pm-night-out/">9 PM Night Out</a></h3> </div> <div class="wd-product-brands-links"><a href="https://stardustperfume.com/brand/afnan/">Afnan Perfumes</a></div> <div class="wrap-price"> <span class="price"><div class="custom-price"><div class="woocommerce-Price-amount amount">KWD 13.00</div><div class="regular-price"><del>KWD 16.88</del> (23% off)</div></div></span> </div> <div class="wd-product-footer"> <div class="wd-add-btn wd-add-btn-replace"> <a href="/?add-to-cart=14412" class="button add_to_cart_button"><span>Add to cart</span></a> </div> </div> </div> </div> </div><div class="wd-product wd-with-labels product-grid-item product type-product instock sale" data-id="14413"> <div class="product-wrapper"> <div class="product-element-top wd-quick-shop"> <a href="https://stardustperfume.com/product/9-pm-rebel/" class="product-image-link" aria-label="9 PM Rebel"> <div class="wd-product-grid-slider wd-fill"> <div class="wd-product-grid-slide" data-image-url="https://stardustperfume.com/wp-content/uploads/2026/02/9-pm-rebel-400x457.webp" data-image-id="0"></div> </div> <div class="product-labels labels-rounded-sm"><span class="onsale product-label">-23%</span><span class="featured product-label">Hot</span></div><img loading="lazy" width="400" height="457" src="https://stardustperfume.com/wp-content/uploads/2026/02/9-pm-rebel-400x457.webp" class="attachment-400x457 size-400x457" alt="9 PM Rebel by Afnan" decoding="async"> </a> </div> <div class="product-element-bottom"> <div class="wd-product-header"> <h3 class="wd-entities-title"><a href="https://stardustperfume.com/product/9-pm-rebel/">9 PM Rebel</a></h3> </div> <div class="wd-product-brands-links"><a href="https://stardustperfume.com/brand/afnan/">Afnan Perfumes</a></div> <div class="wrap-price"> <span class="price"><div class="custom-price"><div class="woocommerce-Price-amount amount">KWD 13.00</div><div class="regular-price"><del>KWD 16.88</del> (23% off)</div></div></span> </div> <div class="wd-product-footer"> <div class="wd-add-btn wd-add-btn-replace"> <a href="/?add-to-cart=14413" class="button add_to_cart_button"><span>Add to cart</span></a> </div> </div> </div> </div> </div></div></body></html>"""
        val out = AutoExtractor.extract(html, "https://stardustperfume.com/?s=night+out&post_type=product", recipe)
        val p = out.first { it.name == "9 PM Night Out" }
        assertEquals(0, bd("13.000").compareTo(p.price))
        assertEquals("https://stardustperfume.com/wp-content/uploads/2026/02/9-pm-night-out-400x457.webp", p.imageUrl)
    }
}

class JsonExtractorExtrasTest {
    @Test fun priceAlternativesTakeTheFirstPositiveValue() {
        // Easy Orders (Kashkha): sale_price is 0 when there is no sale.
        val r = StoreRecipe("kk", "K", "K", "", "https://www.kashkhakuwait.com/", Group.LOCAL, method = Method.API,
            fields = com.ilukezippo.wainah.core.recipe.FieldMap(items = "", name = "name", price = "sale_price|price", oldPrice = "price",
                link = "slug", linkPrefix = "https://www.kashkhakuwait.com/products/", image = "thumb"))
        val body = """[{"name":"Smart Bracelet","price":22.99,"sale_price":17.99,"slug":"Smartbracelet","thumb":"https://files.easy-orders.net/1.jpg"},
            {"name":"Coffee Rack","price":10.5,"sale_price":0,"slug":"rack","thumb":"https://files.easy-orders.net/2.jpg"}]"""
        val out = JsonExtractor.extract(body, r)
        assertEquals(listOf("17.99", "10.5"), out.map { it.price?.toPlainString() })
        assertEquals(listOf("22.99", null), out.map { it.oldPrice?.toPlainString() })
        assertEquals("https://www.kashkhakuwait.com/products/Smartbracelet", out[0].url)
    }
    @Test fun quantityAboveZeroMeansInStock() {
        // And More: {"quantity": 15} / {"quantity": 0}
        val r = StoreRecipe("am", "A", "A", "", "https://andmoree.com/", Group.LOCAL, method = Method.API,
            fields = com.ilukezippo.wainah.core.recipe.FieldMap(items = "results", name = "name", price = "regular_price",
                link = "url", inStock = "quantity", inStockTrue = listOf(">0")))
        val body = """{"results":[{"name":"Oud A","regular_price":12,"url":"https://andmoree.com/a","quantity":15},
            {"name":"Oud B","regular_price":9,"url":"https://andmoree.com/b","quantity":0},
            {"name":"Oud C","regular_price":9,"url":"https://andmoree.com/c","quantity":-2}]}"""
        assertEquals(listOf(StockStatus.IN_STOCK, StockStatus.OUT_OF_STOCK, StockStatus.OUT_OF_STOCK),
            JsonExtractor.extract(body, r).map { it.stock })
    }
    @Test fun wooCommerceMinorUnits() {
        // Shape from souq-kw.com /wp-json/wc/store/v1/products (prices in thousandths of a KD).
        val r = StoreRecipe("souq", "S", "S", "", "https://souq-kw.com/", Group.LOCAL, method = Method.API,
            fields = com.ilukezippo.wainah.core.recipe.FieldMap(items = "", name = "name", price = "prices.price",
                oldPrice = "prices.regular_price", image = "images.0.src", link = "permalink",
                inStock = "is_in_stock", inStockTrue = listOf("true"), priceScale = 3))
        val body = """[{"name":"رف تخزين","permalink":"https://souq-kw.com/product/x/","prices":{"price":"3999","regular_price":"6000"},
            "images":[{"src":"https://souq-kw.com/a.webp"}],"is_in_stock":true}]"""
        val out = JsonExtractor.extract(body, r).single()
        assertEquals(0, BigDecimal("3.999").compareTo(out.price))
        assertEquals(0, BigDecimal("6.000").compareTo(out.oldPrice))
        assertEquals(StockStatus.IN_STOCK, out.stock)
    }

    @Test fun linkSuffixAndZeroOldPrice() {
        val r = StoreRecipe("x", "X", "X", "", "https://www.xcite.com", Group.LOCAL, method = Method.API,
            fields = com.ilukezippo.wainah.core.recipe.FieldMap(items = "hits", name = "name", price = "price", oldPrice = "was",
                link = "slug", linkPrefix = "https://www.xcite.com/", linkSuffix = "/p"))
        val out = JsonExtractor.extract("""{"hits":[{"name":"TV","price":99.9,"was":0,"slug":"lg-tv"},{"name":"TV2","price":50,"was":60,"slug":"tv2"}]}""", r)
        assertEquals("https://www.xcite.com/lg-tv/p", out[0].url)
        assertNull(out[0].oldPrice)
        assertEquals(0, BigDecimal("60").compareTo(out[1].oldPrice))
    }

}

/** Kash5a (7 Dec): the search page's "Most popular" side box repeated the product with "?…" on its link. */
class SameProductTwiceTest {
    private fun r(url: String, stock: com.ilukezippo.wainah.core.search.StockStatus, name: String = "Afnan 9 PM Night Out Extrait De Parfum 100ML", price: String = "10.900") =
        com.ilukezippo.wainah.core.search.ProductResult("kash5a", name, java.math.BigDecimal(price), java.math.BigDecimal("12.000"), "KWD", null, url, stock)

    @Test fun sameLinkNameAndPriceIsOneResultKeepingTheOneWithStock() {
        val out = AutoExtractor.dedupe(listOf(
            r("https://kash5astore.com/en/directdetails/5772/afnan-9-pm?ref=popular", com.ilukezippo.wainah.core.search.StockStatus.UNKNOWN),
            r("https://kash5astore.com/en/directdetails/5772/afnan-9-pm", com.ilukezippo.wainah.core.search.StockStatus.IN_STOCK)))
        assertEquals(1, out.size)
        assertEquals("https://kash5astore.com/en/directdetails/5772/afnan-9-pm", out.single().url)
        assertEquals(com.ilukezippo.wainah.core.search.StockStatus.IN_STOCK, out.single().stock)
    }

    @Test fun differentProductsBehindOneAddressStaySeparate() {
        // e.g. product.php?id=1 and ?id=2 are different products: different names keep both.
        val out = AutoExtractor.dedupe(listOf(
            r("https://shop.com/product.php?id=1", com.ilukezippo.wainah.core.search.StockStatus.IN_STOCK, name = "Rice 1kg", price = "1.000"),
            r("https://shop.com/product.php?id=2", com.ilukezippo.wainah.core.search.StockStatus.IN_STOCK, name = "Rice 5kg", price = "4.000")))
        assertEquals(2, out.size)
    }
}
