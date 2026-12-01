package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.feature.inCall.R
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun IncomingCallControls(
    onHangup: () -> Unit,
    onAnswer: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val quickResponses = remember { SharedPreferenceHelper.getQuickResponses(context) }
    var showQuickResponses by remember { mutableStateOf(false) }
    var showCustomMessage by remember { mutableStateOf(false) }
    var customMessage by remember { mutableStateOf("") }
    val answerDescription = stringResource(R.string.action_answer)
    val declineDescription = stringResource(R.string.action_decline)
    val slideHint = stringResource(R.string.slide_to_answer_hint)
    val slideAction = stringResource(R.string.slide_to_answer_action)
    val icons = LocalAppIcons.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 28.dp, top = 12.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Surface(
            onClick = { showQuickResponses = true },
            shape = ExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
            ) {
                AppIcon(
                    icons.message,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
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
            slideHint = slideHint,
            slideAction = slideAction,
        )
    }

    if (showQuickResponses) {
        ModalBottomSheet(onDismissRequest = { showQuickResponses = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                quickResponses.forEach { response ->
                    TextButton(
                        onClick = {
                            showQuickResponses = false
                            onMessage(response)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(response, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
                    }
                }
                TextButton(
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
        AlertDialog(
            onDismissRequest = { showCustomMessage = false },
            title = { Text(stringResource(R.string.reply_with_message)) },
            text = { TextField(value = customMessage, onValueChange = { customMessage = it }) },
            confirmButton = {
                TextButton(
                    enabled = customMessage.isNotBlank(),
                    onClick = {
                        showCustomMessage = false
                        onMessage(customMessage)
                    }
                ) { Text(stringResource(R.string.action_send)) }
            },
            dismissButton = { TextButton(onClick = { showCustomMessage = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun SlideToAnswerTrack(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    answerDescription: String,
    declineDescription: String,
    slideHint: String,
    slideAction: String,
) {
    val icons = LocalAppIcons.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current

    val trackColor = Color(0xFFDDE1EC)
    val labelColor = Color(0xFF1C1B1F)
    val answerGreen = Color(0xFF1E8E3E)
    val declineRed = MaterialTheme.colorScheme.error

    val trackHeight = 76.dp
    val thumbSize = 60.dp
    val horizontalPadding = 8.dp

    val offsetX = remember { Animatable(0f) }
    var settled by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbSizePx = with(density) { thumbSize.toPx() }
        val paddingPx = with(density) { horizontalPadding.toPx() }
        val maxOffset = ((trackWidthPx - thumbSizePx) / 2f - paddingPx).coerceAtLeast(1f)

        val progress = (offsetX.value / maxOffset).coerceIn(-1f, 1f)
        val rightProgress = progress.coerceAtLeast(0f)
        val leftProgress = abs(progress.coerceAtMost(0f))

        val blendedTrackColor = when {
            progress > 0f -> lerp(trackColor, Color(0xFFD7E8D8), rightProgress * 0.55f)
            progress < 0f -> lerp(trackColor, Color(0xFFF0D6D8), leftProgress * 0.55f)
            else -> trackColor
        }

        val answerAlpha = (0.55f + rightProgress * 0.45f - leftProgress * 0.35f).coerceIn(0.25f, 1f)
        val declineAlpha = (0.55f + leftProgress * 0.45f - rightProgress * 0.35f).coerceIn(0.25f, 1f)

        fun settle(target: Float, action: (() -> Unit)? = null) {
            if (settled) return
            if (action != null) {
                settled = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                action()
            }
            scope.launch {
                if (reduceMotion) {
                    offsetX.snapTo(target)
                } else {
                    offsetX.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                if (action == null) settled = false
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = blendedTrackColor,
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = lerp(labelColor, declineRed, leftProgress * 0.35f),
                        modifier = Modifier
                            .weight(1f)
                            .alpha(declineAlpha),
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(thumbSize))
                    Text(
                        text = answerDescription,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = lerp(labelColor, answerGreen, rightProgress * 0.35f),
                        modifier = Modifier
                            .weight(1f)
                            .alpha(answerAlpha),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                            .size(thumbSize)
                            .semantics {
                                contentDescription = "$answerDescription. $slideHint"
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
                                onDragStopped = {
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
                                icon = icons.phone,
                                contentDescription = null,
                                tint = answerGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
