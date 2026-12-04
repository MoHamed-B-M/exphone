package dev.alenajam.opendialer.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.InCallAppearancePreferences
import dev.alenajam.opendialer.core.common.InCallAppearanceState
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.ScallopedAvatar
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey

/**
 * Full-screen hub for in-call layout preferences.
 *
 * Call button size lives here. The calling card (artwork, font and caller-name color) has its own
 * top-level Settings destination so the two surfaces stay focused.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallCustomizationScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current

    LaunchedEffect(context) {
        InCallAppearancePreferences.initialize(context)
    }
    val appearance by InCallAppearancePreferences.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.call_customization)) },
                navigationIcon = {
                    ExpressiveIconButton(onClick = onNavigateBack) {
                        AppIcon(
                            icon = icons.arrowLeft,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CallCustomizationPreview(state = appearance)

            SectionCard(title = stringResource(R.string.call_customization_section_controls)) {
                SettingHeader(
                    title = stringResource(R.string.in_call_button_size),
                    description = stringResource(R.string.in_call_button_size_description),
                )
                Spacer(Modifier.height(12.dp))
                ButtonSizeSelector(
                    selected = appearance.buttonSize,
                    onSelect = { size ->
                        InCallAppearancePreferences.update(context) { it.copy(buttonSize = size) }
                    },
                )
            }
        }
    }
}

/** Miniature call screen that previews the selected button scale on a neutral card. */
@Composable
private fun CallCustomizationPreview(state: InCallAppearanceState) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val sampleName = stringResource(R.string.call_preview_name)
    val sampleNumber = stringResource(R.string.call_preview_number)
    val foregroundColor = colors.onSurface
    val secondaryColor = colors.onSurfaceVariant
    val buttonContainerColor = colors.surfaceContainerHigh
    val buttonSize = state.buttonSize

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.surfaceContainer,
                            colors.surfaceContainerLow,
                        )
                    )
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScallopedAvatar(
                        name = sampleName,
                        photoUri = null,
                        size = 64.dp,
                        colorKey = contactAvatarColorKey(sampleName),
                        initialTextStyle = MaterialTheme.typography.titleMedium,
                        shape = LocalContactAvatarShape.current.toShape(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = sampleName,
                        style = MaterialTheme.typography.titleLarge,
                        color = foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sampleNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.call_preview_duration),
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryColor,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSize.labelSpacing),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    PreviewActionButton(
                        icon = icons.dialpad,
                        label = stringResource(R.string.call_preview_dialpad),
                        buttonSize = buttonSize,
                        containerColor = buttonContainerColor,
                        foregroundColor = foregroundColor,
                        modifier = Modifier.weight(1f),
                    )
                    PreviewActionButton(
                        icon = icons.mute,
                        label = stringResource(R.string.call_preview_mute),
                        buttonSize = buttonSize,
                        containerColor = buttonContainerColor,
                        foregroundColor = foregroundColor,
                        modifier = Modifier.weight(1f),
                    )
                    PreviewActionButton(
                        icon = icons.speaker,
                        label = stringResource(R.string.call_preview_speaker),
                        buttonSize = buttonSize,
                        containerColor = buttonContainerColor,
                        foregroundColor = foregroundColor,
                        modifier = Modifier.weight(1f),
                    )
                    PreviewEndCallButton(
                        icon = icons.hangup,
                        label = stringResource(R.string.call_preview_end_call),
                        buttonSize = buttonSize,
                        modifier = Modifier.weight(1.35f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewActionButton(
    icon: IconSource,
    label: String,
    buttonSize: InCallButtonSize,
    containerColor: Color,
    foregroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val circleSize = buttonSize.circularButtonSize * 0.62f
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            color = containerColor,
            contentColor = foregroundColor,
            shape = RoundedCornerShape(circleSize * 0.5f),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.size(circleSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(buttonSize.iconSize * 0.55f),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foregroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PreviewEndCallButton(
    icon: IconSource,
    label: String,
    buttonSize: InCallButtonSize,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.error,
        contentColor = colors.onError,
        shape = RoundedCornerShape(50),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier.height(buttonSize.pillButtonHeight * 0.62f),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(buttonSize.iconSize * 0.5f),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun SettingHeader(title: String, description: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ButtonSizeSelector(
    selected: InCallButtonSize,
    onSelect: (InCallButtonSize) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        InCallButtonSize.SMALL to Pair(
            stringResource(R.string.in_call_button_size_small),
            stringResource(R.string.in_call_button_size_small_description),
        ),
        InCallButtonSize.MEDIUM to Pair(
            stringResource(R.string.in_call_button_size_medium),
            stringResource(R.string.in_call_button_size_medium_description),
        ),
        InCallButtonSize.LARGE to Pair(
            stringResource(R.string.in_call_button_size_large),
            stringResource(R.string.in_call_button_size_large_description),
        ),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (size, labels) ->
            val isSelected = size == selected
            Surface(
                onClick = { onSelect(size) },
                color = if (isSelected) colors.primaryContainer else Color.Transparent,
                contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .semantics { role = Role.RadioButton },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = labels.first,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = labels.second,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
