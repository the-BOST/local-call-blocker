package com.localcallblocker.ui.onboarding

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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.localcallblocker.ui.theme.OnMuted
import com.localcallblocker.ui.theme.Primary

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    var step by remember { mutableIntStateOf(0) }
    val lastStep = 5

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            when (step) {
                0 -> StepContent(
                    "Local Call Blocker",
                    "Bloque les appels et SMS indésirables — avant même la sonnerie. " +
                        "100 % hors-ligne : aucune donnée ne quitte ton téléphone, aucune permission réseau.",
                )
                1 -> StepContent(
                    "Rôle de filtrage",
                    "Local Call Blocker doit devenir l'app de filtrage d'appels pour rejeter un appel " +
                        "AVANT toute sonnerie (donc aucun son, même dans un casque Bluetooth).\n\n" +
                        "⚠ Cela désactive le filtre anti-spam de Google Phone.",
                    action = { viewModel.roleRequestIntent()?.let(roleLauncher::launch) },
                    actionLabel = "Accorder le rôle",
                )
                2 -> StepContent(
                    "Accès aux contacts",
                    "Pour laisser passer sans bruit les numéros de ton répertoire (liste blanche).",
                    action = { contactsLauncher.launch(android.Manifest.permission.READ_CONTACTS) },
                    actionLabel = "Autoriser les contacts",
                )
                3 -> StepContent(
                    "Optimisation batterie",
                    "Sans exclusion, le système peut tuer l'app et tu ne serais plus protégé. " +
                        "Autorise les notifications pour être prévenu si le rôle est perdu.",
                    action = { notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                    actionLabel = "Autoriser les notifications",
                )
                4 -> FilterLevelStep(viewModel)
                5 -> SmsModuleStep(viewModel)
            }
        }

        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(lastStep + 1) { i ->
                    Text(if (i == step) "●" else "○", color = if (i == step) Primary else OnMuted, modifier = Modifier.padding(2.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { if (step > 0) step-- }, enabled = step > 0) { Text("Précédent") }
                if (step < lastStep) {
                    Button(onClick = { step++ }) { Text("Suivant") }
                } else {
                    Button(onClick = { viewModel.complete(); onFinished() }) { Text("Terminer") }
                }
            }
        }
    }
}

@Composable
private fun StepContent(
    title: String,
    body: String,
    action: (() -> Unit)? = null,
    actionLabel: String = "",
) {
    Text(title, style = MaterialTheme.typography.headlineMedium, color = Primary)
    Spacer(Modifier.height(16.dp))
    Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    if (action != null) {
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = action) { Text(actionLabel) }
    }
}

@Composable
private fun FilterLevelStep(viewModel: OnboardingViewModel) {
    Text("Niveau de filtrage", style = MaterialTheme.typography.headlineMedium, color = Primary)
    Spacer(Modifier.height(16.dp))
    Text(
        "Équilibré (recommandé) : un inconnu passe en silence — un médecin ou un livreur " +
            "reste joignable sans faire de bruit.\n\nStrict : un inconnu est rejeté.",
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = { viewModel.setFilterLevel(strict = false) }) { Text("Équilibré") }
        OutlinedButton(onClick = { viewModel.setFilterLevel(strict = true) }) { Text("Strict") }
    }
}

@Composable
private fun SmsModuleStep(viewModel: OnboardingViewModel) {
    Text("Filtrage SMS (optionnel)", style = MaterialTheme.typography.headlineMedium, color = Primary)
    Spacer(Modifier.height(16.dp))
    Text(
        "Android ne permet de bloquer un SMS que si Local Call Blocker devient ton app de messagerie " +
            "par défaut. C'est désactivé par défaut — tu pourras l'activer plus tard dans les Réglages.",
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text("Tu peux terminer sans activer le SMS.", style = MaterialTheme.typography.labelMedium, color = OnMuted)
}
