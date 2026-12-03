package com.ilukezippo.wainah.health

import com.ilukezippo.wainah.core.extract.HtmlExtractor
import com.ilukezippo.wainah.core.extract.buildSearchUrl
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.RecipeRepository
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.BlockedException
import com.ilukezippo.wainah.core.search.HttpStoreFetcher
import com.ilukezippo.wainah.core.search.MOBILE_UA
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Weekly store check (GitHub Action "Store health check"): searches every store the way the app does and writes
 * app/build/store-health.md. Skipped unless WAINAH_HEALTH=1, so normal test runs never touch the network.
 */
class StoreHealthCheck {
    private val words = mapOf("electronics" to "iphone", "phones" to "iphone", "gaming" to "controller", "beauty" to "oud",
        "groceries" to "milk", "home" to "chair", "fashion" to "shirt", "sports" to "shoes", "marketplaces" to "iphone", "books-office" to "pen")

    private fun queryFor(s: StoreRecipe) = s.categories.firstNotNullOfOrNull { words[it] } ?: "iphone"

    private data class Row(val store: StoreRecipe, val query: String, val ok: Boolean, val result: String)

    @Test fun checkAllStores() {
        assumeTrue(System.getenv("WAINAH_HEALTH") == "1")
        val file = listOf(File("../recipes/stores.json"), File("recipes/stores.json")).first { it.exists() }
        val stores = RecipeRepository.parse(file.readText())!!.stores.filter { it.method != Method.LINK_ONLY }
        val client = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
        val fetcher = HttpStoreFetcher(client)
        val gate = Semaphore(8)
        val rows = runBlocking {
            stores.map { s ->
                async {
                    gate.withPermit {
                        val q = queryFor(s)
                        withTimeoutOrNull(45_000) { check(s, q, fetcher, client) } ?: Row(s, q, false, "timed out")
                    }
                }
            }.awaitAll()
        }
        val bad = rows.filterNot { it.ok }.sortedBy { it.store.nameEn.lowercase() }
        val report = buildString {
            appendLine("## Store health — ${rows.size - bad.size} of ${rows.size} stores OK")
            appendLine()
            if (bad.isEmpty()) appendLine("Every store answered a test search. ✅")
            else {
                appendLine("| Store | Test search | Problem | Search address |")
                appendLine("|---|---|---|---|")
                bad.forEach { appendLine("| ${it.store.nameEn} (`${it.store.id}`) | ${it.query} | ${it.result} | ${it.store.buildSearchUrl(it.query)} |") }
            }
            appendLine()
            appendLine("<details><summary>All stores</summary>")
            appendLine()
            rows.sortedBy { it.store.nameEn.lowercase() }.forEach { appendLine("- ${if (it.ok) "✅" else "❌"} ${it.store.nameEn} (${it.store.method}): ${it.result}") }
            appendLine()
            appendLine("</details>")
            appendLine()
            appendLine("Checked from GitHub's servers (outside Kuwait), so a store may look blocked here and still work on a phone. " +
                "Stores read by the in-app browser are only checked for their search page loading.")
        }
        File("build").mkdirs()
        File("build/store-health.md").writeText(report)
        println(report)
    }

    private suspend fun check(s: StoreRecipe, q: String, fetcher: HttpStoreFetcher, client: OkHttpClient): Row = try {
        if (s.method == Method.WEBVIEW) {
            val req = Request.Builder().url(s.buildSearchUrl(q)).header("User-Agent", MOBILE_UA).build()
            val (code, body) = client.newCall(req).execute().use { it.code to it.body?.string().orEmpty() }
            val found = runCatching { HtmlExtractor.extract(body, s.buildSearchUrl(q), s).size }.getOrDefault(0)
            when {
                code == 403 || code == 503 -> Row(s, q, false, "blocked (HTTP $code)")
                code !in 200..299 -> Row(s, q, false, "search page HTTP $code")
                else -> Row(s, q, true, if (found > 0) "$found results" else "page loads (HTTP $code)")
            }
        } else {
            val n = fetcher.fetch(s, q).size
            Row(s, q, n > 0, if (n > 0) "$n results" else "no results")
        }
    } catch (e: BlockedException) {
        Row(s, q, false, "blocked (${e.message})")
    } catch (e: Exception) {
        Row(s, q, false, "error: ${e.message ?: e.javaClass.simpleName}".take(120))
    }
}
