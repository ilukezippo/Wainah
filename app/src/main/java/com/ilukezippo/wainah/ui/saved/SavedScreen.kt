package com.ilukezippo.wainah.ui.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.app
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.data.SavedItem
import com.ilukezippo.wainah.data.Settings
import com.ilukezippo.wainah.ui.StoreLogo
import com.ilukezippo.wainah.ui.displayName
import com.ilukezippo.wainah.ui.kwd
import com.ilukezippo.wainah.ui.results.shareLink
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Products the user hearted, newest first, with the price they had when saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(stores: List<StoreRecipe>, onBack: () -> Unit, onOpen: (url: String, title: String) -> Unit) {
    val context = LocalContext.current
    val app = context.app
    val settings by app.settings.flow.collectAsState(initial = Settings())
    val byId = remember(stores) { stores.associateBy { it.id } }
    val scope = rememberCoroutineScope()
    val snack = remember { androidx.compose.material3.SnackbarHostState() }
    var checkId by remember { androidx.compose.runtime.mutableStateOf<java.util.UUID?>(null) }
    val info by remember(checkId) {
        checkId?.let { androidx.work.WorkManager.getInstance(context).getWorkInfoByIdFlow(it) } ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = null)
    val checking = checkId != null && info?.state?.isFinished != true
    val doneMsg = info?.takeIf { it.state.isFinished }?.let { i ->
        stringResource(R.string.check_done, i.outputData.getInt(com.ilukezippo.wainah.alerts.PriceWatchWorker.KEY_CHECKED, 0),
            i.outputData.getInt(com.ilukezippo.wainah.alerts.PriceWatchWorker.KEY_ALERTS, 0))
    }
    androidx.compose.runtime.LaunchedEffect(doneMsg) { if (doneMsg != null) { snack.showSnackbar(doneMsg); checkId = null } }
    Scaffold(snackbarHost = { androidx.compose.material3.SnackbarHost(snack) }, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.saved)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            actions = {
                if (settings.saved.isNotEmpty()) {
                    if (checking) androidx.compose.material3.CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                    else androidx.compose.material3.TextButton(onClick = { checkId = com.ilukezippo.wainah.alerts.PriceWatchWorker.checkNow(context) }) {
                        Text(stringResource(R.string.check_now))
                    }
                }
            })
    }) { pad ->
        if (settings.saved.isEmpty()) Column(Modifier.padding(pad).fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.no_saved), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.no_saved_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        } else LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "alerts-hint") {
                Text(stringResource(R.string.price_alerts_hint), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            }
            items(settings.saved, key = { it.url }) { item ->
                SavedCard(item, byId[item.storeId], onClick = { onOpen(item.url, item.name) },
                    onShare = { shareLink(context, item.name, item.url) },
                    onRemove = { scope.launch { app.settings.toggleSaved(item) } })
            }
        }
    }
}

@Composable
private fun SavedCard(item: SavedItem, store: StoreRecipe?, onClick: () -> Unit, onShare: () -> Unit, onRemove: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(10.dp)) {
            AsyncImage(coil.request.ImageRequest.Builder(LocalContext.current).data(item.imageUrl)
                .apply { store?.let { addHeader("Referer", it.homepage) } }.build(), null, contentScale = ContentScale.Fit,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).background(Color.White))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val savedPrice = item.price?.toBigDecimalOrNull()
                val nowPrice = item.lastPrice?.toBigDecimalOrNull()
                val kwd = stringResource(R.string.kwd)
                fun fmt(v: java.math.BigDecimal) = if (item.currency.equals("KWD", true)) v.kwd() + " " + kwd else "${v.toPlainString()} ${item.currency}"
                val shown = nowPrice ?: savedPrice
                if (shown != null) Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt(shown), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = if (nowPrice != null && savedPrice != null && nowPrice > savedPrice) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                    if (nowPrice != null && savedPrice != null && nowPrice.compareTo(savedPrice) != 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(fmt(savedPrice), style = MaterialTheme.typography.bodySmall, textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (item.lastStock == "OUT_OF_STOCK") Text(stringResource(R.string.out_of_stock), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary)
                val df = DateFormat.getDateInstance(DateFormat.MEDIUM)
                Text(stringResource(R.string.saved_price) + " · " + df.format(Date(item.savedAt)) +
                    (if (item.checkedAt > 0) " · " + stringResource(R.string.checked, df.format(Date(item.checkedAt))) else ""),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    store?.let { StoreLogo(it, 18.dp); Spacer(Modifier.width(6.dp)); Text(it.displayName(), style = MaterialTheme.typography.labelMedium) }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, stringResource(R.string.share)) }
                    IconButton(onClick = onRemove) { Icon(Icons.Filled.Favorite, stringResource(R.string.unsave), tint = MaterialTheme.colorScheme.tertiary) }
                }
            }
        }
    }
}
