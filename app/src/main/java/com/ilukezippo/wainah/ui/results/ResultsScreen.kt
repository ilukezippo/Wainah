package com.ilukezippo.wainah.ui.results

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.core.extract.buildSearchUrl
import com.ilukezippo.wainah.core.recipe.Category
import com.ilukezippo.wainah.core.recipe.Group
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.results.RankedResult
import com.ilukezippo.wainah.core.results.ResultsQuery
import com.ilukezippo.wainah.core.results.SortBy
import com.ilukezippo.wainah.core.search.StockStatus
import com.ilukezippo.wainah.core.search.StoreStatus
import com.ilukezippo.wainah.ui.StoreLogo
import com.ilukezippo.wainah.ui.displayName
import com.ilukezippo.wainah.ui.kwd
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedButton
import com.ilukezippo.wainah.app
import com.ilukezippo.wainah.core.results.storeRows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import java.math.BigDecimal

/** Product results shown on the home screen under the search box, with the filters inline above them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductResults(vm: ResultsViewModel, onOpen: (url: String, title: String) -> Unit, modifier: Modifier = Modifier,
                   startFiltersOpen: Boolean = false) {
    val s by vm.state.collectAsState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // "Pinned" follows the user's own scrolling only: new results merge in while the user is at the top.
    var pinned by remember { mutableStateOf(true) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress to (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < 40) }
            .collect { (scrolling, top) -> if (scrolling) pinned = top }
    }
    LaunchedEffect(pinned) { vm.setAtTop(pinned) }
    var showStatus by remember { mutableStateOf(false) }
    var filtersOpen by rememberSaveable { mutableStateOf(startFiltersOpen) }
    var storesOpen by rememberSaveable { mutableStateOf(true) }
    var storeSearch by rememberSaveable { mutableStateOf("") }
    var withResults by rememberSaveable { mutableStateOf(true) }
    val byId = remember(vm.stores) { vm.stores.associateBy { it.id } }
    val q = s.query
    val app = androidx.compose.ui.platform.LocalContext.current.app
    val settings by app.settings.flow.collectAsState(initial = com.ilukezippo.wainah.data.Settings())
    val savedUrls = remember(settings.saved) { settings.saved.map { it.url }.toSet() }
    val askNotify = com.ilukezippo.wainah.ui.rememberNotificationPermission()
    fun toggleSave(r: RankedResult) {
        if (r.result.url !in savedUrls && settings.priceAlerts) askNotify()
        scope.launch { app.settings.toggleSaved(r.result.toSaved()) }
    }
    val allIds = remember(vm.stores) { vm.stores.map { it.id }.toSet() }
    val selected = q.storeIds?.intersect(allIds) ?: allIds   // ids from another category don't count
    val groups = remember(s.visible, q.groupSame) { if (q.groupSame) com.ilukezippo.wainah.core.results.groupResults(s.visible) else emptyList() }
    fun setStores(ids: Set<String>) = vm.setQuery(q.copy(storeIds = if (ids.containsAll(allIds)) null else ids))

    Box(modifier.fillMaxSize()) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 16.dp)) {
            item(key = "status") {
                var now by remember { mutableStateOf(System.currentTimeMillis()) }
                LaunchedEffect(s.finished, s.startedAt) { while (!s.finished) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(250) } }
                Column(Modifier.fillMaxWidth().clickable { showStatus = true }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(modifier = Modifier.weight(1f), text = 
                        if (s.finished) stringResource(R.string.search_done,
                            pluralStringResource(R.plurals.results_count, s.visible.size, s.visible.size),
                            pluralStringResource(R.plurals.stores_count, s.total, s.total))
                        else stringResource(R.string.searching_progress, s.done, pluralStringResource(R.plurals.stores_count, s.total, s.total)),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (s.finished) Icon(Icons.Filled.Timer, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    else androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(formatClock(s.elapsedMs(now)), style = MaterialTheme.typography.labelLarge,
                        color = if (s.finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                    if (!s.finished) LinearProgressIndicator(
                        progress = { if (s.total == 0) 0f else s.done / s.total.toFloat() },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
            item(key = "filters-bar") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val active = q.activeFilterCount()
                    FilterChip(selected = filtersOpen || active > 0, onClick = { filtersOpen = !filtersOpen },
                        leadingIcon = { Icon(Icons.Filled.Tune, null, Modifier.size(18.dp)) },
                        label = { Text(stringResource(R.string.filters) + if (active > 0) " ($active)" else "") },
                        trailingIcon = { Icon(if (filtersOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(18.dp)) })
                    if (active > 0) TextButton(onClick = { vm.setQuery(ResultsQuery(sort = q.sort)) }) { Text(stringResource(R.string.reset)) }
                    Spacer(Modifier.weight(1f))
                    Box {
                        var sortOpen by remember { mutableStateOf(false) }
                        FilterChip(selected = false, onClick = { sortOpen = true },
                            leadingIcon = { Icon(Icons.Filled.Sort, null, Modifier.size(18.dp)) },
                            label = { Text(sortLabel(q.sort), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = { Icon(Icons.Filled.ExpandMore, null, Modifier.size(18.dp)) })
                        DropdownMenu(sortOpen, { sortOpen = false }) {
                            SortBy.entries.forEach { sb ->
                                DropdownMenuItem(text = { Text(sortLabel(sb)) }, onClick = { vm.setQuery(q.copy(sort = sb)); sortOpen = false },
                                    leadingIcon = { if (q.sort == sb) Icon(Icons.Filled.Check, null) })
                            }
                        }
                    }
                }
            }
            if (filtersOpen) {
                item(key = "stores-head") {
                    Row(Modifier.fillMaxWidth().clickable { storesOpen = !storesOpen }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.stores), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text("${selected.size} / ${allIds.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Icon(if (storesOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                    }
                }
                if (storesOpen) {
                    item(key = "stores-tools") {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(storeSearch, { storeSearch = it }, Modifier.fillMaxWidth(), singleLine = true,
                                placeholder = { Text(stringResource(R.string.search_stores_hint)) },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                trailingIcon = { if (storeSearch.isNotEmpty()) IconButton(onClick = { storeSearch = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.clear)) } },
                                shape = RoundedCornerShape(28.dp))
                            val shown = storeRows(vm.stores, s.statuses, storeSearch, withResults).map { it.store.id }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { setStores(selected + shown) }, label = { Text(stringResource(R.string.all)) },
                                    leadingIcon = { Icon(Icons.Filled.DoneAll, null, Modifier.size(18.dp)) })
                                AssistChip(onClick = { setStores(selected - shown.toSet()) }, label = { Text(stringResource(R.string.select_none)) },
                                    leadingIcon = { Icon(Icons.Filled.RemoveDone, null, Modifier.size(18.dp)) })
                                FilterChip(selected = withResults, onClick = { withResults = !withResults }, label = { Text(stringResource(R.string.with_results)) })
                            }
                        }
                    }
                    items(storeRows(vm.stores, s.statuses, storeSearch, withResults), key = { "st-" + it.store.id }) { row ->
                        val st = row.store
                        Row(Modifier.fillMaxWidth().clickable { setStores(if (st.id in selected) selected - st.id else selected + st.id) }.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(st.id in selected, { setStores(if (it) selected + st.id else selected - st.id) })
                            StoreLogo(st, 28.dp); Spacer(Modifier.width(10.dp))
                            Text(st.displayName(), Modifier.weight(1f))
                            val n = row.count
                            if (n != null) Text(if (n > 0) n.toString() else "–", style = MaterialTheme.typography.labelLarge,
                                color = if (n > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 8.dp))
                            s.storeMs[st.id]?.let { ms -> Text(formatStoreTime(ms), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp)) }
                        }
                    }
                }
                item(key = "filters-panel") {
                    FilterPanel(q, vm.stores, onChange = vm::setQuery)
                }
                item(key = "filters-end") { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            }
            when {
                s.visible.isEmpty() && !s.finished -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                s.visible.isEmpty() && s.allFailed -> item(key = "failed") { Empty(Icons.Filled.ErrorOutline, stringResource(R.string.all_failed), null) }
                s.visible.isEmpty() -> item(key = "none") { Empty(Icons.Filled.SearchOff, stringResource(R.string.no_results), stringResource(R.string.no_results_hint)) }
                q.groupSame -> items(groups, key = { "g|" + it.best.result.storeId + "|" + it.best.result.url }) { g ->
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
                        GroupCard(g, byId, savedUrls, onToggleSave = { r -> toggleSave(r) }, onOpen = onOpen)
                    }
                }
                else -> items(s.visible, key = { it.result.storeId + "|" + it.result.url }) { r ->
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
                        ResultCard(r, byId[r.result.storeId], saved = r.result.url in savedUrls,
                            onToggleSave = { toggleSave(r) }) { onOpen(r.result.url, r.result.name) }
                    }
                }
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = s.pending > 0, modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
            enter = slideInVertically() + fadeIn(), exit = slideOutVertically() + fadeOut(),
        ) {
            Button(onClick = { vm.showPending(); scope.launch { list.animateScrollToItem(0) } }, shape = RoundedCornerShape(50)) {
                Icon(Icons.Filled.ArrowUpward, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(pluralStringResource(R.plurals.new_results, s.pending, s.pending))
            }
        }
    }
    if (showStatus) ModalBottomSheet(onDismissRequest = { showStatus = false }) {
        Text(stringResource(R.string.store_status), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
        val retry = remember(s.statuses) { vm.retryableCount() }
        if (retry > 0 && s.finished) OutlinedButton(onClick = { vm.retryFailed() }, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.retry_failed, retry))
        }
        val byId = remember(vm.stores) { vm.stores.associateBy { it.id } }
        val ordered = remember(s.statuses, s.storeMs) { slowestFirst(vm.stores.map { it.id }, s.statuses, s.storeMs).mapNotNull { byId[it] } }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(ordered, key = { it.id }) { store ->
                val st = s.statuses[store.id] ?: StoreStatus.Searching
                val canOpen = st is StoreStatus.LinkOnly || st is StoreStatus.Blocked || st is StoreStatus.Failed || st is StoreStatus.Done
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = canOpen) { showStatus = false; onOpen(store.buildSearchUrl(vm.text), store.nameEn) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoreLogo(store, 32.dp); Spacer(Modifier.width(12.dp))
                    Text(store.displayName(), Modifier.weight(1f))
                    s.storeMs[store.id]?.let { ms -> Text(formatStoreTime(ms), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 10.dp)) }
                    StatusLabel(st)
                }
            }
        }
    }
}

/** Filters laid out inline: show, pay later, price. (Stores are the list above; sort is its own menu on the bar.) */
@Composable
private fun FilterPanel(q: ResultsQuery, stores: List<StoreRecipe>, onChange: (ResultsQuery) -> Unit) {
    val providers = remember(stores) { stores.flatMap { it.payLater }.distinct().sortedBy { payLaterName(it) } }
    var min by remember { mutableStateOf(q.minKwd?.toPlainString().orEmpty()) }
    var max by remember { mutableStateOf(q.maxKwd?.toPlainString().orEmpty()) }
    LaunchedEffect(q.minKwd, q.maxKwd) {
        if (com.ilukezippo.wainah.data.parseAmount(min) != q.minKwd) min = q.minKwd?.toPlainString().orEmpty()
        if (com.ilukezippo.wainah.data.parseAmount(max) != q.maxKwd) max = q.maxKwd?.toPlainString().orEmpty()
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PanelLabel(R.string.show)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = q.inStockOnly, onClick = { onChange(q.copy(inStockOnly = !q.inStockOnly)) }, label = { Text(stringResource(R.string.in_stock_only)) })
            FilterChip(selected = q.exactOnly, onClick = { onChange(q.copy(exactOnly = !q.exactOnly)) }, label = { Text(stringResource(R.string.exact_only)) })
            FilterChip(selected = q.groupSame, onClick = { onChange(q.copy(groupSame = !q.groupSame)) }, label = { Text(stringResource(R.string.group_same)) })
            FilterChip(selected = q.hideAccessories, onClick = { onChange(q.copy(hideAccessories = !q.hideAccessories)) }, label = { Text(stringResource(R.string.hide_accessories)) })
            FilterChip(selected = q.group == Group.LOCAL, onClick = { onChange(q.copy(group = if (q.group == Group.LOCAL) null else Group.LOCAL)) }, label = { Text(stringResource(R.string.local_only)) })
            FilterChip(selected = q.group == Group.INTERNATIONAL, onClick = { onChange(q.copy(group = if (q.group == Group.INTERNATIONAL) null else Group.INTERNATIONAL)) }, label = { Text(stringResource(R.string.international_only)) })
        }
        if (providers.isNotEmpty()) {
            PanelLabel(R.string.pay_later)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                providers.forEach { id ->
                    FilterChip(selected = id in q.payLater, onClick = { onChange(q.copy(payLater = if (id in q.payLater) q.payLater - id else q.payLater + id)) },
                        label = { PayLaterMark(id, 20.dp) })
                }
            }
        }
        PanelLabel(R.string.price_range)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(min, { min = it; onChange(q.copy(minKwd = com.ilukezippo.wainah.data.parseAmount(it))) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.min_kwd)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(max, { max = it; onChange(q.copy(maxKwd = com.ilukezippo.wainah.data.parseAmount(it))) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.max_kwd)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
    }
}

@Composable
private fun PanelLabel(res: Int) = Text(stringResource(res), style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))

/** Filters that differ from the defaults (sort is shown separately). */
private fun ResultsQuery.activeFilterCount(): Int = listOf(inStockOnly, exactOnly, group != null, payLater.isNotEmpty(),
    minKwd != null || maxKwd != null, storeIds != null, hideAccessories, groupSame).count { it }

@Composable
private fun StatusLabel(st: StoreStatus) {
    val c = MaterialTheme.colorScheme
    when (st) {
        StoreStatus.Searching -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        is StoreStatus.Done -> if (st.count > 0) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, null, tint = c.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
            Text(pluralStringResource(R.plurals.results_count, st.count, st.count), color = c.primary)
        } else Text(stringResource(R.string.status_none), color = c.onSurfaceVariant)
        is StoreStatus.Failed -> Text("⚠ " + stringResource(R.string.status_failed), color = c.tertiary)
        StoreStatus.Blocked -> Text(stringResource(R.string.status_blocked) + " ↗", color = c.tertiary)
        StoreStatus.LinkOnly -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.status_link_only), color = c.primary); Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = c.primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Empty(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, hint: String?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun sortLabel(s: SortBy) = stringResource(when (s) {
    SortBy.RELEVANCE -> R.string.sort_relevance
    SortBy.PRICE_ASC -> R.string.sort_price_asc
    SortBy.PRICE_DESC -> R.string.sort_price_desc
    SortBy.STORE -> R.string.sort_store
})

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ResultCard(r: RankedResult, store: StoreRecipe?, saved: Boolean, onToggleSave: () -> Unit, onClick: () -> Unit) {
    val p = r.result
    var menu by remember { mutableStateOf(false) }
    Box {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).combinedClickable(onClick = onClick, onLongClick = { menu = true })) {
        Row(Modifier.padding(10.dp)) {
            // No address from the store: picture icon. Address but download failed: broken-picture icon (tells the two apart).
            var failed by remember(p.imageUrl) { mutableStateOf(false) }
            var why by remember(p.imageUrl) { mutableStateOf<String?>(null) }
            var showWhy by remember { mutableStateOf(false) }
            if (showWhy) androidx.compose.material3.AlertDialog(onDismissRequest = { showWhy = false },
                confirmButton = { TextButton(onClick = { showWhy = false }) { Text("OK") } },
                title = { Text(stringResource(R.string.picture_failed)) },
                text = { androidx.compose.foundation.text.selection.SelectionContainer { Text("${p.imageUrl}\n\n${why ?: "?"}", style = MaterialTheme.typography.bodySmall) } })
            Box(Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
                if (p.imageUrl == null) Icon(Icons.Filled.Image, null, Modifier.size(32.dp), tint = androidx.compose.ui.graphics.Color.LightGray)
                else if (failed) Icon(Icons.Filled.BrokenImage, stringResource(R.string.picture_failed),
                    Modifier.fillMaxSize().clickable { showWhy = true }.padding(32.dp), tint = androidx.compose.ui.graphics.Color.LightGray)
                AsyncImage(model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current).data(p.imageUrl)
                    .apply { store?.let { addHeader("Referer", it.homepage) } }.build(), contentDescription = null, contentScale = ContentScale.Fit,
                    onError = { val t = it.result.throwable; failed = true
                        why = generateSequence(t) { e -> e.cause }.take(3).joinToString("\n") { e -> e.javaClass.simpleName + ": " + (e.message ?: "") }
                        android.util.Log.w("Wainah", "picture failed: ${p.imageUrl}", t) },
                    onSuccess = { failed = false },
                    modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row {
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(if (saved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        stringResource(if (saved) R.string.unsave else R.string.save),
                        tint = if (saved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp).clip(RoundedCornerShape(50)).clickable(onClick = onToggleSave).padding(5.dp).size(22.dp))
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(priceText(r), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                    val old = p.oldPrice?.let { o -> if (p.currency.equals("KWD", true)) o else null }
                    if (old != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(old.kwd(), style = MaterialTheme.typography.bodySmall, textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The stock badge keeps its width; a long store name shortens with "…" instead.
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        store?.let {
                            StoreLogo(it, 18.dp); Spacer(Modifier.width(6.dp))
                            Text(it.displayName(), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        }
                        store?.payLater?.forEach { Spacer(Modifier.width(6.dp)); PayLaterMark(it, 18.dp) }
                    }
                    Spacer(Modifier.width(6.dp))
                    StockBadge(p.stock)
                }
            }
        }
    }
    ResultMenu(menu, { menu = false }, p.name, p.url, saved, onToggleSave, p.imageUrl)
    }
}

/** One product sold by several stores: the cheapest offer, then the other stores' prices (tap to expand). */
@Composable
private fun GroupCard(
    g: com.ilukezippo.wainah.core.results.ProductGroup, byId: Map<String, StoreRecipe>, savedUrls: Set<String>,
    onToggleSave: (RankedResult) -> Unit, onOpen: (String, String) -> Unit,
) {
    val best = g.best
    var open by rememberSaveable(best.result.url) { mutableStateOf(false) }
    Column {
        ResultCard(best, byId[best.result.storeId], saved = best.result.url in savedUrls, onToggleSave = { onToggleSave(best) }) {
            onOpen(best.result.url, best.result.name)
        }
        if (g.items.size > 1) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.in_stores_from, pluralStringResource(R.plurals.stores_count, g.storeCount, g.storeCount), priceText(best)),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
            }
            if (open) g.items.drop(1).forEach { r ->
                val st = byId[r.result.storeId]
                Row(Modifier.fillMaxWidth().clickable { onOpen(r.result.url, r.result.name) }.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    st?.let { StoreLogo(it, 22.dp); Spacer(Modifier.width(8.dp)) }
                    Text(st?.displayName() ?: r.result.storeId, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    StockBadge(r.result.stock); Spacer(Modifier.width(8.dp))
                    Text(priceText(r), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Long-press actions for a result: save, share, copy name, open in the phone's browser. */
@Composable
private fun ResultMenu(open: Boolean, onDismiss: () -> Unit, name: String, url: String, saved: Boolean, onToggleSave: () -> Unit, imageUrl: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val copied = stringResource(R.string.copied)
    DropdownMenu(open, onDismiss) {
        DropdownMenuItem(text = { Text(stringResource(if (saved) R.string.unsave else R.string.save)) },
            leadingIcon = { Icon(if (saved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null) },
            onClick = { onToggleSave(); onDismiss() })
        DropdownMenuItem(text = { Text(stringResource(R.string.share)) }, leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = { shareLink(context, name, url); onDismiss() })
        DropdownMenuItem(text = { Text(stringResource(R.string.copy_name)) }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
            onClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(name))
                android.widget.Toast.makeText(context, copied, android.widget.Toast.LENGTH_SHORT).show(); onDismiss()
            })
        DropdownMenuItem(text = { Text(stringResource(R.string.open_in_browser)) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
            onClick = { runCatching { uri.openUri(url) }; onDismiss() })
        if (imageUrl != null) DropdownMenuItem(text = { Text(stringResource(R.string.open_picture)) }, leadingIcon = { Icon(Icons.Filled.Image, null) },
            onClick = { runCatching { uri.openUri(imageUrl) }; onDismiss() })
    }
}

/** Opens the share sheet with a product's name and link. */
fun shareLink(context: android.content.Context, name: String, url: String) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, "$name\n$url")
    context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun com.ilukezippo.wainah.core.search.ProductResult.toSaved() = com.ilukezippo.wainah.data.SavedItem(
    storeId, name, price?.toPlainString(), currency, imageUrl, url, System.currentTimeMillis())

@Composable
private fun priceText(r: RankedResult): String {
    val kwd = stringResource(R.string.kwd)
    val conv = r.kwd ?: return r.result.price?.let { "${it.toPlainString()} ${r.result.currency}" } ?: stringResource(R.string.price_unknown)
    return (if (conv.approximate) stringResource(R.string.approx) + " " else "") + conv.kwd.kwd() + " " + kwd
}

@Composable
private fun StockBadge(s: StockStatus) {
    val c = MaterialTheme.colorScheme
    val (label, bg, fg) = when (s) {
        StockStatus.IN_STOCK -> Triple(stringResource(R.string.in_stock), c.primaryContainer, c.onPrimaryContainer)
        StockStatus.OUT_OF_STOCK -> Triple(stringResource(R.string.out_of_stock), c.tertiary.copy(alpha = 0.15f), c.tertiary)
        StockStatus.UNKNOWN -> return
    }
    Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, softWrap = false,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp))
}

/** Logo of a pay-later service, or its name in a pill when there is no logo. */
@Composable
fun PayLaterMark(id: String, height: androidx.compose.ui.unit.Dp) {
    val res = when (id.lowercase()) { "deema" -> R.drawable.paylater_deema; "taly" -> R.drawable.paylater_taly; else -> null }
    if (res != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(res), payLaterName(id), Modifier.height(height))
    else Text(payLaterName(id), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 6.dp, vertical = 1.dp))
}

/** Display name for a pay-later service id. */
fun payLaterName(id: String): String = when (id.lowercase()) {
    "deema" -> "deema"; "taly" -> "Taly"
    else -> id.replaceFirstChar { it.uppercase() }
}

@Suppress("unused") private val ZERO = BigDecimal.ZERO
