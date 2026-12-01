package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyRowHeight = 64.dp
private val KeyGap = 8.dp

@Composable
fun Dialpad(
    onDigitClick: (digit: Char) -> Unit,
    onDigitPress: (digit: Char) -> Unit = {},
    onDigitRelease: () -> Unit = {},
    onZeroLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(KeyGap),
        modifier = modifier.fillMaxWidth()
    ) {
        DialpadRow {
            DigitButton('1', subtitle = "", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('2', subtitle = "abc", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('3', subtitle = "def", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
        }
        DialpadRow {
            DigitButton('4', subtitle = "ghi", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('5', subtitle = "jkl", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('6', subtitle = "mno", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
        }
        DialpadRow {
            DigitButton('7', subtitle = "pqrs", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('8', subtitle = "tuv", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton('9', subtitle = "wxyz", onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
        }
        DialpadRow {
            DigitButton('*', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
            DigitButton(
                '0',
                subtitle = "+",
                onClick = onDigitClick,
                onPress = onDigitPress,
                onRelease = onDigitRelease,
                onLongClick = onZeroLongClick
            )
            DigitButton('#', onClick = onDigitClick, onPress = onDigitPress, onRelease = onDigitRelease)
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
    onClick: (digit: Char) -> Unit,
    onPress: (digit: Char) -> Unit,
    onRelease: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var handledOnPress by remember { mutableStateOf(false) }

    val reduceMotion = LocalReduceMotion.current
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else ExpressiveMotion.standardColor,
        label = "dialpadKeyContainer"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 34.dp else 28.dp,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else ExpressiveMotion.emphasizedDp,
        label = "dialpadKeyCorner"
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
        color = containerColor,
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = digit.toString(),
                fontSize = 29.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.offset(y = 2.dp)
            )

            if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f)
                )
            }
        }
    }
}
