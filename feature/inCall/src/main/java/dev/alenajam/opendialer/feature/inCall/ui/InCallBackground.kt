package dev.alenajam.opendialer.feature.inCall.ui

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import java.io.File

/**
 * Renders the in-call background behind the incoming and active call screens.
 *
 * Background priority:
 *   1. Caller contact photo (when [useContactImage] is enabled and a photo exists)
 *   2. Custom background image previously saved to internal storage
 *   3. Default theme surface (no image)
 *
 * The blur is applied to the background layer only (Android 12+); on older versions the
 * image is shown unblurred. A dim scrim is drawn between the image and the call UI so
 * text and icons stay legible on bright or colorful backgrounds.
 */
@Composable
fun InCallBackground(
    callerImageUri: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    val enabled = remember(context) {
        SharedPreferenceHelper.isInCallBackgroundEnabled(context)
    }
    val useContactImage = remember(context) {
        SharedPreferenceHelper.isInCallBackgroundUseContactImage(context)
    }
    val blurDp = remember(context) {
        SharedPreferenceHelper.getInCallBackgroundBlur(context)
    }
    val dim = remember(context) {
        SharedPreferenceHelper.getInCallBackgroundDim(context)
    }
    val customImagePath = remember(context) {
        SharedPreferenceHelper.getInCallBackgroundImagePath(context)
    }

    // Determine the image source by priority: contact photo > custom image > none.
    val imageUri: android.net.Uri? = remember(callerImageUri, useContactImage, customImagePath) {
        if (enabled && useContactImage && callerImageUri != null && callerImageUri.isNotBlank()) {
            android.net.Uri.parse(callerImageUri)
        } else if (enabled && customImagePath != null && customImagePath.isNotEmpty()) {
            android.net.Uri.fromFile(File(customImagePath))
        } else {
            null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUri != null && enabled) {
            // Background image layer with blur (API 31+) applied only to the background.
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
                Modifier.blur(blurDp.dp)
            } else {
                Modifier
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUri)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
            )
            // Dim scrim drawn between the blurred image and the call UI.
            Surface(
                color = Color.Black.copy(alpha = dim),
                modifier = Modifier.fillMaxSize(),
            ) {
            }
        } else {
            // Default theme surface when no background is configured.
            Surface(
                color = colors.background,
                modifier = Modifier.fillMaxSize(),
            ) {
            }
        }
    }
}
