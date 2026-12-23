package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.CallAnswerGreen
import dev.alenajam.opendialer.core.common.ui.CallDeclineRed
import dev.alenajam.opendialer.core.common.ui.CallHangupRed
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.feature.inCall.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun IncomingCallControls(
    onHangup: () -> Unit,
    onAnswer: () -> Unit,
    onMessage: (String) -> Unit,
    buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    useLightForeground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val quickResponses = remember { SharedPreferenceHelper.getQuickResponses(context) }
    var showQuickResponses by remember { mutableStateOf(false) }
    var showCustomMessage by remember { mutableStateOf(false) }
    val customMessageState = rememberTextFieldState()
    val answerDescription = stringResource(R.string.action_answer)
    val declineDescription = stringResource(R.string.action_decline)
    val slideHint = stringResource(R.string.slide_to_answer_hint)
    val slideAction = stringResource(R.string.slide_to_answer_action)
    val slideDescription = stringResource(R.string.slide_answer_description, answerDescription, slideHint)
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val messageInteraction = remember { MutableInteractionSource() }
    val messagePressed by messageInteraction.collectIsPressedAsState()
    val messageVerticalPadding = (buttonSize.pillButtonHeight - 36.dp) * 0.5f
    val messageContainerColor = if (useLightForeground) Color.Black.copy(alpha = 0.28f) else colors.surfaceContainerHigh
    val messageContentColor by animateColorAsState(
        targetValue = when {
            messagePressed && useLightForeground -> Color.White
            messagePressed -> colors.primary
            useLightForeground -> Color.White
            else -> colors.onSurface
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "messagePillContent",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 88.dp, top = 12.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Surface(
            onClick = { showQuickResponses = true },
            shape = ExpressiveShapes.pill,
            color = messageContainerColor,
            contentColor = messageContentColor,
            interactionSource = messageInteraction,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.expressivePressScale(
                interactionSource = messageInteraction,
                pressedScale = 0.96f,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = messageVerticalPadding)
            ) {
                AppIcon(
                    icon = icons.message,
                    contentDescription = null,
                    modifier = Modifier.size(buttonSize.iconSize * 0.79f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(stringResource(R.string.action_message), style = MaterialTheme.typography.titleMedium)
            }
        }

        SlideToAnswerTrack(
            onAnswer = onAnswer,
            onDecline = onHangup,
            answerDescription = answerDescription,
            declineDescription = declineDescription,
            slideDescription = slideDescription,
            slideAction = slideAction,
            buttonSize = buttonSize,
            useLightForeground = useLightForeground,
        )
    }

    if (showQuickResponses) {
        ModalBottomSheet(onDismissRequest = { showQuickResponses = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                quickResponses.forEach { response ->
                    ExpressiveTextButton(
                        onClick = {
                            showQuickResponses = false
                            onMessage(response)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(response, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
                    }
                }
                ExpressiveTextButton(
                    onClick = {
                        showQuickResponses = false
                        showCustomMessage = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.write_your_own), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
                }
            }
        }
    }

    if (showCustomMessage) {
        val messageText = customMessageState.text.toString()
        AlertDialog(
            onDismissRequest = { showCustomMessage = false },
            title = { Text(stringResource(R.string.reply_with_message)) },
            text = { TextField(state = customMessageState) },
            confirmButton = {
                ExpressiveTextButton(
                    enabled = messageText.isNotBlank(),
                    onClick = {
                        showCustomMessage = false
                        customMessageState.clearText()
                        onMessage(messageText)
                    }
                ) { Text(stringResource(R.string.action_send)) }
            },
            dismissButton = { ExpressiveTextButton(onClick = { showCustomMessage = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun SlideToAnswerTrack(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    answerDescription: String,
    declineDescription: String,
    slideDescription: String,
    slideAction: String,
    buttonSize: InCallButtonSize,
    useLightForeground: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    val trackColor = if (useLightForeground) Color.Black.copy(alpha = 0.28f) else colors.surfaceContainerHigh
    val thumbColor = Color.White

    val trackHeight = buttonSize.pillButtonHeight + 24.dp
    val thumbWidth = trackHeight
    val thumbHeight = buttonSize.pillButtonHeight + 8.dp
    val horizontalPadding = 8.dp

    val offsetX = remember { Animatable(0f) }
    var settled by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val idleNudge = remember { Animatable(0f) }

    LaunchedEffect(isDragging, settled, reduceMotion) {
        if (reduceMotion || isDragging || settled) {
            idleNudge.snapTo(0f)
            return@LaunchedEffect
        }
        while (isActive && !isDragging && !settled) {
            idleNudge.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 700
                    0f at 0
                    5f at 120 using FastOutSlowInEasing
                    -5f at 240 using FastOutSlowInEasing
                    4f at 360 using FastOutSlowInEasing
                    -4f at 480 using FastOutSlowInEasing
                    0f at 700
                }
            )
            delay(2200)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val paddingPx = with(density) { horizontalPadding.toPx() }
        val maxOffset = ((trackWidthPx - thumbWidthPx) / 2f - paddingPx).coerceAtLeast(1f)
        // The tint below only applies to tintable icons, preserving custom icon packs.
        val tintThumbIcon = icons.phoneFilled.tintable

        fun settle(target: Float, action: (() -> Unit)? = null) {
            if (settled) return
            settled = true
            if (action != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                action()
            }
            scope.launch {
                if (reduceMotion) {
                    offsetX.snapTo(target)
                } else {
                    offsetX.animateTo(
                        targetValue = target,
                        animationSpec = ExpressiveMotion.defaultSpatial(),
                    )
                }
                if (action == null) settled = false
            }
        }

        Surface(
            shape = ExpressiveShapes.pill,
            color = trackColor,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = declineDescription,
                        style = MaterialTheme.typography.titleMedium,
                        color = CallDeclineRed,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                // Fade the destination label as the thumb approaches it, keeping
                                // the thumb crisp. Reading the drag state inside the layer block
                                // avoids recomposing the labels on every drag frame.
                                val leftProgress =
                                    (-offsetX.value / maxOffset).coerceIn(0f, 1f)
                                alpha = (1f - leftProgress * 1.15f).coerceIn(0.35f, 1f)
                            },
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(thumbWidth))
                    Text(
                        text = answerDescription,
                        style = MaterialTheme.typography.titleMedium,
                        color = CallAnswerGreen,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val rightProgress =
                                    (offsetX.value / maxOffset).coerceIn(0f, 1f)
                                alpha = (1f - rightProgress * 1.15f).coerceIn(0.35f, 1f)
                            },
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = ExpressiveShapes.pill,
                        color = thumbColor,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .offset {
                                val dragOffset = offsetX.value +
                                    (if (!isDragging && !settled) idleNudge.value else 0f)
                                IntOffset(dragOffset.roundToInt(), 0)
                            }
                            .size(width = thumbWidth, height = thumbHeight)
                            .semantics {
                                contentDescription = slideDescription
                                role = Role.Button
                                customActions = listOf(
                                    CustomAccessibilityAction(slideAction) {
                                        if (!settled) onAnswer()
                                        settled = true
                                        true
                                    },
                                    CustomAccessibilityAction(declineDescription) {
                                        if (!settled) onDecline()
                                        settled = true
                                        true
                                    }
                                )
                            }
                            .draggable(
                                enabled = !settled,
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { delta ->
                                    val newValue = (offsetX.value + delta).coerceIn(-maxOffset, maxOffset)
                                    scope.launch { offsetX.snapTo(newValue) }
                                },
                                onDragStarted = {
                                    isDragging = true
                                    scope.launch {
                                        idleNudge.snapTo(0f)
                                    }
                                },
                                onDragStopped = {
                                    isDragging = false
                                    if (settled) return@draggable
                                    when {
                                        offsetX.value >= maxOffset * 0.7f -> settle(maxOffset, onAnswer)
                                        offsetX.value <= -maxOffset * 0.7f -> settle(-maxOffset, onDecline)
                                        else -> settle(0f, null)
                                    }
                                }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(
                                icon = icons.phoneFilled,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(buttonSize.iconSize * 1.14f)
                                    .graphicsLayer {
                                        // Green at rest, morphing to hang-up red as the thumb
                                        // moves toward decline.
                                        val leftProgress = (-offsetX.value / maxOffset).coerceIn(0f, 1f)
                                        rotationZ = 135f * leftProgress
                                        if (tintThumbIcon) {
                                            colorFilter = ColorFilter.tint(
                                                lerp(CallAnswerGreen, CallHangupRed, leftProgress)
                                            )
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
