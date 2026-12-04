package dev.alenajam.opendialer.core.common

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object SharedPreferenceHelper {
    const val SP_QUICK_RESPONSES = "SP_QUICK_RESPONSES"
    const val KEY_SETTING_THEME = "theme"
    const val KEY_SETTING_DYNAMIC_COLOR = "dynamic_color"
    const val KEY_SETTING_SEED_COLOR = "seed_color"
    const val KEY_SETTING_DEFAULT = "default"
    const val KEY_SETTING_SOUND_VIBRATION = "sound"
    const val KEY_SETTING_QUICK_RESPONSES = "quick_responses"
    const val KEY_SETTING_BLOCKED_NUMBERS = "blockedNumbers"
    const val KEY_SETTING_NOTIFICATION_SETTINGS = "notificationSettings"
    const val KEY_SETTING_UPDATE_CHECKS = "update_checks"
    private const val KEY_CALL_LOG_FAVORITES_EXPANDED = "call_log_favorites_expanded"
    private const val SEED_COLOR_NONE = 0
    private const val KEY_DISMISSED_UPDATE_VERSION = "dismissed_update_version"
    private const val KEY_UPDATE_LAST_CHECK_MILLIS = "update_last_check_millis"
    private const val KEY_UPDATE_ETAG = "update_etag"
    private const val KEY_AVAILABLE_UPDATE_VERSION = "available_update_version"
    private const val KEY_AVAILABLE_UPDATE_URL = "available_update_url"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    private const val KEY_IN_CALL_BACKGROUND_BLUR = "in_call_background_blur"
    private const val KEY_IN_CALL_BACKGROUND_DIM = "in_call_background_dim"
    private const val KEY_IN_CALL_BACKGROUND_IMAGE_PATH = "in_call_background_image_path"
    private const val KEY_IN_CALL_BACKGROUND_USE_CONTACT_IMAGE = "in_call_background_use_contact_image"
    private const val KEY_IN_CALL_BUTTON_SIZE = "in_call_button_size"

    enum class ThemeMode(val nightMode: Int) {
        LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
        DARK(AppCompatDelegate.MODE_NIGHT_YES),
        SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        companion object {
            fun from(nightMode: Int) = entries.firstOrNull { it.nightMode == nightMode } ?: SYSTEM
        }
    }

    @JvmStatic
    fun getSharedPreferences(context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    @JvmStatic
    fun init(context: Context) {
        val sharedPreferences = getSharedPreferences(context)

        val theme = sharedPreferences.getString(KEY_SETTING_THEME, null)
        try {
            CommonUtils.setTheme(if (theme == null) ThemeMode.SYSTEM.nightMode else theme.toInt())
        } catch (e: NumberFormatException) {
            Log.d(SharedPreferenceHelper::class.java.simpleName, e.localizedMessage ?: "")
        }

        if (!sharedPreferences.contains(SP_QUICK_RESPONSES)) {
            val quickResponses = context.resources.getStringArray(R.array.array_quick_responses)
            val quickResponseList = quickResponses.toMutableList()
            sharedPreferences.edit().putString(SP_QUICK_RESPONSES, Gson().toJson(quickResponseList)).apply()
        }
    }

    fun getQuickResponses(context: Context): List<String> {
        val fallback = context.resources.getStringArray(R.array.array_quick_responses).toList()
        val json = getSharedPreferences(context).getString(SP_QUICK_RESPONSES, null)
            ?: return fallback

        return runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            Gson().fromJson<List<String>>(json, type)
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                ?.takeIf { it.isNotEmpty() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    fun saveQuickResponses(context: Context, responses: List<String>) {
        val cleanedResponses = responses.map(String::trim).filter(String::isNotEmpty)
        getSharedPreferences(context)
            .edit()
            .putString(SP_QUICK_RESPONSES, Gson().toJson(cleanedResponses))
            .apply()
    }

    fun getThemeMode(context: Context): ThemeMode {
        val savedNightMode = getSharedPreferences(context)
            .getString(KEY_SETTING_THEME, null)
            ?.toIntOrNull()
        return ThemeMode.from(savedNightMode ?: ThemeMode.SYSTEM.nightMode)
    }

    fun setThemeMode(context: Context, themeMode: ThemeMode) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_SETTING_THEME, themeMode.nightMode.toString())
            .apply()
        CommonUtils.setTheme(themeMode.nightMode)
    }

    fun isDynamicColorEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_DYNAMIC_COLOR, false)

    fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_DYNAMIC_COLOR, enabled)
            .apply()
    }

    /** The stored seed ARGB, or `null` while the app keeps its built-in expressive palette. */
    fun getSeedColor(context: Context): Int? =
        getSharedPreferences(context)
            .getInt(KEY_SETTING_SEED_COLOR, SEED_COLOR_NONE)
            .takeUnless { it == SEED_COLOR_NONE }

    fun setSeedColor(context: Context, seedColor: Int?) {
        getSharedPreferences(context)
            .edit()
            .apply {
                if (seedColor == null) {
                    remove(KEY_SETTING_SEED_COLOR)
                } else {
                    putInt(KEY_SETTING_SEED_COLOR, seedColor)
                }
            }
            .apply()
    }

    fun isCallLogFavoritesExpanded(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_CALL_LOG_FAVORITES_EXPANDED, true)

    fun setCallLogFavoritesExpanded(context: Context, expanded: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_CALL_LOG_FAVORITES_EXPANDED, expanded)
            .apply()
    }

    fun isUpdateCheckEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_UPDATE_CHECKS, true)

    fun setUpdateCheckEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_UPDATE_CHECKS, enabled)
            .apply()
    }

    fun getDismissedUpdateVersion(context: Context): String? =
        getSharedPreferences(context).getString(KEY_DISMISSED_UPDATE_VERSION, null)

    fun setDismissedUpdateVersion(context: Context, version: String) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_DISMISSED_UPDATE_VERSION, version)
            .apply()
    }

    fun getUpdateLastCheckMillis(context: Context): Long =
        getSharedPreferences(context).getLong(KEY_UPDATE_LAST_CHECK_MILLIS, 0L)

    fun setUpdateLastCheckMillis(context: Context, timestampMillis: Long) {
        getSharedPreferences(context)
            .edit()
            .putLong(KEY_UPDATE_LAST_CHECK_MILLIS, timestampMillis)
            .apply()
    }

    fun getUpdateEtag(context: Context): String? =
        getSharedPreferences(context).getString(KEY_UPDATE_ETAG, null)

    fun setUpdateEtag(context: Context, etag: String?) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_UPDATE_ETAG, etag)
            .apply()
    }

    fun getAvailableUpdateVersion(context: Context): String? =
        getSharedPreferences(context).getString(KEY_AVAILABLE_UPDATE_VERSION, null)

    fun getAvailableUpdateUrl(context: Context): String? =
        getSharedPreferences(context).getString(KEY_AVAILABLE_UPDATE_URL, null)

    fun setAvailableUpdate(context: Context, version: String?, url: String?) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_AVAILABLE_UPDATE_VERSION, version)
            .putString(KEY_AVAILABLE_UPDATE_URL, url)
            .apply()
    }

    fun isOnboardingCompleted(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setOnboardingCompleted(context: Context, completed: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, completed)
            .apply()
    }

    fun getInCallButtonSize(context: Context): InCallButtonSize =
        InCallButtonSize.fromStoredValue(
            getSharedPreferences(context).getString(KEY_IN_CALL_BUTTON_SIZE, null)
        )

    fun setInCallButtonSize(context: Context, size: InCallButtonSize) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_IN_CALL_BUTTON_SIZE, size.name)
            .apply()
    }

    /** Writes the full in-call appearance snapshot in one transaction. */
    fun setInCallAppearance(context: Context, appearance: InCallAppearanceState) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_IN_CALL_BUTTON_SIZE, appearance.buttonSize.name)
            .putBoolean(KEY_IN_CALL_BACKGROUND_USE_CONTACT_IMAGE, appearance.useContactImageBlur)
            .putFloat(KEY_IN_CALL_BACKGROUND_BLUR, appearance.blurRadiusDp)
            .putFloat(KEY_IN_CALL_BACKGROUND_DIM, appearance.dimAlpha)
            .apply {
                if (appearance.backgroundImagePath == null) {
                    remove(KEY_IN_CALL_BACKGROUND_IMAGE_PATH)
                } else {
                    putString(KEY_IN_CALL_BACKGROUND_IMAGE_PATH, appearance.backgroundImagePath)
                }
            }
            .apply()
    }

    fun getInCallBackgroundBlur(context: Context): Float =
        getSharedPreferences(context).getFloat(KEY_IN_CALL_BACKGROUND_BLUR, 0f)

    fun setInCallBackgroundBlur(context: Context, blur: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_IN_CALL_BACKGROUND_BLUR, blur)
            .apply()
    }

    fun getInCallBackgroundDim(context: Context): Float =
        getSharedPreferences(context).getFloat(KEY_IN_CALL_BACKGROUND_DIM, 0f)

    fun setInCallBackgroundDim(context: Context, dim: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_IN_CALL_BACKGROUND_DIM, dim)
            .apply()
    }

    fun getInCallBackgroundImagePath(context: Context): String? =
        getSharedPreferences(context).getString(KEY_IN_CALL_BACKGROUND_IMAGE_PATH, null)

    fun setInCallBackgroundImagePath(context: Context, path: String?) {
        getSharedPreferences(context)
            .edit()
            .apply {
                if (path == null) {
                    remove(KEY_IN_CALL_BACKGROUND_IMAGE_PATH)
                } else {
                    putString(KEY_IN_CALL_BACKGROUND_IMAGE_PATH, path)
                }
            }
            .apply()
    }

    fun isInCallBackgroundUseContactImage(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_IN_CALL_BACKGROUND_USE_CONTACT_IMAGE, false)

    fun setInCallBackgroundUseContactImage(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_IN_CALL_BACKGROUND_USE_CONTACT_IMAGE, enabled)
            .apply()
    }
}
