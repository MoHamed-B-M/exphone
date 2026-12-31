package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import java.util.Locale

@Composable
fun ContactAvatar(
    name: String?,
    photoUri: String?,
    modifier: Modifier = Modifier,
    shape: Shape = LocalContactAvatarShape.current.toShape(),
    contentDescription: String? = null,
    colorKey: String = contactAvatarColorKey(name),
    fallbackIcon: IconSource = LocalAppIcons.current.person,
    fallbackIconModifier: Modifier = Modifier.size(24.dp),
    avatarIcon: IconSource? = null,
    initialTextStyle: TextStyle = MaterialTheme.typography.titleLarge,
    containerColor: Color? = null,
    contentColor: Color? = null,
    fallbackText: String? = null,
) {
    val contactName = name.orEmpty().trim()
    val colors = contactAvatarColors(colorKey)
    val resolvedContainerColor = containerColor ?: Color(colors.background)
    val resolvedContentColor = contentColor ?: Color(colors.foreground)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(resolvedContainerColor)
    ) {
        if (avatarIcon != null) {
            AppIcon(
                icon = avatarIcon,
                contentDescription = contentDescription,
                tint = resolvedContentColor,
                modifier = fallbackIconModifier,
            )
        } else if (contactName.isBlank()) {
            val fallback = fallbackText?.trim()?.takeIf { it.isNotEmpty() }
            if (fallback != null) {
                Text(
                    text = fallback.take(1).uppercase(Locale.ROOT),
                    style = initialTextStyle,
                    color = resolvedContentColor
                )
            } else {
                AppIcon(
                    icon = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = resolvedContentColor,
                    modifier = fallbackIconModifier
                )
            }
        } else {
            Text(
                text = contactName.take(1).uppercase(Locale.ROOT),
                style = initialTextStyle,
                color = resolvedContentColor
            )
        }

        if (avatarIcon == null && !photoUri.isNullOrBlank()) {
            val context = LocalContext.current
            val sizePx = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceAtLeast(1)
            val request = remember(context, photoUri, sizePx) {
                ImageRequest.Builder(context)
                    .data(photoUri)
                    .size(sizePx)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

    }
}

/**
 * Call/contact avatar used on ringing and in-call surfaces.
 *
 * Renders a single shape-clipped container with no outer frame, border, or shadow.
 * When a photo exists it is cropped to the selected shape; otherwise the caller's
 * initial (or a fallback glyph) is centered on a clean M3 container color.
 * Breathing motion is skipped when the platform asks for reduced motion.
 */
@Composable
fun ScallopedAvatar(
    name: String?,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    colorKey: String = contactAvatarColorKey(name),
    fallbackIcon: IconSource = LocalAppIcons.current.person,
    initialTextStyle: TextStyle = MaterialTheme.typography.displayLarge,
    contentDescription: String? = null,
    avatarIcon: IconSource? = null,
    isActive: Boolean = true,
    shape: Shape = LocalContactAvatarShape.current.toShape(),
    rotateShape: Boolean = false,
) {
    val scale = rememberBreathingScale(active = isActive, max = 1.035f)
    val currentShape = LocalContactAvatarShape.current
    val shouldRotate = rotateShape && isActive && !LocalReduceMotion.current &&
        currentShape != ContactAvatarShape.CIRCLE && currentShape != ContactAvatarShape.SQUARE
    val rotation = rememberAvatarRotationAngle(enabled = shouldRotate)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val breathing = scale.value
                scaleX = breathing
                scaleY = breathing
                rotationZ = rotation
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (shouldRotate) {
                        rotationZ = -rotation
                        scaleX = 1.18f
                        scaleY = 1.18f
                    }
                }
        ) {
            ContactAvatar(
                name = name,
                photoUri = photoUri,
                colorKey = colorKey,
                contentDescription = contentDescription,
                fallbackIcon = fallbackIcon,
                avatarIcon = avatarIcon,
                initialTextStyle = initialTextStyle,
                shape = RectangleShape,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                fallbackText = "#",
                modifier = Modifier.size(size)
            )
        }
    }
}

/** Rotates an expressive avatar mask over 14s while counter-rotating its content to stay upright. */
@Composable
private fun rememberAvatarRotationAngle(enabled: Boolean): Float {
    if (!enabled) return 0f
    val transition = rememberInfiniteTransition(label = "avatar_shape_rotation")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing)
        ),
        label = "avatar_rotation_angle"
    ).value
}
