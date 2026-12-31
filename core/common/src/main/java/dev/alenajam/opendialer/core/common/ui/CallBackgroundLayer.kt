package dev.alenajam.opendialer.core.common.ui

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.InCallAppearanceState
import java.io.File

/** True when the platform supports GPU-accelerated `Modifier.blur` (Android 12+). */
val supportsRenderEffectBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Resolves the optional custom background image file URI when stored on disk.
 */
fun resolveCustomCallBackgroundUri(customBackgroundImagePath: String?): Uri? =
    customBackgroundImagePath
        ?.takeIf { it.isNotBlank() }
        ?.let(::File)
        ?.takeIf { it.exists() }
        ?.let(Uri::fromFile)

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
    val customUri = resolveCustomCallBackgroundUri(customBackgroundImagePath)
    if (customUri != null) return customUri

    if (useContactImageBlur && !callerImageUri.isNullOrBlank()) {
        return runCatching { Uri.parse(callerImageUri) }.getOrNull()
    }
    return null
}

/**
 * Renders only the call screen background layer:
 * 1. Rich **blurred contact-color gradient** when [contactPalette] is provided (extracted from
 *    the caller's contact photo via AndroidX Palette).
 * 2. Optional **custom background image** when [imageUri] is provided and no contact palette is
 *    active.
 * 3. Subtle **Material You default surface gradient** otherwise.
 *
 * The user's blur slider softens only the background layer (Android 12+ RenderEffect, soft scrim
 * fallback on older APIs), and the dim slider adds a dark scrim between background and UI.
 */
@Composable
fun CallBackgroundLayer(
    imageUri: Uri?,
    blurDp: Dp,
    dimAlpha: Float,
    contactPalette: ContactGradientPalette? = null,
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
    val effectiveScrimAlpha = remember(clampedBlur, clampedDim) {
        if (supportsRenderEffectBlur) {
            clampedDim
        } else {
            val blurFallbackScrim = (clampedBlur / InCallAppearanceState.MAX_BACKGROUND_BLUR_DP) * 0.28f
            (clampedDim + blurFallbackScrim).coerceAtMost(0.88f)
        }
    }
    val blurModifier = if (supportsRenderEffectBlur && clampedBlur > 0f) {
        Modifier.blur(
            radius = clampedBlur.dp,
            edgeTreatment = BlurredEdgeTreatment.Rectangle,
        )
    } else {
        Modifier
    }
    val (driftX, driftY) = rememberCallBackgroundDrift(
        enabled = imageUri != null && !LocalReduceMotion.current
    )

    Box(modifier = modifier.fillMaxSize()) {
        when {
            contactPalette != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        contactPalette.top,
                                        contactPalette.middle,
                                        contactPalette.bottom,
                                    )
                                )
                            ),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    contactPalette.glow.copy(alpha = 0.52f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.25f, size.height * 0.18f),
                                radius = size.maxDimension * 0.55f,
                            ),
                            radius = size.maxDimension * 0.55f,
                            center = Offset(size.width * 0.25f, size.height * 0.18f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    contactPalette.top.copy(alpha = 0.58f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.72f),
                                radius = size.maxDimension * 0.6f,
                            ),
                            radius = size.maxDimension * 0.6f,
                            center = Offset(size.width * 0.85f, size.height * 0.72f),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = effectiveScrimAlpha)),
                )
            }

            imageUri != null -> {
                val request = remember(context, imageUri) {
                    ImageRequest.Builder(context)
                        .data(imageUri)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = driftX
                            translationY = driftY
                            scaleX = 1.12f
                            scaleY = 1.12f
                        }
                        .then(blurModifier),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = effectiveScrimAlpha)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.60f),
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    defaultAccent.copy(alpha = 0.08f),
                                    Color.Transparent,
                                    colors.tertiary.copy(alpha = 0.06f),
                                )
                            )
                        ),
                )
            }
        }
    }
}

/** Slow opposing horizontal/vertical drift of the call background, matching Ever-Dialer's motion. */
@Composable
private fun rememberCallBackgroundDrift(enabled: Boolean): Pair<Float, Float> {
    if (!enabled) return 0f to 0f
    val transition = rememberInfiniteTransition(label = "call_background_drift")
    val x by transition.animateFloat(
        initialValue = -35f,
        targetValue = 35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift_x",
    )
    val y by transition.animateFloat(
        initialValue = -25f,
        targetValue = 25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 25000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift_y",
    )
    return x to y
}
