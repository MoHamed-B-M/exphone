package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dominant and vibrant colors extracted from a caller's contact photo for the blurred in-call
 * gradient backdrop.
 */
@Immutable
data class ContactGradientPalette(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glow: Color,
)

private const val PALETTE_CACHE_MAX_SIZE = 64
private const val PALETTE_SAMPLE_SIZE_PX = 128

private object ContactPaletteCache {
    val lru = LruCache<String, ContactGradientPalette>(PALETTE_CACHE_MAX_SIZE)
}

/**
 * Loads a downsampled, software-backed bitmap for [imageUri] via Coil and extracts a harmonious
 * gradient palette using AndroidX [Palette] off the main thread. Results are cached in memory per
 * URI so repeat calls and recompositions render instantly.
 */
suspend fun extractContactGradientPalette(
    context: Context,
    imageUri: Uri,
): ContactGradientPalette? {
    val key = imageUri.toString()
    ContactPaletteCache.lru.get(key)?.let { return it }

    return withContext(Dispatchers.IO) {
        ContactPaletteCache.lru.get(key)?.let { return@withContext it }

        val request = ImageRequest.Builder(context.applicationContext)
            .data(imageUri)
            .size(PALETTE_SAMPLE_SIZE_PX, PALETTE_SAMPLE_SIZE_PX)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()

        val drawable = (context.applicationContext.imageLoader.execute(request) as? SuccessResult)
            ?.drawable
            ?: return@withContext null

        val bitmap: Bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
        val palette = runCatching {
            Palette.from(bitmap)
                .maximumColorCount(12)
                .generate()
        }.getOrNull() ?: return@withContext null

        val vibrant = palette.vibrantSwatch?.rgb?.let(::Color)
        val darkVibrant = palette.darkVibrantSwatch?.rgb?.let(::Color)
        val muted = palette.mutedSwatch?.rgb?.let(::Color)
        val darkMuted = palette.darkMutedSwatch?.rgb?.let(::Color)
        val dominant = palette.dominantSwatch?.rgb?.let(::Color)
        val lightVibrant = palette.lightVibrantSwatch?.rgb?.let(::Color)

        val primary = vibrant ?: dominant ?: muted ?: return@withContext null
        val secondary = darkVibrant ?: darkMuted ?: muted ?: lerp(primary, Color.Black, 0.35f)
        val base = darkMuted ?: darkVibrant ?: lerp(secondary, Color.Black, 0.50f)
        val highlight = lightVibrant ?: vibrant ?: lerp(primary, Color.White, 0.25f)

        // Ensure white foreground text stays crisp across bright portraits by gently anchoring
        // overly bright swatches toward a richer tone.
        fun ensureContrast(color: Color, maxLuminance: Float): Color =
            if (color.luminance() > maxLuminance) {
                lerp(color, Color(0xFF141824), 0.45f)
            } else {
                color
            }

        val result = ContactGradientPalette(
            top = ensureContrast(primary, maxLuminance = 0.55f),
            middle = ensureContrast(secondary, maxLuminance = 0.42f),
            bottom = ensureContrast(base, maxLuminance = 0.26f),
            glow = ensureContrast(highlight, maxLuminance = 0.65f),
        )
        ContactPaletteCache.lru.put(key, result)
        result
    }
}

/**
 * Remembers the extracted [ContactGradientPalette] for [imageUri], returning `null` while loading
 * or when [imageUri] is absent.
 */
@Composable
fun rememberContactGradientPalette(imageUri: Uri?): ContactGradientPalette? {
    val context = LocalContext.current
    val palette by produceState<ContactGradientPalette?>(
        initialValue = imageUri?.toString()?.let(ContactPaletteCache.lru::get),
        key1 = imageUri,
    ) {
        value = if (imageUri == null) {
            null
        } else {
            extractContactGradientPalette(context, imageUri)
        }
    }
    return palette
}
