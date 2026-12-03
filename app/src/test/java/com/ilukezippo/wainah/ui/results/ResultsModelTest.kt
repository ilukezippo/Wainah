package com.ilukezippo.wainah.ui.results

import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.results.ResultsQuery
import com.ilukezippo.wainah.core.results.SortBy
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.SearchEvent
import com.ilukezippo.wainah.core.search.StockStatus
import com.ilukezippo.wainah.core.search.StoreStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ResultsModelTest {
    private val stores = listOf("a", "b").map { StoreRecipe(it, it, it, "", "", Group.LOCAL, method = Method.HTML) }
    private fun model() = ResultsModel("tv", stores, CurrencyConverter.KWD_ONLY)
    private fun res(store: String, vararg prices: String) = SearchEvent.Results(store,
        prices.map { ProductResult(store, "tv $it", BigDecimal(it), null, "KWD", null, "https://$store/$it", StockStatus.UNKNOWN) })

    @Test fun atTopResultsShowImmediately() {
        val m = model()
        m.onEvent(res("a", "10", "5"))
        assertEquals(2, m.state.visible.size)
        assertEquals(0, m.state.pending)
    }

    @Test fun scrolledDownResultsArePending() {
        val m = model()
        m.onEvent(res("a", "10"))
        m.setAtTop(false)
        m.onEvent(res("b", "1", "2"))
        assertEquals(1, m.state.visible.size)
        assertEquals(2, m.state.pending)
        m.showPending()
        assertEquals(3, m.state.visible.size)
        assertEquals(0, m.state.pending)
    }

    @Test fun scrollingBackToTopMergesPending() {
        val m = model()
        m.setAtTop(false)
        m.onEvent(res("a", "3"))
        m.setAtTop(true)
        assertEquals(1, m.state.visible.size)
    }

    @Test fun sortChangeAppliesToLaterArrivals() {
        val m = model()
        m.setQuery(ResultsQuery(sort = SortBy.PRICE_ASC))
        m.onEvent(res("a", "10"))
        m.onEvent(res("b", "2"))
        assertEquals(listOf("tv 2", "tv 10"), m.state.visible.map { it.result.name })
    }

    @Test fun progressAndStatusTracked() {
        val m = model()
        m.onEvent(SearchEvent.Status("a", StoreStatus.Searching))
        m.onEvent(SearchEvent.Status("a", StoreStatus.Done(0)))
        m.onEvent(SearchEvent.Progress(1, 2))
        assertEquals(1, m.state.done); assertEquals(2, m.state.total)
        assertEquals(StoreStatus.Done(0), m.state.statuses["a"])
        assertTrue(!m.state.finished)
        m.onEvent(SearchEvent.Progress(2, 2))
        assertTrue(m.state.finished)
    }

    @Test fun allFailedFlag() {
        val m = model()
        m.onEvent(SearchEvent.Status("a", StoreStatus.Failed("x")))
        m.onEvent(SearchEvent.Status("b", StoreStatus.Failed("y")))
        m.onEvent(SearchEvent.Progress(2, 2))
        assertTrue(m.state.allFailed)
    }
    @Test fun retryReSearchesOnlyFailedStoresAndKeepsTheOverallCount() {
        val m = model()
        m.onEvent(res("a", "10"))
        m.onEvent(SearchEvent.Status("a", StoreStatus.Done(1)))
        m.onEvent(SearchEvent.Status("b", StoreStatus.Failed("timeout")))
        m.onEvent(SearchEvent.Progress(2, 2))
        assertEquals(setOf("b"), m.retryable())
        m.startRetry(setOf("b"))
        assertEquals(StoreStatus.Searching, m.state.statuses["b"])
        assertEquals(1, m.state.done); assertEquals(2, m.state.total); assertEquals(false, m.state.finished)
        m.onEvent(res("b", "7"))
        m.onEvent(SearchEvent.Status("b", StoreStatus.Done(1)))
        m.onEvent(SearchEvent.Progress(1, 1))
        assertEquals(2, m.state.done); assertEquals(2, m.state.total); assertTrue(m.state.finished)
        assertEquals(2, m.state.visible.size)
        assertEquals(emptySet<String>(), m.retryable())
    }
}
