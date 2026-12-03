package com.ilukezippo.wainah.core.search

import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FallbackFetcherTest {
    private val r = StoreRecipe("a", "a", "a", "", "https://a.com", Group.LOCAL, method = Method.HTML, searchUrl = "https://a.com/?q={query}")
    private val hit = listOf(ProductResult("a", "x", null, null, "KWD", null, "https://a.com/x", StockStatus.UNKNOWN))

    @Test fun usesPrimaryWhenItHasResults() = runTest {
        val second = FakeFetcher { hit }
        assertEquals(hit, FallbackFetcher(FakeFetcher { hit }, second).fetch(r, "q"))
        assertEquals(0, second.calls)
    }
    @Test fun fallsBackWhenEmpty() = runTest {
        assertEquals(hit, FallbackFetcher(FakeFetcher { emptyList() }, FakeFetcher { hit }).fetch(r, "q"))
    }
    @Test fun fallsBackWhenBlocked() = runTest {
        assertEquals(hit, FallbackFetcher(FakeFetcher { throw BlockedException("403") }, FakeFetcher { hit }).fetch(r, "q"))
    }
    @Test fun fallsBackWhenFastFetchErrors() = runTest {
        // e.g. HTTP 404/500 or a connection reset on the raw page: the hidden browser may still get it.
        assertEquals(hit, FallbackFetcher(FakeFetcher { throw java.io.IOException("HTTP 500") }, FakeFetcher { hit }).fetch(r, "q"))
    }
}
