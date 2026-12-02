package dev.alenajam.opendialer.core.common.ui

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.TonalPalette

/** True when the platform can hand us wallpaper-derived Material You colors. */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val supportsDynamicColor: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Builds a complete Material 3 Expressive [ColorScheme] from one seed color.
 *
 * The tonal palettes and role tones come from `SchemeExpressive`, the same Material color
 * utilities that power Material You, so a custom seed produces the identical contrast
 * relationships as a wallpaper color. [contrastLevel] follows the Material scale from `-1`
 * (lowest) to `1` (highest) and stays at `0` for the standard scheme.
 */
// `SchemeExpressive` and `Hct` live in the Material color utilities bundled with the
// `com.google.android.material` dependency. They are annotated @RestrictTo(LIBRARY_GROUP)
// because Google only intends them for Material You internals, and there is no public API
// that expands an arbitrary seed into a complete Compose ColorScheme. Using them keeps the
// generated roles identical to a wallpaper-derived scheme without adding a new dependency.
@SuppressLint("RestrictedApi")
fun seedColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    contrastLevel: Double = 0.0,
): ColorScheme {
    val scheme = SchemeExpressive(Hct.fromInt(seedColor.toArgb()), darkTheme, contrastLevel)
    return if (darkTheme) scheme.toDarkColorScheme() else scheme.toLightColorScheme()
}

/**
 * The tonal step of a palette that Material 3 uses for the given role tone, expressed as a
 * Compose [Color].
 */
@SuppressLint("RestrictedApi")
private fun TonalPalette.toneColor(tone: Int): Color = Color(tone(tone))

@SuppressLint("RestrictedApi")
private fun DynamicScheme.toLightColorScheme(): ColorScheme = lightColorScheme(
    primary = primaryPalette.toneColor(40),
    onPrimary = primaryPalette.toneColor(100),
    primaryContainer = primaryPalette.toneColor(90),
    onPrimaryContainer = primaryPalette.toneColor(10),
    inversePrimary = primaryPalette.toneColor(80),
    secondary = secondaryPalette.toneColor(40),
    onSecondary = secondaryPalette.toneColor(100),
    secondaryContainer = secondaryPalette.toneColor(90),
    onSecondaryContainer = secondaryPalette.toneColor(10),
    tertiary = tertiaryPalette.toneColor(40),
    onTertiary = tertiaryPalette.toneColor(100),
    tertiaryContainer = tertiaryPalette.toneColor(90),
    onTertiaryContainer = tertiaryPalette.toneColor(10),
    error = errorPalette.toneColor(40),
    onError = errorPalette.toneColor(100),
    errorContainer = errorPalette.toneColor(90),
    onErrorContainer = errorPalette.toneColor(10),
    background = neutralPalette.toneColor(99),
    onBackground = neutralPalette.toneColor(10),
    surface = neutralPalette.toneColor(99),
    onSurface = neutralPalette.toneColor(10),
    surfaceVariant = neutralVariantPalette.toneColor(90),
    onSurfaceVariant = neutralVariantPalette.toneColor(30),
    surfaceTint = primaryPalette.toneColor(40),
    inverseSurface = neutralPalette.toneColor(20),
    inverseOnSurface = neutralPalette.toneColor(95),
    outline = neutralVariantPalette.toneColor(50),
    outlineVariant = neutralVariantPalette.toneColor(80),
    scrim = neutralPalette.toneColor(0),
    surfaceBright = neutralPalette.toneColor(98),
    surfaceDim = neutralPalette.toneColor(87),
    surfaceContainerLowest = neutralPalette.toneColor(100),
    surfaceContainerLow = neutralPalette.toneColor(96),
    surfaceContainer = neutralPalette.toneColor(94),
    surfaceContainerHigh = neutralPalette.toneColor(92),
    surfaceContainerHighest = neutralPalette.toneColor(90),
)

@SuppressLint("RestrictedApi")
private fun DynamicScheme.toDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = primaryPalette.toneColor(80),
    onPrimary = primaryPalette.toneColor(20),
    primaryContainer = primaryPalette.toneColor(30),
    onPrimaryContainer = primaryPalette.toneColor(90),
    inversePrimary = primaryPalette.toneColor(40),
    secondary = secondaryPalette.toneColor(80),
    onSecondary = secondaryPalette.toneColor(20),
    secondaryContainer = secondaryPalette.toneColor(30),
    onSecondaryContainer = secondaryPalette.toneColor(90),
    tertiary = tertiaryPalette.toneColor(80),
    onTertiary = tertiaryPalette.toneColor(20),
    tertiaryContainer = tertiaryPalette.toneColor(30),
    onTertiaryContainer = tertiaryPalette.toneColor(90),
    error = errorPalette.toneColor(80),
    onError = errorPalette.toneColor(20),
    errorContainer = errorPalette.toneColor(30),
    onErrorContainer = errorPalette.toneColor(90),
    background = neutralPalette.toneColor(10),
    onBackground = neutralPalette.toneColor(90),
    surface = neutralPalette.toneColor(10),
    onSurface = neutralPalette.toneColor(90),
    surfaceVariant = neutralVariantPalette.toneColor(30),
    onSurfaceVariant = neutralVariantPalette.toneColor(80),
    surfaceTint = primaryPalette.toneColor(80),
    inverseSurface = neutralPalette.toneColor(90),
    inverseOnSurface = neutralPalette.toneColor(20),
    outline = neutralVariantPalette.toneColor(60),
    outlineVariant = neutralVariantPalette.toneColor(30),
    scrim = neutralPalette.toneColor(0),
    surfaceBright = neutralPalette.toneColor(24),
    surfaceDim = neutralPalette.toneColor(6),
    surfaceContainerLowest = neutralPalette.toneColor(4),
    surfaceContainerLow = neutralPalette.toneColor(10),
    surfaceContainer = neutralPalette.toneColor(12),
    surfaceContainerHigh = neutralPalette.toneColor(17),
    surfaceContainerHighest = neutralPalette.toneColor(22),
)
