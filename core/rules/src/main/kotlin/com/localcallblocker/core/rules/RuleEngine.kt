package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType

/**
 * The evaluation core. Holds an immutable [RuleSnapshot] behind a single
 * volatile reference; [evaluate] runs entirely in memory (no I/O, no regex
 * compilation) so it stays well within the ~5 s system budget of
 * `onScreenCall`, which runs on the main thread.
 *
 * Robustness contract:
 * - The whole evaluation is wrapped so any internal error falls back to
 *   [Action.ALLOW] (never block every call because of a bug), flagged as a
 *   failure for the journal.
 * - A single rule whose regex blows the [InterruptibleCharSequence] step budget
 *   is skipped (not fatal), its id reported for auto-disabling.
 */
class RuleEngine(initial: RuleSnapshot = RuleSnapshot.empty()) {

    @Volatile
    var snapshot: RuleSnapshot = initial
        private set

    /** Atomically publishes a freshly built snapshot. */
    fun updateSnapshot(newSnapshot: RuleSnapshot) {
        snapshot = newSnapshot
    }

    fun evaluate(request: ScreeningRequest): Evaluation {
        val start = System.nanoTime()
        val current = snapshot
        val tripped = ArrayList<Long>(0)
        return try {
            val normalized = request.rawNumber
                ?.let { current.normalize(it) }
                ?.takeIf { it.isNotBlank() }

            for (compiled in current.rules) {
                if (!compiled.rule.channel.appliesTo(request.channel)) continue

                val matched = try {
                    matches(compiled, request.rawNumber, normalized, request.body, current.contacts)
                } catch (e: RegexBudgetExceededException) {
                    // Pathological rule (step budget): skip, flag for auto-disable.
                    tripped += compiled.rule.id
                    false
                } catch (e: StackOverflowError) {
                    // Catastrophic backtracking can overflow the regex engine's
                    // recursion before the step budget trips — treat identically.
                    tripped += compiled.rule.id
                    false
                }

                if (matched) {
                    return Evaluation(
                        action = compiled.rule.action,
                        matchedRuleId = compiled.rule.id,
                        matchedRuleLabel = compiled.rule.label,
                        evalMicros = micros(start),
                        usedDefault = false,
                        trippedRuleIds = tripped,
                        normalizedNumber = normalized,
                    )
                }
            }

            Evaluation(
                action = current.defaultAction,
                matchedRuleId = null,
                matchedRuleLabel = null,
                evalMicros = micros(start),
                usedDefault = true,
                trippedRuleIds = tripped,
                normalizedNumber = normalized,
            )
        } catch (t: Throwable) {
            // Never let a crash block the user's calls.
            Evaluation(
                action = Action.ALLOW,
                matchedRuleId = null,
                matchedRuleLabel = null,
                evalMicros = micros(start),
                usedDefault = false,
                failure = true,
                trippedRuleIds = tripped,
            )
        }
    }

    private fun matches(
        compiled: CompiledRule,
        raw: String?,
        normalized: String?,
        body: String?,
        contacts: Set<String>,
    ): Boolean {
        val rule = compiled.rule
        return when (rule.matchType) {
            MatchType.ANY -> true
            MatchType.ANONYMOUS -> raw == null
            MatchType.CONTACT -> normalized != null && contacts.contains(normalized)
            MatchType.EXACT ->
                normalized != null && compiled.normalizedPattern != null &&
                    normalized == compiled.normalizedPattern
            MatchType.PREFIX ->
                normalized != null && compiled.normalizedPattern != null &&
                    normalized.startsWith(compiled.normalizedPattern)
            MatchType.REGEX -> matchesRegex(compiled.regex, raw, normalized, body, rule)
        }
    }

    private fun matchesRegex(
        regex: Regex?,
        raw: String?,
        normalized: String?,
        body: String?,
        rule: com.localcallblocker.core.model.Rule,
    ): Boolean {
        if (regex == null) return false
        // REGEX is tested (unanchored) against BOTH the raw and normalized number
        // — match if either matches — and, for SMS with matchBody, the body too.
        if (raw != null && find(regex, raw)) return true
        if (normalized != null && normalized != raw && find(regex, normalized)) return true
        if (rule.matchBody && body != null && find(regex, body)) return true
        return false
    }

    /** Runs the regex against a step-budgeted view of [input]. */
    private fun find(regex: Regex, input: String): Boolean =
        regex.containsMatchIn(InterruptibleCharSequence(input))

    private fun micros(startNanos: Long): Long = (System.nanoTime() - startNanos) / 1_000
}
