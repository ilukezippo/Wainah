package com.ilukezippo.wainah.core.search

import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

sealed interface StoreStatus {
    data object Searching : StoreStatus
    data class Done(val count: Int) : StoreStatus
    data class Failed(val reason: String) : StoreStatus
    data object Blocked : StoreStatus
    data object LinkOnly : StoreStatus
}

sealed interface SearchEvent {
    data class Results(val storeId: String, val items: List<ProductResult>) : SearchEvent
    data class Status(val storeId: String, val status: StoreStatus) : SearchEvent
    data class Progress(val done: Int, val total: Int) : SearchEvent
}

class SearchEngine(
    private val fetchers: Map<Method, StoreFetcher>,
    private val clock: () -> Long,
    private val timeoutMs: Long = 15_000,
    /** Hidden-browser stores (and HTML stores that may fall back to it) wait their turn in [PageGate], which
     *  limits each page itself; this is only a safety net for the whole wait. */
    private val slowTimeoutMs: Long = 150_000,
    private val cacheMs: Long = 10 * 60_000,
) {
    private data class Entry(val at: Long, val items: List<ProductResult>)
    private val cache = ConcurrentHashMap<String, Entry>()

    /** [fresh] ignores cached answers (used when the user retries stores). */
    fun search(query: String, stores: List<StoreRecipe>, fresh: Boolean = false): Flow<SearchEvent> = channelFlow {
        val active = stores.filter { it.enabled }
        val total = active.size
        var done = 0
        val lock = Mutex()
        suspend fun finish(id: String, status: StoreStatus, items: List<ProductResult> = emptyList()) = lock.withLock {
            if (items.isNotEmpty()) send(SearchEvent.Results(id, items))
            send(SearchEvent.Status(id, status))
            done++
            send(SearchEvent.Progress(done, total))
        }
        active.forEach { send(SearchEvent.Status(it.id, StoreStatus.Searching)) }
        if (total == 0) send(SearchEvent.Progress(0, 0))
        for (store in active) launch {
            if (store.method == Method.LINK_ONLY) return@launch finish(store.id, StoreStatus.LinkOnly)
            val key = query.trim().lowercase() + "\u0000" + store.id
            cache[key]?.takeIf { !fresh && clock() - it.at < cacheMs }?.let {
                return@launch finish(store.id, StoreStatus.Done(it.items.size), it.items)
            }
            val fetcher = fetchers[store.method] ?: return@launch finish(store.id, StoreStatus.Failed("unsupported"))
            try {
                val limit = if (store.method == Method.API) timeoutMs else slowTimeoutMs
                val items = withTimeout(limit) { fetcher.fetch(store, query) }
                cache[key] = Entry(clock(), items)
                finish(store.id, StoreStatus.Done(items.size), items)
            } catch (e: TimeoutCancellationException) {
                finish(store.id, StoreStatus.Failed("timeout"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: BlockedException) {
                finish(store.id, StoreStatus.Blocked)
            } catch (e: Exception) {
                finish(store.id, StoreStatus.Failed(e.message ?: e.javaClass.simpleName))
            }
        }
    }
}
