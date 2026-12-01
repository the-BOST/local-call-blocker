package com.localcallblocker.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas as DrawCanvas
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.localcallblocker.ui.components.LabeledBar
import com.localcallblocker.ui.components.ProtectionIndicator
import com.localcallblocker.ui.components.SectionCard
import com.localcallblocker.ui.components.StatTile
import com.localcallblocker.ui.theme.OnMuted
import com.localcallblocker.ui.theme.Primary
import com.localcallblocker.ui.theme.PrimaryDim

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    onOpenDiagnostics: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Local Call Blocker", style = MaterialTheme.typography.headlineMedium)

        SectionCard {
            ProtectionIndicator(active = state.protectionActive)
            val diag = state.diagnostics
            if (diag != null && !diag.roleHeld) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Le rôle de filtrage n'est pas actif — les appels ne sont pas filtrés.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onOpenDiagnostics) { Text("Ouvrir le diagnostic") }
            }
        }

        SectionCard(title = "PROFIL ACTIF") {
            Text(
                state.activeProfileName ?: "Aucun (action de base)",
                style = MaterialTheme.typography.titleLarge,
            )
            if (state.overrideActive) {
                Text(
                    "Forcé manuellement — ${state.overrideRemainingMinutes} min restantes",
                    style = MaterialTheme.typography.labelMedium,
                    color = Primary,
                )
                TextButton(onClick = { viewModel.clearOverride() }) { Text("Annuler l'override") }
            }
            if (state.profiles.isNotEmpty()) {
                var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                TextButton(onClick = { expanded = !expanded }) { Text("Forcer un profil pour 2 h") }
                if (expanded) {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.profiles.forEach { p ->
                            androidx.compose.material3.AssistChip(
                                onClick = { viewModel.forceProfile(p.id, 120); expanded = false },
                                label = { Text(p.name) },
                            )
                        }
                    }
                }
            }
        }

        SectionCard(title = "BLOCAGES") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatTile(state.blockedToday.toString(), "aujourd'hui")
                StatTile(state.blockedWeek.toString(), "7 jours", accent = MaterialTheme.colorScheme.onBackground)
                StatTile(state.total.toString(), "total", accent = OnMuted)
            }
        }

        SectionCard(title = "30 DERNIERS JOURS") {
            Histogram(state.dailyCounts, Modifier.fillMaxWidth().height(120.dp))
        }

        SectionCard(title = "RÉPARTITION HORAIRE") {
            Heatmap(state.hourlyCounts, Modifier.fillMaxWidth().height(40.dp))
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0 h", style = MaterialTheme.typography.labelMedium, color = OnMuted)
                Text("12 h", style = MaterialTheme.typography.labelMedium, color = OnMuted)
                Text("23 h", style = MaterialTheme.typography.labelMedium, color = OnMuted)
            }
        }

        if (state.topRules.isNotEmpty()) {
            SectionCard(title = "TOP RÈGLES DÉCLENCHÉES") {
                val max = state.topRules.maxOf { it.hits }
                state.topRules.forEach { LabeledBar(it.label, it.hits, max) }
            }
        }

        if (state.neverTriggeredRules.isNotEmpty()) {
            SectionCard(title = "JAMAIS DÉCLENCHÉES (à nettoyer ?)") {
                state.neverTriggeredRules.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyMedium, color = OnMuted)
                }
            }
        }

        SectionCard(title = "PERFORMANCE D'ÉVALUATION") {
            val degraded = state.evalP99Micros > 5_000
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatTile("${state.evalMedianMicros} µs", "médiane")
                StatTile(
                    "${state.evalP99Micros} µs",
                    "p99",
                    accent = if (degraded) MaterialTheme.colorScheme.error else Primary,
                )
            }
        }
    }
}

@Composable
private fun Histogram(values: List<Int>, modifier: Modifier = Modifier) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val anim by animateFloatAsState(targetValue = 1f, label = "hist")
    DrawCanvas(modifier) {
        if (values.isEmpty()) return@DrawCanvas
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val h = (v.toFloat() / max) * size.height * anim
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (v > 0) Primary else PrimaryDim.copy(alpha = 0.25f),
                topLeft = Offset(x, size.height - h.coerceAtLeast(2f)),
                size = Size(barWidth, h.coerceAtLeast(2f)),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    }
}

@Composable
private fun Heatmap(hours: List<Int>, modifier: Modifier = Modifier) {
    val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
    DrawCanvas(modifier) {
        val gap = 2.dp.toPx()
        val cellWidth = (size.width - gap * 23) / 24
        hours.forEachIndexed { i, v ->
            val intensity = v.toFloat() / max
            drawRoundRect(
                color = Primary.copy(alpha = 0.15f + 0.85f * intensity),
                topLeft = Offset(i * (cellWidth + gap), 0f),
                size = Size(cellWidth, size.height),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    }
}
