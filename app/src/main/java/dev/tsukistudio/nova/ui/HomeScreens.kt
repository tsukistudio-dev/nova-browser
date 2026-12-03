package dev.tsukistudio.nova.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tsukistudio.nova.MainViewModel
import dev.tsukistudio.nova.R
import dev.tsukistudio.nova.data.ConnectionStatus
import dev.tsukistudio.nova.data.VpnServer
import dev.tsukistudio.nova.data.countryFlag
import java.util.Locale

private fun statusText(status: ConnectionStatus): Int = when (status) {
    ConnectionStatus.DISCONNECTED -> R.string.status_disconnected
    ConnectionStatus.DISCOVERING -> R.string.status_discovering
    ConnectionStatus.TESTING -> R.string.status_testing
    ConnectionStatus.CONNECTING -> R.string.status_connecting
    ConnectionStatus.AUTHENTICATING -> R.string.status_connecting
    ConnectionStatus.VERIFYING -> R.string.status_verifying
    ConnectionStatus.CONNECTED -> R.string.status_connected
    ConnectionStatus.RECONNECTING -> R.string.status_connecting
    ConnectionStatus.DISCONNECTING -> R.string.status_disconnecting
    ConnectionStatus.FAILED -> R.string.status_failed
}

fun formatSpeed(bps: Long): String =
    if (bps <= 0) "?" else String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0)

fun formatPing(ms: Long): String = if (ms < 0) "?" else "$ms ms"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: MainViewModel,
    ensureConsent: (() -> Unit) -> Unit,
    onChooseCountry: () -> Unit,
    onImport: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit
) {
    val conn by vm.connection.collectAsStateWithLifecycle()
    val profiles by vm.wgProfiles.collectAsStateWithLifecycle()
    val mode by vm.routingMode.collectAsStateWithLifecycle()
    val selected by vm.selectedServer.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Nova VPN", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null) }
                IconButton(onClick = onAbout) { Icon(Icons.Default.Info, null) }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(statusText(conn.status)),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = when (conn.status) {
                        ConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                        ConnectionStatus.FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                if (conn.label.isNotBlank()) {
                    Text(
                        stringResource(R.string.selected_server, conn.label, conn.country),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                conn.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                conn.ipInfo?.let { info ->
                    Text(
                        "${stringResource(R.string.ipinfo_ip)}: ${info.ip}" +
                            (info.country?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (conn.connectedAtEpochMs > 0) {
                    val mins = (System.currentTimeMillis() - conn.connectedAtEpochMs) / 60000
                    Text(
                        stringResource(R.string.duration_format, mins / 60, mins % 60),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                when (conn.status) {
                    ConnectionStatus.CONNECTED, ConnectionStatus.CONNECTING, ConnectionStatus.VERIFYING ->
                        Button(onClick = { vm.disconnect() }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.disconnect))
                        }
                    else -> {
                        Text(
                            stringResource(R.string.vpn_permission_needed),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (selected != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${countryFlag(selected!!.countryShort)} ${selected!!.hostName}",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${selected!!.ip} - ${formatSpeed(selected!!.speedBps)} - ${formatPing(selected!!.pingMs)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        stringResource(R.string.openvpn_pending),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        if (profiles.isNotEmpty()) {
            Text(stringResource(R.string.nav_import), style = MaterialTheme.typography.titleSmall)
            profiles.forEach { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold)
                            if (p.country.isNotBlank()) {
                                Text(p.country, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = {
                            ensureConsent { vm.connectSavedWgProfile(p, mode) }
                        }) { Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.connect)) }
                        IconButton(onClick = { vm.deleteWgProfile(p) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChooseCountry, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.choose_country))
            }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.import_title))
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.vpn_gate_disclosure_title),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.vpn_gate_disclosure),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountriesScreen(vm: MainViewModel, onCountry: (String) -> Unit) {
    val serversState by vm.servers.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_country)) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        when (val s = serversState) {
            is MainViewModel.ServersState.Idle -> {
                Text(stringResource(R.string.servers_empty))
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.refreshServers() }) { Text(stringResource(R.string.refresh)) }
            }
            is MainViewModel.ServersState.Loading -> CircularProgressIndicator()
            is MainViewModel.ServersState.Error -> {
                Text(
                    stringResource(R.string.servers_error, s.message),
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.refreshServers() }) { Text(stringResource(R.string.refresh)) }
            }
            is MainViewModel.ServersState.Ready -> {
                val grouped = s.list
                    .groupBy { it.countryShort to it.countryLong }
                    .filter { entry ->
                        query.isBlank() || entry.key.second.contains(query, ignoreCase = true)
                    }
                    .toSortedMap(compareBy { it.second })
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(grouped.entries.toList()) { (key, servers) ->
                        val (short, long) = key
                        Card(onClick = { onCountry(short) }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${countryFlag(short)} $long", fontWeight = FontWeight.SemiBold)
                                Text("${servers.size}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(vm: MainViewModel, countryShort: String?, onBack: () -> Unit) {
    val serversState by vm.servers.collectAsStateWithLifecycle()
    var showOpenVpnNote by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(
                countryShort?.let { "${countryFlag(it)} $it" } ?: "",
                style = MaterialTheme.typography.titleLarge
            )
        }
        Spacer(Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.openvpn_pending),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(8.dp))
        when (val s = serversState) {
            is MainViewModel.ServersState.Ready -> {
                val servers = s.list
                    .filter { it.countryShort == countryShort }
                    .sortedByDescending { it.speedBps }
                if (servers.isEmpty()) {
                    Text(stringResource(R.string.servers_empty))
                } else {
                    OutlinedButton(onClick = {
                        vm.selectServer(servers.first())
                        showOpenVpnNote = true
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Fastest: ${servers.first().hostName} (${formatSpeed(servers.first().speedBps)})")
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(servers) { server: VpnServer ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(server.hostName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        server.ip,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("${stringResource(R.string.servers_col_speed)}: ${formatSpeed(server.speedBps)}", style = MaterialTheme.typography.bodySmall)
                                        Text("${stringResource(R.string.servers_col_ping)}: ${formatPing(server.pingMs)}", style = MaterialTheme.typography.bodySmall)
                                        Text("${stringResource(R.string.servers_col_sessions)}: ${server.sessions}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            vm.selectServer(server)
                                            showOpenVpnNote = true
                                        },
                                        label = { Text("OpenVPN (0.2)") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is MainViewModel.ServersState.Loading -> CircularProgressIndicator()
            is MainViewModel.ServersState.Error ->
                Text(stringResource(R.string.servers_error, s.message), color = MaterialTheme.colorScheme.error)
            else -> Text(stringResource(R.string.servers_empty))
        }
    }

    if (showOpenVpnNote) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showOpenVpnNote = false },
            confirmButton = {
                Button(onClick = { showOpenVpnNote = false }) { Text(stringResource(R.string.cancel)) }
            },
            title = { Text(stringResource(R.string.openvpn_pending_title)) },
            text = { Text(stringResource(R.string.openvpn_pending)) }
        )
    }
}
