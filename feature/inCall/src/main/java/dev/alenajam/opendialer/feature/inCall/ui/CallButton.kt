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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.feature.inCall.R

private val CallButtonSize = 64.dp
private val CircleRadius = 32.dp
private val SquircleRadius = 20.dp
private val PressedCircleRadius = 20.dp
private val PressedSquircleRadius = 12.dp

@Composable
internal fun CallButton(
    icon: IconSource,
    label: String,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    activeIcon: IconSource = icon,
    iconDescription: String = label,
    modifier: Modifier = Modifier,
) {
    val checked = isActive
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val stateDescription = stringResource(
        if (checked) R.string.control_state_on else R.string.control_state_off
    )

    val targetRadius = when {
        reduceMotion -> if (checked) SquircleRadius else CircleRadius
        checked && pressed -> PressedSquircleRadius
        checked -> SquircleRadius
        pressed -> PressedCircleRadius
        else -> CircleRadius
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
            else -> colors.onSurface
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "callButtonLabelColor",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                .size(CallButtonSize)
                .expressivePressScale(interactionSource, pressedScale = 0.94f)
                .semantics { this.stateDescription = stateDescription },
        ) {
            AppIcon(
                icon = if (checked) activeIcon else icon,
                contentDescription = iconDescription,
                modifier = Modifier.size(28.dp),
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
