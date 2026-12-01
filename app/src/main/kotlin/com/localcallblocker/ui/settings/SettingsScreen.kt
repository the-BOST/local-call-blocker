package com.localcallblocker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.core.data.settings.Retention
import com.localcallblocker.core.data.transfer.ImportStrategy
import com.localcallblocker.ui.components.SectionCard
import com.localcallblocker.ui.theme.OnMuted
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onOpenDiagnostics: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenQuarantine: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val pending by viewModel.pendingImport.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackScope = androidx.compose.runtime.rememberCoroutineScope()

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportJson)
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.stageImport(it, isCsv = false) }
    }
    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.stageImport(it, isCsv = true) }
    }
    val smsRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    // Surface messages via Toast (kept simple; no persistent snackbar host here).
    LaunchedEffect(message) {
        message?.let {
            val text = when (it) {
                is UserMessage.Info -> it.text
                is UserMessage.Error -> it.text
            }
            android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Réglages", style = MaterialTheme.typography.headlineMedium)

        SectionCard(title = "PROTECTION") {
            ToggleRow("Blocage activé", settings.blockingEnabled, viewModel::setBlockingEnabled)
            OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.fillMaxWidth()) {
                Text("Diagnostic du rôle")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenProfiles, modifier = Modifier.fillMaxWidth()) {
                Text("Profils & planification")
            }
        }

        SectionCard(title = "APPELS") {
            ToggleRow(
                "Conserver les appels bloqués dans le journal système",
                !settings.skipCallLog,
                { viewModel.setSkipCallLog(!it) },
            )
            Text(
                "Recommandé : garder une trace permet de repérer un blocage abusif.",
                style = MaterialTheme.typography.labelMedium,
                color = OnMuted,
            )
        }

        SectionCard(title = "MODULE SMS") {
            ToggleRow("Filtrage SMS (remplace ton app de messagerie)", settings.smsModuleEnabled) { enable ->
                if (enable) {
                    viewModel.enableSmsModule()
                    viewModel.smsRoleIntent()?.let(smsRoleLauncher::launch)
                } else {
                    viewModel.disableSmsModule()
                }
            }
            Text(
                "Désactivé par défaut. Activer demande de devenir l'application SMS par défaut. " +
                    "Aucune permission SMS n'est demandée tant que le module est désactivé.",
                style = MaterialTheme.typography.labelMedium,
                color = OnMuted,
            )
            if (settings.smsModuleEnabled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenQuarantine, modifier = Modifier.fillMaxWidth()) {
                    Text("Quarantaine SMS")
                }
            }
        }

        SectionCard(title = "JOURNAL — RÉTENTION") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Retention.entries.forEach { r ->
                    FilterChip(
                        selected = settings.retention == r,
                        onClick = { viewModel.setRetention(r) },
                        label = { Text(if (r.days == 0) "Illimité" else "${r.days} j") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = viewModel::clearJournal) { Text("Effacer le journal") }
        }

        SectionCard(title = "RÈGLES ARCEP") {
            Text("Recharge les plages de démarchage par défaut sans écraser tes règles.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = viewModel::reloadArcep, modifier = Modifier.fillMaxWidth()) {
                Text("Recharger les règles ARCEP par défaut")
            }
        }

        SectionCard(title = "IMPORT / EXPORT") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exportJson.launch("localcallblocker-export.json") }, modifier = Modifier.weight(1f)) { Text("Export JSON") }
                OutlinedButton(onClick = { exportCsv.launch("localcallblocker-rules.csv") }, modifier = Modifier.weight(1f)) { Text("Export CSV") }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { importJson.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) { Text("Import JSON") }
                OutlinedButton(onClick = { importCsv.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values")) }, modifier = Modifier.weight(1f)) { Text("Import CSV") }
            }
        }

        Text(
            "100 % hors-ligne — aucune donnée ne quitte le téléphone. Aucune permission réseau.",
            style = MaterialTheme.typography.labelMedium,
            color = OnMuted,
        )
    }

    val p = pending
    if (p != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("Prévisualisation de l'import") },
            text = {
                Column {
                    Text("${p.preview.rulesToAdd} règle(s) à ajouter")
                    Text("${p.preview.rulesInConflict} en conflit")
                    Text("${p.preview.profilesToAdd} profil(s), ${p.preview.schedulesToAdd} planning(s)")
                    Spacer(Modifier.height(8.dp))
                    Text("Choisis la stratégie :", style = MaterialTheme.typography.labelMedium, color = OnMuted)
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = { viewModel.applyImport(ImportStrategy.MERGE) }) { Text("Fusionner") }
                    TextButton(onClick = { viewModel.applyImport(ImportStrategy.REPLACE) }) { Text("Remplacer") }
                    TextButton(onClick = { viewModel.applyImport(ImportStrategy.SKIP_CONFLICTS) }) { Text("Ignorer les conflits") }
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelImport) { Text("Annuler") } },
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
