package dev.alenajam.opendialer.core.common.ui

import android.content.SharedPreferences
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import kotlin.math.roundToInt

/**
 * Motion vocabulary shared by navigation, tab switching, and settings screens.
 *
 * The curves and durations follow the expressive "zoom from tap" and directional slide
 * language: settings pages bloom out of the row the user tapped, tabs slide in the
 * direction of travel, and lists reveal their items in a short stagger. Every helper
 * collapses to a no-op when [LocalReduceMotion] is enabled.
 */
object ExpressiveMotionSpec {
    val SettingsZoomEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val SettingsExitEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val TabEase = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
    val PushEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    const val SETTINGS_ENTER_DURATION_MS = 420
    const val SETTINGS_EXIT_DURATION_MS = 800
    const val TAB_DURATION_MS = 550
    const val PUSH_DURATION_MS = 600
    const val ITEM_REVEAL_DURATION_MS = 320
    const val SLIDE_DURATION_MS = 280
}

private fun scaledDuration(baseMillis: Int, animationScale: Float, reduceMotion: Boolean): Int {
    if (reduceMotion || animationScale <= 0f) return 0
    return (baseMillis * animationScale).coerceIn(1f, 4000f).roundToInt()
}

/**
 * Snapshot of motion preferences resolved in composable scope so transition builders can be
 * called from non-composable NavHost / AnimatedContent transition lambdas.
 */
data class MotionTransitionConfig(
    val reduceMotion: Boolean,
    val animationScale: Float,
    val transitionStyle: SharedPreferenceHelper.TransitionStyle,
) {
    val isMotionEnabled: Boolean
        get() = !reduceMotion &&
            animationScale > 0f &&
            transitionStyle != SharedPreferenceHelper.TransitionStyle.NONE

    val useSlideStyle: Boolean
        get() = transitionStyle == SharedPreferenceHelper.TransitionStyle.SLIDE

    fun duration(baseMillis: Int): Int = scaledDuration(baseMillis, animationScale, reduceMotion)
}

/** Normalized origin of the last settings row tap, used as the zoom pivot for the next screen. */
object SettingsTransitionOrigin {
    var lastOrigin by mutableStateOf(TransformOrigin(0.5f, 0.12f))
        private set

    fun record(offset: Offset, size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        lastOrigin = TransformOrigin(
            pivotFractionX = (offset.x / size.width).coerceIn(0f, 1f),
            pivotFractionY = (offset.y / size.height).coerceIn(0f, 1f),
        )
    }

    fun reset() {
        lastOrigin = TransformOrigin(0.5f, 0.12f)
    }
}

/** Records where the user tapped so a settings destination can zoom out of that exact spot. */
@Composable
fun Modifier.recordSettingsTapOrigin(): Modifier = composed {
    var size by remember { mutableStateOf(IntSize.Zero) }
    this
        .onGloballyPositioned { size = it.size }
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                SettingsTransitionOrigin.record(offset, size)
            }
        }
}

/** Zoom-and-fade entrance for a settings screen, expanding from the tapped row. */
fun settingsEnterTransition(
    config: MotionTransitionConfig,
    origin: TransformOrigin = SettingsTransitionOrigin.lastOrigin,
): EnterTransition {
    if (!config.isMotionEnabled) return EnterTransition.None
    val duration = config.duration(ExpressiveMotionSpec.SETTINGS_ENTER_DURATION_MS)
    if (config.useSlideStyle) {
        return slideInHorizontally(
            animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)),
            initialOffsetX = { width -> (width * 0.35f).toInt() },
        ) + fadeIn(animationSpec = tween(duration))
    }
    return scaleIn(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsZoomEase,
        ),
        initialScale = 0.04f,
        transformOrigin = origin,
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsZoomEase,
        ),
    )
}

/** Gentle scale-down exit so the settings screen recedes instead of floating away. */
fun settingsExitTransition(config: MotionTransitionConfig): ExitTransition {
    if (!config.isMotionEnabled) return ExitTransition.None
    val duration = config.duration(ExpressiveMotionSpec.SETTINGS_EXIT_DURATION_MS)
    if (config.useSlideStyle) {
        return slideOutHorizontally(
            animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)),
            targetOffsetX = { width -> -(width * 0.35f).toInt() },
        ) + fadeOut(animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)))
    }
    return scaleOut(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsExitEase,
        ),
        targetScale = 0.96f,
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsExitEase,
        ),
    )
}

/** Restores the previous settings screen with a soft cross-fade. */
fun settingsPopEnterTransition(config: MotionTransitionConfig): EnterTransition {
    if (!config.isMotionEnabled) return EnterTransition.None
    val duration = config.duration(ExpressiveMotionSpec.SETTINGS_ENTER_DURATION_MS)
    if (config.useSlideStyle) {
        return slideInHorizontally(
            animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)),
            initialOffsetX = { width -> -(width * 0.35f).toInt() },
        ) + fadeIn(animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)))
    }
    return scaleIn(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsZoomEase,
        ),
        initialScale = 0.96f,
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsZoomEase,
        ),
        initialAlpha = 0.95f,
    )
}

/** Collapses a popped settings screen back toward the origin it expanded from. */
fun settingsPopExitTransition(
    config: MotionTransitionConfig,
    origin: TransformOrigin = SettingsTransitionOrigin.lastOrigin,
): ExitTransition {
    if (!config.isMotionEnabled) return ExitTransition.None
    val duration = config.duration(ExpressiveMotionSpec.SETTINGS_EXIT_DURATION_MS)
    if (config.useSlideStyle) {
        return slideOutHorizontally(
            animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)),
            targetOffsetX = { width -> (width * 0.35f).toInt() },
        ) + fadeOut(animationSpec = tween(config.duration(ExpressiveMotionSpec.SLIDE_DURATION_MS)))
    }
    return scaleOut(
        animationSpec = tween(
            durationMillis = duration,
            easing = ExpressiveMotionSpec.SettingsExitEase,
        ),
        targetScale = 0.04f,
        transformOrigin = origin,
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = config.duration(ExpressiveMotionSpec.SETTINGS_ENTER_DURATION_MS),
            easing = ExpressiveMotionSpec.SettingsExitEase,
        ),
    )
}

/** Directional slide + fade when switching between home tabs. */
fun tabContentTransform(
    config: MotionTransitionConfig,
    fromIndex: Int,
    toIndex: Int,
): ContentTransform {
    if (!config.isMotionEnabled) return ContentTransform(EnterTransition.None, ExitTransition.None)
    val forward = toIndex >= fromIndex
    val duration = config.duration(ExpressiveMotionSpec.TAB_DURATION_MS)
    val enterEasing = ExpressiveMotionSpec.TabEase
    return (
        slideInHorizontally(
            animationSpec = tween(duration, easing = enterEasing),
            initialOffsetX = { width -> if (forward) (width * 0.25f).toInt() else -(width * 0.25f).toInt() },
        ) + fadeIn(animationSpec = tween(config.duration(400), easing = enterEasing))
        ) togetherWith (
        slideOutHorizontally(
            animationSpec = tween(duration, easing = enterEasing),
            targetOffsetX = { width -> if (forward) -(width * 0.25f).toInt() else (width * 0.25f).toInt() },
        ) + fadeOut(animationSpec = tween(config.duration(350), easing = enterEasing))
        )
}

/** Slide + fade for pushing a destination other than a settings screen. */
fun pushEnterTransition(config: MotionTransitionConfig): EnterTransition {
    if (!config.isMotionEnabled) return EnterTransition.None
    val easing = ExpressiveMotionSpec.PushEase
    return slideInHorizontally(
        animationSpec = tween(config.duration(ExpressiveMotionSpec.PUSH_DURATION_MS), easing = easing),
        initialOffsetX = { width -> (width * 0.35f).toInt() },
    ) + fadeIn(animationSpec = tween(config.duration(500), easing = easing))
}

fun pushExitTransition(config: MotionTransitionConfig): ExitTransition {
    if (!config.isMotionEnabled) return ExitTransition.None
    val easing = ExpressiveMotionSpec.PushEase
    return slideOutHorizontally(
        animationSpec = tween(config.duration(ExpressiveMotionSpec.PUSH_DURATION_MS), easing = easing),
        targetOffsetX = { width -> -(width * 0.12f).toInt() },
    ) + fadeOut(animationSpec = tween(config.duration(400), easing = easing))
}

fun pushPopEnterTransition(config: MotionTransitionConfig): EnterTransition {
    if (!config.isMotionEnabled) return EnterTransition.None
    val easing = ExpressiveMotionSpec.PushEase
    return slideInHorizontally(
        animationSpec = tween(config.duration(ExpressiveMotionSpec.PUSH_DURATION_MS), easing = easing),
        initialOffsetX = { width -> -(width * 0.12f).toInt() },
    ) + fadeIn(animationSpec = tween(config.duration(450), easing = easing))
}

fun pushPopExitTransition(config: MotionTransitionConfig): ExitTransition {
    if (!config.isMotionEnabled) return ExitTransition.None
    val easing = ExpressiveMotionSpec.PushEase
    return slideOutHorizontally(
        animationSpec = tween(config.duration(ExpressiveMotionSpec.PUSH_DURATION_MS), easing = easing),
        targetOffsetX = { width -> (width * 0.35f).toInt() },
    ) + fadeOut(animationSpec = tween(config.duration(450), easing = easing))
}

/**
 * Short blurred entry on settings screens: a 10dp motion blur that resolves as the page
 * settles, matching the expressive settings transition without affecting reduced motion.
 */
@Composable
fun Modifier.settingsMotionBlur(): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val animationScale = LocalAnimationScale.current
    val blur = remember { Animatable(10f) }
    val enterDuration = scaledDuration(ExpressiveMotionSpec.SETTINGS_ENTER_DURATION_MS, animationScale, reduceMotion)
    LaunchedEffect(reduceMotion, animationScale) {
        if (reduceMotion || animationScale <= 0f || !supportsRenderEffectBlur) {
            blur.snapTo(0f)
        } else {
            blur.snapTo(10f)
            blur.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = enterDuration,
                    easing = ExpressiveMotionSpec.SettingsZoomEase,
                ),
            )
        }
    }
    val radius = blur.value
    if (supportsRenderEffectBlur && radius > 0.1f) {
        blur(radius.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }
}

/**
 * Staggered entrance for settings sections and cards. Content stays visible without a
 * scroll-viewport dependency so nothing can become stuck hidden.
 */
@Composable
fun Modifier.animateSettingsEntrance(delayMillis: Int = 0): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val animationScale = LocalAnimationScale.current
    val progress = remember { Animatable(0f) }
    val revealDuration = scaledDuration(ExpressiveMotionSpec.ITEM_REVEAL_DURATION_MS, animationScale, reduceMotion)
    LaunchedEffect(reduceMotion, animationScale, delayMillis) {
        if (reduceMotion || animationScale <= 0f) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = revealDuration,
                    delayMillis = (delayMillis * animationScale).roundToInt(),
                    easing = ExpressiveMotionSpec.SettingsZoomEase,
                ),
            )
        }
    }
    val alpha = progress.value
    this.graphicsLayer {
        this.alpha = alpha
        translationY = (1f - alpha) * 18f
        scaleX = 0.96f + (alpha * 0.04f)
        scaleY = 0.96f + (alpha * 0.04f)
    }
}

/** Subtle haptic ticks while scrolling lists, matching Ever-Dialer's scroll haptics option. */
@Composable
fun Modifier.settingsScrollHaptics(): Modifier = composed {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var enabled by remember(context) {
        mutableStateOf(SharedPreferenceHelper.isScrollHapticsEnabled(context))
    }
    DisposableEffect(context) {
        val prefs = SharedPreferenceHelper.getSharedPreferences(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SharedPreferenceHelper.KEY_SETTING_SCROLL_HAPTICS) {
                enabled = SharedPreferenceHelper.isScrollHapticsEnabled(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var scrolled by remember { mutableStateOf(0f) }
    if (!enabled) {
        this
    } else {
        this.pointerInput(enabled) {
            var lastY: Float? = null
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pointer = event.changes.firstOrNull { it.pressed }
                    if (pointer == null) {
                        lastY = null
                        scrolled = 0f
                        continue
                    }
                    val y = pointer.position.y
                    val previous = lastY
                    lastY = y
                    if (previous != null) {
                        scrolled += kotlin.math.abs(y - previous)
                        if (scrolled >= 48f) {
                            scrolled = 0f
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
        }
    }
}

/** Smooth placement + fade animations for keyed list items in settings and call logs. */
@Composable
fun LazyItemScope.animateListEntry(): Modifier {
    val reduceMotion = LocalReduceMotion.current
    return if (reduceMotion) {
        Modifier
    } else {
        Modifier.animateItem(
            fadeInSpec = ExpressiveMotion.defaultEffects(),
            placementSpec = ExpressiveMotion.defaultSpatial(),
            fadeOutSpec = ExpressiveMotion.defaultEffects(),
        )
    }
}
