package com.localcallblocker.core.rules

/**
 * Deterministic FR-focused normalizer for engine tests, so :core:rules stays
 * emulator-free. Not a replacement for libphonenumber — just enough to exercise
 * E.164 handling: leading 0 → +33, 00 → +, keeps + and short numbers as-is.
 */
class FakePhoneNormalizer(private val defaultRegion: String = "FR") : PhoneNormalizer {
    private val formatting = Regex("""[\s\-.()/]""")

    override fun normalize(raw: String, defaultRegion: String): String {
        val cleaned = raw.replace(formatting, "")
        return when {
            cleaned.isEmpty() -> ""
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("00") -> "+" + cleaned.drop(2)
            cleaned.startsWith("0") && cleaned.length >= 10 -> "+33" + cleaned.drop(1)
            else -> cleaned // short numbers (3xxx), unknown formats
        }
    }
}

/** A normalizer that always throws — used to exercise the ALLOW fallback. */
class ThrowingNormalizer : PhoneNormalizer {
    override fun normalize(raw: String, defaultRegion: String): String =
        throw IllegalStateException("boom")
}
