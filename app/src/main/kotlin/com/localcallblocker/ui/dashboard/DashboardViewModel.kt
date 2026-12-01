package com.localcallblocker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.ProfileRepository
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.data.repository.effectiveProfileId
import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Rule
import com.localcallblocker.feature.calls.diagnostics.DiagnosticsRepository
import com.localcallblocker.feature.calls.diagnostics.DiagnosticsState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TopRule(val label: String, val hits: Int)

data class DashboardState(
    val blockedToday: Int = 0,
    val blockedWeek: Int = 0,
    val total: Int = 0,
    val dailyCounts: List<Int> = List(30) { 0 }, // oldest -> newest
    val hourlyCounts: List<Int> = List(24) { 0 }, // spam distribution by hour
    val topRules: List<TopRule> = emptyList(),
    val neverTriggeredRules: List<String> = emptyList(),
    val evalMedianMicros: Long = 0,
    val evalP99Micros: Long = 0,
    val protectionActive: Boolean = false,
    val diagnostics: DiagnosticsState? = null,
    val profiles: List<Profile> = emptyList(),
    val activeProfileName: String? = null,
    val overrideActive: Boolean = false,
    val overrideRemainingMinutes: Long = 0,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    journalRepository: JournalRepository,
    ruleRepository: RuleRepository,
    diagnosticsRepository: DiagnosticsRepository,
    profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val coordinator: SnapshotCoordinator,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    val state: StateFlow<DashboardState> = combine(
        journalRepository.observeAll(),
        ruleRepository.observeRules(),
        diagnosticsRepository.observe(),
        profileRepository.observeProfiles(),
        settingsRepository.settings,
    ) { events, rules, diagnostics, profiles, settings ->
        buildState(events, rules, diagnostics, profiles, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    /** Force a profile for [durationMinutes]; overrides the schedule/base. */
    fun forceProfile(profileId: Long, durationMinutes: Long) = viewModelScope.launch {
        val until = System.currentTimeMillis() + durationMinutes * 60_000
        settingsRepository.setManualOverride(profileId, until)
        coordinator.refresh()
    }

    fun clearOverride() = viewModelScope.launch {
        settingsRepository.clearManualOverride()
        coordinator.refresh()
    }

    private fun buildState(
        events: List<BlockEvent>,
        rules: List<Rule>,
        diagnostics: DiagnosticsState,
        profiles: List<Profile>,
        settings: Settings,
    ): DashboardState {
        val now = System.currentTimeMillis()
        val effectiveId = settings.effectiveProfileId(now)
        val overrideActive = settings.manualOverrideProfileId != null && now < settings.manualOverrideUntilMillis
        val remainingMin = if (overrideActive) (settings.manualOverrideUntilMillis - now) / 60_000 else 0
        val blocked = events.filter { it.verdict != Action.ALLOW }
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val startOfWeek = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()

        // 30-day daily histogram (index 0 = 29 days ago, 29 = today).
        val daily = IntArray(30)
        val hourly = IntArray(24)
        blocked.forEach { e ->
            val date = Instant.ofEpochMilli(e.timestampMillis).atZone(zone).toLocalDate()
            val dayIndex = 29 - (today.toEpochDay() - date.toEpochDay()).toInt()
            if (dayIndex in 0..29) daily[dayIndex]++
            val hour = Instant.ofEpochMilli(e.timestampMillis).atZone(zone).hour
            hourly[hour]++
        }

        val hitsByRule = blocked.mapNotNull { it.matchedRuleId }.groupingBy { it }.eachCount()
        val labelById = rules.associate { it.id to it.label }
        val topRules = hitsByRule.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { TopRule(labelById[it.key] ?: "Règle #${it.key}", it.value) }
        val neverTriggered = rules
            .filter { it.enabled && it.id !in hitsByRule.keys }
            .map { it.label }
            .take(10)

        val evalTimes = events.map { it.evalMicros }.filter { it > 0 }.sorted()
        val median = evalTimes.getOrNull(evalTimes.size / 2) ?: 0
        val p99 = evalTimes.getOrNull((evalTimes.size * 99 / 100).coerceAtMost(evalTimes.size - 1)) ?: 0

        return DashboardState(
            blockedToday = blocked.count { it.timestampMillis >= startOfToday },
            blockedWeek = blocked.count { it.timestampMillis >= startOfWeek },
            total = blocked.size,
            dailyCounts = daily.toList(),
            hourlyCounts = hourly.toList(),
            topRules = topRules,
            neverTriggeredRules = neverTriggered,
            evalMedianMicros = median,
            evalP99Micros = p99,
            protectionActive = diagnostics.isHealthy,
            diagnostics = diagnostics,
            profiles = profiles,
            activeProfileName = profiles.firstOrNull { it.id == effectiveId }?.name,
            overrideActive = overrideActive,
            overrideRemainingMinutes = remainingMin,
        )
    }
}
