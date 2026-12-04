package com.ilukezippo.wainah.core.recipe

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemStore : KeyValueStore {
    val map = mutableMapOf<String, String>()
    override fun get(k: String) = map[k]
    override fun put(k: String, v: String) { map[k] = v }
}

private fun store(id: String, method: String = "HTML", cats: String = "[]") = """
  {"id":"$id","nameEn":"$id","nameAr":"$id","logo":"l","homepage":"https://$id.com",
   "group":"LOCAL","method":"$method","searchUrl":"https://$id.com/s?q={query}","categories":$cats}
""".trimIndent()

private fun file(version: Int, vararg stores: String) =
    """{"version":$version,"categories":[{"id":"phones","nameEn":"Phones","nameAr":"هواتف","icon":"phone"}],"stores":[${stores.joinToString(",")}]}"""

class RecipeRepositoryTest {
    private val bundled = file(1, store("xcite"), store("blink"))

    @Test fun currentBeforeRefreshReturnsBundled() {
        val repo = RecipeRepository({ bundled }, { null }, MemStore())
        assertEquals(listOf("xcite", "blink"), repo.current().map { it.id })
        assertEquals("phones", repo.categories().single().id)
    }

    @Test fun refreshWithNewerRemoteReplacesAndPersists() = runTest {
        val kv = MemStore()
        val repo = RecipeRepository({ bundled }, { file(2, store("jarir")) }, kv)
        assertTrue(repo.refresh())
        assertEquals(listOf("jarir"), repo.current().map { it.id })
        val fresh = RecipeRepository({ bundled }, { null }, kv)
        assertEquals(listOf("jarir"), fresh.current().map { it.id })
    }

    @Test fun offlineRefreshKeepsCurrent() = runTest {
        val repo = RecipeRepository({ bundled }, { null }, MemStore())
        assertFalse(repo.refresh())
        assertEquals(2, repo.current().size)
    }

    @Test fun malformedRemoteKeepsCurrent() = runTest {
        val repo = RecipeRepository({ bundled }, { "{not json" }, MemStore())
        assertFalse(repo.refresh())
        assertEquals(2, repo.current().size)
    }

    @Test fun oneBadStoreIsSkippedOthersLoad() = runTest {
        val repo = RecipeRepository({ bundled }, { file(2, store("a", method = "FTP"), store("b")) }, MemStore())
        assertTrue(repo.refresh())
        assertEquals(listOf("b"), repo.current().map { it.id })
    }

    @Test fun olderRemoteVersionIgnored() = runTest {
        val kv = MemStore()
        RecipeRepository({ bundled }, { file(5, store("new")) }, kv).refresh()
        val repo = RecipeRepository({ bundled }, { file(3, store("old")) }, kv)
        assertFalse(repo.refresh())
        assertEquals(listOf("new"), repo.current().map { it.id })
    }

    @Test fun newAppBuildWinsOverCachedListOfSameVersion() {
        // Cached from an older app's download, same version number as the new app's built-in list.
        val cache = MemStore().apply { put("recipes_json", file(1, store("xcite"))) }
        val repo = RecipeRepository({ file(1, store("xcite"), store("blink")) }, { null }, cache)
        assertEquals(listOf("xcite", "blink"), repo.current().map { it.id })
    }

    @Test fun storeNameSearch() {
        val stores = listOf(
            StoreRecipe("xcite", "Xcite", "اكسايت", "", "https://www.xcite.com/", Group.LOCAL, method = Method.API),
            StoreRecipe("lulu", "LuLu Hypermarket", "لولو هايبر ماركت", "", "https://gcc.luluhypermarket.com/", Group.LOCAL, method = Method.HTML),
            StoreRecipe("sultan", "The Sultan Center", "مركز سلطان", "", "https://www.sultan-center.com/", Group.LOCAL, method = Method.HTML),
        )
        assertEquals(listOf("lulu"), stores.matchingName("lulu").map { it.id })
        assertEquals(listOf("lulu"), stores.matchingName("hyper").map { it.id })
        assertEquals(listOf("xcite"), stores.matchingName("اكسايت").map { it.id })
        assertEquals(listOf("lulu"), stores.matchingName("هايبر").map { it.id })
        assertEquals(listOf("sultan"), stores.matchingName("sultan-center").map { it.id })   // by web address
        assertEquals(3, stores.matchingName("  ").size)
        assertEquals(0, stores.matchingName("amazon").size)
    }

    @Test fun inCategoryFilters() {
        val repo = RecipeRepository({
            file(1, store("x", cats = """["phones","electronics"]"""), store("l", cats = """["groceries"]"""))
        }, { null }, MemStore())
        val all = repo.current()
        assertEquals(listOf("x"), all.inCategory("phones").map { it.id })
        assertEquals(listOf("x"), all.inCategory("electronics").map { it.id })
        assertEquals(2, all.inCategory(null).size)
    }
}
