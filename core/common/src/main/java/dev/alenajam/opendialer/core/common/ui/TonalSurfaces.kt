package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Adds a soft warm tint to a tonal surface.
 *
 * Light surfaces drift toward cream-peach, while dark surfaces only pick up a faint
 * warmth so text and key contrast stay intact. The tint is mixed over the active
 * scheme, so dynamic color and custom seeds still come through.
 */
@Composable
fun warmTonalSurface(base: Color, amount: Float = 0.42f): Color {
    val dark = isSystemInDarkTheme()
    val warm = if (dark) Color(0xFFFFB68A) else Color(0xFFFFE2C4)
    val strength = if (dark) amount * 0.12f else amount
    return lerp(base, warm, strength.coerceIn(0f, 1f))
}
