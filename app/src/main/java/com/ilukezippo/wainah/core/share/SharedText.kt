package com.ilukezippo.wainah.core.share

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

private val URL_RE = Regex("""https?://\S+""")

fun firstUrl(text: String): String? = URL_RE.find(text)?.value?.trimEnd('.', ',', ')', '"', '\'')

/** The words someone shared along with (or instead of) a link, or null when it was only a link. */
fun textQuery(text: String): String? {
    val line = text.replace(URL_RE, " ").lines().map { it.trim() }.filter { it.isNotEmpty() }.maxByOrNull { it.length } ?: return null
    val after = line.substringAfter(": ", "").trim()
    val q = (if (after.split(' ').size >= 2) after else line).replace(Regex("\\s+"), " ").trim()
    return q.takeIf { it.any(Char::isLetter) }
}

private val SKIP = setOf("products", "product", "p", "dp", "en", "ar", "kw", "en-kw", "ar-kw", "kuwait-en", "kuwait-ar", "kw-en", "kw-ar", "shop", "item", "items", "gp")

/** Product words from a link's path, e.g. /Apple-iPhone-17-Pro/dp/B0… → "Apple iPhone 17 Pro". */
fun slugQuery(url: String): String? {
    val path = url.substringAfter("://").substringAfter('/', "").substringBefore('?').substringBefore('#')
    val best = path.split('/').map { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it).substringBeforeLast(".htm") }
        .filter { it.isNotBlank() && it.lowercase() !in SKIP && it.count { c -> c == '-' || c == '_' } >= 1 && it.any(Char::isLetter) }
        .maxByOrNull { seg -> seg.split('-', '_').count { w -> w.any(Char::isLetter) } } ?: return null
    return best.split('-', '_', '+').filter { it.isNotBlank() && !(it.length >= 5 && it.all(Char::isDigit)) }.joinToString(" ").ifBlank { null }
}

/** A page title without the store name and shop wording. */
fun cleanTitle(title: String): String {
    var t = title.split(" | ", " – ", " — ", " - ", " : ").first().trim()
    t = t.replace(Regex("^(buy|shop|order|اشتري|شراء|تسوق)\\s+", RegexOption.IGNORE_CASE), "")
    t = t.replace(Regex("\\s+(online|اونلاين|أونلاين)(\\s+.*)?$", RegexOption.IGNORE_CASE), "")
    return t.trim()
}

/** What to search for when text is shared to the app: its words, else the linked page's title, else the link's words. */
suspend fun resolveSharedQuery(text: String, client: OkHttpClient): String? {
    textQuery(text)?.let { return it }
    val url = firstUrl(text) ?: return null
    val title = withContext(Dispatchers.IO) {
        runCatching {
            client.newBuilder().callTimeout(6, TimeUnit.SECONDS).build()
                .newCall(Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Mobile").build()).execute().use { r ->
                    if (!r.isSuccessful) return@use null
                    val doc = Jsoup.parse(r.body?.string().orEmpty())
                    doc.selectFirst("meta[property=og:title]")?.attr("content")?.takeIf { it.isNotBlank() } ?: doc.title()
                }
        }.getOrNull()
    }
    return title?.let(::cleanTitle)?.takeIf { it.length > 2 } ?: slugQuery(url)
}
