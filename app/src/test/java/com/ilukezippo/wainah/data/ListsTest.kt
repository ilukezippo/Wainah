package com.ilukezippo.wainah.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
}
