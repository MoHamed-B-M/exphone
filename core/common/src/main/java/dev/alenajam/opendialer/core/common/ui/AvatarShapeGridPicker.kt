package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R

/**
 * Shared live preview card showing both a photo-style contact avatar and a monogram letter avatar
 * morphing into [selectedShape] with expressive spring physics.
 */
@Composable
fun AvatarShapeLivePreview(
    selectedShape: ContactAvatarShape,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val colorScheme = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    val label = stringResource(selectedShape.labelRes)
    var pulseKey by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedShape) {
        if (!reduceMotion) pulseKey += 1f
    }

    val morphScale by animateFloatAsState(
        targetValue = if (pulseKey % 2f == 0f) 1f else 0.999f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
        label = "avatarPreviewMorph",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.avatar_shape_preview_label),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                ) {
                    AnimatedContent(
                        targetState = label,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(ExpressiveMotion.fastEffects()) togetherWith
                                    fadeOut(ExpressiveMotion.fastEffects())
                            }
                        },
                        label = "selectedShapeName",
                    ) { currentLabel ->
                        Text(
                            text = currentLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = if (reduceMotion) 1f else 0.96f + (morphScale * 0.04f)
                        scaleX = s
                        scaleY = s
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Photo-style portrait preview morphing into the selected silhouette
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(selectedShape.toShape()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            colorScheme.primary,
                                            colorScheme.tertiary,
                                        )
                                    )
                                ),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                                radius = size.minDimension * 0.46f,
                                center = Offset(size.width * 0.25f, size.height * 0.22f),
                            )
                            drawCircle(
                                color = colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                radius = size.minDimension * 0.42f,
                                center = Offset(size.width * 0.85f, size.height * 0.82f),
                            )
                        }
                        AppIcon(
                            icon = icons.person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.avatar_shape_preview_photo),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                // Monogram letter avatar preview morphing into the selected silhouette
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(selectedShape.toShape())
                            .background(colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.avatar_shape_preview_initial),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        text = stringResource(R.string.avatar_shape_preview_monogram),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Shared three-column picker for the contact avatar silhouette.
 *
 * Includes a live top preview (optional via [showLivePreview]) and larger visual shape silhouettes
 * with spring-physics selection morphing, active `primaryContainer` tonal highlight, and a crisp
 * `primary` ring on the active tile. Unselected tiles stay completely borderless and shadow-free.
 */
@Composable
fun AvatarShapeGridPicker(
    selectedShape: ContactAvatarShape,
    onShapeSelected: (ContactAvatarShape) -> Unit,
    modifier: Modifier = Modifier,
    shapes: List<ContactAvatarShape> = ContactAvatarShape.entries,
    columns: Int = 3,
    showLivePreview: Boolean = true,
) {
    val rows = remember(shapes, columns) { shapes.chunked(columns.coerceAtLeast(1)) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showLivePreview) {
            AvatarShapeLivePreview(selectedShape = selectedShape)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { shape ->
                        AvatarShapeTile(
                            shape = shape,
                            selected = shape == selectedShape,
                            onClick = { onShapeSelected(shape) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarShapeTile(
    shape: ContactAvatarShape,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val colorScheme = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    val label = stringResource(shape.labelRes)
    val selectedLabel = stringResource(R.string.avatar_shape_selected)

    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "shapeTileContainer",
    )
    val silhouetteColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceContainerHighest,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "shapeTileSilhouette",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "shapeTileCheckTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "shapeTileLabelColor",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
        label = "shapeTileScale",
    )
    val silhouetteScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
        label = "shapeSilhouetteScale",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "shapeCheckAlpha",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = if (selected) BorderStroke(2.dp, colorScheme.primary) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 112.dp)
            .semantics {
                if (selected) stateDescription = selectedLabel
            }
            .expressivePressScale(interactionSource = interactionSource, pressedScale = 0.93f)
            .clip(RoundedCornerShape(24.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null,
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = silhouetteScale
                            scaleY = silhouetteScale
                        }
                        .clip(shape.toShape())
                        .background(silhouetteColor),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        icon = icons.person,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(20.dp)
                    .graphicsLayer {
                        alpha = checkAlpha
                        val s = 0.6f + (checkAlpha * 0.4f)
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    icon = icons.check,
                    contentDescription = null,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
