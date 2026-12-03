package dev.tsukistudio.nova.browser

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.tsukistudio.nova.R

private val RECOMMENDED = listOf(
    Triple("ublock-origin", "uBlock Origin", "Efficient wide-spectrum content blocker."),
    Triple("darkreader", "Dark Reader", "Dark mode for every website.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsScreen(vm: ExtensionsViewModel = viewModel(), onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.extensions)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            if (vm.busy) {
                item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
            }
            vm.error?.let { err ->
                item {
                    Text(
                        stringResource(R.string.extension_error, err),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            item {
                Text(
                    stringResource(R.string.extensions_installed),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            items(vm.addons) { addon ->
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(addon.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                addon.version + if (addon.isBuiltIn) " · " + stringResource(R.string.built_in) else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (addon.description.isNotBlank()) {
                                Text(
                                    addon.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = addon.enabled,
                            onCheckedChange = { vm.toggle(addon, it) },
                            enabled = !addon.isBuiltIn
                        )
                        if (!addon.isBuiltIn) {
                            IconButton(onClick = { vm.uninstall(addon) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.uninstall))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.extensions_recommended),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            items(RECOMMENDED) { (slug, name, desc) ->
                val installed = vm.addons.any { it.name.equals(name, ignoreCase = true) }
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (installed) {
                            Text(stringResource(R.string.installed), color = MaterialTheme.colorScheme.primary)
                        } else {
                            TextButton(onClick = { vm.install(slug) }, enabled = !vm.busy) {
                                Text(stringResource(R.string.install))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.extensions_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
