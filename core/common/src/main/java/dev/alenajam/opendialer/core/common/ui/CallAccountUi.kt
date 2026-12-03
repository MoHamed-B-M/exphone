package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R
import dev.alenajam.opendialer.core.common.telecom.CallAccount

/** User-facing name for a SIM account, falling back to its slot or a generic label. */
@Composable
fun simAccountLabel(account: CallAccount): String {
    account.label.takeIf { it.isNotBlank() }?.let { return it }
    account.simSlot?.let { return stringResource(R.string.sim_slot, it) }
    return stringResource(R.string.sim_card)
}

/**
 * Compact SIM indicator for a call-log row. It stays inline with the call metadata so the row
 * keeps its zero-elevation, borderless surface.
 */
@Composable
fun SimBadge(
    account: CallAccount,
    modifier: Modifier = Modifier,
) {
    val label = simAccountLabel(account)
    val description = stringResource(R.string.sim_badge_description, label)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        AppIcon(
            icon = LocalAppIcons.current.sim,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
