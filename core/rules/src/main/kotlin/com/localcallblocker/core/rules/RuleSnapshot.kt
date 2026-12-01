package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule

/**
 * A rule paired with everything precomputed so evaluation touches no I/O and
 * compiles no regex on the hot path.
 *
 * @property normalizedPattern E.164-normalized pattern for EXACT/PREFIX.
 * @property regex precompiled pattern for REGEX rules.
 */
internal class CompiledRule(
    val rule: Rule,
    val normalizedPattern: String?,
    val regex: Regex?,
)

/**
 * Immutable, precompiled view of the active rule set for one profile. Rebuilt in
 * the background whenever rules, the active profile, or the contact book change,
 * then published to the engine via a single volatile reference.
 *
 * @property contacts normalized (E.164) numbers from the address book, for
 *   [MatchType.CONTACT] matching without a ContentResolver query at eval time.
 * @property defaultAction applied when no rule matches (the profile default).
 */
class RuleSnapshot internal constructor(
    internal val rules: List<CompiledRule>,
    internal val contacts: Set<String>,
    val defaultAction: Action,
    val region: String,
    val activeProfileId: Long?,
    internal val normalizer: PhoneNormalizer,
) {
    /** Normalizes an incoming raw number using this snapshot's region. */
    internal fun normalize(raw: String): String = normalizer.normalize(raw, region)

    companion object {
        /** An empty snapshot: no rules, everything falls through to [default]. */
        fun empty(default: Action = Action.SILENCE, region: String = "FR"): RuleSnapshot =
            RuleSnapshot(emptyList(), emptySet(), default, region, null, IdentityNormalizer)

        /**
         * Builds a snapshot off the hot path. Normalizes EXACT/PREFIX patterns
         * and contact numbers, precompiles REGEX patterns, drops disabled rules,
         * rules for other profiles, and rules that fail validation. Kept sorted
         * by (priority, id) so evaluation is a single first-match-wins scan.
         */
        fun build(
            rules: List<Rule>,
            activeProfileId: Long?,
            defaultAction: Action,
            contactNumbers: Collection<String>,
            region: String,
            normalizer: PhoneNormalizer,
        ): RuleSnapshot {
            val compiled = rules.asSequence()
                .filter { it.enabled }
                .filter { it.profileId == null || it.profileId == activeProfileId }
                .filter { RuleValidator.isCompilable(it) }
                .sortedWith(compareBy({ it.priority }, { it.id }))
                .map { rule -> compile(rule, region, normalizer) }
                .toList()

            val normalizedContacts = contactNumbers.asSequence()
                .map { normalizer.normalize(it, region) }
                .filter { it.isNotBlank() }
                .toHashSet()

            return RuleSnapshot(
                compiled, normalizedContacts, defaultAction, region, activeProfileId, normalizer,
            )
        }

        private fun compile(rule: Rule, region: String, normalizer: PhoneNormalizer): CompiledRule {
            return when (rule.matchType) {
                MatchType.EXACT, MatchType.PREFIX ->
                    CompiledRule(rule, normalizer.normalize(rule.pattern, region), null)
                MatchType.REGEX ->
                    CompiledRule(rule, null, Regex(rule.pattern))
                MatchType.CONTACT, MatchType.ANONYMOUS, MatchType.ANY ->
                    CompiledRule(rule, null, null)
            }
        }
    }
}
