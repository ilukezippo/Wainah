package com.ilukezippo.wainah

import android.app.Application
import android.content.Context
import com.ilukezippo.wainah.core.price.CurrencyConverter
import com.ilukezippo.wainah.core.price.fetchRates
import com.ilukezippo.wainah.core.price.parseRates
import com.ilukezippo.wainah.core.recipe.KeyValueStore
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.recipe.RecipeRepository
import com.ilukezippo.wainah.core.search.FallbackFetcher
import com.ilukezippo.wainah.core.search.HttpStoreFetcher
import com.ilukezippo.wainah.core.search.SearchEngine
import com.ilukezippo.wainah.core.search.withBrowserHeaders
import com.ilukezippo.wainah.data.AppSettings
import com.ilukezippo.wainah.web.WebViewFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

const val RECIPES_URL = "https://raw.githubusercontent.com/ilukezippo/Wainah/main/recipes/stores.json"
const val GITHUB_URL = "https://github.com/ilukezippo/Wainah"

open class WainahApp : Application(), coil.ImageLoaderFactory {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var http: OkHttpClient private set
    lateinit var settings: AppSettings private set
    lateinit var recipes: RecipeRepository private set
    lateinit var engine: SearchEngine private set
    private val _converter = MutableStateFlow(CurrencyConverter.KWD_ONLY)
    val converter: StateFlow<CurrencyConverter> = _converter
    private val _recipesVersion = MutableStateFlow(0)
    /** Bumps whenever the store list changes, so screens re-read it. */
    val recipesVersion: StateFlow<Int> = _recipesVersion
    /** Text or a link shared to the app, waiting to be searched. */
    val sharedText = MutableStateFlow<String?>(null)
    /** A product page to open (from a price-alert notification): url to title. */
    val openRequest = MutableStateFlow<Pair<String, String>?>(null)

    override fun onCreate() {
        super.onCreate()
        com.ilukezippo.wainah.alerts.PriceWatchWorker.schedule(this)
        http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true).build()
        settings = AppSettings(this)
        val prefs = getSharedPreferences("cache", Context.MODE_PRIVATE)
        val kv = object : KeyValueStore {
            override fun get(k: String) = prefs.getString(k, null)
            override fun put(k: String, v: String) { prefs.edit().putString(k, v).apply() }
        }
        recipes = RecipeRepository(
            bundled = { assets.open("stores.json").bufferedReader().use { it.readText() } },
            remote = { downloadText(RECIPES_URL) },
            cache = kv,
        )
        val httpFetcher = HttpStoreFetcher(http)
        val web = WebViewFetcher(this)
        engine = SearchEngine(
            mapOf(Method.API to httpFetcher, Method.HTML to FallbackFetcher(httpFetcher, web), Method.WEBVIEW to web),
            clock = System::currentTimeMillis,
        )
        _recipesVersion.value = recipes.version()
        appScope.launch { refreshStoreList() }
        appScope.launch { loadRates(prefs) }
    }

    override fun newImageLoader(): coil.ImageLoader = coil.ImageLoader.Builder(this)
        .okHttpClient {
            http.newBuilder()
                .addInterceptor { chain -> chain.proceed(chain.request().withBrowserHeaders()) }
                .build()
        }
        // New folder: drops pictures saved by older builds (Tbark's AVIF files fetched before test8).
        .diskCache { coil.disk.DiskCache.Builder().directory(cacheDir.resolve("pictures_v2")).maxSizeBytes(100L * 1024 * 1024).build() }
        .crossfade(true)
        .build()

    suspend fun refreshStoreList(): Boolean {
        val changed = recipes.refresh()
        if (changed) _recipesVersion.value = recipes.version()
        return changed
    }

    private suspend fun loadRates(prefs: android.content.SharedPreferences) {
        prefs.getString("rates", null)?.let(::parseRates)?.let { _converter.value = CurrencyConverter(it) }
        val age = System.currentTimeMillis() - prefs.getLong("rates_at", 0)
        if (age < 24 * 3600_000L && prefs.contains("rates")) return
        val body = downloadText(com.ilukezippo.wainah.core.price.RATES_URL) ?: return
        val rates = parseRates(body) ?: return
        prefs.edit().putString("rates", body).putLong("rates_at", System.currentTimeMillis()).apply()
        _converter.value = CurrencyConverter(rates)
    }

    suspend fun downloadText(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
        }.getOrNull()
    }
}

val Context.app: WainahApp get() = applicationContext as WainahApp
