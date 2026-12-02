package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyRowHeight = 56.dp
private val KeyGap = 8.dp
private val KeyCorner = 28.dp
private val PressedKeyCorner = 22.dp

@Composable
fun Dialpad(
    onDigitClick: (digit: Char) -> Unit,
    onDigitPress: (digit: Char) -> Unit = {},
    onDigitRelease: () -> Unit = {},
    onZeroLongClick: (() -> Unit)? = null,
    keyContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    pressedKeyColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    keyContentColor: Color = MaterialTheme.colorScheme.onSurface,
    keySubtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
    showVoicemailIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val icons = LocalAppIcons.current
    Column(
        verticalArrangement = Arrangement.spacedBy(KeyGap),
        modifier = modifier.fillMaxWidth()
    ) {
        DialpadRow {
            DigitButton(
                '1',
                icon = if (showVoicemailIcon) icons.voicemail else null,
                onClick = onDigitClick,
                onPress = onDigitPress,
                onRelease = onDigitRelease,
                containerColor = keyContainerColor,
                pressedColor = pressedKeyColor,
                contentColor = keyContentColor,
                subtitleColor = keySubtitleColor,
            )
            DigitButton('2', subtitle = "abc", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton('3', subtitle = "def", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
        }
        DialpadRow {
            DigitButton('4', subtitle = "ghi", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton('5', subtitle = "jkl", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton('6', subtitle = "mno", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
        }
        DialpadRow {
            DigitButton('7', subtitle = "pqrs", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton('8', subtitle = "tuv", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton('9', subtitle = "wxyz", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
        }
        DialpadRow {
            DigitButton('*', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
            DigitButton(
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
            )
            DigitButton('#', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease, containerColor = keyContainerColor, pressedColor = pressedKeyColor, contentColor = keyContentColor, subtitleColor = keySubtitleColor)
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
private fun RowScope.DigitButton(
    digit: Char,
    subtitle: String? = null,
    icon: IconSource? = null,
    onClick: (digit: Char) -> Unit,
    onPress: (digit: Char) -> Unit,
    onRelease: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    pressedColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var handledOnPress by remember { mutableStateOf(false) }

    val reduceMotion = LocalReduceMotion.current
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isPressed) pressedColor else containerColor,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else ExpressiveMotion.fastEffects(),
        label = "dialpadKeyContainer"
    )
    val shape = expressiveButtonShape(
        interactionSource = interactionSource,
        defaultRadius = KeyCorner,
        pressedRadius = PressedKeyCorner,
    )

    LaunchedEffect(isPressed) {
        if (isPressed) {
            handledOnPress = true
            onPress(digit)
            if (onLongClick == null) onClick(digit)
        } else {
            onRelease()
        }
    }

    Surface(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .expressivePressScale(interactionSource = interactionSource, pressedScale = 0.94f)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (!handledOnPress || onLongClick != null) onClick(digit)
                    handledOnPress = false
                },
                onLongClick = onLongClick?.let { handleLongClick ->
                    {
                        handledOnPress = false
                        handleLongClick()
                    }
                }
            )
            .semantics { role = Role.Button },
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
                color = contentColor,
                modifier = Modifier.offset(y = if (icon == null) 2.dp else 0.dp)
            )

            if (icon != null) {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = subtitleColor
                )
            } else if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor
                )
            }
        }
    }
}
