package com.ilukezippo.wainah.ui.results

import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.results.RankedResult
import com.ilukezippo.wainah.core.results.ResultsQuery
import com.ilukezippo.wainah.core.results.applyQuery
import com.ilukezippo.wainah.core.results.rank
import com.ilukezippo.wainah.core.search.SearchEvent
import com.ilukezippo.wainah.core.search.StoreStatus

data class ResultsState(
    val visible: List<RankedResult> = emptyList(),
    val pending: Int = 0,
    val query: ResultsQuery = ResultsQuery(),
    val statuses: Map<String, StoreStatus> = emptyMap(),
    val done: Int = 0,
    val total: Int = 0,
    val finished: Boolean = false,
    val totalResults: Int = 0,
) {
    val allFailed: Boolean get() = finished && statuses.isNotEmpty() &&
        statuses.values.all { it is StoreStatus.Failed }
}

/** Pure state holder for the live results list (no Android). */
class ResultsModel(private val text: String, stores: List<StoreRecipe>, private var converter: CurrencyConverter) {
    private val recipes = stores.associateBy { it.id }
    private val all = mutableListOf<RankedResult>()
    private var shownCount = 0          // how many of `all` are reflected in `visible`
    private var atTop = true
    private var retryBase: Int? = null  // while retrying: how many stores were already done
    var state = ResultsState(); private set

    fun onEvent(e: SearchEvent) {
        when (e) {
            is SearchEvent.Results -> {
                all += e.items.map { rank(text, it, converter) }
                if (atTop) refresh() else state = state.copy(pending = countNew(), totalResults = all.size)
            }
            is SearchEvent.Status -> state = state.copy(statuses = state.statuses + (e.storeId to e.status))
            is SearchEvent.Progress -> {
                val base = retryBase
                state = if (base == null) state.copy(done = e.done, total = e.total, finished = e.done >= e.total)
                else (base + e.done).let { d -> state.copy(done = d, finished = d >= state.total) }
                if (state.finished) retryBase = null
            }
        }
    }

    private fun countNew(): Int =
        all.drop(shownCount).let { new -> new.applyQuery(state.query, recipes).size }

    fun setAtTop(top: Boolean) {
        atTop = top
        if (top && shownCount < all.size) refresh()
    }

    fun showPending() = refresh()

    /** Stores that failed or were blocked and can be searched again. */
    fun retryable(): Set<String> = state.statuses.filterValues { it is StoreStatus.Failed || it is StoreStatus.Blocked }.keys

    /** Marks [ids] as searching again; following Progress events count from the stores already done. */
    fun startRetry(ids: Set<String>) {
        if (ids.isEmpty()) return
        retryBase = state.total - ids.size
        state = state.copy(statuses = state.statuses + ids.associateWith { StoreStatus.Searching },
            done = state.total - ids.size, finished = false)
    }

    fun setQuery(q: ResultsQuery) { state = state.copy(query = q); refresh() }

    fun setConverter(c: CurrencyConverter) {
        converter = c
        val re = all.map { rank(text, it.result, c) }
        all.clear(); all += re
        refresh()
    }

    private fun refresh() {
        shownCount = all.size
        state = state.copy(visible = all.applyQuery(state.query, recipes), pending = 0, totalResults = all.size)
    }
}
