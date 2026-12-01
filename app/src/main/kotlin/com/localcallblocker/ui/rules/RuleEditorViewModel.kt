package com.localcallblocker.ui.rules

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.phone.RegionProvider
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule
import com.localcallblocker.core.rules.PatternValidation
import com.localcallblocker.core.rules.PhoneNormalizer
import com.localcallblocker.core.rules.RuleEngine
import com.localcallblocker.core.rules.RuleSnapshot
import com.localcallblocker.core.rules.RuleValidator
import com.localcallblocker.core.rules.ScreeningRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RuleForm(
    val id: Long = 0,
    val label: String = "",
    val matchType: MatchType = MatchType.PREFIX,
    val pattern: String = "",
    val action: Action = Action.REJECT,
    val channel: Channel = Channel.CALL,
    val priority: Int = 100,
    val enabled: Boolean = true,
    val matchBody: Boolean = false,
) {
    /** Transient id used so the unsaved rule participates in sandbox precedence. */
    val sandboxId: Long get() = if (id > 0) id else -1L

    fun toRule() = Rule(sandboxId, label.ifBlank { "(sans nom)" }, matchType, pattern, action, channel, priority, enabled, null, matchBody)
}

data class SandboxResult(
    val matchedLabel: String?,
    val verdict: Action,
    val micros: Long,
    val usedDefault: Boolean,
    val matchedIsCurrentRule: Boolean,
)

@HiltViewModel
class RuleEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ruleRepository: RuleRepository,
    private val normalizer: PhoneNormalizer,
    private val regionProvider: RegionProvider,
) : ViewModel() {

    private val ruleId: Long = savedStateHandle.get<String>("id")?.toLongOrNull() ?: 0L

    private val _form = MutableStateFlow(RuleForm())
    val form: StateFlow<RuleForm> = _form

    private val testInput = MutableStateFlow("")
    private val testAsSms = MutableStateFlow(false)
    val currentTestInput: StateFlow<String> get() = testInput
    val currentTestAsSms: StateFlow<Boolean> get() = testAsSms

    private val allRules = MutableStateFlow<List<Rule>>(emptyList())

    val validation: StateFlow<PatternValidation> = _form
        .map { RuleValidator.validate(it.matchType, it.pattern) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PatternValidation.Ok)

    val sandbox: StateFlow<SandboxResult?> = combine(_form, testInput, testAsSms, allRules) { form, input, asSms, rules ->
        if (input.isBlank()) null else evaluateSandbox(form, input, asSms, rules)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { allRules.value = ruleRepository.getRules() }
        if (ruleId > 0) {
            viewModelScope.launch {
                ruleRepository.getRule(ruleId)?.let { r ->
                    _form.value = RuleForm(r.id, r.label, r.matchType, r.pattern, r.action, r.channel, r.priority, r.enabled, r.matchBody)
                }
            }
        }
    }

    fun update(transform: (RuleForm) -> RuleForm) { _form.value = transform(_form.value) }
    fun setTestInput(value: String) { testInput.value = value }
    fun setTestAsSms(value: Boolean) { testAsSms.value = value }

    fun save(onSaved: () -> Unit) = viewModelScope.launch {
        val f = _form.value
        ruleRepository.upsert(f.toRule().copy(id = f.id))
        onSaved()
    }

    private fun evaluateSandbox(form: RuleForm, input: String, asSms: Boolean, persisted: List<Rule>): SandboxResult {
        // Merge the (unsaved) edited rule into the persisted set so precedence is real.
        val merged = persisted.filter { it.id != form.sandboxId } + form.toRule()
        val region = regionProvider.currentRegion()
        val snapshot = RuleSnapshot.build(
            rules = merged,
            activeProfileId = null,
            defaultAction = Action.SILENCE,
            contactNumbers = emptyList(),
            region = region,
            normalizer = normalizer,
        )
        val engine = RuleEngine(snapshot)
        val channel = if (asSms) Channel.SMS else Channel.CALL
        // For SMS we test the input as both sender number and body.
        val request = ScreeningRequest(
            rawNumber = input.takeIf { it.isNotBlank() && it.lowercase() != "masqué" },
            channel = channel,
            body = if (asSms) input else null,
        )
        val result = engine.evaluate(request)
        return SandboxResult(
            matchedLabel = result.matchedRuleLabel,
            verdict = result.action,
            micros = result.evalMicros,
            usedDefault = result.usedDefault,
            matchedIsCurrentRule = result.matchedRuleId == form.sandboxId,
        )
    }
}
