package com.localcallblocker.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JournalFilters(
    val channel: Channel? = null,
    val verdict: Action? = null,
    val query: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val ruleRepository: RuleRepository,
) : ViewModel() {

    private val _filters = MutableStateFlow(JournalFilters())
    val filters: StateFlow<JournalFilters> = _filters.asStateFlow()

    val events: StateFlow<List<BlockEvent>> = _filters
        .flatMapLatest { f -> journalRepository.observeFiltered(f.channel, f.verdict, f.query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setChannel(channel: Channel?) { _filters.value = _filters.value.copy(channel = channel) }
    fun setVerdict(verdict: Action?) { _filters.value = _filters.value.copy(verdict = verdict) }
    fun setQuery(query: String) { _filters.value = _filters.value.copy(query = query) }

    /** "Débloquer et whitelister" — EXACT/ALLOW rule at priority 0. */
    fun whitelist(event: BlockEvent) = upsertExactRule(event, Action.ALLOW, priority = 0, label = "Autorisé")

    /** "Bloquer définitivement" — EXACT/REJECT rule. */
    fun blockPermanently(event: BlockEvent) = upsertExactRule(event, Action.REJECT, priority = 50, label = "Bloqué")

    private fun upsertExactRule(event: BlockEvent, action: Action, priority: Int, label: String) {
        val number = event.normalizedNumber ?: event.rawNumber ?: return
        viewModelScope.launch {
            ruleRepository.upsert(
                Rule(
                    id = 0,
                    label = "$label $number",
                    matchType = MatchType.EXACT,
                    pattern = number,
                    action = action,
                    channel = event.channel,
                    priority = priority,
                    enabled = true,
                    profileId = null,
                ),
            )
        }
    }
}
