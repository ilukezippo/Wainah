package com.ilukezippo.wainah.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedTextField
import com.ilukezippo.wainah.core.recipe.matchingName
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.ilukezippo.wainah.BuildConfig
import com.ilukezippo.wainah.GITHUB_URL
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.app
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.data.Settings
import com.ilukezippo.wainah.data.ThemeMode
import com.ilukezippo.wainah.ui.StoreLogo
import com.ilukezippo.wainah.ui.rememberNotificationPermission
import com.ilukezippo.wainah.ui.displayName
import com.ilukezippo.wainah.update.UpdateChecker
import com.ilukezippo.wainah.update.UpdateInfo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onUpdate: (UpdateInfo) -> Unit) {
    val context = LocalContext.current
    val app = context.app
    val settings by app.settings.flow.collectAsState(initial = Settings())
    val version by app.recipesVersion.collectAsState()
    val stores = remember(version) { app.recipes.current() }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var storeSearch by remember { mutableStateOf("") }
    val shownStores = stores.matchingName(storeSearch)
    val uri = LocalUriHandler.current
    val updated = stringResource(R.string.store_list_updated)
    val current = stringResource(R.string.store_list_current)
    val upToDate = stringResource(R.string.up_to_date)
    val checking = stringResource(R.string.checking)

    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.settings)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Header(R.string.theme) }
            item {
                val modes = listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.DARK to R.string.theme_dark, ThemeMode.LIGHT to R.string.theme_light)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, (m, label) ->
                        SegmentedButton(selected = settings.theme == m, onClick = { scope.launch { app.settings.setTheme(m) } },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(stringResource(label)) }
                    }
                }
            }
            item { Header(R.string.language) }
            item {
                val cur = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                val langs = listOf("" to stringResource(R.string.language_system), "en" to "English", "ar" to "العربية")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    langs.forEachIndexed { i, (tag, label) ->
                        SegmentedButton(selected = cur.startsWith(tag) && (tag.isNotEmpty() || cur.isEmpty()),
                            onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
                            shape = SegmentedButtonDefaults.itemShape(i, langs.size)) { Text(label) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { message = checking; scope.launch { message = if (app.refreshStoreList()) updated else current } }) {
                        Text(stringResource(R.string.refresh_store_list))
                    }
                    OutlinedButton(onClick = {
                        message = checking
                        scope.launch {
                            val u = UpdateChecker(app.http).check(BuildConfig.VERSION_NAME)
                            message = if (u == null) upToDate else null
                            u?.let(onUpdate)
                        }
                    }) { Text(stringResource(R.string.check_updates)) }
                }
            }
            message?.let { m -> item { Text(m, color = MaterialTheme.colorScheme.primary) } }
            item { HorizontalDivider() }
            item {
                val askNotify = rememberNotificationPermission()
                Row(Modifier.fillMaxWidth().clickable { scope.launch { app.settings.setPriceAlerts(!settings.priceAlerts) } },
                    verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.price_alerts), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.price_alerts_hint), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(settings.priceAlerts, { on -> scope.launch { app.settings.setPriceAlerts(on) }; if (on) askNotify() })
                }
            }
            item { HorizontalDivider() }
            item { Header(R.string.enabled_stores) }
            item {
                Text(stringResource(R.string.enabled_count, stores.count { it.id !in settings.disabledStores }, stores.size),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                OutlinedTextField(storeSearch, { storeSearch = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_stores_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (storeSearch.isNotEmpty()) IconButton(onClick = { storeSearch = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.clear)) } },
                    shape = RoundedCornerShape(28.dp))
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { scope.launch { app.settings.setStoresEnabled(shownStores.map { it.id }, true) } },
                        label = { Text(stringResource(R.string.all)) }, leadingIcon = { Icon(Icons.Filled.DoneAll, null, Modifier.size(18.dp)) })
                    AssistChip(onClick = { scope.launch { app.settings.setStoresEnabled(shownStores.map { it.id }, false) } },
                        label = { Text(stringResource(R.string.select_none)) }, leadingIcon = { Icon(Icons.Filled.RemoveDone, null, Modifier.size(18.dp)) })
                }
            }
            for (g in listOf(Group.LOCAL, Group.INTERNATIONAL)) {
                val part = shownStores.filter { it.group == g }
                if (part.isEmpty()) continue
                item {
                    Text(stringResource(if (g == Group.LOCAL) R.string.local_stores else R.string.international_stores),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(part, key = { it.id }) { s ->
                    val on = s.id !in settings.disabledStores
                    Row(Modifier.fillMaxWidth().clickable { scope.launch { app.settings.setStoreEnabled(s.id, !on) } },
                        verticalAlignment = Alignment.CenterVertically) {
                        StoreLogo(s, 32.dp); Spacer(Modifier.width(12.dp))
                        Text(s.displayName(), Modifier.weight(1f))
                        Switch(on, { scope.launch { app.settings.setStoreEnabled(s.id, it) } })
                    }
                }
            }
            item { HorizontalDivider() }
            item { Header(R.string.about) }
            item { Text("${stringResource(R.string.app_name)} — ${stringResource(R.string.version, BuildConfig.VERSION_NAME)}") }
            item { Text(stringResource(R.string.github), color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { uri.openUri(GITHUB_URL) }) }
        }
    }
}

@Composable
private fun Header(res: Int) =
    Text(stringResource(res), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
