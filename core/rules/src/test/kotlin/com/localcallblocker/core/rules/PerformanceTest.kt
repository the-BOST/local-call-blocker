package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PerformanceTest {

    /**
     * onScreenCall runs on the main thread under a ~5 s system budget. A single
     * evaluation over 500 rules (100 of them regex) must stay far below that.
     * We assert the *median* full-scan evaluation is under 5 ms.
     */
    @Test
    fun `500 rules including 100 regex evaluate under 5ms median`() {
        val rules = buildList {
            // 400 PREFIX rules that will NOT match (forces a full scan).
            repeat(400) { i ->
                add(
                    Rule(
                        id = i + 1L,
                        label = "prefix-$i",
                        matchType = MatchType.PREFIX,
                        pattern = "+3399%03d".format(i % 1000),
                        action = Action.REJECT,
                        channel = Channel.BOTH,
                        priority = i,
                        enabled = true,
                        profileId = null,
                    ),
                )
            }
            // 100 (safe) regex rules that will NOT match.
            repeat(100) { i ->
                add(
                    Rule(
                        id = 1000 + i.toLong(),
                        label = "regex-$i",
                        matchType = MatchType.REGEX,
                        pattern = """\+3388${"%02d".format(i % 100)}\d{4}""",
                        action = Action.REJECT,
                        channel = Channel.BOTH,
                        priority = 500 + i,
                        enabled = true,
                        profileId = null,
                    ),
                )
            }
        }

        val snapshot = RuleSnapshot.build(
            rules, null, Action.SILENCE, emptyList(), "FR", FakePhoneNormalizer(),
        )
        val engine = RuleEngine(snapshot)
        val request = ScreeningRequest("+33612345678", Channel.CALL)

        // Warm up the JIT and regex engines.
        repeat(2_000) { engine.evaluate(request) }

        val samples = LongArray(200) {
            val start = System.nanoTime()
            engine.evaluate(request)
            System.nanoTime() - start
        }
        samples.sort()
        val medianMicros = samples[samples.size / 2] / 1_000.0

        assertTrue(
            medianMicros < 5_000.0,
            "Median evaluation ${"%.1f".format(medianMicros)} µs exceeded the 5 ms budget",
        )
    }
}
