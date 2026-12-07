package com.ilukezippo.wainah.core.results

import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.recipe.matchingName
import com.ilukezippo.wainah.core.search.StoreStatus

/** A store in the results' store filter; [count] is null until it has finished searching successfully. */
data class StoreRow(val store: StoreRecipe, val count: Int?)

/** Stores for the filter sheet: matching [search] (English/Arabic name), most results first. */
fun storeRows(stores: List<StoreRecipe>, statuses: Map<String, StoreStatus>, search: String, withResultsOnly: Boolean): List<StoreRow> =
    stores.matchingName(search)
        .map { StoreRow(it, (statuses[it.id] as? StoreStatus.Done)?.count) }
        .filter { !withResultsOnly || (it.count ?: 0) > 0 }
        .sortedWith(compareByDescending<StoreRow> { it.count ?: -1 })

