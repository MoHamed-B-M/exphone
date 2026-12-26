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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
import dev.alenajam.opendialer.core.common.ui.AppearanceStyle
import dev.alenajam.opendialer.core.common.ui.AppCard
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppSwitch
import dev.alenajam.opendialer.core.common.ui.AppTopAppBar
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.core.common.ui.isMiuixStyle
import dev.alenajam.opendialer.core.common.ui.seedColorScheme
import dev.alenajam.opendialer.core.common.ui.supportsDynamicColor
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
private val appearanceStyles = listOf(
    AppearanceStyle.MATERIAL_3_EXPRESSIVE to R.string.appearance_material_3_expressive,
    AppearanceStyle.MIUIX to R.string.appearance_miuix,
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

@Composable
fun DisplayOptionsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var selectedStyle by remember {
        mutableStateOf(SharedPreferenceHelper.getAppearanceStyle(context))
    }
    var selectedTheme by remember { mutableStateOf(SharedPreferenceHelper.getThemeMode(context)) }
    var dynamicColor by remember {
        mutableStateOf(
            supportsDynamicColor && SharedPreferenceHelper.isDynamicColorEnabled(context)
        )
    }
    var seedColor by remember { mutableStateOf(SharedPreferenceHelper.getSeedColor(context)?.let(::Color)) }

    Scaffold(
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.display_options),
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
        ) {
            SectionLabel(stringResource(R.string.appearance_style))
            AppearanceStyleSelector(
                selectedStyle = selectedStyle,
                onStyleSelected = { style ->
                    selectedStyle = style
                    SharedPreferenceHelper.setAppearanceStyle(context, style)
                }
            )

            SectionLabel(stringResource(R.string.theme))
            ThemeModeSelector(
                selectedTheme = selectedTheme,
                onThemeSelected = { themeMode ->
                    selectedTheme = themeMode
                    SharedPreferenceHelper.setThemeMode(context, themeMode)
                }
            )

            if (supportsDynamicColor) {
                SectionLabel(stringResource(R.string.display_colors))
                DynamicColorRow(
                    checked = dynamicColor,
                    onCheckedChange = {
                        dynamicColor = it
                        SharedPreferenceHelper.setDynamicColorEnabled(context, it)
                    }
                )
            }

            SectionLabel(stringResource(R.string.app_color))
            Text(
                text = stringResource(
                    if (dynamicColor) R.string.app_color_description_dynamic
                    else R.string.app_color_description
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            SeedColorSwatches(
                selectedSeed = seedColor,
                dimmed = dynamicColor,
                onSeedSelected = { seed ->
                    seedColor = seed
                    SharedPreferenceHelper.setSeedColor(context, seed?.toArgb())
                }
            )
            TokenPreview(seedColor = seedColor, dynamicColor = dynamicColor)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    if (isMiuixStyle()) {
        top.yukonga.miuix.kmp.basic.Text(
            text = text,
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
        )
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun AppearanceStyleSelector(
    selectedStyle: AppearanceStyle,
    onStyleSelected: (AppearanceStyle) -> Unit,
) {
    if (isMiuixStyle()) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            appearanceStyles.forEach { (style, labelRes) ->
                RadioButtonPreference(
                    title = stringResource(labelRes),
                    selected = selectedStyle == style,
                    onClick = { onStyleSelected(style) },
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            appearanceStyles.forEach { (style, labelRes) ->
                SegmentedThemeButton(
                    label = stringResource(labelRes),
                    selected = selectedStyle == style,
                    isFirst = style == appearanceStyles.first().first,
                    isLast = style == appearanceStyles.last().first,
                    onClick = { onStyleSelected(style) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ThemeModeSelector(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
) {
    if (isMiuixStyle()) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            themeModes.forEach { themeMode ->
                RadioButtonPreference(
                    title = themeMode.label(),
                    selected = selectedTheme == themeMode,
                    onClick = { onThemeSelected(themeMode) },
                )
            }
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        themeModes.forEachIndexed { index, themeMode ->
            SegmentedThemeButton(
                label = themeMode.label(),
                selected = selectedTheme == themeMode,
                isFirst = index == 0,
                isLast = index == themeModes.lastIndex,
                onClick = { onThemeSelected(themeMode) },
                modifier = Modifier.weight(1f),
            )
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
) {
    AppCard(
        modifier = Modifier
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
            AppSwitch(checked = checked, onCheckedChange = null)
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
) {
    val icons = LocalAppIcons.current
    val reduceMotion = LocalReduceMotion.current
    val checkColor = MaterialTheme.colorScheme.surface
    val ringColor = MaterialTheme.colorScheme.onSurface

    LazyRow(
        modifier = Modifier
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
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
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
}
