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

/** Store filter after tapping [id]: null means every store. From "every store", a tap hides that one store. */
fun toggleStore(current: Set<String>?, all: Set<String>, id: String): Set<String>? {
    val now = current ?: all
    val next = if (id in now) now - id else now + id
    return next.takeUnless { it.containsAll(all) }
}
