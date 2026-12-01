package com.localcallblocker.core.rules

import com.localcallblocker.core.model.MatchType
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RuleValidatorTest {

    @Test
    fun `valid regex is accepted`() {
        assertInstanceOf(
            PatternValidation.Ok::class.java,
            RuleValidator.validate(MatchType.REGEX, """\+3316[2-9]\d{6}"""),
        )
    }

    @Test
    fun `invalid regex syntax is rejected`() {
        val r = RuleValidator.validate(MatchType.REGEX, "(unclosed")
        assertInstanceOf(PatternValidation.Invalid::class.java, r)
    }

    @Test
    fun `over-long regex is rejected`() {
        val r = RuleValidator.validate(MatchType.REGEX, "a".repeat(201))
        assertInstanceOf(PatternValidation.Invalid::class.java, r)
    }

    @Test
    fun `nested quantifier is rejected`() {
        val r = RuleValidator.validate(MatchType.REGEX, "(a+)+")
        assertInstanceOf(PatternValidation.Invalid::class.java, r)
        assertTrue((r as PatternValidation.Invalid).message.contains("imbriqués"))
    }

    @Test
    fun `empty EXACT pattern is rejected`() {
        assertInstanceOf(
            PatternValidation.Invalid::class.java,
            RuleValidator.validate(MatchType.EXACT, "  "),
        )
    }

    @Test
    fun `CONTACT ignores empty pattern`() {
        assertInstanceOf(
            PatternValidation.Ok::class.java,
            RuleValidator.validate(MatchType.CONTACT, ""),
        )
    }
}
