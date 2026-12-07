package com.ilukezippo.wainah.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ilukezippo.wainah.MainActivity
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.WainahApp
import com.ilukezippo.wainah.core.recipe.Method
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.SearchEvent
import com.ilukezippo.wainah.data.PriceAlert
import com.ilukezippo.wainah.data.SavedItem
import com.ilukezippo.wainah.data.checkSaved
import com.ilukezippo.wainah.data.findSaved
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.math.RoundingMode
import java.util.concurrent.TimeUnit

/** Once a day: searches each saved product's store again and notifies on a lower price or a restock. */
class PriceWatchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as WainahApp
        val settings = app.settings.flow.first()
        val manual = inputData.getBoolean(KEY_MANUAL, false)
        if ((!settings.priceAlerts && !manual) || settings.saved.isEmpty()) return Result.success()
        val stores = app.recipes.current().associateBy { it.id }
        val updates = mutableMapOf<String, SavedItem>()
        val alerts = mutableListOf<PriceAlert>()
        for (item in settings.saved.take(MAX_ITEMS)) {
            val store = stores[item.storeId]?.takeIf { it.method != Method.LINK_ONLY } ?: continue
            val results = mutableListOf<ProductResult>()
            withTimeoutOrNull(45_000) {
                runCatching {
                    app.engine.search(item.name, listOf(store), fresh = true).collect { e -> if (e is SearchEvent.Results) results += e.items }
                }
            }
            val (updated, alert) = checkSaved(item, findSaved(item, results), System.currentTimeMillis())
            updates[item.url] = updated
            alert?.let(alerts::add)
        }
        app.settings.updateSaved { list ->
            list.map { s -> updates[s.url]?.let { u -> s.copy(lastPrice = u.lastPrice, lastStock = u.lastStock, checkedAt = u.checkedAt) } ?: s }
        }
        alerts.forEach { notify(applicationContext, it, stores[it.item.storeId]?.nameEn ?: it.item.storeId) }
        return Result.success(androidx.work.workDataOf(KEY_CHECKED to updates.size, KEY_ALERTS to alerts.size))
    }

    companion object {
        private const val MAX_ITEMS = 40
        private const val WORK = "price-watch"
        const val CHANNEL = "price_alerts"
        const val EXTRA_URL = "open_url"
        const val EXTRA_TITLE = "open_title"

        const val KEY_MANUAL = "manual"
        const val KEY_CHECKED = "checked"
        const val KEY_ALERTS = "alerts"

        /** "Check now" on the Saved screen: runs the same check once, right away. */
        fun checkNow(context: Context): java.util.UUID {
            val req = androidx.work.OneTimeWorkRequestBuilder<PriceWatchWorker>()
                .setInputData(androidx.work.workDataOf(KEY_MANUAL to true)).build()
            WorkManager.getInstance(context).enqueueUniqueWork("price-watch-now", androidx.work.ExistingWorkPolicy.REPLACE, req)
            return req.id
        }

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<PriceWatchWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInitialDelay(2, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun canNotify(context: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        private fun notify(context: Context, a: PriceAlert, storeName: String) {
            if (!canNotify(context)) return
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.price_alerts), NotificationManager.IMPORTANCE_DEFAULT))
            fun kwd(v: java.math.BigDecimal?) = v?.setScale(3, RoundingMode.HALF_UP)?.toPlainString()
            val item = a.item
            val (title, text) = when (a.kind) {
                PriceAlert.Kind.PRICE_DROP -> context.getString(R.string.alert_drop_title, item.name) to
                    context.getString(R.string.alert_drop_text, storeName, kwd(a.now), item.currency, kwd(a.was))
                PriceAlert.Kind.BACK_IN_STOCK -> context.getString(R.string.alert_stock_title, item.name) to
                    (storeName + (kwd(a.now)?.let { " · $it ${item.currency}" } ?: ""))
            }
            val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_URL, item.url).putExtra(EXTRA_TITLE, item.name)
            val pi = PendingIntent.getActivity(context, item.url.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val n = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(title).setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pi).setAutoCancel(true).build()
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
                runCatching { NotificationManagerCompat.from(context).notify(item.url.hashCode(), n) }
        }
    }
}
