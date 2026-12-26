package dev.alenajam.opendialer.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.alenajam.opendialer.core.common.ui.AppCard
import dev.alenajam.opendialer.core.common.ui.AppHorizontalDivider
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppSwitch
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.core.common.ui.isMiuixStyle
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Semantic tonal palette role for a settings row's leading icon badge. */
@Immutable
enum class SettingsBadgeTone {
    PRIMARY,
    SECONDARY,
    TERTIARY,
}

/** One tappable destination inside a settings group. */
@Immutable
data class SettingsListItem(
    val title: String,
    val description: String?,
    val icon: IconSource,
    val badgeTone: SettingsBadgeTone = SettingsBadgeTone.SECONDARY,
    val key: String = title,
    val onClick: () -> Unit,
)

/** One switch toggle row inside a settings group. */
@Immutable
data class SettingsToggleItem(
    val title: String,
    val description: String?,
    val icon: IconSource,
    val checked: Boolean,
    val badgeTone: SettingsBadgeTone = SettingsBadgeTone.SECONDARY,
    val key: String = title,
    val onCheckedChange: (Boolean) -> Unit,
)

/** A named group of settings rendered as one rounded, borderless segmented card. */
@Immutable
data class SettingsCategory(
    val title: String,
    val items: List<SettingsListItem>,
    val toggles: List<SettingsToggleItem> = emptyList(),
    val key: String = title,
)

/**
 * Section header plus a unified rounded card containing [category]'s rows.
 *
 * Rows are separated by hairline dividers with zero drop shadows or harsh outlines so the group
 * reads as one expressive Material You surface.
 */
@Composable
fun SettingsCategoryCard(
    category: SettingsCategory,
    modifier: Modifier = Modifier,
) {
    val totalRows = category.items.size + category.toggles.size
    if (totalRows == 0) return

    if (isMiuixStyle()) {
        Column(modifier = modifier.fillMaxWidth()) {
            MiuixCategoryHeader(title = category.title)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                category.items.forEach { item ->
                    ArrowPreference(
                        title = item.title,
                        summary = item.description,
                        startAction = { SettingsIconBadge(item.icon, item.badgeTone) },
                        onClick = item.onClick,
                    )
                }
                category.toggles.forEach { toggle ->
                    SwitchPreference(
                        title = toggle.title,
                        summary = toggle.description,
                        checked = toggle.checked,
                        onCheckedChange = toggle.onCheckedChange,
                        startAction = { SettingsIconBadge(toggle.icon, toggle.badgeTone) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsCategoryHeader(title = category.title)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column {
                category.items.forEachIndexed { index, item ->
                    SettingsRow(item = item)
                    if (index != category.items.lastIndex || category.toggles.isNotEmpty()) {
                        SettingsRowDivider()
                    }
                }
                category.toggles.forEachIndexed { index, toggle ->
                    SettingsToggleRow(item = toggle)
                    if (index != category.toggles.lastIndex) {
                        SettingsRowDivider()
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
    )
}

@Composable
private fun MiuixCategoryHeader(title: String) {
    top.yukonga.miuix.kmp.basic.Text(
        text = title,
        style = MiuixTheme.textStyles.title2,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
    )
}

@Composable
private fun SettingsIconBadge(icon: IconSource, tone: SettingsBadgeTone) {
    val (containerColor, contentColor) = tone.badgeColors()
    SettingsIconBadge(icon = icon, containerColor = containerColor, contentColor = contentColor)
}

@Composable
private fun SettingsRowDivider() {
    AppHorizontalDivider(
        modifier = Modifier.padding(start = 76.dp, end = 20.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

@Composable
private fun SettingsRow(item: SettingsListItem) {
    val icons = LocalAppIcons.current
    val interactionSource = remember { MutableInteractionSource() }
    val (containerColor, contentColor) = item.badgeTone.badgeColors()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = item.onClick,
            )
            .expressivePressScale(interactionSource = interactionSource, pressedScale = 0.985f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsIconBadge(
            icon = item.icon,
            containerColor = containerColor,
            contentColor = contentColor,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            item.description?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AppIcon(
            icon = icons.chevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun SettingsToggleRow(item: SettingsToggleItem) {
    val interactionSource = remember { MutableInteractionSource() }
    val (containerColor, contentColor) = item.badgeTone.badgeColors()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .toggleable(
                value = item.checked,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onValueChange = item.onCheckedChange,
            )
            .expressivePressScale(interactionSource = interactionSource, pressedScale = 0.985f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsIconBadge(
            icon = item.icon,
            containerColor = containerColor,
            contentColor = contentColor,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            item.description?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AppSwitch(
            checked = item.checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: IconSource,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            icon = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = contentColor,
        )
    }
}

@Composable
private fun SettingsBadgeTone.badgeColors(): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    return when (this) {
        SettingsBadgeTone.PRIMARY -> colors.primaryContainer to colors.onPrimaryContainer
        SettingsBadgeTone.SECONDARY -> colors.secondaryContainer to colors.onSecondaryContainer
        SettingsBadgeTone.TERTIARY -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
}
