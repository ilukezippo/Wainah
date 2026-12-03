package com.ilukezippo.wainah.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, DARK, LIGHT }
enum class StoreView { GRID, LIST }
enum class StoreSort { DEFAULT, NAME_AZ, NAME_ZA }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val disabledStores: Set<String> = emptySet(),
    val lastUpdateCheck: Long = 0,
    val history: List<String> = emptyList(),
    val saved: List<SavedItem> = emptyList(),
    val storeView: StoreView = StoreView.GRID,
    val storeSort: StoreSort = StoreSort.DEFAULT,
    val pinnedStores: Set<String> = emptySet(),
    val priceAlerts: Boolean = true,
)

private val Context.store by preferencesDataStore("settings")

class AppSettings(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme")
    private val kDisabled = stringSetPreferencesKey("disabled_stores")
    private val kUpdate = longPreferencesKey("last_update_check")
    private val kHistory = stringPreferencesKey("history")
    private val kSaved = stringPreferencesKey("saved")
    private val kView = stringPreferencesKey("store_view")
    private val kSort = stringPreferencesKey("store_sort")
    private val kPinned = stringSetPreferencesKey("pinned_stores")
    private val kAlerts = androidx.datastore.preferences.core.booleanPreferencesKey("price_alerts")

    val flow: Flow<Settings> = context.store.data.map { p ->
        Settings(
            theme = runCatching { ThemeMode.valueOf(p[kTheme] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            disabledStores = p[kDisabled].orEmpty(),
            lastUpdateCheck = p[kUpdate] ?: 0,
            history = p[kHistory].orEmpty().split('\n').filter { it.isNotBlank() },
            saved = decodeSaved(p[kSaved]),
            storeView = runCatching { StoreView.valueOf(p[kView] ?: "GRID") }.getOrDefault(StoreView.GRID),
            storeSort = runCatching { StoreSort.valueOf(p[kSort] ?: "DEFAULT") }.getOrDefault(StoreSort.DEFAULT),
            pinnedStores = p[kPinned].orEmpty(),
            priceAlerts = p[kAlerts] ?: true,
        )
    }

    suspend fun setTheme(t: ThemeMode) = context.store.edit { it[kTheme] = t.name }
    suspend fun setStoreEnabled(id: String, enabled: Boolean) = context.store.edit {
        val cur = it[kDisabled].orEmpty()
        it[kDisabled] = if (enabled) cur - id else cur + id
    }
    suspend fun setStoresEnabled(ids: Collection<String>, enabled: Boolean) = context.store.edit {
        val cur = it[kDisabled].orEmpty()
        it[kDisabled] = if (enabled) cur - ids.toSet() else cur + ids
    }
    suspend fun addHistory(query: String) = context.store.edit {
        it[kHistory] = pushHistory(it[kHistory].orEmpty().split('\n').filter { q -> q.isNotBlank() }, query.replace('\n', ' ')).joinToString("\n")
    }
    suspend fun removeHistory(query: String) = context.store.edit {
        it[kHistory] = it[kHistory].orEmpty().split('\n').filter { q -> q.isNotBlank() && q != query }.joinToString("\n")
    }
    suspend fun clearHistory() = context.store.edit { it.remove(kHistory) }
    suspend fun toggleSaved(item: SavedItem) = context.store.edit { it[kSaved] = encodeSaved(com.ilukezippo.wainah.data.toggleSaved(decodeSaved(it[kSaved]), item)) }
    suspend fun setStoreView(v: StoreView) = context.store.edit { it[kView] = v.name }
    suspend fun setStoreSort(v: StoreSort) = context.store.edit { it[kSort] = v.name }
    suspend fun togglePinned(id: String) = context.store.edit {
        val cur = it[kPinned].orEmpty(); it[kPinned] = if (id in cur) cur - id else cur + id
    }
    suspend fun setPriceAlerts(on: Boolean) = context.store.edit { it[kAlerts] = on }
    /** Changes the saved list in one step (the daily check writes back what it found). */
    suspend fun updateSaved(f: (List<SavedItem>) -> List<SavedItem>) = context.store.edit { it[kSaved] = encodeSaved(f(decodeSaved(it[kSaved]))) }
    suspend fun setLastUpdateCheck(t: Long) = context.store.edit { it[kUpdate] = t }
}
