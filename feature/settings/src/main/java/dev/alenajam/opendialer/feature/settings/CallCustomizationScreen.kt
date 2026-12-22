package dev.alenajam.opendialer.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.CallingCardImageStore
import dev.alenajam.opendialer.core.common.InCallAppearancePreferences
import dev.alenajam.opendialer.core.common.InCallAppearanceState
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.ScallopedAvatar
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.core.common.ui.supportsRenderEffectBlur
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Full-screen hub for in-call layout, background blur, dimming, and contact photo preferences.
 *
 * The calling card (per-contact artwork, font, and caller-name color) keeps its own Settings
 * destination so the two surfaces stay focused.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallCustomizationScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(context) {
        InCallAppearancePreferences.initialize(context)
    }
    val appearance by InCallAppearancePreferences.state.collectAsStateWithLifecycle()

    val pickBackgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val previousPath = appearance.customBackgroundImagePath
                val savedPath = CallingCardImageStore.copyToInternalStorage(context, uri)
                if (savedPath != null) {
                    InCallAppearancePreferences.updateAsync(context) {
                        it.copy(customBackgroundImagePath = savedPath)
                    }
                    CallingCardImageStore.delete(context, previousPath)
                }
            }
        }
    }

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

            SectionCard(title = stringResource(R.string.call_customization_section_background)) {
                BackgroundImageRow(
                    hasCustomImage = !appearance.customBackgroundImagePath.isNullOrBlank(),
                    onPickImage = {
                        pickBackgroundLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveImage = {
                        val previousPath = appearance.customBackgroundImagePath
                        InCallAppearancePreferences.update(context) {
                            it.copy(customBackgroundImagePath = null)
                        }
                        CallingCardImageStore.delete(context, previousPath)
                    },
                )

                ToggleSettingRow(
                    title = stringResource(R.string.call_show_contact_photo),
                    description = stringResource(R.string.call_show_contact_photo_description),
                    checked = appearance.showContactPhoto,
                    onCheckedChange = { checked ->
                        InCallAppearancePreferences.update(context) {
                            it.copy(showContactPhoto = checked)
                        }
                    },
                )

                ToggleSettingRow(
                    title = stringResource(R.string.call_use_contact_image_blur),
                    description = stringResource(R.string.call_use_contact_image_blur_description),
                    checked = appearance.useContactImageBlur,
                    onCheckedChange = { checked ->
                        InCallAppearancePreferences.update(context) {
                            it.copy(useContactImageBlur = checked)
                        }
                    },
                )

                SliderSettingRow(
                    title = stringResource(R.string.call_background_blur),
                    valueLabel = stringResource(
                        R.string.call_background_blur_value,
                        appearance.sanitizedBlurDp.roundToInt(),
                    ),
                    value = appearance.sanitizedBlurDp,
                    valueRange = InCallAppearanceState.MIN_BACKGROUND_BLUR_DP..InCallAppearanceState.MAX_BACKGROUND_BLUR_DP,
                    onValueChange = { value ->
                        InCallAppearancePreferences.update(context) {
                            it.copy(backgroundBlurDp = value)
                        }
                    },
                    supportingText = if (!supportsRenderEffectBlur) {
                        stringResource(R.string.call_background_blur_fallback_hint)
                    } else {
                        null
                    },
                )

                SliderSettingRow(
                    title = stringResource(R.string.call_background_dim),
                    valueLabel = stringResource(
                        R.string.call_background_dim_value,
                        (appearance.sanitizedDimAlpha * 100f).roundToInt(),
                    ),
                    value = appearance.sanitizedDimAlpha,
                    valueRange = InCallAppearanceState.MIN_BACKGROUND_DIM_ALPHA..InCallAppearanceState.MAX_BACKGROUND_DIM_ALPHA,
                    onValueChange = { value ->
                        InCallAppearancePreferences.update(context) {
                            it.copy(backgroundDimAlpha = value)
                        }
                    },
                )
            }

            SectionCard(title = stringResource(R.string.call_customization_section_controls)) {
                SettingHeader(
                    title = stringResource(R.string.in_call_button_size),
                    description = stringResource(R.string.in_call_button_size_description),
                )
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

/**
 * Miniature call screen that previews button scale, background blur, dimming scrim, contact
 * photo toggle, and adaptive foreground contrast in real time.
 */
@Composable
private fun CallCustomizationPreview(state: InCallAppearanceState) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val sampleName = stringResource(R.string.call_preview_name)
    val sampleNumber = stringResource(R.string.call_preview_number)

    val customImageUri = remember(state.customBackgroundImagePath) {
        state.customBackgroundImagePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
            ?.let(Uri::fromFile)
    }
    val hasActiveImageBackground = customImageUri != null || state.useContactImageBlur
    val foregroundColor = if (hasActiveImageBackground) Color.White else colors.onSurface
    val secondaryColor = if (hasActiveImageBackground) {
        Color.White.copy(alpha = 0.85f)
    } else {
        colors.onSurfaceVariant
    }
    val buttonContainerColor = if (hasActiveImageBackground) {
        Color.Black.copy(alpha = 0.30f)
    } else {
        colors.surfaceContainerHigh
    }
    val buttonSize = state.buttonSize
    val blurDp = state.sanitizedBlurDp
    val dimAlpha = state.sanitizedDimAlpha
    val effectiveScrimAlpha = if (supportsRenderEffectBlur) {
        dimAlpha
    } else {
        (dimAlpha + (blurDp / InCallAppearanceState.MAX_BACKGROUND_BLUR_DP) * 0.28f)
            .coerceAtMost(0.88f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(332.dp)
            .clip(RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp)),
        ) {
            if (hasActiveImageBackground) {
                val blurModifier = if (supportsRenderEffectBlur && blurDp > 0f) {
                    Modifier.blur(
                        radius = blurDp.dp,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle,
                    )
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                ) {
                    if (customImageUri != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(customImageUri)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        // Representative blurred contact artwork when "Use contact image blur"
                        // is previewed without a picked custom photo.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            colors.primary,
                                            colors.tertiary,
                                            colors.secondary,
                                        )
                                    )
                                ),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.30f),
                                radius = size.minDimension * 0.44f,
                                center = Offset(size.width * 0.22f, size.height * 0.24f),
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.22f),
                                radius = size.minDimension * 0.50f,
                                center = Offset(size.width * 0.85f, size.height * 0.78f),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = effectiveScrimAlpha)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.surfaceContainer,
                                    colors.surfaceContainerLow,
                                )
                            )
                        ),
                )
            }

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
                    if (state.showContactPhoto) {
                        ScallopedAvatar(
                            name = sampleName,
                            photoUri = customImageUri?.toString(),
                            size = 64.dp,
                            colorKey = contactAvatarColorKey(sampleName),
                            initialTextStyle = MaterialTheme.typography.titleMedium,
                            shape = LocalContactAvatarShape.current.toShape(),
                            isActive = false,
                        )
                    } else {
                        ScallopedAvatar(
                            name = null,
                            photoUri = null,
                            size = 64.dp,
                            colorKey = contactAvatarColorKey(sampleName),
                            avatarIcon = icons.person,
                            initialTextStyle = MaterialTheme.typography.titleMedium,
                            shape = LocalContactAvatarShape.current.toShape(),
                            isActive = false,
                        )
                    }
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
private fun BackgroundImageRow(
    hasCustomImage: Boolean,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.call_background_image),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    if (hasCustomImage) {
                        R.string.call_background_image_selected
                    } else {
                        R.string.call_background_image_description
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (hasCustomImage) {
            ExpressiveTextButton(onClick = onRemoveImage) {
                Text(stringResource(R.string.call_background_remove_image))
            }
        }
        ExpressiveButton(onClick = onPickImage) {
            Text(stringResource(R.string.call_background_pick_image))
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    supportingText: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
