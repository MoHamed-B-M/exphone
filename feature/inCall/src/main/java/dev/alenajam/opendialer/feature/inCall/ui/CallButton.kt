package dev.alenajam.opendialer.feature.inCall.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.InCallButtonSize
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.feature.inCall.R

@Composable
internal fun CallButton(
    icon: IconSource,
    label: String,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    activeIcon: IconSource = icon,
    iconDescription: String = label,
    buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    useLightForeground: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val checked = isActive
    val colors = MaterialTheme.colorScheme
    val circleRadius = buttonSize.circularButtonSize * 0.5f
    val squircleRadius = buttonSize.circularButtonSize * 0.3125f
    val pressedCircleRadius = buttonSize.circularButtonSize * 0.3125f
    val pressedSquircleRadius = buttonSize.circularButtonSize * 0.1875f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val stateDescription = stringResource(
        if (checked) R.string.control_state_on else R.string.control_state_off
    )

    val targetRadius = when {
        reduceMotion -> if (checked) squircleRadius else circleRadius
        checked && pressed -> pressedSquircleRadius
        checked -> squircleRadius
        pressed -> pressedCircleRadius
        else -> circleRadius
    }
    val radius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "callButtonCornerRadius",
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            checked -> colors.onPrimaryContainer
            useLightForeground -> Color.White
            else -> colors.onSurface
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "callButtonLabelColor",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(buttonSize.labelSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        FilledTonalIconToggleButton(
            checked = checked,
            onCheckedChange = { onClick() },
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(radius),
            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                containerColor = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                disabledContainerColor = colors.surfaceContainer,
                disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
                checkedContainerColor = colors.primaryContainer,
                checkedContentColor = colors.onPrimaryContainer,
            ),
            modifier = Modifier
                .size(buttonSize.circularButtonSize)
                .expressivePressScale(interactionSource, pressedScale = 0.94f)
                .semantics { this.stateDescription = stateDescription },
        ) {
            AppIcon(
                icon = if (checked) activeIcon else icon,
                contentDescription = iconDescription,
                modifier = Modifier.size(buttonSize.iconSize),
            )
        }

        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
        )
    }
}
