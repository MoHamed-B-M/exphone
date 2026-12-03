package dev.alenajam.opendialer.feature.calls

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.CommonUtils
import dev.alenajam.opendialer.core.common.telecom.PostCallSummary
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ContactAvatar
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ScallopedCircleShape
import dev.alenajam.opendialer.core.common.ui.SimBadge
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey

/** Dismissible Material 3 Expressive card that summarizes the call that just ended. */
@Composable
fun PostCallSummaryCard(
    summary: PostCallSummary,
    isBlocked: Boolean,
    isSpam: Boolean,
    onDismiss: () -> Unit,
    onCallBack: () -> Unit,
    onMessage: () -> Unit,
    onAddContact: () -> Unit,
    onBlock: () -> Unit,
    onSpam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icons = LocalAppIcons.current
    val number = summary.number
    val title = summary.name
        ?: number
        ?: stringResource(R.string.post_call_unknown_caller)
    val duration = CommonUtils.getDurationTimeString(summary.durationMillis)
    val status = when {
        summary.isMissed -> stringResource(R.string.post_call_missed)
        summary.durationMillis > 0L -> stringResource(R.string.post_call_ended_duration, duration)
        else -> stringResource(R.string.post_call_ended)
    }
    val statusColor = if (summary.isMissed) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusIcon = when {
        summary.isMissed -> icons.callMissed
        summary.isIncoming -> icons.callReceived
        else -> icons.callMade
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ContactAvatar(
                    name = summary.name,
                    photoUri = summary.photoUri,
                    colorKey = contactAvatarColorKey(summary.name, summary.number),
                    shape = ScallopedCircleShape(lobes = 16, amplitude = 0.05f),
                    modifier = Modifier.size(52.dp),
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(
                            icon = statusIcon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = statusColor,
                        )
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        summary.account?.let { account ->
                            Spacer(modifier = Modifier.width(2.dp))
                            SimBadge(account = account)
                        }
                    }
                    if (summary.name != null && number != null) {
                        Text(
                            text = number,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                ExpressiveIconButton(onClick = onDismiss) {
                    AppIcon(
                        icon = icons.close,
                        contentDescription = stringResource(R.string.post_call_dismiss),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (number != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryActionChip(
                        icon = icons.phone,
                        label = stringResource(R.string.post_call_call_back),
                        onClick = onCallBack,
                        emphasized = true,
                    )
                    SummaryActionChip(
                        icon = icons.message,
                        label = stringResource(R.string.post_call_message),
                        onClick = onMessage,
                    )
                    if (!summary.isContactSaved) {
                        SummaryActionChip(
                            icon = icons.personAdd,
                            label = stringResource(R.string.post_call_add_contact),
                            onClick = onAddContact,
                        )
                    }
                    SummaryActionChip(
                        icon = icons.block,
                        label = stringResource(
                            if (isBlocked) R.string.post_call_unblock else R.string.post_call_block
                        ),
                        onClick = onBlock,
                    )
                    SummaryActionChip(
                        icon = icons.spam,
                        label = stringResource(
                            if (isSpam) R.string.post_call_not_spam else R.string.post_call_spam
                        ),
                        onClick = onSpam,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryActionChip(
    icon: IconSource,
    label: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = ExpressiveShapes.pill,
        color = if (emphasized) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (emphasized) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
