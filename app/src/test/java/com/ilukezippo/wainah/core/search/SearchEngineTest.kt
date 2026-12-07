package com.ilukezippo.wainah.core.search

import com.ilukezippo.wainah.core.recipe.FieldMap
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private fun store(id: String, method: Method = Method.HTML, enabled: Boolean = true) =
    StoreRecipe(id, id, id, "", "https://$id.com", Group.LOCAL, method = method,
        searchUrl = "https://$id.com/s?q={query}", enabled = enabled)

private fun item(store: String) = ProductResult(store, "x", null, null, "KWD", null, "https://$store.com/p", StockStatus.UNKNOWN)

class FakeFetcher(private val behaviour: suspend (StoreRecipe) -> List<ProductResult>) : StoreFetcher {
    var calls = 0
    override suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult> { calls++; return behaviour(recipe) }
}

class SearchEngineTest {
    @Test fun fastStoreResultsArriveBeforeSlowStoreFinishes() = runTest {
        val f = FakeFetcher { r -> delay(if (r.id == "slow") 5_000 else 100); listOf(item(r.id)) }
        val events = SearchEngine(mapOf(Method.HTML to f), { 0L }).search("q", listOf(store("slow"), store("fast"))).toList()
        val resultOrder = events.filterIsInstance<SearchEvent.Results>().map { it.storeId }
        assertEquals(listOf("fast", "slow"), resultOrder)
        assertEquals(SearchEvent.Progress(2, 2), events.last())
    }

    @Test fun timeoutMarksFailed() = runTest {
        val f = FakeFetcher { delay(20_000); emptyList() }
        val events = SearchEngine(mapOf(Method.API to f), { 0L }).search("q", listOf(store("a", Method.API))).toList()
        assertTrue(events.contains(SearchEvent.Status("a", StoreStatus.Failed("timeout"))))
    }

    @Test fun hiddenBrowserStoresGetLongerTimeout() = runTest {
        val f = FakeFetcher { delay(20_000); listOf(item(it.id)) }
        val events = SearchEngine(mapOf(Method.WEBVIEW to f), { 0L }).search("q", listOf(store("w", Method.WEBVIEW))).toList()
        assertTrue(events.contains(SearchEvent.Status("w", StoreStatus.Done(1))))
    }

    @Test fun storesWaitingTheirTurnInTheBrowserDoNotTimeOut() = runTest {
        // 47 in-app-browser stores, 5 pages at a time, ~6 s each (measured: page load + waiting for results).
        // The last ones start ~55 s in; their own page must get its full time, not what is left of the search's.
        val gate = PageGate(permits = 5, pageTimeoutMs = 20_000)
        val f = FakeFetcher { r -> gate.run { delay(6_000); listOf(item(r.id)) } }
        val stores = (1..47).map { store("w$it", Method.WEBVIEW) }
        val events = SearchEngine(mapOf(Method.WEBVIEW to f), { 0L }).search("q", stores).toList()
        val failed = events.filterIsInstance<SearchEvent.Status>().filter { it.status is StoreStatus.Failed }.map { it.storeId }
        assertEquals(emptyList<String>(), failed)
    }

    @Test fun aStuckPageStillTimesOutOnItsOwn() = runTest {
        val gate = PageGate(permits = 5, pageTimeoutMs = 20_000)
        val f = FakeFetcher { r -> gate.run { delay(if (r.id == "stuck") 60_000 else 1_000); listOf(item(r.id)) } }
        val events = SearchEngine(mapOf(Method.WEBVIEW to f), { 0L }).search("q", listOf(store("stuck", Method.WEBVIEW), store("ok", Method.WEBVIEW))).toList()
        assertTrue(events.contains(SearchEvent.Status("stuck", StoreStatus.Failed("timeout"))))
        assertTrue(events.contains(SearchEvent.Status("ok", StoreStatus.Done(1))))
    }

    @Test fun blockedExceptionMarksBlocked() = runTest {
        val f = FakeFetcher { throw BlockedException("403") }
        val events = SearchEngine(mapOf(Method.HTML to f), { 0L }).search("q", listOf(store("a"))).toList()
        assertTrue(events.contains(SearchEvent.Status("a", StoreStatus.Blocked)))
    }

    @Test fun linkOnlyNeverFetched() = runTest {
        val f = FakeFetcher { listOf(item("a")) }
        val events = SearchEngine(mapOf(Method.HTML to f, Method.LINK_ONLY to f), { 0L })
            .search("q", listOf(store("amazon", Method.LINK_ONLY))).toList()
        assertEquals(0, f.calls)
        assertTrue(events.contains(SearchEvent.Status("amazon", StoreStatus.LinkOnly)))
    }

    @Test fun disabledStoreNotSearched() = runTest {
        val f = FakeFetcher { listOf(item(it.id)) }
        val events = SearchEngine(mapOf(Method.HTML to f), { 0L }).search("q", listOf(store("a", enabled = false), store("b"))).toList()
        assertEquals(1, f.calls)
        assertEquals(SearchEvent.Progress(1, 1), events.last())
    }

    @Test fun freshSearchSkipsCache() = runTest {
        val f = FakeFetcher { listOf(item(it.id)) }
        val engine = SearchEngine(mapOf(Method.HTML to f), { 0L })
        engine.search("q", listOf(store("a"))).toList()
        engine.search("q", listOf(store("a")), fresh = true).toList()
        assertEquals(2, f.calls)
    }

    @Test fun cacheWithinTenMinutes() = runTest {
        var now = 0L
        val f = FakeFetcher { listOf(item(it.id)) }
        val engine = SearchEngine(mapOf(Method.HTML to f), { now })
        engine.search("Q", listOf(store("a"))).toList()
        now += 9 * 60_000
        engine.search("q ", listOf(store("a"))).toList()
        assertEquals(1, f.calls)
        now += 2 * 60_000
        engine.search("q", listOf(store("a"))).toList()
        assertEquals(2, f.calls)
    }

    @Test fun allOfflineAllFailed() = runTest {
        val f = FakeFetcher { throw IOException("no network") }
        val events = SearchEngine(mapOf(Method.HTML to f), { 0L }).search("q", listOf(store("a"), store("b"))).toList()
        assertEquals(2, events.filterIsInstance<SearchEvent.Status>().count { it.status is StoreStatus.Failed })
        assertEquals(SearchEvent.Progress(2, 2), events.last())
    }

    @Test fun zeroResultsIsDoneZero() = runTest {
        val f = FakeFetcher { emptyList() }
        val events = SearchEngine(mapOf(Method.HTML to f), { 0L }).search("q", listOf(store("a"))).toList()
        assertTrue(events.contains(SearchEvent.Status("a", StoreStatus.Done(0))))
    }
}

class HttpStoreFetcherTest {
    private val fields = FieldMap("div.c", "a", ".p", link = "a@href")
    private fun recipeFor(s: MockWebServer) = StoreRecipe("t", "t", "t", "", s.url("/").toString(), Group.LOCAL,
        method = Method.HTML, searchUrl = s.url("/s?q={query}").toString(), fields = fields)

    @Test fun htmlOk() = runTest {
        val s = MockWebServer()
        s.enqueue(MockResponse().setBody("""<div class="c"><a href="/p/1">Phone</a><span class="p">KD 5</span></div>"""))
        val out = HttpStoreFetcher(OkHttpClient()).fetch(recipeFor(s), "phone")
        assertEquals(1, out.size)
        assertEquals("/s?q=phone", s.takeRequest().path)
        s.shutdown()
    }

    @Test fun shopifyStyleBracketsInUrl() = runTest {
        val s = MockWebServer()
        s.enqueue(MockResponse().setBody("""{"resources":{"results":{"products":[{"title":"PS5","price":"149.900","url":"/products/ps5","available":true}]}}}"""))
        val r = StoreRecipe("sh", "sh", "sh", "", s.url("/").toString(), Group.LOCAL, method = Method.API,
            searchUrl = s.url("/").toString() + "search/suggest.json?q={query}&resources[type]=product&resources[limit]=10",
            fields = FieldMap("resources.results.products", "title", "price", link = "url", linkPrefix = s.url("/").toString()))
        val out = HttpStoreFetcher(OkHttpClient()).fetch(r, "ps 5")
        assertEquals("PS5", out.single().name)
        assertTrue(s.takeRequest().path!!.contains("q=ps%205"))
        s.shutdown()
    }

    @Test fun shopifyUnsupportedLocaleRetriesUnderEn() = runTest {
        // Shopify stores whose main language is Arabic answer 417 "Unsupported buyer locale"; /en/ works.
        val s = MockWebServer()
        s.enqueue(MockResponse().setResponseCode(417).setBody("""{"status":417,"message":"Expectation Failed","description":"Unsupported buyer locale"}"""))
        s.enqueue(MockResponse().setBody("""{"resources":{"results":{"products":[{"title":"Oud","price":"9.000","url":"/en/products/oud","available":true}]}}}"""))
        val r = StoreRecipe("sh", "sh", "sh", "", s.url("/").toString(), Group.LOCAL, method = Method.API,
            searchUrl = s.url("/").toString() + "search/suggest.json?q={query}&resources[type]=product&resources[limit]=10",
            fields = FieldMap("resources.results.products", "title", "price", link = "url", linkPrefix = s.url("/").toString().trimEnd('/')))
        val out = HttpStoreFetcher(OkHttpClient()).fetch(r, "oud")
        assertEquals("Oud", out.single().name)
        s.takeRequest()
        assertTrue(s.takeRequest().path!!.startsWith("/en/search/suggest.json?q=oud"))
        s.shutdown()
    }

    @Test fun bigPageExtractsQuickly() {
        val cards = (1..400).joinToString("") { """<div class="c"><a href="/p/$it"><img src="/i/$it.jpg"></a><h3>Item $it</h3><div><div><span>KWD</span><b>$it.500</b></div></div></div>""" }
        val filler = (1..3000).joinToString("") { "<div><div><div><span>text $it</span></div></div></div>" }
        val html = "<html><body><div>$filler</div><section>$cards</section></body></html>"
        com.ilukezippo.wainah.core.extract.AutoExtractor.extract(html, "https://x.com/s", r0) // JIT warm-up
        val t0 = System.nanoTime()
        val out = com.ilukezippo.wainah.core.extract.AutoExtractor.extract(html, "https://x.com/s", r0)
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertEquals(400, out.size)
        assertTrue("took $ms ms", ms < 500)
    }
    private val r0 = StoreRecipe("x", "x", "x", "", "https://x.com", Group.LOCAL, method = Method.WEBVIEW)

    @Test(expected = BlockedException::class) fun status403Blocked() = runTest {
        val s = MockWebServer(); s.enqueue(MockResponse().setResponseCode(403))
        try { HttpStoreFetcher(OkHttpClient()).fetch(recipeFor(s), "x") } finally { s.shutdown() }
    }

    @Test(expected = BlockedException::class) fun captchaBodyBlocked() = runTest {
        val s = MockWebServer(); s.enqueue(MockResponse().setBody("<html><title>Just a moment...</title><div id='cf-chl-widget'></div></html>"))
        try { HttpStoreFetcher(OkHttpClient()).fetch(recipeFor(s), "x") } finally { s.shutdown() }
    }

    @Test(expected = IOException::class) fun serverError500Fails() = runTest {
        val s = MockWebServer(); s.enqueue(MockResponse().setResponseCode(500))
        try { HttpStoreFetcher(OkHttpClient()).fetch(recipeFor(s), "x") } finally { s.shutdown() }
    }
}
