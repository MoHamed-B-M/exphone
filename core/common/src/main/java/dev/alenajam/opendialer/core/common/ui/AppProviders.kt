package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper

@Composable
fun AppProviders(
    icons: AppIcons = DefaultAppIcons,
    themeExtension: AppThemeExtension = AppThemeExtension(),
    inCallScreen: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val appearance = rememberAppAppearance()

    CompositionLocalProvider(
        LocalAppIcons provides icons,
        LocalAppThemeExtension provides themeExtension,
        LocalInCallScreen provides inCallScreen
    ) {
        ContactAvatarShapeProvider(context = LocalContext.current) {
            CallingCardProvider(context = LocalContext.current) {
                AppTheme(
                    darkTheme = appearance.darkTheme,
                    dynamicColor = appearance.dynamicColor,
                    seedColor = appearance.seedColor,
                    appearanceStyle = appearance.style,
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Everything the theme needs from preferences: light/dark mode, whether wallpaper colors are
 * used, and the custom seed color when the user picked one.
 */
@Immutable
data class AppAppearance(
    val darkTheme: Boolean = false,
    val dynamicColor: Boolean = false,
    val seedColor: Color? = null,
    val style: AppearanceStyle = AppearanceStyle.MATERIAL_3_EXPRESSIVE,
)

/**
 * Reads the stored appearance and re-reads it whenever any of its preference keys changes, so
 * Settings updates every screen (call log, contact details, in-call UI, dialpad) at once.
 */
@Composable
fun rememberAppAppearance(): AppAppearance {
    val context = LocalContext.current
    val preferences = remember(context) { SharedPreferenceHelper.getSharedPreferences(context) }
    val systemIsDark = isSystemInDarkTheme()
    var revision by remember { mutableIntStateOf(0) }

    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (
                key == SharedPreferenceHelper.KEY_SETTING_THEME ||
                key == SharedPreferenceHelper.KEY_SETTING_APPEARANCE_STYLE ||
                key == SharedPreferenceHelper.KEY_SETTING_DYNAMIC_COLOR ||
                key == SharedPreferenceHelper.KEY_SETTING_SEED_COLOR
            ) {
                revision++
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return remember(revision, systemIsDark) {
        val themeMode = SharedPreferenceHelper.getThemeMode(context)
        AppAppearance(
            darkTheme = when (themeMode) {
                SharedPreferenceHelper.ThemeMode.LIGHT -> false
                SharedPreferenceHelper.ThemeMode.DARK -> true
                SharedPreferenceHelper.ThemeMode.SYSTEM -> systemIsDark
            },
            dynamicColor = supportsDynamicColor &&
                SharedPreferenceHelper.isDynamicColorEnabled(context),
            seedColor = SharedPreferenceHelper.getSeedColor(context)?.let(::Color),
            style = SharedPreferenceHelper.getAppearanceStyle(context),
        )
    }
}

@Composable
fun rememberAppIsDarkTheme(): Boolean = rememberAppAppearance().darkTheme
