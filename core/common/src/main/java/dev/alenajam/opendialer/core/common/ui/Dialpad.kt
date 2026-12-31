package dev.alenajam.opendialer.core.common.ui

import android.graphics.Matrix
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import kotlinx.coroutines.delay

private val KeyRowHeight = 56.dp
private val KeyGap = 8.dp

private fun <T> pressSpec(motionEnabled: Boolean, animationScale: Float): AnimationSpec<T> =
    if (motionEnabled) {
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium * animationScale.coerceAtLeast(0.5f),
        )
    } else {
        snap()
    }

/** M3 Expressive "Cookie 4-Sided" petal shape used while a dialpad key is pressed. */
private val pressedCookieStar = RoundedPolygon.star(
    numVerticesPerRadius = 4,
    innerRadius = 0.78f,
    rounding = CornerRounding(0.4f, 0.8f),
)

/** Starting rounded polygon (2x2 in [-1, 1]) for a continuous morph into the pressed cookie. */
private val pressedMorphStart = RoundedPolygon.rectangle(
    width = 2f,
    height = 2f,
    rounding = CornerRounding(radius = 0.42f, smoothing = 0.85f),
)

private val keyMorph = Morph(pressedMorphStart, pressedCookieStar)

/**
 * Draws the key shape by interpolating [keyMorph] on every frame of [morphProgress].
 * Reading the [State] inside [createOutline] keeps frame-by-frame morphs out of recomposition.
 */
private class DialpadKeyMorphShape(
    private val morphProgress: State<Float>,
    private val restingCornerRadius: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val progress = morphProgress.value
        if (progress <= 0.001f || size.width <= 0f || size.height <= 0f) {
            return RoundedCornerShape(restingCornerRadius).createOutline(size, layoutDirection, density)
        }

        val androidPath = keyMorph.toPath(progress.coerceAtMost(1.25f))
        val matrix = Matrix().apply {
            postScale(size.width / 2f, size.height / 2f)
            postTranslate(size.width / 2f, size.height / 2f)
        }
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

@Composable
fun Dialpad(
    onDigitClick: (digit: Char) -> Unit,
    onDigitPress: (digit: Char) -> Unit = {},
    onDigitRelease: () -> Unit = {},
    onZeroLongClick: (() -> Unit)? = null,
    keyContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    pressedKeyColor: Color = MaterialTheme.colorScheme.primary,
    keyContentColor: Color = MaterialTheme.colorScheme.onSurface,
    keySubtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
    pressedKeyContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    pressedKeySubtitleColor: Color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
    showVoicemailIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val icons = LocalAppIcons.current
    Column(
        verticalArrangement = Arrangement.spacedBy(KeyGap),
        modifier = modifier.fillMaxWidth()
    ) {
        DialpadRow {
            DialpadKey(
                '1',
                icon = if (showVoicemailIcon) icons.voicemail else null,
                onClick = onDigitClick,
                onPress = onDigitPress,
                onRelease = onDigitRelease,
                containerColor = keyContainerColor,
                pressedColor = pressedKeyColor,
                contentColor = keyContentColor,
                subtitleColor = keySubtitleColor,
                pressedContentColor = pressedKeyContentColor,
                pressedSubtitleColor = pressedKeySubtitleColor,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DialpadKey('2', subtitle = "abc", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey('3', subtitle = "def", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        DialpadRow {
            DialpadKey('4', subtitle = "ghi", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey('5', subtitle = "jkl", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey('6', subtitle = "mno", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        DialpadRow {
            DialpadKey('7', subtitle = "pqrs", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey('8', subtitle = "tuv", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey('9', subtitle = "wxyz", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        DialpadRow {
            DialpadKey('*', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
            DialpadKey(
                '0',
                subtitle = "+",
                onClick = onDigitClick,
                onPress = onDigitPress,
                onRelease = onDigitRelease,
                onLongClick = onZeroLongClick,
                containerColor = keyContainerColor,
                pressedColor = pressedKeyColor,
                contentColor = keyContentColor,
                subtitleColor = keySubtitleColor,
                pressedContentColor = pressedKeyContentColor,
                pressedSubtitleColor = pressedKeySubtitleColor,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DialpadKey('#', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor, pressedContentColor = pressedKeyContentColor, pressedSubtitleColor = pressedKeySubtitleColor, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun DialpadRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(KeyRowHeight),
        horizontalArrangement = Arrangement.spacedBy(KeyGap),
        content = content
    )
}

@Composable
fun DialpadKey(
    digit: Char,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: IconSource? = null,
    onClick: (digit: Char) -> Unit = {},
    onPress: (digit: Char) -> Unit = {},
    onRelease: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    pressedColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
    pressedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    pressedSubtitleColor: Color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val animationScale = LocalAnimationScale.current
    val cornerRadius = LocalCardCornerRadius.current
    val motionEnabled = !LocalReduceMotion.current && animationScale > 0f

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    // A short pulse keeps the press effect visible even on very fast taps.
    var isTapPulse by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            if (motionEnabled) isTapPulse = true
            if (SharedPreferenceHelper.isDialpadHapticsEnabled(context)) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            currentOnPress(digit)
            // Non-long-click keys insert immediately on finger-down; '0' waits so long-press '+' wins.
            if (currentOnLongClick == null) currentOnClick(digit)
        } else {
            currentOnRelease()
        }
    }

    LaunchedEffect(isTapPulse) {
        if (isTapPulse) {
            delay((160f * animationScale).toLong().coerceAtLeast(60L))
            isTapPulse = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { currentOnRelease() }
    }

    val visuallyPressed = isPressed || isTapPulse
    val animatedContainerColor by animateColorAsState(
        targetValue = if (visuallyPressed) pressedColor else containerColor,
        animationSpec = pressSpec(motionEnabled, animationScale),
        label = "dialpadKeyContainer"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = if (visuallyPressed) pressedContentColor else contentColor,
        animationSpec = pressSpec(motionEnabled, animationScale),
        label = "dialpadKeyContent"
    )
    val animatedSubtitleColor by animateColorAsState(
        targetValue = if (visuallyPressed) pressedSubtitleColor else subtitleColor,
        animationSpec = pressSpec(motionEnabled, animationScale),
        label = "dialpadKeySubtitle"
    )
    // Read inside graphicsLayer / Shape.createOutline so only those phases run per frame.
    val animatedScale = animateFloatAsState(
        targetValue = if (visuallyPressed) 0.88f else 1f,
        animationSpec = pressSpec(motionEnabled, animationScale),
        label = "dialpadKeyScale"
    )
    val morphProgress = animateFloatAsState(
        targetValue = if (visuallyPressed) 1f else 0f,
        animationSpec = if (motionEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow * animationScale.coerceAtLeast(0.5f),
            )
        } else {
            snap()
        },
        label = "dialpadKeyMorph",
    )
    val shape = remember(morphProgress, cornerRadius) {
        DialpadKeyMorphShape(morphProgress, cornerRadius)
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                val scale = animatedScale.value
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    // Only keys with a long-click action insert on click release (others insert on press).
                    if (onLongClick != null) onClick(digit)
                },
                onLongClick = onLongClick?.let { handleLongClick ->
                    {
                        if (SharedPreferenceHelper.isDialpadHapticsEnabled(context)) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        handleLongClick()
                    }
                }
            )
            .semantics {
                role = Role.Button
                // Explicit accessibility click action so TalkBack always inserts exactly one digit.
                onClick {
                    onClick(digit)
                    true
                }
            },
        color = animatedContainerColor,
        shape = shape
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = digit.toString(),
                fontSize = 27.sp,
                fontWeight = FontWeight.Medium,
                color = animatedContentColor,
                modifier = Modifier.offset(y = if (icon == null) 2.dp else 0.dp)
            )

            if (icon != null) {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = animatedSubtitleColor
                )
            } else if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = animatedSubtitleColor
                )
            }
        }
    }
}
