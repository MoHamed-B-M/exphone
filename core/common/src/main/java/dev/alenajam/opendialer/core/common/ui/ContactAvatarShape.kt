package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The user-selectable silhouettes a contact avatar can be clipped to.
 *
 * The outlines mirror the Material 3 Expressive shape vocabulary: basic shapes, geometric
 * shapes, polygons, suns, clovers and the soft scalloped cookie edge. [SCALLOPED] stays the
 * default because it matches the existing favorites strip and post-call card.
 *
 * The persistent identity is [key], which is the enum [name]. [fromKey] also accepts the
 * old `SQUIRCLE` key so users upgrading from the previous picker keep their avatar look.
 */
enum class ContactAvatarShape(
    @StringRes val labelRes: Int,
) {
    CIRCLE(R.string.avatar_shape_circle),
    SQUARE(R.string.avatar_shape_square),
    SLANTED(R.string.avatar_shape_slanted),
    ARCH(R.string.avatar_shape_arch),
    SEMICIRCLE(R.string.avatar_shape_semicircle),
    OVAL(R.string.avatar_shape_oval),
    PILL(R.string.avatar_shape_pill),
    TRIANGLE(R.string.avatar_shape_triangle),
    ARROW(R.string.avatar_shape_arrow),
    FAN(R.string.avatar_shape_fan),
    DIAMOND(R.string.avatar_shape_diamond),
    CLAMSHELL(R.string.avatar_shape_clamshell),
    PENTAGON(R.string.avatar_shape_pentagon),
    GEM(R.string.avatar_shape_gem),
    VERY_SUNNY(R.string.avatar_shape_very_sunny),
    SUNNY(R.string.avatar_shape_sunny),
    CLOVER(R.string.avatar_shape_clover),
    SCALLOPED(R.string.avatar_shape_scalloped);

    /** Stable key used for persistence and lookups. */
    val key: String get() = name

    /**
     * Converts this [ContactAvatarShape] into a Compose [Shape] used to clip avatars.
     * All shapes are shadowless and borderless, matching the M3E dialer style.
     */
    fun toShape(): Shape = when (this) {
        CIRCLE -> CircleShape
        SQUARE -> RoundedCornerShape(12.dp)
        SLANTED -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.25f, 0f)
            lineTo(w * 0.98f, 0f)
            lineTo(w * 0.75f, h)
            lineTo(w * 0.02f, h)
            close()
        }

        ARCH -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, h)
            lineTo(0f, h * 0.45f)
            arcTo(Rect(0f, 0f, w, h * 0.9f), 180f, 180f, false)
            lineTo(w, h)
            close()
        }

        SEMICIRCLE -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, h)
            arcTo(Rect(0f, 0f, w, h * 2f), 180f, 180f, false)
            close()
        }

        OVAL -> GenericShape { size, _ ->
            addOval(Rect(0f, size.height * 0.15f, size.width, size.height * 0.85f))
        }

        PILL -> RoundedCornerShape(percent = 50)
        TRIANGLE -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.5f, h * 0.05f)
            lineTo(w * 0.95f, h * 0.95f)
            lineTo(w * 0.05f, h * 0.95f)
            close()
        }

        ARROW -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.48f)
            lineTo(w * 0.7f, h * 0.48f)
            lineTo(w * 0.7f, h)
            lineTo(w * 0.3f, h)
            lineTo(w * 0.3f, h * 0.48f)
            lineTo(0f, h * 0.48f)
            close()
        }

        FAN -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.08f, h * 0.95f)
            lineTo(0f, h * 0.4f)
            arcTo(Rect(0f, 0f, w, h * 0.8f), 180f, 180f, false)
            lineTo(w * 0.92f, h * 0.95f)
            close()
        }

        DIAMOND -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.5f)
            lineTo(w * 0.5f, h)
            lineTo(0f, h * 0.5f)
            close()
        }

        CLAMSHELL -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(w * 0.2f, 0f)
            lineTo(w * 0.8f, 0f)
            lineTo(w, h * 0.5f)
            lineTo(w * 0.8f, h)
            lineTo(w * 0.2f, h)
            lineTo(0f, h * 0.5f)
            close()
        }

        PENTAGON -> polygonShape(5)
        GEM -> polygonShape(6)
        VERY_SUNNY -> starShape(numPoints = 8, innerRadiusRatio = 0.62f)
        SUNNY -> starShape(numPoints = 8, innerRadiusRatio = 0.78f)
        CLOVER -> cloverShape(petals = 4)
        SCALLOPED -> ScallopedCircleShape(lobes = 20, amplitude = 0.05f)
    }

    companion object {
        /** Default avatar shape: scalloped, matching the existing favorites strip and post-call card. */
        val DEFAULT: ContactAvatarShape = SCALLOPED

        /** Resolves a persisted [key], including the legacy `SQUIRCLE` key. */
        fun fromKey(key: String?): ContactAvatarShape? = when (key) {
            null -> null
            "SQUIRCLE" -> SQUARE
            else -> entries.firstOrNull { it.name == key }
        }
    }
}

/** A regular polygon with [sides] vertices, pointing up. */
private fun polygonShape(sides: Int): Shape = GenericShape { size, _ ->
    val radius = min(size.width, size.height) * 0.48f
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val angleStep = (2 * PI / sides).toFloat()
    val startAngle = (-PI / 2).toFloat()
    for (i in 0 until sides) {
        val angle = startAngle + i * angleStep
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A star with [numPoints] points, where the inner radius is a ratio of the outer radius. */
private fun starShape(numPoints: Int, innerRadiusRatio: Float): Shape = GenericShape { size, _ ->
    val outerRadius = min(size.width, size.height) * 0.48f
    val innerRadius = outerRadius * innerRadiusRatio
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val totalPoints = numPoints * 2
    val angleStep = (2 * PI / totalPoints).toFloat()
    val startAngle = (-PI / 2).toFloat()
    for (i in 0 until totalPoints) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = startAngle + i * angleStep
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A flower-like union of [petals] circular lobes arranged around the center. */
private fun cloverShape(petals: Int): Shape = GenericShape { size, _ ->
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val radius = min(size.width, size.height) * 0.48f
    val angleStep = (2 * PI / petals).toFloat()
    for (i in 0 until petals) {
        val angle = i * angleStep
        val petalRadius = radius * 0.38f
        val petalCenterX = centerX + (radius - petalRadius) * cos(angle)
        val petalCenterY = centerY + (radius - petalRadius) * sin(angle)
        addOval(
            Rect(
                petalCenterX - petalRadius,
                petalCenterY - petalRadius,
                petalCenterX + petalRadius,
                petalCenterY + petalRadius,
            )
        )
    }
}

private const val LEGACY_KEY_AVATAR_SHAPE = "avatar_shape"

/** Reads the pre-DataStore selection so upgrading users keep the avatar shape they picked. */
internal fun legacyAvatarShape(context: Context): ContactAvatarShape =
    SharedPreferenceHelper.getSharedPreferences(context)
        .getString(LEGACY_KEY_AVATAR_SHAPE, null)
        ?.let { ContactAvatarShape.fromKey(it) }
        ?: ContactAvatarShape.DEFAULT

/**
 * CompositionLocal that carries the user's chosen avatar shape through the composition tree.
 * Provided by [AppProviders] so every ContactAvatar (call log, contacts, favorites, details,
 * search, in-call) picks up the selection without threading it through every ViewModel.
 */
val LocalContactAvatarShape = staticCompositionLocalOf { ContactAvatarShape.DEFAULT }

/**
 * Reads the stored avatar shape from DataStore and re-reads it whenever the preference changes,
 * so picking a new shape updates every avatar on screen at once.
 */
@Composable
fun rememberContactAvatarShape(context: Context): ContactAvatarShape {
    val initial = remember(context) { legacyAvatarShape(context) }
    val flow = remember(context) { AvatarShapeStore.shape(context) }
    return flow.collectAsState(initial = initial).value
}

/**
 * Applies [LocalContactAvatarShape] to [content] based on the stored preference.
 * Call this once at the root of the UI tree (for example inside [AppProviders]).
 */
@Composable
fun ContactAvatarShapeProvider(
    context: Context,
    content: @Composable () -> Unit
) {
    LaunchedEffect(context) { AvatarShapeStore.migrateLegacy(context) }
    val shape = rememberContactAvatarShape(context)
    CompositionLocalProvider(LocalContactAvatarShape provides shape) {
        content()
    }
}

/** Modifier that clips the wrapped element to the user's chosen avatar shape. */
@Composable
fun Modifier.contactAvatarShape(): Modifier =
    clip(LocalContactAvatarShape.current.toShape())
