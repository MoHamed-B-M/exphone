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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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
                    themeMode = appearance.themeMode,
                    cornerRadiusDp = appearance.cornerRadiusDp,
                    saturatedColors = appearance.saturatedColors,
                    saturationLevel = appearance.saturationLevel,
                    animationScale = appearance.animationScale,
                    transitionStyle = appearance.transitionStyle,
                ) {
                    val baseDensity = LocalDensity.current
                    val scaledDensity = remember(
                        baseDensity,
                        appearance.displayScale,
                        appearance.fontSizeScale,
                    ) {
                        Density(
                            density = baseDensity.density * appearance.displayScale,
                            fontScale = baseDensity.fontScale * appearance.fontSizeScale,
                        )
                    }
                    CompositionLocalProvider(LocalDensity provides scaledDensity) {
                        content()
                    }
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
    val themeMode: SharedPreferenceHelper.ThemeMode = SharedPreferenceHelper.ThemeMode.SYSTEM,
    val cornerRadiusDp: Int = 28,
    val saturatedColors: Boolean = false,
    val saturationLevel: Float = 1.4f,
    val animationScale: Float = 1f,
    val transitionStyle: SharedPreferenceHelper.TransitionStyle =
        SharedPreferenceHelper.TransitionStyle.EXPRESSIVE,
    val displayScale: Float = 1f,
    val fontSizeScale: Float = 1f,
)

private val APPEARANCE_KEYS = setOf(
    SharedPreferenceHelper.KEY_SETTING_THEME,
    SharedPreferenceHelper.KEY_SETTING_DYNAMIC_COLOR,
    SharedPreferenceHelper.KEY_SETTING_SEED_COLOR,
    SharedPreferenceHelper.KEY_SETTING_CORNER_RADIUS,
    SharedPreferenceHelper.KEY_SETTING_SATURATED_COLORS,
    SharedPreferenceHelper.KEY_SETTING_SATURATION_LEVEL,
    SharedPreferenceHelper.KEY_SETTING_ANIMATION_SCALE,
    SharedPreferenceHelper.KEY_SETTING_TRANSITION_STYLE,
    SharedPreferenceHelper.KEY_SETTING_DISPLAY_SCALE,
    SharedPreferenceHelper.KEY_SETTING_FONT_SIZE_SCALE,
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
            if (key in APPEARANCE_KEYS) {
                revision++
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return remember(revision, systemIsDark) {
        val themeMode = SharedPreferenceHelper.getThemeMode(context)
        AppAppearance(
            darkTheme = themeMode.isDark(systemIsDark),
            dynamicColor = supportsDynamicColor &&
                SharedPreferenceHelper.isDynamicColorEnabled(context),
            seedColor = SharedPreferenceHelper.getSeedColor(context)?.let(::Color),
            themeMode = themeMode,
            cornerRadiusDp = SharedPreferenceHelper.getCornerRadiusDp(context),
            saturatedColors = SharedPreferenceHelper.isSaturatedColorsEnabled(context),
            saturationLevel = SharedPreferenceHelper.getSaturationLevel(context),
            animationScale = SharedPreferenceHelper.getAnimationScale(context),
            transitionStyle = SharedPreferenceHelper.getTransitionStyle(context),
            displayScale = SharedPreferenceHelper.getDisplayScale(context),
            fontSizeScale = SharedPreferenceHelper.getFontSizeScale(context),
        )
    }
}

@Composable
fun rememberAppIsDarkTheme(): Boolean = rememberAppAppearance().darkTheme
