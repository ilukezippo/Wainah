package com.ilukezippo.wainah.core.recipe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoresFileTest {
    private val assets = File("src/main/assets/stores.json").takeIf { it.exists() } ?: File("app/src/main/assets/stores.json")
    private val file = RecipeRepository.parse(assets.readText())!!

    @Test fun allStoresParse() {
        val raw = Regex("\"id\":").findAll(assets.readText()).count() - file.categories.size
        assertEquals(raw, file.stores.size)
        assertEquals(170, file.stores.size)
    }
    @Test fun idsUnique() = assertEquals(file.stores.size, file.stores.map { it.id }.toSet().size)
    @Test fun categoriesKnown() {
        val ids = file.categories.map { it.id }.toSet()
        file.stores.forEach { s -> assertTrue("${s.id} has no category", s.categories.isNotEmpty()); assertTrue(s.id, ids.containsAll(s.categories)) }
    }
    @Test fun searchUrlsHaveQueryOrPostBody() {
        file.stores.filter { it.method != Method.LINK_ONLY || it.searchUrl != it.homepage }.forEach { s ->
            assertNotNull(s.id, s.searchUrl)
            assertTrue(s.id, s.searchUrl!!.contains("{query}") || s.postBody?.contains("{query}") == true)
        }
    }
    @Test fun apiStoresHaveFields() = file.stores.filter { it.method == Method.API }.forEach { assertNotNull(it.id, it.fields) }
    @Test fun internationalGroup() =
        assertEquals(setOf("noon", "ubuy", "amazon", "temu", "shein", "namshi", "aliexpress", "alibaba", "gccgamers","jomla","newegg","bikeinn","motardinn","microless","lattafa","cazasouq"), file.stores.filter { it.group == Group.INTERNATIONAL }.map { it.id }.toSet())
}
