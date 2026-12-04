package dev.alenajam.opendialer.feature.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.CallingCardCapture
import dev.alenajam.opendialer.core.common.CallingCardImageStore
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.CallAnswerGreen
import dev.alenajam.opendialer.core.common.ui.CallingCardBackdrop
import dev.alenajam.opendialer.core.common.ui.CallingCardConfig
import dev.alenajam.opendialer.core.common.ui.CallingCardFont
import dev.alenajam.opendialer.core.common.ui.CallingCardStore
import dev.alenajam.opendialer.core.common.ui.CallingCardTextColor
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalCallingCard
import kotlinx.coroutines.launch

/**
 * Top-level calling-card editor.
 *
 * The live preview fills the available space and the media row swaps the artwork. `Next` reveals
 * the text-style panel, and every choice is persisted immediately so both call surfaces pick it
 * up through [dev.alenajam.opendialer.core.common.ui.LocalCallingCard].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallingCardScreen(
    onNavigateBack: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val config = LocalCallingCard.current
    var showStylePanel by remember { mutableStateOf(false) }
    var pendingCapture by remember { mutableStateOf<CallingCardCapture?>(null) }

    fun saveArtwork(uri: Uri) {
        scope.launch {
            val savedPath = CallingCardImageStore.copyToInternalStorage(context, uri) ?: return@launch
            CallingCardStore.update(context) { it.copy(imagePath = savedPath) }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) saveArtwork(uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val capture = pendingCapture
        pendingCapture = null
        if (success && capture != null) {
            scope.launch {
                val savedPath = CallingCardImageStore.copyToInternalStorage(context, capture.uri)
                CallingCardImageStore.deleteCapture(capture)
                if (savedPath != null) {
                    CallingCardStore.update(context) { it.copy(imagePath = savedPath) }
                }
            }
        } else {
            CallingCardImageStore.deleteCapture(capture)
        }
    }

    Scaffold(
        topBar = {
            CallingCardTopBar(
                showStylePanel = showStylePanel,
                onNavigateBack = onNavigateBack,
                onNext = { showStylePanel = !showStylePanel },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CallingCardPreview(
                    config = config,
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f),
                )
                Spacer(Modifier.height(20.dp))
                CallingCardMediaControls(
                    removeEnabled = config.hasCustomArtwork,
                    onCamera = {
                        val capture = CallingCardImageStore.createCameraCapture(context)
                        if (capture == null) {
                            Toast.makeText(
                                context,
                                R.string.calling_card_camera_unavailable,
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            pendingCapture = capture
                            try {
                                takePictureLauncher.launch(capture.uri)
                            } catch (_: Exception) {
                                pendingCapture = null
                                CallingCardImageStore.deleteCapture(capture)
                                Toast.makeText(
                                    context,
                                    R.string.calling_card_camera_unavailable,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    onGallery = {
                        pickImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemove = {
                        val previousPath = config.imagePath
                        scope.launch {
                            CallingCardStore.update(context) { it.copy(imagePath = null) }
                            CallingCardImageStore.delete(context, previousPath)
                        }
                    },
                )
            }

            AnimatedVisibility(
                visible = showStylePanel,
                enter = expandVertically(animationSpec = ExpressiveMotion.defaultSpatial()) +
                    fadeIn(animationSpec = ExpressiveMotion.fastEffects()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.defaultSpatial()),
            ) {
                CallingCardStylePanel(
                    config = config,
                    onFontSelected = { font ->
                        scope.launch { CallingCardStore.update(context) { it.copy(font = font) } }
                    },
                    onColorSelected = { color ->
                        scope.launch { CallingCardStore.update(context) { it.copy(textColor = color) } }
                    },
                )
            }
        }
    }
}

@Composable
private fun CallingCardTopBar(
    showStylePanel: Boolean,
    onNavigateBack: () -> Unit,
    onNext: () -> Unit,
) {
    val icons = LocalAppIcons.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onNavigateBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = icons.arrowLeft,
                    contentDescription = stringResource(R.string.navigate_back),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Surface(
            onClick = onNext,
            shape = ExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.height(44.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 22.dp),
            ) {
                Text(
                    text = stringResource(
                        if (showStylePanel) R.string.calling_card_done else R.string.calling_card_next
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CallingCardPreview(
    config: CallingCardConfig,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CallingCardBackdrop(
                config = config,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.calling_card_preview_status),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.86f),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.call_preview_name),
                    style = config.nameTextStyle(MaterialTheme.typography.headlineMedium),
                    color = config.nameColor(),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.call_preview_number),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                CallingCardAnswerBar()
            }
        }
    }
}

@Composable
private fun CallingCardAnswerBar() {
    val icons = LocalAppIcons.current
    Surface(
        shape = ExpressiveShapes.pill,
        color = Color.White.copy(alpha = 0.22f),
        contentColor = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            Text(
                text = stringResource(R.string.calling_card_preview_slide),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = ExpressiveShapes.pill,
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .aspectRatio(1f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppIcon(
                        icon = icons.phoneFilled,
                        contentDescription = null,
                        tint = CallAnswerGreen,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CallingCardMediaControls(
    removeEnabled: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        CallingCardMediaButton(
            icon = LocalAppIcons.current.camera,
            label = stringResource(R.string.calling_card_media_camera),
            description = stringResource(R.string.calling_card_media_camera_description),
            onClick = onCamera,
        )
        CallingCardMediaButton(
            icon = LocalAppIcons.current.gallery,
            label = stringResource(R.string.calling_card_media_gallery),
            description = stringResource(R.string.calling_card_media_gallery_description),
            onClick = onGallery,
        )
        CallingCardMediaButton(
            icon = LocalAppIcons.current.delete,
            label = stringResource(R.string.calling_card_media_remove),
            description = stringResource(R.string.calling_card_media_remove_description),
            onClick = onRemove,
            enabled = removeEnabled,
        )
    }
}

@Composable
private fun CallingCardMediaButton(
    icon: dev.alenajam.opendialer.core.common.ui.IconSource,
    label: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(60.dp)
                .semantics { contentDescription = description },
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CallingCardStylePanel(
    config: CallingCardConfig,
    onFontSelected: (CallingCardFont) -> Unit,
    onColorSelected: (CallingCardTextColor) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.calling_card_style_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.calling_card_style_font),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CallingCardFont.entries.forEach { font ->
                    CallingCardFontOption(
                        font = font,
                        selected = font == config.font,
                        onClick = { onFontSelected(font) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.calling_card_style_color),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CallingCardTextColor.entries.forEach { option ->
                    CallingCardColorOption(
                        option = option,
                        selected = option == config.textColor,
                        onClick = { onColorSelected(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CallingCardFontOption(
    font: CallingCardFont,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(font.labelRes)
    val description = stringResource(R.string.calling_card_font_option_description, label)
    val selectedState = stringResource(R.string.calling_card_option_selected)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(52.dp)
            .semantics {
                contentDescription = description
                role = Role.RadioButton
                if (selected) stateDescription = selectedState
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.calling_card_font_glyph),
                style = font.applyTo(MaterialTheme.typography.titleLarge),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CallingCardColorOption(
    option: CallingCardTextColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    val label = stringResource(option.labelRes)
    val description = stringResource(R.string.calling_card_color_option_description, label)
    val selectedState = stringResource(R.string.calling_card_option_selected)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = option.color,
        contentColor = if (option.prefersDarkForeground) Color.Black else Color.White,
        border = BorderStroke(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant,
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(44.dp)
            .semantics {
                contentDescription = description
                role = Role.RadioButton
                if (selected) stateDescription = selectedState
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                AppIcon(
                    icon = icons.check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
