package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.LocalCustomColorsScheme
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.feature.inCall.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun IncomingCallControls(
    onHangup: () -> Unit,
    onAnswer: () -> Unit,
    onMessage: (String) -> Unit,
    contactAccent: Color = Color.Unspecified,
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
    val slideDescription = stringResource(R.string.slide_answer_description, answerDescription, slideHint)
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 72.dp, top = 12.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Surface(
            onClick = { showQuickResponses = true },
            shape = ExpressiveShapes.pill,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
            shadowElevation = 1.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
            ) {
                AppIcon(
                    icon = icons.message,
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
            slideDescription = slideDescription,
            slideAction = slideAction,
            contactAccent = contactAccent,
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
        AlertDialog(
            onDismissRequest = { showCustomMessage = false },
            title = { Text(stringResource(R.string.reply_with_message)) },
            text = { TextField(value = customMessage, onValueChange = { customMessage = it }) },
            confirmButton = {
                ExpressiveTextButton(
                    enabled = customMessage.isNotBlank(),
                    onClick = {
                        showCustomMessage = false
                        onMessage(customMessage)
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
    contactAccent: Color,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    val trackColor = colors.surfaceContainerHigh
    val labelColor = colors.onSurface
    val answerSeed = LocalCustomColorsScheme.current.success
        .takeUnless { it == Color.Unspecified } ?: colors.primary
    val declineSeed = colors.error
    val answerTint = remember(answerSeed, trackColor) { ensureContrast(answerSeed, trackColor) }
    val declineTint = remember(declineSeed, trackColor) { ensureContrast(declineSeed, trackColor) }
    val idleWaveTint = remember(colors.tertiary, contactAccent) {
        if (contactAccent == Color.Unspecified) colors.tertiary else lerp(colors.tertiary, contactAccent, 0.35f)
    }
    val thumbColor = Color.White
    val thumbNeutralTint = colors.scrim

    val trackHeight = 88.dp
    val thumbWidth = 96.dp
    val thumbHeight = 74.dp
    val horizontalPadding = 7.dp

    val offsetX = remember { Animatable(0f) }
    var settled by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val idleRotation = remember { Animatable(0f) }
    val idleNudge = remember { Animatable(0f) }
    val idlePulse = remember { Animatable(0f) }
    val wavePhase = remember { Animatable(0f) }

    LaunchedEffect(isDragging, settled, reduceMotion) {
        if (reduceMotion || isDragging || settled) {
            idleRotation.snapTo(0f)
            idleNudge.snapTo(0f)
            idlePulse.snapTo(0f)
            wavePhase.snapTo(0f)
            return@LaunchedEffect
        }
        while (isActive && !isDragging && !settled) {
            val pulseJob = launch {
                idlePulse.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
                idlePulse.animateTo(0f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
            }
            idleRotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 700
                    0f at 0
                    -15f at 70 using FastOutSlowInEasing
                    15f at 140 using FastOutSlowInEasing
                    -12f at 210 using FastOutSlowInEasing
                    12f at 280 using FastOutSlowInEasing
                    -8f at 360 using FastOutSlowInEasing
                    8f at 440 using FastOutSlowInEasing
                    -4f at 540 using FastOutSlowInEasing
                    0f at 700
                }
            )
            idleNudge.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 700
                    0f at 0
                    5f at 120
                    -5f at 240
                    4f at 360
                    -4f at 480
                    0f at 700
                }
            )
            wavePhase.animateTo(
                targetValue = (PI * 2f).toFloat(),
                animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
            )
            wavePhase.snapTo(0f)
            pulseJob.join()
            delay(400)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val thumbHeightPx = with(density) { thumbHeight.toPx() }
        val paddingPx = with(density) { horizontalPadding.toPx() }
        val maxOffset = ((trackWidthPx - thumbWidthPx) / 2f - paddingPx).coerceAtLeast(1f)

        val progress = (offsetX.value / maxOffset).coerceIn(-1f, 1f)
        val rightProgress = progress.coerceAtLeast(0f)
        val leftProgress = abs(progress.coerceAtMost(0f))
        val actionProgress = abs(progress)

        val activeTint = if (progress >= 0f) answerTint else declineTint
        val waveTint = lerp(idleWaveTint, activeTint, actionProgress)
        val waveAmplitude = if (reduceMotion) {
            0f
        } else {
            with(density) {
                (1.dp + 5.dp * idlePulse.value + 7.dp * actionProgress).toPx()
            }
        }
        val waveAlpha = (0.10f + idlePulse.value * 0.06f + actionProgress * 0.16f).coerceIn(0f, 0.34f)
        val capsuleAlpha = (0.08f + actionProgress * 0.24f).coerceIn(0f, 0.32f)
        val wavePhaseValue = wavePhase.value + progress * PI.toFloat() * 1.6f

        val answerAlpha = (1f - leftProgress * 1.4f).coerceIn(0f, 1f)
        val declineAlpha = (1f - rightProgress * 1.4f).coerceIn(0f, 1f)
        val answerWeight = FontWeight.Medium.weight + (rightProgress * 120).roundToInt()
        val declineWeight = FontWeight.Medium.weight + (leftProgress * 120).roundToInt()
        val answerLabelColor = lerp(labelColor, answerTint, rightProgress)
        val declineLabelColor = lerp(labelColor, declineTint, leftProgress)

        val iconRotation = (14f * rightProgress) - (135f * leftProgress) +
            (if (!isDragging && !settled) idleRotation.value else 0f)
        val iconTintSeed = when {
            leftProgress > 0f -> lerp(thumbNeutralTint, declineTint, leftProgress)
            else -> lerp(thumbNeutralTint, answerTint, rightProgress)
        }
        val iconTint = ensureContrast(iconTintSeed, thumbColor)
        val dragOffset = offsetX.value + (if (!isDragging && !settled) idleNudge.value else 0f)
        val thumbScaleX = 1f + 0.02f * actionProgress
        val thumbScaleY = 1f - 0.04f * actionProgress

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
            shape = ExpressiveShapes.pill,
            color = trackColor,
            contentColor = labelColor,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerY = size.height / 2f
                    val pi = PI.toFloat()
                    val wavePath = Path().apply {
                        val segments = 48
                        for (index in 0..segments) {
                            val x = size.width * index / segments.toFloat()
                            val normalized = x / size.width
                            val envelope = sin(normalized * pi).coerceIn(0f, 1f)
                            val y = centerY +
                                sin(normalized * pi * 3f + wavePhaseValue) * waveAmplitude * envelope
                            if (index == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.horizontalGradient(
                            listOf(
                                waveTint.copy(alpha = 0f),
                                waveTint.copy(alpha = waveAlpha * 0.55f),
                                waveTint.copy(alpha = waveAlpha),
                                waveTint.copy(alpha = waveAlpha * 0.55f),
                                waveTint.copy(alpha = 0f),
                            )
                        ),
                        style = Stroke(
                            width = with(density) { 8.dp.toPx() },
                            cap = StrokeCap.Round
                        )
                    )

                    val capsuleWidth = (
                        thumbWidthPx + (trackWidthPx - thumbWidthPx) * 0.72f * actionProgress
                        )
                        .coerceAtMost(trackWidthPx - paddingPx * 2f)
                    val capsuleHeight = size.height - with(density) { 16.dp.toPx() }
                    val capsuleTop = (size.height - capsuleHeight) / 2f
                    val capsuleCenterX = size.width / 2f + offsetX.value * 0.65f
                    val capsuleRadius =
                        (thumbHeightPx + (capsuleHeight - thumbHeightPx) * actionProgress) / 2f
                    drawRoundRect(
                        topLeft = Offset(capsuleCenterX - capsuleWidth / 2f, capsuleTop),
                        size = Size(capsuleWidth, capsuleHeight),
                        cornerRadius = CornerRadius(capsuleRadius, capsuleRadius),
                        color = activeTint.copy(alpha = capsuleAlpha)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = declineDescription,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight(declineWeight.coerceIn(400, 700))
                        ),
                        color = declineLabelColor,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(declineAlpha),
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(thumbWidth))
                    Text(
                        text = answerDescription,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight(answerWeight.coerceIn(400, 700))
                        ),
                        color = answerLabelColor,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(answerAlpha),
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
                        contentColor = iconTint,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .offset { IntOffset(dragOffset.roundToInt(), 0) }
                            .graphicsLayer {
                                scaleX = thumbScaleX
                                scaleY = thumbScaleY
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
                                        idleRotation.snapTo(0f)
                                        idleNudge.snapTo(0f)
                                        idlePulse.snapTo(0f)
                                        wavePhase.snapTo(0f)
                                    }
                                },
                                onDragStopped = {
                                    isDragging = false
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
                                tint = iconTint,
                                modifier = Modifier
                                    .size(34.dp)
                                    .graphicsLayer { rotationZ = iconRotation }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun ensureContrast(color: Color, background: Color, minimumRatio: Float = 3f): Color {
    if (contrastRatio(color, background) >= minimumRatio) return color
    val target = if (background.luminance() > 0.5f) Color.Black else Color.White
    var candidate = color
    repeat(6) {
        candidate = lerp(candidate, target, 0.25f)
        if (contrastRatio(candidate, background) >= minimumRatio) return candidate
    }
    return candidate
}

private fun contrastRatio(first: Color, second: Color): Float {
    val firstLuminance = first.luminance()
    val secondLuminance = second.luminance()
    val lighter = max(firstLuminance, secondLuminance)
    val darker = min(firstLuminance, secondLuminance)
    return (lighter + 0.05f) / (darker + 0.05f)
}
