package dev.alenajam.opendialer.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper.ThemeMode
import dev.alenajam.opendialer.core.common.copy
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale

private val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayOptionsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var selectedTheme by remember { mutableStateOf(SharedPreferenceHelper.getThemeMode(context)) }

    Scaffold(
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
                .padding(padding.copy(top = padding.calculateTopPadding() + 16.dp, start = 16.dp, end = 16.dp))
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.theme),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
            ThemeModeSelector(
                selectedTheme = selectedTheme,
                onThemeSelected = { themeMode ->
                    selectedTheme = themeMode
                    SharedPreferenceHelper.setThemeMode(context, themeMode)
                }
            )
        }
    }
}

@Composable
private fun ThemeModeSelector(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
) {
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
    val shapeSpec = if (reduceMotion) snap() else ExpressiveMotion.emphasizedDp
    val colorSpec = if (reduceMotion) snap() else ExpressiveMotion.emphasizedColor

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
private fun ThemeMode.label(): String = when (this) {
    ThemeMode.LIGHT -> stringResource(R.string.light)
    ThemeMode.DARK -> stringResource(R.string.dark)
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
}
