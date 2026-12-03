package com.ilukezippo.wainah.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.InputChip
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.core.recipe.Category
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.recipe.inCategory
import com.ilukezippo.wainah.core.recipe.matchingName
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import com.ilukezippo.wainah.ui.StoreLogo
import com.ilukezippo.wainah.ui.displayName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    stores: List<StoreRecipe>,
    categories: List<Category>,
    onSearch: (query: String, categoryId: String?) -> Unit,
    onOpenStore: (StoreRecipe) -> Unit,
    onSettings: () -> Unit,
    history: List<String> = emptyList(),
    savedCount: Int = 0,
    onSaved: () -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf<String?>(null) }
    var storeMode by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val shown = stores.inCategory(tab).let { if (storeMode) it.matchingName(query) else it }
    val tabName = categories.firstOrNull { it.id == tab }?.displayName()
    fun submit() {
        keyboard?.hide()
        if (!storeMode && query.isNotBlank()) onSearch(query.trim(), tab)
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
            actions = {
                IconButton(onClick = onSaved) {
                    androidx.compose.material3.BadgedBox(badge = { if (savedCount > 0) androidx.compose.material3.Badge { Text(savedCount.toString()) } }) {
                        Icon(Icons.Outlined.FavoriteBorder, stringResource(R.string.saved))
                    }
                }
                IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings)) }
            },
        )
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                listOf(false to R.string.mode_products, true to R.string.mode_stores).forEachIndexed { i, (m, label) ->
                    SegmentedButton(selected = storeMode == m, onClick = { storeMode = m },
                        shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(stringResource(label)) }
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text(when {
                    storeMode -> stringResource(R.string.search_stores_hint)
                    tabName != null -> stringResource(R.string.search_hint_in, tabName)
                    else -> stringResource(R.string.search_hint)
                }) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.clear)) } },
                singleLine = true, shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
            // Recent searches (filtered by what is typed); tap to search again.
            val recent = if (storeMode) emptyList() else history.filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) }.take(8)
            if (recent.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.recent_searches), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (query.isBlank()) TextButton(onClick = onClearHistory) { Text(stringResource(R.string.clear)) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { h ->
                        InputChip(selected = false, onClick = { query = h; keyboard?.hide(); onSearch(h, tab) }, label = { Text(h) },
                            trailingIcon = { Icon(Icons.Filled.Close, stringResource(R.string.clear),
                                Modifier.size(16.dp).clickable { onRemoveHistory(h) }) })
                    }
                }
            }
            val all = listOf<Category?>(null) + categories
            ScrollableTabRow(
                selectedTabIndex = all.indexOfFirst { it?.id == tab }.coerceAtLeast(0),
                edgePadding = 12.dp, containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                all.forEach { c ->
                    Tab(selected = c?.id == tab, onClick = { tab = c?.id },
                        text = { Text(c?.displayName() ?: stringResource(R.string.all)) })
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(92.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.no_stores), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp), textAlign = TextAlign.Center)
                }
                section(R.string.local_stores, shown.filter { it.group == Group.LOCAL }, onOpenStore)
                section(R.string.international_stores, shown.filter { it.group == Group.INTERNATIONAL }, onOpenStore)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.grid.LazyGridScope.section(
    title: Int, stores: List<StoreRecipe>, onOpen: (StoreRecipe) -> Unit,
) {
    if (stores.isEmpty()) return
    item(span = { GridItemSpan(maxLineSpan) }) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp))
    }
    items(stores, key = { it.id }) { s ->
        Column(
            Modifier.clickable { onOpen(s) }.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StoreLogo(s, 60.dp)
            Spacer(Modifier.height(6.dp))
            Text(s.displayName(), style = MaterialTheme.typography.labelMedium, maxLines = 2,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}
