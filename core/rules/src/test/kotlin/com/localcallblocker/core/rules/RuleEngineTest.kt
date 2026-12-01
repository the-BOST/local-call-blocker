package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RuleEngineTest {

    private val normalizer = FakePhoneNormalizer()

    private fun rule(
        id: Long,
        matchType: MatchType,
        pattern: String = "",
        action: Action = Action.REJECT,
        channel: Channel = Channel.BOTH,
        priority: Int = 100,
        enabled: Boolean = true,
        profileId: Long? = null,
        matchBody: Boolean = false,
    ) = Rule(id, "rule-$id", matchType, pattern, action, channel, priority, enabled, profileId, matchBody)

    private fun engine(
        rules: List<Rule>,
        defaultAction: Action = Action.SILENCE,
        contacts: List<String> = emptyList(),
        activeProfileId: Long? = null,
    ): RuleEngine {
        val snapshot = RuleSnapshot.build(
            rules, activeProfileId, defaultAction, contacts, "FR", normalizer,
        )
        return RuleEngine(snapshot)
    }

    private fun call(number: String?, body: String? = null) =
        ScreeningRequest(number, Channel.CALL, body)

    private fun sms(number: String?, body: String? = null) =
        ScreeningRequest(number, Channel.SMS, body)

    // --- First-match / priority ---------------------------------------------

    @Test
    fun `lower priority wins and evaluation stops at first match`() {
        val e = engine(
            listOf(
                rule(2, MatchType.ANY, action = Action.REJECT, priority = 10),
                rule(1, MatchType.ANY, action = Action.ALLOW, priority = 0),
            ),
        )
        val r = e.evaluate(call("+33612345678"))
        assertEquals(Action.ALLOW, r.action)
        assertEquals(1L, r.matchedRuleId)
        assertFalse(r.usedDefault)
    }

    @Test
    fun `ties on priority broken by id ascending`() {
        val e = engine(
            listOf(
                rule(5, MatchType.ANY, action = Action.SILENCE, priority = 0),
                rule(3, MatchType.ANY, action = Action.REJECT, priority = 0),
            ),
        )
        assertEquals(3L, e.evaluate(call("+33612345678")).matchedRuleId)
    }

    // --- Default action ------------------------------------------------------

    @Test
    fun `no match falls through to profile default`() {
        val e = engine(emptyList(), defaultAction = Action.SILENCE)
        val r = e.evaluate(call("+33612345678"))
        assertEquals(Action.SILENCE, r.action)
        assertTrue(r.usedDefault)
        assertNull(r.matchedRuleId)
    }

    @Test
    fun `unknown caller defaults to SILENCE not REJECT`() {
        // Design invariant: an unknown is not spam.
        val e = engine(emptyList(), defaultAction = Action.SILENCE)
        assertEquals(Action.SILENCE, e.evaluate(call("+33987654321")).action)
    }

    // --- MatchType coverage --------------------------------------------------

    @Test
    fun `EXACT matches on normalized form`() {
        val e = engine(listOf(rule(1, MatchType.EXACT, pattern = "0162000000", action = Action.REJECT)))
        // Incoming national form normalizes to same E.164 as the pattern.
        assertEquals(Action.REJECT, e.evaluate(call("01 62 00 00 00")).action)
    }

    @Test
    fun `EXACT does not match a different number`() {
        val e = engine(listOf(rule(1, MatchType.EXACT, pattern = "0162000000")), defaultAction = Action.ALLOW)
        assertEquals(Action.ALLOW, e.evaluate(call("0162000001")).action)
    }

    @Test
    fun `PREFIX matches ARCEP range on normalized form`() {
        val e = engine(listOf(rule(1, MatchType.PREFIX, pattern = "+33162", action = Action.REJECT)))
        assertEquals(Action.REJECT, e.evaluate(call("0162345678")).action)
        assertEquals(Action.REJECT, e.evaluate(call("+33162999999")).action)
    }

    @Test
    fun `PREFIX does not match outside range`() {
        val e = engine(listOf(rule(1, MatchType.PREFIX, pattern = "+33162")), defaultAction = Action.SILENCE)
        assertEquals(Action.SILENCE, e.evaluate(call("+33170000000")).action)
    }

    @Test
    fun `REGEX matches raw form`() {
        val e = engine(listOf(rule(1, MatchType.REGEX, pattern = """^\+?0?800""", action = Action.REJECT)))
        assertEquals(Action.REJECT, e.evaluate(call("0800123456")).action)
    }

    @Test
    fun `REGEX matches normalized form when raw differs`() {
        val e = engine(listOf(rule(1, MatchType.REGEX, pattern = """\+3316[2-9]""", action = Action.REJECT)))
        // raw "0162..." doesn't contain +3316x but normalized does.
        assertEquals(Action.REJECT, e.evaluate(call("0162000000")).action)
    }

    @Test
    fun `CONTACT matches numbers in the address book`() {
        val e = engine(
            listOf(rule(1, MatchType.CONTACT, action = Action.ALLOW, priority = 0)),
            defaultAction = Action.REJECT,
            contacts = listOf("0612345678"),
        )
        assertEquals(Action.ALLOW, e.evaluate(call("+33612345678")).action)
    }

    @Test
    fun `CONTACT does not match unknown number`() {
        val e = engine(
            listOf(rule(1, MatchType.CONTACT, action = Action.ALLOW, priority = 0)),
            defaultAction = Action.SILENCE,
            contacts = listOf("0612345678"),
        )
        assertEquals(Action.SILENCE, e.evaluate(call("+33699999999")).action)
    }

    @Test
    fun `ANONYMOUS matches withheld number`() {
        val e = engine(
            listOf(rule(1, MatchType.ANONYMOUS, action = Action.REJECT)),
            defaultAction = Action.SILENCE,
        )
        assertEquals(Action.REJECT, e.evaluate(call(null)).action)
    }

    @Test
    fun `ANONYMOUS does not match a normal number`() {
        val e = engine(
            listOf(rule(1, MatchType.ANONYMOUS, action = Action.REJECT)),
            defaultAction = Action.SILENCE,
        )
        assertEquals(Action.SILENCE, e.evaluate(call("+33612345678")).action)
    }

    @Test
    fun `number-based rules do not match when number withheld`() {
        val e = engine(
            listOf(
                rule(1, MatchType.PREFIX, pattern = "+33", action = Action.REJECT),
                rule(2, MatchType.EXACT, pattern = "0162000000", action = Action.REJECT),
            ),
            defaultAction = Action.SILENCE,
        )
        // No number → only ANONYMOUS/ANY could match; falls to default.
        assertEquals(Action.SILENCE, e.evaluate(call(null)).action)
    }

    @Test
    fun `short number is preserved and matchable`() {
        val e = engine(listOf(rule(1, MatchType.EXACT, pattern = "3949", action = Action.SILENCE)))
        assertEquals(Action.SILENCE, e.evaluate(call("3949")).action)
    }

    // --- Channel filtering ---------------------------------------------------

    @Test
    fun `SMS-only rule ignored for calls`() {
        val e = engine(
            listOf(rule(1, MatchType.ANY, action = Action.REJECT, channel = Channel.SMS)),
            defaultAction = Action.ALLOW,
        )
        assertEquals(Action.ALLOW, e.evaluate(call("+33612345678")).action)
        assertEquals(Action.REJECT, e.evaluate(sms("+33612345678")).action)
    }

    @Test
    fun `REGEX on SMS body matches only when matchBody set`() {
        // (?iu): case-insensitive WITH Unicode case folding, so é matches É.
        val withBody = engine(
            listOf(rule(1, MatchType.REGEX, pattern = "(?iu)gagné", action = Action.REJECT, channel = Channel.SMS, matchBody = true)),
            defaultAction = Action.ALLOW,
        )
        assertEquals(Action.REJECT, withBody.evaluate(sms("+33612345678", "Vous avez GAGNÉ !")).action)

        val withoutBody = engine(
            listOf(rule(1, MatchType.REGEX, pattern = "(?iu)gagné", action = Action.REJECT, channel = Channel.SMS, matchBody = false)),
            defaultAction = Action.ALLOW,
        )
        assertEquals(Action.ALLOW, withoutBody.evaluate(sms("+33612345678", "Vous avez GAGNÉ !")).action)
    }

    // --- Profile scoping -----------------------------------------------------

    @Test
    fun `profile-scoped rule only active in its profile`() {
        val rules = listOf(rule(1, MatchType.ANY, action = Action.REJECT, profileId = 42L))
        val inProfile = engine(rules, defaultAction = Action.SILENCE, activeProfileId = 42L)
        val otherProfile = engine(rules, defaultAction = Action.SILENCE, activeProfileId = 7L)
        assertEquals(Action.REJECT, inProfile.evaluate(call("+33612345678")).action)
        assertEquals(Action.SILENCE, otherProfile.evaluate(call("+33612345678")).action)
    }

    @Test
    fun `disabled rule is excluded`() {
        val e = engine(
            listOf(rule(1, MatchType.ANY, action = Action.REJECT, enabled = false)),
            defaultAction = Action.ALLOW,
        )
        assertEquals(Action.ALLOW, e.evaluate(call("+33612345678")).action)
    }

    // --- Robustness ----------------------------------------------------------

    @Test
    fun `empty snapshot returns its default`() {
        val e = RuleEngine(RuleSnapshot.empty(Action.SILENCE))
        val r = e.evaluate(call("+33612345678"))
        assertEquals(Action.SILENCE, r.action)
        assertTrue(r.usedDefault)
    }

    @Test
    fun `internal exception falls back to ALLOW with failure marker`() {
        // Snapshot built directly with a throwing normalizer; any number triggers
        // normalization inside evaluate → caught → ALLOW fallback.
        val snapshot = RuleSnapshot(
            rules = emptyList(),
            contacts = emptySet(),
            defaultAction = Action.REJECT,
            region = "FR",
            activeProfileId = null,
            normalizer = ThrowingNormalizer(),
        )
        val r = RuleEngine(snapshot).evaluate(call("+33612345678"))
        assertEquals(Action.ALLOW, r.action)
        assertTrue(r.failure)
    }

    @Test
    fun `catastrophic regex trips watchdog, is skipped, and reported`() {
        // Build a snapshot bypassing the validator with a precompiled evil regex.
        // Java 17 optimizes many textbook ReDoS patterns (e.g. (a+)+b), but
        // (.*a){25} still backtracks catastrophically and blows the char-read
        // budget. We construct the CompiledRule directly to bypass the validator.
        val evilPattern = "(.*a){25}"
        val evil = CompiledRule(
            rule = rule(99, MatchType.REGEX, pattern = evilPattern, action = Action.REJECT),
            normalizedPattern = null,
            regex = Regex(evilPattern),
        )
        val fallback = CompiledRule(
            rule = rule(100, MatchType.ANY, action = Action.SILENCE, priority = 200),
            normalizedPattern = null,
            regex = null,
        )
        val snapshot = RuleSnapshot(
            rules = listOf(evil, fallback),
            contacts = emptySet(),
            defaultAction = Action.ALLOW,
            region = "FR",
            activeProfileId = null,
            normalizer = FakePhoneNormalizer(),
        )
        val input = "a".repeat(40) + "X" // forces catastrophic backtracking
        val r = RuleEngine(snapshot).evaluate(call(input))
        // Evil rule skipped → next rule (ANY/SILENCE) decides; evil id reported.
        assertEquals(Action.SILENCE, r.action)
        assertTrue(r.trippedRuleIds.contains(99L))
    }
}
