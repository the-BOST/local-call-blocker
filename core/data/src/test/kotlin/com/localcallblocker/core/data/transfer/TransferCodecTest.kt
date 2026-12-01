package com.localcallblocker.core.data.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferCodecTest {

    private fun rule(label: String, pattern: String, priority: Int = 100) = RuleDto(
        label = label,
        matchType = "PREFIX",
        pattern = pattern,
        action = "REJECT",
        channel = "CALL",
        priority = priority,
        enabled = true,
    )

    // --- JSON round-trip ---

    @Test
    fun `json round-trip preserves rules`() {
        val doc = ExportDocument(
            exportedAt = "2026-07-23T10:00:00Z",
            rules = listOf(rule("A", "+33162"), rule("B", "+33270", priority = 101)),
        )
        val encoded = TransferCodec.encodeJson(doc)
        val result = TransferCodec.decodeJson(encoded)
        assertTrue(result is ParseResult.Success)
        val decoded = (result as ParseResult.Success).document
        assertEquals(doc.rules, decoded.rules)
        assertEquals(TRANSFER_FORMAT, decoded.format)
    }

    @Test
    fun `json with wrong format is rejected`() {
        val bad = """{"format":"other/v9","exportedAt":"x","rules":[]}"""
        val result = TransferCodec.decodeJson(bad)
        assertTrue(result is ParseResult.Failure)
        assertTrue((result as ParseResult.Failure).errors.first().contains("Format inconnu"))
    }

    @Test
    fun `malformed json returns a readable error`() {
        val result = TransferCodec.decodeJson("{ not json ")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun `json with invalid enum value is reported`() {
        val bad = """
            {"format":"$TRANSFER_FORMAT","exportedAt":"x","rules":[
              {"label":"X","matchType":"NOPE","pattern":"+33","action":"REJECT",
               "channel":"CALL","priority":1,"enabled":true}]}
        """.trimIndent()
        val result = TransferCodec.decodeJson(bad)
        assertTrue(result is ParseResult.Failure)
    }

    // --- CSV round-trip ---

    @Test
    fun `csv round-trip preserves rules`() {
        val rules = listOf(rule("Démarchage", "+33162"), rule("Autre, avec virgule", "+33270"))
        val csv = TransferCodec.encodeCsv(rules)
        assertTrue(csv.startsWith(TransferCodec.CSV_HEADER))
        val result = TransferCodec.decodeCsv(csv)
        assertTrue(result is ParseResult.Success)
        val decoded = (result as ParseResult.Success).document.rules
        assertEquals(2, decoded.size)
        assertEquals("Autre, avec virgule", decoded[1].label) // quoted field preserved
    }

    @Test
    fun `csv with wrong header is rejected`() {
        val result = TransferCodec.decodeCsv("foo,bar\nx,y")
        assertTrue(result is ParseResult.Failure)
        assertTrue((result as ParseResult.Failure).errors.first().contains("En-tête"))
    }

    @Test
    fun `csv reports per-line errors`() {
        val csv = buildString {
            appendLine(TransferCodec.CSV_HEADER)
            appendLine("Good,PREFIX,+33162,REJECT,CALL,100,true")
            appendLine("Bad,WRONG,+33,REJECT,CALL,100,true")
            appendLine("BadPrio,PREFIX,+33,REJECT,CALL,abc,true")
            appendLine("TooFew,PREFIX,+33,REJECT,CALL")
        }
        val result = TransferCodec.decodeCsv(csv)
        assertTrue(result is ParseResult.Failure)
        val errors = (result as ParseResult.Failure).errors
        assertTrue(errors.any { it.contains("Ligne 3") && it.contains("matchType") })
        assertTrue(errors.any { it.contains("Ligne 4") && it.contains("priorité") })
        assertTrue(errors.any { it.contains("Ligne 5") && it.contains("colonnes") })
    }
}
