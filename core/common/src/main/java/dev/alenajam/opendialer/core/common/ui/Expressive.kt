package dev.alenajam.opendialer.core.common.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shape, motion and spacing tokens shared by the Material 3 Expressive dialer surfaces.
 *
 * Keeping the tokens in one place means the call screen, home surface and dialpad stay in
 * sync when the expressiveness is tuned.
 */
object ExpressiveShapes {
    val pill = RoundedCornerShape(percent = 50)
    val searchBar = RoundedCornerShape(28.dp)
    val card = RoundedCornerShape(24.dp)
    val listItem = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val navBar = RoundedCornerShape(percent = 50)
    val key = RoundedCornerShape(28.dp)
    val control = RoundedCornerShape(22.dp)
    val avatar = RoundedCornerShape(percent = 50)
}

/**
 * Material 3 Expressive motion scheme tokens, tuned slightly slower and smoother so screen
 * transitions, bottom sheets, button presses, and tab switches feel fluid and unhurried while
 * staying controlled and responsive.
 *
 * **Spatial** springs move position, size, and corner radius, while **effects** springs
 * (critically damped) carry color, alpha, and elevation. [jellySpatial] and [bouncySpatial]
 * provide playful low-stiffness bounce for expressive navigation pills and tab feedback.
 */
object ExpressiveMotion {
    private const val FastSpatialDamping = 0.72f
    private const val FastSpatialStiffness = 460f
    private const val DefaultSpatialDamping = 0.84f
    private const val DefaultSpatialStiffness = 240f
    private const val SlowSpatialDamping = 0.88f
    private const val SlowSpatialStiffness = 140f

    private const val BouncySpatialDamping = Spring.DampingRatioMediumBouncy
    private const val BouncySpatialStiffness = 320f
    private const val JellySpatialDamping = Spring.DampingRatioLowBouncy
    private const val JellySpatialStiffness = 240f

    private const val FastEffectsDamping = 1f
    private const val FastEffectsStiffness = 1800f
    private const val DefaultEffectsDamping = 1f
    private const val DefaultEffectsStiffness = 900f
    private const val SlowEffectsDamping = 1f
    private const val SlowEffectsStiffness = 450f

    /** Smooth, unhurried motion for press feedback, toggles, and small shape morphs. */
    fun <T> fastSpatial(): SpringSpec<T> = spring(FastSpatialDamping, FastSpatialStiffness)

    /** Signature expressive motion for pills, sheets, navigation, and shared elements. */
    fun <T> defaultSpatial(): SpringSpec<T> = spring(DefaultSpatialDamping, DefaultSpatialStiffness)

    /** Long, fluid settling for large surfaces and screen transitions. */
    fun <T> slowSpatial(): SpringSpec<T> = spring(SlowSpatialDamping, SlowSpatialStiffness)

    /** Medium-bouncy expressive spring for leading edges and interactive pops. */
    fun <T> bouncySpatial(): SpringSpec<T> = spring(BouncySpatialDamping, BouncySpatialStiffness)

    /** Low-stiffness jelly-like spring for floating navigation pill stretch and tab bounce. */
    fun <T> jellySpatial(): SpringSpec<T> = spring(JellySpatialDamping, JellySpatialStiffness)

    /** Quick color/alpha change paired with [fastSpatial]. */
    fun <T> fastEffects(): SpringSpec<T> = spring(FastEffectsDamping, FastEffectsStiffness)

    /** Default color/alpha change paired with [defaultSpatial]. */
    fun <T> defaultEffects(): SpringSpec<T> = spring(DefaultEffectsDamping, DefaultEffectsStiffness)

    /** Slow color/alpha change paired with [slowSpatial]. */
    fun <T> slowEffects(): SpringSpec<T> = spring(SlowEffectsDamping, SlowEffectsStiffness)
}

/**
 * True when the platform asks for animations to be reduced. Provided once by [AppTheme] so
 * every expressive motion surface can opt out consistently.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Height occupied by the floating capsule navigation bar above the system navigation bar inset
 * (10.dp outer bottom margin + 6.dp top/bottom inner padding + 58.dp destination height).
 */
val FloatingNavBarOverlayHeight = 80.dp

/**
 * Total bottom clearance (including system navigation bar inset) covered by the floating
 * navigation bar overlay so tabs can render edge-to-edge behind it without obscuring content.
 */
val LocalFloatingNavBarBottomPadding = staticCompositionLocalOf { 0.dp }

/** Scales a surface while it is pressed, without exceeding the reduced-motion contract. */
@Composable
fun Modifier.expressivePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.95f
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "expressivePressScale"
    )
    return graphicsLayer {
        // Read the animated value inside the layer block so press frames only
        // invalidate the layer instead of recomposing every caller.
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** M3 Expressive button shape: morphs to a smaller corner radius while pressed. */
@Composable
fun expressiveButtonShape(
    interactionSource: InteractionSource,
    defaultRadius: Dp = 20.dp,
    pressedRadius: Dp = 12.dp,
): RoundedCornerShape {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed && !reduceMotion) pressedRadius else defaultRadius,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "expressiveButtonShape"
    )
    return RoundedCornerShape(radius)
}

/**
 * A slow breathing scale for the call avatar. Resolves to [min] when motion is reduced or the
 * call is not in a state that should draw attention. Returned as state so callers can read it
 * inside a `graphicsLayer` block and avoid recomposing on every animation frame.
 */
@Composable
fun rememberBreathingScale(
    active: Boolean,
    min: Float = 1f,
    max: Float = 1.03f,
    durationMillis: Int = 2400
): State<Float> {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "breathing")
    val animated = transition.animateFloat(
        initialValue = min,
        targetValue = max,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingScale"
    )
    val idle = remember { mutableStateOf(1f) }
    return if (reduceMotion || !active) idle else animated
}

/**
 * A scalloped circle, close to the soft wavy avatar container used by Material 3 Expressive
 * call surfaces. The outline is a chain of quadratic curves alternating between an inner and
 * an outer radius.
 */
class ScallopedCircleShape(
    private val lobes: Int = 18,
    private val amplitude: Float = 0.035f
) : Shape {
    init {
        require(lobes > 2) { "A scalloped shape needs at least three lobes" }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = min(size.width, size.height) / 2f
        if (radius <= 0f) return Outline.Generic(Path())

        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val innerRadius = radius * (1f - amplitude)
        val outerRadius = radius * (1f + amplitude)
        val lobeSweep = (2.0 * PI / lobes).toFloat()
        val startAngle = (-PI / 2.0).toFloat()

        val path = Path()
        path.moveTo(
            centerX + innerRadius * cos(startAngle),
            centerY + innerRadius * sin(startAngle)
        )
        for (index in 0 until lobes) {
            val anchorAngle = startAngle + index * lobeSweep
            val controlAngle = anchorAngle + lobeSweep / 2f
            val nextAngle = anchorAngle + lobeSweep
            path.quadraticBezierTo(
                centerX + outerRadius * cos(controlAngle),
                centerY + outerRadius * sin(controlAngle),
                centerX + innerRadius * cos(nextAngle),
                centerY + innerRadius * sin(nextAngle)
            )
        }
        path.close()
        return Outline.Generic(path)
    }
}
