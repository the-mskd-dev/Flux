package com.mskd.flux.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val DEFAULT_HORIZONTAL_FADE_WIDTH: Dp = 32.dp
val DEFAULT_HORIZONTAL_FADE_VERTICAL_OVERFLOW: Dp = 24.dp

/**
 * Quadratic ease-out alpha stops (`1 - (1 - t)^2`) from the outer edge (`0f` alpha) to the
 * inner fade boundary (`1f` alpha). At a 32dp fade width, the 16dp gutter absorbs 0% -> 75%
 * while the adjacent 16dp of content eases gently from 75% -> 100%.
 */
val HORIZONTAL_FADE_EASE_OUT_STOPS: List<Pair<Float, Float>> = listOf(
    0f to 0f,
    0.25f to 0.4375f,
    0.5f to 0.75f,
    0.75f to 0.9375f,
    1f to 1f,
)

private val LEFT_FADE_COLOR_STOPS: Array<Pair<Float, Color>> =
    HORIZONTAL_FADE_EASE_OUT_STOPS.map { (stop, alpha) ->
        stop to Color.Black.copy(alpha = alpha)
    }.toTypedArray()

private val RIGHT_FADE_COLOR_STOPS: Array<Pair<Float, Color>> =
    HORIZONTAL_FADE_EASE_OUT_STOPS.asReversed().map { (stop, alpha) ->
        (1f - stop) to Color.Black.copy(alpha = alpha)
    }.toTypedArray()

/**
 * Normalized `[0f, 1f]` fade fractions for the physical left and right edges of a horizontal list.
 */
data class HorizontalFadeEdges(
    val leftFraction: Float,
    val rightFraction: Float,
) {
    val isActive: Boolean
        get() = leftFraction > 0f || rightFraction > 0f
}

/**
 * Computes physical left and right fade fractions from lazy-list scroll metrics.
 *
 * Leading and trailing fractions scale 1:1 with scroll distance over [fadeWidthPx] and mirror
 * automatically across physical edges when [isRtl] is true.
 */
fun computeHorizontalFadeEdges(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    lastVisibleItemIndex: Int?,
    lastVisibleItemEndOffset: Int?,
    totalItemsCount: Int,
    viewportEndOffset: Int,
    afterContentPadding: Int,
    fadeWidthPx: Float,
    isRtl: Boolean = false,
): HorizontalFadeEdges {
    if (
        totalItemsCount <= 0 ||
        lastVisibleItemIndex == null ||
        lastVisibleItemEndOffset == null ||
        fadeWidthPx <= 0f
    ) {
        return HorizontalFadeEdges(leftFraction = 0f, rightFraction = 0f)
    }

    val leadingFraction = when {
        firstVisibleItemIndex > 0 -> 1f
        firstVisibleItemScrollOffset <= 0 -> 0f
        else -> (firstVisibleItemScrollOffset / fadeWidthPx).coerceIn(0f, 1f)
    }

    val trailingFraction = if (lastVisibleItemIndex < totalItemsCount - 1) {
        1f
    } else {
        val remainingPx = lastVisibleItemEndOffset + afterContentPadding - viewportEndOffset
        if (remainingPx <= 0) {
            0f
        } else {
            (remainingPx / fadeWidthPx).coerceIn(0f, 1f)
        }
    }

    return if (isRtl) {
        HorizontalFadeEdges(leftFraction = trailingFraction, rightFraction = leadingFraction)
    } else {
        HorizontalFadeEdges(leftFraction = leadingFraction, rightFraction = trailingFraction)
    }
}

/**
 * Applies scroll-aware, background-agnostic horizontal fading edges to a `LazyRow`.
 *
 * Must be placed after any `bleedHorizontal` modifier so the draw bounds include the edge gutters.
 * [verticalOverflow] expands the offscreen compositing layer vertically so item drop shadows
 * (such as selection glows) are never clipped at the top or bottom.
 */
fun Modifier.horizontalFadingEdge(
    listState: LazyListState,
    fadeWidth: Dp = DEFAULT_HORIZONTAL_FADE_WIDTH,
    verticalOverflow: Dp = DEFAULT_HORIZONTAL_FADE_VERTICAL_OVERFLOW,
): Modifier = drawWithCache {
    val fadeWidthPx = fadeWidth.toPx()
    val overflowPx = verticalOverflow.toPx().coerceAtLeast(0f)
    val layerTop = -overflowPx
    val layerHeight = size.height + overflowPx * 2f
    val layerBounds = Rect(
        left = 0f,
        top = layerTop,
        right = size.width,
        bottom = size.height + overflowPx,
    )
    val layerPaint = Paint()
    val isRtl = layoutDirection == LayoutDirection.Rtl

    onDrawWithContent {
        val layoutInfo = listState.layoutInfo
        val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
        val edges = computeHorizontalFadeEdges(
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
            lastVisibleItemIndex = lastVisibleItem?.index,
            lastVisibleItemEndOffset = lastVisibleItem?.let { it.offset + it.size },
            totalItemsCount = layoutInfo.totalItemsCount,
            viewportEndOffset = layoutInfo.viewportEndOffset,
            afterContentPadding = layoutInfo.afterContentPadding,
            fadeWidthPx = fadeWidthPx,
            isRtl = isRtl,
        )

        if (!edges.isActive) {
            drawContent()
            return@onDrawWithContent
        }

        val leftWidth = (fadeWidthPx * edges.leftFraction).coerceAtMost(size.width / 2f)
        val rightWidth = (fadeWidthPx * edges.rightFraction).coerceAtMost(size.width / 2f)

        drawIntoCanvas { canvas ->
            canvas.saveLayer(layerBounds, layerPaint)
            try {
                drawContent()

                if (leftWidth > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = LEFT_FADE_COLOR_STOPS,
                            startX = 0f,
                            endX = leftWidth,
                        ),
                        topLeft = Offset(x = 0f, y = layerTop),
                        size = Size(width = leftWidth, height = layerHeight),
                        blendMode = BlendMode.DstIn,
                    )
                }

                if (rightWidth > 0f) {
                    val rightStart = size.width - rightWidth
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = RIGHT_FADE_COLOR_STOPS,
                            startX = rightStart,
                            endX = size.width,
                        ),
                        topLeft = Offset(x = rightStart, y = layerTop),
                        size = Size(width = rightWidth, height = layerHeight),
                        blendMode = BlendMode.DstIn,
                    )
                }
            } finally {
                canvas.restore()
            }
        }
    }
}
