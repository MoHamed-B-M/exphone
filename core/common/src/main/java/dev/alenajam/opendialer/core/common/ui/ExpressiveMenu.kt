package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * One row of an [ExpressivePopupMenu].
 *
 * A row can either represent a selectable view (`selected = true` draws the tinted pill and
 * trailing checkmark) or a plain action such as Settings.
 */
@Immutable
data class ExpressiveMenuOption(
    val label: String,
    val icon: IconSource? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Rounded, elevated Material 3 Expressive popup menu.
 *
 * Selectable options are grouped at the top with a pill highlight and checkmark for the active
 * one; action options follow after a divider. The menu grows from its anchor with the standard
 * Material scale/fade transition and dismisses on outside tap or after a row is chosen.
 */
@Composable
fun ExpressivePopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    selectedOptions: List<ExpressiveMenuOption> = emptyList(),
    actionOptions: List<ExpressiveMenuOption> = emptyList(),
) {
    val icons = LocalAppIcons.current
    val rowShape = RoundedCornerShape(20.dp)

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 224.dp),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        selectedOptions.forEach { option ->
            ExpressiveMenuRow(
                option = option,
                showCheckmark = true,
                rowShape = rowShape,
                icon = icons.check,
                onDismissRequest = onDismissRequest,
            )
        }
        if (selectedOptions.isNotEmpty() && actionOptions.isNotEmpty()) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        actionOptions.forEach { option ->
            ExpressiveMenuRow(
                option = option,
                showCheckmark = false,
                rowShape = rowShape,
                icon = icons.check,
                onDismissRequest = onDismissRequest,
            )
        }
    }
}

@Composable
private fun ExpressiveMenuRow(
    option: ExpressiveMenuOption,
    showCheckmark: Boolean,
    rowShape: RoundedCornerShape,
    icon: IconSource,
    onDismissRequest: () -> Unit,
) {
    val selected = option.selected
    val rowModifier = Modifier
        .padding(horizontal = 8.dp, vertical = 2.dp)
        .clip(rowShape)
        .then(
            if (selected) {
                Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
            } else {
                Modifier
            }
        )

    DropdownMenuItem(
        text = {
            Text(
                text = option.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        },
        onClick = {
            onDismissRequest()
            option.onClick()
        },
        modifier = rowModifier,
        leadingIcon = option.icon?.let { source ->
            {
                AppIcon(
                    icon = source,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        trailingIcon = if (showCheckmark && selected) {
            {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            null
        },
        colors = MenuDefaults.itemColors(
            textColor = MaterialTheme.colorScheme.onSurface,
            leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            trailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}
