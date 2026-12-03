package dev.tsukistudio.nova.browser

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tsukistudio.nova.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabTray(vm: BrowserViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            stringResource(R.string.tabs),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyColumn {
            itemsIndexed(vm.tabs) { index, tab ->
                val selected = index == vm.selectedIndex
                Surface(
                    onClick = { vm.selectTab(index); onDismiss() },
                    color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        if (tab.isPrivate) {
                            Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.private_tab), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tab.title.ifBlank { if (tab.url.isBlank()) stringResource(R.string.untitled_tab) else tab.url },
                                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge
                            )
                            if (tab.url.isNotBlank()) {
                                Text(tab.url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { vm.closeTab(index) }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_tab))
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
            TextButton(onClick = { vm.newTab(""); onDismiss() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(stringResource(R.string.new_tab), modifier = Modifier.padding(start = 4.dp))
            }
            TextButton(onClick = { vm.newTab("", isPrivate = true); onDismiss() }) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Text(stringResource(R.string.new_private_tab), modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}
