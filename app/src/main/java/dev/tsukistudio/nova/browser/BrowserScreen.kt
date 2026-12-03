package dev.tsukistudio.nova.browser

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.tsukistudio.nova.MainViewModel
import dev.tsukistudio.nova.R
import dev.tsukistudio.nova.data.ConnectionStatus
import dev.tsukistudio.nova.vpn.ConnectionManager
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

@Composable
fun BrowserScreen(
    vm: BrowserViewModel,
    vpnVm: MainViewModel,
    onOpenVpn: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onExtensions: () -> Unit,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    toolbarOnTop: Boolean = true
) {
    val tab = vm.selected
    val vpnState by vpnVm.connection.collectAsState()
    val focus = LocalFocusManager.current

    // GeckoView asks us to request Android runtime permissions on its behalf.
    var pendingPermCb by remember { mutableStateOf<GeckoSession.PermissionDelegate.Callback?>(null) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val cb = pendingPermCb
        pendingPermCb = null
        if (cb == null) return@rememberLauncherForActivityResult
        if (grants.values.all { it }) cb.grant() else cb.reject()
    }
    LaunchedEffect(Unit) {
        vm.androidPermissionRequester = { perms, cb ->
            pendingPermCb = cb
            permLauncher.launch(perms)
        }
    }

    BackHandler {
        when {
            tab?.fullscreen == true -> vm.exitFullscreen()
            tab?.canGoBack == true -> vm.goBack()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (tab?.fullscreen != true && toolbarOnTop) {
            BrowserToolbar(vm, vpnState, onOpenVpn, onSettings, onAbout, onExtensions, onBookmarks, onHistory)
            if (tab?.loading == true) {
                LinearProgressIndicator(progress = { (tab?.progress ?: 0) / 100f }, modifier = Modifier.fillMaxWidth())
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (tab != null) {
                AndroidView(
                    factory = { ctx -> GeckoView(ctx) },
                    update = { gv ->
                        if (gv.session != tab.session) {
                            gv.releaseSession()
                            gv.setSession(tab.session)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (tab.url.isBlank() && !tab.loading) {
                    StartPageOverlay()
                }
            }
            PromptDialogs(tab)
            val ksContext = androidx.compose.ui.platform.LocalContext.current
            if (vpnState.killSwitchEngaged) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.kill_switch_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.kill_switch_text), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { ConnectionManager.reconnectLast(ksContext) }) {
                            Text(stringResource(R.string.kill_switch_reconnect))
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { ConnectionManager.dismissKillSwitch(ksContext) }) {
                            Text(stringResource(R.string.kill_switch_browse_unprotected), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        if (vm.showFindBar && tab != null) {
            FindBar(vm)
        }
        if (tab?.fullscreen != true && !toolbarOnTop) {
            if (tab?.loading == true) {
                LinearProgressIndicator(progress = { (tab?.progress ?: 0) / 100f }, modifier = Modifier.fillMaxWidth())
            }
            BrowserToolbar(vm, vpnState, onOpenVpn, onSettings, onAbout, onExtensions, onBookmarks, onHistory)
        }
    }

    if (vm.showTabTray) {
        TabTray(vm = vm, onDismiss = { vm.showTabTray = false })
    }
    LaunchedEffect(tab) { focus.clearFocus() }

    val context = androidx.compose.ui.platform.LocalContext.current
    val readerStatus = ExtensionsController.readerStatus
    LaunchedEffect(readerStatus) {
        if (readerStatus != null) {
            android.widget.Toast.makeText(context, context.getString(R.string.reader_unavailable), android.widget.Toast.LENGTH_SHORT).show()
            ExtensionsController.clearReaderStatus()
        }
    }
}

@Composable
private fun BrowserToolbar(
    vm: BrowserViewModel,
    vpnState: dev.tsukistudio.nova.data.ConnectionSnapshot,
    onOpenVpn: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onExtensions: () -> Unit,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit
) {
    val tab = vm.selected ?: return
    LaunchedEffect(tab.url) { vm.bookmarkSaved = false }
    var urlText by remember(tab.id) { mutableStateOf(tab.url) }
    LaunchedEffect(tab.url) { if (tab.url.isNotBlank()) urlText = tab.url }
    val focus = LocalFocusManager.current

    Surface(tonalElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = { vm.goBack() }, enabled = tab.canGoBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            IconButton(onClick = { vm.goForward() }, enabled = tab.canGoForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.forward))
            }
            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(24.dp),
                placeholder = { Text(stringResource(R.string.address_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    when (tab.secure) {
                        true -> Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        false -> Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        null -> {}
                    }
                },
                trailingIcon = {
                    IconButton(onClick = { if (tab.loading) vm.stop() else vm.reload() }) {
                        if (tab.loading) Icon(Icons.Default.Close, contentDescription = stringResource(R.string.stop), modifier = Modifier.size(18.dp))
                        else Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.reload), modifier = Modifier.size(18.dp))
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    vm.navigateCurrent(urlText)
                    focus.clearFocus()
                })
            )
            // VPN state pill: glanceable protected/connecting/off state.
            val (pillText, pillColor) = when (vpnState.status) {
                ConnectionStatus.CONNECTED -> stringResource(R.string.vpn_pill_on, vpnState.country.ifBlank { vpnState.label }) to MaterialTheme.colorScheme.primary
                ConnectionStatus.CONNECTING, ConnectionStatus.VERIFYING, ConnectionStatus.AUTHENTICATING, ConnectionStatus.RECONNECTING ->
                    stringResource(R.string.vpn_pill_connecting) to MaterialTheme.colorScheme.tertiary
                else -> stringResource(R.string.vpn_pill_off) to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                onClick = onOpenVpn,
                shape = RoundedCornerShape(16.dp),
                color = pillColor.copy(alpha = 0.15f)
            ) {
                Text(
                    pillText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = pillColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = { vm.showTabTray = true }) {
                Text("${vm.tabs.size}")
            }
            Box {
                IconButton(onClick = { vm.showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
                }
                DropdownMenu(expanded = vm.showMenu, onDismissRequest = { vm.showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_tab)) },
                        leadingIcon = { Icon(Icons.Default.Add, null) },
                        onClick = { vm.showMenu = false; vm.newTab("") }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_private_tab)) },
                        onClick = { vm.showMenu = false; vm.newTab("", isPrivate = true) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.desktop_site)) },
                        leadingIcon = { if (tab.desktopMode) Icon(Icons.Default.Check, null) },
                        onClick = { vm.showMenu = false; vm.toggleDesktop() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.bookmark_page)) },
                        leadingIcon = { if (vm.bookmarkSaved) Icon(Icons.Default.Check, null) },
                        onClick = { vm.showMenu = false; vm.bookmarkCurrentPage() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.bookmarks)) },
                        onClick = { vm.showMenu = false; onBookmarks() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.history)) },
                        onClick = { vm.showMenu = false; onHistory() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reader_mode)) },
                        leadingIcon = { if (ExtensionsController.readerActive) Icon(Icons.Default.Check, null) },
                        onClick = { vm.showMenu = false; vm.toggleReaderMode() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.find_in_page)) },
                        onClick = { vm.showMenu = false; vm.showFindBar = true }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.extensions)) },
                        onClick = { vm.showMenu = false; onExtensions() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.vpn_and_proxy)) },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        onClick = { vm.showMenu = false; onOpenVpn() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_settings)) },
                        onClick = { vm.showMenu = false; onSettings() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_about)) },
                        onClick = { vm.showMenu = false; onAbout() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FindBar(vm: BrowserViewModel) {
    var query by remember { mutableStateOf("") }
    Surface(tonalElevation = 3.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; vm.findInPage(it) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.find_placeholder)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.findInPage(query) })
            )
            IconButton(onClick = { vm.findInPage(query, backwards = true) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            IconButton(onClick = { vm.findInPage(query) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
            IconButton(onClick = { query = ""; vm.clearFind() }) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
            }
        }
    }
}

@Composable
private fun StartPageOverlay() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Nova Browser", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.by_tsuki),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            stringResource(R.string.start_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}

@Composable
private fun PromptDialogs(tab: NovaTab?) {
    val req = tab?.prompts?.active ?: return
    when (req) {
        is PromptRequest.Alert -> AlertDialog(
            onDismissRequest = { req.ok(); tab.prompts.active = null },
            confirmButton = { TextButton(onClick = { req.ok(); tab.prompts.active = null }) { Text(stringResource(R.string.ok)) } },
            title = req.title?.let { { Text(it) } },
            text = { Text(req.message ?: "") }
        )
        is PromptRequest.Confirm -> AlertDialog(
            onDismissRequest = { req.dismiss(); tab.prompts.active = null },
            confirmButton = { TextButton(onClick = { req.ok(); tab.prompts.active = null }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton(onClick = { req.dismiss(); tab.prompts.active = null }) { Text(stringResource(R.string.cancel)) } },
            title = req.title?.let { { Text(it) } },
            text = { Text(req.message ?: "") }
        )
        is PromptRequest.Text -> {
            var value by remember { mutableStateOf(req.default) }
            AlertDialog(
                onDismissRequest = { req.dismiss(); tab.prompts.active = null },
                confirmButton = { TextButton(onClick = { req.ok(value); tab.prompts.active = null }) { Text(stringResource(R.string.ok)) } },
                dismissButton = { TextButton(onClick = { req.dismiss(); tab.prompts.active = null }) { Text(stringResource(R.string.cancel)) } },
                title = req.title?.let { { Text(it) } },
                text = {
                    Column {
                        Text(req.message ?: "")
                        OutlinedTextField(value = value, onValueChange = { value = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            )
        }
        is PromptRequest.Auth -> {
            var user by remember { mutableStateOf(req.user) }
            var pass by remember { mutableStateOf(req.pass) }
            AlertDialog(
                onDismissRequest = { req.dismiss(); tab.prompts.active = null },
                confirmButton = { TextButton(onClick = { req.ok(user, pass); tab.prompts.active = null }) { Text(stringResource(R.string.sign_in)) } },
                dismissButton = { TextButton(onClick = { req.dismiss(); tab.prompts.active = null }) { Text(stringResource(R.string.cancel)) } },
                title = { Text(req.title ?: stringResource(R.string.sign_in)) },
                text = {
                    Column {
                        Text(req.message ?: "")
                        OutlinedTextField(value = user, onValueChange = { user = it }, singleLine = true, label = { Text(stringResource(R.string.username)) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pass, onValueChange = { pass = it }, singleLine = true, label = { Text(stringResource(R.string.password)) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            )
        }
        is PromptRequest.Choice -> AlertDialog(
            onDismissRequest = { req.dismiss(); tab.prompts.active = null },
            confirmButton = { TextButton(onClick = { req.dismiss(); tab.prompts.active = null }) { Text(stringResource(R.string.cancel)) } },
            title = req.title?.let { { Text(it) } },
            text = {
                Column {
                    req.options.forEachIndexed { i, label ->
                        TextButton(onClick = { req.pick(i); tab.prompts.active = null }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        )
    }
}
