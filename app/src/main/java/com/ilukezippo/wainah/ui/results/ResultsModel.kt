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
    /** When the search started / finished (clock ms) and how long each store took, for the timer and store list. */
    val startedAt: Long = 0,
    val finishedAt: Long? = null,
    val storeMs: Map<String, Long> = emptyMap(),
) {
    /** Seconds on the timer: still counting while searching, frozen once finished. */
    fun elapsedMs(now: Long): Long = (finishedAt ?: now) - startedAt

    val allFailed: Boolean get() = finished && statuses.isNotEmpty() &&
        statuses.values.all { it is StoreStatus.Failed }
}

/** Pure state holder for the live results list (no Android). */
class ResultsModel(private val text: String, stores: List<StoreRecipe>, private var converter: CurrencyConverter,
                   private val clock: () -> Long = { System.currentTimeMillis() }) {
    private val recipes = stores.associateBy { it.id }
    private val all = mutableListOf<RankedResult>()
    private var shownCount = 0          // how many of `all` are reflected in `visible`
    private var atTop = true
    private var retryBase: Int? = null  // while retrying: how many stores were already done
    var state = ResultsState(startedAt = clock()); private set

    fun onEvent(e: SearchEvent) {
        when (e) {
            is SearchEvent.Results -> {
                all += e.items.map { rank(text, it, converter) }
                if (atTop) refresh() else state = state.copy(pending = countNew(), totalResults = all.size)
            }
            is SearchEvent.Status -> state = state.copy(statuses = state.statuses + (e.storeId to e.status),
                storeMs = if (e.status is StoreStatus.Searching) state.storeMs - e.storeId
                          else state.storeMs + (e.storeId to clock() - state.startedAt))
            is SearchEvent.Progress -> {
                val base = retryBase
                state = if (base == null) state.copy(done = e.done, total = e.total, finished = e.done >= e.total)
                else (base + e.done).let { d -> state.copy(done = d, finished = d >= state.total) }
                if (state.finished) { retryBase = null; state = state.copy(finishedAt = clock()) }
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
            done = state.total - ids.size, finished = false, startedAt = clock(), finishedAt = null)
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

/** Search timer, m:ss. */
fun formatClock(ms: Long): String { val s = ms.coerceAtLeast(0) / 1000; return "%d:%02d".format(s / 60, s % 60) }

/** One store's time: tenths of a second under a minute ("2.5s"), m:ss above. */
fun formatStoreTime(ms: Long): String = if (ms < 60_000) "%.1fs".format(java.util.Locale.US, ms / 1000.0) else formatClock(ms)

/** Store-status list order: stores still searching first, then the slowest finished store first. */
fun slowestFirst(ids: List<String>, statuses: Map<String, StoreStatus>, storeMs: Map<String, Long>): List<String> =
    ids.sortedWith(compareBy<String> { val st = statuses[it]; if (st == null || st is StoreStatus.Searching) 0 else 1 }
        .thenByDescending { storeMs[it] ?: 0L })
