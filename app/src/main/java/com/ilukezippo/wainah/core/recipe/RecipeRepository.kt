package com.ilukezippo.wainah.core.recipe

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

interface KeyValueStore {
    fun get(k: String): String?
    fun put(k: String, v: String)
}

class RecipeRepository(
    private val bundled: () -> String,
    private val remote: suspend () -> String?,
    private val cache: KeyValueStore,
) {
    @Volatile private var file: RecipeFile = load()

    fun current(): List<StoreRecipe> = file.stores
    fun categories(): List<Category> = file.categories
    fun version(): Int = file.version

    /** Downloads the latest store list. Returns true if a newer valid list was applied. */
    suspend fun refresh(): Boolean {
        val text = runCatching { remote() }.getOrNull() ?: return false
        val parsed = parse(text) ?: return false
        if (parsed.version <= file.version || parsed.stores.isEmpty()) return false
        file = parsed
        cache.put(CACHE_KEY, text)
        return true
    }

    private fun load(): RecipeFile {
        val b = parse(bundled()) ?: RecipeFile(0, emptyList(), emptyList())
        val c = cache.get(CACHE_KEY)?.let(::parse)
        // Same version: the list built into this app is at least as new as one an older app downloaded.
        return if (c != null && c.version > b.version) c else b
    }

    companion object {
        private const val CACHE_KEY = "recipes_json"
        val json = Json { ignoreUnknownKeys = true; isLenient = true }

        /** Parses a store-list file, skipping individual entries that fail to decode. */
        fun parse(text: String): RecipeFile? = runCatching {
            val root = json.parseToJsonElement(text).jsonObject
            val version = root["version"]!!.jsonPrimitive.int
            val categories = (root["categories"] as? JsonArray).orEmpty().mapNotNull {
                runCatching { json.decodeFromJsonElement<Category>(it) }.getOrNull()
            }
            val stores = root["stores"]!!.jsonArray.mapNotNull {
                runCatching { json.decodeFromJsonElement<StoreRecipe>(it as JsonObject) }.getOrNull()
            }
            RecipeFile(version, categories, stores)
        }.getOrNull()
    }
}
