package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    initialTextStyle: TextStyle = MaterialTheme.typography.titleLarge
) {
    val contactName = name.orEmpty().trim()
    val colors = contactAvatarColors(colorKey)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(Color(colors.background))
    ) {
        if (avatarIcon != null) {
            AppIcon(
                icon = avatarIcon,
                contentDescription = contentDescription,
                tint = Color(colors.foreground),
                modifier = fallbackIconModifier,
            )
        } else if (contactName.isBlank()) {
            AppIcon(
                icon = fallbackIcon,
                contentDescription = contentDescription,
                tint = Color(colors.foreground),
                modifier = fallbackIconModifier
            )
        } else {
            Text(
                text = contactName.take(1).uppercase(Locale.ROOT),
                style = initialTextStyle,
                color = Color(colors.foreground)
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
 * Scalloped avatar container used on the ringing and in-call surfaces. The outer wavy ring
 * breathes slowly; the motion is skipped when the platform asks for reduced motion.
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
) {
    val scale = rememberBreathingScale(active = isActive, max = 1.035f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val breathing = scale.value
                scaleX = breathing
                scaleY = breathing
            }
            .clip(ScallopedCircleShape(lobes = 20, amplitude = 0.05f))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size * 0.9f)
                .clip(ScallopedCircleShape(lobes = 20, amplitude = 0.04f))
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            ContactAvatar(
                name = name,
                photoUri = photoUri,
                colorKey = colorKey,
                contentDescription = contentDescription,
                fallbackIcon = fallbackIcon,
                avatarIcon = avatarIcon,
                initialTextStyle = initialTextStyle,
                modifier = Modifier.size(size * 0.74f)
            )
        }
    }
}
