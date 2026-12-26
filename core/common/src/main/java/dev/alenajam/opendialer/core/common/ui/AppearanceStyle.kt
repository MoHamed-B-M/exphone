package dev.alenajam.opendialer.core.common.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** The active component family used to render the app's UI. */
enum class AppearanceStyle {
    MATERIAL_3_EXPRESSIVE,
    MIUIX,
}

val LocalAppearanceStyle = compositionLocalOf { AppearanceStyle.MATERIAL_3_EXPRESSIVE }

@Composable
fun isMiuixStyle(): Boolean = LocalAppearanceStyle.current == AppearanceStyle.MIUIX
