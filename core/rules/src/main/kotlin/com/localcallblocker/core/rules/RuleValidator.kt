package com.localcallblocker.core.rules

import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule

/** Result of validating a rule's pattern for the live editor. */
sealed interface PatternValidation {
    data object Ok : PatternValidation
    data class Invalid(val message: String) : PatternValidation
}

/**
 * Validates rule patterns before they ever reach the engine. Regex rules are a
 * ReDoS risk, so on top of syntax we reject over-long patterns and obviously
 * dangerous nested quantifiers at edit time. The runtime step-budget watchdog
 * ([InterruptibleCharSequence]) is the second line of defence for anything that
 * slips through.
 */
object RuleValidator {

    // Heuristic: a quantified group whose body itself contains a quantifier,
    // e.g. (a+)+, (a*)*, (a+)*, (.{1,10})+ — classic catastrophic backtracking.
    private val NESTED_QUANTIFIER = Regex("""\([^()]*[*+]\s*[^()]*\)\s*[*+]""")

    fun validate(matchType: MatchType, pattern: String): PatternValidation {
        return when (matchType) {
            MatchType.CONTACT, MatchType.ANONYMOUS, MatchType.ANY ->
                // These ignore the pattern entirely.
                PatternValidation.Ok

            MatchType.EXACT, MatchType.PREFIX ->
                if (pattern.isBlank()) {
                    PatternValidation.Invalid("Le motif ne peut pas être vide.")
                } else {
                    PatternValidation.Ok
                }

            MatchType.REGEX -> validateRegex(pattern)
        }
    }

    private fun validateRegex(pattern: String): PatternValidation {
        if (pattern.isBlank()) {
            return PatternValidation.Invalid("L'expression régulière ne peut pas être vide.")
        }
        if (pattern.length > Rule.MAX_REGEX_LENGTH) {
            return PatternValidation.Invalid(
                "Expression trop longue (${pattern.length} > ${Rule.MAX_REGEX_LENGTH} caractères).",
            )
        }
        if (NESTED_QUANTIFIER.containsMatchIn(pattern)) {
            return PatternValidation.Invalid(
                "Quantificateurs imbriqués détectés (ex. (a+)+) : risque de blocage.",
            )
        }
        return try {
            Regex(pattern)
            PatternValidation.Ok
        } catch (e: Exception) {
            PatternValidation.Invalid("Syntaxe invalide : ${e.message?.substringBefore('\n')}")
        }
    }

    /** Whether a rule can be safely compiled into a snapshot. */
    fun isCompilable(rule: Rule): Boolean = validate(rule.matchType, rule.pattern) is PatternValidation.Ok
}
