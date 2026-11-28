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

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val disabledStores: Set<String> = emptySet(),
    val lastUpdateCheck: Long = 0,
)

private val Context.store by preferencesDataStore("settings")

class AppSettings(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme")
    private val kDisabled = stringSetPreferencesKey("disabled_stores")
    private val kUpdate = longPreferencesKey("last_update_check")

    val flow: Flow<Settings> = context.store.data.map { p ->
        Settings(
            theme = runCatching { ThemeMode.valueOf(p[kTheme] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            disabledStores = p[kDisabled].orEmpty(),
            lastUpdateCheck = p[kUpdate] ?: 0,
        )
    }

    suspend fun setTheme(t: ThemeMode) = context.store.edit { it[kTheme] = t.name }
    suspend fun setStoreEnabled(id: String, enabled: Boolean) = context.store.edit {
        val cur = it[kDisabled].orEmpty()
        it[kDisabled] = if (enabled) cur - id else cur + id
    }
    suspend fun setLastUpdateCheck(t: Long) = context.store.edit { it[kUpdate] = t }
}
