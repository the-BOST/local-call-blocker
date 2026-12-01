package com.localcallblocker.ui.journal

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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import com.localcallblocker.ui.components.VerdictChip
import com.localcallblocker.ui.components.label
import com.localcallblocker.ui.theme.OnMuted
import com.localcallblocker.ui.theme.Success
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun JournalScreen(
    onViewRule: (Long) -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Journal", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = filters.query,
            onValueChange = viewModel::setQuery,
            label = { Text("Rechercher un numéro") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filters.channel == Channel.CALL, { viewModel.setChannel(if (filters.channel == Channel.CALL) null else Channel.CALL) }, { Text("Appels") })
            FilterChip(filters.channel == Channel.SMS, { viewModel.setChannel(if (filters.channel == Channel.SMS) null else Channel.SMS) }, { Text("SMS") })
            FilterChip(filters.verdict == Action.REJECT, { viewModel.setVerdict(if (filters.verdict == Action.REJECT) null else Action.REJECT) }, { Text("Rejetés") })
            FilterChip(filters.verdict == Action.SILENCE, { viewModel.setVerdict(if (filters.verdict == Action.SILENCE) null else Action.SILENCE) }, { Text("Silence") })
        }
        Spacer(Modifier.height(8.dp))

        if (events.isEmpty()) {
            Text("Aucun événement.", color = OnMuted, modifier = Modifier.padding(top = 24.dp))
        } else {
            val grouped = events.groupBy {
                Instant.ofEpochMilli(it.timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            }
            LazyColumn(Modifier.fillMaxSize()) {
                grouped.forEach { (day, dayEvents) ->
                    item(key = "h-$day") {
                        Text(
                            day.formatDay(),
                            style = MaterialTheme.typography.labelMedium,
                            color = OnMuted,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    items(dayEvents, key = { it.id }) { event ->
                        JournalRow(
                            event = event,
                            onWhitelist = { viewModel.whitelist(event) },
                            onBlock = { viewModel.blockPermanently(event) },
                            onViewRule = { event.matchedRuleId?.let(onViewRule) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)

@Composable
private fun JournalRow(
    event: BlockEvent,
    onWhitelist: () -> Unit,
    onBlock: () -> Unit,
    onViewRule: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                event.normalizedNumber ?: event.rawNumber ?: "Numéro masqué",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val time = Instant.ofEpochMilli(event.timestampMillis).atZone(ZoneId.systemDefault()).toLocalTime()
            val rule = event.matchedRuleLabel ?: "profil par défaut"
            Text(
                "${time.format(timeFmt)} · ${event.channel.name} · $rule" + if (event.failureMarker) "  ⚠ échec moteur" else "",
                style = MaterialTheme.typography.labelMedium,
                color = OnMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        VerdictChip(event.verdict)
        IconButton(onClick = onWhitelist) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Débloquer et whitelister", tint = Success)
        }
        IconButton(onClick = onBlock) {
            Icon(Icons.Filled.Block, contentDescription = "Bloquer définitivement", tint = MaterialTheme.colorScheme.error)
        }
    }
}

private fun LocalDate.formatDay(): String {
    val today = LocalDate.now()
    return when (this) {
        today -> "Aujourd'hui"
        today.minusDays(1) -> "Hier"
        else -> format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE))
    }
}
