package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.Dialpad
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.feature.inCall.R
import dev.alenajam.opendialer.feature.inCall.service.CallAudioRouteUiState

@Composable
fun InCallControls(
    isMuted: Boolean? = false,
    isSpeaker: Boolean? = false,
    audioRoutes: List<CallAudioRouteUiState> = emptyList(),
    isHolding: Boolean? = false,
    canManageConference: Boolean = false,
    canMerge: Boolean = false,
    canSwap: Boolean = false,
    canHold: Boolean = true,
    showAddCall: Boolean = true,
    canAddCall: Boolean = true,
    controlsEnabled: Boolean = true,
    canHangup: Boolean = true,
    onHangup: () -> Unit,
    onMute: () -> Unit,
    onSpeaker: () -> Unit,
    onAudioRouteSelected: (CallAudioRouteUiState) -> Unit = {},
    onHold: () -> Unit,
    onAddCall: () -> Unit,
    onMerge: () -> Unit = {},
    onSwap: () -> Unit = {},
    onManageConference: () -> Unit = {},
    onDigitPress: (digit: Char) -> Unit,
    onDigitRelease: () -> Unit,
    onExpandedChange: (Boolean) -> Unit = {},
    maxHeight: Dp = Dp.Unspecified,
    buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    useTransparentBackground: Boolean = false,
    useLightForeground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val icons = LocalAppIcons.current
    var openSection = remember { mutableStateOf<OpenSection?>(null) }
    var dialpadInput = remember { mutableStateOf("") }
    var audioRoutesExpanded = remember { mutableStateOf(false) }

    DisposableEffect(onDigitRelease) {
        onDispose(onDigitRelease)
    }

    // Let the caller compact the header while a panel is open so the caller name
    // never gets clipped behind the expanded sheet.
    LaunchedEffect(openSection.value) {
        onExpandedChange(openSection.value != null)
    }
    val hasExternalAudioRoute = audioRoutes.any {
        it.type == android.telecom.CallAudioState.ROUTE_BLUETOOTH ||
            it.type == android.telecom.CallAudioState.ROUTE_WIRED_HEADSET
    }

    fun handleDialpadDigit(digit: Char) {
        dialpadInput.value = dialpadInput.value.plus(digit)
    }

    fun toggleSectionButton(section: OpenSection) {
        if (openSection.value == OpenSection.DIALPAD) onDigitRelease()
        openSection.value = if (openSection.value == section) null else section
    }

    Surface(
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
        color = if (useTransparentBackground) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = ExpressiveShapes.sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .then(
                    if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier
                )
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(32.dp)
                    .height(4.dp)
                    .clip(ExpressiveShapes.pill)
                    .background(
                        if (useLightForeground) {
                            Color.White.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        }
                    )
            )
            AnimatedVisibility(
                visible = openSection.value == OpenSection.ADDITIONAL_ACTIONS,
                enter = expandVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial()
                ) + fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                exit = shrinkVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial()
                ) + fadeOut(animationSpec = ExpressiveMotion.defaultEffects())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.control_more),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ExpressiveIconButton(
                            onClick = { toggleSectionButton(OpenSection.ADDITIONAL_ACTIONS) }
                        ) {
                            AppIcon(
                                icon = icons.close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val moreActions = buildList {
                        if (showAddCall) {
                            add(MoreAction(icons.addCall, stringResource(R.string.action_add_call), onAddCall, enabled = controlsEnabled && canAddCall))
                        }
                        if (canHold) add(MoreAction(icons.pause, stringResource(R.string.action_hold), onHold, isHolding == true, enabled = controlsEnabled))
                        if (canMerge) add(MoreAction(icons.merge, stringResource(R.string.conference_merge), onMerge, enabled = controlsEnabled))
                        if (canSwap) add(MoreAction(icons.swapCalls, stringResource(R.string.conference_swap), onSwap, enabled = controlsEnabled))
                        if (canManageConference) {
                            add(MoreAction(icons.person, stringResource(R.string.conference_manage), onManageConference, enabled = controlsEnabled))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        moreActions.forEachIndexed { index, action ->
                            MoreActionRow(
                                action = action,
                                roundTop = index == 0,
                                roundBottom = index == moreActions.lastIndex,
                                buttonSize = buttonSize,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = openSection.value == OpenSection.DIALPAD,
                enter = expandVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial()
                ) + fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                exit = shrinkVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial()
                ) + fadeOut(animationSpec = ExpressiveMotion.defaultEffects())
            ) {
                Column(
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.control_dialpad),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ExpressiveIconButton(
                            onClick = { toggleSectionButton(OpenSection.DIALPAD) }
                        ) {
                            AppIcon(
                                icon = icons.close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dialpadInput.value,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        ExpressiveIconButton(
                            onClick = { dialpadInput.value = dialpadInput.value.dropLast(1) },
                            enabled = dialpadInput.value.isNotEmpty()
                        ) {
                            AppIcon(
                                icon = icons.backspace,
                                contentDescription = stringResource(R.string.action_delete_digit),
                                tint = if (useLightForeground) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Dialpad(
                        onDigitClick = ::handleDialpadDigit,
                        onDigitPress = onDigitPress,
                        onDigitRelease = onDigitRelease,
                        showVoicemailIcon = false,
                    )
                }
            }

            CallActionGroup(
                isDialpadOpen = openSection.value == OpenSection.DIALPAD,
                isMuted = isMuted == true,
                isSpeakerOn = isSpeaker == true || hasExternalAudioRoute,
                isMoreOpen = openSection.value == OpenSection.ADDITIONAL_ACTIONS,
                enabled = controlsEnabled,
                canEndCall = canHangup,
                buttonSize = buttonSize,
                useLightForeground = useLightForeground,
                onToggleDialpad = { toggleSectionButton(OpenSection.DIALPAD) },
                onToggleMute = onMute,
                onToggleSpeaker = {
                    if (hasExternalAudioRoute) audioRoutesExpanded.value = true else onSpeaker()
                },
                onToggleMore = { toggleSectionButton(OpenSection.ADDITIONAL_ACTIONS) },
                onEndCall = onHangup,
                speakerMenu = {
                    DropdownMenu(
                        expanded = audioRoutesExpanded.value,
                        onDismissRequest = { audioRoutesExpanded.value = false }
                    ) {
                        audioRoutes.forEach { route ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (route.isSelected) {
                                            stringResource(R.string.audio_route_selected, route.label)
                                        } else {
                                            route.label
                                        }
                                    )
                                },
                                onClick = {
                                    audioRoutesExpanded.value = false
                                    onAudioRouteSelected(route)
                                }
                            )
                        }
                    }
                },
                modifier = Modifier.padding(bottom = 16.dp, top = 16.dp),
            )
        }
    }
}

@Composable
private fun MoreActionRow(
    action: MoreAction,
    roundTop: Boolean,
    roundBottom: Boolean,
    buttonSize: InCallButtonSize,
) {
    Surface(
        onClick = action.onClick,
        enabled = action.enabled,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(
            topStart = if (roundTop) 20.dp else 2.dp,
            topEnd = if (roundTop) 20.dp else 2.dp,
            bottomStart = if (roundBottom) 20.dp else 2.dp,
            bottomEnd = if (roundBottom) 20.dp else 2.dp
        ),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Surface(
                color = if (action.isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(buttonSize.circularButtonSize * 0.3125f),
                modifier = Modifier.size(buttonSize.circularButtonSize * 0.75f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppIcon(
                        icon = action.icon,
                        contentDescription = null,
                        modifier = Modifier.size(buttonSize.iconSize * 0.86f),
                        tint = if (action.isActive) {
                            MaterialTheme.colorScheme.onPrimary
                        } else if (action.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = action.label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (action.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
}

private data class MoreAction(
    val icon: IconSource,
    val label: String,
    val onClick: () -> Unit,
    val isActive: Boolean = false,
    val enabled: Boolean = true
)
