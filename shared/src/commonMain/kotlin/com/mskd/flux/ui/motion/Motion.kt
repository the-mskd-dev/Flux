package com.mskd.flux.ui.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

@Immutable
data class FluxSpring(
    val dampingRatio: Float,
    val stiffness: Float,
) {
    fun <T> toSpec(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
        visibilityThreshold = visibilityThreshold
    )

    /**
     * Initial velocity that makes this under-damped spring (mass 1) starting at rest reach [peak] at its first extreme.
     * From x(t) = v0 / wd * e^(-z*w*t) * sin(wd*t), whose first extreme is at tan(wd*t) = wd / (z*w).
     */
    fun impulseVelocity(peak: Float): Float {
        if (dampingRatio >= 1f) return 0f
        val w = sqrt(stiffness)
        val decay = dampingRatio * w
        val wd = w * sqrt(1f - dampingRatio * dampingRatio)
        val tPeak = atan(wd / decay) / wd
        return peak * wd / (exp(-decay * tPeak) * sin(wd * tPeak))
    }
}

@Immutable
interface FluxMotionScheme : MotionScheme {
    val expressiveBounceEnabled: Boolean
    val press: FluxSpring
    val contentSize: FluxSpring
    val neighborBounce: FluxSpring
    val sizeBounce: FluxSpring

    companion object {
        val Expressive: FluxMotionScheme = ExpressiveFluxMotionScheme
        val Standard: FluxMotionScheme = StandardFluxMotionScheme
    }
}

private object ExpressiveFluxMotionScheme :
    FluxMotionScheme,
    MotionScheme by MotionScheme.expressive() {

    override val expressiveBounceEnabled: Boolean = true
    override val press = FluxSpring(dampingRatio = 0.35f, stiffness = 800f)
    override val contentSize = FluxSpring(dampingRatio = 0.5f, stiffness = 350f)
    override val neighborBounce = FluxSpring(dampingRatio = 0.48f, stiffness = 450f)
    override val sizeBounce = FluxSpring(dampingRatio = 0.48f, stiffness = 180f)
}

private object StandardFluxMotionScheme :
    FluxMotionScheme,
    MotionScheme by MotionScheme.standard() {

    override val expressiveBounceEnabled: Boolean = false
    override val press = FluxSpring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 800f)
    override val contentSize = FluxSpring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 350f)
    override val neighborBounce = FluxSpring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 450f)
    override val sizeBounce = FluxSpring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 180f)
}

val LocalFluxMotionScheme: ProvidableCompositionLocal<FluxMotionScheme> =
    staticCompositionLocalOf { FluxMotionScheme.Expressive }

object Motion {

    const val PRESSED_SCALE = .9f

    val Expressive: FluxMotionScheme = FluxMotionScheme.Expressive
    val Standard: FluxMotionScheme = FluxMotionScheme.Standard

    val scheme: FluxMotionScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalFluxMotionScheme.current

    val expressiveBounceEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = scheme.expressiveBounceEnabled

    val press: FluxSpring
        @Composable
        @ReadOnlyComposable
        get() = scheme.press

    val contentSize: FluxSpring
        @Composable
        @ReadOnlyComposable
        get() = scheme.contentSize

    val neighborBounce: FluxSpring
        @Composable
        @ReadOnlyComposable
        get() = scheme.neighborBounce

    val sizeBounce: FluxSpring
        @Composable
        @ReadOnlyComposable
        get() = scheme.sizeBounce

    @Composable
    @ReadOnlyComposable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = scheme.fastSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = scheme.defaultSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> slowSpatial(): FiniteAnimationSpec<T> = scheme.slowSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> fastEffects(): FiniteAnimationSpec<T> = scheme.fastEffectsSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = scheme.defaultEffectsSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> slowEffects(): FiniteAnimationSpec<T> = scheme.slowEffectsSpec()

    @Composable
    fun buttonEnter(): EnterTransition =
        fadeIn(animationSpec = defaultEffects()) + scaleIn(animationSpec = fastSpatial())

    @Composable
    fun buttonExit(): ExitTransition =
        fadeOut(animationSpec = fastEffects()) + scaleOut(animationSpec = fastSpatial())

    /** Bottom-end-anchored spring pop-in for floating play actions. */
    @Composable
    fun floatingButtonEnter(): EnterTransition {
        val fadeSpec = fastEffects<Float>()
        val scaleSpec = defaultSpatial<Float>()
        val slideSpec = defaultSpatial<IntOffset>()
        return remember(fadeSpec, scaleSpec, slideSpec) {
            fadeIn(animationSpec = fadeSpec) +
                scaleIn(
                    initialScale = 0.75f,
                    transformOrigin = TransformOrigin(0.85f, 1f),
                    animationSpec = scaleSpec
                ) +
                slideInVertically(
                    animationSpec = slideSpec,
                    initialOffsetY = { it / 3 }
                )
        }
    }

    /** Snappy bottom-end-anchored spring retraction for floating play actions. */
    @Composable
    fun floatingButtonExit(): ExitTransition {
        val fadeSpec = fastEffects<Float>()
        val scaleSpec = fastSpatial<Float>()
        val slideSpec = fastSpatial<IntOffset>()
        return remember(fadeSpec, scaleSpec, slideSpec) {
            fadeOut(animationSpec = fadeSpec) +
                scaleOut(
                    targetScale = 0.75f,
                    transformOrigin = TransformOrigin(0.85f, 1f),
                    animationSpec = scaleSpec
                ) +
                slideOutVertically(
                    animationSpec = slideSpec,
                    targetOffsetY = { it / 3 }
                )
        }
    }

    @Composable
    fun buttonContentEnter(): EnterTransition {
        val fadeSpec = fastEffects<Float>()
        val scaleSpring = contentSize
        return remember(fadeSpec, scaleSpring) {
            fadeIn(animationSpec = fadeSpec) + scaleIn(
                initialScale = 0.6f,
                animationSpec = scaleSpring.toSpec()
            )
        }
    }

    @Composable
    fun dialogEnter(): EnterTransition =
        fadeIn(animationSpec = defaultEffects()) + scaleIn(animationSpec = defaultSpatial())

    @Composable
    fun dialogExit(): ExitTransition =
        fadeOut(animationSpec = fastEffects()) + scaleOut(animationSpec = fastSpatial())

    /** Fade + lightly bouncy scale transition when switching between dialogs. */
    @Composable
    fun dialogContentTransform(): ContentTransform {
        val enterFadeSpec = defaultEffects<Float>()
        val enterScaleSpec = fastSpatial<Float>()
        val exitSpec = fastEffects<Float>()
        val sizeSpec = defaultSpatial<IntSize>()
        return remember(enterFadeSpec, enterScaleSpec, exitSpec, sizeSpec) {
            ContentTransform(
                targetContentEnter = fadeIn(animationSpec = enterFadeSpec) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = enterScaleSpec
                ),
                initialContentExit = fadeOut(animationSpec = exitSpec) + scaleOut(
                    targetScale = 0.92f,
                    animationSpec = exitSpec
                ),
                sizeTransform = SizeTransform(clip = false) { _, _ -> sizeSpec }
            )
        }
    }

    /** Fade + subtle top-anchored scale enter transition for dynamic content. */
    @Composable
    fun enterTransition(): EnterTransition {
        val fadeSpec = fastEffects<Float>()
        val scaleSpec = fastSpatial<Float>()
        return remember(fadeSpec, scaleSpec) {
            fadeIn(
                animationSpec = fadeSpec
            ) + scaleIn(
                initialScale = 0.9f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = scaleSpec
            )
        }
    }

    /** Fade + subtle top-anchored scale exit transition for dynamic content. */
    @Composable
    fun exitTransition(): ExitTransition {
        val fadeSpec = fastEffects<Float>()
        val scaleSpec = fastEffects<Float>()
        return remember(fadeSpec, scaleSpec) {
            fadeOut(
                animationSpec = fadeSpec
            ) + scaleOut(
                targetScale = 0.9f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = scaleSpec
            )
        }
    }
}
