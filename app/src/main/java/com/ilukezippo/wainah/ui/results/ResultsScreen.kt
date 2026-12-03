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
import kotlinx.coroutines.launch
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    vm: ResultsViewModel,
    categories: List<Category>,
    onBack: () -> Unit,
    onOpen: (url: String, title: String) -> Unit,
) {
    val s by vm.state.collectAsState()
    val categoryId by vm.category.collectAsState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // "Pinned" follows the user's own scrolling only. LazyColumn keeps the first visible item in view when new
    // results are inserted above it, which would otherwise look like the user scrolled away from the top.
    var pinned by remember { mutableStateOf(true) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress to (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < 40) }
            .collect { (scrolling, top) -> if (scrolling) pinned = top }
    }
    LaunchedEffect(pinned) { vm.setAtTop(pinned) }
    LaunchedEffect(s.visible) { if (pinned && s.visible.isNotEmpty()) list.requestScrollToItem(0) }
    var showStatus by remember { mutableStateOf(false) }
    val byId = remember(vm.stores) { vm.stores.associateBy { it.id } }
    val q = s.query

    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            title = { Text(vm.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        )
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // progress
            Column(Modifier.fillMaxWidth().clickable { showStatus = true }.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    if (s.finished) stringResource(R.string.search_done,
                        pluralStringResource(R.plurals.results_count, s.visible.size, s.visible.size),
                        pluralStringResource(R.plurals.stores_count, s.total, s.total))
                    else stringResource(R.string.searching_progress, s.done, pluralStringResource(R.plurals.stores_count, s.total, s.total)),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!s.finished) LinearProgressIndicator(
                    progress = { if (s.total == 0) 0f else s.done / s.total.toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(4.dp)),
                )
            }
            FilterRow(q, categoryId, categories, vm.stores, onChange = vm::setQuery, onClearCategory = vm::clearCategory)
            Box(Modifier.fillMaxSize()) {
                when {
                    s.visible.isEmpty() && !s.finished -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    s.visible.isEmpty() && s.allFailed -> Empty(Icons.Filled.ErrorOutline, stringResource(R.string.all_failed), null)
                    s.visible.isEmpty() -> Empty(Icons.Filled.SearchOff, stringResource(R.string.no_results), stringResource(R.string.no_results_hint))
                    else -> LazyColumn(state = list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(s.visible, key = { it.result.storeId + "|" + it.result.url }) { r ->
                            ResultCard(r, byId[r.result.storeId]) { onOpen(r.result.url, r.result.name) }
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
        }
    }
    if (showStatus) ModalBottomSheet(onDismissRequest = { showStatus = false }) {
        Text(stringResource(R.string.store_status), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(vm.stores, key = { it.id }) { store ->
                val st = s.statuses[store.id] ?: StoreStatus.Searching
                val canOpen = st is StoreStatus.LinkOnly || st is StoreStatus.Blocked || st is StoreStatus.Failed || st is StoreStatus.Done
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = canOpen) { showStatus = false; onOpen(store.buildSearchUrl(vm.text), store.nameEn) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoreLogo(store, 32.dp); Spacer(Modifier.width(12.dp))
                    Text(store.displayName(), Modifier.weight(1f))
                    StatusLabel(st)
                }
            }
        }
    }
}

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
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    q: ResultsQuery, categoryId: String?, categories: List<Category>, stores: List<StoreRecipe>,
    onChange: (ResultsQuery) -> Unit, onClearCategory: () -> Unit,
) {
    var sortOpen by remember { mutableStateOf(false) }
    var priceOpen by remember { mutableStateOf(false) }
    var storesOpen by remember { mutableStateOf(false) }
    var payOpen by remember { mutableStateOf(false) }
    val providers = remember(stores) { stores.flatMap { it.payLater }.distinct().sortedBy { payLaterName(it) } }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        categories.firstOrNull { it.id == categoryId }?.let { c ->
            InputChip(selected = true, onClick = onClearCategory, label = { Text(c.displayName()) },
                trailingIcon = { Icon(Icons.Filled.Close, stringResource(R.string.clear), Modifier.size(16.dp)) })
        }
        Box {
            FilterChip(selected = q.sort != SortBy.RELEVANCE, onClick = { sortOpen = true },
                label = { Text(sortLabel(q.sort)) }, leadingIcon = { Icon(Icons.Filled.Sort, null, Modifier.size(18.dp)) })
            DropdownMenu(sortOpen, { sortOpen = false }) {
                SortBy.entries.forEach { sb ->
                    DropdownMenuItem(text = { Text(sortLabel(sb)) }, onClick = { onChange(q.copy(sort = sb)); sortOpen = false },
                        trailingIcon = { if (sb == q.sort) Icon(Icons.Filled.Check, null) })
                }
            }
        }
        if (providers.isNotEmpty()) Box {
            FilterChip(selected = q.payLater.isNotEmpty(), onClick = { payOpen = true },
                label = {
                    if (q.payLater.isEmpty()) Text(stringResource(R.string.pay_later))
                    else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { q.payLater.sortedBy { payLaterName(it) }.forEach { PayLaterMark(it, 20.dp) } }
                })
            DropdownMenu(payOpen, { payOpen = false }) {
                providers.forEach { id ->
                    DropdownMenuItem(text = { PayLaterMark(id, 24.dp) },
                        onClick = { onChange(q.copy(payLater = if (id in q.payLater) q.payLater - id else q.payLater + id)) },
                        leadingIcon = { Checkbox(id in q.payLater, null) })
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.clear)) }, onClick = { onChange(q.copy(payLater = emptySet())); payOpen = false })
            }
        }
        FilterChip(selected = q.inStockOnly, onClick = { onChange(q.copy(inStockOnly = !q.inStockOnly)) }, label = { Text(stringResource(R.string.in_stock_only)) })
        FilterChip(selected = q.group == Group.LOCAL, onClick = { onChange(q.copy(group = if (q.group == Group.LOCAL) null else Group.LOCAL)) }, label = { Text(stringResource(R.string.local_only)) })
        FilterChip(selected = q.group == Group.INTERNATIONAL, onClick = { onChange(q.copy(group = if (q.group == Group.INTERNATIONAL) null else Group.INTERNATIONAL)) }, label = { Text(stringResource(R.string.international_only)) })
        FilterChip(selected = q.minKwd != null || q.maxKwd != null, onClick = { priceOpen = true }, label = { Text(stringResource(R.string.price_range)) })
        FilterChip(selected = q.storeIds != null, onClick = { storesOpen = true }, label = { Text(stringResource(R.string.stores)) })
        FilterChip(selected = q.exactOnly, onClick = { onChange(q.copy(exactOnly = !q.exactOnly)) }, label = { Text(stringResource(R.string.exact_only)) })
    }
    if (priceOpen) {
        var min by remember { mutableStateOf(q.minKwd?.toPlainString().orEmpty()) }
        var max by remember { mutableStateOf(q.maxKwd?.toPlainString().orEmpty()) }
        AlertDialog(onDismissRequest = { priceOpen = false }, title = { Text(stringResource(R.string.price_range)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(min, { min = it }, label = { Text(stringResource(R.string.min_kwd)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(max, { max = it }, label = { Text(stringResource(R.string.max_kwd)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            } },
            confirmButton = { TextButton(onClick = {
                onChange(q.copy(minKwd = min.toBigDecimalOrNull(), maxKwd = max.toBigDecimalOrNull())); priceOpen = false
            }) { Text(stringResource(R.string.apply)) } },
            dismissButton = { TextButton(onClick = { onChange(q.copy(minKwd = null, maxKwd = null)); priceOpen = false }) { Text(stringResource(R.string.clear)) } },
        )
    }
    if (storesOpen) ModalBottomSheet(onDismissRequest = { storesOpen = false }) {
        var sel by remember { mutableStateOf(q.storeIds ?: stores.map { it.id }.toSet()) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.stores), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { onChange(q.copy(storeIds = null)); storesOpen = false }) { Text(stringResource(R.string.clear)) }
            Button(onClick = { onChange(q.copy(storeIds = if (sel.size == stores.size) null else sel)); storesOpen = false }) { Text(stringResource(R.string.apply)) }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(stores, key = { it.id }) { st ->
                Row(Modifier.fillMaxWidth().clickable { sel = if (st.id in sel) sel - st.id else sel + st.id }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(st.id in sel, { sel = if (it) sel + st.id else sel - st.id })
                    StoreLogo(st, 28.dp); Spacer(Modifier.width(10.dp)); Text(st.displayName())
                }
            }
        }
    }
}

@Composable
private fun sortLabel(s: SortBy) = stringResource(when (s) {
    SortBy.RELEVANCE -> R.string.sort_relevance
    SortBy.PRICE_ASC -> R.string.sort_price_asc
    SortBy.PRICE_DESC -> R.string.sort_price_desc
    SortBy.STORE -> R.string.sort_store
})

@Composable
private fun ResultCard(r: RankedResult, store: StoreRecipe?, onClick: () -> Unit) {
    val p = r.result
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(10.dp)) {
            AsyncImage(model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current).data(p.imageUrl)
                .apply { store?.let { addHeader("Referer", it.homepage) } }.build(), contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Color.White))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                    store?.let { StoreLogo(it, 18.dp); Spacer(Modifier.width(6.dp)); Text(it.displayName(), style = MaterialTheme.typography.labelMedium) }
                    store?.payLater?.takeIf { it.isNotEmpty() }?.let { pl ->
                        pl.forEach { Spacer(Modifier.width(6.dp)); PayLaterMark(it, 18.dp) }
                    }
                    Spacer(Modifier.weight(1f))
                    StockBadge(p.stock)
                }
            }
        }
    }
}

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
    Text(label, style = MaterialTheme.typography.labelSmall, color = fg,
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
    "deema" -> "deema"; "taly" -> "Taly"; "tabby" -> "Tabby"; "tamara" -> "Tamara"
    else -> id.replaceFirstChar { it.uppercase() }
}

@Suppress("unused") private val ZERO = BigDecimal.ZERO
