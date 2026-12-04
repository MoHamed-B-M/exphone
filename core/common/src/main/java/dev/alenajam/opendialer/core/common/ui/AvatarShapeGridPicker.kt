package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R

/**
 * Shared three-column picker for the contact avatar silhouette.
 *
 * Each tile renders the real [ContactAvatarShape.toShape] outline above its localized label.
 * The selected tile is tinted with `primaryContainer`, gets a crisp `primary` border and a
 * spring-animated check, while pressing a tile gives the M3 Expressive press spring. Both the
 * Settings sheet and the onboarding step use this composable so the two surfaces stay identical.
 *
 * The picker is intentionally non-scrolling: hosts put it inside their own scroll container so
 * the surrounding page drives scrolling instead of nesting two vertical scrolls.
 */
@Composable
fun AvatarShapeGridPicker(
    selectedShape: ContactAvatarShape,
    onShapeSelected: (ContactAvatarShape) -> Unit,
    modifier: Modifier = Modifier,
    shapes: List<ContactAvatarShape> = ContactAvatarShape.entries,
    columns: Int = 3,
) {
    val rows = remember(shapes, columns) { shapes.chunked(columns.coerceAtLeast(1)) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
        label = "avatarShapeContainer",
    )
    val previewColor by animateColorAsState(
        targetValue = if (selected) {
            colorScheme.primary
        } else {
            colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "avatarShapePreview",
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "avatarShapeIndicator",
    )
    val previewScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.9f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "avatarShapePreviewScale",
    )

    Surface(
        modifier = modifier
            .expressivePressScale(interactionSource = interactionSource)
            .semantics { if (selected) stateDescription = selectedLabel }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
        border = if (selected) {
            BorderStroke(2.dp, colorScheme.primary)
        } else {
            BorderStroke(1.dp, colorScheme.outlineVariant)
        },
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = previewScale
                            scaleY = previewScale
                        }
                        .size(44.dp)
                        .clip(shape.toShape())
                        .background(previewColor)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            AppIcon(
                icon = icons.check,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(14.dp)
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        scaleX = indicatorAlpha
                        scaleY = indicatorAlpha
                    },
                tint = colorScheme.primary,
            )
        }
    }
}
