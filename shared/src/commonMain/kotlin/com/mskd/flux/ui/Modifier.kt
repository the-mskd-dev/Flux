package com.mskd.flux.ui

import androidx.annotation.FloatRange
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.blur.ProgressiveBlur
import com.mskd.flux.ui.motion.Motion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import dev.chrisbanes.haze.hazeSource

@Composable
fun Modifier.blurBackground(
    state: HazeState,
    zIndex: Float = 0f,
    key: Any? = null
) = this.hazeSource(
    state = state,
    zIndex = zIndex,
    key = key
)

@Composable
fun Modifier.blurForeground(
    state: HazeState,
    alpha: Float = 1f,
    radius: Dp = HazeBlurDefaults.blurRadius,
    performanceMode: HazePerformanceMode? = null,
    expandLayerBounds: Boolean = true,
    progressive: ProgressiveBlur? = null
) = this.hazeBlur(
    input = HazeInput.Sources(state),
    style = HazeBlurStyle.Material3 {
        alpha(alpha)
        blurRadius(radius)
        when (progressive) {
            ProgressiveBlur.TO_TOP -> {
                progressive(
                    HazeProgressive.verticalGradient(
                        startIntensity = 0f,
                        endIntensity = 1f,
                    )
                )
            }
            ProgressiveBlur.TO_BOTTOM -> {
                progressive(
                    HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f,
                    )
                )
            }
            null -> {}
        }
    },
    performanceMode = performanceMode,
    expandLayerBounds = expandLayerBounds
)

/**
 * Blurs the content of the composable itself (no source/effect pair). The blur is forced on so that
 * Haze falls back to its RenderScript delegate on API 29-30, and its radius is animated.
 */
@Composable
fun Modifier.blurContent(
    blurred: Boolean,
    radius: Dp = 12.dp,
): Modifier {
    val animatedRadius by animateDpAsState(
        targetValue = if (blurred) radius else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "blur_content_radius"
    )
    return if (animatedRadius > 0.dp) {
        this.hazeBlur(
            input = HazeInput.Content,
            style = HazeBlurStyle {
                blurEnabled(true)
                blurRadius(animatedRadius)
            },
            expandLayerBounds = false
        )
    } else this
}

/**
 * Hides text. On API 31+ it uses Compose's native blur, which fades out past the bounds without
 * tearing; below, where that blur is a no-op, the text is cross-faded with redaction bars.
 */
@Composable
fun Modifier.blurText(
    blurred: Boolean,
    radius: Dp = 8.dp,
): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (blurred) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "blur_text_progress"
    )

    if (supportsNativeBlur) {
        return if (progress > 0f) this.blur(radius * progress, BlurredEdgeTreatment.Unbounded) else this
    }

    val barColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .2f)
    return this.drawWithContent {
        if (progress < 1f) {
            if (progress > 0f) {
                drawIntoCanvas {
                    it.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = 1f - progress })
                    drawContent()
                    it.restore()
                }
            } else drawContent()
        }
        if (progress > 0f) {
            val barHeight = 12.dp.toPx()
            val spacing = 6.dp.toPx()
            val lines = ((size.height + spacing) / (barHeight + spacing)).toInt().coerceAtLeast(1)
            repeat(lines) { line ->
                val width = if (line == lines - 1 && lines > 1) size.width * .6f else size.width
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(0f, line * (barHeight + spacing)),
                    size = Size(width, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2),
                    alpha = progress
                )
            }
        }
    }
}

@Composable
fun Modifier.fillMaxWidthWithLimit(
    max: Dp = 600.dp,
    @FloatRange fraction: Float = 1f
) : Modifier {
    return this
        .widthIn(max = max)
        .fillMaxWidth(fraction = fraction)
}

fun Modifier.grayScale() : Modifier {
    val saturationMatrix = ColorMatrix().apply { setToSaturation(0f) }
    val saturationFilter = ColorFilter.colorMatrix(saturationMatrix)
    val paint = Paint().apply { colorFilter = saturationFilter }

    return drawWithCache {
        val canvasBounds = Rect(Offset.Zero, size)
        onDrawWithContent {
            drawIntoCanvas {
                it.saveLayer(canvasBounds, paint)
                drawContent()
                it.restore()
            }
        }
    }
}

@Composable
fun Modifier.groupedShape(
    index: Int,
    lastIndex: Int,
    cornerRadius: Dp = Design.shapes.listItem
): Modifier {
    val shape = when {
        lastIndex == 0 -> RoundedCornerShape(size = cornerRadius)
        index == 0 -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius, bottomStart = 4.dp, bottomEnd = 4.dp)
        index == lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = cornerRadius, bottomEnd = cornerRadius)
        else -> RoundedCornerShape(4.dp)
    }
    return this.clip(shape)
}

fun Modifier.bleedHorizontal(amount: Dp = Design.Space.medium) =
    bleedHorizontal(start = amount, end = amount)

fun Modifier.bleedHorizontal(
    start: Dp,
    end: Dp,
) = layout { measurable, constraints ->
    val startPx = start.roundToPx()
    val endPx = end.roundToPx()

    val expandedConstraints = constraints.copy(
        minWidth = (constraints.minWidth + startPx + endPx).coerceAtLeast(0),
        maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + startPx + endPx else constraints.maxWidth
    )

    val placeable = measurable.measure(expandedConstraints)

    layout(placeable.width - startPx - endPx, placeable.height) {
        placeable.placeRelative(x = -startPx, y = 0)
    }
}

@Composable
fun Modifier.selectionShadow(
    isSelected: Boolean = true,
    shape: Shape,
    radius: Dp = 14.dp,
    offsetY: Dp = 6.dp,
    alpha: Float = 0.45f,
    colors: List<Color> = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
    ),
): Modifier {

    val shadowBrush = remember(colors) {
        Brush.linearGradient(colors = colors)
    }
    val transition = updateTransition(
        targetState = isSelected,
        label = "selection_shadow"
    )
    val shadowAlpha by transition.animateFloat(
        transitionSpec = { Motion.defaultEffects() },
        label = "selection_shadow_alpha"
    ) { selected -> if (selected) alpha else 0f }
    val shadowRadius by transition.animateDp(
        transitionSpec = { Motion.defaultEffects() },
        label = "selection_shadow_radius"
    ) { selected -> if (selected) radius else 0.dp }
    val shadowOffsetY by transition.animateDp(
        transitionSpec = { Motion.defaultSpatial() },
        label = "selection_shadow_offset_y"
    ) { selected -> if (selected) offsetY else 0.dp }

    return if (shadowAlpha > 0f) {
        this.dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = shadowRadius.coerceAtLeast(0.dp),
                brush = shadowBrush,
                offset = DpOffset(x = 0.dp, y = shadowOffsetY),
                alpha = shadowAlpha.coerceIn(0f, 1f),
            )
        )
    } else {
        this
    }
}