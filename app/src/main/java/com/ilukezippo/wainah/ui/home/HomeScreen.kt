package com.ilukezippo.wainah.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import com.ilukezippo.wainah.core.share.firstUrl
import com.ilukezippo.wainah.data.StoreSort
import com.ilukezippo.wainah.data.StoreView
import com.ilukezippo.wainah.data.sortStores
import com.ilukezippo.wainah.ui.isArabic
import com.ilukezippo.wainah.ui.results.PayLaterMark
import com.ilukezippo.wainah.ui.results.ProductResults
import com.ilukezippo.wainah.ui.results.ResultsViewModel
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
    vm: ResultsViewModel,
    onSearched: (query: String) -> Unit,
    onOpenStore: (StoreRecipe) -> Unit,
    onOpen: (url: String, title: String) -> Unit,
    onSettings: () -> Unit,
    history: List<String> = emptyList(),
    savedCount: Int = 0,
    onSaved: () -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    view: StoreView = StoreView.GRID,
    sort: StoreSort = StoreSort.DEFAULT,
    onView: (StoreView) -> Unit = {},
    onSort: (StoreSort) -> Unit = {},
    pinned: Set<String> = emptySet(),
    onTogglePin: (String) -> Unit = {},
    sharedText: String? = null,
    resolveShared: suspend (String) -> String? = { null },
    onSharedHandled: () -> Unit = {},
    /** Screenshots: open on the Stores tab / with the results filters open. */
    startInStores: Boolean = false,
    startFiltersOpen: Boolean = false,
) {
    // Starts with the current search, if there is one (e.g. opened from a share or a notification).
    var productQuery by rememberSaveable { mutableStateOf(vm.textFlow.value) }
    var storeQuery by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf<String?>(null) }
    var storeMode by rememberSaveable { mutableStateOf(startInStores) }
    // Products and Stores keep their own text in the shared search box.
    val query = if (storeMode) storeQuery else productQuery
    fun setQuery(v: String) { if (storeMode) storeQuery = v else productQuery = v }
    val searched by vm.textFlow.collectAsState()
    val showingResults = !storeMode && searched.isNotEmpty()
    val keyboard = LocalSoftwareKeyboardController.current
    val arabic = isArabic()
    val shown = sortStores(stores.inCategory(tab).let { if (storeMode) it.matchingName(query) else it }, sort, arabic)
    val tabName = categories.firstOrNull { it.id == tab }?.displayName()
    fun runSearch(text: String) {
        keyboard?.hide()
        if (text.isBlank()) return
        productQuery = text
        vm.search(text.trim(), tab)
        onSearched(text.trim())
    }
    BackHandler(enabled = showingResults) { vm.clear() }
    // Something was shared to the app: search for it.
    LaunchedEffect(sharedText) {
        val t = sharedText ?: return@LaunchedEffect
        storeMode = false
        productQuery = firstUrl(t)?.substringAfter("://")?.substringBefore('/') ?: t   // shown while the link is read
        val q = resolveShared(t)
        if (q != null) runSearch(q) else productQuery = ""
        onSharedHandled()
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
                value = query, onValueChange = { setQuery(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text(when {
                    storeMode -> stringResource(R.string.search_stores_hint)
                    tabName != null -> stringResource(R.string.search_hint_in, tabName)
                    else -> stringResource(R.string.search_hint)
                }) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty() || showingResults) IconButton(onClick = { setQuery(""); if (!storeMode) vm.clear() }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.clear))
                    }
                },
                singleLine = true, shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (storeMode) keyboard?.hide() else runSearch(query) }),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
            // Recent searches (filtered by what is typed); tap to search again.
            val recent = if (storeMode || (showingResults && query.trim() == searched)) emptyList()
                else history.filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) }.take(8)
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
                        InputChip(selected = false, onClick = { runSearch(h) }, label = { Text(h) },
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
                    Tab(selected = c?.id == tab, onClick = {
                        tab = c?.id
                        if (searched.isNotEmpty()) vm.search(searched, tab)   // same words, new category
                    }, text = { Text(c?.displayName() ?: stringResource(R.string.all)) })
                }
            }
            if (showingResults) {
                ProductResults(vm, onOpen, startFiltersOpen = startFiltersOpen)
                return@Column
            }
            if (!storeMode) {
                // Products tab before a search: no store grid, just what the search covers.
                Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Filled.Search, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    val n = stores.inCategory(tab).size
                    Text(stringResource(R.string.products_hint, pluralStringResource(R.plurals.stores_count, n, n)),
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
                return@Column
            }
            StoreTools(shown.size, view, sort, onView, onSort)
            if (view == StoreView.LIST) LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
                if (shown.isEmpty()) item { NoStores() }
                listSection(R.string.pinned, shown.filter { it.id in pinned }, pinned, onOpenStore, onTogglePin)
                listSection(R.string.local_stores, shown.filter { it.group == Group.LOCAL && it.id !in pinned }, pinned, onOpenStore, onTogglePin)
                listSection(R.string.international_stores, shown.filter { it.group == Group.INTERNATIONAL && it.id !in pinned }, pinned, onOpenStore, onTogglePin)
            } else LazyVerticalGrid(
                columns = GridCells.Adaptive(92.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { NoStores() }
                section(R.string.pinned, shown.filter { it.id in pinned }, pinned, onOpenStore, onTogglePin)
                section(R.string.local_stores, shown.filter { it.group == Group.LOCAL && it.id !in pinned }, pinned, onOpenStore, onTogglePin)
                section(R.string.international_stores, shown.filter { it.group == Group.INTERNATIONAL && it.id !in pinned }, pinned, onOpenStore, onTogglePin)
            }
        }
    }
}

@Composable
private fun NoStores() = Text(stringResource(R.string.no_stores), color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.fillMaxWidth().padding(top = 24.dp), textAlign = TextAlign.Center)

/** Store count, sort menu and grid/list switch for the Stores tab. */
@Composable
private fun StoreTools(count: Int, view: StoreView, sort: StoreSort, onView: (StoreView) -> Unit, onSort: (StoreSort) -> Unit) {
    var sortOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(pluralStringResource(R.plurals.stores_count, count, count), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { sortOpen = true }) {
                Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(storeSortLabel(sort))
            }
            DropdownMenu(sortOpen, { sortOpen = false }) {
                StoreSort.entries.forEach { o ->
                    DropdownMenuItem(text = { Text(storeSortLabel(o)) }, onClick = { onSort(o); sortOpen = false },
                        trailingIcon = { if (o == sort) Icon(Icons.Filled.Check, null) })
                }
            }
        }
        IconButton(onClick = { onView(if (view == StoreView.GRID) StoreView.LIST else StoreView.GRID) }) {
            Icon(if (view == StoreView.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                stringResource(if (view == StoreView.GRID) R.string.view_list else R.string.view_grid))
        }
    }
}

@Composable
private fun storeSortLabel(s: StoreSort) = stringResource(when (s) {
    StoreSort.DEFAULT -> R.string.sort_default
    StoreSort.NAME_AZ -> R.string.sort_az
    StoreSort.NAME_ZA -> R.string.sort_za
})

private fun androidx.compose.foundation.lazy.LazyListScope.listSection(
    title: Int, stores: List<StoreRecipe>, pinned: Set<String>, onOpen: (StoreRecipe) -> Unit, onPin: (String) -> Unit,
) {
    if (stores.isEmpty()) return
    item {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
    }
    items(stores, key = { it.id }) { s ->
        Row(Modifier.fillMaxWidth().clickable { onOpen(s) }.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            StoreLogo(s, 44.dp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.displayName(), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.homepage.substringAfter("://").removePrefix("www.").substringBefore('/'), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            s.payLater.forEach { Spacer(Modifier.width(4.dp)); PayLaterMark(it, 16.dp) }
            val on = s.id in pinned
            IconButton(onClick = { onPin(s.id) }) {
                Icon(if (on) Icons.Filled.Star else Icons.Outlined.StarBorder, stringResource(if (on) R.string.unpin else R.string.pin),
                    tint = if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.section(
    title: Int, stores: List<StoreRecipe>, pinned: Set<String>, onOpen: (StoreRecipe) -> Unit, onPin: (String) -> Unit,
) {
    if (stores.isEmpty()) return
    item(span = { GridItemSpan(maxLineSpan) }) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp))
    }
    items(stores, key = { it.id }) { s ->
        // Long-press pins / unpins the store.
        Column(
            Modifier.combinedClickable(onClick = { onOpen(s) }, onLongClick = { onPin(s.id) }).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                StoreLogo(s, 60.dp)
                if (s.id in pinned) Icon(Icons.Filled.Star, stringResource(R.string.pinned), tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(s.displayName(), style = MaterialTheme.typography.labelMedium, maxLines = 2,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}
