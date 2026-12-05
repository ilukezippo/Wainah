package com.ilukezippo.wainah.core.results

import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.StoreStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StoreFilterTest {
    private fun st(id: String, en: String, ar: String = en) = StoreRecipe(id, en, ar, "", "https://$id.com", Group.LOCAL, method = Method.API)
    private val stores = listOf(st("xcite", "Xcite", "اكسايت"), st("be3ah", "Be3ah", "بيعه"), st("blink", "Blink", "بلينك"), st("eureka", "Eureka", "يوريكا"))
    private val statuses = mapOf("xcite" to StoreStatus.Done(3), "be3ah" to StoreStatus.Done(0),
        "blink" to StoreStatus.Done(12), "eureka" to StoreStatus.Failed("timeout"))

    @Test fun storesWithResultsComeFirstMostResultsFirst() {
        assertEquals(listOf("blink" to 12, "xcite" to 3, "be3ah" to 0, "eureka" to null),
            storeRows(stores, statuses, "", false).map { it.store.id to it.count })
    }

    @Test fun searchMatchesEnglishOrArabicName() {
        assertEquals(listOf("blink"), storeRows(stores, statuses, "بلي", false).map { it.store.id })
        assertEquals(listOf("eureka"), storeRows(stores, statuses, "EUR", false).map { it.store.id })
    }

    @Test fun withResultsOnlyHidesEmptyAndFailedStores() {
        assertEquals(listOf("blink", "xcite"), storeRows(stores, statuses, "", true).map { it.store.id })
    }

    @Test fun tappingStoresTogglesThemAndAllOnMeansNoFilter() {
        val all = setOf("xcite", "blink", "jarir")
        assertEquals(setOf("blink", "jarir"), toggleStore(null, all, "xcite"))        // from "all stores"
        assertEquals(setOf("blink"), toggleStore(setOf("blink", "jarir"), all, "jarir"))
        assertEquals(null, toggleStore(setOf("blink", "jarir"), all, "xcite"))        // every store on again = no filter
    }
}
