package dev.alenajam.opendialer.core.common.telecom

import android.content.Context
import android.telephony.PhoneNumberUtils
import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper

/**
 * The SIM remembered for a phone number. [alwaysUse] pins the number to this account so the
 * chooser is skipped even when another SIM calls the same number.
 */
data class SimPreference(
    val accountId: String,
    val accountComponentName: String?,
    val alwaysUse: Boolean,
)

/**
 * Stores the last SIM used for each normalized phone number. A number with no preference keeps
 * the platform's normal default-SIM and chooser behavior.
 */
interface SimPreferenceStore {
    fun get(number: String): SimPreference?

    fun remember(
        number: String,
        account: CallAccount,
        alwaysUse: Boolean? = null,
        usedAtMillis: Long = System.currentTimeMillis(),
    ): SimPreference?
}

class SharedPreferencesSimPreferenceStore(
    private val context: Context,
) : SimPreferenceStore {
    private val gson = Gson()
    private val type = object : TypeToken<MutableMap<String, StoredSimPreference>>() {}.type

    @Synchronized
    override fun get(number: String): SimPreference? {
        val key = key(number) ?: return null
        return readPreferences()[key]?.toModel()
    }

    @Synchronized
    override fun remember(
        number: String,
        account: CallAccount,
        alwaysUse: Boolean?,
        usedAtMillis: Long,
    ): SimPreference? {
        val key = key(number) ?: return null
        val preferences = readPreferences()
        val existing = preferences[key]

        if (existing != null) {
            // A pinned SIM must not be overwritten by an older call-log row or by an incoming
            // call. Explicit choices (alwaysUse != null) and newer calls still win.
            if (alwaysUse == null && existing.alwaysUse) return existing.toModel()
            if (alwaysUse == null && usedAtMillis < existing.updatedAtMillis) {
                return existing.toModel()
            }
        }

        val stored = StoredSimPreference(
            accountId = account.handle.id,
            accountComponentName = account.handle.componentName.flattenToString(),
            alwaysUse = alwaysUse ?: existing?.alwaysUse ?: false,
            updatedAtMillis = usedAtMillis,
        )
        preferences[key] = stored
        writePreferences(preferences)
        return stored.toModel()
    }

    private fun key(number: String): String? {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return null
        return PhoneNumberUtils.normalizeNumber(trimmed).ifBlank { trimmed }
    }

    private fun readPreferences(): MutableMap<String, StoredSimPreference> =
        runCatching {
            val json = SharedPreferenceHelper.getSharedPreferences(context)
                .getString(KEY_SIM_PREFERENCES, null)
                ?: return@runCatching mutableMapOf()
            gson.fromJson<MutableMap<String, StoredSimPreference>>(json, type)
                ?: mutableMapOf()
        }.getOrDefault(mutableMapOf())

    private fun writePreferences(preferences: Map<String, StoredSimPreference>) {
        SharedPreferenceHelper.getSharedPreferences(context)
            .edit()
            .putString(KEY_SIM_PREFERENCES, gson.toJson(preferences))
            .apply()
    }

    @Keep
    private data class StoredSimPreference(
        val accountId: String,
        val accountComponentName: String?,
        val alwaysUse: Boolean,
        val updatedAtMillis: Long,
    ) {
        fun toModel() = SimPreference(
            accountId = accountId,
            accountComponentName = accountComponentName,
            alwaysUse = alwaysUse,
        )
    }

    private companion object {
        const val KEY_SIM_PREFERENCES = "sim_preferences_by_number"
    }
}
