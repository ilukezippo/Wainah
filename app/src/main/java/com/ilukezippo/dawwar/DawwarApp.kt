package com.ilukezippo.dawwar

import android.app.Application
import android.content.Context
import com.ilukezippo.dawwar.core.price.CurrencyConverter
import com.ilukezippo.dawwar.core.price.fetchRates
import com.ilukezippo.dawwar.core.price.parseRates
import com.ilukezippo.dawwar.core.recipe.KeyValueStore
import com.ilukezippo.dawwar.core.recipe.Method
import com.ilukezippo.dawwar.core.recipe.RecipeRepository
import com.ilukezippo.dawwar.core.search.FallbackFetcher
import com.ilukezippo.dawwar.core.search.HttpStoreFetcher
import com.ilukezippo.dawwar.core.search.SearchEngine
import com.ilukezippo.dawwar.data.AppSettings
import com.ilukezippo.dawwar.web.WebViewFetcher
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

const val RECIPES_URL = "https://raw.githubusercontent.com/ilukezippo/Dawwar/main/recipes/stores.json"
const val GITHUB_URL = "https://github.com/ilukezippo/Dawwar"

class DawwarApp : Application() {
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

    override fun onCreate() {
        super.onCreate()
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

    suspend fun refreshStoreList(): Boolean {
        val changed = recipes.refresh()
        if (changed) _recipesVersion.value = recipes.version()
        return changed
    }

    private suspend fun loadRates(prefs: android.content.SharedPreferences) {
        prefs.getString("rates", null)?.let(::parseRates)?.let { _converter.value = CurrencyConverter(it) }
        val age = System.currentTimeMillis() - prefs.getLong("rates_at", 0)
        if (age < 24 * 3600_000L && prefs.contains("rates")) return
        val body = downloadText(com.ilukezippo.dawwar.core.price.RATES_URL) ?: return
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

val Context.app: DawwarApp get() = applicationContext as DawwarApp
