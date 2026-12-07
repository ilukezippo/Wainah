package com.ilukezippo.wainah.web

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import com.ilukezippo.wainah.core.extract.HtmlExtractor
import com.ilukezippo.wainah.core.extract.buildSearchUrl
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.BlockedException
import com.ilukezippo.wainah.core.search.MOBILE_UA
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StoreFetcher
import com.ilukezippo.wainah.core.search.looksBlocked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import kotlin.coroutines.resume

/** Fallback for JS-rendered stores: loads the search page off-screen and reads the rendered HTML. */
class WebViewFetcher(private val context: Context) : StoreFetcher {
    // 8 pages at a time; each page gets 20 s from when its turn starts (load + up to 5 s waiting for results).
    private val gate = com.ilukezippo.wainah.core.search.PageGate(permits = 8, pageTimeoutMs = 20_000)

    override suspend fun fetch(recipe: StoreRecipe, query: String): List<ProductResult> = gate.run {
        val url = recipe.buildSearchUrl(query)
        val html = withContext(Dispatchers.Main) { render(url, recipe.scroll, recipe.homepage.takeIf { recipe.warmUp }) }
        val items = withContext(Dispatchers.Default) { HtmlExtractor.extract(html, url, recipe) }
        if (items.isEmpty() && looksBlocked(html)) throw BlockedException("bot check")
        items
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun render(url: String, scroll: Boolean = false, warmUrl: String? = null): String = suspendCancellableCoroutine { cont ->
        val web = WebView(context.applicationContext)
        val handler = Handler(Looper.getMainLooper())
        var finished = false
        fun done(html: String) {
            if (finished) return
            finished = true
            handler.removeCallbacksAndMessages(null)
            web.stopLoading(); web.destroy()
            if (cont.isActive) cont.resume(html)
        }
        // Off-screen WebViews have no size; give it a phone-sized viewport so lazy-loaded product grids render.
        web.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.EXACTLY),
        )
        web.layout(0, 0, 1080, 2400)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = MOBILE_UA
            loadsImagesAutomatically = false
            blockNetworkImage = true
        }
        fun read(view: WebView) = view.evaluateJavascript("document.documentElement.outerHTML") { raw ->
            done(runCatching { JSONTokener(raw).nextValue() as String }.getOrDefault(""))
        }
        web.webViewClient = object : WebViewClient() {
            var warming = warmUrl != null
            var earlyStarted = false

            // Trackers, ads, fonts and video are not needed to read prices; skipping them finishes the page sooner.
            override fun shouldInterceptRequest(view: WebView, req: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? =
                if (WebBlock.shouldBlock(req.url.toString())) android.webkit.WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
                else null

            // As soon as the results page starts drawing, look for prices; read once they stop changing,
            // without waiting for every picture and tracker to finish loading. (Not for scroll stores, which must scroll first.)
            override fun onPageCommitVisible(view: WebView, u: String) {
                if (warming || scroll || earlyStarted) return
                earlyStarted = true
                val start = android.os.SystemClock.uptimeMillis()
                val counts = mutableListOf<Int>()
                fun look() {
                    if (finished) return
                    view.evaluateJavascript(PageSettle.COUNT_PRICES_JS) { n ->
                        counts += n?.toIntOrNull() ?: 0
                        if (PageSettle.readyEarly(android.os.SystemClock.uptimeMillis() - start, counts)) read(view)
                        else handler.postDelayed({ look() }, PageSettle.STEP_MS)
                    }
                }
                handler.postDelayed({ look() }, PageSettle.STEP_MS)
            }

            override fun onPageFinished(view: WebView, u: String) {
                if (warming) { warming = false; view.loadUrl(url); return }
                handler.removeCallbacksAndMessages(null)
                if (scroll) view.evaluateJavascript(SCROLL_JS, null)
                // Look every half second until the prices stop changing (Jarir draws its results seconds after loading).
                val start = android.os.SystemClock.uptimeMillis() + (if (scroll) SCROLL_MS else 0L)
                val counts = mutableListOf<Int>()
                fun look() {
                    if (finished) return
                    view.evaluateJavascript(PageSettle.COUNT_PRICES_JS) { n ->
                        counts += n?.toIntOrNull() ?: 0
                        if (PageSettle.ready(android.os.SystemClock.uptimeMillis() - start, counts)) read(view)
                        else handler.postDelayed({ look() }, PageSettle.STEP_MS)
                    }
                }
                handler.postDelayed({ look() }, (if (scroll) SCROLL_MS else 0L) + PageSettle.STEP_MS)
            }
        }
        cont.invokeOnCancellation { handler.post { if (!finished) { finished = true; web.stopLoading(); web.destroy() } } }
        web.loadUrl(warmUrl ?: url)
    }

    private companion object {
        const val SCROLL_MS = 4_000L
        // Steps down the page so lazily drawn product cards render, then returns to the top.
        const val SCROLL_JS = "(function(){var y=0,t=setInterval(function(){y+=500;window.scrollTo(0,y);" +
            "window.dispatchEvent(new Event('scroll'));if(y>document.documentElement.scrollHeight){clearInterval(t);window.scrollTo(0,0);}},150);})()"
    }
}
