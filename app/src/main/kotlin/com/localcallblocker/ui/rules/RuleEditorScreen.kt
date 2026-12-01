package com.localcallblocker.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.rules.PatternValidation
import com.localcallblocker.ui.components.SectionCard
import com.localcallblocker.ui.components.VerdictChip
import com.localcallblocker.ui.components.color
import com.localcallblocker.ui.components.label
import com.localcallblocker.ui.theme.OnMuted

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    ruleId: Long,
    onDone: () -> Unit,
    viewModel: RuleEditorViewModel = hiltViewModel(),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val validation by viewModel.validation.collectAsStateWithLifecycle()
    val sandbox by viewModel.sandbox.collectAsStateWithLifecycle()
    val testInput by viewModel.currentTestInput.collectAsStateWithLifecycle()
    val testAsSms by viewModel.currentTestAsSms.collectAsStateWithLifecycle()

    val patternRelevant = form.matchType in setOf(MatchType.EXACT, MatchType.PREFIX, MatchType.REGEX)
    val canSave = form.label.isNotBlank() &&
        (!patternRelevant || validation is PatternValidation.Ok)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ruleId > 0) "Modifier la règle" else "Nouvelle règle") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = form.label,
                onValueChange = { v -> viewModel.update { it.copy(label = v) } },
                label = { Text("Nom de la règle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SectionCard(title = "TYPE DE CORRESPONDANCE") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MatchType.entries.forEach { mt ->
                        FilterChip(form.matchType == mt, { viewModel.update { it.copy(matchType = mt) } }, { Text(mt.name) })
                    }
                }
            }

            if (patternRelevant) {
                OutlinedTextField(
                    value = form.pattern,
                    onValueChange = { v -> viewModel.update { it.copy(pattern = v) } },
                    label = { Text(if (form.matchType == MatchType.REGEX) "Expression régulière" else "Motif (numéro)") },
                    singleLine = true,
                    isError = validation is PatternValidation.Invalid,
                    supportingText = {
                        when (val v = validation) {
                            is PatternValidation.Invalid -> Text(v.message, color = MaterialTheme.colorScheme.error)
                            PatternValidation.Ok -> if (form.matchType == MatchType.REGEX) {
                                Text("Testée sur le numéro brut ET normalisé (match si l'un correspond).", color = OnMuted)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard(title = "ACTION") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action.entries.forEach { a ->
                        FilterChip(form.action == a, { viewModel.update { it.copy(action = a) } }, { Text(a.label()) })
                    }
                }
            }

            SectionCard(title = "CANAL") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Channel.entries.forEach { c ->
                        FilterChip(form.channel == c, { viewModel.update { it.copy(channel = c) } }, { Text(c.name) })
                    }
                }
                if (form.channel != Channel.CALL && form.matchType == MatchType.REGEX) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(form.matchBody, { v -> viewModel.update { it.copy(matchBody = v) } })
                        Spacer(Modifier.height(4.dp))
                        Text("  Appliquer aussi au contenu du SMS", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = form.priority.toString(),
                    onValueChange = { v -> viewModel.update { it.copy(priority = v.toIntOrNull() ?: it.priority) } },
                    label = { Text("Priorité") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Switch(form.enabled, { v -> viewModel.update { it.copy(enabled = v) } })
                    Text("  Activée", style = MaterialTheme.typography.bodyMedium)
                }
            }

            // --- Sandbox ---
            SectionCard(title = "BAC À SABLE DE TEST") {
                OutlinedTextField(
                    value = testInput,
                    onValueChange = viewModel::setTestInput,
                    label = { Text("Numéro ou message de test") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!testAsSms, { viewModel.setTestAsSms(false) }, { Text("Appel") })
                    FilterChip(testAsSms, { viewModel.setTestAsSms(true) }, { Text("SMS") })
                }
                Spacer(Modifier.height(8.dp))
                val s = sandbox
                if (s == null) {
                    Text("Saisis un numéro pour voir le verdict en temps réel.", color = OnMuted)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerdictChip(s.verdict)
                        Text(
                            if (s.usedDefault) "profil par défaut" else (s.matchedLabel ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (s.matchedIsCurrentRule) FontWeight.Bold else FontWeight.Normal,
                            color = if (s.matchedIsCurrentRule) s.verdict.color() else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text("Évalué en ${s.micros} µs", style = MaterialTheme.typography.labelMedium, color = OnMuted)
                    if (s.matchedIsCurrentRule) {
                        Text("✓ C'est cette règle qui décide.", style = MaterialTheme.typography.labelMedium, color = s.verdict.color())
                    }
                }
            }

            Button(onClick = { viewModel.save(onDone) }, enabled = canSave, modifier = Modifier.fillMaxWidth()) {
                Text("Enregistrer")
            }
        }
    }
}
