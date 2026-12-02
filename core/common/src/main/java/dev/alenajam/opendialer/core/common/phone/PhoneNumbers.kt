package dev.alenajam.opendialer.core.common.phone

import android.content.Context
import android.telephony.TelephonyManager
import android.util.LruCache
import io.michaelrocks.libphonenumber.android.AsYouTypeFormatter
import io.michaelrocks.libphonenumber.android.NumberParseException
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil.PhoneNumberFormat
import io.michaelrocks.libphonenumber.android.Phonenumber.PhoneNumber
import java.util.Locale

/**
 * Centralized phone number parsing and formatting backed by libphonenumber.
 *
 * All lookups use the device/SIM region so numbers stored in national format can be compared
 * with numbers that already carry a country calling code.
 */
object PhoneNumbers {
    const val FALLBACK_REGION = "TN"

    private const val MATCH_CACHE_SIZE = 1024

    private val matchKeys = object : LruCache<String, String>(MATCH_CACHE_SIZE) {}

    private val asYouTypeFormatters = HashMap<String, AsYouTypeFormatter>()

    @Volatile
    private var phoneNumberUtil: PhoneNumberUtil? = null

    @Volatile
    private var cachedRegion: String? = null

    fun instance(context: Context): PhoneNumberUtil =
        phoneNumberUtil ?: synchronized(this) {
            phoneNumberUtil ?: PhoneNumberUtil
                .createInstance(context.applicationContext)
                .also { phoneNumberUtil = it }
        }

    /**
     * SIM country, then network country, then the device locale; never blank.
     */
    fun region(context: Context): String =
        cachedRegion ?: synchronized(this) {
            cachedRegion ?: resolveRegion(context).also { cachedRegion = it }
        }

    private fun resolveRegion(context: Context): String {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return telephony?.simCountryIso?.takeIf(::isRegionCode)
            ?: telephony?.networkCountryIso?.takeIf(::isRegionCode)
            ?: Locale.getDefault().country.takeIf(::isRegionCode)
            ?: FALLBACK_REGION
    }

    private fun isRegionCode(value: String): Boolean =
        value.length == 2 && value.all { it in 'a'..'z' || it in 'A'..'Z' }

    fun parse(
        context: Context,
        number: String,
        region: String = PhoneNumbers.region(context),
    ): PhoneNumber? {
        if (number.isBlank()) return null
        return try {
            instance(context).parse(number, region.uppercase(Locale.ROOT))
        } catch (e: NumberParseException) {
            null
        }
    }

    fun toE164(
        context: Context,
        number: String,
        region: String = PhoneNumbers.region(context),
    ): String? {
        val parsed = parse(context, number, region) ?: return null
        val util = instance(context)
        return if (util.isValidNumber(parsed)) {
            util.format(parsed, PhoneNumberFormat.E164)
        } else {
            null
        }
    }

    fun digitsOnly(number: String): String = number.filter { it in '0'..'9' }

    /**
     * Stable comparison key. Valid numbers use their E.164 representation so different
     * formatting, national prefixes and country codes compare equal. Anything libphonenumber
     * cannot parse (short codes, service numbers) falls back to its dialable digits.
     */
    fun matchKey(
        context: Context,
        number: String,
        region: String = PhoneNumbers.region(context),
    ): String {
        val cacheKey = "$region\u0000$number"
        matchKeys.get(cacheKey)?.let { return it }

        val value = toE164(context, number, region)?.let { "e164:$it" }
            ?: digitsOnly(number).let { digits ->
                if (digits.isNotEmpty()) "digits:$digits" else "raw:${number.trim()}"
            }
        matchKeys.put(cacheKey, value)
        return value
    }

    fun sameNumber(
        context: Context,
        first: String?,
        second: String?,
        region: String = PhoneNumbers.region(context),
    ): Boolean {
        if (first.isNullOrBlank() || second.isNullOrBlank()) return false
        return matchKey(context, first, region) == matchKey(context, second, region)
    }

    /**
     * Formats a complete number for display. Explicitly international numbers keep their
     * country calling code; everything else is shown in the regional format.
     */
    fun formatForDisplay(
        context: Context,
        number: String,
        region: String = PhoneNumbers.region(context),
    ): String {
        val parsed = parse(context, number, region) ?: return number
        val util = instance(context)
        if (!util.isValidNumber(parsed)) return number

        val format = if (number.trimStart().startsWith("+")) {
            PhoneNumberFormat.INTERNATIONAL
        } else {
            PhoneNumberFormat.NATIONAL
        }
        return util.format(parsed, format)
    }

    /**
     * Formats partially typed dialpad input. Only digit strings (optionally prefixed with "+")
     * are formatted so dial modifiers such as "," and ";" stay untouched.
     */
    fun formatAsYouType(
        context: Context,
        input: String,
        region: String = PhoneNumbers.region(context),
    ): String {
        if (input.isEmpty()) return input
        val hasPlusPrefix = input.first() == '+'
        val isDialable = if (hasPlusPrefix) {
            input.length > 1 && input.drop(1).all(Char::isDigit)
        } else {
            input.all(Char::isDigit)
        }
        if (!isDialable) return input

        val normalizedRegion = region.uppercase(Locale.ROOT)
        synchronized(asYouTypeFormatters) {
            val formatter = asYouTypeFormatters.getOrPut(normalizedRegion) {
                instance(context).getAsYouTypeFormatter(normalizedRegion)
            }
            formatter.clear()
            var formatted = input
            for (character in input) {
                formatted = formatter.inputDigit(character)
            }
            return formatted
        }
    }
}
