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
        val builder = Request.Builder().url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
            .header("Accept", if (recipe.method == Method.API) "application/json, */*" else "text/html,*/*")
        recipe.headers.forEach { (k, v) -> builder.header(k, v) }
        recipe.buildPostBody(query)?.let { body ->
            val type = recipe.headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value ?: "application/json"
            builder.post(body.toRequestBody(type.toMediaType()))
        }
        val (finalUrl, code, body) = client.newCall(builder.build()).await().use { r ->
            Triple(r.request.url.toString(), r.code, r.body?.string().orEmpty())
        }
        if (code == 403 || code == 429 || code == 503) throw BlockedException("HTTP $code")
        if (code !in 200..299) throw IOException("HTTP $code")
        val items = when (recipe.method) {
            Method.API -> JsonExtractor.extract(body, recipe)
            else -> HtmlExtractor.extract(body, finalUrl, recipe)
        }
        if (items.isEmpty() && looksBlocked(body)) throw BlockedException("bot check")
        items
    }
}

suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { runCatching { cancel() } }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) { if (cont.isActive) cont.resumeWithException(e) }
        override fun onResponse(call: Call, response: Response) { cont.resume(response) }
    })
}

/** Tries [primary] (fast HTTP); if it finds nothing or is blocked, tries [secondary] (hidden browser). */
class FallbackFetcher(private val primary: StoreFetcher, private val secondary: StoreFetcher) : StoreFetcher {
    override suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult> {
        val first = try { primary.fetch(recipe, query) } catch (e: BlockedException) { emptyList() }
        return first.ifEmpty { secondary.fetch(recipe, query) }
    }
}

/** Image requests look like a phone browser's: many store CDNs refuse OkHttp's default User-Agent or no Referer. */
fun okhttp3.Request.withBrowserHeaders(): okhttp3.Request = newBuilder()
    .header("User-Agent", MOBILE_UA)
    .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
    .apply { if (header("Referer") == null) header("Referer", "${url.scheme}://${url.host}/") }
    .build()
