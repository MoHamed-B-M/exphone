package dev.alenajam.opendialer.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper.ThemeMode
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.DialpadKey
import dev.alenajam.opendialer.core.common.ui.DialpadTonePlayer
import dev.alenajam.opendialer.core.common.ui.DialpadToneStyle
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.animateSettingsEntrance
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalCardCornerRadius
import dev.alenajam.opendialer.core.common.ui.settingsMotionBlur
import dev.alenajam.opendialer.core.common.ui.settingsScrollHaptics
import java.util.Locale
import kotlin.math.roundToInt
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.core.common.ui.seedColorScheme
import dev.alenajam.opendialer.core.common.ui.supportsDynamicColor

private val themeModes = listOf(
    ThemeMode.SYSTEM,
    ThemeMode.LIGHT,
    ThemeMode.DARK,
    ThemeMode.WHITE,
    ThemeMode.BLACK,
    ThemeMode.AUTO_BW,
)

/**
 * Seed presets offered by the app color picker. `null` keeps the built-in expressive indigo
 * palette, every other entry is expanded into a full scheme by the Material color utilities.
 */
private val seedPresets: List<Color?> = listOf(
    null,
    Color(0xFF5A5FCF),
    Color(0xFF1D6FB8),
    Color(0xFF2E7D5B),
    Color(0xFFD1663C),
    Color(0xFFB3457C),
    Color(0xFFB07C22),
    Color(0xFF5F6368),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayOptionsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var selectedTheme by remember { mutableStateOf(SharedPreferenceHelper.getThemeMode(context)) }
    var dynamicColor by remember {
        mutableStateOf(
            supportsDynamicColor && SharedPreferenceHelper.isDynamicColorEnabled(context)
        )
    }
    var seedColor by remember { mutableStateOf(SharedPreferenceHelper.getSeedColor(context)?.let(::Color)) }

    var saturatedColors by remember {
        mutableStateOf(SharedPreferenceHelper.isSaturatedColorsEnabled(context))
    }
    var saturationLevel by remember {
        mutableStateOf(SharedPreferenceHelper.getSaturationLevel(context))
    }
    var cornerRadius by remember {
        mutableStateOf(SharedPreferenceHelper.getCornerRadiusDp(context).toFloat())
    }
    var displayScale by remember { mutableStateOf(SharedPreferenceHelper.getDisplayScale(context)) }
    var fontSizeScale by remember { mutableStateOf(SharedPreferenceHelper.getFontSizeScale(context)) }
    var animationScale by remember {
        mutableStateOf(SharedPreferenceHelper.getAnimationScale(context))
    }
    var transitionStyle by remember {
        mutableStateOf(SharedPreferenceHelper.getTransitionStyle(context))
    }
    var scrollHaptics by remember {
        mutableStateOf(SharedPreferenceHelper.isScrollHapticsEnabled(context))
    }

    Scaffold(
        modifier = Modifier.settingsMotionBlur(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.display_options)) },
                navigationIcon = {
                    ExpressiveIconButton(onClick = onNavigateBack) {
                        AppIcon(LocalAppIcons.current.arrowLeft, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .settingsScrollHaptics()
        ) {
            SectionLabel(
                text = stringResource(R.string.theme),
                modifier = Modifier.animateSettingsEntrance(delayMillis = 0),
            )
            ThemeModeSelector(
                selectedTheme = selectedTheme,
                onThemeSelected = { themeMode ->
                    selectedTheme = themeMode
                    SharedPreferenceHelper.setThemeMode(context, themeMode)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 40),
            )

            if (supportsDynamicColor) {
                SectionLabel(
                    text = stringResource(R.string.display_colors),
                    modifier = Modifier.animateSettingsEntrance(delayMillis = 80),
                )
                DynamicColorRow(
                    checked = dynamicColor,
                    onCheckedChange = {
                        dynamicColor = it
                        SharedPreferenceHelper.setDynamicColorEnabled(context, it)
                    },
                    modifier = Modifier.animateSettingsEntrance(delayMillis = 120),
                )
            }

            SectionLabel(
                text = stringResource(R.string.app_color),
                modifier = Modifier.animateSettingsEntrance(delayMillis = 160),
            )
            Text(
                text = stringResource(
                    if (dynamicColor) R.string.app_color_description_dynamic
                    else R.string.app_color_description
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .animateSettingsEntrance(delayMillis = 200),
            )
            SeedColorSwatches(
                selectedSeed = seedColor,
                dimmed = dynamicColor,
                onSeedSelected = { seed ->
                    seedColor = seed
                    SharedPreferenceHelper.setSeedColor(context, seed?.toArgb())
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 240),
            )
            TokenPreview(
                seedColor = seedColor,
                dynamicColor = dynamicColor,
                modifier = Modifier.animateSettingsEntrance(delayMillis = 280),
            )

            Spacer(modifier = Modifier.height(12.dp))

            DialpadSwitchRow(
                title = stringResource(R.string.saturated_colors_title),
                description = stringResource(R.string.saturated_colors_description),
                checked = saturatedColors,
                onCheckedChange = {
                    saturatedColors = it
                    SharedPreferenceHelper.setSaturatedColorsEnabled(context, it)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 300),
            )
            if (saturatedColors) {
                Spacer(modifier = Modifier.height(12.dp))
                AppearanceSliderCard(
                    title = stringResource(R.string.saturation_level_title),
                    description = stringResource(R.string.saturation_level_description),
                    valueLabel = formatMultiplier(saturationLevel),
                    value = saturationLevel,
                    valueRange = 1f..2f,
                    steps = 9,
                    defaultValue = 1.4f,
                    onValueChange = { saturationLevel = it },
                    onValueChangeFinished = {
                        SharedPreferenceHelper.setSaturationLevel(context, saturationLevel)
                    },
                    onReset = {
                        saturationLevel = 1.4f
                        SharedPreferenceHelper.setSaturationLevel(context, 1.4f)
                    },
                    modifier = Modifier.animateSettingsEntrance(delayMillis = 320),
                )
            }

            SectionLabel(
                text = stringResource(R.string.shape_and_size_title),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .animateSettingsEntrance(delayMillis = 340),
            )
            AppearanceSliderCard(
                title = stringResource(R.string.corner_radius_title),
                description = stringResource(R.string.corner_radius_description),
                valueLabel = "${cornerRadius.roundToInt()} dp",
                value = cornerRadius,
                valueRange = 0f..36f,
                steps = 35,
                defaultValue = 28f,
                onValueChange = { cornerRadius = it },
                onValueChangeFinished = {
                    SharedPreferenceHelper.setCornerRadiusDp(context, cornerRadius.roundToInt())
                },
                onReset = {
                    cornerRadius = 28f
                    SharedPreferenceHelper.setCornerRadiusDp(context, 28)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 380),
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppearanceSliderCard(
                title = stringResource(R.string.display_scale_title),
                description = stringResource(R.string.display_scale_description),
                valueLabel = "${(displayScale * 100).roundToInt()}%",
                value = displayScale,
                valueRange = 0.7f..1.4f,
                steps = 13,
                defaultValue = 1f,
                onValueChange = { displayScale = it },
                onValueChangeFinished = {
                    SharedPreferenceHelper.setDisplayScale(context, displayScale)
                },
                onReset = {
                    displayScale = 1f
                    SharedPreferenceHelper.setDisplayScale(context, 1f)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 420),
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppearanceSliderCard(
                title = stringResource(R.string.font_size_scale_title),
                description = stringResource(R.string.font_size_scale_description),
                valueLabel = "${(fontSizeScale * 100).roundToInt()}%",
                value = fontSizeScale,
                valueRange = 0.7f..1.4f,
                steps = 13,
                defaultValue = 1f,
                onValueChange = { fontSizeScale = it },
                onValueChangeFinished = {
                    SharedPreferenceHelper.setFontSizeScale(context, fontSizeScale)
                },
                onReset = {
                    fontSizeScale = 1f
                    SharedPreferenceHelper.setFontSizeScale(context, 1f)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 460),
            )

            SectionLabel(
                text = stringResource(R.string.motion_settings_title),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .animateSettingsEntrance(delayMillis = 500),
            )
            TransitionStyleCard(
                selected = transitionStyle,
                onSelected = { style ->
                    transitionStyle = style
                    SharedPreferenceHelper.setTransitionStyle(context, style)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 540),
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppearanceSliderCard(
                title = stringResource(R.string.animation_scale_title),
                description = stringResource(R.string.animation_scale_description),
                valueLabel = if (animationScale <= 0f) {
                    stringResource(R.string.animation_scale_off)
                } else {
                    formatMultiplier(animationScale)
                },
                value = animationScale,
                valueRange = 0f..2f,
                steps = 7,
                defaultValue = 1f,
                onValueChange = { animationScale = it },
                onValueChangeFinished = {
                    SharedPreferenceHelper.setAnimationScale(context, animationScale)
                },
                onReset = {
                    animationScale = 1f
                    SharedPreferenceHelper.setAnimationScale(context, 1f)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 580),
            )

            Spacer(modifier = Modifier.height(12.dp))

            DialpadSwitchRow(
                title = stringResource(R.string.scroll_haptics_title),
                description = stringResource(R.string.scroll_haptics_description),
                checked = scrollHaptics,
                onCheckedChange = {
                    scrollHaptics = it
                    SharedPreferenceHelper.setScrollHapticsEnabled(context, it)
                },
                modifier = Modifier.animateSettingsEntrance(delayMillis = 620),
            )

            SectionLabel(
                text = stringResource(R.string.dialpad_settings_title),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .animateSettingsEntrance(delayMillis = 660),
            )
            DialpadSettingsSection(
                modifier = Modifier.animateSettingsEntrance(delayMillis = 700),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 12.dp)
    )
}

@Composable
private fun ThemeModeSelector(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        themeModes.chunked(3).forEach { rowModes ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowModes.forEachIndexed { index, themeMode ->
                    SegmentedThemeButton(
                        label = themeMode.label(),
                        selected = selectedTheme == themeMode,
                        isFirst = index == 0,
                        isLast = index == rowModes.lastIndex,
                        onClick = { onThemeSelected(themeMode) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * One segment of the connected theme selector. Unselected segments keep softer inner corners,
 * while the active segment morphs into a full pill with the tonal container color.
 */
@Composable
private fun SegmentedThemeButton(
    label: String,
    selected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val shapeSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial<Dp>()
    val colorSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects<Color>()

    // 28dp is a full pill for the 56dp-tall segment.
    val startRadius by animateDpAsState(
        targetValue = if (selected || isFirst) 28.dp else 10.dp,
        animationSpec = shapeSpec,
        label = "themeSegmentStartRadius",
    )
    val endRadius by animateDpAsState(
        targetValue = if (selected || isLast) 28.dp else 10.dp,
        animationSpec = shapeSpec,
        label = "themeSegmentEndRadius",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = colorSpec,
        label = "themeSegmentContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorSpec,
        label = "themeSegmentContent",
    )
    val shape = RoundedCornerShape(
        topStart = startRadius,
        topEnd = endRadius,
        bottomStart = startRadius,
        bottomEnd = endRadius,
    )

    Box(
        modifier = modifier
            .height(56.dp)
            .expressivePressScale(interactionSource = interactionSource)
            .clip(shape)
            .background(containerColor)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun DynamicColorRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dynamic_color),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.dynamic_color_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

/**
 * A row of seed swatches. The active seed is drawn as a ringed circle with a checkmark, and the
 * default entry previews the built-in primary-to-tertiary gradient.
 */
@Composable
private fun SeedColorSwatches(
    selectedSeed: Color?,
    dimmed: Boolean,
    onSeedSelected: (Color?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val icons = LocalAppIcons.current
    val reduceMotion = LocalReduceMotion.current
    val checkColor = MaterialTheme.colorScheme.surface
    val ringColor = MaterialTheme.colorScheme.onSurface

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(
            items = seedPresets,
            key = { seed -> seed?.toArgb() ?: "default" },
            contentType = { "seed-swatch" },
        ) { seed ->
            val selected = seed?.toArgb() == selectedSeed?.toArgb()
            val interactionSource = remember { MutableInteractionSource() }
            val ringWidth by animateDpAsState(
                targetValue = if (selected) 3.dp else 0.dp,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                label = "seedRingWidth",
            )
            val swatchShape = CircleShape

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .expressivePressScale(interactionSource = interactionSource, pressedScale = 0.92f)
                    .clip(swatchShape)
                    .background(seedBrush(seed))
                    .border(width = ringWidth, color = ringColor, shape = swatchShape)
                    .alpha(if (dimmed) 0.55f else 1f)
                    .selectable(
                        selected = selected,
                        enabled = !dimmed,
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.RadioButton,
                        onClick = { onSeedSelected(seed) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    AppIcon(
                        icon = icons.check,
                        contentDescription = stringResource(R.string.color_selected),
                        tint = if (seed == null) checkColor else seed.checkmarkColor(),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * Four live tonal roles so the picker doubles as a tiny foundation inspector: the swatches here
 * reflect the scheme the whole app is currently using.
 */
@Composable
private fun TokenPreview(
    seedColor: Color?,
    dynamicColor: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val roles = if (seedColor == null || dynamicColor) {
        listOf(colors.primary, colors.secondaryContainer, colors.tertiary, colors.surfaceContainerHighest)
    } else {
        // Only the seed branch is expensive, so keep it out of the animation frames that
        // `MaterialTheme.colorScheme` drives while the palette cross-fades.
        val scheme = remember(seedColor, isDark) {
            seedColorScheme(seedColor = seedColor, darkTheme = isDark)
        }
        listOf(scheme.primary, scheme.secondaryContainer, scheme.tertiary, scheme.surfaceContainerHighest)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        roles.forEach { role ->
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(role)
            )
        }
    }
}

private fun formatMultiplier(value: Float): String {
    val text = String.format(Locale.getDefault(), "%.2f", value)
        .trimEnd('0')
        .trimEnd('.')
    return "${text}×"
}

@Composable
private fun AppearanceSliderCard(
    title: String,
    description: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    defaultValue: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(LocalCardCornerRadius.current),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier.fillMaxWidth(),
            )
            if (value != defaultValue) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(onClick = onReset) {
                        Text(text = stringResource(R.string.appearance_reset))
                    }
                }
            }
        }
    }
}

private val transitionStyles = listOf(
    SharedPreferenceHelper.TransitionStyle.EXPRESSIVE,
    SharedPreferenceHelper.TransitionStyle.SLIDE,
    SharedPreferenceHelper.TransitionStyle.NONE,
)

private fun SharedPreferenceHelper.TransitionStyle.titleRes(): Int = when (this) {
    SharedPreferenceHelper.TransitionStyle.EXPRESSIVE -> R.string.transition_style_expressive
    SharedPreferenceHelper.TransitionStyle.SLIDE -> R.string.transition_style_slide
    SharedPreferenceHelper.TransitionStyle.NONE -> R.string.transition_style_none
}

private fun SharedPreferenceHelper.TransitionStyle.descriptionRes(): Int = when (this) {
    SharedPreferenceHelper.TransitionStyle.EXPRESSIVE -> R.string.transition_style_expressive_description
    SharedPreferenceHelper.TransitionStyle.SLIDE -> R.string.transition_style_slide_description
    SharedPreferenceHelper.TransitionStyle.NONE -> R.string.transition_style_none_description
}

@Composable
private fun TransitionStyleCard(
    selected: SharedPreferenceHelper.TransitionStyle,
    onSelected: (SharedPreferenceHelper.TransitionStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(LocalCardCornerRadius.current),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(vertical = 8.dp),
        ) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)) {
                Text(
                    text = stringResource(R.string.transition_style_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.transition_style_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            transitionStyles.forEach { style ->
                val isSelected = selected == style
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            indication = ripple(),
                            interactionSource = remember { MutableInteractionSource() },
                            role = Role.RadioButton,
                            onClick = { onSelected(style) },
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                        Text(
                            text = stringResource(style.titleRes()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(style.descriptionRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RadioButton(selected = isSelected, onClick = null)
                }
            }
        }
    }
}

private val toneStyles = listOf(
    DialpadToneStyle.STANDARD,
    DialpadToneStyle.PIANO,
    DialpadToneStyle.WATER_DROP,
    DialpadToneStyle.MECHANICAL,
    DialpadToneStyle.SCIFI,
)

private fun DialpadToneStyle.titleRes(): Int = when (this) {
    DialpadToneStyle.STANDARD -> R.string.dialpad_tone_style_standard
    DialpadToneStyle.PIANO -> R.string.dialpad_tone_style_piano
    DialpadToneStyle.WATER_DROP -> R.string.dialpad_tone_style_water_drop
    DialpadToneStyle.MECHANICAL -> R.string.dialpad_tone_style_mechanical
    DialpadToneStyle.SCIFI -> R.string.dialpad_tone_style_scifi
}

private fun DialpadToneStyle.descriptionRes(): Int = when (this) {
    DialpadToneStyle.STANDARD -> R.string.dialpad_tone_style_standard_description
    DialpadToneStyle.PIANO -> R.string.dialpad_tone_style_piano_description
    DialpadToneStyle.WATER_DROP -> R.string.dialpad_tone_style_water_drop_description
    DialpadToneStyle.MECHANICAL -> R.string.dialpad_tone_style_mechanical_description
    DialpadToneStyle.SCIFI -> R.string.dialpad_tone_style_scifi_description
}

@Composable
private fun DialpadToneStyle.styleIcon(): IconSource {
    val icons = LocalAppIcons.current
    return when (this) {
        DialpadToneStyle.STANDARD -> icons.speakerActive
        DialpadToneStyle.PIANO -> icons.callSparkle
        DialpadToneStyle.WATER_DROP -> icons.speaker
        DialpadToneStyle.MECHANICAL -> icons.dialpad
        DialpadToneStyle.SCIFI -> icons.displayOptions
    }
}

@Composable
private fun DialpadSettingsSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    val tonePlayer = remember(context) { DialpadTonePlayer(context) }
    DisposableEffect(tonePlayer) {
        onDispose(tonePlayer::release)
    }

    var soundEnabled by remember { mutableStateOf(SharedPreferenceHelper.isDialpadSoundEnabled(context)) }
    var hapticsEnabled by remember { mutableStateOf(SharedPreferenceHelper.isDialpadHapticsEnabled(context)) }
    var toneStyle by remember {
        mutableStateOf(DialpadToneStyle.fromKey(SharedPreferenceHelper.getDialpadToneStyle(context)))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Live preview strip that shares the real DialpadKey animation, haptics, and sound pipeline.
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.dialpad_preview_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp, start = 4.dp, end = 4.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DialpadKey(
                        digit = '1',
                        icon = icons.voicemail,
                        onPress = tonePlayer::start,
                        onRelease = tonePlayer::stop,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.weight(1f).height(56.dp),
                    )
                    DialpadKey(
                        digit = '5',
                        subtitle = "jkl",
                        onPress = tonePlayer::start,
                        onRelease = tonePlayer::stop,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.weight(1f).height(56.dp),
                    )
                    DialpadKey(
                        digit = '0',
                        subtitle = "+",
                        onPress = tonePlayer::start,
                        onRelease = tonePlayer::stop,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.weight(1f).height(56.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        DialpadSwitchRow(
            title = stringResource(R.string.dialpad_sound_title),
            description = stringResource(R.string.dialpad_sound_description),
            checked = soundEnabled,
            onCheckedChange = {
                soundEnabled = it
                SharedPreferenceHelper.setDialpadSoundEnabled(context, it)
                if (!it) tonePlayer.stop()
            },
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .padding(vertical = 8.dp),
            ) {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(
                        text = stringResource(R.string.dialpad_tone_style_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.dialpad_tone_style_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                toneStyles.forEach { style ->
                    val selected = toneStyle == style
                    val interactionSource = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePressScale(interactionSource = interactionSource)
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                indication = ripple(),
                                role = Role.RadioButton,
                                onClick = {
                                    toneStyle = style
                                    SharedPreferenceHelper.setDialpadToneStyle(context, style.key)
                                    DialpadTonePlayer.preview(context, style)
                                },
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                icon = style.styleIcon(),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                text = stringResource(style.titleRes()),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(style.descriptionRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        DialpadSwitchRow(
            title = stringResource(R.string.dialpad_haptics_title),
            description = stringResource(R.string.dialpad_haptics_description),
            checked = hapticsEnabled,
            onCheckedChange = {
                hapticsEnabled = it
                SharedPreferenceHelper.setDialpadHapticsEnabled(context, it)
            },
        )
    }
}

@Composable
private fun DialpadSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun seedBrush(seed: Color?): Brush {
    val colors = MaterialTheme.colorScheme
    return if (seed == null) {
        Brush.linearGradient(listOf(colors.primary, colors.tertiary))
    } else {
        Brush.linearGradient(listOf(seed, seed))
    }
}

private fun Color.checkmarkColor(): Color =
    if (luminance() > 0.5f) Color.Black else Color.White

@Composable
private fun ThemeMode.label(): String = when (this) {
    ThemeMode.LIGHT -> stringResource(R.string.light)
    ThemeMode.DARK -> stringResource(R.string.dark)
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.WHITE -> stringResource(R.string.theme_white)
    ThemeMode.BLACK -> stringResource(R.string.theme_black)
    ThemeMode.AUTO_BW -> stringResource(R.string.theme_auto_bw)
}
