package com.ilukezippo.wainah.core.search

import com.ilukezippo.wainah.core.extract.HtmlExtractor
import com.ilukezippo.wainah.core.extract.JsonExtractor
import com.ilukezippo.wainah.core.extract.buildPostBody
import com.ilukezippo.wainah.core.extract.buildSearchUrl
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface StoreFetcher {
    suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult>
}

/** The store refused us (403/429/503 or a bot-check page). */
class BlockedException(msg: String) : IOException(msg)

const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; SM-F956B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

private val blockMarkers = listOf("cf-chl", "just a moment", "captcha", "access denied", "are you a robot", "px-captcha")

fun looksBlocked(body: String): Boolean {
    val head = body.take(20_000).lowercase()
    return blockMarkers.any { it in head }
}

class HttpStoreFetcher(private val client: OkHttpClient) : StoreFetcher {
    override suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult> = withContext(Dispatchers.IO) {
        val url = recipe.buildSearchUrl(query)
        val first = call(recipe, query, url)
        // Shopify stores whose main language is Arabic reject predictive search ("Unsupported buyer locale");
        // the English storefront path works.
        val (finalUrl, code, body) = if (first.second == 417 && "Unsupported buyer locale" in first.third &&
            SHOPIFY_SUGGEST in url && "/en$SHOPIFY_SUGGEST" !in url
        ) call(recipe, query, url.replaceFirst(SHOPIFY_SUGGEST, "/en$SHOPIFY_SUGGEST")) else first
        if (code == 403 || code == 429 || code == 503) throw BlockedException("HTTP $code")
        if (code !in 200..299) throw IOException("HTTP $code")
        val items = when (recipe.method) {
            Method.API -> JsonExtractor.extract(body, recipe)
            else -> HtmlExtractor.extract(body, finalUrl, recipe)
        }
        if (items.isEmpty() && looksBlocked(body)) throw BlockedException("bot check")
        items
    }

    private suspend fun call(recipe: StoreRecipe, query: String, url: String): Triple<String, Int, String> {
        val builder = Request.Builder().url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
            .header("Accept", if (recipe.method == Method.API) "application/json, */*" else "text/html,*/*")
        recipe.headers.forEach { (k, v) -> builder.header(k, v) }
        recipe.buildPostBody(query)?.let { body ->
            val type = recipe.headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value ?: "application/json"
            builder.post(body.toRequestBody(type.toMediaType()))
        }
        return client.newCall(builder.build()).await().use { r ->
            Triple(r.request.url.toString(), r.code, r.body?.string().orEmpty())
        }
    }

    private companion object { const val SHOPIFY_SUGGEST = "/search/suggest.json" }
}

suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { runCatching { cancel() } }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) { if (cont.isActive) cont.resumeWithException(e) }
        override fun onResponse(call: Call, response: Response) { cont.resume(response) }
    })
}

/** Tries [primary] (fast HTTP); if it finds nothing, is blocked or errors, tries [secondary] (hidden browser). */
class FallbackFetcher(private val primary: StoreFetcher, private val secondary: StoreFetcher) : StoreFetcher {
    override suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult> {
        // Blocked, HTTP errors and dropped connections all get a second chance in the hidden browser.
        val first = try { primary.fetch(recipe, query) } catch (e: IOException) { emptyList() }
        return first.ifEmpty { secondary.fetch(recipe, query) }
    }
}

/** Image requests look like a phone browser's: many store CDNs refuse OkHttp's default User-Agent or no Referer. */
fun okhttp3.Request.withBrowserHeaders(): okhttp3.Request = newBuilder()
    .header("User-Agent", MOBILE_UA)
    // No AVIF: some store CDNs (Tbark) then send AVIF, which phones fail to show.
    .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8,*/*;q=0.5")
    .apply { if (header("Referer") == null) header("Referer", "${url.scheme}://${url.host}/") }
    .build()
