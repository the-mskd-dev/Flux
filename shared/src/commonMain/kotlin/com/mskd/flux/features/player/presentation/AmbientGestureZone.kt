package com.mskd.flux.features.player.presentation

import com.mskd.flux.core.model.enums.Side

internal const val AMBIENT_HORIZONTAL_EDGE_FRACTION = 0.25f
internal const val AMBIENT_MAX_VERTICAL_EXCLUSION_FRACTION = 0.25f

/**
 * Classifies an initial touch position (`ACTION_DOWN`) into [Side.LEFT] (brightness),
 * [Side.RIGHT] (volume), or `null` when the touch falls outside the active gesture bands
 * (center strip or top/bottom system-gesture exclusion margins).
 *
 * Each vertical exclusion margin is `max(minVerticalMarginPx, insetPx)` capped at 25% of
 * [viewportHeight] so at least half of the viewport height remains usable in compact windows.
 */
fun resolveAmbientDragSide(
    touchX: Float,
    touchY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    minVerticalMarginPx: Float,
    topInsetPx: Float = 0f,
    bottomInsetPx: Float = 0f,
): Side? {
    if (viewportWidth <= 0f || viewportHeight <= 0f || touchX.isNaN() || touchY.isNaN()) {
        return null
    }

    val maxExclusionPx = viewportHeight * AMBIENT_MAX_VERTICAL_EXCLUSION_FRACTION
    val safeMinMarginPx = minVerticalMarginPx.takeUnless { it.isNaN() }?.coerceAtLeast(0f) ?: 0f
    val safeTopInsetPx = topInsetPx.takeUnless { it.isNaN() }?.coerceAtLeast(0f) ?: 0f
    val safeBottomInsetPx = bottomInsetPx.takeUnless { it.isNaN() }?.coerceAtLeast(0f) ?: 0f

    val topExclusionPx = maxOf(safeMinMarginPx, safeTopInsetPx).coerceAtMost(maxExclusionPx)
    val bottomExclusionPx = maxOf(safeMinMarginPx, safeBottomInsetPx).coerceAtMost(maxExclusionPx)

    if (touchY < topExclusionPx || touchY > viewportHeight - bottomExclusionPx) {
        return null
    }

    return when {
        touchX < viewportWidth * AMBIENT_HORIZONTAL_EDGE_FRACTION -> Side.LEFT
        touchX > viewportWidth * (1f - AMBIENT_HORIZONTAL_EDGE_FRACTION) -> Side.RIGHT
        else -> null
    }
}
