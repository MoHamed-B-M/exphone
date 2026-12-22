package dev.alenajam.opendialer.core.common.ui

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.InCallAppearanceState
import java.io.File

/** True when the platform supports GPU-accelerated `Modifier.blur` (Android 12+). */
val supportsRenderEffectBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Resolves the effective background image URI for an in-call screen or live preview.
 *
 * Priority: custom background image → contact photo (when [useContactImageBlur] is enabled).
 */
fun resolveCallBackgroundUri(
    customBackgroundImagePath: String?,
    callerImageUri: String?,
    useContactImageBlur: Boolean,
): Uri? {
    val customUri = customBackgroundImagePath
        ?.takeIf { it.isNotBlank() }
        ?.let(::File)
        ?.takeIf { it.exists() }
        ?.let(Uri::fromFile)
    if (customUri != null) return customUri

    if (useContactImageBlur && !callerImageUri.isNullOrBlank()) {
        return runCatching { Uri.parse(callerImageUri) }.getOrNull()
    }
    return null
}

/**
 * Renders only the call screen background layer: optional blurred image, dark dimming scrim,
 * or the subtle theme-tinted default gradient surface when no background image is active.
 */
@Composable
fun CallBackgroundLayer(
    imageUri: Uri?,
    blurDp: Dp,
    dimAlpha: Float,
    defaultAccent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val clampedBlur = blurDp.value.coerceIn(
        InCallAppearanceState.MIN_BACKGROUND_BLUR_DP,
        InCallAppearanceState.MAX_BACKGROUND_BLUR_DP,
    )
    val clampedDim = dimAlpha.coerceIn(
        InCallAppearanceState.MIN_BACKGROUND_DIM_ALPHA,
        InCallAppearanceState.MAX_BACKGROUND_DIM_ALPHA,
    )
    // On Android 11 and below where Modifier.blur is a no-op, add a soft extra scrim
    // proportional to the blur slider so text stays readable over busy photos.
    val effectiveScrimAlpha = remember(clampedBlur, clampedDim) {
        if (supportsRenderEffectBlur) {
            clampedDim
        } else {
            val blurFallbackScrim = (clampedBlur / InCallAppearanceState.MAX_BACKGROUND_BLUR_DP) * 0.28f
            (clampedDim + blurFallbackScrim).coerceAtMost(0.88f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (imageUri != null) {
            val blurModifier = if (supportsRenderEffectBlur && clampedBlur > 0f) {
                Modifier.blur(
                    radius = clampedBlur.dp,
                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                )
            } else {
                Modifier
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = effectiveScrimAlpha)),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                defaultAccent.copy(alpha = 0.10f),
                                Color.Transparent,
                                colors.tertiary.copy(alpha = 0.08f),
                            )
                        )
                    ),
            )
        }
    }
}
