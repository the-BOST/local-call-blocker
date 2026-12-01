package com.localcallblocker.ui.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Schedule
import com.localcallblocker.ui.components.SectionCard
import com.localcallblocker.ui.components.label
import com.localcallblocker.ui.theme.OnMuted
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    onBack: () -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel(),
) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profils & planification") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            profiles.forEach { profile ->
                ProfileCard(
                    profile = profile,
                    schedules = schedules.filter { it.profileId == profile.id },
                    onSetDefault = { viewModel.setDefaultAction(profile, it) },
                    onAddNight = { viewModel.addNightSchedule(profile.id) },
                    onToggle = { s, e -> viewModel.toggleSchedule(s, e) },
                    onDelete = { viewModel.deleteSchedule(it) },
                )
            }
            Text(
                "Le profil « Paranoïa » (rejet par défaut) ne s'active jamais tout seul : " +
                    "utilise « Forcer un profil » sur le tableau de bord.",
                style = MaterialTheme.typography.labelMedium,
                color = OnMuted,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(
    profile: Profile,
    schedules: List<Schedule>,
    onSetDefault: (Action) -> Unit,
    onAddNight: () -> Unit,
    onToggle: (Schedule, Boolean) -> Unit,
    onDelete: (Schedule) -> Unit,
) {
    SectionCard(title = profile.name.uppercase()) {
        Text("Action si aucune règle ne matche :", style = MaterialTheme.typography.labelMedium, color = OnMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action.entries.forEach { a ->
                FilterChip(profile.defaultAction == a, { onSetDefault(a) }, { Text(a.label()) })
            }
        }
        Spacer(Modifier.height(8.dp))
        if (schedules.isEmpty()) {
            Text("Aucune plage horaire.", style = MaterialTheme.typography.bodyMedium, color = OnMuted)
        } else {
            schedules.forEach { s -> ScheduleRow(s, { onToggle(s, it) }, { onDelete(s) }) }
        }
        TextButton(onClick = onAddNight) { Text("Ajouter mode nuit (22 h – 7 h)") }
    }
}

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)

@Composable
private fun ScheduleRow(schedule: Schedule, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "${schedule.start.format(timeFmt)} → ${schedule.end.format(timeFmt)}" +
                    if (schedule.crossesMidnight) " (nuit)" else "",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                schedule.daysOfWeek.sortedBy { it.value }.joinToString(" ") {
                    it.getDisplayName(TextStyle.SHORT, Locale.FRANCE)
                },
                style = MaterialTheme.typography.labelMedium,
                color = OnMuted,
            )
        }
        Switch(checked = schedule.enabled, onCheckedChange = onToggle)
        IconButton(onDelete) { Icon(Icons.Filled.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error) }
    }
}
