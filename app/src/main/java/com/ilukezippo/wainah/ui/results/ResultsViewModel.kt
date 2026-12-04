package com.ilukezippo.wainah.ui.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ilukezippo.wainah.WainahApp
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.recipe.inCategory
import com.ilukezippo.wainah.core.results.ResultsQuery
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Product search shown on the home screen. Blank [text] = no search running. */
class ResultsViewModel(private val app: WainahApp) : ViewModel() {
    private val _state = MutableStateFlow(ResultsState())
    val state: StateFlow<ResultsState> = _state
    private val _text = MutableStateFlow("")
    val textFlow: StateFlow<String> = _text
    val text: String get() = _text.value
    private val _category = MutableStateFlow<String?>(null)
    val category: StateFlow<String?> = _category
    var stores: List<StoreRecipe> = emptyList(); private set
    private var model: ResultsModel? = null
    private var job: Job? = null
    private var retryJob: Job? = null

    /** Runs a new search; filters the user set are kept. */
    fun search(text: String, categoryId: String?) {
        if (text.isBlank()) return
        _text.value = com.ilukezippo.wainah.core.results.westernDigits(text.trim()); _category.value = categoryId
        start()
    }

    /** Leaves the results (filters are kept for the next search). */
    fun clear() {
        job?.cancel(); job = null
        retryJob?.cancel(); retryJob = null
        _text.value = ""
        _state.value = ResultsState(query = model?.state?.query ?: _state.value.query)
        model = null
    }

    private fun start() {
        job?.cancel()
        retryJob?.cancel(); retryJob = null
        val text = _text.value
        job = viewModelScope.launch {
            val disabled = app.settings.flow.first().disabledStores
            stores = app.recipes.current().inCategory(_category.value).filter { it.id !in disabled }
            val keepQuery = model?.state?.query ?: _state.value.query
            val m = ResultsModel(text, stores, app.converter.value).also { it.setQuery(keepQuery) }
            model = m
            _state.value = m.state
            launch { app.converter.collect { c -> m.setConverter(c); _state.value = m.state } }
            app.engine.search(text, stores).collect { e -> m.onEvent(e); _state.value = m.state }
        }
    }

    /** Searches again (skipping the cache) in the stores that failed or were blocked. */
    fun retryFailed() {
        val m = model ?: return
        val ids = m.retryable()
        if (ids.isEmpty()) return
        m.startRetry(ids); _state.value = m.state
        retryJob?.cancel()
        retryJob = viewModelScope.launch {
            app.engine.search(text, stores.filter { it.id in ids }, fresh = true).collect { e -> m.onEvent(e); _state.value = m.state }
        }
    }
    fun retryableCount(): Int = model?.retryable()?.size ?: 0

    /** Screenshots and previews: shows [events] for [text] as a finished search, without going online. */
    internal fun showForPreview(text: String, shown: List<StoreRecipe>, events: List<com.ilukezippo.wainah.core.search.SearchEvent>,
                                query: ResultsQuery = ResultsQuery()) {
        job?.cancel()
        _text.value = text; stores = shown
        val m = ResultsModel(text, shown, app.converter.value).also { it.setQuery(query) }
        events.forEach(m::onEvent)
        model = m; _state.value = m.state
    }

    fun setAtTop(top: Boolean) = update { it.setAtTop(top) }
    fun showPending() = update { it.showPending() }
    fun setQuery(q: ResultsQuery) { model?.let { it.setQuery(q); _state.value = it.state } ?: run { _state.value = _state.value.copy(query = q) } }
    private fun update(f: (ResultsModel) -> Unit) { model?.let { f(it); _state.value = it.state } }

    class Factory(private val app: WainahApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ResultsViewModel(app) as T
    }
}
