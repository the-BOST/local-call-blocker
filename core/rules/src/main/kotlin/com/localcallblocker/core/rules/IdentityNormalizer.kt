package com.localcallblocker.core.rules

/**
 * Minimal fallback normalizer: strips common formatting characters but does not
 * do libphonenumber parsing. Used only by [RuleSnapshot.empty]; production
 * snapshots carry the real Android-backed normalizer.
 */
internal object IdentityNormalizer : PhoneNormalizer {
    private val FORMATTING = Regex("""[\s\-.()/]""")
    override fun normalize(raw: String, defaultRegion: String): String =
        raw.replace(FORMATTING, "")
}
