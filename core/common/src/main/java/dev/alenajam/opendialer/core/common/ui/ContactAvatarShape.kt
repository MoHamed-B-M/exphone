package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The user-selectable shapes a contact avatar can be clipped to.
 *
 * The definitions mirror the Material 3 Expressive shape vocabulary (circle, squircle,
 * cookie/scallop, clover, pill and gem) so the dialer stays on-brand while letting the
 * user pick the avatar look they prefer. [SCALLOPED] is the default because it matches the
 * existing scalloped favorites strip and post-call card.
 */
enum class ContactAvatarShape(
    val label: String,
    val description: String?,
) {
    CIRCLE(
        "Circle",
        "A perfectly round avatar."
    ),
    SQUIRCLE(
        "Squircle",
        "A softly rounded square avatar."
    ),
    SCALLOPED(
        "Scalloped",
        "A soft wavy avatar edge, like a cookie."
    ),
    CLOVER(
        "Clover",
        "A four-lobed expressive avatar."
    ),
    PILL(
        "Pill",
        "A fully rounded capsule avatar."
    ),
    GEM(
        "Gem",
        "A faceted diamond-style avatar."
    );

    /**
     * Converts this [ContactAvatarShape] into a Compose [Shape] used to clip avatars.
     * All shapes are shadowless and borderless, matching the M3E dialer style.
     */
    fun toShape(): Shape = when (this) {
        CIRCLE -> CircleShape
        SQUIRCLE -> SquircleShape(20.dp)
        SCALLOPED -> ScallopedCircleShape(lobes = 20, amplitude = 0.05f)
        CLOVER -> CloverShape()
        PILL -> RoundedCornerShape(percent = 50f)
        GEM -> GemShape()
    }
}

/** A true squircle: interpolates between a circle and a rounded square. */
private class SquircleShape(
    private val corner: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = with(density) { corner.toPx() }
        val path = Path().apply {
            addRoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                rx = radius,
                ry = radius,
            )
        }
        return Outline.Generic(path)
    }
}

/** A four-lobed clover outline. */
private class CloverShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = min(size.width, size.height) / 2f
        if (radius <= 0f) return Outline.Generic(Path())
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val path = Path()
        // Four lobes at the cardinal points, connected by concave arcs.
        val lobeR = radius * 0.9f
        val neckR = radius * 0.45f
        val angles = listOf(-PI / 2f, 0f, PI / 2f, PI)
        path.moveTo(
            centerX + lobeR * cos(angles[0]),
            centerY + lobeR * sin(angles[0])
        )
        for (i in angles.indices) {
            val from = angles[i]
            val to = angles[(i + 1) % angles.size]
            val mid = (from + to) / 2f
            path.quadraticBezierTo(
                centerX + neckR * cos(mid),
                centerY + neckR * sin(mid),
                centerX + lobeR * cos(to),
                centerY + lobeR * sin(to)
            )
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A faceted gem / diamond outline. */
private class GemShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2f, 0f)        // top point
            lineTo(w, h * 0.35f)      // upper right facet
            lineTo(w * 0.85f, h)      // lower right facet
            lineTo(w * 0.15f, h)      // lower left facet
            lineTo(0f, h * 0.35f)     // upper left facet
            close()
        }
        return Outline.Generic(path)
    }
}

private const val KEY_SETTING_AVATAR_SHAPE = "avatar_shape"

/** Default avatar shape: scalloped, matching the existing favorites strip and post-call card. */
private val DEFAULT_AVATAR_SHAPE: ContactAvatarShape = ContactAvatarShape.SCALLOPED

fun SharedPreferenceHelper.getAvatarShape(context: android.content.Context): ContactAvatarShape {
    return getSharedPreferences(context)
        .getString(KEY_SETTING_AVATAR_SHAPE, null)
        ?.let { shapeName ->
            ContactAvatarShape.entries.firstOrNull { it.name == shapeName }
        }
        ?: DEFAULT_AVATAR_SHAPE
}

fun SharedPreferenceHelper.setAvatarShape(
    context: android.content.Context,
    shape: ContactAvatarShape
) {
    getSharedPreferences(context)
        .edit()
        .putString(KEY_SETTING_AVATAR_SHAPE, shape.name)
        .apply()
}

/**
 * CompositionLocal that carries the user's chosen avatar shape through the composition tree.
 * Provided by [AppProviders] so every ContactAvatar (call log, contacts, favorites, details,
 * search, in-call) picks up the selection without threading it through every ViewModel.
 */
val LocalContactAvatarShape = staticCompositionLocalOf { DEFAULT_AVATAR_SHAPE }

/**
 * Reads the stored avatar shape and re-reads it whenever the preference changes, so toggling
 * the setting in Settings updates every avatar on screen at once.
 */
@Composable
fun rememberContactAvatarShape(context: android.content.Context): ContactAvatarShape {
    val preferences = remember(context) { SharedPreferenceHelper.getSharedPreferences(context) }
    var revision by remember { mutableIntStateOf(0) }

    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_SETTING_AVATAR_SHAPE) {
                revision++
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return remember(revision) {
        SharedPreferenceHelper.getAvatarShape(context)
    }
}

/**
 * Applies [LocalContactAvatarShape] to [content] based on the stored preference.
 * Call this once at the root of the UI tree (for example inside [AppProviders]).
 */
@Composable
fun ContactAvatarShapeProvider(
    context: android.content.Context,
    content: @Composable () -> Unit
) {
    val shape = rememberContactAvatarShape(context)
    CompositionLocalProvider(LocalContactAvatarShape provides shape) {
        content()
    }
}

/** Modifier that clips the wrapped element to the user's chosen avatar shape. */
fun Modifier.contactAvatarShape(): Modifier =
    clip(LocalContactAvatarShape.current.toShape())
