package com.localcallblocker.ui.quarantine

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.ui.theme.OnMuted
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QuarantineScreen(
    onBack: () -> Unit,
    viewModel: QuarantineViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quarantaine SMS") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") } },
                actions = { TextButton(onClick = viewModel::clear) { Text("Tout effacer") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (items.isEmpty()) {
                Text(
                    "Aucun SMS en quarantaine. Les SMS rejetés apparaîtront ici — jamais supprimés en silence.",
                    color = OnMuted,
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(items, key = { it.id }) { sms ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(sms.address ?: "Inconnu", style = MaterialTheme.typography.bodyLarge)
                                Text(sms.body, style = MaterialTheme.typography.bodyMedium, color = OnMuted)
                                Text(
                                    "${formatMillis(sms.timestampMillis)} · ${sms.matchedRuleLabel ?: "règle"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnMuted,
                                )
                            }
                            IconButton(onClick = { viewModel.delete(sms.id) }) {
                                Icon(Icons.Filled.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

private val fmt = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.FRANCE)
private fun formatMillis(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime().format(fmt)
