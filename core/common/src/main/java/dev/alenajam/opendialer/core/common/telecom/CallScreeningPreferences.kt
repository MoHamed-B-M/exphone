package dev.alenajam.opendialer.core.common.telecom

import android.content.Context
import android.telephony.PhoneNumberUtils

/**
 * Local screening state owned by the app. Numbers blocked here are rejected by
 * [dev.alenajam.opendialer.telecom.CallScreeningServiceImpl] even when the system
 * blocked-number provider refuses the write, and spam reports can be kept without asking
 * the platform to write anything.
 */
interface CallScreeningPreferences {
    fun blockedNumbers(): Set<String>

    fun spamNumbers(): Set<String>

    fun isBlocked(number: String?): Boolean

    fun isSpam(number: String?): Boolean

    /** @return true when the number was not already blocked. */
    fun addBlocked(number: String): Boolean

    /** @return true when a matching blocked number was removed. */
    fun removeBlocked(number: String): Boolean

    /** @return true when the number was not already reported as spam. */
    fun addSpam(number: String): Boolean

    /** @return true when a matching spam report was removed. */
    fun removeSpam(number: String): Boolean

    fun isBlockUnknownCallersEnabled(): Boolean

    fun setBlockUnknownCallersEnabled(enabled: Boolean)
}

class SharedPreferencesCallScreeningPreferences(
    context: Context,
) : CallScreeningPreferences {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun blockedNumbers(): Set<String> = numbers(KEY_BLOCKED_NUMBERS)

    override fun spamNumbers(): Set<String> = numbers(KEY_SPAM_NUMBERS)

    override fun isBlocked(number: String?): Boolean = contains(blockedNumbers(), number)

    override fun isSpam(number: String?): Boolean = contains(spamNumbers(), number)

    @Synchronized
    override fun addBlocked(number: String): Boolean = add(KEY_BLOCKED_NUMBERS, number)

    @Synchronized
    override fun removeBlocked(number: String): Boolean = remove(KEY_BLOCKED_NUMBERS, number)

    @Synchronized
    override fun addSpam(number: String): Boolean = add(KEY_SPAM_NUMBERS, number)

    @Synchronized
    override fun removeSpam(number: String): Boolean = remove(KEY_SPAM_NUMBERS, number)

    override fun isBlockUnknownCallersEnabled(): Boolean =
        preferences.getBoolean(KEY_BLOCK_UNKNOWN_CALLERS, false)

    override fun setBlockUnknownCallersEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_BLOCK_UNKNOWN_CALLERS, enabled).apply()
    }

    private fun numbers(key: String): Set<String> =
        preferences.getStringSet(key, emptySet()).orEmpty().toSet()

    private fun add(key: String, number: String): Boolean {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return false

        val current = numbers(key)
        if (contains(current, cleaned)) return false

        preferences.edit()
            .putStringSet(key, current + cleaned)
            .apply()
        return true
    }

    private fun remove(key: String, number: String): Boolean {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return false

        val current = numbers(key)
        val updated = current.filterNot { PhoneNumberUtils.compare(it, cleaned) }
        if (updated.size == current.size) return false

        preferences.edit()
            .putStringSet(key, updated.toSet())
            .apply()
        return true
    }

    private fun contains(numbers: Set<String>, number: String?): Boolean {
        if (number.isNullOrBlank()) return false
        return numbers.any { PhoneNumberUtils.compare(it, number) }
    }

    private companion object {
        const val PREFERENCES_NAME = "call_screening"
        const val KEY_BLOCKED_NUMBERS = "blocked_numbers"
        const val KEY_SPAM_NUMBERS = "spam_numbers"
        const val KEY_BLOCK_UNKNOWN_CALLERS = "block_unknown_callers"
    }
}
