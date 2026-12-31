package dev.alenajam.opendialer.core.common.ui

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.alenajam.opendialer.core.common.DarkCustomColors
import dev.alenajam.opendialer.core.common.LightCustomColors
import dev.alenajam.opendialer.core.common.LocalCustomColorsScheme
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper.ThemeMode
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/** Current app roundness in dp, driven by the Ever-Dialer corner-radius preference (0..36). */
val LocalCardCornerRadius = staticCompositionLocalOf { 28.dp }

/** Global animation duration multiplier; `0f` disables motion (Ever-Dialer animation scale). */
val LocalAnimationScale = staticCompositionLocalOf { 1f }

/** Navigation transition vocabulary (Ever-Dialer transition styles). */
val LocalTransitionStyle = staticCompositionLocalOf { SharedPreferenceHelper.TransitionStyle.EXPRESSIVE }

private fun expressiveShapes(cornerRadiusDp: Int): Shapes {
    val scale = (cornerRadiusDp.coerceIn(0, 36) / 28f)
    fun radius(base: Float) = RoundedCornerShape((base * scale).dp)
    return Shapes(
        extraSmall = radius(8f),
        small = radius(12f),
        medium = radius(20f),
        large = radius(28f),
        extraLarge = radius(36f)
    )
}

/**
 * Boosts the saturation of chromatic roles while keeping their lightness and contrast, matching
 * Ever-Dialer's saturated colors option.
 */
private fun saturateScheme(scheme: androidx.compose.material3.ColorScheme, level: Float): androidx.compose.material3.ColorScheme {
    val scale = level.coerceIn(1f, 2f)
    if (scale <= 1f) return scheme
    fun boost(color: Color): Color {
        val hsl = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(color.toArgb(), hsl)
        hsl[1] = (hsl[1] * scale).coerceIn(0f, 1f)
        return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
    }
    return scheme.copy(
        primary = boost(scheme.primary),
        onPrimary = boost(scheme.onPrimary),
        primaryContainer = boost(scheme.primaryContainer),
        onPrimaryContainer = boost(scheme.onPrimaryContainer),
        secondary = boost(scheme.secondary),
        onSecondary = boost(scheme.onSecondary),
        secondaryContainer = boost(scheme.secondaryContainer),
        onSecondaryContainer = boost(scheme.onSecondaryContainer),
        tertiary = boost(scheme.tertiary),
        onTertiary = boost(scheme.onTertiary),
        tertiaryContainer = boost(scheme.tertiaryContainer),
        onTertiaryContainer = boost(scheme.onTertiaryContainer),
        inversePrimary = boost(scheme.inversePrimary),
        surfaceTint = boost(scheme.surfaceTint),
    )
}

/** Pure white / pure black surface overrides for Ever-Dialer's white, black, and auto_bw modes. */
private fun monochromeSurfaces(
    scheme: androidx.compose.material3.ColorScheme,
    pureBlack: Boolean
): androidx.compose.material3.ColorScheme {
    val surfaceColor = if (pureBlack) Color.Black else Color.White
    val onSurfaceColor = if (pureBlack) Color.White else Color(0xFF1C1B1F)
    val variantSurface = if (pureBlack) Color(0xFF121212) else Color(0xFFF5F5F7)
    return scheme.copy(
        background = surfaceColor,
        onBackground = onSurfaceColor,
        surface = surfaceColor,
        onSurface = onSurfaceColor,
        surfaceVariant = variantSurface,
        surfaceContainerLowest = surfaceColor,
        surfaceContainerLow = if (pureBlack) Color(0xFF0A0A0A) else Color(0xFFFAFAFC),
        surfaceContainer = variantSurface,
        surfaceContainerHigh = if (pureBlack) Color(0xFF161616) else Color(0xFFF0F0F3),
        surfaceContainerHighest = if (pureBlack) Color(0xFF1E1E1E) else Color(0xFFEBEBEF),
        outline = if (pureBlack) Color(0xFF5F5F66) else Color(0xFFC4C4C8),
    )
}

private val expressiveTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-1).sp
        ),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.25).sp
        ),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium)
    )
}

private val lightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

private val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

private val mediumContrastLightColorScheme = lightColorScheme(
    primary = primaryLightMediumContrast,
    onPrimary = onPrimaryLightMediumContrast,
    primaryContainer = primaryContainerLightMediumContrast,
    onPrimaryContainer = onPrimaryContainerLightMediumContrast,
    secondary = secondaryLightMediumContrast,
    onSecondary = onSecondaryLightMediumContrast,
    secondaryContainer = secondaryContainerLightMediumContrast,
    onSecondaryContainer = onSecondaryContainerLightMediumContrast,
    tertiary = tertiaryLightMediumContrast,
    onTertiary = onTertiaryLightMediumContrast,
    tertiaryContainer = tertiaryContainerLightMediumContrast,
    onTertiaryContainer = onTertiaryContainerLightMediumContrast,
    error = errorLightMediumContrast,
    onError = onErrorLightMediumContrast,
    errorContainer = errorContainerLightMediumContrast,
    onErrorContainer = onErrorContainerLightMediumContrast,
    background = backgroundLightMediumContrast,
    onBackground = onBackgroundLightMediumContrast,
    surface = surfaceLightMediumContrast,
    onSurface = onSurfaceLightMediumContrast,
    surfaceVariant = surfaceVariantLightMediumContrast,
    onSurfaceVariant = onSurfaceVariantLightMediumContrast,
    outline = outlineLightMediumContrast,
    outlineVariant = outlineVariantLightMediumContrast,
    scrim = scrimLightMediumContrast,
    inverseSurface = inverseSurfaceLightMediumContrast,
    inverseOnSurface = inverseOnSurfaceLightMediumContrast,
    inversePrimary = inversePrimaryLightMediumContrast,
    surfaceDim = surfaceDimLightMediumContrast,
    surfaceBright = surfaceBrightLightMediumContrast,
    surfaceContainerLowest = surfaceContainerLowestLightMediumContrast,
    surfaceContainerLow = surfaceContainerLowLightMediumContrast,
    surfaceContainer = surfaceContainerLightMediumContrast,
    surfaceContainerHigh = surfaceContainerHighLightMediumContrast,
    surfaceContainerHighest = surfaceContainerHighestLightMediumContrast,
)

private val highContrastLightColorScheme = lightColorScheme(
    primary = primaryLightHighContrast,
    onPrimary = onPrimaryLightHighContrast,
    primaryContainer = primaryContainerLightHighContrast,
    onPrimaryContainer = onPrimaryContainerLightHighContrast,
    secondary = secondaryLightHighContrast,
    onSecondary = onSecondaryLightHighContrast,
    secondaryContainer = secondaryContainerLightHighContrast,
    onSecondaryContainer = onSecondaryContainerLightHighContrast,
    tertiary = tertiaryLightHighContrast,
    onTertiary = onTertiaryLightHighContrast,
    tertiaryContainer = tertiaryContainerLightHighContrast,
    onTertiaryContainer = onTertiaryContainerLightHighContrast,
    error = errorLightHighContrast,
    onError = onErrorLightHighContrast,
    errorContainer = errorContainerLightHighContrast,
    onErrorContainer = onErrorContainerLightHighContrast,
    background = backgroundLightHighContrast,
    onBackground = onBackgroundLightHighContrast,
    surface = surfaceLightHighContrast,
    onSurface = onSurfaceLightHighContrast,
    surfaceVariant = surfaceVariantLightHighContrast,
    onSurfaceVariant = onSurfaceVariantLightHighContrast,
    outline = outlineLightHighContrast,
    outlineVariant = outlineVariantLightHighContrast,
    scrim = scrimLightHighContrast,
    inverseSurface = inverseSurfaceLightHighContrast,
    inverseOnSurface = inverseOnSurfaceLightHighContrast,
    inversePrimary = inversePrimaryLightHighContrast,
    surfaceDim = surfaceDimLightHighContrast,
    surfaceBright = surfaceBrightLightHighContrast,
    surfaceContainerLowest = surfaceContainerLowestLightHighContrast,
    surfaceContainerLow = surfaceContainerLowLightHighContrast,
    surfaceContainer = surfaceContainerLightHighContrast,
    surfaceContainerHigh = surfaceContainerHighLightHighContrast,
    surfaceContainerHighest = surfaceContainerHighestLightHighContrast,
)

private val mediumContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkMediumContrast,
    onPrimary = onPrimaryDarkMediumContrast,
    primaryContainer = primaryContainerDarkMediumContrast,
    onPrimaryContainer = onPrimaryContainerDarkMediumContrast,
    secondary = secondaryDarkMediumContrast,
    onSecondary = onSecondaryDarkMediumContrast,
    secondaryContainer = secondaryContainerDarkMediumContrast,
    onSecondaryContainer = onSecondaryContainerDarkMediumContrast,
    tertiary = tertiaryDarkMediumContrast,
    onTertiary = onTertiaryDarkMediumContrast,
    tertiaryContainer = tertiaryContainerDarkMediumContrast,
    onTertiaryContainer = onTertiaryContainerDarkMediumContrast,
    error = errorDarkMediumContrast,
    onError = onErrorDarkMediumContrast,
    errorContainer = errorContainerDarkMediumContrast,
    onErrorContainer = onErrorContainerDarkMediumContrast,
    background = backgroundDarkMediumContrast,
    onBackground = onBackgroundDarkMediumContrast,
    surface = surfaceDarkMediumContrast,
    onSurface = onSurfaceDarkMediumContrast,
    surfaceVariant = surfaceVariantDarkMediumContrast,
    onSurfaceVariant = onSurfaceVariantDarkMediumContrast,
    outline = outlineDarkMediumContrast,
    outlineVariant = outlineVariantDarkMediumContrast,
    scrim = scrimDarkMediumContrast,
    inverseSurface = inverseSurfaceDarkMediumContrast,
    inverseOnSurface = inverseOnSurfaceDarkMediumContrast,
    inversePrimary = inversePrimaryDarkMediumContrast,
    surfaceDim = surfaceDimDarkMediumContrast,
    surfaceBright = surfaceBrightDarkMediumContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkMediumContrast,
    surfaceContainerLow = surfaceContainerLowDarkMediumContrast,
    surfaceContainer = surfaceContainerDarkMediumContrast,
    surfaceContainerHigh = surfaceContainerHighDarkMediumContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkMediumContrast,
)

private val highContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkHighContrast,
    onPrimary = onPrimaryDarkHighContrast,
    primaryContainer = primaryContainerDarkHighContrast,
    onPrimaryContainer = onPrimaryContainerDarkHighContrast,
    secondary = secondaryDarkHighContrast,
    onSecondary = onSecondaryDarkHighContrast,
    secondaryContainer = secondaryContainerDarkHighContrast,
    onSecondaryContainer = onSecondaryContainerDarkHighContrast,
    tertiary = tertiaryDarkHighContrast,
    onTertiary = onTertiaryDarkHighContrast,
    tertiaryContainer = tertiaryContainerDarkHighContrast,
    onTertiaryContainer = onTertiaryContainerDarkHighContrast,
    error = errorDarkHighContrast,
    onError = onErrorDarkHighContrast,
    errorContainer = errorContainerDarkHighContrast,
    onErrorContainer = onErrorContainerDarkHighContrast,
    background = backgroundDarkHighContrast,
    onBackground = onBackgroundDarkHighContrast,
    surface = surfaceDarkHighContrast,
    onSurface = onSurfaceDarkHighContrast,
    surfaceVariant = surfaceVariantDarkHighContrast,
    onSurfaceVariant = onSurfaceVariantDarkHighContrast,
    outline = outlineDarkHighContrast,
    outlineVariant = outlineVariantDarkHighContrast,
    scrim = scrimDarkHighContrast,
    inverseSurface = inverseSurfaceDarkHighContrast,
    inverseOnSurface = inverseOnSurfaceDarkHighContrast,
    inversePrimary = inversePrimaryDarkHighContrast,
    surfaceDim = surfaceDimDarkHighContrast,
    surfaceBright = surfaceBrightDarkHighContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkHighContrast,
    surfaceContainerLow = surfaceContainerLowDarkHighContrast,
    surfaceContainer = surfaceContainerDarkHighContrast,
    surfaceContainerHigh = surfaceContainerHighDarkHighContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkHighContrast,
)

@Immutable
data class ColorFamily(
    val color: Color,
    val onColor: Color,
    val colorContainer: Color,
    val onColorContainer: Color
)

val unspecified_scheme = ColorFamily(
    Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color and a custom seed are both opt-in so the expressive indigo palette
    // stays the default identity until the user picks something else.
    dynamicColor: Boolean = false,
    seedColor: Color? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    cornerRadiusDp: Int = 28,
    saturatedColors: Boolean = false,
    saturationLevel: Float = 1.4f,
    animationScale: Float = 1f,
    transitionStyle: SharedPreferenceHelper.TransitionStyle = SharedPreferenceHelper.TransitionStyle.EXPRESSIVE,
    content: @Composable() () -> Unit
) {
    val context = LocalContext.current
    val effectiveDark = themeMode.isDark(darkTheme)
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } || animationScale <= 0f
    val dynamicScheme = remember(context, dynamicColor, effectiveDark) {
        if (dynamicColor && supportsDynamicColor) {
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }
    val seededScheme = remember(seedColor, effectiveDark) {
        seedColor?.let { seedColorScheme(it, effectiveDark) }
    }
    val baseColorScheme = when {
        dynamicScheme != null -> dynamicScheme
        seededScheme != null -> seededScheme
        effectiveDark -> darkScheme
        else -> lightScheme
    }
    val targetColorScheme = remember(baseColorScheme, themeMode, saturatedColors, saturationLevel) {
        val themed = when (themeMode) {
            ThemeMode.WHITE -> monochromeSurfaces(baseColorScheme, pureBlack = false)
            ThemeMode.BLACK -> monochromeSurfaces(baseColorScheme, pureBlack = true)
            ThemeMode.AUTO_BW -> monochromeSurfaces(baseColorScheme, pureBlack = effectiveDark)
            else -> baseColorScheme
        }
        if (saturatedColors) saturateScheme(themed, saturationLevel) else themed
    }
    val colorScheme = rememberAnimatedColorScheme(targetColorScheme, animate = !reduceMotion)

    val customColorScheme =
        if (effectiveDark) DarkCustomColors
        else LightCustomColors

    val extension = LocalAppThemeExtension.current
    val backgroundPainter = extension.backgroundPainter()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !effectiveDark
            controller.isAppearanceLightNavigationBars = !effectiveDark
        }
    }

    CompositionLocalProvider(
        LocalCustomColorsScheme provides customColorScheme,
        LocalReduceMotion provides reduceMotion,
        LocalCardCornerRadius provides cornerRadiusDp.dp,
        LocalAnimationScale provides if (reduceMotion) 0f else animationScale,
        LocalTransitionStyle provides transitionStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = extension.typography ?: expressiveTypography,
            shapes = expressiveShapes(cornerRadiusDp)
        ) {
            if (backgroundPainter != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = backgroundPainter,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
                    content()
                }
            } else {
                // Keep the window opaque so predictive-back and nav transitions never
                // reveal the launcher behind a half-faded screen.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colorScheme.surface,
                    content = content
                )
            }
        }
    }
}
