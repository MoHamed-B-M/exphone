package dev.alenajam.opendialer.core.common

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object SharedPreferenceHelper {
    const val SP_QUICK_RESPONSES = "SP_QUICK_RESPONSES"
    const val KEY_SETTING_THEME = "theme"
    const val KEY_SETTING_DYNAMIC_COLOR = "dynamic_color"
    const val KEY_SETTING_SEED_COLOR = "seed_color"
    const val KEY_SETTING_CORNER_RADIUS = "corner_radius"
    const val KEY_SETTING_DISPLAY_SCALE = "display_scale"
    const val KEY_SETTING_FONT_SIZE_SCALE = "custom_font_size"
    const val KEY_SETTING_SATURATED_COLORS = "saturated_colors"
    const val KEY_SETTING_SATURATION_LEVEL = "saturation_level"
    const val KEY_SETTING_ANIMATION_SCALE = "animation_scale"
    const val KEY_SETTING_TRANSITION_STYLE = "transition_style"
    const val KEY_SETTING_SCROLL_HAPTICS = "scroll_haptics"
    const val KEY_SETTING_DIALPAD_TONE_STYLE = "dialpad_tone_style"
    const val KEY_SETTING_DIALPAD_HAPTICS = "dialpad_haptics"
    const val KEY_SETTING_DIALPAD_SOUND = "dialpad_sound_enabled"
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
    private const val KEY_IN_CALL_BUTTON_SIZE = "in_call_button_size"

    /** Appearance modes mirrored from Ever-Dialer's Color Mode selector. */
    enum class ThemeMode(val nightMode: Int, val storageKey: String) {
        LIGHT(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_NO.toString()),
        DARK(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.MODE_NIGHT_YES.toString()),
        SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM.toString()),
        WHITE(AppCompatDelegate.MODE_NIGHT_NO, "white"),
        BLACK(AppCompatDelegate.MODE_NIGHT_YES, "black"),
        AUTO_BW(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, "auto_bw");

        fun isDark(systemIsDark: Boolean): Boolean = when (this) {
            LIGHT, WHITE -> false
            DARK, BLACK -> true
            SYSTEM, AUTO_BW -> systemIsDark
        }

        companion object {
            fun from(nightMode: Int) = entries.firstOrNull { it.nightMode == nightMode } ?: SYSTEM

            fun fromStored(stored: String?): ThemeMode {
                if (stored == null) return SYSTEM
                stored.toIntOrNull()?.let(::from)?.let { return it }
                return entries.firstOrNull { it.storageKey == stored } ?: SYSTEM
            }
        }
    }

    @JvmStatic
    fun getSharedPreferences(context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    @JvmStatic
    fun init(context: Context) {
        val sharedPreferences = getSharedPreferences(context)

        val theme = ThemeMode.fromStored(sharedPreferences.getString(KEY_SETTING_THEME, null))
        CommonUtils.setTheme(theme.nightMode)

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

    fun getThemeMode(context: Context): ThemeMode =
        ThemeMode.fromStored(getSharedPreferences(context).getString(KEY_SETTING_THEME, null))

    fun setThemeMode(context: Context, themeMode: ThemeMode) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_SETTING_THEME, themeMode.storageKey)
            .apply()
        CommonUtils.setTheme(themeMode.nightMode)
    }

    fun isDynamicColorEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_DYNAMIC_COLOR, true)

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

    /** App roundness in dp, scaled from Ever-Dialer's 0..36 dp corner radius slider (default 28). */
    fun getCornerRadiusDp(context: Context): Int =
        getSharedPreferences(context)
            .getInt(KEY_SETTING_CORNER_RADIUS, 28)
            .coerceIn(0, 36)

    fun setCornerRadiusDp(context: Context, radiusDp: Int) {
        getSharedPreferences(context)
            .edit()
            .putInt(KEY_SETTING_CORNER_RADIUS, radiusDp.coerceIn(0, 36))
            .apply()
    }

    /** Ever-Dialer display scaling (0.70..1.40, default 1.0). */
    fun getDisplayScale(context: Context): Float =
        getSharedPreferences(context)
            .getFloat(KEY_SETTING_DISPLAY_SCALE, 1f)
            .coerceIn(0.7f, 1.4f)

    fun setDisplayScale(context: Context, scale: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_SETTING_DISPLAY_SCALE, scale.coerceIn(0.7f, 1.4f))
            .apply()
    }

    /** Ever-Dialer custom font size multiplier (0.70..1.40, default 1.0). */
    fun getFontSizeScale(context: Context): Float =
        getSharedPreferences(context)
            .getFloat(KEY_SETTING_FONT_SIZE_SCALE, 1f)
            .coerceIn(0.7f, 1.4f)

    fun setFontSizeScale(context: Context, scale: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_SETTING_FONT_SIZE_SCALE, scale.coerceIn(0.7f, 1.4f))
            .apply()
    }

    fun isSaturatedColorsEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_SATURATED_COLORS, false)

    fun setSaturatedColorsEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_SATURATED_COLORS, enabled)
            .apply()
    }

    /** Chroma multiplier for saturated colors, 1.0..2.0 (Ever-Dialer saturation level). */
    fun getSaturationLevel(context: Context): Float =
        getSharedPreferences(context)
            .getFloat(KEY_SETTING_SATURATION_LEVEL, 1.4f)
            .coerceIn(1f, 2f)

    fun setSaturationLevel(context: Context, level: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_SETTING_SATURATION_LEVEL, level.coerceIn(1f, 2f))
            .apply()
    }

    /** 0 disables motion entirely; 1 is normal speed; 2 is double duration. */
    fun getAnimationScale(context: Context): Float =
        getSharedPreferences(context)
            .getFloat(KEY_SETTING_ANIMATION_SCALE, 1f)
            .coerceIn(0f, 2f)

    fun setAnimationScale(context: Context, scale: Float) {
        getSharedPreferences(context)
            .edit()
            .putFloat(KEY_SETTING_ANIMATION_SCALE, scale.coerceIn(0f, 2f))
            .apply()
    }

    fun getTransitionStyle(context: Context): TransitionStyle =
        TransitionStyle.fromStored(getSharedPreferences(context).getString(KEY_SETTING_TRANSITION_STYLE, null))

    fun setTransitionStyle(context: Context, style: TransitionStyle) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_SETTING_TRANSITION_STYLE, style.storageKey)
            .apply()
    }

    enum class TransitionStyle(val storageKey: String) {
        EXPRESSIVE("expressive"),
        SLIDE("slide"),
        NONE("none");

        companion object {
            fun fromStored(stored: String?): TransitionStyle =
                entries.firstOrNull { it.storageKey == stored } ?: EXPRESSIVE
        }
    }

    fun isScrollHapticsEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_SCROLL_HAPTICS, false)

    fun setScrollHapticsEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_SCROLL_HAPTICS, enabled)
            .apply()
    }

    fun getDialpadToneStyle(context: Context): String =
        getSharedPreferences(context).getString(KEY_SETTING_DIALPAD_TONE_STYLE, "standard") ?: "standard"

    fun setDialpadToneStyle(context: Context, style: String) {
        getSharedPreferences(context)
            .edit()
            .putString(KEY_SETTING_DIALPAD_TONE_STYLE, style)
            .apply()
    }

    fun isDialpadSoundEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_DIALPAD_SOUND, true)

    fun setDialpadSoundEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_DIALPAD_SOUND, enabled)
            .apply()
    }

    fun isDialpadHapticsEnabled(context: Context): Boolean =
        getSharedPreferences(context).getBoolean(KEY_SETTING_DIALPAD_HAPTICS, true)

    fun setDialpadHapticsEnabled(context: Context, enabled: Boolean) {
        getSharedPreferences(context)
            .edit()
            .putBoolean(KEY_SETTING_DIALPAD_HAPTICS, enabled)
            .apply()
    }
}
