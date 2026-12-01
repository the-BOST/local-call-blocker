package com.localcallblocker.ui.diagnostics

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.ui.components.SectionCard
import com.localcallblocker.ui.theme.OnMuted
import com.localcallblocker.ui.theme.Success
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diagnostic") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val s = state
            if (s == null) {
                Text("Chargement…", color = OnMuted)
                return@Column
            }

            SectionCard {
                CheckRow("Rôle de filtrage d'appels détenu", s.roleHeld)
                if (!s.roleHeld) {
                    Text(
                        "Prendre ce rôle désactive le filtre anti-spam de Google Phone. " +
                            "C'est nécessaire pour bloquer un appel AVANT toute sonnerie.",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnMuted,
                    )
                    OutlinedButton(
                        onClick = { viewModel.roleRequestIntent()?.let(roleLauncher::launch) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Devenir l'app de filtrage") }
                }
            }

            SectionCard {
                CheckRow("Exclu de l'optimisation batterie", s.ignoringBatteryOptimizations)
                if (!s.ignoringBatteryOptimizations) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Exclure de l'optimisation batterie") }
                }
            }

            SectionCard {
                CheckRow("Permission Contacts (liste blanche)", s.contactsPermissionGranted)
                if (!s.contactsPermissionGranted) {
                    OutlinedButton(
                        onClick = { contactsLauncher.launch(android.Manifest.permission.READ_CONTACTS) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Autoriser l'accès aux contacts") }
                }
            }

            SectionCard(title = "DERNIER APPEL SCREENÉ") {
                Text(
                    if (s.lastScreenedAtMillis == 0L) "Aucun pour l'instant." else formatMillis(s.lastScreenedAtMillis),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "Une date ancienne peut signaler une perte silencieuse du rôle après une mise à jour système.",
                    style = MaterialTheme.typography.labelMedium,
                    color = OnMuted,
                )
            }

            SectionCard(title = "CONSTRUCTEURS AGRESSIFS") {
                Text(
                    "Sur MIUI (Xiaomi), One UI (Samsung) ou ColorOS (Oppo), l'autostart et la gestion " +
                        "d'énergie peuvent tuer l'app ou lui retirer le rôle. Autorise l'autostart et " +
                        "verrouille l'app dans les récents.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = if (ok) "OK" else "Manquant",
            tint = if (ok) Success else MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(0.dp))
        Text("  $label", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

private val fmt = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.FRANCE)
private fun formatMillis(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime().format(fmt)
