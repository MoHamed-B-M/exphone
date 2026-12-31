package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.CommonUtils
import dev.alenajam.opendialer.core.common.ui.CallingCardConfig
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ScallopedAvatar
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.feature.inCall.R

@Composable
fun InCallDetails(
    callerName: String,
    callerNumber: String,
    callerNumberLabel: String,
    status: CallStatus,
    durationMillis: Long,
    callerImageUri: String? = null,
    callingCard: CallingCardConfig? = null,
    isConference: Boolean = false,
    modifier: Modifier = Modifier,
    showCallerImage: Boolean = true,
    useCompactCallerText: Boolean = false,
    useLightForeground: Boolean = false,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val secondaryTextColor = if (useLightForeground) Color.White else colors.onSurfaceVariant
    val nameColor = callingCard?.nameColor()
        ?: if (useLightForeground) Color.White else colors.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        val fallbackName = stringResource(R.string.anonymous)
        val displayName = callerName.ifBlank { callerNumber.ifBlank { fallbackName } }
        val statusText = if (status == CallStatus.ACTIVE) {
            CommonUtils.getDurationTimeString(durationMillis)
        } else {
            getCallStatusLabel(status)
        }

        Text(
            text = stringResource(R.string.call_screen_label),
            style = MaterialTheme.typography.labelLarge,
            color = secondaryTextColor,
        )

        if (statusText.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyLarge,
                color = secondaryTextColor
            )
        }

        if (showCallerImage) {
            Spacer(modifier = Modifier.height(if (useCompactCallerText) 16.dp else 28.dp))

            ScallopedAvatar(
                name = callerName.takeIf { it.isNotBlank() && it != callerNumber },
                photoUri = callerImageUri,
                colorKey = contactAvatarColorKey(callerName, callerNumber),
                avatarIcon = if (isConference) icons.conference else null,
                initialTextStyle = MaterialTheme.typography.displayLarge,
                isActive = status == CallStatus.RINGING ||
                    status == CallStatus.ACTIVE ||
                    status == CallStatus.DIALING ||
                    status == CallStatus.CONNECTING,
                rotateShape = true,
                modifier = Modifier,
            )
        }

        Spacer(modifier = Modifier.height(if (useCompactCallerText) 12.dp else 24.dp))

        Text(
            text = displayName,
            style = callingCard?.nameTextStyle(
                if (useCompactCallerText) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.headlineLarge
                }
            ) ?: if (useCompactCallerText) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.headlineLarge
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = nameColor,
        )

        if (callerName.isNotBlank() && callerNumber.isNotBlank() && callerName != callerNumber) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (callerNumberLabel.isBlank()) {
                    callerNumber
                } else {
                    stringResource(R.string.caller_number_subtitle, callerNumberLabel, callerNumber)
                },
                style = if (useCompactCallerText) {
                    MaterialTheme.typography.bodyMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                color = secondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun getCallStatusLabel(status: CallStatus): String = when (status) {
    CallStatus.RINGING -> stringResource(R.string.call_ringing_title)
    CallStatus.CONNECTING -> stringResource(R.string.call_connecting_title)
    CallStatus.HOLDING -> stringResource(R.string.call_holding_title)
    CallStatus.DIALING -> stringResource(R.string.call_dialing_title)
    CallStatus.DISCONNECTING -> stringResource(R.string.call_disconnecting_title)
    CallStatus.DISCONNECTED -> stringResource(R.string.call_disconnected_title)
    else -> ""
}
