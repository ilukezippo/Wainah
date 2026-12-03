package com.ilukezippo.wainah

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ilukezippo.wainah.data.Settings
import com.ilukezippo.wainah.ui.browser.StoreBrowserScreen
import com.ilukezippo.wainah.ui.home.HomeScreen
import com.ilukezippo.wainah.ui.results.ResultsScreen
import com.ilukezippo.wainah.ui.results.ResultsViewModel
import com.ilukezippo.wainah.ui.settings.SettingsScreen
import com.ilukezippo.wainah.ui.theme.WainahTheme
import com.ilukezippo.wainah.update.UpdateChecker
import com.ilukezippo.wainah.update.UpdateInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = app
        setContent {
            val settings by app.settings.flow.collectAsState(initial = Settings())
            var splash by remember { mutableStateOf(savedInstanceState == null) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(1400); splash = false }
            WainahTheme(settings.theme) {
                androidx.compose.animation.Crossfade(splash, label = "splash") { s ->
                    if (s) com.ilukezippo.wainah.ui.SplashScreen()
                    else androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.background) { AppNav(app) }
                }
            }
        }
    }
}

@Composable
private fun AppNav(app: WainahApp) {
    val nav = rememberNavController()
    val version by app.recipesVersion.collectAsState()
    val stores = remember(version) { app.recipes.current() }
    val categories = remember(version) { app.recipes.categories() }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        val s = app.settings.flow.first()
        if (System.currentTimeMillis() - s.lastUpdateCheck > 24 * 3600_000L) {
            app.settings.setLastUpdateCheck(System.currentTimeMillis())
            update = UpdateChecker(app.http).check(BuildConfig.VERSION_NAME)
        }
    }

    NavHost(nav, startDestination = "home") {
        composable("home") {
            val settings by app.settings.flow.collectAsState(initial = Settings())
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            HomeScreen(stores, categories,
                onSearch = { q, cat ->
                    scope.launch { app.settings.addHistory(q) }
                    nav.navigate("results?q=${Uri.encode(q)}&cat=${Uri.encode(cat ?: "")}")
                },
                onOpenStore = { s -> nav.navigate("browser?url=${Uri.encode(s.homepage)}&title=${Uri.encode(s.nameEn)}") },
                onSettings = { nav.navigate("settings") },
                history = settings.history, savedCount = settings.saved.size,
                onSaved = { nav.navigate("saved") },
                onRemoveHistory = { h -> scope.launch { app.settings.removeHistory(h) } },
                onClearHistory = { scope.launch { app.settings.clearHistory() } })
        }
        composable("results?q={q}&cat={cat}", arguments = listOf(
            navArgument("q") { type = NavType.StringType; defaultValue = "" },
            navArgument("cat") { type = NavType.StringType; defaultValue = "" },
        )) { e ->
            val q = e.arguments?.getString("q").orEmpty()
            val cat = e.arguments?.getString("cat").orEmpty().ifBlank { null }
            val vm: ResultsViewModel = viewModel(factory = ResultsViewModel.Factory(app, q, cat))
            ResultsScreen(vm, categories, onBack = { nav.popBackStack() },
                onOpen = { url, title -> nav.navigate("browser?url=${Uri.encode(url)}&title=${Uri.encode(title)}") })
        }
        composable("browser?url={url}&title={title}", arguments = listOf(
            navArgument("url") { type = NavType.StringType; defaultValue = "" },
            navArgument("title") { type = NavType.StringType; defaultValue = "" },
        )) { e ->
            StoreBrowserScreen(e.arguments?.getString("url").orEmpty(), e.arguments?.getString("title").orEmpty()) { nav.popBackStack() }
        }
        composable("saved") {
            com.ilukezippo.wainah.ui.saved.SavedScreen(stores, onBack = { nav.popBackStack() },
                onOpen = { url, title -> nav.navigate("browser?url=${Uri.encode(url)}&title=${Uri.encode(title)}") })
        }
        composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }, onUpdate = { update = it }) }
    }

    update?.let { u ->
        val uri = LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { update = null },
            title = { Text(stringResource(R.string.update_available, u.version)) },
            text = { Text(u.notes.take(600)) },
            confirmButton = { TextButton(onClick = { uri.openUri(u.downloadUrl); update = null }) { Text(stringResource(R.string.download)) } },
            dismissButton = { TextButton(onClick = { update = null }) { Text(stringResource(R.string.later)) } },
        )
    }
}
