package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.R
import java.io.File

/**
 * Typography presets offered by the calling card editor.
 *
 * The presets are built from platform font families, so they resolve on every device without
 * shipping extra font assets. Style tokens (weight, slant, tracking) carry the differences that
 * the generic families cannot express on their own.
 */
enum class CallingCardFont(
    @StringRes val labelRes: Int,
    private val family: FontFamily,
    private val weight: FontWeight,
    private val style: FontStyle,
    private val letterSpacing: TextUnit,
) {
    SERIF(R.string.calling_card_font_serif, FontFamily.Serif, FontWeight.Normal, FontStyle.Normal, 0.sp),
    SANS(R.string.calling_card_font_sans, FontFamily.SansSerif, FontWeight.Medium, FontStyle.Normal, 0.sp),
    CONDENSED(R.string.calling_card_font_condensed, FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, (-0.6).sp),
    ITALIC(R.string.calling_card_font_italic, FontFamily.SansSerif, FontWeight.Medium, FontStyle.Italic, 0.sp),
    SLAB(R.string.calling_card_font_slab, FontFamily.Serif, FontWeight.Black, FontStyle.Normal, 0.sp),
    EXPRESSIVE(R.string.calling_card_font_expressive, FontFamily.Cursive, FontWeight.Bold, FontStyle.Normal, 0.4.sp);

    /** Applies this preset on top of [base] so size and line height stay screen-specific. */
    fun applyTo(base: TextStyle): TextStyle = base.copy(
        fontFamily = family,
        fontWeight = weight,
        fontStyle = style,
        letterSpacing = letterSpacing,
    )

    companion object {
        val DEFAULT: CallingCardFont = SANS

        fun fromKey(key: String?): CallingCardFont =
            entries.firstOrNull { it.name == key } ?: DEFAULT
    }
}

/** Caller-name colors offered by the calling card editor, stored by [key]. */
enum class CallingCardTextColor(
    @StringRes val labelRes: Int,
    val color: Color,
) {
    WHITE(R.string.calling_card_color_white, Color(0xFFFFFFFF)),
    BLACK(R.string.calling_card_color_black, Color(0xFF101114)),
    BLUSH(R.string.calling_card_color_blush, Color(0xFFF5B6CD)),
    ROSE(R.string.calling_card_color_rose, Color(0xFFE5397A)),
    RED(R.string.calling_card_color_red, Color(0xFFE53935)),
    ORANGE(R.string.calling_card_color_orange, Color(0xFFF57C00)),
    BUTTER(R.string.calling_card_color_butter, Color(0xFFF6D365)),
    MINT(R.string.calling_card_color_mint, Color(0xFF63D2B4));

    val key: String get() = name

    /** True when a dark checkmark stays legible on this swatch. */
    val prefersDarkForeground: Boolean get() = color.luminance() > 0.55f

    companion object {
        val DEFAULT: CallingCardTextColor = WHITE

        fun fromKey(key: String?): CallingCardTextColor =
            entries.firstOrNull { it.name == key } ?: DEFAULT
    }
}

/**
 * Persisted calling-card look: the artwork behind the call surface plus the caller-name style.
 *
 * A null [imagePath] means the built-in gradient artwork is used. The card is global because a
 * live call is resolved from telecom state without a contact id; the store keeps this shape so a
 * per-contact override can be added without changing the renderers.
 */
data class CallingCardConfig(
    val imagePath: String? = null,
    val font: CallingCardFont = CallingCardFont.DEFAULT,
    val textColor: CallingCardTextColor = CallingCardTextColor.DEFAULT,
) {
    val hasCustomArtwork: Boolean get() = !imagePath.isNullOrBlank()

    fun nameTextStyle(base: TextStyle): TextStyle = font.applyTo(base)

    fun nameColor(): Color = textColor.color
}

/** Broadcasts the saved calling card through the composition tree. */
val LocalCallingCard = staticCompositionLocalOf { CallingCardConfig() }

/** Collects the saved calling card and re-reads it whenever the preference changes. */
@Composable
fun rememberCallingCardConfig(context: Context): CallingCardConfig {
    val flow = remember(context) { CallingCardStore.config(context) }
    return flow.collectAsState(initial = CallingCardConfig()).value
}

/** Applies [LocalCallingCard] to [content] from the stored preference. */
@Composable
fun CallingCardProvider(
    context: Context,
    content: @Composable () -> Unit,
) {
    val config = rememberCallingCardConfig(context)
    CompositionLocalProvider(LocalCallingCard provides config) {
        content()
    }
}

/**
 * Full-bleed calling-card artwork used by the editor preview and both call surfaces.
 *
 * When the user has not chosen a picture, the built-in expressive gradient is drawn so the card
 * (and the white default name) always has artwork behind it. A vertical scrim keeps the name and
 * controls readable over any picture.
 */
@Composable
fun CallingCardBackdrop(
    config: CallingCardConfig,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val artworkUri = remember(config.imagePath) {
        config.imagePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
            ?.let(Uri::fromFile)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.primaryContainer,
                            colors.tertiaryContainer,
                            colors.secondaryContainer,
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.12f, size.height * 0.16f),
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.12f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.98f, size.height * 0.82f),
            )
        }

        if (artworkUri != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.20f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f),
                        )
                    )
                )
        )
    }
}
