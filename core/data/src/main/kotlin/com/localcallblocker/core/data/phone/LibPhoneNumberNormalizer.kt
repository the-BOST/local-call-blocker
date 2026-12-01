package com.localcallblocker.core.data.phone

import android.content.Context
import android.telephony.TelephonyManager
import com.localcallblocker.core.rules.PhoneNormalizer
import io.michaelrocks.libphonenumber.android.NumberParseException
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil
import java.util.Locale

/**
 * Provides the default region (ISO 3166-1 alpha-2) for national-number parsing:
 * the SIM/network country, falling back to the device locale, then "FR".
 */
class RegionProvider(private val context: Context) {
    fun currentRegion(): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val iso = tm?.networkCountryIso?.takeIf { it.isNotBlank() }
            ?: tm?.simCountryIso?.takeIf { it.isNotBlank() }
            ?: Locale.getDefault().country.takeIf { it.isNotBlank() }
        return iso?.uppercase(Locale.ROOT) ?: "FR"
    }
}

/**
 * libphonenumber-backed E.164 normalizer. Never throws: unparseable input
 * (short codes like 3xxx, malformed numbers) falls back to a cleaned string.
 */
class LibPhoneNumberNormalizer(context: Context) : PhoneNormalizer {

    private val util: PhoneNumberUtil = PhoneNumberUtil.createInstance(context.applicationContext)
    private val formatting = Regex("""[\s\-.()/]""")

    override fun normalize(raw: String, defaultRegion: String): String {
        val region = defaultRegion.ifBlank { "FR" }.uppercase(Locale.ROOT)
        return try {
            val parsed = util.parse(raw, region)
            if (util.isValidNumber(parsed) || util.isPossibleNumber(parsed)) {
                util.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
            } else {
                cleaned(raw)
            }
        } catch (e: NumberParseException) {
            cleaned(raw)
        }
    }

    // Best-effort cleanup for short codes / unparseable numbers: strip formatting,
    // convert a leading 00 international prefix to '+'.
    private fun cleaned(raw: String): String {
        val stripped = raw.replace(formatting, "")
        return if (stripped.startsWith("00")) "+" + stripped.drop(2) else stripped
    }
}
