package com.ilukezippo.wainah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import com.github.takahirom.roborazzi.captureRoboImage
import com.ilukezippo.wainah.WainahApp
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.results.ResultsQuery
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.SearchEvent
import com.ilukezippo.wainah.core.search.StockStatus
import com.ilukezippo.wainah.core.search.StoreStatus
import com.ilukezippo.wainah.data.SavedItem
import com.ilukezippo.wainah.data.ThemeMode
import com.ilukezippo.wainah.ui.home.HomeScreen
import com.ilukezippo.wainah.ui.results.ResultsViewModel
import com.ilukezippo.wainah.ui.saved.SavedScreen
import com.ilukezippo.wainah.ui.settings.SettingsScreen
import com.ilukezippo.wainah.ui.theme.WainahTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException
import java.math.BigDecimal

/**
 * Renders app screens with sample products for the README and website. Output: app/build/store/.
 * Lives in src/testShots (only built with WAINAH_SHOTS=1). Run: WAINAH_SHOTS=1 gradle :app:testDebugUnitTest --tests "*StoreShots*", then python3 tools/frame_shots.py.
 * Product names and prices are made-up examples; store logos show as the app's letter tiles (no network here).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = ShotsApp::class)
class StoreShots {
    private val app: WainahApp get() = ApplicationProvider.getApplicationContext()
    private val stores: List<StoreRecipe> get() = app.recipes.current()
    private fun thumb(name: String): String = File(javaClass.classLoader!!.getResource("thumbs/$name")!!.toURI()).absolutePath

    @Before fun setUp() {
        assumeTrue("set WAINAH_SHOTS=1 to render screenshots", System.getenv("WAINAH_SHOTS") == "1")
        // Local pictures only: anything online fails at once, so store logos fall back to their letter tile.
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        Coil.setImageLoader(ImageLoader.Builder(app).okHttpClient(offline).dispatcher(Dispatchers.Unconfined).crossfade(false).build())
        runBlocking {
            app.settings.updateSaved { emptyList() }
            listOf("wireless earbuds", "air fryer", "ps5", "iphone 16 case").forEach { app.settings.addHistory(it) }
        }
    }

    private fun p(store: String, name: String, price: String, old: String?, img: String, stock: StockStatus = StockStatus.IN_STOCK) =
        ProductResult(store, name, BigDecimal(price), old?.let(::BigDecimal), "KWD", thumb(img), "https://example.com/$store/${name.hashCode()}", stock)

    private val english = listOf(
        p("xcite", "Wireless Earbuds Pro, Noise Cancelling, White", "14.900", "18.900", "earbuds_white.jpg"),
        p("eureka", "Wireless Earbuds, 30h Battery, Black", "8.900", null, "earbuds_black.jpg"),
        p("jarir", "Wireless Earbuds Pro, Noise Cancelling, White", "15.500", null, "earbuds_white.jpg"),
        p("best", "Sport Wireless Earbuds with Ear Hooks", "11.250", "13.500", "earbuds_sport.jpg"),
        p("blink", "Wireless Earbuds Pro, Noise Cancelling, White", "15.900", null, "earbuds_white.jpg"),
        p("lulu", "Kids Wireless Earbuds, Pink", "6.490", null, "earbuds_pink.jpg"),
        p("noon", "Wireless Earbuds Lite, Grey", "5.750", null, "earbuds_grey.jpg", StockStatus.UNKNOWN),
        p("taw9eel", "Over-Ear Wireless Headphones, Beige", "22.000", null, "headphones.jpg", StockStatus.OUT_OF_STOCK),
    )

    private val arabic = listOf(
        p("xcite", "سماعات أذن لاسلكية برو، عازلة للضوضاء، أبيض", "14.900", "18.900", "earbuds_white.jpg"),
        p("eureka", "سماعات لاسلكية، بطارية 30 ساعة، أسود", "8.900", null, "earbuds_black.jpg"),
        p("best", "سماعات رياضية لاسلكية مع خطافات", "11.250", "13.500", "earbuds_sport.jpg"),
        p("lulu", "سماعات أطفال لاسلكية، وردي", "6.490", null, "earbuds_pink.jpg"),
        p("jarir", "سماعات رأس لاسلكية، بيج", "22.000", null, "headphones.jpg", StockStatus.OUT_OF_STOCK),
    )

    /** A finished search over every store, answered by the stores in [items]. */
    private fun vm(text: String, items: List<ProductResult>, query: ResultsQuery = ResultsQuery()): ResultsViewModel {
        val all = stores   // outside apply {}: there `stores` would be the view model's own, still empty, list
        val events = items.groupBy { it.storeId }.map { (id, list) -> SearchEvent.Results(id, list) } +
            all.map { s -> SearchEvent.Status(s.id, StoreStatus.Done(items.count { it.storeId == s.id })) } +
            SearchEvent.Progress(all.size, all.size)
        return ResultsViewModel(app).apply { showForPreview(text, all, events, query) }
    }

    private fun shot(name: String, content: @Composable () -> Unit) = captureRoboImage("build/store/$name.png") {
        WainahTheme(ThemeMode.DARK) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() } }
    }

    @Composable private fun Home(vm: ResultsViewModel, inStores: Boolean = false, filters: Boolean = false, savedCount: Int = 2) =
        HomeScreen(stores, app.recipes.categories(), vm, {}, {}, { _, _ -> }, {},
            history = listOf("wireless earbuds", "air fryer", "ps5", "iphone 16 case"), savedCount = savedCount,
            pinned = setOf("xcite", "blink", "noon"), startInStores = inStores, startFiltersOpen = filters)

    @Test fun a_results() { val v = vm("wireless earbuds pro", english); shot("results") { Home(v) } }

    @Test fun b_grouped() {
        val v = vm("wireless earbuds pro", english, ResultsQuery(groupSame = true))
        shot("grouped") { Home(v) }
    }

    @Test fun c_filters() {
        val v = vm("wireless earbuds pro", english, ResultsQuery(inStockOnly = true, payLater = setOf("deema")))
        shot("filters") { Home(v, filters = true) }
    }

    @Test fun d_stores() = shot("stores") { Home(ResultsViewModel(app), inStores = true) }

    @Test fun e_saved() {
        val now = System.currentTimeMillis()
        runBlocking {
            app.settings.updateSaved {
                listOf(
                    SavedItem("xcite", "Wireless Earbuds Pro, Noise Cancelling, White", "18.900", "KWD", thumb("earbuds_white.jpg"),
                        "https://example.com/1", now - 86_400_000L * 6, lastPrice = "14.900", lastStock = "IN_STOCK", checkedAt = now),
                    SavedItem("best", "Sport Wireless Earbuds with Ear Hooks", "11.250", "KWD", thumb("earbuds_sport.jpg"),
                        "https://example.com/2", now - 86_400_000L * 3, lastPrice = "11.250", lastStock = "IN_STOCK", checkedAt = now),
                    SavedItem("taw9eel", "Over-Ear Wireless Headphones, Beige", "22.000", "KWD", thumb("headphones.jpg"),
                        "https://example.com/3", now - 86_400_000L, lastPrice = "22.000", lastStock = "OUT_OF_STOCK", checkedAt = now),
                )
            }
        }
        shot("saved") { SavedScreen(stores, onBack = {}, onOpen = { _, _ -> }) }
    }

    @Test fun f_settings() = shot("settings") { SettingsScreen(onBack = {}, onUpdate = {}) }

    @Config(qualifiers = "ar-w400dp-h860dp-xxhdpi")
    @Test fun g_arabic() { val v = vm("سماعات لاسلكية", arabic); shot("arabic") { Home(v) } }
}
