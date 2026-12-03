package dev.tsukistudio.nova

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.tsukistudio.nova.ui.AboutScreen
import dev.tsukistudio.nova.ui.CountriesScreen
import dev.tsukistudio.nova.ui.HomeScreen
import dev.tsukistudio.nova.ui.ImportScreen
import dev.tsukistudio.nova.ui.IpInfoScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tsukistudio.nova.ui.NovaTheme
import dev.tsukistudio.nova.ui.ProxyScreen
import dev.tsukistudio.nova.ui.ServersScreen
import dev.tsukistudio.nova.ui.SettingsScreen
import dev.tsukistudio.nova.browser.BrowserIntents
import dev.tsukistudio.nova.browser.BrowserScreen
import dev.tsukistudio.nova.browser.BrowserViewModel
import dev.tsukistudio.nova.browser.BookmarksScreen
import dev.tsukistudio.nova.browser.ExtensionsScreen
import dev.tsukistudio.nova.browser.HistoryScreen
import dev.tsukistudio.nova.vpn.ConnectionManager

object Routes {
    const val BROWSER = "browser"
    const val HOME = "home"
    const val COUNTRIES = "countries"
    const val SERVERS = "servers"
    const val IMPORT = "import"
    const val PROXY = "proxy"
    const val IPINFO = "ipinfo"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val EXTENSIONS = "extensions"
    const val BOOKMARKS = "bookmarks"
    const val HISTORY = "history"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deliverIntent(intent)
        setContent {
            val vm: MainViewModel = viewModel()
            val theme by vm.theme.collectAsStateWithLifecycle()
            NovaTheme(mode = theme) {
                NovaRoot(vm)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        deliverIntent(intent)
    }

    private fun deliverIntent(intent: android.content.Intent?) {
        if (intent?.action == android.content.Intent.ACTION_VIEW) {
            intent.dataString?.let { BrowserIntents.pending.value = it }
        }
    }
}

@Composable
fun NovaRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val nav = rememberNavController()

    // Android 13+ notification permission (connection status notification).
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // VpnService consent: Android shows its system dialog; we never skip it.
    var pendingConnect by remember { mutableStateOf<(() -> Unit)?>(null) }
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            pendingConnect?.invoke()
        }
        pendingConnect = null
    }
    val ensureConsent: (() -> Unit) -> Unit = { action ->
        val intent = ConnectionManager.prepareIntent(context)
        if (intent == null) action() else {
            pendingConnect = action
            vpnConsentLauncher.launch(intent)
        }
    }

    val browserVm: BrowserViewModel = viewModel()

    val vpnRoutes = setOf(Routes.HOME, Routes.COUNTRIES, Routes.SERVERS, Routes.IMPORT, Routes.PROXY, Routes.IPINFO)
    val tabs = listOf(
        Triple(Routes.HOME, R.string.nav_home, Icons.Default.Home),
        Triple(Routes.COUNTRIES, R.string.nav_countries, Icons.Default.List),
        Triple(Routes.IMPORT, R.string.nav_import, Icons.Default.Build),
        Triple(Routes.PROXY, R.string.nav_proxy, Icons.Default.Settings),
        Triple(Routes.IPINFO, R.string.nav_ipinfo, Icons.Default.Info)
    )

    Scaffold(
        bottomBar = {
            val backStack by nav.currentBackStackEntryAsState()
            val current = backStack?.destination?.route
            if (current in vpnRoutes) {
            NavigationBar {
                tabs.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = {
                            nav.navigate(route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(stringResource(label)) }
                    )
                }
            }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.BROWSER,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.BROWSER) {
                val toolbarPos by vm.toolbarPosition.collectAsStateWithLifecycle()
                BrowserScreen(
                    vm = browserVm,
                    vpnVm = vm,
                    onOpenVpn = { nav.navigate(Routes.HOME) },
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                    onExtensions = { nav.navigate(Routes.EXTENSIONS) },
                    onBookmarks = { nav.navigate(Routes.BOOKMARKS) },
                    onHistory = { nav.navigate(Routes.HISTORY) },
                    toolbarOnTop = toolbarPos == dev.tsukistudio.nova.data.Settings.TOOLBAR_TOP
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    vm = vm,
                    ensureConsent = ensureConsent,
                    onChooseCountry = { nav.navigate(Routes.COUNTRIES) },
                    onImport = { nav.navigate(Routes.IMPORT) },
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                    onAbout = { nav.navigate(Routes.ABOUT) }
                )
            }
            composable(Routes.COUNTRIES) {
                CountriesScreen(vm = vm, onCountry = { cc ->
                    nav.currentBackStackEntry?.savedStateHandle?.set("country", cc)
                    nav.navigate(Routes.SERVERS)
                })
            }
            composable(Routes.SERVERS) {
                val cc = nav.previousBackStackEntry?.savedStateHandle?.get<String>("country")
                ServersScreen(vm = vm, countryShort = cc, ensureConsent = ensureConsent, onBack = { nav.popBackStack() })
            }
            composable(Routes.IMPORT) {
                ImportScreen(vm = vm, ensureConsent = ensureConsent, onConnected = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(nav.graph.findStartDestination().id)
                        launchSingleTop = true
                    }
                })
            }
            composable(Routes.PROXY) { ProxyScreen(vm = vm) }
            composable(Routes.IPINFO) { IpInfoScreen(vm = vm) }
            composable(Routes.SETTINGS) { SettingsScreen(vm = vm, onBack = { nav.popBackStack() }) }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EXTENSIONS) { ExtensionsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BOOKMARKS) {
                BookmarksScreen(onBack = { nav.popBackStack() }, onOpenUrl = { url ->
                    browserVm.openUrlInNewTab(url)
                    nav.navigate(Routes.BROWSER) { popUpTo(nav.graph.findStartDestination().id) { inclusive = false } }
                })
            }
            composable(Routes.HISTORY) {
                HistoryScreen(onBack = { nav.popBackStack() }, onOpenUrl = { url ->
                    browserVm.openUrlInNewTab(url)
                    nav.navigate(Routes.BROWSER) { popUpTo(nav.graph.findStartDestination().id) { inclusive = false } }
                })
            }
        }
    }
}
