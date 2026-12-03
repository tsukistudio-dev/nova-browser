package dev.tsukistudio.nova.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tsukistudio.nova.BuildConfig
import dev.tsukistudio.nova.MainViewModel
import dev.tsukistudio.nova.R
import dev.tsukistudio.nova.data.ProxyProfileEntity
import dev.tsukistudio.nova.data.ProxyProtocol
import dev.tsukistudio.nova.data.RoutingMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    vm: MainViewModel,
    ensureConsent: (() -> Unit) -> Unit,
    onConnected: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var confText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val mode by vm.routingMode.collectAsStateWithLifecycle()
    val browserPkg by vm.browserPackage.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val killSwitch by vm.killSwitch.collectAsStateWithLifecycle()
    val toolbarPos by vm.toolbarPosition.collectAsStateWithLifecycle()

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.openInputStream(it)?.use { stream ->
                    confText = stream.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.import_title), style = MaterialTheme.typography.titleLarge)

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.import_wireguard_note),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        OutlinedButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.import_file))
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.import_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            label = { Text(stringResource(R.string.import_country)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = confText,
            onValueChange = { confText = it; error = false },
            label = { Text(stringResource(R.string.import_paste_hint)) },
            modifier = Modifier.fillMaxWidth().height(180.dp),
            isError = error
        )
        if (error) {
            Text(
                stringResource(R.string.import_invalid),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(stringResource(R.string.routing_mode), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == RoutingMode.BROWSER_ONLY,
                onClick = { vm.setRoutingMode(RoutingMode.BROWSER_ONLY) },
                label = { Text(stringResource(R.string.routing_browser_only)) }
            )
            FilterChip(
                selected = mode == RoutingMode.DEVICE_WIDE,
                onClick = { vm.setRoutingMode(RoutingMode.DEVICE_WIDE) },
                label = { Text(stringResource(R.string.routing_device_wide)) }
            )
        }
        if (mode == RoutingMode.BROWSER_ONLY) {
            OutlinedTextField(
                value = browserPkg,
                onValueChange = { vm.setBrowserPackage(it) },
                label = { Text(stringResource(R.string.browser_package)) },
                placeholder = { Text(stringResource(R.string.browser_package_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        Button(
            onClick = {
                ensureConsent {
                    vm.importAndConnectWireGuard(
                        name = name,
                        country = country,
                        confText = confText,
                        mode = mode,
                        onError = { error = true },
                        onConnected = onConnected
                    )
                }
            },
            enabled = confText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.import_save_connect))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyScreen(vm: MainViewModel) {
    val profiles by vm.proxyProfiles.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val testResults = remember { mutableStateMapOf<Long, String>() }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.nav_proxy), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null) }
        }
        dev.tsukistudio.nova.browser.ExtensionsController.activeProxyLabel?.let { label ->
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        stringResource(R.string.browser_proxy_active, label),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = { vm.clearBrowserProxy() }) {
                        Text(stringResource(R.string.stop))
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.proxy_note),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(12.dp))
        if (profiles.isEmpty()) {
            Text(stringResource(R.string.proxy_none), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(profiles, key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${p.protocol} ${p.host}:${p.port}" +
                                    (p.country?.let { " - $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall
                            )
                            testResults[p.id]?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                testResults[p.id] = vm.testProxy(p).fold(
                                    onSuccess = { "OK ${it} ms" },
                                    onFailure = { it.message ?: "fail" }
                                )
                            }
                        }) { Text(stringResource(R.string.test)) }
                        TextButton(onClick = { vm.applyProxyToBrowser(p) }) {
                            Text(stringResource(R.string.apply_browser))
                        }
                        IconButton(onClick = { vm.deleteProxy(p) }) {
                            Icon(Icons.Default.Delete, null)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var protocol by remember { mutableStateOf(ProxyProtocol.HTTP.name) }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var pcountry by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.proxy_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.proxy_name)) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProxyProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = protocol == proto.name,
                                onClick = { protocol = proto.name },
                                label = { Text(proto.label) }
                            )
                        }
                    }
                    OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.proxy_host)) }, singleLine = true)
                    OutlinedTextField(port, { port = it }, label = { Text(stringResource(R.string.proxy_port)) }, singleLine = true)
                    OutlinedTextField(pcountry, { pcountry = it }, label = { Text(stringResource(R.string.import_country)) }, singleLine = true)
                    OutlinedTextField(user, { user = it }, label = { Text(stringResource(R.string.proxy_username)) }, singleLine = true)
                    OutlinedTextField(pass, { pass = it }, label = { Text(stringResource(R.string.proxy_password)) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val portNum = port.toIntOrNull()
                        if (name.isNotBlank() && host.isNotBlank() && portNum != null) {
                            vm.addProxy(name, protocol, host, portNum, user, pass, pcountry)
                            showAdd = false
                        }
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAdd = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IpInfoScreen(vm: MainViewModel) {
    val result by vm.ipInfo.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.ipinfo_title), style = MaterialTheme.typography.titleLarge)
        Button(onClick = { vm.checkIp() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.refresh))
        }
        result?.let { r ->
            r.fold(
                onSuccess = { info ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${stringResource(R.string.ipinfo_ip)}: ${info.ip}")
                            info.country?.let { Text("${stringResource(R.string.ipinfo_country)}: $it") }
                            info.city?.let { Text("${stringResource(R.string.ipinfo_city)}: $it") }
                            info.org?.let { Text("${stringResource(R.string.ipinfo_org)}: $it") }
                        }
                    }
                },
                onFailure = {
                    Text(
                        stringResource(R.string.ipinfo_error, it.message ?: "?"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
        Text(stringResource(R.string.ipinfo_note), style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val mode by vm.routingMode.collectAsStateWithLifecycle()
    val browserPkg by vm.browserPackage.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val killSwitch by vm.killSwitch.collectAsStateWithLifecycle()
    val toolbarPos by vm.toolbarPosition.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.titleLarge)
        }

        Text(stringResource(R.string.routing_mode), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == RoutingMode.BROWSER_ONLY,
                onClick = { vm.setRoutingMode(RoutingMode.BROWSER_ONLY) },
                label = { Text(stringResource(R.string.routing_browser_only)) }
            )
            FilterChip(
                selected = mode == RoutingMode.DEVICE_WIDE,
                onClick = { vm.setRoutingMode(RoutingMode.DEVICE_WIDE) },
                label = { Text(stringResource(R.string.routing_device_wide)) }
            )
        }
        OutlinedTextField(
            value = browserPkg,
            onValueChange = { vm.setBrowserPackage(it) },
            label = { Text(stringResource(R.string.browser_package)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.kill_switch_setting), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.kill_switch_setting_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = killSwitch, onCheckedChange = { vm.setKillSwitch(it) })
        }

        Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = theme == dev.tsukistudio.nova.data.Settings.THEME_SYSTEM, onClick = { vm.setTheme(dev.tsukistudio.nova.data.Settings.THEME_SYSTEM) }, label = { Text(stringResource(R.string.theme_system)) })
            FilterChip(selected = theme == dev.tsukistudio.nova.data.Settings.THEME_LIGHT, onClick = { vm.setTheme(dev.tsukistudio.nova.data.Settings.THEME_LIGHT) }, label = { Text(stringResource(R.string.theme_light)) })
            FilterChip(selected = theme == dev.tsukistudio.nova.data.Settings.THEME_DARK, onClick = { vm.setTheme(dev.tsukistudio.nova.data.Settings.THEME_DARK) }, label = { Text(stringResource(R.string.theme_dark)) })
        }

        Text(stringResource(R.string.toolbar_position), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = toolbarPos == dev.tsukistudio.nova.data.Settings.TOOLBAR_TOP, onClick = { vm.setToolbarPosition(dev.tsukistudio.nova.data.Settings.TOOLBAR_TOP) }, label = { Text(stringResource(R.string.toolbar_top)) })
            FilterChip(selected = toolbarPos == dev.tsukistudio.nova.data.Settings.TOOLBAR_BOTTOM, onClick = { vm.setToolbarPosition(dev.tsukistudio.nova.data.Settings.TOOLBAR_BOTTOM) }, label = { Text(stringResource(R.string.toolbar_bottom)) })
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.always_on_title), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.always_on_text), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    context.startActivity(Intent("android.settings.VPN_SETTINGS"))
                }) { Text(stringResource(R.string.always_on_open)) }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.vpn_gate_disclosure_title), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.vpn_gate_disclosure), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleLarge)
        }
        Text("${stringResource(R.string.version)}: ${BuildConfig.VERSION_NAME}")
        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
    }
}
