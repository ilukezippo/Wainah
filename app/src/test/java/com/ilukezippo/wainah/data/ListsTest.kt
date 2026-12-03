package com.ilukezippo.wainah.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import org.junit.Test

class ListsTest {
    @Test fun historyPutsNewestFirstWithoutDuplicates() {
        val h = pushHistory(listOf("iphone", "ps5", "Milk"), "  milk ")
        assertEquals(listOf("milk", "iphone", "ps5"), h)
    }

    @Test fun historyKeepsTwelveAndIgnoresBlank() {
        val many = (1..12).map { "q$it" }
        assertEquals(12, pushHistory(many, "new").size)
        assertEquals("new", pushHistory(many, "new").first())
        assertEquals(many, pushHistory(many, "   "))
    }

    private val item = SavedItem("xcite", "iPhone 17", "299.900", "KWD", null, "https://xcite.com/p/1", 1L)

    @Test fun toggleSavedAddsThenRemovesByLink() {
        val added = toggleSaved(emptyList(), item)
        assertEquals(listOf(item), added)
        assertTrue(toggleSaved(added, item.copy(savedAt = 2L)).isEmpty())
    }

    @Test fun savedItemsSurviveEncoding() {
        val list = listOf(item, item.copy(url = "https://x/2", price = null, imageUrl = "https://i/2.jpg"))
        assertEquals(list, decodeSaved(encodeSaved(list)))
        assertEquals(emptyList<SavedItem>(), decodeSaved("not json"))
    }

    private fun st(id: String, en: String, ar: String) = StoreRecipe(id, en, ar, "", "https://$id.com", Group.LOCAL, method = Method.API)
    private val stores = listOf(st("x", "Xcite", "اكسايت"), st("b", "blink", "بلينك"), st("a", "Alfuhod", "الفهود"))

    @Test fun storeSortKeepsDefaultOrder() {
        assertEquals(listOf("x", "b", "a"), sortStores(stores, StoreSort.DEFAULT, arabic = false).map { it.id })
    }

    @Test fun storeSortByEnglishNameIgnoresCase() {
        assertEquals(listOf("a", "b", "x"), sortStores(stores, StoreSort.NAME_AZ, arabic = false).map { it.id })
        assertEquals(listOf("x", "b", "a"), sortStores(stores, StoreSort.NAME_ZA, arabic = false).map { it.id })
    }

    @Test fun storeSortByArabicName() {
        // اكسايت < الفهود < بلينك
        assertEquals(listOf("x", "a", "b"), sortStores(stores, StoreSort.NAME_AZ, arabic = true).map { it.id })
    }

    @Test fun amountAcceptsArabicDigitsAndSeparators() {
        assertEquals(java.math.BigDecimal("12.5"), parseAmount("١٢٫٥"))
        assertEquals(java.math.BigDecimal("12.5"), parseAmount(" 12,5 "))
        assertEquals(java.math.BigDecimal("300"), parseAmount("۳۰۰"))
        assertEquals(null, parseAmount("abc"))
        assertEquals(null, parseAmount(""))
    }
}
