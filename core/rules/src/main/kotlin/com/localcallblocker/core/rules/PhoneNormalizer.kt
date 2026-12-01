package com.localcallblocker.core.rules

/**
 * Normalizes phone numbers to E.164. The concrete implementation (libphonenumber
 * + TelephonyManager region) lives in an Android module so that :core:rules
 * stays pure-JVM and testable without an emulator.
 */
interface PhoneNormalizer {
    /**
     * @param raw the number as delivered by the system (may contain formatting).
     * @param defaultRegion ISO 3166-1 alpha-2 region (e.g. "FR") used when the
     *   number is national.
     * @return the E.164 form (e.g. "+33162000000"), or a best-effort cleaned
     *   string when the number can't be parsed (never throws).
     */
    fun normalize(raw: String, defaultRegion: String): String
}
