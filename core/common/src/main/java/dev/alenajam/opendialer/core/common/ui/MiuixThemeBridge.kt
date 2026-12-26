package dev.alenajam.opendialer.core.common.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Bridges the app's Material 3 color scheme (which already handles wallpaper dynamic colors,
 * custom seeds and light/dark mode) into Miuix's color system so both appearance styles share
 * the same palette.
 */
internal fun miuixColorsFrom(scheme: ColorScheme, darkTheme: Boolean): Colors {
    val disabledAlpha = if (darkTheme) 0.38f else 0.32f
    val container = scheme.surfaceContainerHigh
    val containerVariant = scheme.surfaceContainerHighest
    val outlineVariant = scheme.outlineVariant

    return Colors(
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        primaryVariant = scheme.primaryContainer,
        onPrimaryVariant = scheme.onPrimaryContainer,
        error = scheme.error,
        onError = scheme.onError,
        errorContainer = scheme.errorContainer,
        onErrorContainer = scheme.onErrorContainer,
        disabledPrimary = scheme.primary.copy(alpha = disabledAlpha),
        disabledOnPrimary = scheme.onPrimary.copy(alpha = disabledAlpha),
        disabledPrimaryButton = scheme.primary.copy(alpha = disabledAlpha),
        disabledOnPrimaryButton = scheme.onPrimary.copy(alpha = disabledAlpha),
        disabledPrimarySlider = scheme.primary.copy(alpha = disabledAlpha),
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondary = scheme.secondary,
        onSecondary = scheme.onSecondary,
        secondaryVariant = scheme.secondaryContainer,
        onSecondaryVariant = scheme.onSecondaryContainer,
        disabledSecondary = scheme.secondary.copy(alpha = disabledAlpha),
        disabledOnSecondary = scheme.onSecondary.copy(alpha = disabledAlpha),
        disabledSecondaryVariant = scheme.secondaryContainer.copy(alpha = disabledAlpha),
        disabledOnSecondaryVariant = scheme.onSecondaryContainer.copy(alpha = disabledAlpha),
        secondaryContainer = scheme.secondaryContainer,
        onSecondaryContainer = scheme.onSecondaryContainer,
        secondaryContainerVariant = scheme.tertiaryContainer,
        onSecondaryContainerVariant = scheme.onTertiaryContainer,
        tertiaryContainer = scheme.tertiaryContainer,
        onTertiaryContainer = scheme.onTertiaryContainer,
        tertiaryContainerVariant = scheme.surfaceContainerHigh,
        background = scheme.background,
        onBackground = scheme.onBackground,
        onBackgroundVariant = scheme.onSurfaceVariant,
        surface = scheme.surface,
        onSurface = scheme.onSurface,
        surfaceVariant = scheme.surfaceContainerLow,
        onSurfaceSecondary = scheme.onSurfaceVariant,
        onSurfaceVariantSummary = scheme.onSurfaceVariant,
        onSurfaceVariantActions = scheme.onSurfaceVariant,
        disabledOnSurface = scheme.onSurface.copy(alpha = disabledAlpha),
        surfaceContainer = scheme.surfaceContainerLow,
        onSurfaceContainer = scheme.onSurface,
        onSurfaceContainerVariant = scheme.onSurfaceVariant,
        surfaceContainerHigh = container,
        onSurfaceContainerHigh = scheme.onSurface,
        surfaceContainerHighest = containerVariant,
        onSurfaceContainerHighest = scheme.onSurface,
        outline = scheme.outline,
        dividerLine = outlineVariant,
        windowDimming = Color.Black.copy(alpha = 0.48f),
        sliderKeyPoint = scheme.primary,
        sliderKeyPointForeground = scheme.onPrimary,
        sliderBackground = scheme.surfaceContainerHighest,
    )
}

@Composable
fun MiuixAppTheme(
    colorScheme: ColorScheme,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MiuixTheme(colors = miuixColorsFrom(colorScheme, darkTheme), content = content)
}
