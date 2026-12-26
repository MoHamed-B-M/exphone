package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Full-width pill search field used by the home surface and the contacts destination.
 */
@Composable
fun ExpressiveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: IconSource? = null,
    onLeadingClick: (() -> Unit)? = null,
    leadingContentDescription: String? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    if (isMiuixStyle()) {
        MiuixSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = placeholder,
            modifier = modifier,
            leadingIcon = leadingIcon,
            onLeadingClick = onLeadingClick,
            leadingContentDescription = leadingContentDescription,
            trailingContent = trailingContent,
        )
        return
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = ExpressiveShapes.searchBar,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (leadingIcon != null) {
                if (onLeadingClick != null) {
                    IconButton(onClick = onLeadingClick) {
                        AppIcon(
                            icon = leadingIcon,
                            contentDescription = leadingContentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Box(modifier = Modifier.padding(start = 18.dp, end = 4.dp)) {
                        AppIcon(
                            icon = leadingIcon,
                            contentDescription = leadingContentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(20.dp))
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )

            trailingContent?.invoke()
        }
    }
}

/**
 * Expressive filter chip: a quiet tonal pill that grows a soft primary container when
 * selected. Selection is exposed semantically as a tab.
 */
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: IconSource? = null,
) {
    if (isMiuixStyle()) {
        MiuixFilterChip(
            selected = selected,
            label = label,
            onClick = onClick,
            modifier = modifier,
            leadingIcon = leadingIcon,
        )
        return
    }
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "filterChipContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "filterChipContent"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(40.dp)
            .semantics {
                role = Role.Tab
                this.selected = selected
            },
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (leadingIcon != null) {
                AppIcon(
                    icon = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = contentColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Immutable
data class ExpressiveNavItem(
    val label: String,
    val icon: IconSource,
    val selectedIcon: IconSource = icon
)

/**
 * Material 3 Expressive floating capsule navigation bar with jelly-like spring animations.
 *
 * The active tonal pill uses staggered leading and trailing edge springs so it stretches while
 * travelling between destinations and settles with a gentle squash-and-bounce. All animated
 * transforms are read inside draw or [graphicsLayer] lambda modifiers to avoid recompositions.
 */
@Composable
fun ExpressiveNavigationBar(
    items: List<ExpressiveNavItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (isMiuixStyle()) {
        MiuixNavigationBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelected = onSelected,
            modifier = modifier,
        )
        return
    }
    if (items.isEmpty()) return
    val reduceMotion = LocalReduceMotion.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val pillColor = MaterialTheme.colorScheme.tertiaryContainer

    // Normalized edge positions in tab-index units (e.g. tab 1 spans [1f, 2f]).
    val startEdge = remember { Animatable(safeIndex.toFloat()) }
    val endEdge = remember { Animatable(safeIndex + 1f) }
    val pillSquash = remember { Animatable(0f) }
    var previousIndex by remember { mutableIntStateOf(safeIndex) }

    LaunchedEffect(safeIndex, reduceMotion) {
        val targetStart = safeIndex.toFloat()
        val targetEnd = safeIndex + 1f
        if (reduceMotion) {
            startEdge.snapTo(targetStart)
            endEdge.snapTo(targetEnd)
            pillSquash.snapTo(0f)
            previousIndex = safeIndex
            return@LaunchedEffect
        }
        val movingForward = safeIndex >= previousIndex
        val distance = abs(safeIndex - previousIndex).coerceAtLeast(1)
        previousIndex = safeIndex

        launch {
            startEdge.animateTo(
                targetValue = targetStart,
                animationSpec = if (movingForward) {
                    ExpressiveMotion.jellySpatial()
                } else {
                    ExpressiveMotion.bouncySpatial()
                },
            )
        }
        launch {
            endEdge.animateTo(
                targetValue = targetEnd,
                animationSpec = if (movingForward) {
                    ExpressiveMotion.bouncySpatial()
                } else {
                    ExpressiveMotion.jellySpatial()
                },
            )
        }
        launch {
            pillSquash.snapTo((0.06f * distance).coerceAtMost(0.14f))
            pillSquash.animateTo(
                targetValue = 0f,
                animationSpec = ExpressiveMotion.jellySpatial(),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val darkTheme = rememberAppIsDarkTheme()
        val barContainerColor = if (darkTheme) {
            warmTonalSurface(MaterialTheme.colorScheme.surfaceContainerHighest, amount = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.navBar,
            color = barContainerColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val itemCount = items.size.toFloat()

                // Active jelly pill drawn directly inside drawBehind so spring frames never
                // trigger recomposition or relayout of the navigation destinations.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .drawBehind {
                            val slotWidth = size.width / itemCount
                            val leftPx = (startEdge.value * slotWidth).coerceIn(0f, size.width)
                            val rightPx = (endEdge.value * slotWidth).coerceIn(leftPx, size.width)
                            val rawWidth = (rightPx - leftPx).coerceAtLeast(slotWidth * 0.5f)
                            val squash = pillSquash.value
                            val heightScale = (1f - squash).coerceIn(0.84f, 1.08f)
                            val drawnHeight = size.height * heightScale
                            val topPx = (size.height - drawnHeight) / 2f
                            drawRoundRect(
                                color = pillColor,
                                topLeft = Offset(leftPx, topPx),
                                size = Size(rawWidth, drawnHeight),
                                cornerRadius = CornerRadius(drawnHeight / 2f, drawnHeight / 2f),
                            )
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == safeIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()

                        val pressScaleX = animateFloatAsState(
                            targetValue = if (pressed && !reduceMotion) 1.07f else 1f,
                            animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
                            label = "navItemPressScaleX",
                        )
                        val pressScaleY = animateFloatAsState(
                            targetValue = if (pressed && !reduceMotion) 0.90f else 1f,
                            animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
                            label = "navItemPressScaleY",
                        )
                        val iconBounce = remember { Animatable(if (isSelected) 1f else 0.94f) }
                        val iconLiftPx = remember { Animatable(0f) }

                        LaunchedEffect(isSelected, reduceMotion) {
                            if (reduceMotion) {
                                iconBounce.snapTo(1f)
                                iconLiftPx.snapTo(0f)
                                return@LaunchedEffect
                            }
                            if (isSelected) {
                                launch {
                                    iconBounce.snapTo(0.82f)
                                    iconBounce.animateTo(
                                        targetValue = 1.06f,
                                        animationSpec = ExpressiveMotion.jellySpatial(),
                                    )
                                }
                                launch {
                                    iconLiftPx.snapTo(5f)
                                    iconLiftPx.animateTo(
                                        targetValue = -1.5f,
                                        animationSpec = ExpressiveMotion.jellySpatial(),
                                    )
                                }
                            } else {
                                launch {
                                    iconBounce.animateTo(
                                        targetValue = 0.94f,
                                        animationSpec = ExpressiveMotion.fastSpatial(),
                                    )
                                }
                                launch {
                                    iconLiftPx.animateTo(
                                        targetValue = 0f,
                                        animationSpec = ExpressiveMotion.fastSpatial(),
                                    )
                                }
                            }
                        }

                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                            label = "navigationContent"
                        )
                        val labelScale = animateFloatAsState(
                            targetValue = if (isSelected && !reduceMotion) 1.04f else 1f,
                            animationSpec = if (reduceMotion) snap() else ExpressiveMotion.bouncySpatial(),
                            label = "navLabelScale",
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = pressScaleX.value
                                    scaleY = pressScaleY.value
                                }
                                .clip(ExpressiveShapes.pill)
                                .selectable(
                                    selected = isSelected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelected(index) }
                                )
                        ) {
                            AppIcon(
                                icon = if (isSelected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        val s = iconBounce.value
                                        scaleX = s
                                        scaleY = s
                                        translationY = iconLiftPx.value
                                    },
                                tint = contentColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    val ls = labelScale.value
                                    scaleX = ls
                                    scaleY = ls
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    if (isMiuixStyle()) {
        MiuixSectionHeader(
            title = title,
            modifier = modifier,
            actionLabel = actionLabel,
            onActionClick = onActionClick,
        )
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        if (actionLabel != null && onActionClick != null) {
            ExpressiveButton(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * M3 Expressive button with press scale and shape morphing.
 */
@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    defaultRadius: androidx.compose.ui.unit.Dp = 20.dp,
    pressedRadius: androidx.compose.ui.unit.Dp = 12.dp,
    shape: androidx.compose.ui.graphics.Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isMiuixStyle()) {
        MiuixButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            contentPadding = contentPadding,
            defaultRadius = defaultRadius,
            pressedRadius = pressedRadius,
            shape = shape,
            content = content,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.96f),
        enabled = enabled,
        shape = shape ?: expressiveButtonShape(interactionSource, defaultRadius, pressedRadius),
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun ExpressiveTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    shape: androidx.compose.ui.graphics.Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isMiuixStyle()) {
        MiuixTextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            colors = colors,
            shape = shape,
            content = content,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.96f),
        enabled = enabled,
        shape = shape ?: expressiveButtonShape(interactionSource, 16.dp, 10.dp),
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun ExpressiveOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    shape: androidx.compose.ui.graphics.Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isMiuixStyle()) {
        MiuixOutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            colors = colors,
            border = border,
            shape = shape,
            content = content,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.96f),
        enabled = enabled,
        shape = shape ?: expressiveButtonShape(interactionSource, 20.dp, 12.dp),
        colors = colors,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: androidx.compose.material3.IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    if (isMiuixStyle()) {
        MiuixIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            content = content,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.92f),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun ExpressiveFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = FloatingActionButtonDefaults.containerColor,
    contentColor: androidx.compose.ui.graphics.Color = contentColorFor(containerColor),
    elevation: androidx.compose.material3.FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(),
    content: @Composable () -> Unit,
) {
    if (isMiuixStyle()) {
        MiuixFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = elevation,
            content = content,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.94f),
        shape = expressiveButtonShape(interactionSource, 16.dp, 10.dp),
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = elevation,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * Soft circular tonal action used for the trailing call affordance in list rows.
 */
@Composable
fun ExpressiveCallAction(
    icon: IconSource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color =
        MaterialTheme.colorScheme.primaryContainer,
    contentColor: androidx.compose.ui.graphics.Color =
        MaterialTheme.colorScheme.onPrimaryContainer
) {
    if (isMiuixStyle()) {
        MiuixCallAction(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            containerColor = containerColor,
            contentColor = contentColor,
        )
        return
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = contentColor
            )
        }
    }
}
