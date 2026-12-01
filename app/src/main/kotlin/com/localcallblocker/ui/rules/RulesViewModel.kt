package com.localcallblocker.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.model.Rule
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RulesViewModel @Inject constructor(
    private val ruleRepository: RuleRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val searchQuery: StateFlow<String> = query

    val rules: StateFlow<List<Rule>> = combine(ruleRepository.observeRules(), query) { rules, q ->
        if (q.isBlank()) rules
        else rules.filter { it.label.contains(q, true) || it.pattern.contains(q, true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) { query.value = value }

    fun toggle(rule: Rule, enabled: Boolean) = viewModelScope.launch {
        ruleRepository.setEnabled(rule.id, enabled)
    }

    fun delete(rule: Rule) = viewModelScope.launch { ruleRepository.delete(rule) }

    fun duplicate(rule: Rule) = viewModelScope.launch {
        ruleRepository.upsert(rule.copy(id = 0, label = "${rule.label} (copie)"))
    }

    /** Move a rule up/down; priority follows the visual order. */
    fun move(rule: Rule, up: Boolean) = viewModelScope.launch {
        val ordered = ruleRepository.getRules().sortedWith(compareBy({ it.priority }, { it.id })).toMutableList()
        val index = ordered.indexOfFirst { it.id == rule.id }
        if (index < 0) return@launch
        val target = if (up) index - 1 else index + 1
        if (target !in ordered.indices) return@launch
        val tmp = ordered[index]; ordered[index] = ordered[target]; ordered[target] = tmp
        ruleRepository.reorder(ordered.map { it.id })
    }
}
