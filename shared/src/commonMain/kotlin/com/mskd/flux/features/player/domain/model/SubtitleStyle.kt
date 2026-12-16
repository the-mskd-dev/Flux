package com.mskd.flux.features.player.domain.model

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/** User-configurable appearance for text subtitle cues. */
@Immutable
data class SubtitleStyle(
    val sizePercent: Int = DEFAULT_SIZE_PERCENT,
    val backgroundOpacityPercent: Int = DEFAULT_BACKGROUND_OPACITY_PERCENT,
) {

    val isDefault: Boolean
        get() = sizePercent == DEFAULT_SIZE_PERCENT &&
            backgroundOpacityPercent == DEFAULT_BACKGROUND_OPACITY_PERCENT

    val sizeScale: Float
        get() = sizePercent / 100f

    val backgroundAlpha: Float
        get() = backgroundOpacityPercent / 100f

    val shadowAlpha: Float
        get() = ((1f - backgroundAlpha) * MAX_SHADOW_ALPHA).coerceIn(0f, MAX_SHADOW_ALPHA)

    companion object {
        const val DEFAULT_SIZE_PERCENT = 100
        const val MIN_SIZE_PERCENT = 50
        const val MAX_SIZE_PERCENT = 200
        const val SIZE_STEP_PERCENT = 10

        const val DEFAULT_BACKGROUND_OPACITY_PERCENT = 50
        const val MIN_BACKGROUND_OPACITY_PERCENT = 0
        const val MAX_BACKGROUND_OPACITY_PERCENT = 100
        const val BACKGROUND_OPACITY_STEP_PERCENT = 10

        const val BASE_HEIGHT_FRACTION = 0.05f
        const val DEFAULT_MIN_BASE_FONT_SIZE_DP = 10f
        const val MAX_SHADOW_ALPHA = 0.85f

        fun clampSizePercent(value: Int): Int {
            val clamped = value.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
            val snapped = (clamped.toFloat() / SIZE_STEP_PERCENT).roundToInt() * SIZE_STEP_PERCENT
            return snapped.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
        }

        fun clampBackgroundOpacityPercent(value: Int): Int {
            val clamped = value.coerceIn(MIN_BACKGROUND_OPACITY_PERCENT, MAX_BACKGROUND_OPACITY_PERCENT)
            val snapped = (clamped.toFloat() / BACKGROUND_OPACITY_STEP_PERCENT).roundToInt() * BACKGROUND_OPACITY_STEP_PERCENT
            return snapped.coerceIn(MIN_BACKGROUND_OPACITY_PERCENT, MAX_BACKGROUND_OPACITY_PERCENT)
        }

        fun resolveFontSizeDp(
            frameHeightDp: Float,
            sizePercent: Int = DEFAULT_SIZE_PERCENT,
            minBaseFontSizeDp: Float = DEFAULT_MIN_BASE_FONT_SIZE_DP,
        ): Float {
            if (frameHeightDp <= 0f) {
                return (minBaseFontSizeDp * (sizePercent / 100f)).coerceAtLeast(1f)
            }
            val baseDp = (frameHeightDp * BASE_HEIGHT_FRACTION).coerceAtLeast(minBaseFontSizeDp)
            return (baseDp * (sizePercent / 100f)).coerceAtLeast(1f)
        }
    }

}
