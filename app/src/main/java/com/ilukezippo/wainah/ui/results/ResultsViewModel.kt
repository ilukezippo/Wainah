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

class ResultsViewModel(private val app: WainahApp, val text: String, categoryId: String?) : ViewModel() {
    private val _state = MutableStateFlow(ResultsState())
    val state: StateFlow<ResultsState> = _state
    private val _category = MutableStateFlow(categoryId)
    val category: StateFlow<String?> = _category
    var stores: List<StoreRecipe> = emptyList(); private set
    private var model: ResultsModel? = null
    private var job: Job? = null

    init { start() }

    private fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            val disabled = app.settings.flow.first().disabledStores
            stores = app.recipes.current().inCategory(_category.value).filter { it.id !in disabled }
            val keepQuery = model?.state?.query ?: ResultsQuery()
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
        viewModelScope.launch {
            app.engine.search(text, stores.filter { it.id in ids }, fresh = true).collect { e -> m.onEvent(e); _state.value = m.state }
        }
    }
    fun retryableCount(): Int = model?.retryable()?.size ?: 0

    fun clearCategory() { _category.value = null; start() }
    fun setAtTop(top: Boolean) = update { it.setAtTop(top) }
    fun showPending() = update { it.showPending() }
    fun setQuery(q: ResultsQuery) = update { it.setQuery(q) }
    private fun update(f: (ResultsModel) -> Unit) { model?.let { f(it); _state.value = it.state } }

    class Factory(private val app: WainahApp, private val text: String, private val categoryId: String?) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ResultsViewModel(app, text, categoryId) as T
    }
}
