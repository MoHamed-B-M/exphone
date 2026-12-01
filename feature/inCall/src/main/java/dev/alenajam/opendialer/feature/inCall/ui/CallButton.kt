package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.feature.inCall.R

@Composable
internal fun CallButton(
    icon: IconSource,
    label: String,
    isActive: Boolean? = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val checked = isActive == true
    val stateDescription = stringResource(
        if (checked) R.string.control_state_on else R.string.control_state_off
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        FilledIconToggleButton(
            checked = checked,
            onCheckedChange = { onClick() },
            enabled = enabled,
            modifier = Modifier
                .size(64.dp)
                .semantics { this.stateDescription = stateDescription },
        ) {
            AppIcon(
                icon = icon,
                contentDescription = label,
                modifier = Modifier.size(26.dp),
            )
        }

        Text(
            text = label,
            modifier = Modifier.width(76.dp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
    }
}
