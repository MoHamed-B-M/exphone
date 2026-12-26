package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors as MiuixButtonColorsType
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixButtonColors(
    colors: ButtonColors,
): MiuixButtonColorsType = MiuixButtonDefaults.buttonColors(
    color = colors.containerColor,
    contentColor = colors.contentColor,
    disabledColor = colors.disabledContainerColor,
    disabledContentColor = colors.disabledContentColor,
)

@Composable
internal fun MiuixSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: IconSource? = null,
    onLeadingClick: (() -> Unit)? = null,
    leadingContentDescription: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = onQueryChange,
            expanded = false,
            onExpandedChange = {},
            modifier = Modifier.weight(1f),
            label = placeholder,
            leadingIcon = leadingIcon?.let { icon ->
                {
                    if (onLeadingClick != null) {
                        IconButton(onClick = onLeadingClick) {
                            AppIcon(icon, contentDescription = leadingContentDescription)
                        }
                    } else {
                        AppIcon(
                            icon = icon,
                            contentDescription = leadingContentDescription,
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            },
        )
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
internal fun MiuixFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: IconSource? = null,
) {
    val palette = MiuixTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        minWidth = 0.dp,
        minHeight = 40.dp,
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = MiuixButtonDefaults.buttonColors(
            color = if (selected) palette.secondaryVariant else palette.secondaryContainer,
            contentColor = if (selected) palette.onSecondaryVariant else palette.onSecondaryContainer,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                AppIcon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(text = label)
        }
    }
}

@Composable
internal fun MiuixNavigationBar(
    items: List<ExpressiveNavItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    FloatingNavigationBar(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                FloatingNavigationBarItem(
                    selected = selected,
                    onClick = { onSelected(index) },
                    icon = (if (selected) item.selectedIcon else item.icon)
                        .asImageVectorOrNull() ?: Icons.Filled.Circle,
                    label = item.label,
                )
            }
        }
    }
}

@Composable
internal fun MiuixSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
            top.yukonga.miuix.kmp.basic.TextButton(
                text = actionLabel,
                onClick = onActionClick,
            )
        }
    }
}

@Composable
internal fun MiuixButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    defaultRadius: Dp = 20.dp,
    pressedRadius: Dp = 12.dp,
    shape: Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = defaultRadius,
        insideMargin = contentPadding,
        colors = MiuixButtonColors(colors),
        content = content,
    )
}

@Composable
internal fun MiuixTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    shape: Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        insideMargin = contentPadding,
        colors = MiuixButtonDefaults.buttonColors(
            color = Color.Transparent,
            contentColor = colors.contentColor,
            disabledColor = Color.Transparent,
            disabledContentColor = colors.disabledContentColor,
        ),
        content = content,
    )
}

@Composable
internal fun MiuixOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    shape: Shape? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val outlineColor = border?.brush
    Button(
        onClick = onClick,
        modifier = modifier
            .then(
                if (outlineColor != null) {
                    Modifier.border(1.dp, outlineColor, RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            ),
        enabled = enabled,
        cornerRadius = 20.dp,
        insideMargin = contentPadding,
        colors = MiuixButtonDefaults.buttonColors(
            color = Color.Transparent,
            contentColor = colors.contentColor,
            disabledColor = Color.Transparent,
            disabledContentColor = colors.disabledContentColor,
        ),
        content = content,
    )
}

@Composable
internal fun MiuixIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

@Composable
internal fun MiuixFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = LocalContentColor.current,
    elevation: androidx.compose.material3.FloatingActionButtonElevation =
        FloatingActionButtonDefaults.elevation(),
    content: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        cornerRadius = 28.dp,
        minWidth = 56.dp,
        minHeight = 56.dp,
        insideMargin = PaddingValues(0.dp),
        colors = MiuixButtonDefaults.buttonColors(
            color = containerColor,
            contentColor = contentColor,
        ),
    ) {
        content()
    }
}

@Composable
internal fun MiuixCallAction(
    icon: IconSource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.secondaryVariant,
    contentColor: Color = MiuixTheme.colorScheme.onSecondaryVariant,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        cornerRadius = 28.dp,
        minWidth = 60.dp,
        minHeight = 60.dp,
        insideMargin = PaddingValues(0.dp),
        colors = MiuixButtonDefaults.buttonColors(
            color = containerColor,
            contentColor = contentColor,
        ),
    ) {
        AppIcon(icon = icon, contentDescription = contentDescription, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun MiuixDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, color = MiuixTheme.colorScheme.dividerLine)
}
