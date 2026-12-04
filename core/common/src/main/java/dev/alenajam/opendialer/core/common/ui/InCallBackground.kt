package dev.alenajam.opendialer.core.common.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.InCallAppearanceState

private const val MAX_BLUR_DP = 32f
private const val MAX_FALLBACK_SCRIM_ALPHA = 0.18f

/**
 * Shared background layer for the real call screen and the settings preview.
 *
 * The image is drawn first, blur is applied to that layer only, then the dim scrim is drawn
 * above it and below all call foreground content. On Android versions without RenderEffect
 * support, a proportional scrim keeps the same visual separation that blur would provide.
 */
@Composable
fun InCallBackground(
    state: InCallAppearanceState,
    callerImageUri: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val imageUri = state.resolveBackgroundImageUri(callerImageUri)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUri != null) {
            val blurDp = state.blurRadiusDp.coerceIn(0f, MAX_BLUR_DP)
            val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val fallbackScrim = if (supportsBlur || blurDp == 0f) {
                0f
            } else {
                (blurDp / MAX_BLUR_DP) * MAX_FALLBACK_SCRIM_ALPHA
            }

            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUri)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (supportsBlur) Modifier.blur(blurDp.dp) else Modifier),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(
                            alpha = (state.dimAlpha + fallbackScrim).coerceIn(0f, 0.95f)
                        )
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
            )
        }
    }
}
