package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppTheme
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.expressiveButtonShape
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.feature.inCall.R

@Composable
internal fun CallActionGroup(
    isDialpadOpen: Boolean,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isMoreOpen: Boolean,
    onToggleDialpad: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleMore: () -> Unit,
    onEndCall: () -> Unit,
    enabled: Boolean = true,
    canEndCall: Boolean = true,
    buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    useLightForeground: Boolean = false,
    speakerMenu: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val icons = LocalAppIcons.current
    val endCallDescription = stringResource(R.string.action_end_call)
    val endCallInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(buttonSize.groupSpacing),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            CallButton(
                icon = icons.dialpad,
                activeIcon = icons.dialpadActive,
                label = stringResource(R.string.control_dialpad),
                isActive = isDialpadOpen,
                enabled = enabled,
                onClick = onToggleDialpad,
                buttonSize = buttonSize,
                useLightForeground = useLightForeground,
                modifier = Modifier.weight(1f),
            )
            CallButton(
                icon = icons.mute,
                activeIcon = icons.muteActive,
                label = stringResource(R.string.control_mute),
                isActive = isMuted,
                enabled = enabled,
                onClick = onToggleMute,
                buttonSize = buttonSize,
                useLightForeground = useLightForeground,
                modifier = Modifier.weight(1f),
            )
            Box(modifier = Modifier.weight(1f)) {
                CallButton(
                    icon = icons.speaker,
                    activeIcon = icons.speakerActive,
                    label = stringResource(R.string.control_phone),
                    iconDescription = stringResource(R.string.control_speaker),
                    isActive = isSpeakerOn,
                    enabled = enabled,
                    onClick = onToggleSpeaker,
                    buttonSize = buttonSize,
                    useLightForeground = useLightForeground,
                    modifier = Modifier.fillMaxWidth(),
                )
                speakerMenu()
            }
            CallButton(
                icon = icons.more,
                activeIcon = icons.moreActive,
                label = stringResource(R.string.control_more),
                isActive = isMoreOpen,
                enabled = enabled,
                onClick = onToggleMore,
                buttonSize = buttonSize,
                useLightForeground = useLightForeground,
                modifier = Modifier.weight(1f),
            )
        }

        Surface(
            onClick = onEndCall,
            enabled = canEndCall,
            interactionSource = endCallInteractionSource,
            color = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            shape = expressiveButtonShape(
                interactionSource = endCallInteractionSource,
                defaultRadius = buttonSize.pillButtonHeight * 0.5f,
                pressedRadius = buttonSize.pillButtonHeight * 0.3125f,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonSize.pillButtonHeight)
                .expressivePressScale(endCallInteractionSource, pressedScale = 0.98f)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = endCallDescription
                }
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIcon(
                    icon = icons.hangup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(buttonSize.iconSize),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = endCallDescription,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onError,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CallActionGroupStatesPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.control_state_off),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CallActionGroup(
                    isDialpadOpen = false,
                    isMuted = false,
                    isSpeakerOn = false,
                    isMoreOpen = false,
                    onToggleDialpad = {},
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onToggleMore = {},
                    onEndCall = {},
                )
                Text(
                    text = stringResource(R.string.control_state_on),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CallActionGroup(
                    isDialpadOpen = true,
                    isMuted = true,
                    isSpeakerOn = true,
                    isMoreOpen = true,
                    onToggleDialpad = {},
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onToggleMore = {},
                    onEndCall = {},
                )
            }
        }
    }
}
