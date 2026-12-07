package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.RecipeRepository
import com.ilukezippo.wainah.core.search.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.math.BigDecimal

/** Store data feeds checked in Chrome on 7 Dec; sample bodies keep the shape of the real responses. */
class NewFeedsTest {
    private val stores = RecipeRepository.parse(
        (File("src/main/assets/stores.json").takeIf { it.exists() } ?: File("app/src/main/assets/stores.json")).readText())!!
        .stores.associateBy { it.id }

    private fun one(id: String, body: String) = JsonExtractor.extract(body, stores.getValue(id).also { assertEquals(Method.API, it.method) }).single()

    @Test fun cityHyperUnbxd() {
        val p = one("cityhyper", """{"response":{"products":[{"title":"Almarai Fresh Cow Full Fat Milk 2L","price":"1.76","sellingPrice":"1.295",
            "imageUrl":"https://ed0f1e.cdn.akinoncloud.com/products/a.jpg","productUrl":"https://www.cityhyper.com/grocery/almarai-milk",
            "storeAvailability_093":"in stock"}]}}""")
        assertEquals(BigDecimal("1.295"), p.price); assertEquals(BigDecimal("1.76"), p.oldPrice)
        assertEquals("https://www.cityhyper.com/grocery/almarai-milk", p.url); assertEquals(StockStatus.IN_STOCK, p.stock)
    }

    @Test fun sheeelUnbxd() {
        val p = one("sheeel", """{"response":{"products":[{"title":"DualSense Wireless Controller for PS5 by Sony","price":"21.9","originalPrice":"29.9",
            "imageUrl":"https://cdn.sheeel.com/catalog/product/f/t/x.jpg","urlKey":"dualsense-wireless-controller-for-ps5-by-sony","availabilityText":"true"}]}}""")
        assertEquals(BigDecimal("21.9"), p.price); assertEquals(BigDecimal("29.9"), p.oldPrice)
        assertEquals("https://www.sheeel.com/en/dualsense-wireless-controller-for-ps5-by-sony.html", p.url)
    }

    @Test fun bestOcc() {
        val p = one("best", """{"products":[{"code":"PS5-VR2PC-ADAPTER","name":"PlayStation VR2 PC Adapter","price":{"currencyIso":"KWD","value":20.9},
            "images":[{"url":"/medias/300Wx300H-PS5-VR2PC-ADAPTER.jpg?context=x"}],"stock":{"stockLevelStatus":"outOfStock"}}]}""")
        assertEquals(BigDecimal("20.9"), p.price)
        assertEquals("https://best.com.kw/en/product/PS5-VR2PC-ADAPTER", p.url)
        assertEquals("https://mrflex.best.com.kw/medias/300Wx300H-PS5-VR2PC-ADAPTER.jpg?context=x", p.imageUrl)
        assertEquals(StockStatus.OUT_OF_STOCK, p.stock)
    }

    @Test fun axStoreWoo() {
        val p = one("axstore", """[{"name":"Razer Naga V2 HyperSpeed","prices":{"price":"34000","regular_price":"34000","currency_minor_unit":3},
            "permalink":"https://ax.com.kw/product/razer-naga-v2-hyperspeed/","images":[{"src":"https://ax.com.kw/app/uploads/n.webp"}],"is_in_stock":true}]""")
        assertEquals(BigDecimal("34.000"), p.price); assertEquals("https://ax.com.kw/product/razer-naga-v2-hyperspeed/", p.url)
    }

    @Test fun safKuwaitUsesOfferPriceWhenThereIsOne() {
        val body = """{"current_page":1,"data":[
            {"name":"PRAN KALIJEERA RICE 1KGX10","price":1.35,"offer_price":null,"slug":"pran-kalijeera-rice-1kgx10pcs-8239-pcs","image_url":"https://safkuwait.com/backend/public/api/media/products/p.jpg"},
            {"name":"BASMATI 5KG","price":4.5,"offer_price":3.9,"slug":"basmati-5kg","image_url":"https://safkuwait.com/i.jpg"}]}"""
        val r = JsonExtractor.extract(body, stores.getValue("safkuwait"))
        assertEquals(BigDecimal("1.35"), r[0].price); assertEquals("https://safkuwait.com/product/pran-kalijeera-rice-1kgx10pcs-8239-pcs", r[0].url)
        assertEquals(BigDecimal("3.9"), r[1].price); assertEquals(BigDecimal("4.5"), r[1].oldPrice)
    }

    @Test fun stardustWooFeedHasPhotosAndTwoDecimalPrices() {
        val p = one("stardust", """[{"name":"9 PM Night Out","prices":{"price":"1300","regular_price":"1688","sale_price":"1300","currency_minor_unit":2},
            "permalink":"https://stardustperfume.com/product/9-pm-night-out/","images":[{"src":"https://stardustperfume.com/wp-content/uploads/2026/02/9-PM-Night-Out-Afnan-Perfumes.webp"}],"is_in_stock":true}]""")
        assertEquals(0, BigDecimal("13.000").compareTo(p.price)); assertEquals(0, BigDecimal("16.880").compareTo(p.oldPrice))
        assertEquals("https://stardustperfume.com/wp-content/uploads/2026/02/9-PM-Night-Out-Afnan-Perfumes.webp", p.imageUrl)
        assertEquals(StockStatus.IN_STOCK, p.stock)
    }

    @Test fun storesWhosePagesCarryThePricesAreReadDirectly() {
        listOf("emarket", "chips", "gofresh", "cavaraty", "gamewavez", "hadafy", "gamespot")
            .forEach { assertEquals(it, Method.HTML, stores.getValue(it).method) }
    }
}
